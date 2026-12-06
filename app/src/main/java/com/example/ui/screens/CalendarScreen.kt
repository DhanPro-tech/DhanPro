package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.CalendarEventItem
import com.example.data.model.RoadmapNodeItem
import com.example.data.model.TodoItem
import com.example.ui.components.BentoCard
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.DhanProTheme
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.TabularMonoSmall
import com.example.util.WorkspaceDateUtils
import java.util.Calendar

private enum class CalendarViewMode(val label: String) {
    MONTHLY("Bulanan"),
    WEEKLY("Mingguan")
}

@Composable
fun CalendarScreen(
    todos: List<TodoItem>,
    calendarEvents: List<CalendarEventItem>,
    roadmapNodes: List<RoadmapNodeItem>,
    onCreateEvent: (String, String, String, String, String) -> Unit,
    onDeleteEvent: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayIso = remember { WorkspaceDateUtils.todayIso() }
    val todayCal = remember { Calendar.getInstance() }
    var currentYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var currentMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDate by remember { mutableStateOf(todayIso) }
    var viewMode by remember { mutableStateOf(CalendarViewMode.MONTHLY) }
    var showAddEventDialog by remember { mutableStateOf(false) }

    val monthCells = remember(currentYear, currentMonth) {
        WorkspaceDateUtils.daysInMonthGrid(currentYear, currentMonth)
    }
    val weekSlots = remember(selectedDate) {
        WorkspaceDateUtils.currentWeekSlots(selectedDate)
    }

    val dayTodos = remember(todos, selectedDate) { todos.filter { it.dueDate == selectedDate } }
    val dayEvents = remember(calendarEvents, selectedDate) { calendarEvents.filter { it.date == selectedDate } }
    val dayMilestones = remember(roadmapNodes, selectedDate) {
        roadmapNodes.filter { it.milestoneDate == selectedDate }
    }

    val todoDates = remember(todos) { todos.map { it.dueDate }.toSet() }
    val eventDates = remember(calendarEvents) { calendarEvents.map { it.date }.toSet() }
    val milestoneDates = remember(roadmapNodes) {
        roadmapNodes.mapNotNull { it.milestoneDate.takeIf(String::isNotBlank) }.toSet()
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
                        text = "Kalender",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Tugas harian, agenda & milestone Roadmap",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DhanProTheme.colors.textSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                PrimaryActionButton(
                    text = "Agenda Baru",
                    icon = Icons.Rounded.Add,
                    onClick = { showAddEventDialog = true },
                    modifier = Modifier.testTag("calendar_add_event_button")
                )
            }
        }

        // Calendar Card with Monthly / Weekly toggle
        item {
            BentoCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (currentMonth == 0) {
                                    currentMonth = 11
                                    currentYear -= 1
                                } else {
                                    currentMonth -= 1
                                }
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Bulan Sebelumnya")
                        }
                        Text(
                            text = WorkspaceDateUtils.monthYearLabel(currentYear, currentMonth),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = {
                                if (currentMonth == 11) {
                                    currentMonth = 0
                                    currentYear += 1
                                } else {
                                    currentMonth += 1
                                }
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Bulan Berikutnya")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(DhanProTheme.colors.subtleSurface)
                            .border(1.dp, DhanProTheme.colors.border, RoundedCornerShape(8.dp))
                            .padding(2.dp)
                    ) {
                        CalendarViewMode.entries.forEach { m ->
                            val active = viewMode == m
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                                    .clickable { viewMode = m }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = m.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.primary else DhanProTheme.colors.textSecondary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Day headers
                val dayNames = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
                Row(modifier = Modifier.fillMaxWidth()) {
                    dayNames.forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelMedium,
                            color = DhanProTheme.colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (viewMode == CalendarViewMode.MONTHLY) {
                    val rows = monthCells.chunked(7)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        rows.forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                week.forEach { iso ->
                                    CalendarDayCell(
                                        iso = iso,
                                        isToday = iso == todayIso,
                                        isSelected = iso == selectedDate,
                                        hasTodo = iso != null && todoDates.contains(iso),
                                        hasEvent = iso != null && eventDates.contains(iso),
                                        hasMilestone = iso != null && milestoneDates.contains(iso),
                                        onClick = { if (iso != null) selectedDate = iso },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weekSlots.forEach { slot ->
                            CalendarDayCell(
                                iso = slot.isoDate,
                                isToday = slot.isToday,
                                isSelected = slot.isoDate == selectedDate,
                                hasTodo = todoDates.contains(slot.isoDate),
                                hasEvent = eventDates.contains(slot.isoDate),
                                hasMilestone = milestoneDates.contains(slot.isoDate),
                                onClick = { selectedDate = slot.isoDate },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                // Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CalendarLegendDot(AmberWarning, "Tugas")
                    CalendarLegendDot(EmeraldSuccess, "Agenda")
                    CalendarLegendDot(IndigoPrimary, "Milestone Roadmap")
                }
            }
        }

        // Selected Date Agenda Breakdown
        item {
            BentoCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "Detail Tanggal $selectedDate",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))

                if (dayTodos.isEmpty() && dayEvents.isEmpty() && dayMilestones.isEmpty()) {
                    Text(
                        text = "Tidak ada agenda, tugas, atau milestone Roadmap pada tanggal ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DhanProTheme.colors.textSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        dayMilestones.forEach { node ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountTree,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = node.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Milestone Roadmap • ${node.statusEnum().label}",
                                        style = TabularMonoSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        dayEvents.forEach { ev ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(DhanProTheme.colors.subtleSurface)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ev.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = listOf(ev.timeSlot, ev.category).filter { it.isNotBlank() }.joinToString(" • "),
                                        style = TabularMonoSmall,
                                        color = DhanProTheme.colors.textSecondary
                                    )
                                }
                                IconButton(onClick = { onDeleteEvent(ev.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Hapus Agenda",
                                        tint = DhanProTheme.colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        dayTodos.forEach { todo ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(DhanProTheme.colors.subtleSurface)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = if (todo.completed) EmeraldSuccess else AmberWarning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(todo.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${todo.timeSlot.ifBlank { "Tugas" }} • ${todo.category}",
                                        style = TabularMonoSmall,
                                        color = DhanProTheme.colors.textSecondary
                                    )
                                }
                                StatusBadge(
                                    text = if (todo.completed) "Selesai" else "Aktif",
                                    containerColor = if (todo.completed) DhanProTheme.colors.successContainer else DhanProTheme.colors.warningContainer,
                                    contentColor = if (todo.completed) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEventDialog) {
        var title by remember { mutableStateOf("") }
        var timeSlot by remember { mutableStateOf("10:00") }
        var category by remember { mutableStateOf("Agenda") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddEventDialog = false },
            title = { Text("Agenda Baru ($selectedDate)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 160) title = it },
                        label = { Text("Judul Agenda") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = timeSlot,
                            onValueChange = { if (it.length <= 30) timeSlot = it },
                            label = { Text("Jam") },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = category,
                            onValueChange = { if (it.length <= 50) category = it },
                            label = { Text("Kategori") },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 2000) notes = it },
                        label = { Text("Catatan") },
                        minLines = 2,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                PrimaryActionButton(
                    text = "Simpan",
                    enabled = title.trim().isNotEmpty(),
                    onClick = {
                        onCreateEvent(title.trim(), selectedDate, timeSlot.trim(), category.trim(), notes.trim())
                        showAddEventDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showAddEventDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun CalendarDayCell(
    iso: String?,
    isToday: Boolean,
    isSelected: Boolean,
    hasTodo: Boolean,
    hasEvent: Boolean,
    hasMilestone: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dayNumber = iso?.takeLast(2)?.trimStart('0').orEmpty()
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isToday -> MaterialTheme.colorScheme.primaryContainer
                    else -> Color.Transparent
                }
            )
            .border(
                width = if (isToday && !isSelected) 1.dp else 0.dp,
                color = if (isToday && !isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .then(if (iso != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (iso != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = dayNumber,
                    style = TabularMonoSmall,
                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (hasTodo) {
                        Box(
                            Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color.White else AmberWarning)
                        )
                    }
                    if (hasEvent) {
                        Box(
                            Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color.White else EmeraldSuccess)
                        )
                    }
                    if (hasMilestone) {
                        Box(
                            Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color.White else IndigoPrimary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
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
