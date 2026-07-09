package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.History
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.viewmodel.ProjectViewModel
import com.example.ui.theme.getStatusColors
import com.example.ui.theme.getPublishStatusColors
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.clickable

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProjectDetailScreen(
    viewModel: ProjectViewModel,
    projectId: Int,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: (Int) -> Unit,
    onNavigateToGenerate: (Int) -> Unit
) {
    val context = LocalContext.current
    val projectState by viewModel.currentProject.collectAsStateWithLifecycle()
    val projectHistory by viewModel.projectHistory.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    
    var isFinalSetExpanded by remember { mutableStateOf(true) }
    var isTimelineExpanded by remember { mutableStateOf(true) }
    var isReleasePackExpanded by remember { mutableStateOf(true) }
    var selectedTimelineFilter by remember { mutableStateOf<String?>(null) }
    
    // Compare versions dialog state
    var showCompareDialog by remember { mutableStateOf(false) }
    var compareOlderItem by remember { mutableStateOf<com.example.data.model.GeneratedContentEntity?>(null) }
    var compareNewerItem by remember { mutableStateOf<com.example.data.model.GeneratedContentEntity?>(null) }
    
    var activeHistoryItem by remember { mutableStateOf<com.example.data.model.GeneratedContentEntity?>(null) }
    var isPreviewModeInDialog by remember { mutableStateOf(false) }
    var editDraftTextInDialog by remember { mutableStateOf("") }

    LaunchedEffect(activeHistoryItem) {
        editDraftTextInDialog = activeHistoryItem?.content ?: ""
    }

    LaunchedEffect(projectId) {
        viewModel.selectProject(projectId)
    }

    val project = projectState

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Showcase Case Study",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (project != null) {
                        IconButton(
                            onClick = { onNavigateToEdit(project.id) },
                            modifier = Modifier.testTag("edit_project_button")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit Project")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (project == null || project.id != projectId) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding)
                    .verticalScroll(scrollState)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Card
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "Version ${project.version.ifBlank { "1.0.0" }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            
                            val statusColors = getStatusColors(project.status)
                            val badgeBg = statusColors.first
                            val badgeColor = statusColors.second
                            val badgeBorder = statusColors.third
                            val borderStroke = if (badgeBorder != androidx.compose.ui.graphics.Color.Transparent) BorderStroke(1.dp, badgeBorder) else null
                            
                            Card(
                                colors = CardDefaults.cardColors(containerColor = badgeBg),
                                shape = RoundedCornerShape(8.dp),
                                border = borderStroke
                            ) {
                                Text(
                                    text = project.status,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            // Publish Status Badge (v1.8.0)
                            val pubColors = getPublishStatusColors(project.publishStatus)
                            val pubBg = pubColors.first
                            val pubColor = pubColors.second
                            val pubBorder = pubColors.third
                            val pubBorderStroke = if (pubBorder != androidx.compose.ui.graphics.Color.Transparent) BorderStroke(1.dp, pubBorder) else null

                            Card(
                                colors = CardDefaults.cardColors(containerColor = pubBg),
                                shape = RoundedCornerShape(8.dp),
                                border = pubBorderStroke,
                                modifier = Modifier.testTag("publish_status_badge_${project.publishStatus}")
                            ) {
                                Text(
                                    text = project.publishStatus,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = pubColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = project.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 24.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        if (project.techStack.isNotBlank()) {
                            Text(
                                text = "CORE TECH STACK",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            androidx.compose.foundation.layout.FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                project.techStack.split(",").forEach { tech ->
                                    if (tech.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = tech.trim(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Portfolio Readiness Score Card
                val (score, suggestion) = remember(project, projectHistory) {
                    viewModel.calculatePortfolioReadiness(project)
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("portfolio_readiness_card")
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Portfolio Readiness",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$score%",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (score >= 80) MaterialTheme.colorScheme.tertiary else if (score >= 50) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("portfolio_readiness_percentage")
                            )
                        }

                        LinearProgressIndicator(
                            progress = score / 100f,
                            color = if (score >= 80) MaterialTheme.colorScheme.tertiary else if (score >= 50) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.testTag("portfolio_readiness_suggestion")
                            )
                        }
                    }
                }

                // AI Action Banner
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    onClick = { onNavigateToGenerate(project.id) },
                    modifier = Modifier.testTag("detail_generate_ai_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Forge Portfolio Assets",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Generate READMEs, Social media posts, summaries, app store text, and scripts instantly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Problem Solved
                if (project.problemSolved.isNotBlank()) {
                    DetailSectionCard(
                        title = "🎯 The Problem & Mission",
                        content = project.problemSolved
                    )
                }

                // Main Features
                if (project.features.isNotBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "✨ Key Project Features",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            project.features.split(",").forEach { feature ->
                                if (feature.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "•",
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 16.sp
                                        )
                                        Text(
                                            text = feature.trim(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Challenges and Solutions
                if (project.challenges.isNotBlank() || project.fixes.isNotBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "🧠 Engineering Challenge & Resolution",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            
                            if (project.challenges.isNotBlank()) {
                                Column {
                                    Text(
                                        text = "DEVELOPMENT OBSTACLE:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = project.challenges,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            
                            if (project.fixes.isNotBlank()) {
                                Column {
                                    Text(
                                        text = "ENGINEERING RESOLUTION / FIX:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = project.fixes,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Testing & QA Notes
                if (project.testNotes.isNotBlank()) {
                    DetailSectionCard(
                        title = "🔬 Testing & Quality Assurance",
                        content = project.testNotes
                    )
                }

                // Portfolio Notes
                if (project.portfolioNotes.isNotBlank()) {
                    DetailSectionCard(
                        title = "📋 Portfolio & Architectural Learnings",
                        content = project.portfolioNotes
                    )
                }

                // 📦 Release Pack Studio Card (v1.8.0)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth().testTag("release_pack_studio_section")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { isReleasePackExpanded = !isReleasePackExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "📦 Release Pack Studio",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val checklistItems = viewModel.getReleaseChecklist(project)
                                val completedCount = checklistItems.count { it.isCompleted }
                                Badge(
                                    containerColor = if (completedCount == checklistItems.size) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                                    contentColor = if (completedCount == checklistItems.size) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSecondary
                                ) {
                                    Text("$completedCount/${checklistItems.size}", modifier = Modifier.padding(horizontal = 4.dp))
                                }
                            }
                            IconButton(onClick = { isReleasePackExpanded = !isReleasePackExpanded }) {
                                Icon(
                                    imageVector = if (isReleasePackExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Toggle Release Pack Studio"
                                )
                            }
                        }

                        if (isReleasePackExpanded) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(12.dp))

                            // 1. Publish Status
                            Text(
                                text = "PUBLISH STATUS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            val statuses = listOf("Draft", "Docs Ready", "Release Pack Ready", "Published")
                            androidx.compose.foundation.layout.FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                statuses.forEach { statusName ->
                                    val isSelected = project.publishStatus == statusName
                                    val chipColors = if (isSelected) {
                                        val col = getPublishStatusColors(statusName)
                                        AssistChipDefaults.assistChipColors(
                                            containerColor = col.first,
                                            labelColor = col.second
                                        )
                                    } else {
                                        AssistChipDefaults.assistChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                            labelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    }
                                    val border = if (isSelected) {
                                        val col = getPublishStatusColors(statusName)
                                        BorderStroke(1.dp, col.third)
                                    } else {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                    }

                                    AssistChip(
                                        onClick = { viewModel.updateProjectPublishStatus(project.id, statusName) },
                                        label = { Text(statusName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold) },
                                        colors = chipColors,
                                        border = border,
                                        modifier = Modifier.testTag("publish_chip_$statusName")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // 2. Checklist
                            Text(
                                text = "RELEASE READINESS CHECKLIST",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            val checklistItems = viewModel.getReleaseChecklist(project)
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                checklistItems.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f))
                                            .clickable(enabled = !item.isAutomatic) {
                                                viewModel.toggleChecklistItem(project.id, item.id)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            if (item.isAutomatic) {
                                                Icon(
                                                    imageVector = if (item.isCompleted) Icons.Default.CheckCircle else Icons.Default.Close,
                                                    contentDescription = if (item.isCompleted) "Completed" else "Pending",
                                                    tint = if (item.isCompleted) androidx.compose.ui.graphics.Color(0xFF81C784) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            } else {
                                                Checkbox(
                                                    checked = item.isCompleted,
                                                    onCheckedChange = { viewModel.toggleChecklistItem(project.id, item.id) },
                                                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                                                    modifier = Modifier.size(20.dp).testTag("checklist_checkbox_${item.id}")
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        text = item.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (item.isCompleted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                                    )
                                                    if (item.isAutomatic) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(4.dp))
                                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                                        ) {
                                                            Text(
                                                                "Auto",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontSize = 9.sp,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = item.description,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // 3. Studio Actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.buildAndSaveReleasePack(project) { savedDoc ->
                                            Toast.makeText(context, "Release Pack Compiled & Saved!", Toast.LENGTH_SHORT).show()
                                            activeHistoryItem = savedDoc
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("build_release_pack_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(Icons.Default.Build, contentDescription = "Build Release Pack", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Build Release Pack", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }

                                FilledTonalButton(
                                    onClick = {
                                        viewModel.shareReleaseBundleZip(project)
                                        Toast.makeText(context, "Compiling Zip Bundle...", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.weight(1f).testTag("export_release_bundle_button"),
                                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = "Export Release Bundle", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Export Zip Bundle", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 1. Final Documentation Set (Collapsible)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth().testTag("final_documents_section")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                Text(
                                    text = "🎯 Final Documentation Set",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val finalItemsCount = projectHistory.count { it.status == "Final" }
                                if (finalItemsCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary
                                    ) {
                                        Text("$finalItemsCount", modifier = Modifier.padding(horizontal = 4.dp))
                                    }
                                }
                            }
                            IconButton(onClick = { isFinalSetExpanded = !isFinalSetExpanded }) {
                                Icon(
                                    imageVector = if (isFinalSetExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = if (isFinalSetExpanded) "Collapse" else "Expand"
                                )
                            }
                        }

                        if (isFinalSetExpanded) {
                            val finalDocs = projectHistory.filter { it.status == "Final" }
                            if (finalDocs.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No final documents yet. Mark a draft as Final to build your release set.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp).testTag("final_empty_state_text")
                                    )
                                }
                            } else {
                                val readmeDoc = finalDocs.find { it.contentType == "GITHUB_README" }
                                val portfolioDoc = finalDocs.find { it.contentType == "PORTFOLIO_SUMMARY" }
                                val releaseDoc = finalDocs.find { it.contentType == "RELEASE_NOTES" }
                                val demoDoc = finalDocs.find { it.contentType == "DEMO_VIDEO_SCRIPT" }
                                val otherDocs = finalDocs.filter { 
                                    it.contentType != "GITHUB_README" && 
                                    it.contentType != "PORTFOLIO_SUMMARY" && 
                                    it.contentType != "RELEASE_NOTES" && 
                                    it.contentType != "DEMO_VIDEO_SCRIPT" 
                                }

                                val groupedList = listOf(
                                    "Final README" to readmeDoc,
                                    "Final Portfolio Case Study" to portfolioDoc,
                                    "Final Release Notes" to releaseDoc,
                                    "Final Demo Script" to demoDoc
                                )

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    groupedList.forEach { (label, doc) ->
                                        if (doc != null) {
                                            FinalDocRow(label, doc) { activeHistoryItem = doc }
                                        }
                                    }
                                    if (otherDocs.isNotEmpty()) {
                                        otherDocs.forEach { doc ->
                                            val label = "Final " + doc.contentType.replace("_", " ").lowercase().replaceFirstChar { it.titlecase() }
                                            FinalDocRow(label, doc) { activeHistoryItem = doc }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Document Version Timeline (Collapsible)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth().testTag("version_timeline_section")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                Text(
                                    text = "📜 Document Version Timeline",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${projectHistory.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            IconButton(onClick = { isTimelineExpanded = !isTimelineExpanded }) {
                                Icon(
                                    imageVector = if (isTimelineExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = if (isTimelineExpanded) "Collapse" else "Expand"
                                )
                            }
                        }

                        if (isTimelineExpanded) {
                            val filterOptions = listOf(
                                "All" to null,
                                "README" to "GITHUB_README",
                                "Portfolio Case Study" to "PORTFOLIO_SUMMARY",
                                "Release Notes" to "RELEASE_NOTES",
                                "App Store Description" to "APP_STORE_DESCRIPTION",
                                "Social Media Caption" to "SOCIAL_MEDIA_CAPTION",
                                "Demo Video Script" to "DEMO_VIDEO_SCRIPT"
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                filterOptions.forEach { (label, typeKey) ->
                                    val isSelected = selectedTimelineFilter == typeKey
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedTimelineFilter = typeKey },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("timeline_filter_$label")
                                    )
                                }
                            }

                            val sortedTimeline = remember(projectHistory, selectedTimelineFilter) {
                                projectHistory
                                    .filter { selectedTimelineFilter == null || it.contentType == selectedTimelineFilter }
                                    .sortedByDescending { it.createdAt }
                            }

                            if (sortedTimeline.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No matching versions found.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                            } else {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    sortedTimeline.forEach { historyItem ->
                                        TimelineItemCard(historyItem) { activeHistoryItem = historyItem }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { 
                                        if (projectHistory.size >= 2) {
                                            val sorted = projectHistory.sortedBy { it.createdAt }
                                            compareOlderItem = sorted.first()
                                            compareNewerItem = sorted.last()
                                        } else if (projectHistory.isNotEmpty()) {
                                            compareOlderItem = projectHistory.first()
                                            compareNewerItem = projectHistory.first()
                                        }
                                        showCompareDialog = true 
                                    },
                                    modifier = Modifier.weight(1.5f).height(40.dp).testTag("button_open_diff_studio"),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Compare, 
                                        contentDescription = null, 
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Diff Studio", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }

                                Button(
                                    onClick = {
                                        coroutineScope.launch {
                                            val changelogText = com.example.data.service.LocalChangelogGenerator.generate(project, projectHistory)
                                            val title = "Changelog v${project.version.ifBlank { "1.0.0" }}"
                                            val saved = viewModel.generateAndSaveChangelog(project.id, title, changelogText)
                                            activeHistoryItem = saved
                                            isPreviewModeInDialog = false
                                            Toast.makeText(context, "Generated Offline Changelog!", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.weight(2f).height(40.dp).testTag("button_generate_changelog"),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome, 
                                        contentDescription = null, 
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Generate Changelog", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { onNavigateToGenerate(project.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("detail_generate_content_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate with AI", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Export Project Pack Card
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                    ),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "📦 Portfolio Export Center",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Compile full project specifications, engineering challenges, and AI content history into a unified markdown document.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Export Pack button
                            OutlinedButton(
                                onClick = {
                                    val file = viewModel.exportProjectPack(project)
                                    if (file != null) {
                                        Toast.makeText(context, "Exported: ${file.name}", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Failed to compile project pack.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("button_export_pack"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export Pack", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            // Share Pack button
                            Button(
                                onClick = {
                                    viewModel.shareProjectPack(project)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("button_share_pack"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share Pack", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(48.dp))
            }
        }
    }

    // Detail Dialog for Viewing Saved AI Documentation
    if (activeHistoryItem != null) {
        val item = activeHistoryItem!!
        AlertDialog(
            onDismissRequest = { activeHistoryItem = null },
            title = {
                Text(
                    text = item.title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 450.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val formattedDate = remember(item.createdAt) {
                        java.text.SimpleDateFormat("MMM dd, yyyy - HH:mm", java.util.Locale.getDefault())
                            .format(java.util.Date(item.createdAt))
                    }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Generated on $formattedDate",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                        
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Copy Action
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("ProjectForge Output", editDraftTextInDialog)
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, "Copied as Markdown!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(36.dp).testTag("dialog_copy")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy Content",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            
                            // Export Action
                            IconButton(
                                onClick = {
                                    val tempEntityForExport = item.copy(content = editDraftTextInDialog)
                                    val file = viewModel.exportGeneratedContent(projectState?.name ?: "Project", tempEntityForExport)
                                    if (file != null) {
                                        Toast.makeText(context, "Exported: ${file.name}", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.size(36.dp).testTag("dialog_export")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Export as Markdown File",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            
                            // Share Action
                            IconButton(
                                onClick = {
                                    val tempEntityForShare = item.copy(content = editDraftTextInDialog)
                                    viewModel.shareGeneratedContent(projectState?.name ?: "Project", tempEntityForShare)
                                },
                                modifier = Modifier.size(36.dp).testTag("dialog_share")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share Content",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    
                    // Status selector
                    Text(
                        text = "Status & Visibility:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("Draft", "Final", "Archived").forEach { statusOption ->
                            val isSelectedStatus = item.status == statusOption
                            FilterChip(
                                selected = isSelectedStatus,
                                onClick = {
                                    val updated = item.copy(status = statusOption, content = editDraftTextInDialog)
                                    viewModel.updateGeneratedContent(updated)
                                    activeHistoryItem = updated
                                    Toast.makeText(context, "Status set to $statusOption", Toast.LENGTH_SHORT).show()
                                },
                                label = { Text(statusOption, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("dialog_chip_status_$statusOption")
                            )
                        }
                    }

                    // Toggles for Preview and Raw Markdown
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { isPreviewModeInDialog = false },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (!isPreviewModeInDialog) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (!isPreviewModeInDialog) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f).height(32.dp).testTag("dialog_tab_raw")
                        ) {
                            Text("Raw Markdown", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        
                        FilledTonalButton(
                            onClick = { isPreviewModeInDialog = true },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (isPreviewModeInDialog) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (isPreviewModeInDialog) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f).height(32.dp).testTag("dialog_tab_preview")
                        ) {
                            Text("Preview", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        if (!isPreviewModeInDialog) {
                            OutlinedTextField(
                                value = editDraftTextInDialog,
                                onValueChange = { editDraftTextInDialog = it },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("dialog_raw_input"),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    lineHeight = 18.sp
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                ),
                                shape = RoundedCornerShape(8.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                    .padding(12.dp)
                                    .testTag("dialog_preview_container")
                            ) {
                                com.example.ui.components.MarkdownPreview(
                                    markdown = editDraftTextInDialog
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        activeHistoryItem?.let { currentItem ->
                            if (editDraftTextInDialog != currentItem.content) {
                                viewModel.updateGeneratedContent(currentItem.copy(content = editDraftTextInDialog))
                                Toast.makeText(context, "Saved changes to document!", Toast.LENGTH_SHORT).show()
                            }
                        }
                        activeHistoryItem = null
                    }
                ) {
                    Text("Close")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteGeneratedContent(item)
                        activeHistoryItem = null
                        Toast.makeText(context, "Deleted documentation draft", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }

    if (showCompareDialog) {
        AlertDialog(
            onDismissRequest = { showCompareDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Compare,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "⚖️ Diff Studio & Version Review",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 500.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Compare any two versions of documents saved under this project.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Baseline selector
                    Column {
                        Text("Baseline (Older Document):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            projectHistory.forEach { item ->
                                val isSelected = compareOlderItem?.id == item.id
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { compareOlderItem = item },
                                    label = { Text(item.title, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("compare_older_chip_${item.id}")
                                )
                            }
                        }
                    }

                    // Comparison selector
                    Column {
                        Text("Comparison (Newer Document):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            projectHistory.forEach { item ->
                                val isSelected = compareNewerItem?.id == item.id
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { compareNewerItem = item },
                                    label = { Text(item.title, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("compare_newer_chip_${item.id}")
                                )
                            }
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                    val older = compareOlderItem
                    val newer = compareNewerItem

                    if (older != null && newer != null) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Quick stats side-by-side comparison card
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val olderScore = remember(older.content) { com.example.data.service.DocumentationQualityChecker.check(older.content).score }
                                    val newerScore = remember(newer.content) { com.example.data.service.DocumentationQualityChecker.check(newer.content).score }
                                    val olderWords = remember(older.content) { older.content.split("\\s+".toRegex()).filter { it.isNotBlank() }.size }
                                    val newerWords = remember(newer.content) { newer.content.split("\\s+".toRegex()).filter { it.isNotBlank() }.size }
                                    val scoreDiff = newerScore - olderScore

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("METRICS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text("BASELINE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        Text("COMPARISON", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Quality Score", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("$olderScore%", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("$newerScore%", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (scoreDiff >= 0) "+$scoreDiff%" else "$scoreDiff%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (scoreDiff >= 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Word Count", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("$olderWords", style = MaterialTheme.typography.bodySmall)
                                        Text("$newerWords", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Revision highlights card (offline generated summary)
                            val highlights = remember(older, newer) {
                                com.example.data.service.RevisionSummaryGenerator.generateSummary(older.content, newer.content)
                            }
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("🔧 Revision Highlights", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    highlights.forEach { h ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                                            Text("•", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                            Text(h, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }

                            // Diff statistics & interactive line-by-line preview
                            val diffLines = remember(older, newer) {
                                com.example.data.service.SimpleDiffUtils.generateDiff(older.content, newer.content)
                            }
                            val addedCount = remember(diffLines) { diffLines.count { it.type == com.example.data.service.DiffType.ADDED } }
                            val removedCount = remember(diffLines) { diffLines.count { it.type == com.example.data.service.DiffType.REMOVED } }
                            val unchangedCount = remember(diffLines) { diffLines.count { it.type == com.example.data.service.DiffType.UNCHANGED } }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Interactive Line Diff", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("+$addedCount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                                    Text("-$removedCount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                    Text("=$unchangedCount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 150.dp, max = 250.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    diffLines.forEach { line ->
                                        val bg = when (line.type) {
                                            com.example.data.service.DiffType.ADDED -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
                                            com.example.data.service.DiffType.REMOVED -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                                            com.example.data.service.DiffType.UNCHANGED -> androidx.compose.ui.graphics.Color.Transparent
                                        }
                                        val textColor = when (line.type) {
                                            com.example.data.service.DiffType.ADDED -> MaterialTheme.colorScheme.tertiary
                                            com.example.data.service.DiffType.REMOVED -> MaterialTheme.colorScheme.error
                                            com.example.data.service.DiffType.UNCHANGED -> MaterialTheme.colorScheme.onSurface
                                        }
                                        val prefix = when (line.type) {
                                            com.example.data.service.DiffType.ADDED -> "+"
                                            com.example.data.service.DiffType.REMOVED -> "-"
                                            com.example.data.service.DiffType.UNCHANGED -> " "
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(bg)
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "$prefix ${line.text}",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    lineHeight = 16.sp
                                                ),
                                                color = textColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Select baseline and comparison documents to calculate diff.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showCompareDialog = false }
                ) {
                    Text("Close")
                }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }
}

@Composable
fun DetailSectionCard(title: String, content: String) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 22.sp
            )
        }
    }
}

@Composable
fun FinalDocRow(
    label: String,
    doc: com.example.data.model.GeneratedContentEntity,
    onClick: () -> Unit
) {
    val score = remember(doc.content) { com.example.data.service.DocumentationQualityChecker.check(doc.content).score }
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f)
        ),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth().testTag("final_doc_row_${doc.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiary),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "Score: $score%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun TimelineItemCard(
    item: com.example.data.model.GeneratedContentEntity,
    onClick: () -> Unit
) {
    val qualityScore = remember(item.content) { com.example.data.service.DocumentationQualityChecker.check(item.content).score }
    val formattedDate = remember(item.createdAt) {
        java.text.SimpleDateFormat("MMM dd, yyyy - HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(item.createdAt))
    }
    val typeDisplayName = remember(item.contentType) {
        item.contentType.replace("_", " ")
            .split(" ")
            .joinToString(" ") { word ->
                word.lowercase().replaceFirstChar { it.titlecase() }
            }
    }
    val previewSnippet = remember(item.content) {
        val cleanContent = item.content.replace("#", "").replace("*", "").trim()
        if (cleanContent.length > 90) cleanContent.take(90) + "..." else cleanContent
    }

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth().testTag("timeline_item_${item.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$typeDisplayName • $formattedDate",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val statusColor = when (item.status) {
                        "Final" -> MaterialTheme.colorScheme.tertiary
                        "Archived" -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        else -> MaterialTheme.colorScheme.secondary
                    }
                    Text(
                        text = item.status,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(statusColor.copy(alpha = 0.1f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "QS: $qualityScore%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (previewSnippet.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = previewSnippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
            }
        }
    }
}
