package com.example.data.model

enum class SkillCategory(val label: String) {
    ALL("All"),
    SDK("SDK & API"),
    MULTIMODAL("Multimodal"),
    AGENTS("Agents"),
    TOOLING("Tooling"),
    SAVED("Saved")
}

enum class SnippetLanguage(val label: String) {
    KOTLIN("Kotlin"),
    PYTHON("Python"),
    TYPESCRIPT("TypeScript")
}

data class SdkSnippet(
    val language: SnippetLanguage,
    val title: String,
    val code: String
)

data class AgentSkill(
    val id: String,
    val slug: String,
    val name: String,
    val summary: String,
    val description: String,
    val category: SkillCategory,
    val sourceRepo: String,
    val isAntigravityPlugin: Boolean = false,
    val supportedAgents: List<String>,
    val tags: List<String>,
    val skillMdPreview: String,
    val snippets: List<SdkSnippet>,
    val installNote: String,
    val recommendedPrompt: String,
    val isFeatured: Boolean = false
) {
    fun installCommand(globalScope: Boolean): String {
        val scopeFlag = if (globalScope) " --global" else ""
        return if (isAntigravityPlugin) {
            "agy plugin install $slug$scopeFlag"
        } else {
            "npx skills add $sourceRepo --skill $slug$scopeFlag"
        }
    }
}

enum class McpClient(val label: String, val configPath: String) {
    ANTIGRAVITY("Antigravity", ".antigravity/mcp.json"),
    CURSOR("Cursor", ".cursor/mcp.json"),
    CLAUDE_CODE("Claude Code", "Terminal CLI"),
    GEMINI_CLI("Gemini CLI", "~/.gemini/settings.json"),
    VS_CODE("VS Code", ".vscode/mcp.json")
}

enum class McpTransport(val label: String, val protocolKey: String) {
    STREAMABLE_HTTP("Streamable HTTP", "http"),
    SSE("SSE", "sse")
}

data class McpToolSpec(
    val name: String,
    val signature: String,
    val description: String,
    val exampleCall: String
)

sealed interface McpProbeState {
    data object Idle : McpProbeState
    data object Probing : McpProbeState
    data class Success(val result: McpProbeResult) : McpProbeState
    data class Failure(
        val url: String,
        val errorMessage: String,
        val latencyMs: Long,
        val checkedAtMillis: Long
    ) : McpProbeState
}

data class McpProbeResult(
    val url: String,
    val statusCode: Int,
    val statusMessage: String,
    val latencyMs: Long,
    val contentType: String?,
    val serverHeader: String?,
    val tlsVersion: String?,
    val isReachable: Boolean,
    val checkedAtMillis: Long
)

data class McpProbeLogEntry(
    val url: String,
    val statusLabel: String,
    val latencyMs: Long,
    val isOk: Boolean,
    val timestampMillis: Long
)

enum class ChatRole { USER, MODEL }

data class ChatMessage(
    val id: String,
    val role: ChatRole,
    val text: String,
    val modelUsed: String? = null,
    val isStreaming: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

sealed interface AiRequestState {
    data object Idle : AiRequestState
    data object Loading : AiRequestState
    data class Streaming(val activeModel: String) : AiRequestState
    data class Error(val message: String, val failedPrompt: String) : AiRequestState
}

enum class ThemeMode(val label: String) {
    DARK("Dark (Studio)"),
    LIGHT("Light (Blueprint)"),
    SYSTEM("Follow system")
}
