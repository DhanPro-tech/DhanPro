package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DhanProTheme
import com.example.ui.theme.TabularMonoLarge
import com.example.ui.theme.TabularMonoSmall

/**
 * Warm Editorial Dot-Matrix Journal Background: subtle tactile dot grid on a warm cloud-cream
 * surface (inspired by clean digital planner & modern productivity studio aesthetics).
 */
@Composable
fun Modifier.architecturalGridBackground(
    spacing: Dp = 22.dp
): Modifier {
    val bgColor = MaterialTheme.colorScheme.background
    val dotColor = DhanProTheme.colors.gridLine
    return this
        .background(bgColor)
        .drawBehind {
            val stepPx = spacing.toPx()
            if (stepPx <= 0f) return@drawBehind
            var gx = stepPx * 0.5f
            while (gx < size.width) {
                var gy = stepPx * 0.5f
                while (gy < size.height) {
                    drawCircle(
                        color = dotColor,
                        radius = 1.6f,
                        center = Offset(gx, gy)
                    )
                    gy += stepPx
                }
                gx += stepPx
            }
        }
}

/**
 * Soft tactile rounded Bento Card (20.dp radius, crisp 1.dp hairline border, clean solid or pastel fill).
 */
@Composable
fun BentoCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = DhanProTheme.colors.border,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * High-contrast Primary Pill CTA Button (Obsidian Ink / Indigo pill).
 */
@Composable
fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = DhanProTheme.colors.inkPill,
    contentColor: Color = DhanProTheme.colors.onInkPill
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Clean Pill Secondary Outlined Button.
 */
@Composable
fun SecondaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, DhanProTheme.colors.border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = DhanProTheme.colors.textSecondary
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Rounded Pill Status Badge.
 */
@Composable
fun StatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    dotColor: Color? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = text,
            style = TabularMonoSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Tactile Pastel Overview KPI Card with smooth mini Canvas sparkline wave and bottom chevron
 * (inspired by modern pastel productivity overview grids).
 */
