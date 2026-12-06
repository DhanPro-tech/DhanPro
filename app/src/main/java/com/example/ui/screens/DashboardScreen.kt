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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FocusSessionItem
import com.example.data.model.RoadmapItem
import com.example.data.model.RoadmapNodeItem
import com.example.data.model.RoadmapNodeStatus
import com.example.data.model.TodoItem
import com.example.ui.DashboardMetrics
import com.example.ui.components.BentoCard
import com.example.ui.components.KpiBentoCard
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SecondaryActionButton
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.DhanProTheme
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.TabularMonoMedium
import com.example.ui.theme.TabularMonoSmall
import com.example.util.WorkspaceDateUtils
import java.util.Calendar

private enum class StatsRange(val label: String) {
    DAILY("Harian"),
    WEEKLY("Mingguan"),
    YEARLY("Tahunan")
}

@Composable
fun DashboardScreen(
    userDisplayName: String,
    metrics: DashboardMetrics,
    todos: List<TodoItem>,
    roadmaps: List<RoadmapItem>,
    roadmapNodes: List<RoadmapNodeItem>,
    focusSessions: List<FocusSessionItem>,
    onQuickAddActivity: () -> Unit,
    onQuickWriteNote: () -> Unit,
    onToggleTodo: (TodoItem) -> Unit,
    onOpenRoadmap: (String) -> Unit,
    onLogFocusSession: (Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayIso = remember { WorkspaceDateUtils.todayIso() }
    val weekSlots = remember { WorkspaceDateUtils.currentWeekSlots(todayIso) }
    val todayTodos = remember(todos, todayIso) {
        todos.filter { it.dueDate == todayIso }.sortedBy { it.completed }
    }
    val completedToday = todayTodos.count { it.completed }
    var selectedStatsRange by remember { mutableStateOf(StatsRange.DAILY) }
    var showFocusDialog by remember { mutableStateOf(false) }

    val firstName = remember(userDisplayName) {
        userDisplayName.trim().split(" ").firstOrNull().orEmpty().ifBlank { "Rekan" }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Compact Header
        item {
            BentoCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = WorkspaceDateUtils.todayReadableHeader(),
                    style = TabularMonoSmall,
                    color = DhanProTheme.colors.textSecondary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${WorkspaceDateUtils.greetingByHour()}, $firstName",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                val progressLine = if (todayTodos.isEmpty()) {
                    "Belum ada aktivitas hari ini. Mulai dengan menambahkan satu target fokus."
                } else {
                    "$completedToday dari ${todayTodos.size} aktivitas hari ini selesai • ${metrics.activeRoadmapsCount} roadmap aktif."
                }
                Text(
                    text = progressLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DhanProTheme.colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PrimaryActionButton(
                        text = "Tambah Aktivitas",
                        icon = Icons.Rounded.Add,
                        onClick = onQuickAddActivity,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_add_activity_button")
                    )
                    SecondaryActionButton(
                        text = "Tulis Catatan",
                        icon = Icons.Outlined.EditNote,
                        onClick = onQuickWriteNote,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_write_note_button")
                    )
                }
            }
        }

        // 2. Uniform 2x2 KPI Bento Grid (solid neutral 1dp border, 6dp semantic dot only)
        item {
            val focusHours = metrics.totalFocusMinutes / 60
            val focusRemMins = metrics.totalFocusMinutes % 60
            val focusFormatted = if (focusHours > 0) "${focusHours}j ${focusRemMins}m" else "${focusRemMins}m"

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiBentoCard(
                        label = "Tugas Selesai",
                        value = "${metrics.completedTodosCount}/${metrics.totalTodosCount}",
                        subtitle = if (metrics.totalTodosCount == 0) "Siap dimulai" else "Total seluruh jadwal",
                        dotColor = EmeraldSuccess,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_completed_todos")
                    )
                    KpiBentoCard(
                        label = "Fokus Belajar",
                        value = focusFormatted,
                        subtitle = "${metrics.focusSessionCount} sesi • Ketuk untuk catat",
                        dotColor = AmberWarning,
                        onClick = { showFocusDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_focus_study")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiBentoCard(
                        label = "Progres Roadmap",
                        value = "${metrics.avgRoadmapProgressPercent}%",
                        subtitle = "${metrics.activeRoadmapsCount} peta belajar aktif",
                        dotColor = IndigoPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_roadmap_progress")
                    )
                    KpiBentoCard(
                        label = "Catatan Tersimpan",
                        value = metrics.notesCount.toString(),
                        subtitle = "Notebook pribadi",
                        dotColor = DhanProTheme.colors.textSecondary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_saved_notes")
                    )
                }
            }
        }

        // 3. Weekly Consistency (Streak) — 100% synchronized between title and badge
        item {
            val streakDays = metrics.currentStreakDays
            BentoCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Konsistensi Mingguan ($streakDays Hari)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Senin hingga Minggu • dihitung dari tugas selesai & sesi fokus",
                            style = MaterialTheme.typography.bodySmall,
                            color = DhanProTheme.colors.textSecondary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusBadge(
                        text = "$streakDays Hari Streak",
                        containerColor = if (streakDays > 0) DhanProTheme.colors.warningContainer else DhanProTheme.colors.subtleSurface,
                        contentColor = if (streakDays > 0) MaterialTheme.colorScheme.onTertiaryContainer else DhanProTheme.colors.textSecondary,
                        dotColor = if (streakDays > 0) AmberWarning else DhanProTheme.colors.textSecondary,
                        modifier = Modifier.testTag("streak_badge")
                    )
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    weekSlots.forEach { slot ->
                        val isActiveDay = metrics.activeWeekDates.contains(slot.isoDate)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = slot.dayShort,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (slot.isToday) MaterialTheme.colorScheme.primary else DhanProTheme.colors.textSecondary
                            )
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isActiveDay -> DhanProTheme.colors.successContainer
                                            slot.isToday -> MaterialTheme.colorScheme.primaryContainer
                                            else -> DhanProTheme.colors.subtleSurface
                                        }
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = when {
                                            isActiveDay -> EmeraldSuccess
                                            slot.isToday -> MaterialTheme.colorScheme.primary
                                            else -> DhanProTheme.colors.border
                                        },
                                        shape = RoundedCornerShape(8.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isActiveDay) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Aktif ${slot.dayShort}",
                                        tint = EmeraldSuccess,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text(
                                        text = slot.dayNumber,
                                        style = TabularMonoSmall,
                                        color = if (slot.isToday) MaterialTheme.colorScheme.primary else DhanProTheme.colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Interactive Productivity Statistics Chart (Harian / Mingguan / Tahunan)
        item {
            val chartBars = remember(selectedStatsRange, todos, focusSessions, weekSlots) {
                computeChartPoints(selectedStatsRange, todos, focusSessions, weekSlots)
            }
            BentoCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Statistik Produktivitas",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(DhanProTheme.colors.subtleSurface)
                            .border(1.dp, DhanProTheme.colors.border, RoundedCornerShape(8.dp))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        StatsRange.entries.forEach { range ->
                            val selected = selectedStatsRange == range
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
                                    .clickable { selectedStatsRange = range }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("stats_tab_${range.name.lowercase()}")
                            ) {
                                Text(
                                    text = range.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else DhanProTheme.colors.textSecondary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                ProductivityBarAreaChart(
                    points = chartBars,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                )

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    chartBars.forEach { pt ->
                        Text(
                            text = pt.label,
                            style = TabularMonoSmall,
                            color = DhanProTheme.colors.textSecondary
                        )
                    }
                }
            }
        }

        // 5. Today's Tasks Summary Widget (Checkable directly from Dashboard)
        item {
            BentoCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = DhanProTheme.colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Tugas Hari Ini",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "$completedToday/${todayTodos.size}",
                        style = TabularMonoMedium,
                        color = DhanProTheme.colors.textSecondary
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (todayTodos.isEmpty()) {
                    Text(
                        text = "Belum ada tugas terjadwal hari ini. Ketuk \"Tambah Aktivitas\" di atas untuk memulai.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DhanProTheme.colors.textSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        todayTodos.take(5).forEach { todo ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(DhanProTheme.colors.subtleSurface)
                                    .clickable { onToggleTodo(todo) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = todo.completed,
                                    onCheckedChange = { onToggleTodo(todo) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = EmeraldSuccess,
                                        uncheckedColor = DhanProTheme.colors.textSecondary
                                    ),
                                    modifier = Modifier.testTag("dashboard_todo_check_${todo.id}")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = todo.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = if (todo.completed) DhanProTheme.colors.textSecondary else MaterialTheme.colorScheme.onSurface,
                                        textDecoration = if (todo.completed) TextDecoration.LineThrough else TextDecoration.None,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (todo.timeSlot.isNotBlank() || todo.category.isNotBlank()) {
                                        Text(
                                            text = listOf(todo.timeSlot, todo.category).filter { it.isNotBlank() }.joinToString(" • "),
                                            style = TabularMonoSmall,
                                            color = DhanProTheme.colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Active Learning Roadmaps Summary Widget
        item {
            BentoCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountTree,
                            contentDescription = null,
                            tint = DhanProTheme.colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Roadmap Aktif",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "${roadmaps.size} peta",
                        style = TabularMonoSmall,
                        color = DhanProTheme.colors.textSecondary
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (roadmaps.isEmpty()) {
                    Text(
                        text = "Belum ada Learning Roadmap. Buka tab Roadmap atau buat otomatis lewat AI Assistant.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DhanProTheme.colors.textSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        roadmaps.take(4).forEach { rm ->
                            val nodes = roadmapNodes.filter { it.roadmapId == rm.id }
                            val done = nodes.count { it.statusEnum() == RoadmapNodeStatus.COMPLETED }
                            val pct = if (nodes.isEmpty()) 0f else done.toFloat() / nodes.size.toFloat()

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, DhanProTheme.colors.border, RoundedCornerShape(8.dp))
                                    .clickable { onOpenRoadmap(rm.id) }
                                    .padding(12.dp)
                                    .testTag("dashboard_roadmap_${rm.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = rm.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${(pct * 100).toInt()}%",
                                        style = TabularMonoSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = DhanProTheme.colors.subtleSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFocusDialog) {
        LogFocusSessionDialog(
            onDismiss = { showFocusDialog = false },
            onSave = { mins, topic ->
                onLogFocusSession(mins, topic)
                showFocusDialog = false
            }
        )
    }
}

private data class ChartPoint(val label: String, val value: Float)

private fun computeChartPoints(
    range: StatsRange,
    todos: List<TodoItem>,
    focusSessions: List<FocusSessionItem>,
    weekSlots: List<com.example.util.DaySlot>
): List<ChartPoint> {
    return when (range) {
        StatsRange.DAILY -> {
            weekSlots.map { slot ->
                val taskScore = todos.count { it.completed && (it.completedDate == slot.isoDate || it.dueDate == slot.isoDate) }
                val focusScore = focusSessions.filter { it.date == slot.isoDate }.sumOf { it.durationMinutes } / 25
                ChartPoint(slot.dayShort, (taskScore + focusScore).toFloat())
            }
        }
        StatsRange.WEEKLY -> {
            // Last 4 weeks aggregated
            val cal = Calendar.getInstance()
            (3 downTo 0).map { weeksAgo ->
                val endCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -weeksAgo * 7) }
                val startCal = (endCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -6) }
                val startIso = WorkspaceDateUtils.formatIso(startCal)
                val endIso = WorkspaceDateUtils.formatIso(endCal)
                val tasks = todos.count {
                    val d = it.completedDate.ifBlank { it.dueDate }
                    it.completed && d >= startIso && d <= endIso
                }
                val focus = focusSessions.filter { it.date >= startIso && it.date <= endIso }
                    .sumOf { it.durationMinutes } / 25
                ChartPoint("M-${weeksAgo + 1}", (tasks + focus).toFloat())
            }
        }
        StatsRange.YEARLY -> {
            val cal = Calendar.getInstance()
            val year = cal.get(Calendar.YEAR)
            val months = listOf("Jan", "Mar", "Mei", "Jul", "Sep", "Nov")
            val monthPairs = listOf(1..2, 3..4, 5..6, 7..8, 9..10, 11..12)
            months.mapIndexed { idx, label ->
                val rangeM = monthPairs[idx]
                val count = todos.count {
                    val d = it.completedDate.ifBlank { it.dueDate }
                    it.completed && d.startsWith("$year-") && (d.substring(5, 7).toIntOrNull() in rangeM)
                } + focusSessions.count {
                    it.date.startsWith("$year-") && (it.date.substring(5, 7).toIntOrNull() in rangeM)
                }
                ChartPoint(label, count.toFloat())
            }
        }
    }
}

@Composable
private fun ProductivityBarAreaChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.primary
    val lineColor = EmeraldSuccess
    val gridColor = DhanProTheme.colors.border
    val subtleFill = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val topPad = 12f
        val bottomPad = 12f
        val usableH = (h - topPad - bottomPad).coerceAtLeast(1f)

        // Subtle horizontal architectural reference lines
        for (i in 0..3) {
            val y = topPad + (usableH / 3f) * i
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1f
            )
        }

        if (points.isEmpty()) return@Canvas
        val maxVal = (points.maxOfOrNull { it.value } ?: 0f).coerceAtLeast(4f)
        val slotW = w / points.size.toFloat()
        val barW = (slotW * 0.42f).coerceIn(14f, 36f)

        val centers = mutableListOf<Offset>()
        points.forEachIndexed { index, pt ->
            val ratio = (pt.value / maxVal).coerceIn(0f, 1f)
            val barH = (usableH * ratio).coerceAtLeast(if (pt.value > 0f) 8f else 3f)
            val cx = slotW * index + slotW / 2f
            val topY = topPad + usableH - barH

            drawRoundRect(
                color = if (pt.value > 0f) barColor else gridColor,
                topLeft = Offset(cx - barW / 2f, topY),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(6f, 6f)
            )
            centers.add(Offset(cx, topY))
        }

        // Smooth trend line overlay
        if (centers.size >= 2) {
            val areaPath = Path().apply {
                moveTo(centers.first().x, topPad + usableH)
                centers.forEach { lineTo(it.x, it.y) }
                lineTo(centers.last().x, topPad + usableH)
                close()
            }
            drawPath(path = areaPath, color = subtleFill)

            val linePath = Path().apply {
                moveTo(centers.first().x, centers.first().y)
                for (i in 1 until centers.size) {
                    lineTo(centers[i].x, centers[i].y)
                }
            }
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )
            centers.forEach { pt ->
                drawCircle(color = lineColor, radius = 4.5f, center = pt)
            }
        }
    }
}

@Composable
private fun LogFocusSessionDialog(
    onDismiss: () -> Unit,
    onSave: (Int, String) -> Unit
) {
    var minutes by remember { mutableIntStateOf(25) }
    var topic by remember { mutableStateOf("") }
    val presets = listOf(15, 25, 45, 60)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Timer, contentDescription = null) },
        title = { Text("Catat Sesi Fokus Belajar") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Pilih durasi sesi belajar untuk memperbarui KPI Fokus & Streak harian:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DhanProTheme.colors.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        val active = minutes == preset
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) MaterialTheme.colorScheme.primaryContainer else DhanProTheme.colors.subtleSurface)
                                .border(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else DhanProTheme.colors.border,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { minutes = preset }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${preset}m",
                                style = TabularMonoMedium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = topic,
                    onValueChange = { if (it.length <= 140) topic = it },
                    label = { Text("Topik Belajar (opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            PrimaryActionButton(
                text = "Simpan Sesi",
                onClick = { onSave(minutes, topic.ifBlank { "Sesi Fokus $minutes menit" }) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
