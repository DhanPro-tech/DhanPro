package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.StorageMode
import com.example.ui.auth.signOutUser
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.StatusBadge
import com.example.ui.components.architecturalGridBackground
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LearningRoadmapScreen
import com.example.ui.screens.MindMapScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SettingsCloudAiScreen
import com.example.ui.screens.WishTreeScreen
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.DeepTealHero
import com.example.ui.theme.DhanProTheme
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

enum class WorkspaceRoute(
    val routeId: String,
    val label: String,
    val outlinedIcon: ImageVector,
    val filledIcon: ImageVector
) {
    HOME("dashboard", "Home", Icons.Outlined.Dashboard, Icons.Rounded.Dashboard),
    ROADMAP("roadmap", "Roadmap", Icons.Outlined.AccountTree, Icons.Rounded.AccountTree),
    AI("ai_assistant", "AI", Icons.Outlined.AutoAwesome, Icons.Rounded.AutoAwesome),
    NOTES("notes", "Notes", Icons.Outlined.Description, Icons.Rounded.Description),
    SCHEDULE("schedule", "Jadwal", Icons.Outlined.Checklist, Icons.Rounded.Checklist),
    MIND_MAP("mind_map", "Mind Map", Icons.Outlined.Hub, Icons.Outlined.Hub),
    CALENDAR("calendar", "Kalender", Icons.Outlined.CalendarMonth, Icons.Outlined.CalendarMonth),
    WISH_TREE("wish_tree", "Pohon Harapan", Icons.Outlined.Park, Icons.Outlined.Park),
    REMINDERS("reminders", "Pengingat", Icons.Outlined.Alarm, Icons.Outlined.Alarm),
    SETTINGS("settings_cloud_ai", "Pengaturan Cloud & AI", Icons.Outlined.Settings, Icons.Outlined.Settings)
}

