package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.model.ChecklistItem
import com.example.data.model.NoteItem
import com.example.data.model.NotePaperColor
import com.example.data.model.WorkspaceFolder
import com.example.ui.components.BentoCard
import com.example.ui.components.EmptyWorkspaceState
import com.example.ui.components.FolderManagerBar
import com.example.ui.components.FolderUiItem
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SecondaryActionButton
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DhanProTheme
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.PaperCreamDark
import com.example.ui.theme.PaperCreamLight
import com.example.ui.theme.PaperIndigoDark
import com.example.ui.theme.PaperIndigoLight
import com.example.ui.theme.PaperMintDark
import com.example.ui.theme.PaperMintLight
import com.example.ui.theme.PaperSandDark
import com.example.ui.theme.PaperSandLight
import com.example.ui.theme.PaperWhiteDark
import com.example.ui.theme.PaperWhiteLight
import com.example.ui.theme.TabularMonoSmall
import com.example.util.WorkspaceDateUtils
import java.util.UUID

private sealed interface NoteScreenMode {
    data object List : NoteScreenMode
    data class Reader(val noteId: String) : NoteScreenMode
    data class Editor(val existingNote: NoteItem?) : NoteScreenMode
}

@Composable
fun NotesScreen(
    folders: List<WorkspaceFolder>,
    notes: List<NoteItem>,
    startInNewEditor: Boolean,
    onConsumedStartInNewEditor: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onSaveNote: (String?, String, String, String, String, NotePaperColor, Boolean, List<ChecklistItem>, List<String>, (String) -> Unit) -> Unit,
    onTogglePin: (String, Boolean) -> Unit,
    onUpdateChecklist: (String, List<ChecklistItem>) -> Unit,
    onDeleteNote: (String) -> Unit,
    onPersistPickedPhotos: (List<Uri>, (List<String>) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var mode by remember {
        mutableStateOf<NoteScreenMode>(
            if (startInNewEditor) {
                onConsumedStartInNewEditor()
                NoteScreenMode.Editor(null)
            } else NoteScreenMode.List
        )
    }

    when (val currentMode = mode) {
        is NoteScreenMode.Reader -> {
            BackHandler { mode = NoteScreenMode.List }
            val note = notes.firstOrNull { it.id == currentMode.noteId }
            if (note == null) {
                mode = NoteScreenMode.List
            } else {
                FullNoteReaderView(
                    note = note,
                    folderName = folders.firstOrNull { it.id == note.folderId }?.name,
                    onBack = { mode = NoteScreenMode.List },
                    onEdit = { mode = NoteScreenMode.Editor(note) },
                    onTogglePin = { onTogglePin(note.id, !note.pinned) },
                    onToggleChecklistItem = { idx, checked ->
                        val updated = note.checklist.toMutableList().apply {
                            this[idx] = this[idx].copy(checked = checked)
                        }
                        onUpdateChecklist(note.id, updated)
                    },
                    onDelete = {
                        onDeleteNote(note.id)
                        mode = NoteScreenMode.List
                    },
                    modifier = modifier
                )
            }
            return
        }
        is NoteScreenMode.Editor -> {
            BackHandler { mode = NoteScreenMode.List }
            SpaciousNoteEditorView(
                existingNote = currentMode.existingNote,
                folders = folders,
                defaultFolderId = selectedFolderId.orEmpty(),
                onBack = { mode = NoteScreenMode.List },
                onPersistPickedPhotos = onPersistPickedPhotos,
                onSave = { existingId, folderId, title, content, category, paperColor, pinned, checklist, photos ->
                    onSaveNote(
                        existingId, folderId, title, content, category, paperColor, pinned, checklist, photos
                    ) { savedId ->
                        mode = NoteScreenMode.Reader(savedId)
                    }
                },
                modifier = modifier
            )
            return
        }
        NoteScreenMode.List -> Unit
    }

    val filteredNotes = remember(notes, selectedFolderId, searchQuery) {
        val q = searchQuery.trim().lowercase()
        notes.filter { note ->
            val matchFolder = selectedFolderId == null || note.folderId == selectedFolderId
            val matchSearch = q.isEmpty() ||
                note.title.lowercase().contains(q) ||
                note.content.lowercase().contains(q) ||
                note.category.lowercase().contains(q)
            matchFolder && matchSearch
        }.sortedWith(
            compareByDescending<NoteItem> { it.pinned }
                .thenByDescending { it.updatedAt?.seconds ?: 0L }
        )
    }

    val pinnedNotes = remember(filteredNotes) { filteredNotes.filter { it.pinned } }
    val regularNotes = remember(filteredNotes) { filteredNotes.filterNot { it.pinned } }

    val folderUiItems = remember(folders, notes) {
        folders.map { f -> FolderUiItem(f.id, f.name, notes.count { it.folderId == f.id }) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Notes",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Notebook pribadi dengan foto & checklist",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DhanProTheme.colors.textSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                PrimaryActionButton(
                    text = "Tulis Catatan",
                    icon = Icons.Rounded.Add,
                    onClick = { mode = NoteScreenMode.Editor(null) },
                    modifier = Modifier.testTag("create_note_button")
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari judul, isi, atau kategori catatan...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Bersihkan pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("notes_search_input")
            )
        }

        item {
            FolderManagerBar(
                allLabel = "Semua Catatan",
                totalCount = notes.size,
                folders = folderUiItems,
                selectedFolderId = selectedFolderId,
                onSelectFolder = { selectedFolderId = it },
                onCreateFolder = onCreateFolder,
                onRenameFolder = onRenameFolder,
                onDeleteFolder = onDeleteFolder
            )
        }

        if (filteredNotes.isEmpty()) {
            item {
                EmptyWorkspaceState(
                    icon = Icons.Outlined.Description,
                    title = if (searchQuery.isNotBlank()) "Catatan Tidak Ditemukan" else "Belum Ada Catatan",
                    description = "Simpan ide, ringkasan belajar, foto papan tulis, atau checklist harian dalam tampilan notebook yang rapi.",
                    actionLabel = "Tulis Catatan Pertama",
                    actionIcon = Icons.Rounded.Add,
                    onAction = { mode = NoteScreenMode.Editor(null) },
                    usePrimaryCta = false
                )
            }
        } else {
            if (pinnedNotes.isNotEmpty()) {
                item {
                    Text(
                        text = "Disematkan",
                        style = MaterialTheme.typography.labelLarge,
                        color = DhanProTheme.colors.textSecondary
                    )
                }
                items(pinnedNotes, key = { "pin_${it.id}" }) { note ->
                    NotebookCard(
                        note = note,
                        folderName = folders.firstOrNull { it.id == note.folderId }?.name,
                        onOpen = { mode = NoteScreenMode.Reader(note.id) },
                        onTogglePin = { onTogglePin(note.id, !note.pinned) }
                    )
                }
            }

            if (regularNotes.isNotEmpty()) {
                if (pinnedNotes.isNotEmpty()) {
                    item {
                        Text(
                            text = "Semua Catatan",
                            style = MaterialTheme.typography.labelLarge,
                            color = DhanProTheme.colors.textSecondary
                        )
                    }
                }
                items(regularNotes, key = { it.id }) { note ->
                    NotebookCard(
                        note = note,
                        folderName = folders.firstOrNull { it.id == note.folderId }?.name,
                        onOpen = { mode = NoteScreenMode.Reader(note.id) },
                        onTogglePin = { onTogglePin(note.id, !note.pinned) }
                    )
                }
            }
        }
    }
}

@Composable
private fun paperColorValue(paper: NotePaperColor): Color {
    val isDark = DhanProTheme.colors.isDark
    return when (paper) {
        NotePaperColor.WHITE -> if (isDark) PaperWhiteDark else PaperWhiteLight
        NotePaperColor.CREAM -> if (isDark) PaperCreamDark else PaperCreamLight
        NotePaperColor.MINT -> if (isDark) PaperMintDark else PaperMintLight
        NotePaperColor.INDIGO -> if (isDark) PaperIndigoDark else PaperIndigoLight
        NotePaperColor.SAND -> if (isDark) PaperSandDark else PaperSandLight
    }
}

@Composable
private fun NotebookCard(
    note: NoteItem,
    folderName: String?,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit
) {
    val cardBg = paperColorValue(note.paperColorEnum())
    BentoCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("note_card_${note.id}"),
        containerColor = cardBg,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(18.dp),
        onClick = onOpen
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (note.category.isNotBlank()) {
                        StatusBadge(
                            text = note.category,
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (folderName != null) {
                        StatusBadge(
                            text = folderName,
                            containerColor = DhanProTheme.colors.inkPill,
                            contentColor = DhanProTheme.colors.onInkPill
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onTogglePin) {
                Icon(
                    imageVector = if (note.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                    contentDescription = if (note.pinned) "Lepas Sematan" else "Sematkan Catatan",
                    tint = if (note.pinned) MaterialTheme.colorScheme.primary else DhanProTheme.colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (note.content.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = note.content,
                style = MaterialTheme.typography.bodyMedium,
                color = DhanProTheme.colors.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (note.checklist.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            val done = note.checklist.count { it.checked }
            StatusBadge(
                text = "Checklist $done/${note.checklist.size}",
                containerColor = DhanProTheme.colors.pastelMint,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                dotColor = EmeraldSuccess
            )
        }

        if (note.photoUris.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                note.photoUris.take(4).forEach { uri ->
                    AsyncImage(
                        model = uri,
                        contentDescription = "Lampiran foto catatan",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, DhanProTheme.colors.border, RoundedCornerShape(14.dp))
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = WorkspaceDateUtils.formatShortDate(note.updatedAt?.toDate()?.time),
            style = TabularMonoSmall,
            color = DhanProTheme.colors.textSecondary
        )
    }
}

@Composable
private fun FullNoteReaderView(
    note: NoteItem,
    folderName: String?,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleChecklistItem: (Int, Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var fullScreenPhoto by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SecondaryActionButton(
                text = "Kembali",
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                onClick = onBack,
                modifier = Modifier.testTag("note_reader_back_button")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onTogglePin) {
                    Icon(
                        imageVector = if (note.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        contentDescription = "Pin",
                        tint = if (note.pinned) MaterialTheme.colorScheme.primary else DhanProTheme.colors.textSecondary
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Hapus Catatan",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                PrimaryActionButton(
                    text = "Edit Catatan",
                    icon = Icons.Outlined.Edit,
                    onClick = onEdit,
                    modifier = Modifier.testTag("note_reader_edit_button")
                )
            }
        }

        BentoCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = paperColorValue(note.paperColorEnum()),
            contentPadding = PaddingValues(20.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(
                    text = note.category.ifBlank { "Umum" },
                    containerColor = DhanProTheme.colors.subtleSurface,
                    contentColor = DhanProTheme.colors.textSecondary
                )
                if (folderName != null) {
                    StatusBadge(
                        text = folderName,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = note.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Diperbarui ${WorkspaceDateUtils.formatShortDate(note.updatedAt?.toDate()?.time)}",
                style = TabularMonoSmall,
                color = DhanProTheme.colors.textSecondary
            )

            if (note.content.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = note.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (note.checklist.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Checklist",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                note.checklist.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleChecklistItem(idx, !item.checked) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = item.checked,
                            onCheckedChange = { onToggleChecklistItem(idx, it) },
                            colors = CheckboxDefaults.colors(checkedColor = EmeraldSuccess)
                        )
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (item.checked) DhanProTheme.colors.textSecondary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (note.photoUris.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Lampiran Foto (${note.photoUris.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    note.photoUris.forEach { uri ->
                        AsyncImage(
                            model = uri,
                            contentDescription = "Foto lampiran ukuran penuh",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, DhanProTheme.colors.border, RoundedCornerShape(10.dp))
                                .clickable { fullScreenPhoto = uri }
                        )
                    }
                }
            }
        }
    }

    fullScreenPhoto?.let { photoUri ->
        Dialog(onDismissRequest = { fullScreenPhoto = null }) {
            BentoCard(contentPadding = PaddingValues(8.dp)) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = "Pratinjau foto penuh",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }
        }
    }
}

@Composable
private fun SpaciousNoteEditorView(
    existingNote: NoteItem?,
    folders: List<WorkspaceFolder>,
    defaultFolderId: String,
    onBack: () -> Unit,
    onPersistPickedPhotos: (List<Uri>, (List<String>) -> Unit) -> Unit,
    onSave: (String?, String, String, String, String, NotePaperColor, Boolean, List<ChecklistItem>, List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    var title by remember { mutableStateOf(existingNote?.title.orEmpty()) }
    var content by remember { mutableStateOf(existingNote?.content.orEmpty()) }
    var category by remember { mutableStateOf(existingNote?.category ?: "Belajar") }
    var folderId by remember { mutableStateOf(existingNote?.folderId ?: defaultFolderId) }
    var paperColor by remember { mutableStateOf(existingNote?.paperColorEnum() ?: NotePaperColor.WHITE) }
    var pinned by remember { mutableStateOf(existingNote?.pinned ?: false) }
    var checklist by remember { mutableStateOf(existingNote?.checklist ?: emptyList()) }
    var newChecklistInput by remember { mutableStateOf("") }
    var photoUris by remember { mutableStateOf(existingNote?.photoUris ?: emptyList()) }

    // Zero-permission Android Photo Picker (Google Play Policy compliant!)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onPersistPickedPhotos(uris) { savedPaths ->
                photoUris = (photoUris + savedPaths).take(20)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SecondaryActionButton(
                text = "Batal",
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                onClick = onBack
            )
            PrimaryActionButton(
                text = "Simpan Catatan",
                enabled = title.trim().isNotEmpty() || content.trim().isNotEmpty(),
                onClick = {
                    onSave(
                        existingNote?.id,
                        folderId,
                        title.trim(),
                        content,
                        category.trim(),
                        paperColor,
                        pinned,
                        checklist,
                        photoUris
                    )
                },
                modifier = Modifier.testTag("save_note_button")
            )
        }

        BentoCard(
            containerColor = paperColorValue(paperColor),
            contentPadding = PaddingValues(16.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 160) title = it },
                label = { Text("Judul Catatan") },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_title_input")
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = category,
                onValueChange = { if (it.length <= 60) category = it },
                label = { Text("Kategori") },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))

            // Folder selector
            if (folders.isNotEmpty()) {
                Text("Folder", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val noneSelected = folderId.isBlank()
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (noneSelected) MaterialTheme.colorScheme.primaryContainer else DhanProTheme.colors.subtleSurface)
                            .clickable { folderId = "" }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Tanpa Folder", style = MaterialTheme.typography.labelMedium)
                    }
                    folders.forEach { f ->
                        val active = folderId == f.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) MaterialTheme.colorScheme.primaryContainer else DhanProTheme.colors.subtleSurface)
                                .clickable { folderId = f.id }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(f.name, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            // Paper color picker
            Text("Warna Kertas Notebook", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NotePaperColor.entries.forEach { pc ->
                    val active = paperColor == pc
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(paperColorValue(pc))
                            .border(
                                width = if (active) 2.5.dp else 1.dp,
                                color = if (active) MaterialTheme.colorScheme.primary else DhanProTheme.colors.border,
                                shape = CircleShape
                            )
                            .clickable { paperColor = pc }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Spacious writing area (min 340.dp!)
            OutlinedTextField(
                value = content,
                onValueChange = { if (it.length <= 20000) content = it },
                label = { Text("Isi Catatan") },
                placeholder = { Text("Tulis catatan lengkap, ide, atau rangkuman materi di sini...") },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 340.dp)
                    .testTag("note_content_input")
            )

            Spacer(Modifier.height(14.dp))

            // Dynamic Checklist builder
            Text("Checklist Dinamis", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            checklist.forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = item.checked,
                        onCheckedChange = { c ->
                            checklist = checklist.toMutableList().apply { this[idx] = item.copy(checked = c) }
                        }
                    )
                    Text(item.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { checklist = checklist.toMutableList().apply { removeAt(idx) } }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Hapus checklist", modifier = Modifier.size(16.dp))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newChecklistInput,
                    onValueChange = { newChecklistInput = it },
                    placeholder = { Text("Tambah item checklist...") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                )
                SecondaryActionButton(
                    text = "Tambah",
                    onClick = {
                        val trimmed = newChecklistInput.trim()
                        if (trimmed.isNotEmpty()) {
                            checklist = checklist + ChecklistItem(
                                id = UUID.randomUUID().toString().take(8),
                                text = trimmed,
                                checked = false
                            )
                            newChecklistInput = ""
                        }
                    }
                )
            }

            Spacer(Modifier.height(14.dp))

            // Multi-Photo Attachment via Android Photo Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Lampiran Foto (${photoUris.size})", style = MaterialTheme.typography.labelLarge)
                SecondaryActionButton(
                    text = "Upload Foto",
                    icon = Icons.Outlined.AddPhotoAlternate,
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("note_upload_photo_button")
                )
            }

            if (photoUris.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    photoUris.forEachIndexed { idx, uri ->
                        Box(modifier = Modifier.size(80.dp)) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Foto terlampir",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, DhanProTheme.colors.border, RoundedCornerShape(8.dp))
                            )
                            IconButton(
                                onClick = { photoUris = photoUris.toMutableList().apply { removeAt(idx) } },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(24.dp)
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), CircleShape)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus foto", modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
