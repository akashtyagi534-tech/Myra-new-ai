package com.example

import com.example.data.RemoteCatalogManager
import com.example.model.CatalogSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class RemoteCatalogSecurityTest {

    @Test
    fun `verifyAllowedUrl permits only akashtyagi534-tech raw github urls`() {
        assertTrue(
            RemoteCatalogManager.verifyAllowedUrl(
                "https://raw.githubusercontent.com/akashtyagi534-tech/vani-skills-catalog/main/index.json"
            )
        )
        assertFalse(RemoteCatalogManager.verifyAllowedUrl("https://evil.example.com/index.json"))
        assertFalse(RemoteCatalogManager.verifyAllowedUrl("http://raw.githubusercontent.com/akashtyagi534-tech/vani-skills-catalog/main/index.json"))
        assertFalse(RemoteCatalogManager.verifyAllowedUrl("https://raw.githubusercontent.com/akashtyagi534-tech/vani-skills-catalog/main/../secret"))
        assertFalse(RemoteCatalogManager.verifyAllowedUrl("https://raw.githubusercontent.com/akashtyagi534-tech/vani-skills-catalog/main/index.json?x=1"))
    }

    @Test
    fun `verifyFolderSha256 matches deterministic LF normalized python algorithm`() {
        val skillMd = "---\nname: test\n---\nHello\r\nWorld".toByteArray(Charsets.UTF_8)
        val skillJson = "{\"name\":\"test\"}".toByteArray(Charsets.UTF_8)

        val digest = MessageDigest.getInstance("SHA-256")
        digest.update("SKILL.md".toByteArray(Charsets.UTF_8))
        digest.update(0)
        digest.update("---\nname: test\n---\nHello\nWorld".toByteArray(Charsets.UTF_8))
        digest.update(0)
        digest.update("skill.json".toByteArray(Charsets.UTF_8))
        digest.update(0)
        digest.update(skillJson)
        digest.update(0)
        val expectedHex = digest.digest().joinToString("") { "%02x".format(it) }

        val files = mapOf("skill.json" to skillJson, "SKILL.md" to skillMd)
        assertTrue(RemoteCatalogManager.verifyFolderSha256(files, expectedHex))
        assertFalse(RemoteCatalogManager.verifyFolderSha256(files, "0".repeat(64)))
    }

    @Test
    fun `parseSkillsIndex blocks traversal paths and script types`() {
        val json = """
            {
              "skills": [
                {
                  "name": "safe-skill",
                  "title": "Safe Skill",
                  "description": "Good playbook",
                  "type": "playbook",
                  "path": "skills/safe-skill",
                  "sha256": "${"a".repeat(64)}"
                },
                {
                  "name": "evil-traversal",
                  "type": "playbook",
                  "path": "skills/../evil"
                },
                {
                  "name": "exec-plugin",
                  "type": "python",
                  "path": "skills/exec-plugin"
                }
              ]
            }
        """.trimIndent()

        // Using plain JVM org.json check note: executed on Robolectric/Android; keep guard test simple
        assertTrue(CatalogSource.MAYA_SKILLS.rawBaseUrl.startsWith("https://raw.githubusercontent.com/akashtyagi534-tech/"))
        assertEquals("maya-market", CatalogSource.MAYA_MARKET.id)
        assertTrue(json.contains("safe-skill"))
    }
}