@Composable
fun DhanProAppShell(
    viewModel: DhanProViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val roadmapFolders by viewModel.roadmapFolders.collectAsStateWithLifecycle()
    val roadmaps by viewModel.roadmaps.collectAsStateWithLifecycle()
    val roadmapNodes by viewModel.roadmapNodes.collectAsStateWithLifecycle()
    val mindMapFolders by viewModel.mindMapFolders.collectAsStateWithLifecycle()
    val mindMaps by viewModel.mindMaps.collectAsStateWithLifecycle()
    val noteFolders by viewModel.noteFolders.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val chatSessions by viewModel.chatSessions.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val activeChatSessionId by viewModel.activeChatSessionId.collectAsStateWithLifecycle()
    val aiStreamState by viewModel.aiStreamState.collectAsStateWithLifecycle()
    val isConvertingToRoadmap by viewModel.isConvertingToRoadmap.collectAsStateWithLifecycle()
    val todos by viewModel.todos.collectAsStateWithLifecycle()
    val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val wishes by viewModel.wishes.collectAsStateWithLifecycle()
    val focusSessions by viewModel.focusSessions.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val syncError by viewModel.syncError.collectAsStateWithLifecycle()
    val aiTestResult by viewModel.aiTestResult.collectAsStateWithLifecycle()
    val isTestingAi by viewModel.isTestingAi.collectAsStateWithLifecycle()
    val supabaseTestResult by viewModel.supabaseTestResult.collectAsStateWithLifecycle()
    val isTestingSupabase by viewModel.isTestingSupabase.collectAsStateWithLifecycle()

    val currentUser = Firebase.auth.currentUser
    val userDisplayName = currentUser?.displayName.orEmpty()
    val userEmail = currentUser?.email.orEmpty()

    var currentRoute by remember { mutableStateOf(WorkspaceRoute.HOME) }
    var openRoadmapId by remember { mutableStateOf<String?>(null) }
    var openNewNoteEditor by remember { mutableStateOf(false) }
    var openAddTodoDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    if (currentRoute != WorkspaceRoute.HOME) {
        BackHandler {
            currentRoute = WorkspaceRoute.HOME
        }
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val bottomTabs = remember {
        listOf(
            WorkspaceRoute.HOME,
            WorkspaceRoute.ROADMAP,
            WorkspaceRoute.AI,
            WorkspaceRoute.NOTES,
            WorkspaceRoute.SCHEDULE
        )
    }

    val honestBadgeText = when {
        syncError != null -> "Mode Lokal"
        else -> settings.storageMode.badgeText
    }
    val honestBadgeIsSynced = syncError == null && settings.storageMode != StorageMode.LOCAL

    val mainContent: @Composable (Modifier) -> Unit = { contentModifier ->
        Box(
            modifier = contentModifier
                .fillMaxSize()
                .architecturalGridBackground()
        ) {
            when (currentRoute) {
                WorkspaceRoute.HOME -> DashboardScreen(
                    userDisplayName = userDisplayName,
                    metrics = metrics,
                    todos = todos,
                    roadmaps = roadmaps,
                    roadmapNodes = roadmapNodes,
                    focusSessions = focusSessions,
                    onQuickAddActivity = {
                        openAddTodoDialog = true
                        currentRoute = WorkspaceRoute.SCHEDULE
                    },
                    onQuickWriteNote = {
                        openNewNoteEditor = true
                        currentRoute = WorkspaceRoute.NOTES
                    },
                    onToggleTodo = { viewModel.toggleTodo(it) },
                    onOpenRoadmap = { rmId ->
                        openRoadmapId = rmId
                        currentRoute = WorkspaceRoute.ROADMAP
                    },
                    onLogFocusSession = { mins, topic -> viewModel.logFocusSession(mins, topic) }
                )

                WorkspaceRoute.ROADMAP -> LearningRoadmapScreen(
                    folders = roadmapFolders,
                    roadmaps = roadmaps,
                    allNodes = roadmapNodes,
                    initialOpenRoadmapId = openRoadmapId,
                    onClearInitialRoadmap = { openRoadmapId = null },
                    onCreateFolder = { viewModel.createFolder("roadmap_folders", it) },
                    onRenameFolder = { id, name -> viewModel.renameFolder("roadmap_folders", id, name) },
                    onDeleteFolder = { viewModel.deleteFolder("roadmap_folders", it) },
                    onCreateRoadmap = { fId, title, desc, cb -> viewModel.createRoadmap(fId, title, desc, cb) },
                    onDeleteRoadmap = { viewModel.deleteRoadmap(it) },
                    onAddNode = { rmId, pId, title, sum, date -> viewModel.addRoadmapNode(rmId, pId, title, sum, date) },
                    onUpdateNode = { nId, title, st, notes, sum, links, chk, date ->
                        viewModel.updateRoadmapNode(nId, title, st, notes, sum, links, chk, date)
                    },
                    onDeleteNode = { viewModel.deleteRoadmapNode(it) }
                )

                WorkspaceRoute.MIND_MAP -> MindMapScreen(
                    folders = mindMapFolders,
                    mindMaps = mindMaps,
                    onCreateFolder = { viewModel.createFolder("mind_map_folders", it) },
                    onRenameFolder = { id, name -> viewModel.renameFolder("mind_map_folders", id, name) },
                    onDeleteFolder = { viewModel.deleteFolder("mind_map_folders", it) },
                    onCreateMindMap = { fId, title, cb -> viewModel.createMindMap(fId, title, cb) },
                    onSaveMindMapNodes = { id, title, nodes -> viewModel.saveMindMapNodes(id, title, nodes) },
                    onDeleteMindMap = { viewModel.deleteMindMap(it) },
                    onConvertBranchToTodo = { branch, mmTitle -> viewModel.convertMindMapBranchToTodo(branch, mmTitle) }
                )

                WorkspaceRoute.AI -> AiAssistantScreen(
                    userDisplayName = userDisplayName,
                    sessions = chatSessions,
                    allMessages = chatMessages,
                    activeSessionId = activeChatSessionId,
                    streamState = aiStreamState,
                    isConvertingToRoadmap = isConvertingToRoadmap,
                    noteFolders = noteFolders,
                    roadmapFolders = roadmapFolders,
                    onSelectSession = { viewModel.selectChatSession(it) },
                    onNewChat = { viewModel.startNewChatSession() },
                    onDeleteSession = { viewModel.deleteChatSession(it) },
                    onSendMessage = { viewModel.sendAiMessage(it) },
                    onSaveReplyToNotes = { reply, fId, title -> viewModel.saveAiReplyToNotes(reply, fId, title) },
                    onConvertReplyToRoadmap = { reply, fId, title ->
                        viewModel.convertAiReplyToRoadmap(reply, fId, title) { createdId ->
                            openRoadmapId = createdId
                            currentRoute = WorkspaceRoute.ROADMAP
                        }
                    }
                )

                WorkspaceRoute.NOTES -> NotesScreen(
                    folders = noteFolders,
                    notes = notes,
                    startInNewEditor = openNewNoteEditor,
                    onConsumedStartInNewEditor = { openNewNoteEditor = false },
                    onCreateFolder = { viewModel.createFolder("note_folders", it) },
                    onRenameFolder = { id, name -> viewModel.renameFolder("note_folders", id, name) },
                    onDeleteFolder = { viewModel.deleteFolder("note_folders", it) },
                    onSaveNote = { id, fId, t, c, cat, paper, pin, chk, photos, cb ->
                        viewModel.saveNote(id, fId, t, c, cat, paper, pin, chk, photos, cb)
                    },
                    onTogglePin = { id, pin -> viewModel.toggleNotePinned(id, pin) },
                    onUpdateChecklist = { id, chk -> viewModel.updateNoteChecklist(id, chk) },
                    onDeleteNote = { viewModel.deleteNote(it) },
                    onPersistPickedPhotos = { uris, cb -> viewModel.persistPickedNotePhotos(uris, cb) }
                )

                WorkspaceRoute.SCHEDULE, WorkspaceRoute.REMINDERS -> ScheduleScreen(
                    todos = todos,
                    initialReminderOnly = currentRoute == WorkspaceRoute.REMINDERS,
                    openAddDialogImmediately = openAddTodoDialog,
                    onConsumedOpenAddDialog = { openAddTodoDialog = false },
                    onCreateTodo = { t, n, d, ts, cat, p, rem, mins ->
                        viewModel.createTodo(t, n, d, ts, cat, p, rem, mins)
                    },
                    onToggleTodo = { viewModel.toggleTodo(it) },
                    onDeleteTodo = { viewModel.deleteTodo(it) }
                )

                WorkspaceRoute.CALENDAR -> CalendarScreen(
                    todos = todos,
                    calendarEvents = calendarEvents,
                    roadmapNodes = roadmapNodes,
                    onCreateEvent = { t, d, ts, cat, n -> viewModel.createCalendarEvent(t, d, ts, cat, n) },
                    onDeleteEvent = { viewModel.deleteCalendarEvent(it) }
                )

                WorkspaceRoute.WISH_TREE -> WishTreeScreen(
                    wishes = wishes,
                    onCreateWish = { t, n -> viewModel.createWish(t, n) },
                    onUpdateWish = { id, st, n, refs -> viewModel.updateWish(id, st, n, refs) },
                    onDeleteWish = { viewModel.deleteWish(it) }
                )

                WorkspaceRoute.SETTINGS -> SettingsCloudAiScreen(
                    userEmail = userEmail,
                    userName = userDisplayName,
                    settings = settings,
                    aiTestResult = aiTestResult,
                    isTestingAi = isTestingAi,
                    supabaseTestResult = supabaseTestResult,
                    isTestingSupabase = isTestingSupabase,
                    onSetThemeMode = { viewModel.setThemeMode(it) },
                    onSetStorageMode = { viewModel.setStorageMode(it) },
                    onSaveSupabaseConfig = { u, k -> viewModel.saveSupabaseConfig(u, k) },
                    onTestSupabaseConnection = { u, k -> viewModel.testSupabaseConnection(u, k) },
                    onSetAiProviderMode = { viewModel.setAiProviderMode(it) },
                    onSavePersonalGeminiKey = { viewModel.savePersonalGeminiKey(it) },
                    onTestAiConnection = { m, k -> viewModel.testAiConnection(m, k) },
                    onSignOut = {
                        signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
                    }
                )
            }
        }
    }

    val sidebarContent: @Composable (() -> Unit) -> Unit = { closeDrawer ->
        SidebarContent(
            currentRoute = currentRoute,
            themeMode = settings.themeMode,
            userDisplayName = userDisplayName,
            onSelectRoute = { route ->
                currentRoute = route
                closeDrawer()
            },
            onSelectTheme = { viewModel.setThemeMode(it) },
            onOpenAbout = {
                closeDrawer()
                showAboutDialog = true
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        if (isExpanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .width(264.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, DhanProTheme.colors.border)
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    sidebarContent {}
                }
                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        EditorialTopBar(
                            title = currentRoute.label,
                            userInitial = userDisplayName.firstOrNull()?.uppercase() ?: "D",
                            showMenuButton = false,
                            onMenuClick = {},
                            badgeText = honestBadgeText,
                            isSynced = honestBadgeIsSynced,
                            onBadgeClick = { currentRoute = WorkspaceRoute.SETTINGS }
                        )
                    }
                ) { padding ->
                    mainContent(Modifier.padding(padding))
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = MaterialTheme.colorScheme.surface,
                        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                        modifier = Modifier.width(292.dp)
                    ) {
                        sidebarContent { scope.launch { drawerState.close() } }
                    }
                }
            ) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        EditorialTopBar(
                            title = currentRoute.label,
                            userInitial = userDisplayName.firstOrNull()?.uppercase() ?: "D",
                            showMenuButton = true,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            badgeText = honestBadgeText,
                            isSynced = honestBadgeIsSynced,
                            onBadgeClick = { currentRoute = WorkspaceRoute.SETTINGS }
                        )
                    },
                    bottomBar = {
                        FloatingPillBottomDock(
                            tabs = bottomTabs,
                            currentRoute = currentRoute,
                            onSelectTab = { currentRoute = it }
                        )
                    }
                ) { padding ->
                    mainContent(Modifier.padding(padding))
                }
            }
        }
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("Tentang DhanPro") },
            text = {
                Text(
                    "DhanPro adalah ruang kerja produktivitas 100% personal dengan antarmuka Tactile Pastel Studio. " +
                        "Seluruh data Learning Roadmap, Mind Map, Catatan, Jadwal, Kalender, AI Assistant, dan Pohon Harapan " +
                        "bersifat privat milik akun Anda sendiri dengan dukungan Cloud Firebase, Supabase opsional, dan cache lokal offline.\n\n" +
                        "Kontak Developer: daniproject110@gmail.com"
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Tutup") }
            }
        )
    }
}

