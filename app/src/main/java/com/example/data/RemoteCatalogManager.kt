package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.CatalogSource
import com.example.model.InstalledMarketPlugin
import com.example.model.InstalledRemoteSkill
import com.example.model.RemoteMarketPlugin
import com.example.model.RemoteSkillEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

private const val TAG = "RemoteCatalogManager"
private const val ALLOWED_RAW_PREFIX = "https://raw.githubusercontent.com/akashtyagi534-tech/"
private const val MAX_INDEX_BYTES = 262_144L
private const val MAX_SKILL_JSON_BYTES = 8_192L
private const val MAX_SKILL_MD_BYTES = 32_768L
private const val MAX_ACTIVE_SKILLS_IN_PROMPT = 3
private const val MAX_CHARS_PER_SKILL_PROMPT = 750

private val SAFE_SKILL_PATH_RE = Regex("^skills/[a-z0-9][a-z0-9_-]{0,50}$")
private val SAFE_NAME_RE = Regex("^[a-z0-9][a-z0-9_-]{0,50}$")
private val SCRIPT_EXT_RE = Regex("\\.(py|sh|bash|js|mjs|ts|jar|dex|apk|so|exe|bin)$", RegexOption.IGNORE_CASE)
private val ALLOWED_SKILL_TYPES = setOf("playbook", "prompt")

class SecurityValidationException(message: String) : IOException(message)

class RemoteCatalogManager(context: Context) {

    private val rootDir = File(context.applicationContext.filesDir, "remote_store").apply { mkdirs() }
    private val cacheDir = File(rootDir, "cache").apply { mkdirs() }
    private val skillsDir = File(rootDir, "skills").apply { mkdirs() }
    private val marketFile = File(rootDir, "installed_market.json")
    private val installedSkillsMetaFile = File(rootDir, "installed_skills.json")

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(false) // Strict: never follow redirects outside allowlisted GitHub raw host
        .followSslRedirects(false)
        .build()

    suspend fun fetchSkillsCatalog(source: CatalogSource): List<RemoteSkillEntry> = withContext(Dispatchers.IO) {
        val url = "${source.rawBaseUrl}/index.json"
        val cacheFile = File(cacheDir, "${source.id}_index.json")
        val jsonText = try {
            val bytes = downloadSafeBytes(url, MAX_INDEX_BYTES)
            val text = bytes.toString(Charsets.UTF_8)
            cacheFile.writeText(text)
            text
        } catch (e: Exception) {
            if (cacheFile.exists()) {
                Log.w(TAG, "Using cached catalog for ${source.id}: ${e.message}")
                cacheFile.readText()
            } else {
                throw e
            }
        }
        parseSkillsIndex(jsonText, source)
    }

