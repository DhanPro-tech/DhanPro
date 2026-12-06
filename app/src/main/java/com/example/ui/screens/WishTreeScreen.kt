package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.model.PersonalWishItem
import com.example.data.model.WishStatus
import com.example.ui.components.BentoCard
import com.example.ui.components.EmptyWorkspaceState
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SecondaryActionButton
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.DhanProTheme
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.TabularMonoSmall
import kotlin.math.roundToInt

private enum class WishViewMode(val label: String) {
    TREE("Tampilan Pohon"),
    GRID("Daftar Grid")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishTreeScreen(
    wishes: List<PersonalWishItem>,
    onCreateWish: (String, String) -> Unit,
    onUpdateWish: (String, WishStatus, String, List<String>) -> Unit,
    onDeleteWish: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var viewMode by remember { mutableStateOf(WishViewMode.TREE) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedWish by remember { mutableStateOf<PersonalWishItem?>(null) }

    val achievedCount = wishes.count { it.statusEnum() == WishStatus.ACHIEVED }
    val inProgressCount = wishes.size - achievedCount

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
                        text = "Pohon Harapan",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "100% privat • $inProgressCount diusahakan, $achievedCount tercapai",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DhanProTheme.colors.textSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                PrimaryActionButton(
                    text = "Gantung Harapan Baru",
                    icon = Icons.Rounded.Add,
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("wish_add_button")
                )
            }
        }