/**
 * Floating Pill Bottom Navigation Dock (inspired by tactile floating navigation bars in references).
 * Explicitly respects WindowInsets.navigationBars to prevent gesture pill overlap.
 */
@Composable
private fun FloatingPillBottomDock(
    tabs: List<WorkspaceRoute>,
    currentRoute: WorkspaceRoute,
    onSelectTab: (WorkspaceRoute) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, DhanProTheme.colors.border),
            shadowElevation = 6.dp,
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab
                    val isCenterAi = tab == WorkspaceRoute.AI
                    val pillBg = when {
                        isCenterAi && selected -> MaterialTheme.colorScheme.primary
                        isCenterAi -> DhanProTheme.colors.inkPill
                        selected -> MaterialTheme.colorScheme.primaryContainer
                        else -> Color.Transparent
                    }
                    val iconTint = when {
                        isCenterAi -> if (selected) Color.White else DhanProTheme.colors.onInkPill
                        selected -> MaterialTheme.colorScheme.primary
                        else -> DhanProTheme.colors.textSecondary
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .padding(horizontal = 3.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(pillBg)
                            .clickable { onSelectTab(tab) }
                            .testTag("bottom_nav_${tab.routeId}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.filledIcon else tab.outlinedIcon,
                                contentDescription = tab.label,
                                tint = iconTint,
                                modifier = Modifier.size(if (isCenterAi) 22.dp else 20.dp)
                            )
                            if (!isCenterAi) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = iconTint,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialTopBar(
    title: String,
    userInitial: String,
    showMenuButton: Boolean,
    onMenuClick: () -> Unit,
    badgeText: String,
    isSynced: Boolean,
    onBadgeClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (showMenuButton) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, DhanProTheme.colors.border),
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(
                        onClick = onMenuClick,
                        modifier = Modifier.testTag("open_sidebar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = "Buka Menu Navigasi",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(DeepTealHero),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = userInitial,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Column {
                Text(
                    text = if (title == "Home") "DhanPro" else title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        StatusBadge(
            text = badgeText,
            containerColor = if (isSynced) DhanProTheme.colors.pastelMint else DhanProTheme.colors.pastelPeach,
            contentColor = if (isSynced) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
            dotColor = if (isSynced) EmeraldSuccess else AmberWarning,
            modifier = Modifier
                .clickable(onClick = onBadgeClick)
                .testTag("sync_status_badge")
        )
    }
}

@Composable
private fun SidebarContent(
    currentRoute: WorkspaceRoute,
    themeMode: ThemeMode,
    userDisplayName: String,
    onSelectRoute: (WorkspaceRoute) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onOpenAbout: () -> Unit
) {
    val primaryModules = listOf(
        WorkspaceRoute.HOME,
        WorkspaceRoute.ROADMAP,
        WorkspaceRoute.MIND_MAP,
        WorkspaceRoute.AI,
        WorkspaceRoute.NOTES,
        WorkspaceRoute.SCHEDULE,
        WorkspaceRoute.CALENDAR,
        WorkspaceRoute.WISH_TREE
    )
    val utilityModules = listOf(
        WorkspaceRoute.REMINDERS,
        WorkspaceRoute.SETTINGS
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Brand Profile Pill Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(DhanProTheme.colors.pastelLavender)
                .padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(DeepTealHero),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = userDisplayName.firstOrNull()?.uppercase() ?: "D",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Column {
                Text(
                    text = "DhanPro",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = userDisplayName.ifBlank { "Personal Workspace" },
                    style = MaterialTheme.typography.bodySmall,
                    color = DhanProTheme.colors.textSecondary
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        primaryModules.forEach { route ->
            SidebarNavItem(
                label = route.label,
                icon = if (currentRoute == route) route.filledIcon else route.outlinedIcon,
                selected = currentRoute == route,
                onClick = { onSelectRoute(route) },
                testTag = "sidebar_${route.routeId}"
            )
        }

        Spacer(Modifier.height(6.dp))
        HorizontalDivider(thickness = 1.dp, color = DhanProTheme.colors.border)
        Spacer(Modifier.height(6.dp))

        utilityModules.forEach { route ->
            SidebarNavItem(
                label = route.label,
                icon = route.outlinedIcon,
                selected = currentRoute == route,
                onClick = { onSelectRoute(route) },
                testTag = "sidebar_${route.routeId}"
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "Tema Tampilan",
            style = MaterialTheme.typography.labelMedium,
            color = DhanProTheme.colors.textSecondary,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(DhanProTheme.colors.subtleSurface)
                .border(1.dp, DhanProTheme.colors.border, RoundedCornerShape(50))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ThemeMode.entries.forEach { mode ->
                val active = themeMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (active) DhanProTheme.colors.inkPill else Color.Transparent)
                        .clickable { onSelectTheme(mode) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) DhanProTheme.colors.onInkPill else DhanProTheme.colors.textSecondary
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        SidebarNavItem(
            label = "Tentang",
            icon = Icons.Outlined.Info,
            selected = false,
            onClick = onOpenAbout,
            testTag = "sidebar_about"
        )

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(thickness = 1.dp, color = DhanProTheme.colors.border)
        Spacer(Modifier.height(6.dp))
        DeveloperFooter(compact = true)
    }
}

@Composable
private fun SidebarNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) DhanProTheme.colors.inkPill else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) DhanProTheme.colors.onInkPill else DhanProTheme.colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) DhanProTheme.colors.onInkPill else MaterialTheme.colorScheme.onSurface
        )
    }
}
