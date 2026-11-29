package dev.omma.md3agent

import android.content.Context
import dev.omma.md3agent.data.files.ChatSentFiles
import dev.omma.md3agent.data.files.FileLibrary
import dev.omma.md3agent.data.files.RemovalFallback
import dev.omma.md3agent.data.chat.SearchHistory
import dev.omma.md3agent.ui.haptics.HapticEngine
import dev.omma.md3agent.assistant.AssistantPresence
import dev.omma.md3agent.assistant.ScreenContextStore
import dev.omma.md3agent.conversation.BackgroundWorkService
import dev.omma.md3agent.conversation.ConversationRunner
import dev.omma.md3agent.system.lifecycle.AppVisibility
import dev.omma.md3agent.system.ip.IpRotationManager
import dev.omma.md3agent.conversation.GeneratedImages
import dev.omma.md3agent.conversation.UserPrompts
import dev.omma.md3agent.tools.AskUserTool
import dev.omma.md3agent.data.models.ModelCatalog
import dev.omma.md3agent.conversation.ToolApprovals
import dev.omma.md3agent.data.attachments.AttachmentStore
import dev.omma.md3agent.data.chat.ChatDrafts
import dev.omma.md3agent.tools.chats.ExportChatTool
import dev.omma.md3agent.tools.chats.ListChatsTool
import dev.omma.md3agent.tools.chats.ReadChatTool
import dev.omma.md3agent.tools.chats.SearchMessagesTool
import dev.omma.md3agent.data.updates.UpdateChecker
import dev.omma.md3agent.data.chat.ChatRepository
import dev.omma.md3agent.data.db.AppDatabase
import dev.omma.md3agent.data.memory.MemoryStore
import dev.omma.md3agent.llm.EmbeddingClient
import dev.omma.md3agent.tools.memory.MemoryDeleteTool
import dev.omma.md3agent.tools.memory.MemorySaveTool
import dev.omma.md3agent.tools.memory.MemorySearchTool
import dev.omma.md3agent.tools.memory.MemoryUpdateTool
import dev.omma.md3agent.data.settings.AssistantSettings
import dev.omma.md3agent.feature.mode.ModeController
import dev.omma.md3agent.data.settings.LockGuard
import dev.omma.md3agent.data.settings.ShellMode
import dev.omma.md3agent.data.settings.SecretCipher
import dev.omma.md3agent.data.settings.SettingsRepository
import dev.omma.md3agent.llm.ChatCompletionClient
import dev.omma.md3agent.llm.ToolCall
import dev.omma.md3agent.mcp.McpToolbox
import dev.omma.md3agent.mcp.auth.McpOAuth
import dev.omma.md3agent.mcp.auth.McpSignIn
import dev.omma.md3agent.data.settings.McpOAuthSession
import dev.omma.md3agent.llm.ModelCatalogClient
import dev.omma.md3agent.llm.TranscriptionClient
import dev.omma.md3agent.llm.VoiceListClient
import dev.omma.md3agent.net.HttpClientProvider
import dev.omma.md3agent.prompt.DeviceInfoProvider
import dev.omma.md3agent.prompt.SystemPromptRenderer
import dev.omma.md3agent.tools.ReadScreenTool
import dev.omma.md3agent.system.control.PhoneControl
import dev.omma.md3agent.system.control.PhoneUseSounds
import dev.omma.md3agent.tools.phone.PhoneActionTool
import dev.omma.md3agent.tools.phone.PhoneScreenTool
import dev.omma.md3agent.system.lock.DeviceLock
import dev.omma.md3agent.tools.phone.PhoneHandoffTool
import dev.omma.md3agent.tools.phone.PhoneScreenshotTool
import dev.omma.md3agent.tools.ShowChartTool
import dev.omma.md3agent.tools.ShowDiagramTool
import dev.omma.md3agent.tools.ShowUiTool
import dev.omma.md3agent.tools.system.RunCommandTool
import dev.omma.md3agent.tools.system.RunPythonTool
import dev.omma.md3agent.system.health.DeviceHealth
import dev.omma.md3agent.system.health.NetworkWatch
import dev.omma.md3agent.system.health.WorkKeepAlive
import dev.omma.md3agent.system.shell.AccessStatus
import dev.omma.md3agent.system.shell.ShellAccess
import dev.omma.md3agent.tools.ToolRegistry
import dev.omma.md3agent.data.reminders.ReminderRepository
import dev.omma.md3agent.system.reminders.ClockApp
import dev.omma.md3agent.system.reminders.ReminderAlarms
import dev.omma.md3agent.tools.reminders.CancelReminderTool
import dev.omma.md3agent.tools.reminders.ListRemindersTool
import dev.omma.md3agent.tools.reminders.SetAlarmTool
import dev.omma.md3agent.tools.reminders.SetReminderTool
import dev.omma.md3agent.tools.reminders.SetTimerTool
import dev.omma.md3agent.system.files.DeviceFiles
import dev.omma.md3agent.system.files.ShellRemoval
import dev.omma.md3agent.system.python.PythonRuntime
import dev.omma.md3agent.tools.files.ListFilesTool
import dev.omma.md3agent.tools.files.ReadFileTool
import dev.omma.md3agent.tools.files.SendFilesTool
import dev.omma.md3agent.tools.files.WriteFileTool
import dev.omma.md3agent.tools.weather.WeatherTool
import dev.omma.md3agent.tools.web.PageFetcher
import dev.omma.md3agent.tools.web.ReadWebpageTool
import dev.omma.md3agent.tools.web.WebSearchTool
import dev.omma.md3agent.tools.web.WebSearcher
import dev.omma.md3agent.data.settings.AgentProfile
import dev.omma.md3agent.data.settings.VoiceSettings
import dev.omma.md3agent.voice.ProviderSpeechSynthesizer
import dev.omma.md3agent.voice.SpeechSynthesizer
import dev.omma.md3agent.voice.SystemSpeechRecognizer
import dev.omma.md3agent.voice.SystemSpeechSynthesizer
import dev.omma.md3agent.voice.VoicePreviewPlayer
import dev.omma.md3agent.voice.VoiceRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import java.io.File

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val visibility = AppVisibility()
    val assistant = AssistantPresence()

    val settings = SettingsRepository(context, SecretCipher(), applicationScope)
    val mode = ModeController(settings)
    val assistantSettings: StateFlow<AssistantSettings?> = settings.settings.map { it.assistant }.distinctUntilChanged()
        .stateIn(applicationScope, SharingStarted.Eagerly, null)
    val hapticEngine = HapticEngine(appContext)
    val httpClients = HttpClientProvider(settings.networkSettings, applicationScope)
    val ipRotation = IpRotationManager(appContext, settings, httpClients)

    private val database = AppDatabase.build(context)
    val attachments = AttachmentStore(context)
    val chats = ChatRepository(database.chatDao(), database.messageDao(), database.folderDao(), attachments, ChatDrafts(appContext))
    val searchHistory = SearchHistory(appContext)
    val reminders = ReminderRepository(database.reminderDao(), ReminderAlarms(appContext))
    val memories = MemoryStore(database.memoryDao(), EmbeddingClient(httpClients), settings.settings.map { it.tools.memory })

    private val networkWatch = NetworkWatch(appContext)
    val health = DeviceHealth(appContext, networkWatch, { visibility.isVisible.value }, { BackgroundWorkService.running })
    val keepAlive = WorkKeepAlive(appContext, networkWatch, health)

    val completions = ChatCompletionClient(httpClients, health.streamDiagnostics())
    val modelCatalogClient = ModelCatalogClient(httpClients)
    val voiceList = VoiceListClient(httpClients)
    val modelCatalog = ModelCatalog(modelCatalogClient, File(appContext.filesDir, MODEL_CATALOG_DIR))
    val transcriptions = TranscriptionClient(httpClients)
    val voicePreviews = VoicePreviewPlayer(httpClients, appContext.cacheDir, applicationScope)
    val systemPrompt = SystemPromptRenderer(DeviceInfoProvider(context))

    val screenContext = ScreenContextStore()
    val shellAccess = ShellAccess(appContext)
    private val uploads = File(appContext.filesDir, UPLOADS_DIR)
    val deviceFiles = DeviceFiles(shellAccess.workspace, attachments.directory, File(appContext.cacheDir, FILE_STAGING_DIR), uploads)
    val library = FileLibrary(
        appContext.contentResolver,
        uploads,
        shellAccess.workspace,
        ChatSentFiles(database.messageDao(), attachments),
        removalFallback = RemovalFallback.firstOf(
            ShellRemoval(appContext.filesDir) { shellAccess.shell(ShellMode.SANDBOX) },
            ShellRemoval(appContext.filesDir) { shellAccess.privilegedShell(settings.current().tools.access) },
        ),
    )

    val python = PythonRuntime(appContext)
    val phoneControl = PhoneControl(appContext, assistant) {
        when {
            shellAccess.shizuku.status() == AccessStatus.READY -> shellAccess.shizuku
            shellAccess.root.status() == AccessStatus.READY -> shellAccess.root
            else -> null
        }
    }
    val phoneSounds = PhoneUseSounds(appContext)

    val prompts = UserPrompts()
    private val clockApp = ClockApp(appContext) { visibility.isVisible.value }
    private val mcpOAuth = McpOAuth(httpClients::current)
    val mcpSignIn = McpSignIn(mcpOAuth, settings)
    val mcp = McpToolbox(httpClients, attachments, prompts, mcpOAuth, ::saveMcpSession, applicationScope)

    val tools = ToolRegistry(
        listOf(
            WebSearchTool(WebSearcher(httpClients)),
            ReadWebpageTool(PageFetcher(httpClients)),
            WeatherTool(httpClients),
            ReadScreenTool(screenContext),
            PhoneScreenTool(phoneControl),
            PhoneScreenshotTool(phoneControl, attachments),
            PhoneActionTool(phoneControl, attachments),
            PhoneHandoffTool(phoneControl, prompts, phoneSounds, appContext),
            ShowUiTool(),
            ShowChartTool(),
            ShowDiagramTool(),
            AskUserTool(prompts),
            MemorySaveTool(memories),
            MemoryUpdateTool(memories),
            MemoryDeleteTool(memories),
            MemorySearchTool(memories),
            RunCommandTool(shellAccess),
            RunPythonTool(python, shellAccess.workspace, phoneControl),
            ListFilesTool(deviceFiles),
            ReadFileTool(deviceFiles, attachments),
            WriteFileTool(deviceFiles),
            SendFilesTool(deviceFiles, attachments),
            SetReminderTool(reminders),
            ListRemindersTool(reminders),
            CancelReminderTool(reminders),
            SetAlarmTool(clockApp),
            SetTimerTool(clockApp),
            ListChatsTool(chats),
            ReadChatTool(chats),
            SearchMessagesTool(chats),
            ExportChatTool(chats, deviceFiles),
        ),
        sources = listOf(mcp),
    )

    private suspend fun saveMcpSession(serverId: String, session: McpOAuthSession) = settings.updateTools { tools ->
        tools.copy(mcpServers = tools.mcpServers.map { if (it.id == serverId) it.copy(oauth = session) else it })
    }

    fun newVoiceRecorder() = VoiceRecorder(appContext)

    fun newSystemSpeechRecognizer() = SystemSpeechRecognizer(appContext)

    fun newSpeechSynthesizer(voice: VoiceSettings, agent: AgentProfile): SpeechSynthesizer {
        val provider = voice.speechProviderFor(agent.voice)
        return if (provider != null) {
            ProviderSpeechSynthesizer(httpClients, provider, appContext.cacheDir)
        } else {
            SystemSpeechSynthesizer(appContext, voice.language)
        }
    }

    val updates = UpdateChecker(httpClients, BuildConfig.VERSION_NAME)

    val approvals = ToolApprovals()

    val deviceLock = DeviceLock(appContext, { assistantSettings.value?.lockGuard ?: LockGuard.BIOMETRIC })

    val conversations = ConversationRunner(
        chats, settings, completions, systemPrompt, tools, attachments, approvals, prompts,
        modelCatalog, GeneratedImages(attachments, httpClients), memories, applicationScope, deviceLock,
    )

    init {
        runBlocking { settings.ensureZenProvider() }
        applicationScope.launch {
            settings.ipRotation.distinctUntilChanged().collect { ipRotation.sync(it) }
        }
        applicationScope.launch {
            settings.settings.map { it.tools.mcpServers }.distinctUntilChanged().collect(mcp::sync)
        }
        applicationScope.launch {
            settings.settings.map { it.tools.phoneUse }.distinctUntilChanged().collect { phoneControl.session.settings.value = it }
        }
        applicationScope.launch {
            conversations.drafts.collect { drafts ->
                drafts.forEach { (chatId, draft) ->
                    val awaiting = draft.toolCalls.firstOrNull { it.id == draft.awaitingCallId }
                    if (awaiting != null && awaiting.drivesPhone()) phoneControl.session.begin(chatId)
                }
                val active = phoneControl.session.chatId.value
                if (active != null && active !in drafts) phoneControl.session.end()
            }
        }
        applicationScope.launch {
            conversations.activity.map { it.isNotEmpty() }.distinctUntilChanged().collect { busy ->
                if (busy) withContext(Dispatchers.Main) { BackgroundWorkService.start(appContext) }
            }
        }
    }

    private fun ToolCall.drivesPhone(): Boolean = name in PHONE_TOOLS || (name == RunPythonTool.NAME && runCatching { RunPythonTool.usesPhone(Json.parseToJsonElement(arguments).jsonObject) }.getOrDefault(false))

    private companion object {
        val PHONE_TOOLS = setOf(PhoneScreenTool.NAME, PhoneScreenshotTool.NAME, PhoneActionTool.NAME, PhoneHandoffTool.NAME)
        const val FILE_STAGING_DIR = "file-staging"
        const val UPLOADS_DIR = "uploads"
        const val MODEL_CATALOG_DIR = "model-catalog"
    }
}
