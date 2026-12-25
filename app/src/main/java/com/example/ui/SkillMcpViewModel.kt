package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.GeminiDocsAiRepository
import com.example.data.McpProbeRepository
import com.example.data.PreferencesRepository
import com.example.data.SkillsCatalog
import com.example.data.model.AgentSkill
import com.example.data.model.AiRequestState
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRole
import com.example.data.model.McpClient
import com.example.data.model.McpProbeLogEntry
import com.example.data.model.McpProbeState
import com.example.data.model.McpTransport
import com.example.data.model.SkillCategory
import com.example.data.model.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "SkillMcpViewModel"

data class McpConfigState(
    val endpointUrl: String = SkillsCatalog.OFFICIAL_MCP_URL,
    val serverAlias: String = "gemini-docs",
    val selectedClient: McpClient = McpClient.ANTIGRAVITY,
    val selectedTransport: McpTransport = McpTransport.STREAMABLE_HTTP
) {
    val generatedConfig: String
        get() = SkillsCatalog.buildMcpConfig(
            client = selectedClient,
            transport = selectedTransport,
            serverAlias = serverAlias,
            endpointUrl = endpointUrl
        )
}

class SkillMcpViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val probeRepository: McpProbeRepository,
    private val aiRepository: GeminiDocsAiRepository
) : ViewModel() {

    val allSkills: List<AgentSkill> = SkillsCatalog.skills

    val savedSkillIds: StateFlow<Set<String>> = preferencesRepository.savedSkillIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), setOf("gemini-api-dev", "gemini-docs-mcp"))

    val themeMode: StateFlow<ThemeMode> = preferencesRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.DARK)

    val globalInstall: StateFlow<Boolean> = preferencesRepository.globalInstall
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow(SkillCategory.ALL)
    val selectedCategory: StateFlow<SkillCategory> = _selectedCategory.asStateFlow()

    val filteredSkills: StateFlow<List<AgentSkill>> = combine(
        _searchQuery,
        _selectedCategory,
        savedSkillIds
    ) { query, category, saved ->
        val trimmed = query.trim().lowercase()
        allSkills.filter { skill ->
            val matchesCategory = when (category) {
                SkillCategory.ALL -> true
                SkillCategory.SAVED -> saved.contains(skill.id)
                else -> skill.category == category
            }
            val matchesQuery = trimmed.isEmpty() ||
                skill.name.lowercase().contains(trimmed) ||
                skill.slug.lowercase().contains(trimmed) ||
                skill.summary.lowercase().contains(trimmed) ||
                skill.tags.any { it.lowercase().contains(trimmed) } ||
                skill.supportedAgents.any { it.lowercase().contains(trimmed) }
            matchesCategory && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), allSkills)

    private val _quickSetupUsesPlugin = MutableStateFlow(false)
    val quickSetupUsesPlugin: StateFlow<Boolean> = _quickSetupUsesPlugin.asStateFlow()

    private val _mcpConfig = MutableStateFlow(McpConfigState())
    val mcpConfig: StateFlow<McpConfigState> = _mcpConfig.asStateFlow()

    private val _probeState = MutableStateFlow<McpProbeState>(McpProbeState.Idle)
    val probeState: StateFlow<McpProbeState> = _probeState.asStateFlow()

    private val _probeHistory = MutableStateFlow<List<McpProbeLogEntry>>(emptyList())
    val probeHistory: StateFlow<List<McpProbeLogEntry>> = _probeHistory.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _aiState = MutableStateFlow<AiRequestState>(AiRequestState.Idle)
    val aiState: StateFlow<AiRequestState> = _aiState.asStateFlow()

    private val _composerText = MutableStateFlow("")
    val composerText: StateFlow<String> = _composerText.asStateFlow()

    private var probeJob: Job? = null
    private var aiJob: Job? = null

    init {
        viewModelScope.launch {
            preferencesRepository.mcpEndpointUrl.collect { savedUrl ->
                _mcpConfig.update { current ->
                    if (current.endpointUrl == SkillsCatalog.OFFICIAL_MCP_URL) {
                        current.copy(endpointUrl = savedUrl)
                    } else {
                        current
                    }
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: SkillCategory) {
        _selectedCategory.value = category
    }

    fun toggleSavedSkill(skillId: String) {
        viewModelScope.launch {
            preferencesRepository.toggleSavedSkill(skillId)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setGlobalInstall(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setGlobalInstall(enabled)
        }
    }

    fun setQuickSetupMode(useAntigravityPlugin: Boolean) {
        _quickSetupUsesPlugin.value = useAntigravityPlugin
    }

    fun updateMcpUrl(url: String) {
        _mcpConfig.update { it.copy(endpointUrl = url) }
    }

    fun resetMcpUrl() {
        _mcpConfig.update { it.copy(endpointUrl = SkillsCatalog.OFFICIAL_MCP_URL) }
        viewModelScope.launch {
            preferencesRepository.setMcpEndpointUrl(SkillsCatalog.OFFICIAL_MCP_URL)
        }
    }

    fun updateServerAlias(alias: String) {
        _mcpConfig.update { it.copy(serverAlias = alias) }
    }

    fun selectMcpClient(client: McpClient) {
        _mcpConfig.update { it.copy(selectedClient = client) }
    }

    fun selectMcpTransport(transport: McpTransport) {
        _mcpConfig.update { it.copy(selectedTransport = transport) }
    }

    fun runMcpProbe(targetUrl: String = _mcpConfig.value.endpointUrl) {
        probeJob?.cancel()
        probeJob = viewModelScope.launch {
            val trimmed = targetUrl.trim().ifBlank { SkillsCatalog.OFFICIAL_MCP_URL }
            preferencesRepository.setMcpEndpointUrl(trimmed)
            _probeState.value = McpProbeState.Probing
            when (val outcome = probeRepository.probe(trimmed)) {
                is McpProbeRepository.Outcome.Ok -> {
                    val result = outcome.result
                    _probeState.value = McpProbeState.Success(result)
                    appendProbeLog(
                        McpProbeLogEntry(
                            url = result.url,
                            statusLabel = "HTTP ${result.statusCode}",
                            latencyMs = result.latencyMs,
                            isOk = result.isReachable,
                            timestampMillis = result.checkedAtMillis
                        )
                    )
                }

                is McpProbeRepository.Outcome.Error -> {
                    val now = System.currentTimeMillis()
                    _probeState.value = McpProbeState.Failure(
                        url = outcome.url,
                        errorMessage = outcome.message,
                        latencyMs = outcome.latencyMs,
                        checkedAtMillis = now
                    )
                    appendProbeLog(
                        McpProbeLogEntry(
                            url = outcome.url,
                            statusLabel = "Failed",
                            latencyMs = outcome.latencyMs,
                            isOk = false,
                            timestampMillis = now
                        )
                    )
                }
            }
        }
    }

    private fun appendProbeLog(entry: McpProbeLogEntry) {
        _probeHistory.update { listOf(entry) + it.take(4) }
    }

    fun updateComposerText(text: String) {
        _composerText.value = text
    }

    fun sendPrompt(rawPrompt: String = _composerText.value) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty()) return
        if (_aiState.value is AiRequestState.Loading || _aiState.value is AiRequestState.Streaming) {
            return
        }

        _composerText.value = ""
        val priorHistory = _messages.value
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = ChatRole.USER,
            text = prompt
        )
        val modelMsgId = UUID.randomUUID().toString()
        _messages.value = priorHistory + userMsg
        _aiState.value = AiRequestState.Loading

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            try {
                val outcome = aiRepository.streamReply(
                    priorMessages = priorHistory,
                    userPrompt = prompt,
                    onModelSelected = { activeModel ->
                        _aiState.value = AiRequestState.Streaming(activeModel)
                    },
                    onDelta = { accumulatedText, activeModel ->
                        _aiState.value = AiRequestState.Streaming(activeModel)
                        upsertStreamingMessage(modelMsgId, accumulatedText, activeModel, isStreaming = true)
                    }
                )
                if (outcome.text.isNotBlank()) {
                    upsertStreamingMessage(modelMsgId, outcome.text, outcome.modelUsed, isStreaming = false)
                    _aiState.value = AiRequestState.Idle
                } else {
                    removeMessage(modelMsgId)
                    _aiState.value = AiRequestState.Error(
                        message = "The model returned an empty response. Try rephrasing your question.",
                        failedPrompt = prompt
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI docs request timed out after fallback", e)
                removeMessage(modelMsgId)
                _aiState.value = AiRequestState.Error(
                    message = "Request timed out. Check connectivity and try again.",
                    failedPrompt = prompt
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI Logic error", e)
                removeMessage(modelMsgId)
                _aiState.value = AiRequestState.Error(
                    message = e.localizedMessage ?: "Unable to reach Gemini AI service.",
                    failedPrompt = prompt
                )
            }
        }
    }

    fun retryFailedPrompt() {
        val currentError = _aiState.value as? AiRequestState.Error ?: return
        val prompt = currentError.failedPrompt
        _messages.update { list ->
            if (list.lastOrNull()?.role == ChatRole.USER && list.lastOrNull()?.text == prompt) {
                list.dropLast(1)
            } else {
                list
            }
        }
        sendPrompt(prompt)
    }

    fun clearConversation() {
        aiJob?.cancel()
        _messages.value = emptyList()
        _aiState.value = AiRequestState.Idle
    }

    fun getSkillById(skillId: String): AgentSkill? = allSkills.firstOrNull { it.id == skillId }

    private fun upsertStreamingMessage(
        id: String,
        text: String,
        modelUsed: String,
        isStreaming: Boolean
    ) {
        _messages.update { list ->
            val idx = list.indexOfFirst { it.id == id }
            if (idx == -1) {
                list + ChatMessage(
                    id = id,
                    role = ChatRole.MODEL,
                    text = text,
                    modelUsed = modelUsed,
                    isStreaming = isStreaming
                )
            } else {
                list.toMutableList().apply {
                    this[idx] = this[idx].copy(
                        text = text,
                        modelUsed = modelUsed,
                        isStreaming = isStreaming
                    )
                }
            }
        }
    }

    private fun removeMessage(id: String) {
        _messages.update { list -> list.filterNot { it.id == id } }
    }

    class Factory(
        private val preferencesRepository: PreferencesRepository,
        private val probeRepository: McpProbeRepository,
        private val aiRepository: GeminiDocsAiRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SkillMcpViewModel(
                preferencesRepository = preferencesRepository,
                probeRepository = probeRepository,
                aiRepository = aiRepository
            ) as T
        }
    }
}
