package com.example.ui.screens

import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.MedoTemplatesCatalog
import com.example.data.model.VideoProject
import com.example.localization.LocalAppStrings
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.MedoWordmark
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraIndigo
import com.example.ui.theme.AuroraSkyBlue
import com.example.ui.theme.AuroraTealGlow
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun DashboardScreen(
    projectsState: UiState<List<VideoProject>>,
    localStorageBytes: Long,
    onOpenDrawer: () -> Unit,
    onCreateNewProject: () -> Unit,
    onOpenProject: (String) -> Unit,
    onOpenAiAutoEdit: (String) -> Unit,
    onOpenAiTools: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenAiVoice: () -> Unit,
    onOpenCaptions: (String) -> Unit,
    onOpenStorage: () -> Unit,
    onOpenMyProjects: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val projects = (projectsState as? UiState.Success)?.data.orEmpty()
    val featured = projects.firstOrNull()
    var showSyncBanner by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header matching reference image: MEDO AI + Notification/Sync + Sidebar menu
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassIconButton(
                        icon = Icons.Default.Menu,
                        contentDescription = "Menu",
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("dashboard_menu_button")
                    )
                    MedoWordmark(fontSizeSp = 24f)
                }
                LiquidGlassIconButton(
                    icon = Icons.Default.NotificationsNone,
                    contentDescription = "Status",
                    badgeDot = true,
                    onClick = { showSyncBanner = !showSyncBanner },
                    modifier = Modifier.testTag("dashboard_notification_button")
                )
            }
        }

        if (showSyncBanner) {
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    highlighted = true
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SuccessMint)
                        Text(
                            text = strings.freeForeverBadge,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Stacked Hero Showcase Card matching the exact visual reference!
        item {
            Box(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                // Back stacked tilted glass card 2
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .height(210.dp)
                        .offset(x = 14.dp, y = (-6).dp)
                        .rotate(4f),
                    shape = RoundedCornerShape(26.dp)
                ) {}

                // Back stacked tilted glass card 1
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth(0.90f)
                        .height(216.dp)
                        .offset(x = (-8).dp, y = 4.dp)
                        .rotate(-2.5f),
                    shape = RoundedCornerShape(26.dp)
                ) {}

                // Main front hero card
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .testTag("hero_project_card"),
                    shape = RoundedCornerShape(28.dp),
                    highlighted = true,
                    onClick = {
                        if (featured != null) onOpenProject(featured.id) else onCreateNewProject()
                    }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(148.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF0A1D2E),
                                            AuroraTealGlow.copy(alpha = 0.7f),
                                            AuroraIndigo.copy(alpha = 0.7f)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!featured?.thumbnailLabel.isNullOrBlank()) {
                                AsyncImage(
                                    model = featured!!.thumbnailLabel!!.toUri(),
                                    contentDescription = featured.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x55FFFFFF)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = strings.play,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = featured?.title ?: "Project Aurora",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (featured != null) {
                                "${featured.style} · ${featured.resolutionLabel} · ${featured.aspectRatio}"
                            } else {
                                "Cinema Video · 4K · AI Ready"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Signature centered "+ New Creation" Liquid Glass tile matching reference image
        item {
            LiquidGlassCard(
                modifier = Modifier
                    .size(width = 148.dp, height = 132.dp)
                    .testTag("create_new_project_tile"),
                shape = RoundedCornerShape(24.dp),
                highlighted = true,
                onClick = onCreateNewProject
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    LiquidGlassCard(
                        modifier = Modifier.size(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        highlighted = true
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = strings.newCreation,
                                tint = TextPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.newCreation,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }
        }

        // Quick Studio Modules Row (AI Auto Edit, AI Tools, Templates, AI Voice, Captions)
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.aiTools,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val studioItems = listOf(
                        Triple(strings.aiAutoEdit, Icons.Default.AutoAwesome) {
                            if (featured != null) onOpenAiAutoEdit(featured.id) else onCreateNewProject()
                        },
                        Triple(strings.aiTools, Icons.Default.GridView, onOpenAiTools),
                        Triple(strings.templates, Icons.Default.HighQuality, onOpenTemplates),
                        Triple(strings.aiVoice, Icons.Default.RecordVoiceOver, onOpenAiVoice),
                        Triple(strings.captions, Icons.Default.ClosedCaption) {
                            if (featured != null) onOpenCaptions(featured.id) else onCreateNewProject()
                        }
                    )
                    items(studioItems) { (title, icon, action) ->
                        StudioQuickTile(title = title, icon = icon, onClick = action)
                    }
                }
            }
        }

        // Recent Projects Section
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.recentProjects,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    TextButton(onClick = onOpenMyProjects) {
                        Text(strings.myProjects, color = AuroraCyan)
                    }
                }

                when (projectsState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = AuroraCyan)
                        }
                    }
                    is UiState.Error -> {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = projectsState.message,
                                color = DangerCoral,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (projects.isEmpty()) {
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = onCreateNewProject
                            ) {
                                Text(
                                    text = strings.emptyProjectsHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        } else {
                            projects.take(4).forEach { project ->
                                ProjectSummaryRow(
                                    project = project,
                                    onClick = { onOpenProject(project.id) }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
        }

        // Storage Card
        item {
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .testTag("dashboard_storage_card"),
                shape = RoundedCornerShape(20.dp),
                onClick = onOpenStorage
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Storage, contentDescription = null, tint = AuroraCyan)
                        Column {
                            Text(
                                text = strings.storageManagement,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "${strings.storageUsed}: ${Formatter.formatShortFileSize(context, localStorageBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Text(
                        text = "FREE · 4K",
                        style = MaterialTheme.typography.labelMedium,
                        color = SuccessMint
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioQuickTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .width(124.dp)
            .height(96.dp),
        shape = RoundedCornerShape(20.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = AuroraCyan,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProjectSummaryRow(
    project: VideoProject,
    onClick: () -> Unit
) {
    val dateStr = remember(project.updatedAt, project.createdAt) {
        val ts = project.updatedAt ?: project.createdAt
        ts?.toDate()?.let { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(it) } ?: "Now"
    }
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(AuroraTealGlow, AuroraViolet))),
                contentAlignment = Alignment.Center
            ) {
                if (!project.thumbnailLabel.isNullOrBlank()) {
                    AsyncImage(
                        model = project.thumbnailLabel.toUri(),
                        contentDescription = project.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = TextPrimary)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${project.style} · ${project.mediaCount} clips · ${project.durationMs / 1000}s",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = project.resolutionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = AuroraCyan
                )
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
fun MyProjectsScreen(
    projectsState: UiState<List<VideoProject>>,
    onCreateNewProject: () -> Unit,
    onOpenProject: (String) -> Unit,
    onRenameProject: (VideoProject, String) -> Unit,
    onDuplicateProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onExportBackupJson: suspend (String) -> String
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val projects = (projectsState as? UiState.Success)?.data.orEmpty()

    var renamingProject by remember { mutableStateOf<VideoProject?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deletingProject by remember { mutableStateOf<VideoProject?>(null) }
    var pendingBackupJson by remember { mutableStateOf<String?>(null) }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingBackupJson
        if (uri != null && json != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                    ?: Toast.makeText(context, "Unable to open destination file.", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, e.localizedMessage ?: "Backup export failed", Toast.LENGTH_SHORT).show()
            }
        }
        pendingBackupJson = null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 14.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.myProjects,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Button(
                    onClick = onCreateNewProject,
                    colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("projects_new_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.newCreation, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (projects.isEmpty()) {
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth(),
                    onClick = onCreateNewProject
                ) {
                    Text(
                        text = strings.emptyProjectsHint,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            items(projects, key = { it.id }) { project ->
                LiquidGlassCard(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    onClick = { onOpenProject(project.id) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        ProjectSummaryRow(project = project, onClick = { onOpenProject(project.id) })
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = project.status.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (project.status == "exported") SuccessMint else AuroraSkyBlue
                            )
                            Row {
                                IconButton(onClick = {
                                    renamingProject = project
                                    renameText = project.title
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = strings.rename, tint = TextSecondary)
                                }
                                IconButton(onClick = { onDuplicateProject(project.id) }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = strings.duplicate, tint = TextSecondary)
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        pendingBackupJson = onExportBackupJson(project.id)
                                        backupLauncher.launch("${project.title.replace(" ", "_")}_backup.json")
                                    }
                                }) {
                                    Icon(Icons.Default.SaveAlt, contentDescription = strings.backupJson, tint = AuroraCyan)
                                }
                                IconButton(onClick = { deletingProject = project }) {
                                    Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = DangerCoral)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (renamingProject != null) {
        AlertDialog(
            onDismissRequest = { renamingProject = null },
            containerColor = ObsidianElevated,
            title = { Text(strings.rename, color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AuroraCyan
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameProject(renamingProject!!, renameText)
                    renamingProject = null
                }) { Text(strings.save, color = AuroraCyan) }
            },
            dismissButton = {
                TextButton(onClick = { renamingProject = null }) { Text(strings.cancel, color = TextSecondary) }
            }
        )
    }

    if (deletingProject != null) {
        AlertDialog(
            onDismissRequest = { deletingProject = null },
            containerColor = ObsidianElevated,
            title = { Text(strings.confirmDelete, color = TextPrimary) },
            text = { Text(deletingProject!!.title, color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteProject(deletingProject!!.id)
                    deletingProject = null
                }) { Text(strings.delete, color = DangerCoral) }
            },
            dismissButton = {
                TextButton(onClick = { deletingProject = null }) { Text(strings.cancel, color = TextSecondary) }
            }
        )
    }
}

@Composable
fun NewProjectScreen(
    onCreateProject: suspend (title: String, style: String, aspectRatio: String, resolution: String, fps: Int) -> String,
    onGoToUpload: (String) -> Unit,
    onGoToAutoEdit: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("Project Aurora") }
    var selectedStyle by remember { mutableStateOf("Cinematic") }
    var selectedRatio by remember { mutableStateOf("16:9") }
    var selectedRes by remember { mutableStateOf("4K") }
    var selectedFps by remember { mutableIntStateOf(30) }
    var isCreating by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 14.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = strings.createNewProject,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )

            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Project Name", color = TextSecondary) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_project_title_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = AuroraCyan,
                            unfocusedBorderColor = Color(0x44FFFFFF)
                        )
                    )

                    Text(strings.selectVideoStyle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MedoTemplatesCatalog.videoStyles) { style ->
                            FilterChip(
                                selected = selectedStyle == style,
                                onClick = { selectedStyle = style },
                                label = { Text(style) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AuroraCyan.copy(alpha = 0.25f),
                                    selectedLabelColor = TextPrimary,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MedoTemplatesCatalog.aspectRatios) { ratio ->
                            FilterChip(
                                selected = selectedRatio == ratio,
                                onClick = { selectedRatio = ratio },
                                label = { Text(ratio) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AuroraCyan.copy(alpha = 0.25f),
                                    selectedLabelColor = TextPrimary,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    Text("Target Resolution & FPS", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MedoTemplatesCatalog.resolutions) { res ->
                            FilterChip(
                                selected = selectedRes == res,
                                onClick = { selectedRes = res },
                                label = { Text(res) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AuroraViolet.copy(alpha = 0.3f),
                                    selectedLabelColor = TextPrimary,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MedoTemplatesCatalog.frameRates) { fps ->
                            FilterChip(
                                selected = selectedFps == fps,
                                onClick = { selectedFps = fps },
                                label = { Text("$fps FPS") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AuroraCyan.copy(alpha = 0.25f),
                                    selectedLabelColor = TextPrimary,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    isCreating = true
                    scope.launch {
                        val id = onCreateProject(title, selectedStyle, selectedRatio, selectedRes, selectedFps)
                        isCreating = false
                        onGoToUpload(id)
                    }
                },
                enabled = !isCreating && title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = ObsidianVoid),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("create_and_upload_button")
            ) {
                if (isCreating) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ObsidianVoid)
                } else {
                    Text("${strings.uploadMedia} →", fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = {
                    isCreating = true
                    scope.launch {
                        val id = onCreateProject(title, selectedStyle, selectedRatio, selectedRes, selectedFps)
                        isCreating = false
                        onGoToAutoEdit(id)
                    }
                },
                enabled = !isCreating && title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = AuroraViolet, contentColor = Color.White),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("create_and_auto_edit_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.aiAutoEdit, fontWeight = FontWeight.Bold)
            }
        }
    }
}
