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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.model.FocusSessionItem
import com.example.data.model.RoadmapItem
import com.example.data.model.RoadmapNodeItem
import com.example.data.model.RoadmapNodeStatus
import com.example.data.model.TodoItem
import com.example.ui.DashboardMetrics
import com.example.ui.components.BentoCard
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.KpiBentoCard
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DhanProTheme
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.ElectricLimeInk
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.MarigoldAccent
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.SparkLavender
import com.example.ui.theme.SparkMint
import com.example.ui.theme.SparkPeach
import com.example.ui.theme.SparkSky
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
    val heroProgressPercent = remember(todayTodos, completedToday, metrics.avgRoadmapProgressPercent) {
        if (todayTodos.isNotEmpty()) {
            ((completedToday.toFloat() / todayTodos.size.toFloat()) * 100f).toInt().coerceIn(0, 100)
        } else {
            metrics.avgRoadmapProgressPercent
        }
    }

    var selectedStatsRange by remember { mutableStateOf(StatsRange.DAILY) }
    var showFocusDialog by remember { mutableStateOf(false) }

    val firstName = remember(userDisplayName) {
        userDisplayName.trim().split(" ").firstOrNull().orEmpty().ifBlank { "Rekan" }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Editorial Greeting + Deep Forest Teal Hero Progress Card with Marigold Donut Ring
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(modifier = Modifier.padding(horizontal = 2.dp)) {
                    Text(
                        text = WorkspaceDateUtils.todayReadableHeader(),
                        style = TabularMonoSmall,
                        color = DhanProTheme.colors.textSecondary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = buildAnnotatedString {
                            append("${WorkspaceDateUtils.greetingByHour()}, ")
                            withStyle(SpanStyle(color = MarigoldAccent, fontWeight = FontWeight.ExtraBold)) {
                                append(firstName)
                            }
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                // Deep Teal Hero Card (inspired by reference productivity hero banner)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = DhanProTheme.colors.heroCard,
                    shadowElevation = 0.dp
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = when {
                                        todayTodos.isEmpty() -> "Siap mulai target fokus hari ini?"
                                        completedToday == todayTodos.size -> "Luar biasa! Semua rencana hari ini selesai"
                                        else -> "Rencana hari ini berjalan dengan baik"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = DhanProTheme.colors.onHeroCard
                                )
                                Text(
                                    text = if (todayTodos.isEmpty()) {
                                        "${metrics.activeRoadmapsCount} roadmap aktif • Tambahkan aktivitas pertama."
                                    } else {
                                        "$completedToday dari ${todayTodos.size} tugas selesai • ${metrics.activeRoadmapsCount} roadmap aktif."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Circular Progress Donut Ring
                            Box(
                                modifier = Modifier.size(78.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeW = 10.dp.toPx()
                                    val inset = strokeW / 2f
                                    val arcSize = Size(size.width - strokeW, size.height - strokeW)
                                    drawArc(
                                        color = Color.White.copy(alpha = 0.16f),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                    )
                                    val sweep = (heroProgressPercent / 100f) * 360f
                                    if (sweep > 0f) {
                                        drawArc(
                                            color = MarigoldAccent,
                                            startAngle = -90f,
                                            sweepAngle = sweep.coerceAtLeast(14f),
                                            useCenter = false,
                                            topLeft = Offset(inset, inset),
                                            size = arcSize,
                                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                        )
                                    }
                                }
                                Text(
                                    text = "$heroProgressPercent%",
                                    style = TabularMonoMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onQuickAddActivity,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MarigoldAccent,
                                    contentColor = ObsidianInk
                                ),
                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dashboard_add_activity_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Tambah Aktivitas",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = onQuickWriteNote,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White.copy(alpha = 0.15f),
                                    contentColor = Color.White
                                ),
                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dashboard_write_note_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EditNote,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Tulis Catatan",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. 2x2 Tactile Pastel Overview Grid with Smooth Mini Sparklines
        item {
            val focusHours = metrics.totalFocusMinutes / 60
            val focusRemMins = metrics.totalFocusMinutes % 60
            val focusFormatted = if (focusHours > 0) "${focusHours}j ${focusRemMins}m" else "${focusRemMins}m"

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Ringkasan",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiBentoCard(
                        label = "Tugas Selesai",
                        value = "${metrics.completedTodosCount}/${metrics.totalTodosCount}",
                        subtitle = if (metrics.totalTodosCount == 0) "Siap dimulai" else "Total jadwal",
                        dotColor = SparkLavender,
                        pastelContainer = DhanProTheme.colors.pastelLavender,
                        sparklinePoints = listOf(0.32f, 0.85f, 0.42f, 0.78f, 0.56f, 0.88f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_completed_todos")
                    )
                    KpiBentoCard(
                        label = "Fokus Belajar",
                        value = focusFormatted,
                        subtitle = "${metrics.focusSessionCount} sesi • Catat",
                        dotColor = SparkPeach,
                        pastelContainer = DhanProTheme.colors.pastelPeach,
                        sparklinePoints = listOf(0.45f, 0.30f, 0.82f, 0.48f, 0.90f, 0.68f),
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
                        label = "Roadmap",
                        value = "${metrics.avgRoadmapProgressPercent}%",
                        subtitle = "${metrics.activeRoadmapsCount} peta aktif",
                        dotColor = SparkSky,
                        pastelContainer = DhanProTheme.colors.pastelSky,
                        sparklinePoints = listOf(0.25f, 0.55f, 0.48f, 0.72f, 0.65f, 0.92f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_roadmap_progress")
                    )
                    KpiBentoCard(
                        label = "Catatan",
                        value = metrics.notesCount.toString(),
                        subtitle = "Notebook privat",
                        dotColor = SparkMint,
                        pastelContainer = DhanProTheme.colors.pastelMint,
                        sparklinePoints = listOf(0.40f, 0.68f, 0.52f, 0.86f, 0.70f, 0.82f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_saved_notes")
                    )
                }
            }
        }

        // 3. Expressive Weekly Consistency Streak Card (Lime Lightning Circles)
        item {
            val streakDays = metrics.currentStreakDays
            BentoCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Konsistensi Mingguan ($streakDays Hari)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Senin–Minggu • dihitung dari tugas selesai & sesi fokus",
                            style = MaterialTheme.typography.bodySmall,
                            color = DhanProTheme.colors.textSecondary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (streakDays > 0) ElectricLime else DhanProTheme.colors.subtleSurface)
                            .border(
                                1.dp,
                                if (streakDays > 0) ElectricLimeInk.copy(alpha = 0.25f) else DhanProTheme.colors.border,
                                RoundedCornerShape(50)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("streak_badge"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = if (streakDays > 0) ElectricLimeInk else DhanProTheme.colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$streakDays Hari",
                            style = TabularMonoSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (streakDays > 0) ElectricLimeInk else DhanProTheme.colors.textSecondary
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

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
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isActiveDay -> ElectricLime
                                            slot.isToday -> MaterialTheme.colorScheme.primaryContainer
                                            else -> DhanProTheme.colors.subtleSurface
                                        }
                                    )
                                    .border(
                                        width = if (isActiveDay || slot.isToday) 1.5.dp else 1.dp,
                                        color = when {
                                            isActiveDay -> ElectricLimeInk.copy(alpha = 0.45f)
                                            slot.isToday -> MaterialTheme.colorScheme.primary
                                            else -> DhanProTheme.colors.border
                                        },
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isActiveDay) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = "Aktif ${slot.dayShort}",
                                        tint = ElectricLimeInk,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = slot.dayNumber,
                                        style = TabularMonoSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (slot.isToday) MaterialTheme.colorScheme.primary else DhanProTheme.colors.textSecondary
                                    )
                                }
                            }
                            Text(
                                text = slot.dayShort,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (slot.isToday) FontWeight.Bold else FontWeight.Medium,
                                color = if (slot.isToday) MaterialTheme.colorScheme.primary else DhanProTheme.colors.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // 4. Pill-Track Productivity Chart (Harian / Mingguan / Tahunan)
        item {
            val chartBars = remember(selectedStatsRange, todos, focusSessions, weekSlots) {
                computeChartPoints(selectedStatsRange, todos, focusSessions, weekSlots)
            }
            BentoCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Statistik Fokus",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(DhanProTheme.colors.subtleSurface)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        StatsRange.entries.forEach { range ->
                            val selected = selectedStatsRange == range
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) DhanProTheme.colors.inkPill else Color.Transparent)
                                    .clickable { selectedStatsRange = range }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("stats_tab_${range.name.lowercase()}")
                            ) {
                                Text(
                                    text = range.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) DhanProTheme.colors.onInkPill else DhanProTheme.colors.textSecondary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                ProductivityPillBarChart(
                    points = chartBars,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                )

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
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
            BentoCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(DhanProTheme.colors.pastelMint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = SparkMint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "Tugas Hari Ini",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    StatusBadge(
                        text = "$completedToday/${todayTodos.size}",
                        containerColor = DhanProTheme.colors.pastelMint,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }

                Spacer(Modifier.height(12.dp))

                if (todayTodos.isEmpty()) {
                    Text(
                        text = "Belum ada tugas terjadwal hari ini. Ketuk \"Tambah Aktivitas\" di kartu atas untuk memulai.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DhanProTheme.colors.textSecondary
                    )
                } else {
                    val rowTints = listOf(
                        DhanProTheme.colors.pastelPeach,
                        DhanProTheme.colors.pastelMint,
                        DhanProTheme.colors.pastelLavender,
                        DhanProTheme.colors.pastelSky
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        todayTodos.take(5).forEachIndexed { idx, todo ->
                            val rowBg = if (todo.completed) DhanProTheme.colors.subtleSurface else rowTints[idx % rowTints.size]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(rowBg)
                                    .clickable { onToggleTodo(todo) }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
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
                                        fontWeight = FontWeight.SemiBold,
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

        // 6. Active Learning Roadmaps Widget
        item {
            BentoCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(DhanProTheme.colors.pastelLavender),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountTree,
                                contentDescription = null,
                                tint = SparkLavender,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "Lanjutkan Belajar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    StatusBadge(
                        text = "${roadmaps.size} peta",
                        containerColor = DhanProTheme.colors.pastelLavender,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(Modifier.height(12.dp))

                if (roadmaps.isEmpty()) {
                    Text(
                        text = "Belum ada Learning Roadmap. Buka tab Roadmap atau buat otomatis lewat AI Assistant.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DhanProTheme.colors.textSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        roadmaps.take(4).forEachIndexed { idx, rm ->
                            val nodes = roadmapNodes.filter { it.roadmapId == rm.id }
                            val done = nodes.count { it.statusEnum() == RoadmapNodeStatus.COMPLETED }
                            val pct = if (nodes.isEmpty()) 0f else done.toFloat() / nodes.size.toFloat()
                            val barAccent = when (idx % 3) {
                                0 -> IndigoPrimary
                                1 -> SparkMint
                                else -> SparkPeach
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(DhanProTheme.colors.subtleSurface)
                                    .clickable { onOpenRoadmap(rm.id) }
                                    .padding(14.dp)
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
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${(pct * 100).toInt()}%",
                                        style = TabularMonoSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = barAccent
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape),
                                    color = barAccent,
                                    trackColor = MaterialTheme.colorScheme.surface
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Developer Contact Footer
        item {
            DeveloperFooter(modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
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

/**
 * Rounded Pill-Track Bar Chart with smooth Bezier accent overlay (inspired by references 13 & 21).
 */
@Composable
private fun ProductivityPillBarChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.primary
    val highlightColor = MarigoldAccent
    val trackColor = DhanProTheme.colors.subtleSurface
    val lineColor = SparkMint

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val topPad = 12f
        val bottomPad = 6f
        val usableH = (h - topPad - bottomPad).coerceAtLeast(1f)

        if (points.isEmpty()) return@Canvas
        val maxVal = (points.maxOfOrNull { it.value } ?: 0f).coerceAtLeast(4f)
        val peakVal = points.maxOfOrNull { it.value } ?: 0f
        val slotW = w / points.size.toFloat()
        val barW = (slotW * 0.34f).coerceIn(16f, 28f)
        val radius = CornerRadius(barW / 2f, barW / 2f)

        val centers = mutableListOf<Offset>()
        points.forEachIndexed { index, pt ->
            val cx = slotW * index + slotW / 2f
            // Soft pill background track
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(cx - barW / 2f, topPad),
                size = Size(barW, usableH),
                cornerRadius = radius
            )

            val ratio = (pt.value / maxVal).coerceIn(0f, 1f)
            val barH = (usableH * ratio).coerceAtLeast(if (pt.value > 0f) barW else 0f)
            val topY = topPad + usableH - barH

            if (barH > 0f) {
                val fillColor = if (peakVal > 0f && pt.value == peakVal) highlightColor else barColor
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset(cx - barW / 2f, topY),
                    size = Size(barW, barH),
                    cornerRadius = radius
                )
            }
            centers.add(Offset(cx, if (barH > 0f) topY else topPad + usableH - 4f))
        }

        if (centers.size >= 2) {
            val curvePath = Path().apply {
                moveTo(centers.first().x, centers.first().y)
                for (i in 1 until centers.size) {
                    val prev = centers[i - 1]
                    val curr = centers[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }
            drawPath(
                path = curvePath,
                color = lineColor,
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
            centers.forEach { pt ->
                drawCircle(color = Color.White, radius = 6f, center = pt)
                drawCircle(color = lineColor, radius = 4f, center = pt)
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
                                .clip(RoundedCornerShape(50))
                                .background(if (active) DhanProTheme.colors.inkPill else DhanProTheme.colors.subtleSurface)
                                .clickable { minutes = preset }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${preset}m",
                                style = TabularMonoMedium,
                                color = if (active) DhanProTheme.colors.onInkPill else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = topic,
                    onValueChange = { if (it.length <= 140) topic = it },
                    label = { Text("Topik Belajar (opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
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
