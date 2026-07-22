package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.example.R
import com.example.data.model.ProjectEntity
import com.example.ui.viewmodel.ProjectViewModel
import com.example.ui.theme.getStatusColors
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.ui.theme.getPublishStatusColors
import java.text.SimpleDateFormat
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: ProjectViewModel,
    onNavigateToAddProject: () -> Unit,
    onNavigateToEditProject: (Int) -> Unit,
    onNavigateToProjectDetail: (Int) -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToGenerate: (Int) -> Unit,
    onNavigateToUserGuideHub: () -> Unit = {}
) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val allGeneratedContents by viewModel.allGeneratedContents.collectAsStateWithLifecycle()
    val isApiKeyConfigured by viewModel.isApiKeyConfigured.collectAsStateWithLifecycle()
    val isShowcaseMode by viewModel.isShowcaseMode.collectAsStateWithLifecycle()
    val isDemoWalkthrough by viewModel.isDemoWalkthrough.collectAsStateWithLifecycle()
    val hasCompletedOnboarding by viewModel.hasCompletedOnboarding.collectAsStateWithLifecycle()
    
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val currentContext = LocalContext.current
    
    if (!hasCompletedOnboarding) {
        AlertDialog(
            onDismissRequest = { /* Force interaction */ },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Welcome to ProjectForge AI",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Your local-first documentation companion for engineering portfolios and release packages.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Text(
                        text = "Core Workspace Workflow:",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    val steps = listOf(
                        "1. Create a project card highlighting architecture & tech stack",
                        "2. Generate rich portfolio documentation (READMEs, social posts)",
                        "3. Edit and preview Markdown documents side-by-side",
                        "4. Mark stable drafts as Final to lock revisions",
                        "5. Compile and export a ZIP Release Pack bundle",
                        "6. Maintain full control with local/encrypted backups"
                    )
                    
                    steps.forEach { step ->
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    TextButton(
                        onClick = { viewModel.setCompletedOnboarding(true) },
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text(stringResource(com.example.R.string.btn_skip))
                    }
                    
                    FilledTonalButton(
                        onClick = {
                            viewModel.createDemoProject { newId ->
                                viewModel.setCompletedOnboarding(true)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(currentContext.getString(com.example.R.string.snackbar_demo_loaded))
                                }
                            }
                        },
                        modifier = Modifier.testTag("onboarding_demo_button")
                    ) {
                        Text(stringResource(com.example.R.string.btn_load_demo))
                    }
                    
                    Button(
                        onClick = { viewModel.setCompletedOnboarding(true) },
                        modifier = Modifier.testTag("onboarding_start_button")
                    ) {
                        Text(stringResource(com.example.R.string.btn_start))
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 6.dp
        )
    }
    
    var searchQueries by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf("All Projects") }
    var activeTab by rememberSaveable { mutableStateOf("Workspace") }
    var showReleaseHelp by remember { mutableStateOf(false) }
    
    // Check key config on view entry
    LaunchedEffect(Unit) {
        viewModel.checkApiKeyConfig()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = when (activeTab) {
                                "Dashboard" -> stringResource(R.string.dashboard_title)
                                "Workspace" -> stringResource(R.string.nav_workspace)
                                "Release Studio" -> stringResource(R.string.release_pack_studio)
                                else -> stringResource(R.string.settings_title)
                            },
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    if (activeTab != "Settings") {
                        IconButton(
                            onClick = { activeTab = "Settings" },
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.settings_title)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            .semantics(mergeDescendants = true) {
                                contentDescription = "User profile: John Doe"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "JD",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = activeTab == "Dashboard",
                    onClick = { activeTab = "Dashboard" },
                    icon = { Icon(Icons.Default.Info, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_dashboard)) },
                    modifier = Modifier.testTag("tab_dashboard")
                )
                NavigationBarItem(
                    selected = activeTab == "Workspace",
                    onClick = { activeTab = "Workspace" },
                    icon = { Icon(Icons.Default.Build, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_workspace)) },
                    modifier = Modifier.testTag("tab_workspace")
                )
                NavigationBarItem(
                    selected = activeTab == "Release Studio",
                    onClick = { activeTab = "Release Studio" },
                    icon = { Icon(Icons.Default.List, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_release_studio)) },
                    modifier = Modifier.testTag("tab_release_studio")
                )
                NavigationBarItem(
                    selected = activeTab == "Settings",
                    onClick = { activeTab = "Settings" },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_settings)) },
                    modifier = Modifier.testTag("tab_settings")
                )
            }
        },
        floatingActionButton = {
            if (activeTab == "Workspace") {
                FloatingActionButton(
                    onClick = onNavigateToAddProject,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .padding(16.dp)
                        .testTag("add_project_fab")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = stringResource(com.example.R.string.workspace_create_project))
                        Text(stringResource(com.example.R.string.btn_forge_project), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            // Demo Walkthrough Teaching Banner
            if (isDemoWalkthrough) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .testTag("demo_walkthrough_teaching_banner"),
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
                                text = "💡 Walkthrough Mode Active",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = when (activeTab) {
                                    "Dashboard" -> "Explore portfolio analytics: see your readiness levels and strategic suggestions instantly."
                                    "Workspace" -> "Browse or tap any project workspace card below to access templates and generate draft content."
                                    "Release Studio" -> "Compile, bundle, and share offline ZIP packages of finalized documentation."
                                    else -> "Toggle walkthroughs, load mock assets, or reset settings in the app dashboard."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            // Secret Management Warning Bar
            if (!isApiKeyConfigured && activeTab != "Settings") {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Warning",
                            tint = MaterialTheme.colorScheme.error
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gemini AI in Offline Mock Mode",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "Using high-fidelity offline templates. Configure API key in Settings to unlock real-time Gemini intelligence.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                "Dashboard" -> {
                    val totalProjects = projects.size
                    val showcaseReady = projects.count { it.status == "Showcase Ready" }
                    val publishedProjects = projects.count { it.publishStatus == "Published" }
                    
                    val avgReadiness = if (projects.isNotEmpty()) {
                        projects.sumOf { viewModel.calculatePortfolioReadiness(it).first } / projects.size
                    } else 0
                    
                    val avgQuality = if (allGeneratedContents.isNotEmpty()) {
                        allGeneratedContents.sumOf { com.example.data.service.DocumentationQualityChecker.check(it.content).score } / allGeneratedContents.size
                    } else 0
                    
                    val totalDocs = allGeneratedContents.size
                    val finalDocs = allGeneratedContents.count { it.status == "Final" }
                    val releasePacks = allGeneratedContents.count { it.contentType == "RELEASE_PACK" }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Portfolio KPI Summary",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricItem(modifier = Modifier.weight(1f), label = "Total Projects", value = "$totalProjects", icon = Icons.Default.Build)
                            MetricItem(modifier = Modifier.weight(1f), label = "Showcase Ready", value = "$showcaseReady", icon = Icons.Default.CheckCircle)
                            MetricItem(modifier = Modifier.weight(1f), label = "Published", value = "$publishedProjects", icon = Icons.Default.Share)
                        }
                        
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricItem(modifier = Modifier.weight(1f), label = "Avg Readiness", value = "$avgReadiness%", icon = Icons.Default.Star)
                            MetricItem(modifier = Modifier.weight(1f), label = "Avg Doc Quality", value = "$avgQuality%", icon = Icons.Default.Favorite)
                        }
                        
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricItem(modifier = Modifier.weight(1f), label = "Total Docs", value = "$totalDocs", icon = Icons.Default.List)
                            MetricItem(modifier = Modifier.weight(1f), label = "Final Docs", value = "$finalDocs", icon = Icons.Default.Done)
                            MetricItem(modifier = Modifier.weight(1f), label = "Release Packs", value = "$releasePacks", icon = Icons.Default.ShoppingCart)
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "💡 Strategic Recommendations",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                val recommendations = mutableListOf<String>()
                                if (totalProjects == 0) {
                                    recommendations.add("Start by forging your first project entry to construct your portfolio index.")
                                } else {
                                    if (avgReadiness < 80) {
                                        recommendations.add("Average Readiness is currently $avgReadiness%. Complete draft forms to hit target professional baseline (80%).")
                                    }
                                    if (finalDocs == 0) {
                                        recommendations.add("No draft is marked as 'Final'. Finalize documents in Project Details to build your showcase pack.")
                                    }
                                    if (releasePacks == 0) {
                                        recommendations.add("Compile a 'Release Pack' inside Project Detail to bundle all assets for prospective recruiters.")
                                    }
                                    if (publishedProjects < totalProjects) {
                                        recommendations.add("You have unpublished project packages. Set their publish status to 'Published' as you share them.")
                                    }
                                }
                                if (recommendations.isEmpty()) {
                                    recommendations.add("Fantastic job! Your portfolio meets premium professional documentation standard. Keep adding projects!")
                                }
                                recommendations.forEach { rec ->
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("•", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text(rec, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }
                "Workspace" -> {
                    // Search Bar
                    OutlinedTextField(
                        value = searchQueries,
                        onValueChange = { searchQueries = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("search_input"),
                        placeholder = { Text(stringResource(com.example.R.string.placeholder_search_projects)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQueries.isNotEmpty()) {
                                IconButton(onClick = { searchQueries = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = stringResource(com.example.R.string.desc_back))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )

                    // Sophisticated Filter Chips Row
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val filters = listOf(
                            "All Projects", 
                            "Needs Work", 
                            "Docs Ready", 
                            "Release Pack Ready", 
                            "Published", 
                            "High Quality", 
                            "Recently Updated"
                        )
                        items(filters) { filter ->
                            val isSelected = selectedFilter == filter
                            val chipBg = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            val chipText = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                            val chipBorder = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            
                            Surface(
                                onClick = { selectedFilter = filter },
                                shape = RoundedCornerShape(20.dp),
                                color = chipBg,
                                contentColor = chipText,
                                border = chipBorder,
                                modifier = Modifier.testTag("filter_chip_$filter")
                            ) {
                                Text(
                                    text = filter,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    val filteredProjects = projects.filter {
                        val matchesSearch = it.name.contains(searchQueries, ignoreCase = true) ||
                                it.techStack.contains(searchQueries, ignoreCase = true) ||
                                it.description.contains(searchQueries, ignoreCase = true) ||
                                it.features.contains(searchQueries, ignoreCase = true)
                        
                        val matchesFilter = when (selectedFilter) {
                            "Needs Work" -> {
                                val projectContents = allGeneratedContents.filter { c -> c.projectId == it.id }
                                val score = viewModel.calculateProjectHealth(it, projectContents)
                                score < 50
                            }
                            "Docs Ready" -> it.publishStatus == "Docs Ready"
                            "Release Pack Ready" -> it.publishStatus == "Release Pack Ready"
                            "Published" -> it.publishStatus == "Published"
                            "High Quality" -> {
                                val projectContents = allGeneratedContents.filter { c -> c.projectId == it.id }
                                projectContents.any { c -> 
                                    com.example.data.service.DocumentationQualityChecker.check(c.content).score >= 80 
                                }
                            }
                            "Recently Updated" -> {
                                val activeTime = if (it.updatedAt > 0) it.updatedAt else it.createdAt
                                System.currentTimeMillis() - activeTime <= 24L * 60L * 60L * 1000L
                            }
                            else -> true
                        }
                        
                        matchesSearch && matchesFilter
                    }.let { list ->
                        if (selectedFilter == "Recently Updated") {
                            list.sortedByDescending { if (it.updatedAt > 0) it.updatedAt else it.createdAt }
                        } else {
                            list
                        }
                    }

                    if (filteredProjects.isEmpty()) {
                        EmptyStateView(
                            isSearch = searchQueries.isNotEmpty(),
                            onAddClick = onNavigateToAddProject,
                            onLoadDemoClick = {
                                viewModel.createDemoProject { newId ->
                                    onNavigateToProjectDetail(newId)
                                }
                            }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredProjects, key = { it.id }) { project ->
                                val projectContents = allGeneratedContents.filter { it.projectId == project.id }
                                val healthScore = viewModel.calculateProjectHealth(project, projectContents)
                                ProjectCard(
                                    project = project,
                                    healthScore = healthScore,
                                    onClick = { onNavigateToProjectDetail(project.id) },
                                    onEdit = { onNavigateToEditProject(project.id) },
                                    onDelete = { viewModel.deleteProject(project) {
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar("Project '${project.name}' successfully deleted.")
                                        }
                                    } },
                                    onGenerate = { onNavigateToGenerate(project.id) }
                                )
                            }
                        }
                    }
                }
                "Release Studio" -> {
                    val releasePacks = allGeneratedContents.filter { it.contentType == "RELEASE_PACK" }
                    val finalDocs = allGeneratedContents.filter { it.status == "Final" && it.contentType != "RELEASE_PACK" }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Central Compiled Releases",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = { showReleaseHelp = true },
                                modifier = Modifier.testTag("release_help_icon")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Help,
                                    contentDescription = "Help",
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        
                        if (showReleaseHelp) {
                            AlertDialog(
                                onDismissRequest = { showReleaseHelp = false },
                                title = { Text(stringResource(com.example.R.string.title_release_pack_studio_help), fontWeight = FontWeight.Bold) },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = stringResource(com.example.R.string.label_what_it_does),
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = stringResource(com.example.R.string.desc_release_pack_studio_what),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = stringResource(com.example.R.string.label_when_to_use_it),
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = stringResource(com.example.R.string.desc_release_pack_studio_when),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = stringResource(com.example.R.string.label_next_action),
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = stringResource(com.example.R.string.desc_release_pack_studio_next),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = { showReleaseHelp = false }) {
                                        Text(stringResource(com.example.R.string.btn_got_it))
                                    }
                                },
                                containerColor = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp)
                            )
                        }
                        
                        if (releasePacks.isEmpty() && finalDocs.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(com.example.R.string.msg_no_release_packs_or_docs),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (releasePacks.isNotEmpty()) {
                                    item {
                                        Text(stringResource(com.example.R.string.title_release_packs), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    items(releasePacks) { pack ->
                                        val proj = projects.find { it.id == pack.projectId }
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(pack.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                                    Text(stringResource(com.example.R.string.label_project_prefix, proj?.name ?: stringResource(com.example.R.string.status_draft)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                                                }
                                                IconButton(onClick = {
                                                    if (proj != null) {
                                                        viewModel.shareReleaseBundleZip(proj)
                                                        coroutineScope.launch {
                                                            snackbarHostState.showSnackbar(currentContext.getString(com.example.R.string.snackbar_sharing_zip))
                                                        }
                                                    }
                                                }) {
                                                    Icon(Icons.Default.Share, contentDescription = stringResource(com.example.R.string.desc_share_content), tint = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                        }
                                    }
                                }

                                if (finalDocs.isNotEmpty()) {
                                    item {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(stringResource(com.example.R.string.title_finalized_portfolio_docs), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    items(finalDocs) { doc ->
                                        val proj = projects.find { it.id == doc.projectId }
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(doc.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                                    Text(stringResource(com.example.R.string.label_project_prefix, proj?.name ?: stringResource(com.example.R.string.status_draft)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                                                }
                                                val q = com.example.data.service.DocumentationQualityChecker.check(doc.content)
                                                Badge(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                                                    Text(stringResource(com.example.R.string.label_quality_score, q.score), modifier = Modifier.padding(4.dp), color = MaterialTheme.colorScheme.onTertiaryContainer)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                 "Settings" -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // User Guide Hub & Guided Workflow Card
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToUserGuideHub() }
                                .testTag("user_guide_hub_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = "User Guide Hub",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "User Guide & Guided Workflow",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Access documentation, checklist tracking, and onboarding tutorial replays.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Showcase Mode Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stringResource(com.example.R.string.title_showcase_mode), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                        Text(stringResource(com.example.R.string.desc_showcase_mode), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                                    }
                                    Switch(
                                        checked = isShowcaseMode,
                                        onCheckedChange = {
                                            viewModel.setShowcaseMode(it)
                                            coroutineScope.launch {
                                                val status = if (it) currentContext.getString(com.example.R.string.status_enabled) else currentContext.getString(com.example.R.string.status_disabled)
                                                snackbarHostState.showSnackbar(currentContext.getString(com.example.R.string.snackbar_showcase_mode, status))
                                            }
                                        },
                                        modifier = Modifier.testTag("showcase_mode_switch")
                                    )
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stringResource(com.example.R.string.title_demo_walkthrough_mode), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                        Text(stringResource(com.example.R.string.desc_demo_walkthrough_mode), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                                    }
                                    val isDemoWalkthrough by viewModel.isDemoWalkthrough.collectAsStateWithLifecycle()
                                    Switch(
                                        checked = isDemoWalkthrough,
                                        onCheckedChange = {
                                            viewModel.setDemoWalkthroughEnabled(it)
                                            coroutineScope.launch {
                                                val status = if (it) currentContext.getString(com.example.R.string.status_enabled) else currentContext.getString(com.example.R.string.status_disabled)
                                                snackbarHostState.showSnackbar(currentContext.getString(com.example.R.string.snackbar_demo_walkthrough, status))
                                            }
                                        },
                                        modifier = Modifier.testTag("demo_walkthrough_switch")
                                    )
                                }
                            }
                        }

                        // Gemini Config Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(stringResource(com.example.R.string.title_gemini_api_connection), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(stringResource(com.example.R.string.label_api_key_configured_status), fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyMedium)
                                    val stateColor = if (isShowcaseMode) MaterialTheme.colorScheme.primary else if (isApiKeyConfigured) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                                    val stateText = if (isShowcaseMode) stringResource(com.example.R.string.status_showcase_connected) else if (isApiKeyConfigured) stringResource(com.example.R.string.status_connected) else stringResource(com.example.R.string.status_offline_mock)
                                    
                                    Badge(containerColor = stateColor.copy(alpha = 0.2f)) {
                                        Text(stateText, color = stateColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), fontWeight = FontWeight.Bold)
                                    }
                                }
                                
                                if (!isShowcaseMode) {
                                    Text(
                                        text = stringResource(R.string.gemini_connection_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        // Local Room Storage Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(stringResource(com.example.R.string.title_offline_room_engine), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(
                                    text = stringResource(com.example.R.string.desc_offline_room_engine),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                
                                var showClearDialog by remember { mutableStateOf(false) }
                                Button(
                                    onClick = { showClearDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text(stringResource(com.example.R.string.btn_reset_local_database), fontWeight = FontWeight.Bold)
                                }
                                
                                if (showClearDialog) {
                                    AlertDialog(
                                        onDismissRequest = { showClearDialog = false },
                                        title = { Text(stringResource(com.example.R.string.title_reset_database_dialog)) },
                                        text = { Text(stringResource(com.example.R.string.msg_reset_database_confirm)) },
                                        confirmButton = {
                                            TextButton(
                                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                                onClick = {
                                                    showClearDialog = false
                                                    coroutineScope.launch {
                                                        projects.forEach { viewModel.deleteProject(it) {} }
                                                        snackbarHostState.showSnackbar(currentContext.getString(com.example.R.string.snackbar_db_cleared))
                                                    }
                                                }
                                            ) {
                                                Text(stringResource(com.example.R.string.btn_reset_local_database))
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = { showClearDialog = false }) { Text(stringResource(com.example.R.string.btn_cancel)) }
                                        }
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

@Composable
fun ProjectCard(
    project: ProjectEntity,
    healthScore: Int,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onGenerate: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_card_${project.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Merged semantics column for non-interactive details
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Project: ${project.name}. Version: ${project.version.ifBlank { "1.0.0" }}. Health score: $healthScore percent. Status: ${project.status}. Publish Status: ${project.publishStatus}. ${project.description}"
                    }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Version ${project.version.ifBlank { "1.0.0" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                            )
                            Text(
                                text = "Health: $healthScore%",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    healthScore >= 80 -> Color(0xFF81C784)
                                    healthScore >= 50 -> Color(0xFFFFB74D)
                                    else -> Color(0xFFE57373)
                                }
                            )
                        }
                    }
                    
                    // Status Badges (Dev Status & Publish Status)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val statusColors = getStatusColors(project.status)
                        val badgeBg = statusColors.first
                        val badgeColor = statusColors.second
                        val badgeBorder = statusColors.third
                        val borderStroke = if (badgeBorder != Color.Transparent) BorderStroke(1.dp, badgeBorder) else null
                        
                        Card(
                            colors = CardDefaults.cardColors(containerColor = badgeBg),
                            shape = RoundedCornerShape(8.dp),
                            border = borderStroke,
                            modifier = Modifier.testTag("status_badge_${project.status}")
                        ) {
                            Text(
                                text = project.status,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        val pubColors = getPublishStatusColors(project.publishStatus)
                        val pubBg = pubColors.first
                        val pubTextCol = pubColors.second
                        val pubBorderCol = pubColors.third
                        val pubBorderStroke = if (pubBorderCol != Color.Transparent) BorderStroke(1.dp, pubBorderCol) else null

                        Card(
                            colors = CardDefaults.cardColors(containerColor = pubBg),
                            shape = RoundedCornerShape(8.dp),
                            border = pubBorderStroke,
                            modifier = Modifier.testTag("publish_status_badge_${project.publishStatus}")
                        ) {
                            Text(
                                text = project.publishStatus,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = pubTextCol,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = project.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Tech stack tags
                if (project.techStack.isNotBlank()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        project.techStack.split(",").take(4).forEach { tech ->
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

                Spacer(modifier = Modifier.height(16.dp))

                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Saved: ${formatEpoch(project.updatedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.weight(1f)) // pushes the action buttons to the right

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_project_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit Project",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = onGenerate,
                        modifier = Modifier.testTag("generate_project_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Generate",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    var showDeleteDialog by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.testTag("delete_project_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete Project",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    if (showDeleteDialog) {
                        AlertDialog(
                            onDismissRequest = { showDeleteDialog = false },
                            title = { Text(stringResource(com.example.R.string.title_delete_project_dialog)) },
                            text = { Text(stringResource(com.example.R.string.msg_delete_project_confirm, project.name)) },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        showDeleteDialog = false
                                        onDelete()
                                    },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text(stringResource(com.example.R.string.btn_delete))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showDeleteDialog = false }) {
                                    Text(stringResource(com.example.R.string.btn_cancel))
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateView(
    isSearch: Boolean,
    onAddClick: () -> Unit,
    onLoadDemoClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isSearch) {
            Icon(
                imageVector = Icons.Default.SearchOff,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = MaterialTheme.colorScheme.surfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No results found",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Try refining your search terms.",
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            // Custom beautiful vector graphic of a forge anvil glow!
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.05f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                val primaryColor = MaterialTheme.colorScheme.primary
                val accentColor = MaterialTheme.colorScheme.tertiary
                
                Canvas(modifier = Modifier.size(100.dp)) {
                    val width = size.width
                    val height = size.height
                    
                    // Draw a glowing forge fire aura (circular gradient)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.4f), Color.Transparent),
                            center = center,
                            radius = width / 1.8f
                        )
                    )
                    
                    // Draw the anvil outline path
                    val path = Path().apply {
                        // Top flat horn
                        moveTo(width * 0.15f, height * 0.4f)
                        lineTo(width * 0.85f, height * 0.4f)
                        // Curving horn tip
                        quadraticTo(width * 1.0f, height * 0.4f, width * 0.85f, height * 0.5f)
                        // Body narrow
                        lineTo(width * 0.65f, height * 0.6f)
                        // Base flair
                        lineTo(width * 0.8f, height * 0.8f)
                        lineTo(width * 0.2f, height * 0.8f)
                        // Narrow left base
                        lineTo(width * 0.35f, height * 0.6f)
                        lineTo(width * 0.15f, height * 0.4f)
                        close()
                    }
                    
                    drawPath(
                        path = path,
                        color = primaryColor,
                        style = Stroke(width = 3.dp.toPx())
                    )
                    
                    // Draw sparkling sparks
                    drawCircle(
                        color = accentColor,
                        radius = 4.dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(width * 0.4f, height * 0.3f)
                    )
                    drawCircle(
                        color = primaryColor,
                        radius = 3.dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(width * 0.65f, height * 0.25f)
                    )
                    drawCircle(
                        color = accentColor,
                        radius = 2.dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(width * 0.25f, height * 0.5f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "No projects yet",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Create your first portfolio project to start building your showcase.",
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onAddClick,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(com.example.R.string.btn_forge_project), fontWeight = FontWeight.Bold)
                }
                
                OutlinedButton(
                    onClick = onLoadDemoClick,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("load_demo_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(com.example.R.string.btn_load_demo), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement
    ) {
        content()
    }
}

fun formatEpoch(epoch: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    return sdf.format(Date(epoch))
}

@Composable
fun MetricItem(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}
