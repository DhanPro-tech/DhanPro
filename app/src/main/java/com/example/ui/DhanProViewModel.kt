package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.DhanProAiService
import com.example.data.cloud.ConnectionTestResult
import com.example.data.cloud.SupabaseRestClient
import com.example.data.model.AiProviderMode
import com.example.data.model.CalendarEventItem
import com.example.data.model.ChatMessageItem
import com.example.data.model.ChatSessionItem
import com.example.data.model.ChecklistItem
import com.example.data.model.FocusSessionItem
import com.example.data.model.MindMapItem
import com.example.data.model.MindMapNode
import com.example.data.model.NoteItem
import com.example.data.model.NotePaperColor
import com.example.data.model.PersonalWishItem
import com.example.data.model.RoadmapEdgeItem
import com.example.data.model.RoadmapItem
import com.example.data.model.RoadmapNodeItem
import com.example.data.model.RoadmapNodeStatus
import com.example.data.model.StorageMode
import com.example.data.model.TodoItem
import com.example.data.model.TodoPriority
import com.example.data.model.WishStatus
import com.example.data.model.WorkspaceFolder
import com.example.data.preferences.WorkspaceSettings
import com.example.data.preferences.WorkspaceSettingsStore
import com.example.data.repository.WorkspaceRepository
import com.example.ui.theme.ThemeMode
import com.example.util.WorkspaceDateUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "DhanProViewModel"

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val partialText: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

data class DashboardMetrics(
    val completedTodosCount: Int = 0,
    val totalTodosCount: Int = 0,
    val totalFocusMinutes: Int = 0,
    val focusSessionCount: Int = 0,
    val avgRoadmapProgressPercent: Int = 0,
    val activeRoadmapsCount: Int = 0,
    val notesCount: Int = 0,
    val currentStreakDays: Int = 0,
    val activeWeekDates: Set<String> = emptySet()
)

