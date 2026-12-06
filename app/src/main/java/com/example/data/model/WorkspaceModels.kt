package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StorageMode(val label: String, val badgeText: String) {
    FIREBASE("Firebase Cloud", "Cloud Sinkron"),
    SUPABASE("Supabase Cloud", "Supabase Aktif"),
    LOCAL("Lokal Offline", "Mode Lokal")
}

enum class AiProviderMode(val label: String) {
    FIREBASE_AI_LOGIC("Firebase AI Logic (Otomatis)"),
    CUSTOM_GEMINI_KEY("Gemini API Key Pribadi")
}

enum class RoadmapNodeStatus(val label: String) {
    NOT_STARTED("Belum Mulai"),
    IN_PROGRESS("Sedang Dipelajari"),
    COMPLETED("Selesai");

    companion object {
        fun safeValueOf(raw: String?): RoadmapNodeStatus =
            entries.firstOrNull { it.name == raw } ?: NOT_STARTED
    }
}

enum class TodoPriority(val label: String) {
    LOW("Rendah"),
    MEDIUM("Sedang"),
    HIGH("Tinggi");

    companion object {
        fun safeValueOf(raw: String?): TodoPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class WishStatus(val label: String) {
    IN_PROGRESS("Sedang Diusahakan"),
    ACHIEVED("Sudah Tercapai");

    companion object {
        fun safeValueOf(raw: String?): WishStatus =
            entries.firstOrNull { it.name == raw } ?: IN_PROGRESS
    }
}

enum class NotePaperColor(val label: String) {
    WHITE("Putih Bersih"),
    CREAM("Krem Hangat"),
    MINT("Mint Lembut"),
    INDIGO("Indigo Pucat"),
    SAND("Pasir Hangat");

    companion object {
        fun safeValueOf(raw: String?): NotePaperColor =
            entries.firstOrNull { it.name == raw } ?: WHITE
    }
}

enum class MindMapAccent(val label: String) {
    INDIGO("Indigo"),
    EMERALD("Emerald"),
    AMBER("Amber"),
    SLATE("Slate"),
    ROSE("Rose");

    companion object {
        fun safeValueOf(raw: String?): MindMapAccent =
            entries.firstOrNull { it.name == raw } ?: INDIGO
    }
}

@Keep
@IgnoreExtraProperties
data class ChecklistItem(
    val id: String = "",
    val text: String = "",
    val checked: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "text" to text,
        "checked" to checked
    )
}

@Keep
@IgnoreExtraProperties
data class WorkspaceFolder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoadmapItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val folderId: String = "",
    val title: String = "",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoadmapNodeItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roadmapId: String = "",
    val parentId: String = "",
    val title: String = "",
    val status: String = RoadmapNodeStatus.NOT_STARTED.name,
    val notes: String = "",
    val summary: String = "",
    val referenceLinks: List<String> = emptyList(),
    val checklist: List<ChecklistItem> = emptyList(),
    val milestoneDate: String = "",
    val orderIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): RoadmapNodeStatus = RoadmapNodeStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class RoadmapEdgeItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roadmapId: String = "",
    val sourceNodeId: String = "",
    val targetNodeId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MindMapNode(
    val id: String = "",
    val parentId: String = "",
    val text: String = "",
    val color: String = MindMapAccent.INDIGO.name,
    val x: Double = 0.5,
    val y: Double = 0.5
) {
    fun accentEnum(): MindMapAccent = MindMapAccent.safeValueOf(color)

    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "parentId" to parentId,
        "text" to text,
        "color" to color,
        "x" to x,
        "y" to y
    )
}

@Keep
@IgnoreExtraProperties
data class MindMapItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val folderId: String = "",
    val title: String = "",
    val nodes: List<MindMapNode> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoteItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val folderId: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = "Umum",
    val paperColor: String = NotePaperColor.WHITE.name,
    val pinned: Boolean = false,
    val checklist: List<ChecklistItem> = emptyList(),
    val photoUris: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun paperColorEnum(): NotePaperColor = NotePaperColor.safeValueOf(paperColor)
}

@Keep
@IgnoreExtraProperties
data class ChatSessionItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessageItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sessionId: String = "",
    val role: String = "USER",
    val content: String = "",
    val orderIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TodoItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String = "",
    val dueDate: String = "",
    val timeSlot: String = "",
    val category: String = "Umum",
    val priority: String = TodoPriority.MEDIUM.name,
    val reminderTime: String = "",
    val completed: Boolean = false,
    val completedDate: String = "",
    val focusMinutes: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun priorityEnum(): TodoPriority = TodoPriority.safeValueOf(priority)
}

@Keep
@IgnoreExtraProperties
data class CalendarEventItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val date: String = "",
    val timeSlot: String = "",
    val category: String = "Agenda",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PersonalWishItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String = "",
    val status: String = WishStatus.IN_PROGRESS.name,
    val reflections: List<String> = emptyList(),
    val leafX: Double = 0.5,
    val leafY: Double = 0.35,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): WishStatus = WishStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class FocusSessionItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val durationMinutes: Int = 25,
    val topic: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