        // Pill Segmented switch between Tree View and Grid List View
        item {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(DhanProTheme.colors.subtleSurface)
                    .border(1.dp, DhanProTheme.colors.border, RoundedCornerShape(50))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WishViewMode.entries.forEach { m ->
                    val active = viewMode == m
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) DhanProTheme.colors.inkPill else Color.Transparent)
                            .clickable { viewMode = m }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                            .testTag("wish_mode_${m.name.lowercase()}")
                    ) {
                        Text(
                            text = m.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) DhanProTheme.colors.onInkPill else DhanProTheme.colors.textSecondary
                        )
                    }
                }
            }
        }

        if (viewMode == WishViewMode.TREE) {
            item {
                BentoCard(
                    containerColor = DhanProTheme.colors.pastelMint,
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    WishTreeVectorCanvas(
                        wishes = wishes,
                        onSelectWish = { selectedWish = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            WishLegend(AmberWarning, "Sedang Diusahakan")
                            WishLegend(EmeraldSuccess, "Sudah Tercapai")
                        }
                        Text(
                            text = "Ketuk daun untuk refleksi",
                            style = MaterialTheme.typography.bodySmall,
                            color = DhanProTheme.colors.textSecondary
                        )
                    }
                }
            }
        } else {
            if (wishes.isEmpty()) {
                item {
                    EmptyWorkspaceState(
                        icon = Icons.Outlined.Park,
                        title = "Pohon Harapan Masih Kosong",
                        description = "Gantungkan target atau harapan pribadimu sebagai daun dan catat langkah pencapaiannya.",
                        actionLabel = "Gantung Harapan Baru",
                        actionIcon = Icons.Rounded.Add,
                        onAction = { showCreateDialog = true },
                        usePrimaryCta = false
                    )
                }
            } else {
                items(wishes, key = { it.id }) { wish ->
                    val achieved = wish.statusEnum() == WishStatus.ACHIEVED
                    BentoCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wish_grid_card_${wish.id}"),
                        onClick = { selectedWish = wish }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusBadge(
                                text = wish.statusEnum().label,
                                containerColor = if (achieved) DhanProTheme.colors.successContainer else DhanProTheme.colors.warningContainer,
                                contentColor = if (achieved) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                dotColor = if (achieved) EmeraldSuccess else AmberWarning
                            )
                            Text(
                                text = "${wish.reflections.size} refleksi",
                                style = TabularMonoSmall,
                                color = DhanProTheme.colors.textSecondary
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = wish.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (wish.notes.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = wish.notes,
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

    // Create Wish Dialog
    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Gantung Harapan Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 160) title = it },
                        label = { Text("Judul Harapan / Target Pribadi") },
                        placeholder = { Text("Contoh: Merilis aplikasi pertamaku") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 3000) notes = it },
                        label = { Text("Alasan & Langkah Awal") },
                        minLines = 3,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                PrimaryActionButton(
                    text = "Gantung",
                    enabled = title.trim().isNotEmpty(),
                    onClick = {
                        onCreateWish(title.trim(), notes.trim())
                        showCreateDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Batal") }
            }
        )
    }

    // Wish Leaf Detail & Reflection Sheet
    selectedWish?.let { wish ->
        ModalBottomSheet(
            onDismissRequest = { selectedWish = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            WishDetailSheet(
                wish = wish,
                onSave = { status, notes, reflections ->
                    onUpdateWish(wish.id, status, notes, reflections)
                    selectedWish = null
                },
                onDelete = {
                    onDeleteWish(wish.id)
                    selectedWish = null
                },
                onClose = { selectedWish = null }
            )
        }
    }
}

@Composable
private fun WishTreeVectorCanvas(
    wishes: List<PersonalWishItem>,
    onSelectWish: (PersonalWishItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var boxSize by remember { mutableStateOf(IntSize(1, 1)) }
    val density = LocalDensity.current
    val isDark = DhanProTheme.colors.isDark
    val trunkColor = if (isDark) Color(0xFF8C745D) else Color(0xFF6B5340)
    val canopyFill = if (isDark) Color(0xFF14211D) else Color(0xFFF0F7F4)
    val canopyStroke = if (isDark) Color(0xFF284239) else Color(0xFFCBD5E1)
    val groundColor = DhanProTheme.colors.border

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(DhanProTheme.colors.subtleSurface)
            .onSizeChanged { boxSize = it }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Clean architectural ground horizon line
            drawLine(
                color = groundColor,
                start = Offset(w * 0.12f, h * 0.89f),
                end = Offset(w * 0.88f, h * 0.89f),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )

            // Crisp organic botanical canopy silhouette (flat clean vector, zero neon)
            drawCircle(color = canopyFill, radius = w * 0.25f, center = Offset(w * 0.50f, h * 0.34f))
            drawCircle(color = canopyFill, radius = w * 0.19f, center = Offset(w * 0.31f, h * 0.42f))
            drawCircle(color = canopyFill, radius = w * 0.19f, center = Offset(w * 0.69f, h * 0.42f))
            drawCircle(
                color = canopyStroke,
                radius = w * 0.25f,
                center = Offset(w * 0.50f, h * 0.34f),
                style = Stroke(width = 1.5f)
            )

            // Elegant tapered vector trunk
            val trunkPath = Path().apply {
                moveTo(w * 0.465f, h * 0.89f)
                quadraticTo(w * 0.485f, h * 0.68f, w * 0.488f, h * 0.46f)
                lineTo(w * 0.512f, h * 0.46f)
                quadraticTo(w * 0.515f, h * 0.68f, w * 0.535f, h * 0.89f)
                close()
            }
            drawPath(path = trunkPath, color = trunkColor)

            // Graceful vector branches
            val branchStyle = Stroke(width = 6f, cap = StrokeCap.Round)
            val twigStyle = Stroke(width = 3.5f, cap = StrokeCap.Round)

            val leftBranch = Path().apply {
                moveTo(w * 0.495f, h * 0.60f)
                quadraticTo(w * 0.38f, h * 0.53f, w * 0.28f, h * 0.44f)
            }
            val rightBranch = Path().apply {
                moveTo(w * 0.505f, h * 0.57f)
                quadraticTo(w * 0.62f, h * 0.51f, w * 0.72f, h * 0.42f)
            }
            val upperLeft = Path().apply {
                moveTo(w * 0.495f, h * 0.48f)
                quadraticTo(w * 0.43f, h * 0.36f, w * 0.38f, h * 0.26f)
            }
            val upperRight = Path().apply {
                moveTo(w * 0.505f, h * 0.47f)
                quadraticTo(w * 0.57f, h * 0.35f, w * 0.62f, h * 0.26f)
            }
            drawPath(leftBranch, trunkColor, style = branchStyle)
            drawPath(rightBranch, trunkColor, style = branchStyle)
            drawPath(upperLeft, trunkColor, style = twigStyle)
            drawPath(upperRight, trunkColor, style = twigStyle)
        }

        if (wishes.isEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                    .border(1.dp, DhanProTheme.colors.border, RoundedCornerShape(8.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Belum ada daun harapan. Tekan \"Gantung Harapan Baru\" di atas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DhanProTheme.colors.textSecondary
                )
            }
        } else {
            val leafPx = with(density) { 44.dp.toPx() }
            wishes.forEach { wish ->
                val achieved = wish.statusEnum() == WishStatus.ACHIEVED
                val leafColor = if (achieved) EmeraldSuccess else AmberWarning
                val posX = (wish.leafX * boxSize.width - leafPx / 2f).roundToInt()
                val posY = (wish.leafY * boxSize.height - leafPx / 2f).roundToInt()

                Column(
                    modifier = Modifier
                        .offset { IntOffset(posX, posY) }
                        .clickable { onSelectWish(wish) }
                        .testTag("wish_leaf_${wish.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(leafColor)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Eco,
                            contentDescription = wish.title,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = wish.title.take(14),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WishDetailSheet(
    wish: PersonalWishItem,
    onSave: (WishStatus, String, List<String>) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    var status by remember(wish.id) { mutableStateOf(wish.statusEnum()) }
    var notes by remember(wish.id) { mutableStateOf(wish.notes) }
    var reflections by remember(wish.id) { mutableStateOf(wish.reflections) }
    var newReflection by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = wish.title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Tutup")
            }
        }

        // Toggle Status (Diusahakan vs Tercapai)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WishStatus.entries.forEach { st ->
                val active = status == st
                val tint = if (st == WishStatus.ACHIEVED) EmeraldSuccess else AmberWarning
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) tint.copy(alpha = 0.14f) else DhanProTheme.colors.subtleSurface)
                        .border(
                            1.dp,
                            if (active) tint else DhanProTheme.colors.border,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { status = st }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (st == WishStatus.ACHIEVED) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = st.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) tint else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { if (it.length <= 3000) notes = it },
            label = { Text("Catatan Harapan") },
            minLines = 3,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Text("Refleksi & Langkah Pencapaian (${reflections.size})", style = MaterialTheme.typography.labelLarge)
        reflections.forEachIndexed { idx, step ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(DhanProTheme.colors.subtleSurface)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${idx + 1}. $step",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { reflections = reflections.toMutableList().apply { removeAt(idx) } },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Hapus refleksi", modifier = Modifier.size(15.dp))
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newReflection,
                onValueChange = { newReflection = it },
                placeholder = { Text("Tambah langkah atau refleksi...") },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f)
            )
            SecondaryActionButton(
                text = "Tambah",
                onClick = {
                    val trimmed = newReflection.trim()
                    if (trimmed.isNotEmpty() && reflections.size < 50) {
                        reflections = reflections + trimmed
                        newReflection = ""
                    }
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Hapus", color = MaterialTheme.colorScheme.error)
            }
            PrimaryActionButton(
                text = "Simpan Perubahan",
                onClick = { onSave(status, notes, reflections) },
                modifier = Modifier.testTag("wish_save_button")
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun WishLegend(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = DhanProTheme.colors.textSecondary
        )
    }
}