class DhanProViewModel(
    context: Context,
    private val settingsStore: WorkspaceSettingsStore
) : ViewModel() {

    private val appContext = context.applicationContext
    private val repository = WorkspaceRepository(appContext)
    private val aiService = DhanProAiService()
    private val supabaseClient = SupabaseRestClient(appContext)

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    val settings: StateFlow<WorkspaceSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), WorkspaceSettings())

    private fun <T> Flow<List<T>>.safeStateIn(): StateFlow<List<T>> = this
        .onEach {
            if (_syncError.value != null) _syncError.value = null
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            _syncError.value = root.message ?: "Sinkronisasi sementara offline."
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val roadmapFolders: StateFlow<List<WorkspaceFolder>> = repository.observeRoadmapFolders().safeStateIn()
    val roadmaps: StateFlow<List<RoadmapItem>> = repository.observeRoadmaps().safeStateIn()
    val roadmapNodes: StateFlow<List<RoadmapNodeItem>> = repository.observeRoadmapNodes().safeStateIn()
    val roadmapEdges: StateFlow<List<RoadmapEdgeItem>> = repository.observeRoadmapEdges().safeStateIn()

    val mindMapFolders: StateFlow<List<WorkspaceFolder>> = repository.observeMindMapFolders().safeStateIn()
    val mindMaps: StateFlow<List<MindMapItem>> = repository.observeMindMaps().safeStateIn()

    val noteFolders: StateFlow<List<WorkspaceFolder>> = repository.observeNoteFolders().safeStateIn()
    val notes: StateFlow<List<NoteItem>> = repository.observeNotes().safeStateIn()

    val chatSessions: StateFlow<List<ChatSessionItem>> = repository.observeChatSessions().safeStateIn()
    val chatMessages: StateFlow<List<ChatMessageItem>> = repository.observeChatMessages().safeStateIn()

    val todos: StateFlow<List<TodoItem>> = repository.observeTodos().safeStateIn()
    val calendarEvents: StateFlow<List<CalendarEventItem>> = repository.observeCalendarEvents().safeStateIn()
    val wishes: StateFlow<List<PersonalWishItem>> = repository.observePersonalWishes().safeStateIn()
    val focusSessions: StateFlow<List<FocusSessionItem>> = repository.observeFocusSessions().safeStateIn()

    // Synchronized Dashboard metrics (100% single source of truth for KPIs & Streak)
    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        todos,
        focusSessions,
        roadmaps,
        roadmapNodes,
        notes
    ) { todoList, focusList, roadmapList, nodeList, noteList ->
        val completedTodos = todoList.filter { it.completed }
        val totalFocusMins = focusList.sumOf { it.durationMinutes } +
            completedTodos.sumOf { it.focusMinutes }
        val totalFocusSessions = focusList.size + completedTodos.count { it.focusMinutes > 0 }

        val roadmapProgressList = roadmapList.map { rm ->
            val nodesForRm = nodeList.filter { it.roadmapId == rm.id }
            if (nodesForRm.isEmpty()) 0
            else (nodesForRm.count { it.statusEnum() == RoadmapNodeStatus.COMPLETED } * 100) / nodesForRm.size
        }
        val avgProgress = if (roadmapProgressList.isEmpty()) 0 else roadmapProgressList.sum() / roadmapProgressList.size

        val activeDates = buildSet {
            completedTodos.forEach { todo ->
                val d = todo.completedDate.ifBlank { todo.dueDate }
                if (d.isNotBlank()) add(d)
            }
            focusList.forEach { if (it.date.isNotBlank()) add(it.date) }
        }

        DashboardMetrics(
            completedTodosCount = completedTodos.size,
            totalTodosCount = todoList.size,
            totalFocusMinutes = totalFocusMins,
            focusSessionCount = totalFocusSessions,
            avgRoadmapProgressPercent = avgProgress,
            activeRoadmapsCount = roadmapList.size,
            notesCount = noteList.size,
            currentStreakDays = WorkspaceDateUtils.computeConsecutiveStreak(activeDates),
            activeWeekDates = activeDates
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DashboardMetrics())

    // AI Assistant state
    private val _activeChatSessionId = MutableStateFlow<String?>(null)
    val activeChatSessionId: StateFlow<String?> = _activeChatSessionId.asStateFlow()

    private val _aiStreamState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val aiStreamState: StateFlow<AiStreamState> = _aiStreamState.asStateFlow()

    private val _isConvertingToRoadmap = MutableStateFlow(false)
    val isConvertingToRoadmap: StateFlow<Boolean> = _isConvertingToRoadmap.asStateFlow()

    // Connection test states for Settings
    private val _aiTestResult = MutableStateFlow<ConnectionTestResult?>(null)
    val aiTestResult: StateFlow<ConnectionTestResult?> = _aiTestResult.asStateFlow()

    private val _isTestingAi = MutableStateFlow(false)
    val isTestingAi: StateFlow<Boolean> = _isTestingAi.asStateFlow()

    private val _supabaseTestResult = MutableStateFlow<ConnectionTestResult?>(null)
    val supabaseTestResult: StateFlow<ConnectionTestResult?> = _supabaseTestResult.asStateFlow()

    private val _isTestingSupabase = MutableStateFlow(false)
    val isTestingSupabase: StateFlow<Boolean> = _isTestingSupabase.asStateFlow()

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showMessage(msg: String) {
        _statusBanner.value = msg
    }

    // --- Settings Actions ---
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setStorageMode(mode: StorageMode) {
        viewModelScope.launch {
            settingsStore.setStorageMode(mode)
            showMessage("Mode penyimpanan diubah ke ${mode.label}")
        }
    }

    fun saveSupabaseConfig(url: String, anonKey: String) {
        viewModelScope.launch {
            settingsStore.saveSupabaseConfig(url, anonKey)
            showMessage("Konfigurasi Supabase tersimpan.")
        }
    }

    fun testSupabaseConnection(url: String, anonKey: String) {
        viewModelScope.launch {
            _isTestingSupabase.value = true
            _supabaseTestResult.value = supabaseClient.testConnection(url, anonKey)
            _isTestingSupabase.value = false
        }
    }

    fun setAiProviderMode(mode: AiProviderMode) {
        viewModelScope.launch { settingsStore.setAiProviderMode(mode) }
    }

    fun savePersonalGeminiKey(apiKey: String) {
        viewModelScope.launch {
            settingsStore.savePersonalGeminiApiKey(apiKey)
            showMessage("Gemini API Key pribadi tersimpan secara lokal di perangkat.")
        }
    }

    fun testAiConnection(providerMode: AiProviderMode, apiKey: String) {
        viewModelScope.launch {
            _isTestingAi.value = true
            _aiTestResult.value = aiService.testConnection(providerMode, apiKey)
            _isTestingAi.value = false
        }
    }

    // --- Folder CRUD ---
    fun createFolder(collection: String, name: String) {
        viewModelScope.launch {
            repository.createFolder(collection, name)
                .onSuccess { showMessage("Folder \"$name\" dibuat.") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal membuat folder.") }
        }
    }

    fun renameFolder(collection: String, folderId: String, newName: String) {
        viewModelScope.launch {
            repository.renameFolder(collection, folderId, newName)
                .onSuccess { showMessage("Folder diperbarui.") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal mengubah nama folder.") }
        }
    }

    fun deleteFolder(collection: String, folderId: String) {
        viewModelScope.launch {
            repository.deleteFolder(collection, folderId)
                .onSuccess { showMessage("Folder dihapus.") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal menghapus folder.") }
        }
    }

    // --- Learning Roadmap Actions ---
    fun createRoadmap(folderId: String, title: String, description: String, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.createRoadmap(folderId, title, description)
                .onSuccess { id ->
                    // Create initial root milestone node automatically so canvas is immediately usable
                    repository.createRoadmapNode(
                        roadmapId = id,
                        parentId = "",
                        title = "Fondasi: $title",
                        summary = description.ifBlank { "Tahap awal peta belajar $title" },
                        orderIndex = 0
                    )
                    showMessage("Roadmap \"$title\" dibuat.")
                    onCreated(id)
                }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal membuat roadmap.") }
        }
    }

    fun deleteRoadmap(roadmapId: String) {
        viewModelScope.launch {
            val nIds = roadmapNodes.value.filter { it.roadmapId == roadmapId }.map { it.id }
            val eIds = roadmapEdges.value.filter { it.roadmapId == roadmapId }.map { it.id }
            repository.deleteRoadmap(roadmapId, nIds, eIds)
                .onSuccess { showMessage("Roadmap dihapus.") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal menghapus roadmap.") }
        }
    }

    fun addRoadmapNode(
        roadmapId: String,
        parentId: String,
        title: String,
        summary: String,
        milestoneDate: String
    ) {
        viewModelScope.launch {
            val nextIdx = roadmapNodes.value.count { it.roadmapId == roadmapId }
            repository.createRoadmapNode(
                roadmapId = roadmapId,
                parentId = parentId,
                title = title,
                summary = summary,
                milestoneDate = milestoneDate,
                orderIndex = nextIdx
            ).onSuccess { showMessage("Node \"$title\" ditambahkan.") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal menambah node.") }
        }
    }

    fun updateRoadmapNode(
        nodeId: String,
        title: String,
        status: RoadmapNodeStatus,
        notes: String,
        summary: String,
        referenceLinks: List<String>,
        checklist: List<ChecklistItem>,
        milestoneDate: String
    ) {
        viewModelScope.launch {
            repository.updateRoadmapNode(
                nodeId = nodeId,
                title = title,
                status = status,
                notes = notes,
                summary = summary,
                referenceLinks = referenceLinks,
                checklist = checklist,
                milestoneDate = milestoneDate
            ).onSuccess { showMessage("Perubahan node tersimpan.") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal memperbarui node.") }
        }
    }

    fun deleteRoadmapNode(nodeId: String) {
        viewModelScope.launch {
            repository.deleteRoadmapNode(nodeId)
                .onSuccess { showMessage("Node dihapus.") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal menghapus node.") }
        }
    }

    // --- Mind Map Actions ---
    fun createMindMap(folderId: String, title: String, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.createMindMap(folderId, title)
                .onSuccess { id ->
                    showMessage("Mind Map \"$title\" dibuat.")
                    onCreated(id)
                }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal membuat mind map.") }
        }
    }

    fun saveMindMapNodes(mindMapId: String, title: String, nodes: List<MindMapNode>) {
        viewModelScope.launch {
            repository.updateMindMapNodes(mindMapId, title, nodes)
                .onFailure { showMessage(it.localizedMessage ?: "Gagal menyimpan mind map.") }
        }
    }

    fun deleteMindMap(mindMapId: String) {
        viewModelScope.launch {
            repository.deleteMindMap(mindMapId)
                .onSuccess { showMessage("Mind Map dihapus.") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal menghapus mind map.") }
        }
    }

    fun convertMindMapBranchToTodo(branchText: String, mindMapTitle: String) {
        viewModelScope.launch {
            repository.createTodo(
                title = branchText,
                notes = "Dikonversi dari Mind Map: $mindMapTitle",
                dueDate = WorkspaceDateUtils.todayIso(),
                timeSlot = "09:00",
                category = "Mind Map",
                priority = TodoPriority.MEDIUM,
                reminderTime = "",
                focusMinutes = 25
            ).onSuccess {
                showMessage("Cabang \"$branchText\" ditambahkan ke Jadwal hari ini.")
            }.onFailure {
                showMessage(it.localizedMessage ?: "Gagal mengonversi ke jadwal.")
            }
        }
    }

    // --- Notes Actions ---
    fun saveNote(
        existingId: String?,
        folderId: String,
        title: String,
        content: String,
        category: String,
        paperColor: NotePaperColor,
        pinned: Boolean,
        checklist: List<ChecklistItem>,
        photoUris: List<String>,
        onSaved: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveNote(
                existingId = existingId,
                folderId = folderId,
                title = title,
                content = content,
                category = category,
                paperColor = paperColor,
                pinned = pinned,
                checklist = checklist,
                photoUris = photoUris,
                settings = settings.value
            ).onSuccess { id ->
                showMessage("Catatan tersimpan.")
                onSaved(id)
            }.onFailure {
                showMessage(it.localizedMessage ?: "Gagal menyimpan catatan.")
            }
        }
    }

    fun toggleNotePinned(noteId: String, pinned: Boolean) {
        viewModelScope.launch {
            repository.toggleNotePinned(noteId, pinned)
        }
    }

    fun updateNoteChecklist(noteId: String, checklist: List<ChecklistItem>) {
        viewModelScope.launch {
            repository.updateNoteChecklist(noteId, checklist)
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
                .onSuccess { showMessage("Catatan dihapus.") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal menghapus catatan.") }
        }
    }

    fun persistPickedNotePhotos(uris: List<Uri>, onResult: (List<String>) -> Unit) {
        viewModelScope.launch {
            val saved = mutableListOf<String>()
            uris.forEach { uri ->
                repository.attachPhotoToNote(uri, settings.value)
                    .onSuccess { saved.add(it) }
            }
            if (saved.isNotEmpty()) {
                onResult(saved)
            } else {
                showMessage("Gagal memproses foto lampiran.")
            }
        }
    }

    // --- AI Assistant Actions ---
    fun selectChatSession(sessionId: String?) {
        _activeChatSessionId.value = sessionId
        _aiStreamState.value = AiStreamState.Idle
    }

    fun startNewChatSession() {
        _activeChatSessionId.value = null
        _aiStreamState.value = AiStreamState.Idle
    }

    fun deleteChatSession(sessionId: String) {
        viewModelScope.launch {
            val msgIds = chatMessages.value.filter { it.sessionId == sessionId }.map { it.id }
            repository.deleteChatSession(sessionId, msgIds)
                .onSuccess {
                    if (_activeChatSessionId.value == sessionId) {
                        _activeChatSessionId.value = null
                    }
                    showMessage("Sesi chat dihapus.")
                }
        }
    }

    fun sendAiMessage(prompt: String) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank()) return
        if (_aiStreamState.value is AiStreamState.Loading || _aiStreamState.value is AiStreamState.Streaming) return

        viewModelScope.launch {
            _aiStreamState.value = AiStreamState.Loading
            try {
                val sessionId = _activeChatSessionId.value ?: run {
                    val autoTitle = cleanPrompt.lines().first().take(54)
                    val created = repository.createChatSession(autoTitle).getOrThrow()
                    _activeChatSessionId.value = created
                    created
                }

                val existingHistory = chatMessages.value
                    .filter { it.sessionId == sessionId }
                    .sortedBy { it.orderIndex }

                repository.appendChatMessage(
                    sessionId = sessionId,
                    role = "USER",
                    content = cleanPrompt,
                    orderIndex = existingHistory.size
                ).getOrThrow()

                val currentSettings = settings.value
                var finalText = ""
                aiService.streamChatReply(
                    historyMessages = existingHistory,
                    userPrompt = cleanPrompt,
                    providerMode = currentSettings.aiProviderMode,
                    personalApiKey = currentSettings.personalGeminiApiKey
                ).collect { accumulated ->
                    finalText = accumulated
                    _aiStreamState.value = AiStreamState.Streaming(accumulated)
                }

                if (finalText.isNotBlank()) {
                    repository.appendChatMessage(
                        sessionId = sessionId,
                        role = "MODEL",
                        content = finalText,
                        orderIndex = existingHistory.size + 1
                    ).getOrThrow()
                    _aiStreamState.value = AiStreamState.Idle
                } else {
                    _aiStreamState.value = AiStreamState.Error("AI tidak mengembalikan teks.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI streaming timed out", e)
                _aiStreamState.value = AiStreamState.Error("Permintaan AI melebihi batas waktu. Coba kirim ulang.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI message failed", e)
                _aiStreamState.value = AiStreamState.Error(e.localizedMessage ?: "Gagal menghubungi Gemini AI.")
            }
        }
    }

    fun saveAiReplyToNotes(replyContent: String, folderId: String, title: String) {
        saveNote(
            existingId = null,
            folderId = folderId,
            title = title.ifBlank { "Catatan dari AI Assistant" },
            content = replyContent,
            category = "AI Assistant",
            paperColor = NotePaperColor.WHITE,
            pinned = false,
            checklist = emptyList(),
            photoUris = emptyList()
        )
    }

    fun convertAiReplyToRoadmap(
        replyContent: String,
        folderId: String,
        roadmapTitle: String,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isConvertingToRoadmap.value = true
            try {
                val currentSettings = settings.value
                val blueprint = aiService.convertTextToRoadmap(
                    sourceContent = replyContent,
                    requestedTitle = roadmapTitle,
                    providerMode = currentSettings.aiProviderMode,
                    personalApiKey = currentSettings.personalGeminiApiKey
                )
                val createdRoadmapId = repository.createRoadmap(
                    folderId = folderId,
                    title = roadmapTitle.ifBlank { blueprint.title },
                    description = blueprint.description
                ).getOrThrow()

                var previousNodeId = ""
                blueprint.nodes.forEachIndexed { idx, node ->
                    val checklistItems = node.checklist.map { text ->
                        ChecklistItem(
                            id = UUID.randomUUID().toString().take(8),
                            text = text,
                            checked = false
                        )
                    }
                    val newNodeId = repository.createRoadmapNode(
                        roadmapId = createdRoadmapId,
                        parentId = previousNodeId,
                        title = node.title,
                        summary = node.summary,
                        checklist = checklistItems,
                        orderIndex = idx
                    ).getOrThrow()
                    previousNodeId = newNodeId
                }
                showMessage("Roadmap \"${roadmapTitle.ifBlank { blueprint.title }}\" (${blueprint.nodes.size} node) berhasil dibuat.")
                onCreated(createdRoadmapId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Convert AI reply to roadmap failed", e)
                showMessage(e.localizedMessage ?: "Gagal mengonversi balasan AI ke Roadmap.")
            } finally {
                _isConvertingToRoadmap.value = false
            }
        }
    }

    // --- Todos & Focus Actions ---
    fun createTodo(
        title: String,
        notes: String,
        dueDate: String,
        timeSlot: String,
        category: String,
        priority: TodoPriority,
        reminderTime: String,
        focusMinutes: Int
    ) {
        viewModelScope.launch {
            repository.createTodo(
                title = title,
                notes = notes,
                dueDate = dueDate,
                timeSlot = timeSlot,
                category = category,
                priority = priority,
                reminderTime = reminderTime,
                focusMinutes = focusMinutes
            ).onSuccess { showMessage("Aktivitas ditambahkan ke Jadwal.") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal menambah aktivitas.") }
        }
    }

    fun toggleTodo(todo: TodoItem) {
        viewModelScope.launch {
            repository.toggleTodoCompleted(
                todoId = todo.id,
                completed = !todo.completed,
                todayDate = WorkspaceDateUtils.todayIso()
            )
        }
    }

    fun deleteTodo(todoId: String) {
        viewModelScope.launch {
            repository.deleteTodo(todoId)
                .onSuccess { showMessage("Tugas dihapus.") }
        }
    }

    fun logFocusSession(durationMinutes: Int, topic: String) {
        viewModelScope.launch {
            repository.logFocusSession(
                date = WorkspaceDateUtils.todayIso(),
                durationMinutes = durationMinutes,
                topic = topic
            ).onSuccess { showMessage("Sesi fokus $durationMinutes menit dicatat.") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal mencatat sesi fokus.") }
        }
    }

    // --- Calendar Events ---
    fun createCalendarEvent(
        title: String,
        date: String,
        timeSlot: String,
        category: String,
        notes: String
    ) {
        viewModelScope.launch {
            repository.createCalendarEvent(title, date, timeSlot, category, notes)
                .onSuccess { showMessage("Agenda kalender ditambahkan.") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal menambah agenda.") }
        }
    }

    fun deleteCalendarEvent(eventId: String) {
        viewModelScope.launch {
            repository.deleteCalendarEvent(eventId)
                .onSuccess { showMessage("Agenda dihapus.") }
        }
    }

    // --- Personal Wishes (Wish Tree) ---
    fun createWish(title: String, notes: String) {
        viewModelScope.launch {
            // Distribute leaves gracefully across the canopy crown (deterministic golden-angle spiral)
            val index = wishes.value.size
            val angle = index * 2.3999632
            val radius = (0.14 + (index % 5) * 0.045).coerceAtMost(0.32)
            val x = (0.50 + kotlin.math.cos(angle) * radius * 1.15).coerceIn(0.16, 0.84)
            val y = (0.34 + kotlin.math.sin(angle) * radius * 0.78).coerceIn(0.14, 0.56)

            repository.createWish(title, notes, x, y)
                .onSuccess { showMessage("Harapan baru digantung di pohon.") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal menyimpan harapan.") }
        }
    }

    fun updateWish(wishId: String, status: WishStatus, notes: String, reflections: List<String>) {
        viewModelScope.launch {
            repository.updateWish(wishId, status, notes, reflections)
                .onSuccess { showMessage("Harapan diperbarui.") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal memperbarui harapan.") }
        }
    }

    fun deleteWish(wishId: String) {
        viewModelScope.launch {
            repository.deleteWish(wishId)
                .onSuccess { showMessage("Harapan dihapus.") }
        }
    }
}
