package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.model.MindMapAccent
import com.example.data.model.MindMapItem
import com.example.data.model.MindMapNode
import com.example.data.model.WorkspaceFolder
import com.example.ui.components.BentoCard
import com.example.ui.components.EmptyWorkspaceState
import com.example.ui.components.FolderManagerBar
import com.example.ui.components.FolderUiItem
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SecondaryActionButton
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.DhanProTheme
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.RoseError
import com.example.ui.theme.TabularMonoSmall
import com.example.util.WorkspaceDateUtils
import java.util.UUID
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun MindMapScreen(
    folders: List<WorkspaceFolder>,
    mindMaps: List<MindMapItem>,
    onCreateFolder: (String) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onCreateMindMap: (String, String, (String) -> Unit) -> Unit,
    onSaveMindMapNodes: (String, String, List<MindMapNode>) -> Unit,
    onDeleteMindMap: (String) -> Unit,
    onConvertBranchToTodo: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var activeMindMapId by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val activeMindMap = remember(activeMindMapId, mindMaps) {
        mindMaps.firstOrNull { it.id == activeMindMapId }
    }

    if (activeMindMap != null) {
        BackHandler { activeMindMapId = null }
        MindMapCanvasEditor(
            mindMap = activeMindMap,
            onBack = { activeMindMapId = null },
            onSaveNodes = { updatedNodes ->
                onSaveMindMapNodes(activeMindMap.id, activeMindMap.title, updatedNodes)
            },
            onConvertBranchToTodo = { branchText ->
                onConvertBranchToTodo(branchText, activeMindMap.title)
            },
            modifier = modifier
        )
        return
    }

    val filteredMaps = remember(mindMaps, selectedFolderId) {
        if (selectedFolderId == null) mindMaps else mindMaps.filter { it.folderId == selectedFolderId }
    }
    val folderUiItems = remember(folders, mindMaps) {
        folders.map { f ->
            FolderUiItem(f.id, f.name, mindMaps.count { it.folderId == f.id })
        }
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
                        text = "Mind Mapping",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Folder khusus peta pikiran & cabang ide",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DhanProTheme.colors.textSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                PrimaryActionButton(
                    text = "Mind Map Baru",
                    icon = Icons.Rounded.Add,
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("create_mindmap_button")
                )
            }
        }

        item {
            FolderManagerBar(
                allLabel = "Semua",
                totalCount = mindMaps.size,
                folders = folderUiItems,
                selectedFolderId = selectedFolderId,
                onSelectFolder = { selectedFolderId = it },
                onCreateFolder = onCreateFolder,
                onRenameFolder = onRenameFolder,
                onDeleteFolder = onDeleteFolder
            )
        }

        if (filteredMaps.isEmpty()) {
            item {
                EmptyWorkspaceState(
                    icon = Icons.Outlined.Hub,
                    title = "Belum Ada Mind Map",
                    description = "Petakan cabang ide dari topik utama lalu konversi langsung menjadi tugas terjadwal.",
                    actionLabel = "Buat Mind Map Baru",
                    actionIcon = Icons.Rounded.Add,
                    onAction = { showCreateDialog = true },
                    usePrimaryCta = false
                )
            }
        } else {
            items(filteredMaps, key = { it.id }) { mm ->
                val folderName = folders.firstOrNull { it.id == mm.folderId }?.name
                BentoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mindmap_card_${mm.id}"),
                    onClick = { activeMindMapId = mm.id }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (folderName != null) {
                                StatusBadge(
                                    text = folderName,
                                    containerColor = DhanProTheme.colors.subtleSurface,
                                    contentColor = DhanProTheme.colors.textSecondary
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                            Text(
                                text = mm.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${mm.nodes.size} cabang • Diperbarui ${WorkspaceDateUtils.formatShortDate(mm.updatedAt?.toDate()?.time)}",
                                style = TabularMonoSmall,
                                color = DhanProTheme.colors.textSecondary
                            )
                        }
                        IconButton(onClick = { onDeleteMindMap(mm.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Hapus Mind Map",
                                tint = DhanProTheme.colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var newTitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Buat Mind Map Baru") },
            text = {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { if (it.length <= 120) newTitle = it },
                    label = { Text("Topik Utama") },
                    placeholder = { Text("Contoh: Arsitektur Produk 2026") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                PrimaryActionButton(
                    text = "Buat",
                    enabled = newTitle.trim().isNotEmpty(),
                    onClick = {
                        onCreateMindMap(selectedFolderId.orEmpty(), newTitle.trim()) { id ->
                            activeMindMapId = id
                        }
                        showCreateDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun MindMapCanvasEditor(
    mindMap: MindMapItem,
    onBack: () -> Unit,
    onSaveNodes: (List<MindMapNode>) -> Unit,
    onConvertBranchToTodo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var nodes by remember(mindMap.id, mindMap.nodes) { mutableStateOf(mindMap.nodes) }
    var selectedNodeId by remember(mindMap.id) { mutableStateOf(mindMap.nodes.firstOrNull()?.id) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    val selectedNode = nodes.firstOrNull { it.id == selectedNodeId }
    var editText by remember(selectedNode?.id, selectedNode?.text) {
        mutableStateOf(selectedNode?.text.orEmpty())
    }

    fun accentToColor(accent: MindMapAccent): Color = when (accent) {
        MindMapAccent.INDIGO -> IndigoPrimary
        MindMapAccent.EMERALD -> EmeraldSuccess
        MindMapAccent.AMBER -> AmberWarning
        MindMapAccent.SLATE -> Color(0xFF64748B)
        MindMapAccent.ROSE -> RoseError
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SecondaryActionButton(
                text = "Kembali ke Daftar Folder",
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                onClick = onBack,
                modifier = Modifier.testTag("mindmap_back_button")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = { zoom = (zoom - 0.15f).coerceIn(0.6f, 2.2f) }) {
                    Icon(Icons.Rounded.ZoomOut, contentDescription = "Perkecil")
                }
                IconButton(onClick = { zoom = (zoom + 0.15f).coerceIn(0.6f, 2.2f) }) {
                    Icon(Icons.Rounded.ZoomIn, contentDescription = "Perbesar")
                }
                IconButton(onClick = { zoom = 1f; panOffset = Offset.Zero }) {
                    Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Reset Posisi")
                }
            }
        }

        // Interactive zoom/pan Mind Map canvas with tactile pill nodes
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, DhanProTheme.colors.border, RoundedCornerShape(24.dp))
                .onSizeChanged { canvasSize = it }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        zoom = (zoom * gestureZoom).coerceIn(0.6f, 2.2f)
                        panOffset += pan
                    }
                }
        ) {
            val density = LocalDensity.current
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = zoom,
                        scaleY = zoom,
                        translationX = panOffset.x,
                        translationY = panOffset.y
                    )
            ) {
                val dotGuideColor = DhanProTheme.colors.gridLine
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Subtle dot-grid inside mind map canvas
                    val step = 28.dp.toPx()
                    var gx = step
                    while (gx < size.width) {
                        var gy = step
                        while (gy < size.height) {
                            drawCircle(dotGuideColor, radius = 1.6f, center = Offset(gx, gy))
                            gy += step
                        }
                        gx += step
                    }
                    val mapById = nodes.associateBy { it.id }
                    nodes.forEach { node ->
                        val parent = mapById[node.parentId] ?: return@forEach
                        val pStart = Offset((parent.x * size.width).toFloat(), (parent.y * size.height).toFloat())
                        val pEnd = Offset((node.x * size.width).toFloat(), (node.y * size.height).toFloat())
                        val midX = (pStart.x + pEnd.x) / 2f
                        val path = Path().apply {
                            moveTo(pStart.x, pStart.y)
                            cubicTo(midX, pStart.y, midX, pEnd.y, pEnd.x, pEnd.y)
                        }
                        drawPath(
                            path = path,
                            color = accentToColor(node.accentEnum()).copy(alpha = 0.72f),
                            style = Stroke(
                                width = 4f,
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                        )
                    }
                }

                nodes.forEach { node ->
                    val isRoot = node.parentId.isBlank()
                    val isSelected = node.id == selectedNodeId
                    val accent = accentToColor(node.accentEnum())
                    val pastelFill = when (node.accentEnum()) {
                        MindMapAccent.INDIGO -> DhanProTheme.colors.pastelLavender
                        MindMapAccent.EMERALD -> DhanProTheme.colors.pastelMint
                        MindMapAccent.AMBER -> DhanProTheme.colors.pastelPeach
                        MindMapAccent.SLATE -> DhanProTheme.colors.pastelSky
                        MindMapAccent.ROSE -> DhanProTheme.colors.pastelRose
                    }
                    val chipWidthPx = with(density) { (if (isRoot) 144.dp else 124.dp).toPx() }
                    val chipHeightPx = with(density) { 46.dp.toPx() }
                    val posX = (node.x * canvasSize.width - chipWidthPx / 2f).roundToInt()
                    val posY = (node.y * canvasSize.height - chipHeightPx / 2f).roundToInt()

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(posX, posY) }
                            .width(if (isRoot) 144.dp else 124.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (isRoot) DhanProTheme.colors.inkPill else pastelFill)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.5.dp,
                                color = if (isRoot) DhanProTheme.colors.inkPill else accent,
                                shape = RoundedCornerShape(50)
                            )
                            .clickable { selectedNodeId = node.id }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("mindmap_node_${node.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = node.text,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isRoot) DhanProTheme.colors.onInkPill else MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Selected Node Inline Editor & Convert to Schedule Panel
        selectedNode?.let { node ->
            BentoCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = editText,
                        onValueChange = { updated ->
                            editText = updated
                            val newList = nodes.map {
                                if (it.id == node.id) it.copy(text = updated) else it
                            }
                            nodes = newList
                        },
                        label = { Text("Edit Teks Cabang") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryActionButton(
                        text = "Simpan",
                        onClick = { onSaveNodes(nodes) }
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MindMapAccent.entries.forEach { accent ->
                            val c = accentToColor(accent)
                            val active = node.accentEnum() == accent
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (active) 2.5.dp else 0.dp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        val updated = nodes.map {
                                            if (it.id == node.id) it.copy(color = accent.name) else it
                                        }
                                        nodes = updated
                                        onSaveNodes(updated)
                                    }
                            )
                        }
                    }

                    if (node.parentId.isNotBlank()) {
                        TextButton(
                            onClick = {
                                val updated = nodes.filterNot { it.id == node.id || it.parentId == node.id }
                                nodes = updated
                                selectedNodeId = updated.firstOrNull()?.id
                                onSaveNodes(updated)
                            }
                        ) {
                            Text("Hapus", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrimaryActionButton(
                        text = "Tambah Cabang",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            val siblingCount = nodes.count { it.parentId == node.id }
                            val angle = (siblingCount * 1.15) - 0.8
                            val dist = if (node.parentId.isBlank()) 0.28 else 0.20
                            val nx = (node.x + cos(angle) * dist).coerceIn(0.14, 0.86)
                            val ny = (node.y + sin(angle) * dist).coerceIn(0.14, 0.86)
                            val newBranch = MindMapNode(
                                id = "n_${UUID.randomUUID().toString().take(8)}",
                                parentId = node.id,
                                text = "Cabang Ide ${nodes.size}",
                                color = node.color,
                                x = nx,
                                y = ny
                            )
                            val updated = nodes + newBranch
                            nodes = updated
                            selectedNodeId = newBranch.id
                            onSaveNodes(updated)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mindmap_add_branch_button")
                    )
                    SecondaryActionButton(
                        text = "Ke Jadwal",
                        icon = Icons.Outlined.EventAvailable,
                        onClick = {
                            onConvertBranchToTodo(node.text.ifBlank { mindMap.title })
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mindmap_convert_todo_button")
                    )
                }
            }
        }
    }
}
