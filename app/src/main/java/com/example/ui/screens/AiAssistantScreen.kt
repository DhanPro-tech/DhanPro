package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessageItem
import com.example.data.model.ChatSessionItem
import com.example.data.model.WorkspaceFolder
import com.example.ui.AiStreamState
import com.example.ui.components.BentoCard
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SecondaryActionButton
import com.example.ui.theme.DhanProTheme
import com.example.ui.theme.TabularMonoSmall
import com.example.util.WorkspaceDateUtils

private data class QuickPromptItem(
    val title: String,
    val subtitle: String,
    val prompt: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantScreen(
    sessions: List<ChatSessionItem>,
    allMessages: List<ChatMessageItem>,
    activeSessionId: String?,
    streamState: AiStreamState,
    isConvertingToRoadmap: Boolean,
    noteFolders: List<WorkspaceFolder>,
    roadmapFolders: List<WorkspaceFolder>,
    onSelectSession: (String?) -> Unit,
    onNewChat: () -> Unit,
    onDeleteSession: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onSaveReplyToNotes: (String, String, String) -> Unit,
    onConvertReplyToRoadmap: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }
    var replyToSaveAsNote by remember { mutableStateOf<String?>(null) }
    var replyToConvertRoadmap by remember { mutableStateOf<String?>(null) }

    val sessionMessages = remember(allMessages, activeSessionId) {
        if (activeSessionId == null) emptyList()
        else allMessages.filter { it.sessionId == activeSessionId }.sortedBy { it.orderIndex }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(sessionMessages.size, streamState) {
        if (sessionMessages.isNotEmpty()) {
            listState.animateScrollToItem(sessionMessages.size - 1)
        }
    }

    val quickPrompts = remember {
        listOf(
            QuickPromptItem(
                title = "Susun Roadmap",
                subtitle = "Buat jalur belajar bertahap",
                prompt = "Susun learning roadmap 6 tahap yang terstruktur untuk menguasai arsitektur aplikasi modern beserta daftar sub-materi praktiknya.",
                icon = Icons.Outlined.AccountTree
            ),
            QuickPromptItem(
                title = "Rapikan Catatan",
                subtitle = "Strukturkan ringkasan rapi",
                prompt = "Bantu saya merapikan catatan belajar menjadi poin inti, ringkasan 3 kalimat, dan checklist evaluasi.",
                icon = Icons.Outlined.Description
            ),
            QuickPromptItem(
                title = "Jadwal Fokus",
                subtitle = "Blok waktu deep work harian",
                prompt = "Buatkan jadwal fokus deep work harian 3 blok waktu (pagi, siang, sore) dengan teknik Pomodoro 45/10 menit.",
                icon = Icons.Outlined.Schedule
            ),
            QuickPromptItem(
                title = "Latihan Konsep",
                subtitle = "Uji pemahaman aktif",
                prompt = "Berikan 5 pertanyaan latihan konsep bertingkat (dasar sampai studi kasus) untuk melatih pemahaman materi saya.",
                icon = Icons.Outlined.Quiz
            )
        )
    }

    val isBusy = streamState is AiStreamState.Loading || streamState is AiStreamState.Streaming

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Action Bar (History + Neutral Outline Chat Baru)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SecondaryActionButton(
                text = "Riwayat (${sessions.size})",
                icon = Icons.Outlined.History,
                onClick = { showHistorySheet = true },
                modifier = Modifier.testTag("ai_history_button")
            )
            SecondaryActionButton(
                text = "Chat Baru",
                icon = Icons.Outlined.AddComment,
                onClick = onNewChat,
                modifier = Modifier.testTag("ai_new_chat_button")
            )
        }

        if (isConvertingToRoadmap) {
            BentoCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Menyusun node-node Learning Roadmap terstruktur dengan Gemini...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Main Chat Area (Zero 3D glowing orb — clean architectural typography + 2x2 quick prompts)
        if (sessionMessages.isEmpty() && streamState !is AiStreamState.Loading && streamState !is AiStreamState.Streaming) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                item {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = "Asisten Produktivitas Pribadi",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Tanyakan apa saja untuk menyusun roadmap belajar, merapikan catatan, atau merancang sesi fokus. Setiap balasan dapat langsung disimpan ke Notes atau dikonversi menjadi Roadmap.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DhanProTheme.colors.textSecondary
                        )
                    }
                }

                // 2x2 Grid of Quick Prompt Cards with solid neutral 1dp borders
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (rowIndex in 0 until 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                for (colIndex in 0 until 2) {
                                    val card = quickPrompts[rowIndex * 2 + colIndex]
                                    BentoCard(
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("quick_prompt_${rowIndex * 2 + colIndex}"),
                                        contentPadding = PaddingValues(14.dp),
                                        onClick = { onSendMessage(card.prompt) }
                                    ) {
                                        Icon(
                                            imageVector = card.icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = card.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = card.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DhanProTheme.colors.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(sessionMessages, key = { it.id }) { msg ->
                    val isUser = msg.role == "USER"
                    ChatMessageCard(
                        isUser = isUser,
                        content = msg.content,
                        onSaveToNotes = { replyToSaveAsNote = msg.content },
                        onConvertToRoadmap = { replyToConvertRoadmap = msg.content }
                    )
                }

                when (streamState) {
                    is AiStreamState.Loading -> {
                        item {
                            BentoCard(contentPadding = PaddingValues(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text(
                                        text = "Menyusun jawaban...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DhanProTheme.colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                    is AiStreamState.Streaming -> {
                        item {
                            ChatMessageCard(
                                isUser = false,
                                content = streamState.partialText,
                                showActions = false,
                                onSaveToNotes = {},
                                onConvertToRoadmap = {}
                            )
                        }
                    }
                    is AiStreamState.Error -> {
                        item {
                            BentoCard(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Text(
                                    text = streamState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                    AiStreamState.Idle -> Unit
                }
            }
        }

        // Bottom Message Input Composer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Tulis pertanyaan atau topik belajarmu...") },
                maxLines = 4,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_prompt_input")
            )
            PrimaryActionButton(
                text = "Kirim",
                icon = Icons.AutoMirrored.Rounded.Send,
                enabled = !isBusy && inputText.trim().isNotEmpty(),
                onClick = {
                    val prompt = inputText.trim()
                    inputText = ""
                    onSendMessage(prompt)
                },
                modifier = Modifier.testTag("ai_send_button")
            )
        }
    }

    // Chat History Sheet
    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Riwayat Chat", style = MaterialTheme.typography.titleLarge)
                    SecondaryActionButton(
                        text = "Chat Baru",
                        icon = Icons.Outlined.AddComment,
                        onClick = {
                            onNewChat()
                            showHistorySheet = false
                        }
                    )
                }

                if (sessions.isEmpty()) {
                    Text(
                        text = "Belum ada riwayat percakapan tersimpan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DhanProTheme.colors.textSecondary,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    sessions.sortedByDescending { it.updatedAt?.seconds ?: 0L }.forEach { session ->
                        val active = session.id == activeSessionId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) MaterialTheme.colorScheme.primaryContainer else DhanProTheme.colors.subtleSurface)
                                .border(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else DhanProTheme.colors.border,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    onSelectSession(session.id)
                                    showHistorySheet = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = WorkspaceDateUtils.formatShortDate(session.updatedAt?.toDate()?.time),
                                    style = TabularMonoSmall,
                                    color = DhanProTheme.colors.textSecondary
                                )
                            }
                            IconButton(onClick = { onDeleteSession(session.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Hapus Sesi",
                                    tint = DhanProTheme.colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // Dialog 1: Save AI Reply to Notes
    replyToSaveAsNote?.let { replyText ->
        SaveAiTargetDialog(
            dialogTitle = "Simpan Balasan ke Notes",
            titleLabel = "Judul Catatan",
            defaultTitle = replyText.lines().firstOrNull()?.replace("#", "")?.trim()?.take(60)
                ?: "Catatan AI",
            folders = noteFolders,
            confirmLabel = "Simpan ke Notes",
            onDismiss = { replyToSaveAsNote = null },
            onConfirm = { folderId, title ->
                onSaveReplyToNotes(replyText, folderId, title)
                replyToSaveAsNote = null
            }
        )
    }

    // Dialog 2: Convert AI Reply to Learning Roadmap
    replyToConvertRoadmap?.let { replyText ->
        SaveAiTargetDialog(
            dialogTitle = "Konversi Balasan ke Roadmap",
            titleLabel = "Judul Roadmap Baru",
            defaultTitle = replyText.lines().firstOrNull()?.replace("#", "")?.trim()?.take(60)
                ?: "Roadmap dari AI",
            folders = roadmapFolders,
            confirmLabel = "Jadikan Roadmap",
            onDismiss = { replyToConvertRoadmap = null },
            onConfirm = { folderId, title ->
                onConvertReplyToRoadmap(replyText, folderId, title)
                replyToConvertRoadmap = null
            }
        )
    }
}

@Composable
private fun ChatMessageCard(
    isUser: Boolean,
    content: String,
    showActions: Boolean = true,
    onSaveToNotes: () -> Unit,
    onConvertToRoadmap: () -> Unit
) {
    val bgColor = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val borderColor = if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else DhanProTheme.colors.border

    BentoCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = bgColor,
        borderColor = borderColor,
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(
            text = if (isUser) "Anda" else "DhanPro AI",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (isUser) MaterialTheme.colorScheme.primary else DhanProTheme.colors.textSecondary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = content,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (!isUser && showActions) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SecondaryActionButton(
                    text = "Simpan ke Notes",
                    icon = Icons.Outlined.BookmarkAdd,
                    onClick = onSaveToNotes,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_save_to_notes_button")
                )
                SecondaryActionButton(
                    text = "Jadikan Roadmap",
                    icon = Icons.Outlined.AccountTree,
                    onClick = onConvertToRoadmap,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_convert_to_roadmap_button")
                )
            }
        }
    }
}

@Composable
private fun SaveAiTargetDialog(
    dialogTitle: String,
    titleLabel: String,
    defaultTitle: String,
    folders: List<WorkspaceFolder>,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var title by remember { mutableStateOf(defaultTitle) }
    var selectedFolderId by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text(titleLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Pilih Folder Tujuan", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val noneSelected = selectedFolderId.isBlank()
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (noneSelected) MaterialTheme.colorScheme.primaryContainer else DhanProTheme.colors.subtleSurface)
                            .clickable { selectedFolderId = "" }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text("Semua (Tanpa Folder)", style = MaterialTheme.typography.labelMedium)
                    }
                    folders.forEach { folder ->
                        val active = selectedFolderId == folder.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) MaterialTheme.colorScheme.primaryContainer else DhanProTheme.colors.subtleSurface)
                                .clickable { selectedFolderId = folder.id }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(folder.name, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            PrimaryActionButton(
                text = confirmLabel,
                enabled = title.trim().isNotEmpty(),
                onClick = { onConfirm(selectedFolderId, title.trim()) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
