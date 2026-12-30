package com.example.model

enum class CatalogSource(
    val id: String,
    val label: String,
    val rawBaseUrl: String,
    val repoUrl: String,
) {
    MAYA_SKILLS(
        id = "vani-skills",
        label = "Maya/Vani Skills",
        rawBaseUrl = "https://raw.githubusercontent.com/akashtyagi534-tech/vani-skills-catalog/main",
        repoUrl = "https://github.com/akashtyagi534-tech/vani-skills-catalog",
    ),
    DILRUBA_SKILLS(
        id = "dilruba-skills",
        label = "Dilruba Skills",
        rawBaseUrl = "https://raw.githubusercontent.com/akashtyagi534-tech/dilruba-jarvis-skills/main",
        repoUrl = "https://github.com/akashtyagi534-tech/dilruba-jarvis-skills",
    ),
    MAYA_MARKET(
        id = "maya-market",
        label = "Maya Market",
        rawBaseUrl = "https://raw.githubusercontent.com/akashtyagi534-tech/maya-plugins-marketplace/main",
        repoUrl = "https://github.com/akashtyagi534-tech/maya-plugins-marketplace",
    ),
}

data class RemoteSkillEntry(
    val name: String,
    val title: String,
    val description: String,
    val version: String,
    val author: String,
    val category: String,
    val type: String,
    val permissions: List<String>,
    val path: String,
    val sha256: String,
    val updated: String,
    val license: String,
    val source: CatalogSource,
) {
    val key: String get() = "${source.id}:$name"
}

data class InstalledRemoteSkill(
    val entry: RemoteSkillEntry,
    val markdownBody: String,
    val enabled: Boolean = true,
    val installedAtMillis: Long = System.currentTimeMillis(),
)

data class RemoteMarketPlugin(
    val name: String,
    val description: String,
    val author: String,
    val path: String,
    val tools: List<String>,
    val isScriptBacked: Boolean,
    val sourceUrl: String,
)

data class InstalledMarketPlugin(
    val plugin: RemoteMarketPlugin,
    val enabled: Boolean = true,
    val installedAtMillis: Long = System.currentTimeMillis(),
)

data class RemoteStoreUiState(
    val selectedSkillSource: CatalogSource = CatalogSource.MAYA_SKILLS,
    val catalogSkills: List<RemoteSkillEntry> = emptyList(),
    val installedSkills: List<InstalledRemoteSkill> = emptyList(),
    val marketPlugins: List<RemoteMarketPlugin> = emptyList(),
    val installedMarketPlugins: List<InstalledMarketPlugin> = emptyList(),
    val isLoadingSkills: Boolean = false,
    val isLoadingMarket: Boolean = false,
    val busyItemKey: String? = null,
    val skillsError: String? = null,
    val marketError: String? = null,
    val statusNotice: String? = null,
    val cacheSizeKb: Long = 0L,
)
