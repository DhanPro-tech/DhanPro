package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TodoItem
import com.example.data.model.TodoPriority
import com.example.ui.components.BentoCard
import com.example.ui.components.EmptyWorkspaceState
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.DhanProTheme
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.ui.theme.TabularMonoSmall
import com.example.util.WorkspaceDateUtils

@Composable
fun ScheduleScreen(
    todos: List<TodoItem>,
    initialReminderOnly: Boolean,
    openAddDialogImmediately: Boolean,
    onConsumedOpenAddDialog: () -> Unit,
    onCreateTodo: (String, String, String, String, String, TodoPriority, String, Int) -> Unit,
    onToggleTodo: (TodoItem) -> Unit,
    onDeleteTodo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayIso = remember { WorkspaceDateUtils.todayIso() }
    val weekSlots = remember { WorkspaceDateUtils.currentWeekSlots(todayIso) }
    var selectedDate by remember { mutableStateOf(todayIso) }
    var reminderFilterOnly by remember(initialReminderOnly) { mutableStateOf(initialReminderOnly) }
    var showAddDialog by remember {
        mutableStateOf(
            if (openAddDialogImmediately) {
                onConsumedOpenAddDialog()
                true
            } else false
        )
    }

    val visibleTodos = remember(todos, selectedDate, reminderFilterOnly) {
        todos.filter { todo ->
            if (reminderFilterOnly) {
                todo.reminderTime.isNotBlank()
            } else {
                todo.dueDate == selectedDate
            }
        }.sortedWith(compareBy<TodoItem> { it.completed }.thenBy { it.timeSlot.ifBlank { "99:99" } })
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
                        text = if (reminderFilterOnly) "Pengingat" else "Jadwal & To-Do",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Timeline harian & manajemen prioritas",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DhanProTheme.colors.textSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                PrimaryActionButton(
                    text = "Tambah Tugas",
                    icon = Icons.Rounded.Add,
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("schedule_add_todo_button")
                )
            }
        }

        // Mode Filter (Harian vs Pengingat)
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterPill(
                    label = "Timeline Harian",
                    selected = !reminderFilterOnly,
                    onClick = { reminderFilterOnly = false }
                )
                FilterPill(
                    label = "Pengingat (${todos.count { it.reminderTime.isNotBlank() }})",
                    selected = reminderFilterOnly,
                    onClick = { reminderFilterOnly = true }
                )
            }
        }

        // Tall Ink-Pill Week Strip (Sen-Min) matching Reference 5
        if (!reminderFilterOnly) {
            item {
                BentoCard(
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        weekSlots.forEach { slot ->
                            val isSelected = selectedDate == slot.isoDate
                            val countForDay = todos.count { it.dueDate == slot.isoDate }
                            val pendingForDay = todos.count { it.dueDate == slot.isoDate && !it.completed }

                            Column(
                                modifier = Modifier
                                    .width(44.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(
                                        when {
                                            isSelected -> DhanProTheme.colors.inkPill
                                            slot.isToday -> DhanProTheme.colors.pastelPeach
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable { selectedDate = slot.isoDate }
                                    .padding(vertical = 10.dp)
                                    .testTag("week_strip_${slot.isoDate}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = slot.dayNumber,
                                    style = TabularMonoSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSelected) DhanProTheme.colors.onInkPill else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = slot.dayShort,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) DhanProTheme.colors.onInkPill.copy(alpha = 0.78f) else DhanProTheme.colors.textSecondary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                countForDay == 0 -> Color.Transparent
                                                pendingForDay == 0 -> EmeraldSuccess
                                                isSelected -> DhanProTheme.colors.onInkPill
                                                else -> MaterialTheme.colorScheme.primary
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        if (visibleTodos.isEmpty()) {
            item {
                EmptyWorkspaceState(
                    icon = Icons.Outlined.EventAvailable,
                    title = if (reminderFilterOnly) "Belum Ada Pengingat Aktif" else "Jadwal Kosong di Tanggal Ini",
                    description = "Tambahkan tugas dengan slot waktu, prioritas, dan pengingat agar fokus harian tetap terjaga.",
                    actionLabel = "Tambah Tugas Baru",
                    actionIcon = Icons.Rounded.Add,
                    onAction = { showAddDialog = true },
                    usePrimaryCta = false
                )
            }
        } else {
            items(visibleTodos, key = { it.id }) { todo ->
                TimelineTodoCard(
                    todo = todo,
                    onToggle = { onToggleTodo(todo) },
                    onDelete = { onDeleteTodo(todo.id) }
                )
            }
        }
    }

    if (showAddDialog) {
        AddTodoDialog(
            defaultDate = selectedDate,
            onDismiss = { showAddDialog = false },
            onSave = { title, notes, date, timeSlot, category, priority, reminder, focusMins ->
                onCreateTodo(title, notes, date, timeSlot, category, priority, reminder, focusMins)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) DhanProTheme.colors.inkPill else MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                if (selected) DhanProTheme.colors.inkPill else DhanProTheme.colors.border,
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) DhanProTheme.colors.onInkPill else DhanProTheme.colors.textSecondary
        )
    }
}

/**
 * Time-slotted Vertical Timeline Card with left connector rail and pastel-tinted rounded card
 * (inspired by References 3, 5, and 7).
 */
@Composable
private fun TimelineTodoCard(
    todo: TodoItem,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val priority = todo.priorityEnum()
    val (prioBg, prioFg, prioDot) = when (priority) {
        TodoPriority.HIGH -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            RoseError
        )
        TodoPriority.MEDIUM -> Triple(
            DhanProTheme.colors.warningContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            AmberWarning
        )
        TodoPriority.LOW -> Triple(
            MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
            DhanProTheme.colors.textSecondary,
            DhanProTheme.colors.textSecondary
        )
    }

    val cardTint = when {
        todo.completed -> DhanProTheme.colors.subtleSurface
        priority == TodoPriority.HIGH -> DhanProTheme.colors.pastelLavender
        priority == TodoPriority.MEDIUM -> DhanProTheme.colors.pastelPeach
        else -> DhanProTheme.colors.pastelMint
    }

    val daysLeft = remember(todo.dueDate) { WorkspaceDateUtils.daysUntil(todo.dueDate) }
    val countdownLabel = when {
        todo.completed -> "Selesai"
        daysLeft == null -> todo.dueDate
        daysLeft < 0 -> "Terlambat ${-daysLeft}h"
        daysLeft == 0 -> "Hari ini"
        daysLeft == 1 -> "Besok"
        else -> "H-$daysLeft"
    }

    val railAccent = if (todo.completed) EmeraldSuccess else MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .testTag("todo_card_${todo.id}"),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left Timeline Rail (Time + Circular Node + Vertical Line)
        Column(
            modifier = Modifier
                .width(50.dp)
                .fillMaxHeight()
                .padding(top = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = todo.timeSlot.ifBlank { "—" },
                style = TabularMonoSmall,
                fontWeight = FontWeight.Bold,
                color = DhanProTheme.colors.textSecondary,
                maxLines = 1
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (todo.completed) EmeraldSuccess else MaterialTheme.colorScheme.surface)
                    .border(2.5.dp, railAccent, CircleShape)
            )
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .weight(1f)
                    .padding(top = 4.dp)
                    .background(DhanProTheme.colors.border)
            )
        }

        // Right Pastel Rounded Task Block
        Surface(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            color = cardTint,
            border = androidx.compose.foundation.BorderStroke(1.dp, DhanProTheme.colors.border),
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Checkbox(
                    checked = todo.completed,
                    onCheckedChange = { onToggle() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = EmeraldSuccess,
                        uncheckedColor = DhanProTheme.colors.textSecondary
                    ),
                    modifier = Modifier.testTag("todo_checkbox_${todo.id}")
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(
                            text = countdownLabel,
                            containerColor = if (todo.completed) DhanProTheme.colors.pastelMint else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            contentColor = if (todo.completed) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                        if (todo.reminderTime.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Alarm,
                                    contentDescription = "Pengingat",
                                    tint = AmberWarning,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = todo.reminderTime,
                                    style = TabularMonoSmall,
                                    color = DhanProTheme.colors.textSecondary
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = todo.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (todo.completed) DhanProTheme.colors.textSecondary else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (todo.completed) TextDecoration.LineThrough else TextDecoration.None
                    )
                    if (todo.notes.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = todo.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = DhanProTheme.colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(
                            text = priority.label,
                            containerColor = prioBg,
                            contentColor = prioFg,
                            dotColor = prioDot
                        )
                        if (todo.category.isNotBlank()) {
                            StatusBadge(
                                text = todo.category,
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                contentColor = DhanProTheme.colors.textSecondary
                            )
                        }
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Hapus Tugas",
                        tint = DhanProTheme.colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddTodoDialog(
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, TodoPriority, String, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf(defaultDate) }
    var timeSlot by remember { mutableStateOf("09:00") }
    var category by remember { mutableStateOf("Fokus") }
    var priority by remember { mutableStateOf(TodoPriority.MEDIUM) }
    var reminder by remember { mutableStateOf("08:45") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Aktivitas / Tugas") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 200) title = it },
                    label = { Text("Judul Aktivitas") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("todo_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dueDate,
                        onValueChange = { if (it.length <= 20) dueDate = it },
                        label = { Text("Tanggal") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = timeSlot,
                        onValueChange = { if (it.length <= 30) timeSlot = it },
                        label = { Text("Jam") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { if (it.length <= 50) category = it },
                        label = { Text("Kategori") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = reminder,
                        onValueChange = { if (it.length <= 30) reminder = it },
                        label = { Text("Pengingat") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Prioritas", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TodoPriority.entries.forEach { p ->
                        val active = priority == p
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) MaterialTheme.colorScheme.primaryContainer else DhanProTheme.colors.subtleSurface)
                                .border(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else DhanProTheme.colors.border,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable { priority = p }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = p.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 2000) notes = it },
                    label = { Text("Catatan Singkat (opsional)") },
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
                    onSave(
                        title.trim(),
                        notes.trim(),
                        dueDate.trim().ifBlank { defaultDate },
                        timeSlot.trim(),
                        category.trim(),
                        priority,
                        reminder.trim(),
                        25
                    )
                },
                modifier = Modifier.testTag("save_todo_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
