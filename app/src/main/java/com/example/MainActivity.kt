package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutUser
import com.example.core.configureAppCheck
import com.example.data.repository.MedoRepository
import com.example.localization.LocalAppStrings
import com.example.localization.LocalLanguageCode
import com.example.localization.SupportedLanguages
import com.example.ui.components.BottomNavTab
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassFloatingDock
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassNavRail
import com.example.ui.components.MedoAuroraBackground
import com.example.ui.components.MedoWordmark
import com.example.ui.components.ShareAppDialog
import com.example.ui.navigation.MedoRoute
import com.example.ui.screens.AiAutoEditScreen
import com.example.ui.screens.AiToolsHubScreen
import com.example.ui.screens.AiTranslationScreen
import com.example.ui.screens.AiVoiceGeneratorScreen
import com.example.ui.screens.AudioStudioScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CaptionsStudioScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExportStudioScreen
import com.example.ui.screens.LanguageSettingsScreen
import com.example.ui.screens.MyProjectsScreen
import com.example.ui.screens.NewProjectScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StorageManagementScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.screens.UploadMediaScreen
import com.example.ui.screens.VideoEditorScreen
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.ObsidianCharcoal
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MedoStudioViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.medoDataStore by preferencesDataStore(name = "medo_ai_prefs")
private val KEY_LANGUAGE_CODE = stringPreferencesKey("language_code")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)

        setContent {
            MedoAiRoot()
        }
    }
}

private fun observeAuthUser(): Flow<FirebaseUser?> = callbackFlow {
    val auth = Firebase.auth
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    auth.addAuthStateListener(listener)
    trySend(auth.currentUser)
    awaitClose { auth.removeAuthStateListener(listener) }
}

@Composable
private fun MedoAiRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val authUser by observeAuthUser().collectAsState(initial = Firebase.auth.currentUser)
    val storedLangCode by remember {
        context.medoDataStore.data.map { prefs -> prefs[KEY_LANGUAGE_CODE] ?: "en" }
    }.collectAsState(initial = "en")

    var triedAutoSignIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!triedAutoSignIn && Firebase.auth.currentUser == null) {
            triedAutoSignIn = true
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val saveLocalLanguage: (String) -> Unit = { code ->
        scope.launch {
            context.medoDataStore.edit { it[KEY_LANGUAGE_CODE] = code }
        }
    }

    val user = authUser
    if (user == null) {
        val strings = remember(storedLangCode) { SupportedLanguages.stringsFor(storedLangCode) }
        val layoutDir = remember(storedLangCode) { SupportedLanguages.layoutDirectionFor(storedLangCode) }
        val isRtl = remember(storedLangCode) { SupportedLanguages.byCode(storedLangCode).isRtl }

        MedoAiThemeWrapper(
            langCode = storedLangCode,
            isRtl = isRtl,
            strings = strings,
            layoutDir = layoutDir
        ) {
            AuthScreen(
                onAuthSuccess = {},
                onSelectLanguage = saveLocalLanguage
            )
        }
    } else {
        key(user.uid) {
            val viewModel: MedoStudioViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        MedoStudioViewModel(
                            repository = MedoRepository(context.applicationContext),
                            currentUserId = user.uid
                        )
                    }
                }
            )
            AuthenticatedMedoStudio(
                viewModel = viewModel,
                fallbackLangCode = storedLangCode,
                onSaveLocalLanguage = saveLocalLanguage
            )
        }
    }
}

@Composable
private fun MedoAiThemeWrapper(
    langCode: String,
    isRtl: Boolean,
    strings: com.example.localization.AppStrings,
    layoutDir: androidx.compose.ui.unit.LayoutDirection,
    content: @Composable () -> Unit
) {
    com.example.ui.theme.MedoAiTheme(isRtl = isRtl) {
        CompositionLocalProvider(
            LocalAppStrings provides strings,
            LocalLanguageCode provides langCode,
            LocalLayoutDirection provides layoutDir
        ) {
            content()
        }
    }
}