    suspend fun fetchCachedSkillsCatalog(source: CatalogSource): List<RemoteSkillEntry> = withContext(Dispatchers.IO) {
        val cacheFile = File(cacheDir, "${source.id}_index.json")
        if (!cacheFile.exists()) return@withContext emptyList()
        return@withContext try {
            parseSkillsIndex(cacheFile.readText(), source)
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun installRemoteSkill(entry: RemoteSkillEntry): InstalledRemoteSkill = withContext(Dispatchers.IO) {
        if (!SAFE_NAME_RE.matches(entry.name)) {
            throw SecurityValidationException("Blocked unsafe skill name: ${entry.name}")
        }
        if (!SAFE_SKILL_PATH_RE.matches(entry.path)) {
            throw SecurityValidationException("Blocked unsafe skill path: ${entry.path}")
        }
        if (entry.type.lowercase() !in ALLOWED_SKILL_TYPES) {
            throw SecurityValidationException("Blocked non-declarative skill type '${entry.type}'. Only playbook/prompt skills are allowed.")
        }
        if (entry.sha256.length != 64 || !entry.sha256.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
            throw SecurityValidationException("Skill '${entry.name}' has missing or invalid SHA-256 hash.")
        }

        val skillJsonUrl = "${entry.source.rawBaseUrl}/${entry.path}/skill.json"
        val skillMdUrl = "${entry.source.rawBaseUrl}/${entry.path}/SKILL.md"

        val skillJsonBytes = downloadSafeBytes(skillJsonUrl, MAX_SKILL_JSON_BYTES)
        val skillMdBytes = downloadSafeBytes(skillMdUrl, MAX_SKILL_MD_BYTES)

        val fileMap = mapOf(
            "SKILL.md" to skillMdBytes,
            "skill.json" to skillJsonBytes,
        )
        if (!verifyFolderSha256(fileMap, entry.sha256)) {
            throw SecurityValidationException("SHA-256 mismatch for '${entry.name}'. Download rejected for safety.")
        }

        val markdownText = skillMdBytes.toString(Charsets.UTF_8).replace("\r\n", "\n").trim()
        val destFolder = File(skillsDir, "${entry.source.id}_${entry.name}").apply { mkdirs() }
        File(destFolder, "SKILL.md").writeText(markdownText)
        File(destFolder, "skill.json").writeBytes(skillJsonBytes)

        val installed = InstalledRemoteSkill(
            entry = entry,
            markdownBody = markdownText,
            enabled = true,
            installedAtMillis = System.currentTimeMillis(),
        )

        val current = loadInstalledSkillsInternal().filterNot { it.entry.key == entry.key }.toMutableList()
        current.add(0, installed)
        saveInstalledSkillsMeta(current)
        installed
    }

    suspend fun loadInstalledSkills(): List<InstalledRemoteSkill> = withContext(Dispatchers.IO) {
        loadInstalledSkillsInternal()
    }

    suspend fun toggleSkillEnabled(skillKey: String, enabled: Boolean): List<InstalledRemoteSkill> = withContext(Dispatchers.IO) {
        val updated = loadInstalledSkillsInternal().map { item ->
            if (item.entry.key == skillKey) item.copy(enabled = enabled) else item
        }
        saveInstalledSkillsMeta(updated)
        updated
    }

    suspend fun removeSkill(skillKey: String): List<InstalledRemoteSkill> = withContext(Dispatchers.IO) {
        val current = loadInstalledSkillsInternal()
        val target = current.find { it.entry.key == skillKey }
        if (target != null) {
            File(skillsDir, "${target.entry.source.id}_${target.entry.name}").deleteRecursively()
        }
        val remaining = current.filterNot { it.entry.key == skillKey }
        saveInstalledSkillsMeta(remaining)
        remaining
    }

    suspend fun fetchMayaMarketCatalog(): List<RemoteMarketPlugin> = withContext(Dispatchers.IO) {
        val url = "${CatalogSource.MAYA_MARKET.rawBaseUrl}/index.json"
        val cacheFile = File(cacheDir, "${CatalogSource.MAYA_MARKET.id}_index.json")
        val jsonText = try {
            val bytes = downloadSafeBytes(url, MAX_INDEX_BYTES)
            val text = bytes.toString(Charsets.UTF_8)
            cacheFile.writeText(text)
            text
        } catch (e: Exception) {
            if (cacheFile.exists()) {
                Log.w(TAG, "Using cached Maya Market index: ${e.message}")
                cacheFile.readText()
            } else {
                throw e
            }
        }
        parseMarketIndex(jsonText)
    }

    suspend fun fetchCachedMayaMarketCatalog(): List<RemoteMarketPlugin> = withContext(Dispatchers.IO) {
        val cacheFile = File(cacheDir, "${CatalogSource.MAYA_MARKET.id}_index.json")
        if (!cacheFile.exists()) return@withContext emptyList()
        return@withContext try {
            parseMarketIndex(cacheFile.readText())
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Installs ONLY declarative metadata (name, description, tools list, repo source URL).
     * Remote Python/script code from Maya Market is intentionally NEVER downloaded or executed on Android.
     */
    suspend fun installMarketPlugin(plugin: RemoteMarketPlugin): List<InstalledMarketPlugin> = withContext(Dispatchers.IO) {
        if (!SAFE_NAME_RE.matches(plugin.name)) {
            throw SecurityValidationException("Blocked unsafe market plugin name: ${plugin.name}")
        }
        val current = loadInstalledMarketInternal().filterNot { it.plugin.name == plugin.name }.toMutableList()
        current.add(
            0,
            InstalledMarketPlugin(
                plugin = plugin,
                enabled = true,
                installedAtMillis = System.currentTimeMillis(),
            ),
        )
        saveInstalledMarket(current)
        current
    }

    suspend fun loadInstalledMarketPlugins(): List<InstalledMarketPlugin> = withContext(Dispatchers.IO) {
        loadInstalledMarketInternal()
    }

    suspend fun toggleMarketPluginEnabled(name: String, enabled: Boolean): List<InstalledMarketPlugin> = withContext(Dispatchers.IO) {
        val updated = loadInstalledMarketInternal().map { item ->
            if (item.plugin.name == name) item.copy(enabled = enabled) else item
        }
        saveInstalledMarket(updated)
        updated
    }

    suspend fun removeMarketPlugin(name: String): List<InstalledMarketPlugin> = withContext(Dispatchers.IO) {
        val remaining = loadInstalledMarketInternal().filterNot { it.plugin.name == name }
        saveInstalledMarket(remaining)
        remaining
    }

    suspend fun clearIndexCache(): Long = withContext(Dispatchers.IO) {
        cacheDir.listFiles()?.forEach { it.delete() }
        computeCacheSizeKb()
    }

    suspend fun getCacheSizeKb(): Long = withContext(Dispatchers.IO) {
        computeCacheSizeKb()
    }

    private fun computeCacheSizeKb(): Long {
        val bytes = rootDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return (bytes + 1023L) / 1024L
    }

    private fun downloadSafeBytes(url: String, maxBytes: Long): ByteArray {
        if (!verifyAllowedUrl(url)) {
            throw SecurityValidationException("Blocked untrusted URL outside akashtyagi534-tech GitHub raw allowlist.")
        }
        val request = Request.Builder()
            .url(url)
            .addHeader("Accept", "application/json, text/plain, text/markdown")
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Repo fetch failed (HTTP ${response.code}).")
            }
            val body = response.body ?: throw IOException("Empty response from repo.")
            val contentLength = body.contentLength()
            if (contentLength > maxBytes) {
                throw SecurityValidationException("Remote file too large (${contentLength} B > ${maxBytes} B limit).")
            }
            val stream = body.byteStream()
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(4096)
            var total = 0L
            while (true) {
                val read = stream.read(buf)
                if (read == -1) break
                total += read
                if (total > maxBytes) {
                    throw SecurityValidationException("Remote file exceeded safe size cap (${maxBytes} B).")
                }
                out.write(buf, 0, read)
            }
            return out.toByteArray()
        }
    }

    private fun loadInstalledSkillsInternal(): List<InstalledRemoteSkill> {
        if (!installedSkillsMetaFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(installedSkillsMetaFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val source = CatalogSource.entries.find { it.id == obj.optString("sourceId") }
                        ?: CatalogSource.MAYA_SKILLS
                    val entry = RemoteSkillEntry(
                        name = obj.optString("name"),
                        title = obj.optString("title", obj.optString("name")),
                        description = obj.optString("description"),
                        version = obj.optString("version", "1.0.0"),
                        author = obj.optString("author", "Maya"),
                        category = obj.optString("category", "general"),
                        type = obj.optString("type", "playbook"),
                        permissions = jsonArrayToStrings(obj.optJSONArray("permissions")),
                        path = obj.optString("path"),
                        sha256 = obj.optString("sha256"),
                        updated = obj.optString("updated"),
                        license = obj.optString("license", "MIT"),
                        source = source,
                    )
                    if (!SAFE_NAME_RE.matches(entry.name)) continue
                    val mdFile = File(skillsDir, "${source.id}_${entry.name}/SKILL.md")
                    val body = if (mdFile.exists()) mdFile.readText() else ""
                    add(
                        InstalledRemoteSkill(
                            entry = entry,
                            markdownBody = body,
                            enabled = obj.optBoolean("enabled", true),
                            installedAtMillis = obj.optLong("installedAtMillis", 0L),
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read installed skills metadata", e)
            emptyList()
        }
    }

    private fun saveInstalledSkillsMeta(items: List<InstalledRemoteSkill>) {
        val arr = JSONArray()
        items.forEach { item ->
            val e = item.entry
            arr.put(
                JSONObject().apply {
                    put("sourceId", e.source.id)
                    put("name", e.name)
                    put("title", e.title)
                    put("description", e.description)
                    put("version", e.version)
                    put("author", e.author)
                    put("category", e.category)
                    put("type", e.type)
                    put("permissions", JSONArray(e.permissions))
                    put("path", e.path)
                    put("sha256", e.sha256)
                    put("updated", e.updated)
                    put("license", e.license)
                    put("enabled", item.enabled)
                    put("installedAtMillis", item.installedAtMillis)
                }
            )
        }
        installedSkillsMetaFile.writeText(arr.toString())
    }

    private fun loadInstalledMarketInternal(): List<InstalledMarketPlugin> {
        if (!marketFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(marketFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name")
                    if (!SAFE_NAME_RE.matches(name)) continue
                    val path = obj.optString("path")
                    add(
                        InstalledMarketPlugin(
                            plugin = RemoteMarketPlugin(
                                name = name,
                                description = obj.optString("description"),
                                author = obj.optString("author", "Maya"),
                                path = path,
                                tools = jsonArrayToStrings(obj.optJSONArray("tools")),
                                isScriptBacked = obj.optBoolean("isScriptBacked", SCRIPT_EXT_RE.containsMatchIn(path)),
                                sourceUrl = obj.optString("sourceUrl"),
                            ),
                            enabled = obj.optBoolean("enabled", true),
                            installedAtMillis = obj.optLong("installedAtMillis", 0L),
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read installed Maya Market plugins", e)
            emptyList()
        }
    }

    private fun saveInstalledMarket(items: List<InstalledMarketPlugin>) {
        val arr = JSONArray()
        items.forEach { item ->
            val p = item.plugin
            arr.put(
                JSONObject().apply {
                    put("name", p.name)
                    put("description", p.description)
                    put("author", p.author)
                    put("path", p.path)
                    put("tools", JSONArray(p.tools))
                    put("isScriptBacked", p.isScriptBacked)
                    put("sourceUrl", p.sourceUrl)
                    put("enabled", item.enabled)
                    put("installedAtMillis", item.installedAtMillis)
                }
            )
        }
        marketFile.writeText(arr.toString())
    }

    companion object {
        fun verifyAllowedUrl(url: String): Boolean {
            if (!url.startsWith(ALLOWED_RAW_PREFIX)) return false
            if (url.contains("..") || url.contains("\\") || url.contains("@")) return false
            if (url.contains("?") || url.contains("#")) return false
            return true
        }

        /**
         * Matches make_index.py deterministic folder hashing:
         * sorted relative POSIX paths + LF-normalized bytes separated by NUL bytes.
         */
        fun verifyFolderSha256(files: Map<String, ByteArray>, expectedHex: String): Boolean {
            val digest = MessageDigest.getInstance("SHA-256")
            files.keys.sorted().forEach { rel ->
                val raw = files[rel] ?: return false
                val normalized = normalizeLf(raw)
                digest.update(rel.toByteArray(Charsets.UTF_8))
                digest.update(0)
                digest.update(normalized)
                digest.update(0)
            }
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            return actual.equals(expectedHex.trim(), ignoreCase = true)
        }

        private fun normalizeLf(input: ByteArray): ByteArray {
            val out = java.io.ByteArrayOutputStream(input.size)
            var i = 0
            while (i < input.size) {
                if (input[i] == '\r'.code.toByte() && i + 1 < input.size && input[i + 1] == '\n'.code.toByte()) {
                    out.write('\n'.code)
                    i += 2
                } else {
                    out.write(input[i].toInt())
                    i++
                }
            }
            return out.toByteArray()
        }

        fun parseSkillsIndex(rawJson: String, source: CatalogSource): List<RemoteSkillEntry> {
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("skills") ?: return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim()
                    val path = obj.optString("path").trim()
                    val type = obj.optString("type", "playbook").trim().lowercase()
                    if (!SAFE_NAME_RE.matches(name) || !SAFE_SKILL_PATH_RE.matches(path)) continue
                    if (type !in ALLOWED_SKILL_TYPES) continue
                    val sha = obj.optString("sha256").trim()
                    val perms = jsonArrayToStrings(
                        obj.optJSONArray("permissions") ?: obj.optJSONArray("requirements")
                    )
                    add(
                        RemoteSkillEntry(
                            name = name,
                            title = obj.optString("title").trim().ifEmpty {
                                name.split('-', '_').joinToString(" ") { part ->
                                    part.replaceFirstChar { it.uppercaseChar() }
                                }
                            },
                            description = obj.optString("description").trim(),
                            version = obj.optString("version", "1.0.0"),
                            author = obj.optString("author", "Maya"),
                            category = obj.optString("category", "general"),
                            type = type,
                            permissions = perms,
                            path = path,
                            sha256 = sha,
                            updated = obj.optString("updated"),
                            license = obj.optString("license", "MIT"),
                            source = source,
                        )
                    )
                }
            }
        }

        fun parseMarketIndex(rawJson: String): List<RemoteMarketPlugin> {
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("plugins") ?: return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim()
                    val path = obj.optString("path").trim()
                    if (!SAFE_NAME_RE.matches(name) || path.contains("..")) continue
                    add(
                        RemoteMarketPlugin(
                            name = name,
                            description = obj.optString("description").trim(),
                            author = obj.optString("author", "Maya"),
                            path = path,
                            tools = jsonArrayToStrings(obj.optJSONArray("tools")),
                            isScriptBacked = SCRIPT_EXT_RE.containsMatchIn(path),
                            sourceUrl = "${CatalogSource.MAYA_MARKET.repoUrl}/blob/main/$path",
                        )
                    )
                }
            }
        }

        fun buildPromptAddendum(
            installedSkills: List<InstalledRemoteSkill>,
            installedMarketPlugins: List<InstalledMarketPlugin>,
        ): String {
            val activeSkills = installedSkills.filter { it.enabled }.take(MAX_ACTIVE_SKILLS_IN_PROMPT)
            val activeMarket = installedMarketPlugins.filter { it.enabled }.take(6)
            if (activeSkills.isEmpty() && activeMarket.isEmpty()) return ""

            return buildString {
                if (activeSkills.isNotEmpty()) {
                    appendLine("\nActive remote skill playbooks (declarative guidance only — follow when relevant, never claim to execute unavailable phone tools):")
                    activeSkills.forEach { skill ->
                        val bodyTrimmed = skill.markdownBody
                            .replace(Regex("^---[\\s\\S]*?---\\s*"), "")
                            .trim()
                            .take(MAX_CHARS_PER_SKILL_PROMPT)
                        appendLine("- [${skill.entry.title}]: ${bodyTrimmed.replace('\n', ' ')}")
                    }
                }
                if (activeMarket.isNotEmpty()) {
                    appendLine("\nEnabled Maya Market assistant helpers (safe declarative text/logic mode — perform answers directly in conversation without running external scripts):")
                    activeMarket.forEach { item ->
                        val toolNames = item.plugin.tools.joinToString(", ")
                        appendLine("- ${item.plugin.name}: ${item.plugin.description} (tools: $toolNames)")
                    }
                }
            }
        }

        private fun jsonArrayToStrings(arr: JSONArray?): List<String> {
            if (arr == null) return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        }
    }
}
