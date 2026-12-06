package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.data.cloud.SupabaseRestClient
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.local.DhanProLocalDatabase
import com.example.data.local.LocalWorkspaceRecord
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
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class WorkspaceRepository(
    private val context: Context,
    private val db: FirebaseFirestore,
    private val localDb: DhanProLocalDatabase,
    private val supabaseClient: SupabaseRestClient
) {
    constructor(context: Context) : this(
        context = context.applicationContext,
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localDb = DhanProLocalDatabase.getInstance(context.applicationContext),
        supabaseClient = SupabaseRestClient(context.applicationContext)
    )

    private val auth = Firebase.auth
    private val localDao = localDb.workspaceDao()

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }

    private fun userCollection(uid: String, name: String) =
        db.collection("users").document(uid).collection(name)

    private inline fun <reified T : Any> observeFirestoreCollection(
        collectionName: String
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$collectionName"
        emitAll(
            userCollection(uid, collectionName)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        T::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Real-time Observers (all user-scoped under /users/{uid}/...) ---
    fun observeRoadmapFolders(): Flow<List<WorkspaceFolder>> =
        observeFirestoreCollection("roadmap_folders")

    fun observeRoadmaps(): Flow<List<RoadmapItem>> =
        observeFirestoreCollection("roadmaps")

    fun observeRoadmapNodes(): Flow<List<RoadmapNodeItem>> =
        observeFirestoreCollection("roadmap_nodes")

    fun observeRoadmapEdges(): Flow<List<RoadmapEdgeItem>> =
        observeFirestoreCollection("roadmap_edges")

    fun observeMindMapFolders(): Flow<List<WorkspaceFolder>> =
        observeFirestoreCollection("mind_map_folders")

    fun observeMindMaps(): Flow<List<MindMapItem>> =
        observeFirestoreCollection("mind_maps")

    fun observeNoteFolders(): Flow<List<WorkspaceFolder>> =
        observeFirestoreCollection("note_folders")

    fun observeNotes(): Flow<List<NoteItem>> =
        observeFirestoreCollection("notes")

    fun observeChatSessions(): Flow<List<ChatSessionItem>> =
        observeFirestoreCollection("chat_sessions")

    fun observeChatMessages(): Flow<List<ChatMessageItem>> =
        observeFirestoreCollection("chat_messages")

    fun observeTodos(): Flow<List<TodoItem>> =
        observeFirestoreCollection("todos")

    fun observeCalendarEvents(): Flow<List<CalendarEventItem>> =
        observeFirestoreCollection("calendar_events")

    fun observePersonalWishes(): Flow<List<PersonalWishItem>> =
        observeFirestoreCollection("personal_wishes")

    fun observeFocusSessions(): Flow<List<FocusSessionItem>> =
        observeFirestoreCollection("focus_sessions")

    private suspend fun cacheLocal(uid: String, collection: String, docId: String, json: JSONObject) {
        runCatching {
            localDao.upsert(
                LocalWorkspaceRecord(
                    compositeKey = "${uid}_${collection}_$docId",
                    userId = uid,
                    collection = collection,
                    docId = docId,
                    payloadJson = json.toString(),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    private suspend fun removeLocal(uid: String, collection: String, docId: String) {
        runCatching { localDao.deleteRecord(uid, collection, docId) }
    }

    // --- Generic Folder Operations (Roadmap / Mind Map / Notes) ---
    suspend fun createFolder(collection: String, name: String): Result<String> {
        val cleanName = name.trim().take(80)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Nama folder wajib diisi."))
        var docPath = "users/unauthenticated/$collection"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, collection).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            cacheLocal(uid, collection, docRef.id, JSONObject().put("name", cleanName))
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun renameFolder(collection: String, folderId: String, newName: String): Result<Unit> {
        val cleanName = newName.trim().take(80)
        if (cleanName.isEmpty() || folderId.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama folder tidak valid."))
        }
        var docPath = "users/unauthenticated/$collection/$folderId"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, collection).document(folderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            cacheLocal(uid, collection, folderId, JSONObject().put("name", cleanName))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteFolder(collection: String, folderId: String): Result<Unit> {
        var docPath = "users/unauthenticated/$collection/$folderId"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, collection).document(folderId)
            docPath = docRef.path
            docRef.delete().await()
            removeLocal(uid, collection, folderId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Learning Roadmap Operations ---
    suspend fun createRoadmap(
        folderId: String,
        title: String,
        description: String
    ): Result<String> {
        val cleanTitle = title.trim().take(120)
        val cleanDesc = description.trim().take(500)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Judul roadmap wajib diisi."))
        var docPath = "users/unauthenticated/roadmaps"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "roadmaps").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "folderId" to folderId.take(128),
                "title" to cleanTitle,
                "description" to cleanDesc,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            cacheLocal(uid, "roadmaps", docRef.id, JSONObject().put("title", cleanTitle))
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRoadmap(roadmapId: String, nodeIds: List<String>, edgeIds: List<String>): Result<Unit> {
        var docPath = "users/unauthenticated/roadmaps/$roadmapId"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            nodeIds.forEach { batch.delete(userCollection(uid, "roadmap_nodes").document(it)) }
            edgeIds.forEach { batch.delete(userCollection(uid, "roadmap_edges").document(it)) }
            val roadmapRef = userCollection(uid, "roadmaps").document(roadmapId)
            docPath = roadmapRef.path
            batch.delete(roadmapRef)
            batch.commit().await()
            removeLocal(uid, "roadmaps", roadmapId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createRoadmapNode(
        roadmapId: String,
        parentId: String,
        title: String,
        summary: String = "",
        notes: String = "",
        checklist: List<ChecklistItem> = emptyList(),
        milestoneDate: String = "",
        orderIndex: Int = 0
    ): Result<String> {
        val cleanTitle = title.trim().take(140)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Judul node wajib diisi."))
        var docPath = "users/unauthenticated/roadmap_nodes"
        return try {
            val uid = requireUserId()
            val nodeRef = userCollection(uid, "roadmap_nodes").document()
            docPath = nodeRef.path
            val payload = mapOf(
                "userId" to uid,
                "roadmapId" to roadmapId.take(128),
                "parentId" to parentId.take(128),
                "title" to cleanTitle,
                "status" to RoadmapNodeStatus.NOT_STARTED.name,
                "notes" to notes.take(5000),
                "summary" to summary.take(2000),
                "referenceLinks" to emptyList<String>(),
                "checklist" to checklist.take(50).map { it.toMap() },
                "milestoneDate" to milestoneDate.take(20),
                "orderIndex" to orderIndex.coerceIn(0, 500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            nodeRef.set(payload).await()

            if (parentId.isNotBlank()) {
                val edgeRef = userCollection(uid, "roadmap_edges").document()
                val edgePayload = mapOf(
                    "userId" to uid,
                    "roadmapId" to roadmapId.take(128),
                    "sourceNodeId" to parentId.take(128),
                    "targetNodeId" to nodeRef.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                edgeRef.set(edgePayload).await()
            }
            Result.success(nodeRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRoadmapNode(
        nodeId: String,
        title: String,
        status: RoadmapNodeStatus,
        notes: String,
        summary: String,
        referenceLinks: List<String>,
        checklist: List<ChecklistItem>,
        milestoneDate: String
    ): Result<Unit> {
        var docPath = "users/unauthenticated/roadmap_nodes/$nodeId"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "roadmap_nodes").document(nodeId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to title.trim().take(140).ifBlank { "Materi" },
                    "status" to status.name,
                    "notes" to notes.take(5000),
                    "summary" to summary.take(2000),
                    "referenceLinks" to referenceLinks.take(20),
                    "checklist" to checklist.take(50).map { it.toMap() },
                    "milestoneDate" to milestoneDate.take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRoadmapNode(nodeId: String): Result<Unit> {
        var docPath = "users/unauthenticated/roadmap_nodes/$nodeId"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "roadmap_nodes").document(nodeId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Mind Mapping Operations ---
    suspend fun createMindMap(folderId: String, title: String): Result<String> {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Judul mind map wajib diisi."))
        var docPath = "users/unauthenticated/mind_maps"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "mind_maps").document()
            docPath = docRef.path
            val rootNode = MindMapNode(
                id = "root_${UUID.randomUUID().toString().take(8)}",
                parentId = "",
                text = cleanTitle,
                color = "INDIGO",
                x = 0.5,
                y = 0.45
            )
            val payload = mapOf(
                "userId" to uid,
                "folderId" to folderId.take(128),
                "title" to cleanTitle,
                "nodes" to listOf(rootNode.toMap()),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMindMapNodes(mindMapId: String, title: String, nodes: List<MindMapNode>): Result<Unit> {
        var docPath = "users/unauthenticated/mind_maps/$mindMapId"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "mind_maps").document(mindMapId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to title.trim().take(120).ifBlank { "Mind Map" },
                    "nodes" to nodes.take(120).map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMindMap(mindMapId: String): Result<Unit> {
        var docPath = "users/unauthenticated/mind_maps/$mindMapId"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "mind_maps").document(mindMapId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Notes Operations (with Photo Picker + optional Supabase Storage upload) ---
    suspend fun saveNote(
        existingId: String?,
        folderId: String,
        title: String,
        content: String,
        category: String,
        paperColor: NotePaperColor,
        pinned: Boolean,
        checklist: List<ChecklistItem>,
        photoUris: List<String>,
        settings: WorkspaceSettings
    ): Result<String> {
        val cleanTitle = title.trim().take(160).ifBlank { "Catatan Tanpa Judul" }
        var docPath = "users/unauthenticated/notes"
        return try {
            val uid = requireUserId()
            if (existingId.isNullOrBlank()) {
                val docRef = userCollection(uid, "notes").document()
                docPath = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "folderId" to folderId.take(128),
                    "title" to cleanTitle,
                    "content" to content.take(20000),
                    "category" to category.trim().take(60).ifBlank { "Umum" },
                    "paperColor" to paperColor.name,
                    "pinned" to pinned,
                    "checklist" to checklist.take(100).map { it.toMap() },
                    "photoUris" to photoUris.take(20),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                if (settings.storageMode == StorageMode.SUPABASE) {
                    supabaseClient.mirrorRowToSupabase(
                        settings.supabaseUrl,
                        settings.supabaseAnonKey,
                        "notes",
                        JSONObject()
                            .put("title", cleanTitle)
                            .put("content", content.take(20000))
                            .put("category", category)
                            .put("paper_color", paperColor.name)
                            .put("pinned", pinned)
                            .put("photo_uris", JSONArray(photoUris))
                    )
                }
                Result.success(docRef.id)
            } else {
                val docRef = userCollection(uid, "notes").document(existingId)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "folderId" to folderId.take(128),
                        "title" to cleanTitle,
                        "content" to content.take(20000),
                        "category" to category.trim().take(60).ifBlank { "Umum" },
                        "paperColor" to paperColor.name,
                        "pinned" to pinned,
                        "checklist" to checklist.take(100).map { it.toMap() },
                        "photoUris" to photoUris.take(20),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(existingId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingId == null) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleNotePinned(noteId: String, pinned: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/notes/$noteId"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "notes").document(noteId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateNoteChecklist(noteId: String, checklist: List<ChecklistItem>): Result<Unit> {
        var docPath = "users/unauthenticated/notes/$noteId"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "notes").document(noteId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "checklist" to checklist.take(100).map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        var docPath = "users/unauthenticated/notes/$noteId"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "notes").document(noteId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun attachPhotoToNote(uri: Uri, settings: WorkspaceSettings): Result<String> {
        return try {
            val uid = requireUserId()
            supabaseClient.persistAndOptionallyUploadNotePhoto(
                sourceUri = uri,
                userId = uid,
                supabaseUrl = settings.supabaseUrl,
                supabaseAnonKey = settings.supabaseAnonKey,
                uploadToSupabase = settings.storageMode == StorageMode.SUPABASE
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- AI Chat Sessions & Messages ---
    suspend fun createChatSession(title: String): Result<String> {
        val cleanTitle = title.trim().take(140).ifBlank { "Sesi Chat Baru" }
        var docPath = "users/unauthenticated/chat_sessions"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "chat_sessions").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun appendChatMessage(
        sessionId: String,
        role: String,
        content: String,
        orderIndex: Int
    ): Result<String> {
        var docPath = "users/unauthenticated/chat_messages"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "chat_messages").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "sessionId" to sessionId.take(128),
                    "role" to role,
                    "content" to content.take(30000),
                    "orderIndex" to orderIndex.coerceIn(0, 10000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            userCollection(uid, "chat_sessions").document(sessionId).update(
                mapOf("updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChatSession(sessionId: String, messageIds: List<String>): Result<Unit> {
        var docPath = "users/unauthenticated/chat_sessions/$sessionId"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            messageIds.forEach { batch.delete(userCollection(uid, "chat_messages").document(it)) }
            val sessionRef = userCollection(uid, "chat_sessions").document(sessionId)
            docPath = sessionRef.path
            batch.delete(sessionRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Todos & Schedule ---
    suspend fun createTodo(
        title: String,
        notes: String,
        dueDate: String,
        timeSlot: String,
        category: String,
        priority: TodoPriority,
        reminderTime: String,
        focusMinutes: Int = 25
    ): Result<String> {
        val cleanTitle = title.trim().take(200)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Judul tugas wajib diisi."))
        var docPath = "users/unauthenticated/todos"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "todos").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "notes" to notes.take(2000),
                    "dueDate" to dueDate.take(20),
                    "timeSlot" to timeSlot.take(30),
                    "category" to category.trim().take(50).ifBlank { "Umum" },
                    "priority" to priority.name,
                    "reminderTime" to reminderTime.take(30),
                    "completed" to false,
                    "completedDate" to "",
                    "focusMinutes" to focusMinutes.coerceIn(0, 1440),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTodoCompleted(todoId: String, completed: Boolean, todayDate: String): Result<Unit> {
        var docPath = "users/unauthenticated/todos/$todoId"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "todos").document(todoId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "completedDate" to if (completed) todayDate.take(20) else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTodo(todoId: String): Result<Unit> {
        var docPath = "users/unauthenticated/todos/$todoId"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "todos").document(todoId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Calendar Events ---
    suspend fun createCalendarEvent(
        title: String,
        date: String,
        timeSlot: String,
        category: String,
        notes: String
    ): Result<String> {
        val cleanTitle = title.trim().take(160)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Judul agenda wajib diisi."))
        var docPath = "users/unauthenticated/calendar_events"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "calendar_events").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "date" to date.take(20),
                    "timeSlot" to timeSlot.take(30),
                    "category" to category.trim().take(50).ifBlank { "Agenda" },
                    "notes" to notes.take(2000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCalendarEvent(eventId: String): Result<Unit> {
        var docPath = "users/unauthenticated/calendar_events/$eventId"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "calendar_events").document(eventId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Personal Wishes (Wish Tree) ---
    suspend fun createWish(
        title: String,
        notes: String,
        leafX: Double,
        leafY: Double
    ): Result<String> {
        val cleanTitle = title.trim().take(160)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Harapan wajib diisi."))
        var docPath = "users/unauthenticated/personal_wishes"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "personal_wishes").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "notes" to notes.take(3000),
                    "status" to WishStatus.IN_PROGRESS.name,
                    "reflections" to emptyList<String>(),
                    "leafX" to leafX.coerceIn(0.12, 0.88),
                    "leafY" to leafY.coerceIn(0.12, 0.62),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateWish(
        wishId: String,
        status: WishStatus,
        notes: String,
        reflections: List<String>
    ): Result<Unit> {
        var docPath = "users/unauthenticated/personal_wishes/$wishId"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "personal_wishes").document(wishId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "notes" to notes.take(3000),
                    "reflections" to reflections.take(50),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWish(wishId: String): Result<Unit> {
        var docPath = "users/unauthenticated/personal_wishes/$wishId"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "personal_wishes").document(wishId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Focus Sessions ---
    suspend fun logFocusSession(date: String, durationMinutes: Int, topic: String): Result<String> {
        var docPath = "users/unauthenticated/focus_sessions"
        return try {
            val uid = requireUserId()
            val docRef = userCollection(uid, "focus_sessions").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "date" to date.take(20),
                    "durationMinutes" to durationMinutes.coerceIn(1, 720),
                    "topic" to topic.trim().take(140),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