@Composable
private fun AuthenticatedMedoStudio(
    viewModel: MedoStudioViewModel,
    fallbackLangCode: String,
    onSaveLocalLanguage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val activeClips by viewModel.activeClips.collectAsStateWithLifecycle()
    val activeCaptions by viewModel.activeCaptions.collectAsStateWithLifecycle()
    val activeOverlays by viewModel.activeTextOverlays.collectAsStateWithLifecycle()
    val selectedClipId by viewModel.selectedClipId.collectAsStateWithLifecycle()
    val uploadProgress by viewModel.uploadProgress.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val lastAutoEditPlan by viewModel.lastAutoEditPlan.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val localStorageBytes by viewModel.localStorageBytes.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshLocalStorage(context)
    }

    val activeLangCode = userProfile?.preferredLanguage?.takeIf { it.isNotBlank() } ?: fallbackLangCode
    val strings = remember(activeLangCode) { SupportedLanguages.stringsFor(activeLangCode) }
    val layoutDir = remember(activeLangCode) { SupportedLanguages.layoutDirectionFor(activeLangCode) }
    val isRtl = remember(activeLangCode) { SupportedLanguages.byCode(activeLangCode).isRtl }

    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    var showShareAppDialog by remember { mutableStateOf(false) }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRouteName = backStackEntry?.destination?.route.orEmpty()

    val currentBottomTab = when {
        currentRouteName.contains("MyProjects") -> BottomNavTab.PROJECTS
        currentRouteName.contains("UploadMedia") -> BottomNavTab.UPLOAD
        currentRouteName.contains("Profile") -> BottomNavTab.PROFILE
        else -> BottomNavTab.HOME
    }

    val isTopLevelRoute = currentRouteName.contains("Dashboard") ||
        currentRouteName.contains("MyProjects") ||
        currentRouteName.contains("UploadMedia") ||
        currentRouteName.contains("Profile")

    val ensureDefaultProjectId: suspend () -> String = {
        activeProject?.id
            ?: (projectsState as? UiState.Success)?.data?.firstOrNull()?.id
            ?: viewModel.createNewProjectSync(
                title = "Project Aurora",
                style = "Cinematic",
                aspectRatio = "16:9",
                resolution = "4K",
                fps = 30
            )
    }

    val navigateTab: (BottomNavTab) -> Unit = { tab ->
        when (tab) {
            BottomNavTab.HOME -> navController.navigate(MedoRoute.Dashboard) { launchSingleTop = true }
            BottomNavTab.PROJECTS -> navController.navigate(MedoRoute.MyProjects) { launchSingleTop = true }
            BottomNavTab.UPLOAD -> navController.navigate(
                MedoRoute.UploadMedia(activeProject?.id.orEmpty())
            ) { launchSingleTop = true }
            BottomNavTab.PROFILE -> navController.navigate(MedoRoute.Profile) { launchSingleTop = true }
        }
    }

    val selectLanguageEverywhere: (String) -> Unit = { code ->
        onSaveLocalLanguage(code)
        viewModel.setLanguage(code)
    }

    val performSignOut: () -> Unit = {
        signOutUser(credentialManager = credentialManager, scope = scope)
    }

    val performDeleteAccount: () -> Unit = {
        scope.launch {
            viewModel.deleteAccountAndData(context)
            signOutUser(credentialManager = credentialManager, scope = scope)
        }
    }

    MedoAiThemeWrapper(
        langCode = activeLangCode,
        isRtl = isRtl,
        strings = strings,
        layoutDir = layoutDir
    ) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = ObsidianCharcoal.copy(alpha = 0.96f),
                    drawerContentColor = TextPrimary
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MedoWordmark(fontSizeSp = 24f)
                        Text(
                            text = strings.freeForeverBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = SuccessMint
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        DrawerNavRow(Icons.Default.Home, strings.navHome) {
                            scope.launch { drawerState.close() }
                            navController.navigate(MedoRoute.Dashboard) { launchSingleTop = true }
                        }
                        DrawerNavRow(Icons.Default.Add, strings.createNewProject) {
                            scope.launch { drawerState.close() }
                            navController.navigate(MedoRoute.NewProject)
                        }
                        DrawerNavRow(Icons.Default.Folder, strings.myProjects) {
                            scope.launch { drawerState.close() }
                            navController.navigate(MedoRoute.MyProjects)
                        }
                        DrawerNavRow(Icons.Default.AutoAwesome, strings.aiAutoEdit) {
                            scope.launch {
                                drawerState.close()
                                val pid = ensureDefaultProjectId()
                                navController.navigate(MedoRoute.AiAutoEdit(pid))
                            }
                        }
                        DrawerNavRow(Icons.Default.GridView, strings.aiTools) {
                            scope.launch { drawerState.close() }
                            navController.navigate(MedoRoute.AiToolsHub(activeProject?.id.orEmpty()))
                        }
                        DrawerNavRow(Icons.Default.HighQuality, strings.templates) {
                            scope.launch { drawerState.close() }
                            navController.navigate(MedoRoute.Templates)
                        }
                        DrawerNavRow(Icons.Default.RecordVoiceOver, strings.aiVoice) {
                            scope.launch { drawerState.close() }
                            navController.navigate(MedoRoute.AiVoiceGenerator(activeProject?.id.orEmpty()))
                        }
                        DrawerNavRow(Icons.Default.ClosedCaption, strings.captions) {
                            scope.launch {
                                drawerState.close()
                                val pid = ensureDefaultProjectId()
                                navController.navigate(MedoRoute.CaptionsStudio(pid))
                            }
                        }
                        DrawerNavRow(Icons.Default.GraphicEq, strings.audioStudio) {
                            scope.launch {
                                drawerState.close()
                                val pid = ensureDefaultProjectId()
                                navController.navigate(MedoRoute.AudioStudio(pid))
                            }
                        }
                        DrawerNavRow(Icons.Default.Storage, strings.storageManagement) {
                            scope.launch { drawerState.close() }
                            navController.navigate(MedoRoute.StorageManagement)
                        }
                        DrawerNavRow(Icons.Default.Language, strings.languageSettings) {
                            scope.launch { drawerState.close() }
                            navController.navigate(MedoRoute.LanguageSettings)
                        }
                        DrawerNavRow(Icons.Default.Settings, strings.settings) {
                            scope.launch { drawerState.close() }
                            navController.navigate(MedoRoute.Settings)
                        }
                        DrawerNavRow(Icons.Default.Person, strings.profile) {
                            scope.launch { drawerState.close() }
                            navController.navigate(MedoRoute.Profile)
                        }
                        DrawerNavRow(Icons.Default.Share, strings.shareApp) {
                            scope.launch { drawerState.close() }
                            showShareAppDialog = true
                        }
                    }
                }
            }
        ) {
            MedoAuroraBackground {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        val useRail = maxWidth >= 840.dp
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (useRail) {
                                LiquidGlassNavRail(
                                    selectedTab = currentBottomTab,
                                    onSelectTab = navigateTab
                                )
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    if (!isTopLevelRoute) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            LiquidGlassIconButton(
                                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Back",
                                                onClick = { navController.popBackStack() },
                                                modifier = Modifier.testTag("top_back_button")
                                            )
                                            MedoWordmark(fontSizeSp = 18f)
                                            Spacer(modifier = Modifier.size(48.dp))
                                        }
                                    }

                                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                        NavHost(
                                            navController = navController,
                                            startDestination = MedoRoute.Dashboard
                                        ) {
                                            composable<MedoRoute.Dashboard> {
                                                DashboardScreen(
                                                    projectsState = projectsState,
                                                    localStorageBytes = localStorageBytes,
                                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                                    onCreateNewProject = { navController.navigate(MedoRoute.NewProject) },
                                                    onOpenProject = { pid ->
                                                        viewModel.selectProject(pid)
                                                        navController.navigate(MedoRoute.VideoEditor(pid))
                                                    },
                                                    onOpenAiAutoEdit = { pid ->
                                                        viewModel.selectProject(pid)
                                                        navController.navigate(MedoRoute.AiAutoEdit(pid))
                                                    },
                                                    onOpenAiTools = {
                                                        navController.navigate(MedoRoute.AiToolsHub(activeProject?.id.orEmpty()))
                                                    },
                                                    onOpenTemplates = {
                                                        navController.navigate(MedoRoute.Templates)
                                                    },
                                                    onOpenAiVoice = {
                                                        navController.navigate(MedoRoute.AiVoiceGenerator(activeProject?.id.orEmpty()))
                                                    },
                                                    onOpenCaptions = { pid ->
                                                        viewModel.selectProject(pid)
                                                        navController.navigate(MedoRoute.CaptionsStudio(pid))
                                                    },
                                                    onOpenStorage = {
                                                        navController.navigate(MedoRoute.StorageManagement)
                                                    },
                                                    onOpenMyProjects = {
                                                        navController.navigate(MedoRoute.MyProjects)
                                                    }
                                                )
                                            }

                                            composable<MedoRoute.MyProjects> {
                                                MyProjectsScreen(
                                                    projectsState = projectsState,
                                                    onCreateNewProject = { navController.navigate(MedoRoute.NewProject) },
                                                    onOpenProject = { pid ->
                                                        viewModel.selectProject(pid)
                                                        navController.navigate(MedoRoute.VideoEditor(pid))
                                                    },
                                                    onRenameProject = viewModel::renameProject,
                                                    onDuplicateProject = viewModel::duplicateProject,
                                                    onDeleteProject = { pid -> viewModel.deleteProject(context, pid) },
                                                    onExportBackupJson = viewModel::exportBackupJson
                                                )
                                            }

                                            composable<MedoRoute.NewProject> {
                                                NewProjectScreen(
                                                    onCreateProject = { t, s, ar, res, fps ->
                                                        viewModel.createNewProjectSync(t, s, ar, res, fps)
                                                    },
                                                    onGoToUpload = { pid ->
                                                        navController.navigate(MedoRoute.UploadMedia(pid))
                                                    },
                                                    onGoToAutoEdit = { pid ->
                                                        navController.navigate(MedoRoute.AiAutoEdit(pid))
                                                    }
                                                )
                                            }

                                            composable<MedoRoute.UploadMedia> { entry ->
                                                val route = entry.toRoute<MedoRoute.UploadMedia>()
                                                LaunchedEffect(route.projectId) {
                                                    if (route.projectId.isNotBlank()) viewModel.selectProject(route.projectId)
                                                }
                                                UploadMediaScreen(
                                                    project = activeProject,
                                                    clips = activeClips,
                                                    uploadProgress = uploadProgress,
                                                    onEnsureDefaultProject = ensureDefaultProjectId,
                                                    onImportVisualMedia = { pid, uris ->
                                                        viewModel.importMediaUris(context, pid, uris)
                                                    },
                                                    onImportAudioMedia = { pid, uris, type ->
                                                        viewModel.importMediaUris(context, pid, uris, type)
                                                    },
                                                    onImportSubtitles = { pid, uri ->
                                                        viewModel.importSubtitlesFromUri(context, pid, uri, activeLangCode)
                                                    },
                                                    onAddRoyaltyFreeAudio = { pid, preset ->
                                                        viewModel.addRoyaltyFreeAudio(context, pid, preset)
                                                    },
                                                    onReplaceClip = { pid, oldClip, newUri ->
                                                        viewModel.replaceClipMedia(context, pid, oldClip, newUri)
                                                    },
                                                    onMoveClip = viewModel::moveClipOrder,
                                                    onDeleteClip = viewModel::deleteClip,
                                                    onOpenAiAutoEdit = { pid ->
                                                        navController.navigate(MedoRoute.AiAutoEdit(pid))
                                                    },
                                                    onOpenVideoEditor = { pid ->
                                                        navController.navigate(MedoRoute.VideoEditor(pid))
                                                    }
                                                )
                                            }

                                            composable<MedoRoute.AiAutoEdit> { entry ->
                                                val route = entry.toRoute<MedoRoute.AiAutoEdit>()
                                                LaunchedEffect(route.projectId) {
                                                    if (route.projectId.isNotBlank()) viewModel.selectProject(route.projectId)
                                                }
                                                AiAutoEditScreen(
                                                    project = activeProject,
                                                    clips = activeClips,
                                                    aiState = aiState,
                                                    lastPlan = lastAutoEditPlan,
                                                    onRunAiAutoEdit = { pid, prompt, style, voText, onDone ->
                                                        viewModel.runAiAutoEdit(context, pid, prompt, style, voText, onDone)
                                                    },
                                                    onOpenUpload = { pid ->
                                                        navController.navigate(MedoRoute.UploadMedia(pid))
                                                    },
                                                    onOpenEditor = { pid ->
                                                        navController.navigate(MedoRoute.VideoEditor(pid))
                                                    }
                                                )
                                            }

                                            composable<MedoRoute.VideoEditor> { entry ->
                                                val route = entry.toRoute<MedoRoute.VideoEditor>()
                                                LaunchedEffect(route.projectId) {
                                                    if (route.projectId.isNotBlank()) viewModel.selectProject(route.projectId)
                                                }
                                                VideoEditorScreen(
                                                    project = activeProject,
                                                    clips = activeClips,
                                                    captions = activeCaptions,
                                                    overlays = activeOverlays,
                                                    selectedClipId = selectedClipId,
                                                    initialTool = route.initialTool,
                                                    onSelectClip = viewModel::selectClip,
                                                    onUpdateClip = viewModel::updateClip,
                                                    onSplitClip = viewModel::splitClipAtMidpoint,
                                                    onDuplicateClip = viewModel::duplicateClip,
                                                    onDeleteClip = viewModel::deleteClip,
                                                    onApplyTransitionAll = viewModel::applyTransitionToAll,
                                                    onUpdateProject = viewModel::updateProjectColorAndFormat,
                                                    onSaveTextOverlay = viewModel::saveTextOverlay,
                                                    onDeleteTextOverlay = viewModel::deleteTextOverlay,
                                                    onOpenUpload = { pid -> navController.navigate(MedoRoute.UploadMedia(pid)) },
                                                    onOpenCaptions = { pid -> navController.navigate(MedoRoute.CaptionsStudio(pid)) },
                                                    onOpenAudio = { pid -> navController.navigate(MedoRoute.AudioStudio(pid)) },
                                                    onOpenExport = { pid -> navController.navigate(MedoRoute.ExportStudio(pid)) }
                                                )
                                            }

                                            composable<MedoRoute.CaptionsStudio> { entry ->
                                                val route = entry.toRoute<MedoRoute.CaptionsStudio>()
                                                LaunchedEffect(route.projectId) {
                                                    if (route.projectId.isNotBlank()) viewModel.selectProject(route.projectId)
                                                }
                                                CaptionsStudioScreen(
                                                    project = activeProject,
                                                    captions = activeCaptions,
                                                    aiState = aiState,
                                                    onGenerateAiCaptions = { pid, script, lang, tpl ->
                                                        viewModel.generateAiCaptions(context, pid, script, lang, tpl)
                                                    },
                                                    onImportSubtitles = { pid, uri, lang ->
                                                        viewModel.importSubtitlesFromUri(context, pid, uri, lang)
                                                    },
                                                    onSaveCaption = viewModel::saveCaptionSegment,
                                                    onDeleteCaption = viewModel::deleteCaptionSegment,
                                                    onApplyTemplateToAll = viewModel::applyCaptionTemplateToAll,
                                                    onOpenAiTranslation = { pid ->
                                                        navController.navigate(MedoRoute.AiTranslation(pid))
                                                    }
                                                )
                                            }

                                            composable<MedoRoute.AudioStudio> { entry ->
                                                val route = entry.toRoute<MedoRoute.AudioStudio>()
                                                LaunchedEffect(route.projectId) {
                                                    if (route.projectId.isNotBlank()) viewModel.selectProject(route.projectId)
                                                }
                                                AudioStudioScreen(
                                                    project = activeProject,
                                                    clips = activeClips,
                                                    onUpdateClip = viewModel::updateClip,
                                                    onSplitClip = viewModel::splitClipAtMidpoint,
                                                    onDeleteClip = viewModel::deleteClip,
                                                    onImportAudioMedia = { pid, uris, type ->
                                                        viewModel.importMediaUris(context, pid, uris, type)
                                                    },
                                                    onAddRoyaltyFreeAudio = { pid, preset ->
                                                        viewModel.addRoyaltyFreeAudio(context, pid, preset)
                                                    },
                                                    onOpenAiVoice = { pid ->
                                                        navController.navigate(MedoRoute.AiVoiceGenerator(pid))
                                                    }
                                                )
                                            }

                                            composable<MedoRoute.AiVoiceGenerator> { entry ->
                                                val route = entry.toRoute<MedoRoute.AiVoiceGenerator>()
                                                LaunchedEffect(route.projectId) {
                                                    if (route.projectId.isNotBlank()) viewModel.selectProject(route.projectId)
                                                }
                                                AiVoiceGeneratorScreen(
                                                    project = activeProject,
                                                    aiState = aiState,
                                                    onEnsureDefaultProject = ensureDefaultProjectId,
                                                    onGenerateScript = viewModel::generateAiScript,
                                                    onSynthesizeToProject = viewModel::synthesizeVoiceoverToTimeline,
                                                    onOpenProjectEditor = { pid ->
                                                        navController.navigate(MedoRoute.VideoEditor(pid))
                                                    }
                                                )
                                            }

                                            composable<MedoRoute.AiTranslation> { entry ->
                                                val route = entry.toRoute<MedoRoute.AiTranslation>()
                                                LaunchedEffect(route.projectId) {
                                                    if (route.projectId.isNotBlank()) viewModel.selectProject(route.projectId)
                                                }
                                                AiTranslationScreen(
                                                    project = activeProject,
                                                    captions = activeCaptions,
                                                    aiState = aiState,
                                                    onTranslateProjectCaptions = viewModel::translateAllCaptions,
                                                    onTranslateCustomText = viewModel::translateCustomText
                                                )
                                            }

                                            composable<MedoRoute.AiToolsHub> { entry ->
                                                val route = entry.toRoute<MedoRoute.AiToolsHub>()
                                                LaunchedEffect(route.projectId) {
                                                    if (route.projectId.isNotBlank()) viewModel.selectProject(route.projectId)
                                                }
                                                AiToolsHubScreen(
                                                    project = activeProject,
                                                    clips = activeClips,
                                                    aiState = aiState,
                                                    onEnsureDefaultProject = ensureDefaultProjectId,
                                                    onOpenAiAutoEdit = { pid -> navController.navigate(MedoRoute.AiAutoEdit(pid)) },
                                                    onOpenAiVoice = { pid -> navController.navigate(MedoRoute.AiVoiceGenerator(pid)) },
                                                    onOpenCaptions = { pid -> navController.navigate(MedoRoute.CaptionsStudio(pid)) },
                                                    onOpenAiTranslation = { pid -> navController.navigate(MedoRoute.AiTranslation(pid)) },
                                                    onOpenAudioStudio = { pid -> navController.navigate(MedoRoute.AudioStudio(pid)) },
                                                    onOpenEditorTool = { pid, tool -> navController.navigate(MedoRoute.VideoEditor(pid, tool)) },
                                                    onRunAiVisionTool = { clip, mode ->
                                                        viewModel.runAiVisionTool(context, clip, mode, activeLangCode)
                                                    },
                                                    onAskVideoAssistant = { prompt ->
                                                        viewModel.askVideoAssistant(prompt, activeLangCode)
                                                    },
                                                    onGenerateAiScript = { topic, style, onResult ->
                                                        viewModel.generateAiScript(topic, style, activeLangCode, null, onResult)
                                                    }
                                                )
                                            }

                                            composable<MedoRoute.Templates> {
                                                TemplatesScreen(
                                                    onUseTemplate = viewModel::createProjectFromTemplateSync,
                                                    onOpenUpload = { pid -> navController.navigate(MedoRoute.UploadMedia(pid)) }
                                                )
                                            }

                                            composable<MedoRoute.ExportStudio> { entry ->
                                                val route = entry.toRoute<MedoRoute.ExportStudio>()
                                                LaunchedEffect(route.projectId) {
                                                    if (route.projectId.isNotBlank()) viewModel.selectProject(route.projectId)
                                                }
                                                ExportStudioScreen(
                                                    project = activeProject,
                                                    clips = activeClips,
                                                    exportState = exportState,
                                                    onStartExport = { proj, settings ->
                                                        viewModel.startRealExport(context, proj, settings)
                                                    },
                                                    onCancelExport = viewModel::cancelExport
                                                )
                                            }

                                            composable<MedoRoute.Profile> {
                                                val projectCount = (projectsState as? UiState.Success)?.data?.size ?: 0
                                                ProfileScreen(
                                                    profile = userProfile,
                                                    projectCount = projectCount,
                                                    localStorageBytes = localStorageBytes,
                                                    onUpdateProfileName = viewModel::updateProfileName,
                                                    onShareApp = { showShareAppDialog = true },
                                                    onOpenSettings = { navController.navigate(MedoRoute.Settings) },
                                                    onOpenLanguageSettings = { navController.navigate(MedoRoute.LanguageSettings) },
                                                    onOpenStorage = { navController.navigate(MedoRoute.StorageManagement) },
                                                    onSignOut = performSignOut,
                                                    onDeleteAccount = performDeleteAccount
                                                )
                                            }

                                            composable<MedoRoute.Settings> {
                                                SettingsScreen(
                                                    onShareApp = { showShareAppDialog = true },
                                                    onOpenLanguageSettings = { navController.navigate(MedoRoute.LanguageSettings) },
                                                    onOpenStorage = { navController.navigate(MedoRoute.StorageManagement) },
                                                    onSignOut = performSignOut,
                                                    onDeleteAccount = performDeleteAccount
                                                )
                                            }

                                            composable<MedoRoute.LanguageSettings> {
                                                LanguageSettingsScreen(
                                                    currentLangCode = activeLangCode,
                                                    onSelectLanguage = selectLanguageEverywhere
                                                )
                                            }

                                            composable<MedoRoute.StorageManagement> {
                                                StorageManagementScreen(
                                                    localStorageBytes = localStorageBytes,
                                                    onClearCache = { viewModel.clearLocalCache(context) }
                                                )
                                            }
                                        }
                                    }
                                }

                                if (!useRail && isTopLevelRoute) {
                                    LiquidGlassFloatingDock(
                                        selectedTab = currentBottomTab,
                                        onSelectTab = navigateTab,
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (showShareAppDialog) {
            ShareAppDialog(
                onDismiss = { showShareAppDialog = false },
                onShowMessage = { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            )
        }
    }
}

@Composable
private fun DrawerNavRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = label, tint = AuroraCyan, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        }
    }
}
