package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChecklistItem
import com.example.data.model.RoadmapItem
import com.example.data.model.RoadmapNodeItem
import com.example.data.model.RoadmapNodeStatus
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
import com.example.ui.theme.TabularMonoSmall
import com.example.util.WorkspaceDateUtils
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearningRoadmapScreen(
    folders: List<WorkspaceFolder>,
    roadmaps: List<RoadmapItem>,
    allNodes: List<RoadmapNodeItem>,
    initialOpenRoadmapId: String?,
    onClearInitialRoadmap: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onCreateRoadmap: (String, String, String, (String) -> Unit) -> Unit,
    onDeleteRoadmap: (String) -> Unit,
    onAddNode: (String, String, String, String, String) -> Unit,
    onUpdateNode: (String, String, RoadmapNodeStatus, String, String, List<String>, List<ChecklistItem>, String) -> Unit,
    onDeleteNode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var activeRoadmapId by remember(initialOpenRoadmapId) {
        mutableStateOf(initialOpenRoadmapId)
    }
    var showCreateRoadmapDialog by remember { mutableStateOf(false) }

    val activeRoadmap = remember(activeRoadmapId, roadmaps) {
        roadmaps.firstOrNull { it.id == activeRoadmapId }
    }

    if (activeRoadmap != null) {
        BackHandler {
            activeRoadmapId = null
            onClearInitialRoadmap()
        }
        RoadmapCanvasView(
            roadmap = activeRoadmap,
            nodes = allNodes.filter { it.roadmapId == activeRoadmap.id }.sortedBy { it.orderIndex },
            onBackToFolders = {
                activeRoadmapId = null
                onClearInitialRoadmap()
            },
            onAddNode = { parentId, title, summary, milestoneDate ->
                onAddNode(activeRoadmap.id, parentId, title, summary, milestoneDate)
            },
            onUpdateNode = onUpdateNode,
            onDeleteNode = onDeleteNode,
            modifier = modifier
        )
        return
    }

    val filteredRoadmaps = remember(roadmaps, selectedFolderId) {
        if (selectedFolderId == null) roadmaps else roadmaps.filter { it.folderId == selectedFolderId }
    }

    val folderUiItems = remember(folders, roadmaps) {
        folders.map { folder ->
            FolderUiItem(
                id = folder.id,
                name = folder.name,
                itemCount = roadmaps.count { it.folderId == folder.id }
            )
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
                        text = "Learning Roadmap",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Folder peta belajar terpisah & interaktif",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DhanProTheme.colors.textSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                PrimaryActionButton(
                    text = "Buat Roadmap Baru",
                    icon = Icons.Rounded.Add,
                    onClick = { showCreateRoadmapDialog = true },
                    modifier = Modifier.testTag("create_roadmap_button")
                )
            }
        }

        item {
            FolderManagerBar(
                allLabel = "Semua",
                totalCount = roadmaps.size,
                folders = folderUiItems,
                selectedFolderId = selectedFolderId,
                onSelectFolder = { selectedFolderId = it },
                onCreateFolder = onCreateFolder,
                onRenameFolder = onRenameFolder,
                onDeleteFolder = onDeleteFolder
            )
        }

        if (filteredRoadmaps.isEmpty()) {
            item {
                EmptyWorkspaceState(
                    icon = Icons.Outlined.AccountTree,
                    title = "Belum Ada Learning Roadmap",
                    description = "Susun jalur belajarmu sendiri secara visual dengan cabang materi, catatan, dan checklist.",
                    actionLabel = "Buat Roadmap Baru",
                    actionIcon = Icons.Rounded.Add,
                    onAction = { showCreateRoadmapDialog = true },
                    usePrimaryCta = false
                )
            }
        } else {
            items(filteredRoadmaps, key = { it.id }) { roadmap ->
                val nodes = allNodes.filter { it.roadmapId == roadmap.id }
                val completed = nodes.count { it.statusEnum() == RoadmapNodeStatus.COMPLETED }
                val progress = if (nodes.isEmpty()) 0f else completed.toFloat() / nodes.size.toFloat()
                val folderName = folders.firstOrNull { it.id == roadmap.folderId }?.name
                val pctInt = (progress * 100).toInt()
                val ringColor = if (pctInt >= 100) EmeraldSuccess else MaterialTheme.colorScheme.primary
                val trackColor = DhanProTheme.colors.subtleSurface

                BentoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("roadmap_card_${roadmap.id}"),
                    cornerRadius = 22.dp,
                    onClick = { activeRoadmapId = roadmap.id }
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
                                    containerColor = DhanProTheme.colors.pastelLavender,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                            Text(
                                text = roadmap.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (roadmap.description.isNotBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = roadmap.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DhanProTheme.colors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        // Mini circular progress ring badge
                        Box(
                            modifier = Modifier.size(50.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sw = 5.dp.toPx()
                                val inset = sw / 2f
                                val arcSize = Size(size.width - sw, size.height - sw)
                                drawArc(
                                    color = trackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                )
                                if (progress > 0f) {
                                    drawArc(
                                        color = ringColor,
                                        startAngle = -90f,
                                        sweepAngle = (progress * 360f).coerceAtLeast(12f),
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = sw, cap = StrokeCap.Round)
                                    )
                                }
                            }
                            Text(
                                text = "$pctInt%",
                                style = TabularMonoSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { onDeleteRoadmap(roadmap.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Hapus Roadmap",
                                tint = DhanProTheme.colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(
                            text = "${nodes.size} tahap • $completed selesai",
                            containerColor = DhanProTheme.colors.pastelMint,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = WorkspaceDateUtils.formatShortDate(roadmap.updatedAt?.toDate()?.time),
                            style = TabularMonoSmall,
                            color = DhanProTheme.colors.textSecondary
                        )
                    }
                }
            }
        }
    }

    if (showCreateRoadmapDialog) {
        CreateRoadmapDialog(
            folders = folders,
            initialFolderId = selectedFolderId.orEmpty(),
            onDismiss = { showCreateRoadmapDialog = false },
            onCreate = { folderId, title, desc ->
                onCreateRoadmap(folderId, title, desc) { newId ->
                    activeRoadmapId = newId
                }
                showCreateRoadmapDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoadmapCanvasView(
    roadmap: RoadmapItem,
    nodes: List<RoadmapNodeItem>,
    onBackToFolders: () -> Unit,
    onAddNode: (String, String, String, String) -> Unit,
    onUpdateNode: (String, String, RoadmapNodeStatus, String, String, List<String>, List<ChecklistItem>, String) -> Unit,
    onDeleteNode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedNode by remember { mutableStateOf<RoadmapNodeItem?>(null) }
    var addChildParentId by remember { mutableStateOf<String?>(null) }
    var showAddNodeDialog by remember { mutableStateOf(false) }

    val completedCount = nodes.count { it.statusEnum() == RoadmapNodeStatus.COMPLETED }
    val pct = if (nodes.isEmpty()) 0 else (completedCount * 100) / nodes.size

    // Build clean branching tree depth levels
    val nodeMap = remember(nodes) { nodes.associateBy { it.id } }
    val childrenByParent = remember(nodes) {
        nodes.groupBy { if (it.parentId.isBlank() || !nodeMap.containsKey(it.parentId)) "" else it.parentId }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SecondaryActionButton(
                text = "Kembali ke Daftar Folder",
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                onClick = onBackToFolders,
                modifier = Modifier.testTag("roadmap_back_button")
            )
            PrimaryActionButton(
                text = "Node Baru",
                icon = Icons.Rounded.Add,
                onClick = {
                    addChildParentId = nodes.lastOrNull()?.id.orEmpty()
                    showAddNodeDialog = true
                },
                modifier = Modifier.testTag("roadmap_add_node_button")
            )
        }

        // Learning Plan Header + 3 Tactile Pastel Summary Tiles (Total / Selesai / Berjalan)
        val inProgressCount = nodes.count { it.statusEnum() == RoadmapNodeStatus.IN_PROGRESS }
        val upcomingCount = nodes.size - completedCount - inProgressCount
        BentoCard(
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = roadmap.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (roadmap.description.isNotBlank()) {
                        Text(
                            text = roadmap.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = DhanProTheme.colors.textSecondary
                        )
                    }
                }
                StatusBadge(
                    text = "$pct%",
                    containerColor = DhanProTheme.colors.inkPill,
                    contentColor = DhanProTheme.colors.onInkPill
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RoadmapStatPill(
                    count = nodes.size,
                    label = "Total",
                    bg = DhanProTheme.colors.pastelSky,
                    modifier = Modifier.weight(1f)
                )
                RoadmapStatPill(
                    count = completedCount,
                    label = "Selesai",
                    bg = DhanProTheme.colors.pastelMint,
                    modifier = Modifier.weight(1f)
                )
                RoadmapStatPill(
                    count = inProgressCount + upcomingCount,
                    label = "Mendatang",
                    bg = DhanProTheme.colors.pastelPeach,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Interactive Winding Dotted-Curve Learning Journey Path
        val connectorColor = EmeraldSuccess.copy(alpha = 0.72f)
        if (nodes.isEmpty()) {
            EmptyWorkspaceState(
                icon = Icons.Outlined.AccountTree,
                title = "Kanvas Peta Belajar Kosong",
                description = "Tambahkan tahap belajar pertamamu untuk membangun jalur belajar bercabang.",
                actionLabel = "Tambah Node Pertama",
                actionIcon = Icons.Rounded.Add,
                onAction = {
                    addChildParentId = ""
                    showAddNodeDialog = true
                },
                usePrimaryCta = false
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(0.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                val orderedTree = buildOrderedTree(childrenByParent, "", 0)
                items(orderedTree, key = { it.first.id }) { (node, depth) ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (depth > 0 || node != orderedTree.first().first) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(30.dp)
                            ) {
                                val startX = (32.dp + 20.dp * (depth - 1).coerceAtLeast(0)).toPx()
                                val endX = (32.dp + 20.dp * depth).toPx()
                                val path = Path().apply {
                                    moveTo(startX, 0f)
                                    cubicTo(
                                        startX, size.height * 0.55f,
                                        endX, size.height * 0.45f,
                                        endX, size.height
                                    )
                                }
                                drawPath(
                                    path = path,
                                    color = connectorColor,
                                    style = Stroke(
                                        width = 4.5f,
                                        cap = StrokeCap.Round,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                                    )
                                )
                                drawCircle(color = connectorColor, radius = 5f, center = Offset(endX, size.height - 2f))
                            }
                        }

                        val status = node.statusEnum()
                        val (badgeBg, badgeFg, dotColor) = when (status) {
                            RoadmapNodeStatus.NOT_STARTED -> Triple(
                                DhanProTheme.colors.subtleSurface,
                                DhanProTheme.colors.textSecondary,
                                DhanProTheme.colors.textSecondary
                            )
                            RoadmapNodeStatus.IN_PROGRESS -> Triple(
                                DhanProTheme.colors.pastelPeach,
                                MaterialTheme.colorScheme.onTertiaryContainer,
                                AmberWarning
                            )
                            RoadmapNodeStatus.COMPLETED -> Triple(
                                DhanProTheme.colors.pastelMint,
                                MaterialTheme.colorScheme.onSecondaryContainer,
                                EmeraldSuccess
                            )
                        }
                        val cardContainer = when (status) {
                            RoadmapNodeStatus.IN_PROGRESS -> DhanProTheme.colors.pastelLavender
                            else -> MaterialTheme.colorScheme.surface
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = (depth.coerceAtMost(3) * 18).dp)
                        ) {
                            BentoCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("roadmap_node_${node.id}"),
                                containerColor = cardContainer,
                                cornerRadius = 22.dp,
                                borderColor = when (status) {
                                    RoadmapNodeStatus.COMPLETED -> EmeraldSuccess.copy(alpha = 0.55f)
                                    RoadmapNodeStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                    RoadmapNodeStatus.NOT_STARTED -> DhanProTheme.colors.border
                                },
                                onClick = { selectedNode = node }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = node.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (node.summary.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = node.summary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = DhanProTheme.colors.textSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    // Tactile circular status emblem (check / play / pending)
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when (status) {
                                                    RoadmapNodeStatus.COMPLETED -> DhanProTheme.colors.inkPill
                                                    RoadmapNodeStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primary
                                                    RoadmapNodeStatus.NOT_STARTED -> DhanProTheme.colors.subtleSurface
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when (status) {
                                            RoadmapNodeStatus.COMPLETED -> Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selesai",
                                                tint = DhanProTheme.colors.onInkPill,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            RoadmapNodeStatus.IN_PROGRESS -> Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Sedang Berjalan",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            RoadmapNodeStatus.NOT_STARTED -> Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .border(2.dp, DhanProTheme.colors.textSecondary, CircleShape)
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusBadge(
                                            text = status.label,
                                            containerColor = badgeBg,
                                            contentColor = badgeFg,
                                            dotColor = dotColor
                                        )
                                        if (node.milestoneDate.isNotBlank()) {
                                            Text(
                                                text = node.milestoneDate,
                                                style = TabularMonoSmall,
                                                color = DhanProTheme.colors.textSecondary
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = {
                                            addChildParentId = node.id
                                            showAddNodeDialog = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Tambah Cabang",
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        Text("Cabang", style = MaterialTheme.typography.labelMedium)
                                    }
                                }

                                if (node.checklist.isNotEmpty() || node.referenceLinks.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        if (node.checklist.isNotEmpty()) {
                                            val doneSub = node.checklist.count { it.checked }
                                            Text(
                                                text = "Sub-materi: $doneSub/${node.checklist.size}",
                                                style = TabularMonoSmall,
                                                color = DhanProTheme.colors.textSecondary
                                            )
                                        }
                                        if (node.referenceLinks.isNotEmpty()) {
                                            Text(
                                                text = "${node.referenceLinks.size} referensi",
                                                style = TabularMonoSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Slide-Over Detail Sheet when a node is clicked
    selectedNode?.let { node ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedNode = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            RoadmapNodeInspectorSheet(
                node = node,
                onSave = { title, status, notes, summary, links, checklist, milestoneDate ->
                    onUpdateNode(node.id, title, status, notes, summary, links, checklist, milestoneDate)
                    selectedNode = null
                },
                onDelete = {
                    onDeleteNode(node.id)
                    selectedNode = null
                },
                onClose = { selectedNode = null }
            )
        }
    }

    if (showAddNodeDialog) {
        AddRoadmapNodeDialog(
            onDismiss = { showAddNodeDialog = false },
            onAdd = { title, summary, milestoneDate ->
                onAddNode(addChildParentId.orEmpty(), title, summary, milestoneDate)
                showAddNodeDialog = false
            }
        )
    }
}

private fun buildOrderedTree(
    childrenByParent: Map<String, List<RoadmapNodeItem>>,
    parentId: String,
    depth: Int,
    visited: MutableSet<String> = mutableSetOf()
): List<Pair<RoadmapNodeItem, Int>> {
    val result = mutableListOf<Pair<RoadmapNodeItem, Int>>()
    val children = childrenByParent[parentId].orEmpty()
    for (child in children) {
        if (visited.add(child.id)) {
            result.add(child to depth)
            result.addAll(buildOrderedTree(childrenByParent, child.id, depth + 1, visited))
        }
    }
    return result
}

@Composable
private fun RoadmapNodeInspectorSheet(
    node: RoadmapNodeItem,
    onSave: (String, RoadmapNodeStatus, String, String, List<String>, List<ChecklistItem>, String) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    var title by remember(node.id) { mutableStateOf(node.title) }
    var status by remember(node.id) { mutableStateOf(node.statusEnum()) }
    var summary by remember(node.id) { mutableStateOf(node.summary) }
    var notes by remember(node.id) { mutableStateOf(node.notes) }
    var milestoneDate by remember(node.id) { mutableStateOf(node.milestoneDate) }
    var links by remember(node.id) { mutableStateOf(node.referenceLinks) }
    var newLinkText by remember { mutableStateOf("") }
    var checklist by remember(node.id) { mutableStateOf(node.checklist) }
    var newChecklistText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Detail Node Belajar",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Tutup")
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 140) title = it },
            label = { Text("Judul Materi") },
            singleLine = true,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        )

        // Status selector
        Text("Status Belajar", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RoadmapNodeStatus.entries.forEach { st ->
                val selected = status == st
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else DhanProTheme.colors.subtleSurface)
                        .border(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else DhanProTheme.colors.border,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { status = st }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = st.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        OutlinedTextField(
            value = milestoneDate,
            onValueChange = { if (it.length <= 20) milestoneDate = it },
            label = { Text("Target Tanggal Milestone (YYYY-MM-DD)") },
            placeholder = { Text(WorkspaceDateUtils.todayIso()) },
            singleLine = true,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = summary,
            onValueChange = { if (it.length <= 2000) summary = it },
            label = { Text("Rangkuman Inti") },
            minLines = 2,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = notes,
            onValueChange = { if (it.length <= 5000) notes = it },
            label = { Text("Catatan Belajar Lengkap") },
            minLines = 4,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        )

        // Reference Links
        Text("Link Referensi", style = MaterialTheme.typography.labelLarge)
        links.forEachIndexed { idx, link ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(DhanProTheme.colors.subtleSurface)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = link,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { links = links.toMutableList().apply { removeAt(idx) } },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Hapus link", modifier = Modifier.size(16.dp))
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newLinkText,
                onValueChange = { newLinkText = it },
                placeholder = { Text("https://docs.example.com") },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f)
            )
            SecondaryActionButton(
                text = "Tambah",
                onClick = {
                    val trimmed = newLinkText.trim()
                    if (trimmed.isNotEmpty() && links.size < 20) {
                        links = links + trimmed
                        newLinkText = ""
                    }
                }
            )
        }

        // Sub-material Checklist
        Text("Checklist Sub-Materi", style = MaterialTheme.typography.labelLarge)
        checklist.forEachIndexed { idx, item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = item.checked,
                    onCheckedChange = { checked ->
                        checklist = checklist.toMutableList().apply {
                            this[idx] = item.copy(checked = checked)
                        }
                    },
                    colors = CheckboxDefaults.colors(checkedColor = EmeraldSuccess)
                )
                Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { checklist = checklist.toMutableList().apply { removeAt(idx) } },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Hapus item", modifier = Modifier.size(16.dp))
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newChecklistText,
                onValueChange = { newChecklistText = it },
                placeholder = { Text("Tambah sub-materi...") },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f)
            )
            SecondaryActionButton(
                text = "Tambah",
                onClick = {
                    val trimmed = newChecklistText.trim()
                    if (trimmed.isNotEmpty() && checklist.size < 50) {
                        checklist = checklist + ChecklistItem(
                            id = UUID.randomUUID().toString().take(8),
                            text = trimmed,
                            checked = false
                        )
                        newChecklistText = ""
                    }
                }
            )
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextButton(onClick = onDelete) {
                Text("Hapus Node", color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.weight(1f))
            PrimaryActionButton(
                text = "Simpan Perubahan",
                onClick = {
                    onSave(title, status, notes, summary, links, checklist, milestoneDate)
                },
                modifier = Modifier.testTag("save_roadmap_node_button")
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun CreateRoadmapDialog(
    folders: List<WorkspaceFolder>,
    initialFolderId: String,
    onDismiss: () -> Unit,
    onCreate: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var folderId by remember { mutableStateOf(initialFolderId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat Learning Roadmap Baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("Judul Roadmap") },
                    placeholder = { Text("Contoh: System Design & Backend") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 500) description = it },
                    label = { Text("Deskripsi Singkat") },
                    minLines = 2,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (folders.isNotEmpty()) {
                    Text("Folder Tujuan", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val noFolderSelected = folderId.isBlank()
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (noFolderSelected) MaterialTheme.colorScheme.primaryContainer else DhanProTheme.colors.subtleSurface)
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
                }
            }
        },
        confirmButton = {
            PrimaryActionButton(
                text = "Buat Roadmap",
                enabled = title.trim().isNotEmpty(),
                onClick = { onCreate(folderId, title.trim(), description.trim()) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun AddRoadmapNodeDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var milestoneDate by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Node Materi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 140) title = it },
                    label = { Text("Nama Topik / Tahap") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { if (it.length <= 2000) summary = it },
                    label = { Text("Ringkasan Singkat") },
                    minLines = 2,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = milestoneDate,
                    onValueChange = { if (it.length <= 20) milestoneDate = it },
                    label = { Text("Target Milestone (YYYY-MM-DD, opsional)") },
                    placeholder = { Text(WorkspaceDateUtils.todayIso()) },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            PrimaryActionButton(
                text = "Tambahkan",
                enabled = title.trim().isNotEmpty(),
                onClick = { onAdd(title.trim(), summary.trim(), milestoneDate.trim()) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun RoadmapStatPill(
    count: Int,
    label: String,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = DhanProTheme.colors.textSecondary
        )
    }
}