@Composable
fun KpiBentoCard(
    label: String,
    value: String,
    subtitle: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
    pastelContainer: Color = MaterialTheme.colorScheme.surface,
    sparklinePoints: List<Float> = listOf(0.35f, 0.85f, 0.28f, 0.72f, 0.55f, 0.90f),
    onClick: (() -> Unit)? = null
) {
    BentoCard(
        modifier = modifier,
        containerColor = pastelContainer,
        borderColor = dotColor.copy(alpha = if (DhanProTheme.colors.isDark) 0.25f else 0.14f),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                style = TabularMonoLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // Mini smooth sparkline wave
            Canvas(
                modifier = Modifier
                    .width(46.dp)
                    .height(24.dp)
            ) {
                if (sparklinePoints.size < 2) return@Canvas
                val stepX = size.width / (sparklinePoints.size - 1).toFloat()
                val path = Path()
                sparklinePoints.forEachIndexed { idx, v ->
                    val x = idx * stepX
                    val y = size.height * (1f - v.coerceIn(0.08f, 0.92f))
                    if (idx == 0) {
                        path.moveTo(x, y)
                    } else {
                        val prevX = (idx - 1) * stepX
                        val prevY = size.height * (1f - sparklinePoints[idx - 1].coerceIn(0.08f, 0.92f))
                        val midX = (prevX + x) / 2f
                        path.cubicTo(midX, prevY, midX, y, x, y)
                    }
                }
                drawPath(
                    path = path,
                    color = dotColor,
                    style = Stroke(width = 4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = DhanProTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onClick != null) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = DhanProTheme.colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Clean personal workspace empty state with soft pastel icon medallion and pill CTA.
 */
@Composable
fun EmptyWorkspaceState(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit,
    actionIcon: ImageVector? = null,
    modifier: Modifier = Modifier,
    usePrimaryCta: Boolean = true
) {
    BentoCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(DhanProTheme.colors.pastelLavender)
                    .border(1.dp, DhanProTheme.colors.border, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = DhanProTheme.colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            if (usePrimaryCta) {
                PrimaryActionButton(
                    text = actionLabel,
                    icon = actionIcon,
                    onClick = onAction,
                    modifier = Modifier.testTag("empty_state_action_button")
                )
            } else {
                SecondaryActionButton(
                    text = actionLabel,
                    icon = actionIcon,
                    onClick = onAction,
                    modifier = Modifier.testTag("empty_state_action_button")
                )
            }
        }
    }
}

data class FolderUiItem(
    val id: String,
    val name: String,
    val itemCount: Int
)

/**
 * Reusable Pill FolderManagerBar isolated per module (Roadmap, Mind Map, Notes).
 * High-contrast Ink Pill when selected, soft white pill when unselected.
 */
@Composable
fun FolderManagerBar(
    allLabel: String,
    totalCount: Int,
    folders: List<FolderUiItem>,
    selectedFolderId: String?,
    onSelectFolder: (String?) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FolderUiItem?>(null) }
    var deleteTarget by remember { mutableStateOf<FolderUiItem?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FolderChip(
                label = allLabel,
                count = totalCount,
                selected = selectedFolderId == null,
                onClick = { onSelectFolder(null) },
                modifier = Modifier.testTag("folder_tab_all")
            )

            folders.forEach { folder ->
                var menuExpanded by remember(folder.id) { mutableStateOf(false) }
                Box {
                    FolderChip(
                        label = folder.name,
                        count = folder.itemCount,
                        selected = selectedFolderId == folder.id,
                        onClick = { onSelectFolder(folder.id) },
                        onMoreClick = { menuExpanded = true },
                        modifier = Modifier.testTag("folder_tab_${folder.id}")
                    )
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Ubah Nama") },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                renameTarget = folder
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Hapus Folder", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                deleteTarget = folder
                            }
                        )
                    }
                }
            }

            SecondaryActionButton(
                text = "Folder Baru",
                icon = Icons.Outlined.CreateNewFolder,
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("new_folder_button")
            )
        }
    }

    if (showCreateDialog) {
        FolderNameDialog(
            title = "Buat Folder Baru",
            initialName = "",
            confirmLabel = "Simpan",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                onCreateFolder(name)
                showCreateDialog = false
            }
        )
    }

    renameTarget?.let { target ->
        FolderNameDialog(
            title = "Ubah Nama Folder",
            initialName = target.name,
            confirmLabel = "Perbarui",
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                onRenameFolder(target.id, newName)
                renameTarget = null
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus Folder?") },
            text = {
                Text("Folder \"${target.name}\" akan dihapus. Item di dalamnya tetap aman dan dipindahkan ke Semua.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteFolder(target.id)
                        if (selectedFolderId == target.id) onSelectFolder(null)
                        deleteTarget = null
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun FolderChip(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) DhanProTheme.colors.inkPill else MaterialTheme.colorScheme.surface
    val borderColor = if (selected) DhanProTheme.colors.inkPill else DhanProTheme.colors.border
    val textColor = if (selected) DhanProTheme.colors.onInkPill else MaterialTheme.colorScheme.onSurface
    val badgeBg = if (selected) Color.White.copy(alpha = 0.18f) else DhanProTheme.colors.subtleSurface

    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = if (onMoreClick != null) 4.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Folder,
            contentDescription = null,
            tint = if (selected) DhanProTheme.colors.onInkPill else DhanProTheme.colors.textSecondary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(badgeBg)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = count.toString(),
                style = TabularMonoSmall,
                color = if (selected) DhanProTheme.colors.onInkPill else DhanProTheme.colors.textSecondary
            )
        }
        if (onMoreClick != null) {
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Opsi Folder $label",
                    tint = if (selected) DhanProTheme.colors.onInkPill else DhanProTheme.colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun FolderNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 80) text = it },
                label = { Text("Nama Folder") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("folder_name_input")
            )
        },
        confirmButton = {
            PrimaryActionButton(
                text = confirmLabel,
                enabled = text.trim().isNotEmpty(),
                onClick = { onConfirm(text.trim()) },
                modifier = Modifier.testTag("folder_confirm_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

/**
 * Clean Tactile Developer Footer displaying the developer contact email.
 * Tapping opens the user's email client safely via ACTION_SENDTO mailto URI.
 */
@Composable
fun DeveloperFooter(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val context = LocalContext.current
    val developerEmail = stringResource(R.string.developer_email)
    val developerLabel = stringResource(R.string.developer_footer_label)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = if (compact) 6.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "DhanPro • $developerLabel",
            style = MaterialTheme.typography.labelSmall,
            color = DhanProTheme.colors.textSecondary
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(DhanProTheme.colors.subtleSurface)
                .border(1.dp, DhanProTheme.colors.border, RoundedCornerShape(50))
                .clickable {
                    runCatching {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:$developerEmail")
                            putExtra(Intent.EXTRA_SUBJECT, "DhanPro App Feedback")
                        }
                        context.startActivity(intent)
                    }
                }
                .padding(horizontal = 12.dp, vertical = 7.dp)
                .testTag("developer_email_footer"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Email,
                contentDescription = "Email Developer",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = developerEmail,
                style = TabularMonoSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

