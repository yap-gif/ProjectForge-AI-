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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.viewmodel.ProjectViewModel
import com.example.R
import com.example.ui.theme.getStatusColors
import com.example.ui.theme.getPublishStatusColors
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.clickable
import com.example.ui.components.*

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
    val activityLogs by viewModel.projectActivityLogs.collectAsStateWithLifecycle()
    val isDemoWalkthrough by viewModel.isDemoWalkthrough.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    
    var isOverviewExpanded by remember { mutableStateOf(true) }
    var isReadinessExpanded by remember { mutableStateOf(true) }
    var isFinalSetExpanded by remember { mutableStateOf(true) }
    var isTimelineExpanded by remember { mutableStateOf(false) }
    var isReleasePackExpanded by remember { mutableStateOf(true) }
    var isAnalyticsExpanded by remember { mutableStateOf(false) }
    var isActivityTimelineExpanded by remember { mutableStateOf(false) }
    var selectedTimelineFilter by remember { mutableStateOf<String?>(null) }
    
    // Compare versions dialog state
    var showCompareDialog by remember { mutableStateOf(false) }
    var showDiffHelp by remember { mutableStateOf(false) }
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
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.title_showcase_case_study),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.desc_back_action))
                    }
                },
                actions = {
                    if (project != null) {
                        IconButton(
                            onClick = { onNavigateToEdit(project.id) },
                            modifier = Modifier.testTag("edit_project_button")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.desc_edit_project))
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
                val (score, suggestion) = remember(project, projectHistory) {
                    viewModel.calculatePortfolioReadiness(project)
                }
                val healthScore = remember(project, projectHistory) {
                    viewModel.calculateProjectHealth(project, projectHistory)
                }
                val insights = remember(project, projectHistory) {
                    viewModel.getProjectInsights(project, projectHistory)
                }

                // Walkthrough Teaching Banner
                if (isDemoWalkthrough) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("demo_walkthrough_detail_banner"),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.tertiary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.badge_detail_walkthrough_active),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = stringResource(R.string.badge_detail_walkthrough_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }

                // 1. Project Overview (Collapsible)
                ProjectOverviewCard(
                    project = project,
                    isExpanded = isOverviewExpanded,
                    onToggle = { isOverviewExpanded = !isOverviewExpanded }
                )

                // 2. Portfolio Readiness (Collapsible)
                PortfolioReadinessCard(
                    score = score,
                    suggestion = suggestion,
                    isExpanded = isReadinessExpanded,
                    onToggle = { isReadinessExpanded = !isReadinessExpanded }
                )

                // 3. Analytics & Insights (Collapsible)
                AnalyticsAndInsightsCard(
                    healthScore = healthScore,
                    insights = insights,
                    isExpanded = isAnalyticsExpanded,
                    onToggle = { isAnalyticsExpanded = !isAnalyticsExpanded }
                )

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
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    onClickLabel = if (isReleasePackExpanded) stringResource(com.example.R.string.collapse_section) else stringResource(com.example.R.string.expand_section),
                                    onClick = { isReleasePackExpanded = !isReleasePackExpanded }
                                )
                                .semantics {
                                    stateDescription = if (isReleasePackExpanded) "Expanded" else "Collapsed"
                                },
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
                            Icon(
                                imageVector = if (isReleasePackExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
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
                                val snackbarMsgSaved = stringResource(id = R.string.snackbar_release_saved)
                                Button(
                                    onClick = {
                                        viewModel.buildAndSaveReleasePack(project) { savedDoc ->
                                            coroutineScope.launch { snackbarHostState.showSnackbar(snackbarMsgSaved) }
                                            activeHistoryItem = savedDoc
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("build_release_pack_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(Icons.Default.Build, contentDescription = stringResource(id = R.string.release_compile_new), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(id = R.string.release_compile_new), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }

                                val snackbarMsgCompiling = stringResource(id = R.string.snackbar_compiling_zip)
                                FilledTonalButton(
                                    onClick = {
                                        viewModel.shareReleaseBundleZip(project)
                                        coroutineScope.launch { snackbarHostState.showSnackbar(snackbarMsgCompiling) }
                                    },
                                    modifier = Modifier.weight(1f).testTag("export_release_bundle_button"),
                                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = stringResource(id = R.string.release_export_zip), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(id = R.string.release_export_zip), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    onClickLabel = if (isFinalSetExpanded) stringResource(com.example.R.string.collapse_section) else stringResource(com.example.R.string.expand_section),
                                    onClick = { isFinalSetExpanded = !isFinalSetExpanded }
                                )
                                .semantics {
                                    stateDescription = if (isFinalSetExpanded) "Expanded" else "Collapsed"
                                },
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
                            Icon(
                                imageVector = if (isFinalSetExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    onClickLabel = if (isTimelineExpanded) stringResource(com.example.R.string.collapse_section) else stringResource(com.example.R.string.expand_section),
                                    onClick = { isTimelineExpanded = !isTimelineExpanded }
                                )
                                .semantics {
                                    stateDescription = if (isTimelineExpanded) "Expanded" else "Collapsed"
                                },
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
                            Icon(
                                imageVector = if (isTimelineExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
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
                                    modifier = Modifier.weight(1.5f).heightIn(min = 48.dp).testTag("button_open_diff_studio"),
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
                                    Text(stringResource(id = R.string.btn_diff_studio), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }

                                Button(
                                    onClick = {
                                        coroutineScope.launch {
                                            val changelogText = com.example.data.service.LocalChangelogGenerator.generate(project, projectHistory)
                                            val title = "Changelog v${project.version.ifBlank { "1.0.0" }}"
                                            val saved = viewModel.generateAndSaveChangelog(project.id, title, changelogText)
                                            activeHistoryItem = saved
                                            isPreviewModeInDialog = false
                                            snackbarHostState.showSnackbar(context.getString(R.string.snackbar_generated_changelog))
                                        }
                                    },
                                    modifier = Modifier.weight(2f).heightIn(min = 48.dp).testTag("button_generate_changelog"),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome, 
                                        contentDescription = null, 
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(id = R.string.btn_generate_changelog), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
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
                    Text(stringResource(id = R.string.label_generate_with_ai), fontWeight = FontWeight.Bold, fontSize = 16.sp)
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
                                        coroutineScope.launch { snackbarHostState.showSnackbar("Exported: ${file.name}") }
                                    } else {
                                        coroutineScope.launch { snackbarHostState.showSnackbar("Failed to compile project pack.") }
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
                                Text(stringResource(id = R.string.label_export_pack), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            // Share Pack button
                            Button(
                                onClick = {
                                    viewModel.shareProjectPack(project)
                                    val sharingMsg = context.getString(R.string.snackbar_sharing_project_pack)
                                    coroutineScope.launch { snackbarHostState.showSnackbar(sharingMsg) }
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
                                Text(stringResource(id = R.string.label_share_pack), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }

                // 3. Project Activity Log Timeline (Collapsible) (Requirement 4)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth().testTag("project_activity_timeline_section")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    onClickLabel = if (isActivityTimelineExpanded) stringResource(com.example.R.string.collapse_section) else stringResource(com.example.R.string.expand_section),
                                    onClick = { isActivityTimelineExpanded = !isActivityTimelineExpanded }
                                )
                                .semantics {
                                    stateDescription = if (isActivityTimelineExpanded) "Expanded" else "Collapsed"
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "🕒 Project Activity Log",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ) {
                                    Text("${activityLogs.size}", modifier = Modifier.padding(horizontal = 4.dp))
                                }
                            }
                            Icon(
                                imageVector = if (isActivityTimelineExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        if (isActivityTimelineExpanded) {
                            if (activityLogs.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.empty_no_activities),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            } else {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val sortedLogs: List<com.example.data.model.ActivityLogEntity> = activityLogs.sortedByDescending { it.createdAt }
                                    sortedLogs.forEach { log ->
                                        val localizedItem = remember(log, context) {
                                            com.example.ui.util.ActivityLogLocalizer.formatActivity(log, context)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f))
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = localizedItem.icon,
                                                    contentDescription = null,
                                                    tint = localizedItem.iconColor,

                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column {
                                                    Text(
                                                        text = localizedItem.message,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "${localizedItem.title} • ${localizedItem.formattedDate}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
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
                                    coroutineScope.launch { snackbarHostState.showSnackbar("Copied as Markdown!") }
                                },
                                modifier = Modifier.testTag("dialog_copy")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy Content",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            
                            // Export Action
                            IconButton(
                                onClick = {
                                    val tempEntityForExport = item.copy(content = editDraftTextInDialog)
                                    val file = viewModel.exportGeneratedContent(projectState?.name ?: "Project", tempEntityForExport)
                                    if (file != null) {
                                        coroutineScope.launch { snackbarHostState.showSnackbar("Exported: ${file.name}") }
                                    } else {
                                        coroutineScope.launch { snackbarHostState.showSnackbar("Export failed") }
                                    }
                                },
                                modifier = Modifier.testTag("dialog_export")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Export as Markdown File",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            
                            // Share Action
                            IconButton(
                                onClick = {
                                    val tempEntityForShare = item.copy(content = editDraftTextInDialog)
                                    viewModel.shareGeneratedContent(projectState?.name ?: "Project", tempEntityForShare)
                                },
                                modifier = Modifier.testTag("dialog_share")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share Content",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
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
                                    coroutineScope.launch { snackbarHostState.showSnackbar("Status set to $statusOption") }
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
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dialog_tab_raw")
                        ) {
                            Text(stringResource(id = R.string.label_raw_markdown), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        
                        FilledTonalButton(
                            onClick = { isPreviewModeInDialog = true },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (isPreviewModeInDialog) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (isPreviewModeInDialog) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dialog_tab_preview")
                        ) {
                            Text(stringResource(id = R.string.label_preview), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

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
                                coroutineScope.launch { snackbarHostState.showSnackbar("Saved changes to document!") }
                            }
                        }
                        activeHistoryItem = null
                    }
                ) {
                    Text(stringResource(id = R.string.btn_close))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteGeneratedContent(item)
                        activeHistoryItem = null
                        coroutineScope.launch { snackbarHostState.showSnackbar("Deleted documentation draft") }
                    }
                ) {
                    Text(stringResource(id = R.string.btn_delete), color = MaterialTheme.colorScheme.error)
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
                    IconButton(
                        onClick = { showDiffHelp = true },
                        modifier = Modifier.testTag("diff_help_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Help,
                            contentDescription = "Help",
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                
                if (showDiffHelp) {
                    AlertDialog(
                        onDismissRequest = { showDiffHelp = false },
                        title = { Text(stringResource(id = R.string.diff_help_title), fontWeight = FontWeight.Bold) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "What it does:",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Diff Studio displays a precise, line-by-line colored difference view between any two historic document drafts. It highlights added lines in green, removed lines in red, and unchanged lines in standard text.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "When to use it:",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Use this to review changes between generations, track enhancements, and see how quality scores evolved over revisions.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Next Action:",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Select an 'Older Draft' on the left and a 'Newer Draft' on the right, then scroll down to inspect the interactive colored additions and deletions.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showDiffHelp = false }) {
                                Text(stringResource(id = R.string.got_it))
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp)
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
                        Text(stringResource(id = R.string.label_baseline), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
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
                        Text(stringResource(id = R.string.label_comparison), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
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

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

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
                                        Text(stringResource(id = R.string.tbl_metrics), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text(stringResource(id = R.string.tbl_baseline), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        Text(stringResource(id = R.string.tbl_comparison), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(stringResource(id = R.string.quality_score), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                        Text(stringResource(id = R.string.tbl_word_count), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                Text(stringResource(id = R.string.diff_interactive), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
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
                    Text(stringResource(id = R.string.btn_close))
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


