package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.viewmodel.ProjectViewModel
import com.example.ui.theme.getStatusColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProjectScreen(
    viewModel: ProjectViewModel,
    projectId: Int, // 0 if new
    onNavigateBack: () -> Unit,
    onSaveSuccess: () -> Unit
) {
    val projectState by viewModel.currentProject.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    // Form states
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var problemSolved by remember { mutableStateOf("") }
    var features by remember { mutableStateOf("") }
    var techStack by remember { mutableStateOf("") }
    var challenges by remember { mutableStateOf("") }
    var fixes by remember { mutableStateOf("") }
    var testNotes by remember { mutableStateOf("") }
    var version by remember { mutableStateOf("1.0.0") }
    var portfolioNotes by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Draft") }

    var nameError by remember { mutableStateOf(false) }
    var descriptionError by remember { mutableStateOf(false) }

    // Load project if editing
    LaunchedEffect(projectId) {
        if (projectId != 0) {
            viewModel.selectProject(projectId)
        } else {
            viewModel.clearCurrentProject()
        }
    }

    // Populate form states when project loads
    LaunchedEffect(projectState) {
        val proj = projectState
        if (projectId != 0 && proj != null && proj.id == projectId) {
            name = proj.name
            description = proj.description
            problemSolved = proj.problemSolved
            features = proj.features
            techStack = proj.techStack
            challenges = proj.challenges
            fixes = proj.fixes
            testNotes = proj.testNotes
            version = proj.version
            portfolioNotes = proj.portfolioNotes
            status = proj.status
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (projectId == 0) "Forge New Project" else "Edit Project Details",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            nameError = name.isBlank()
                            descriptionError = description.isBlank()

                            if (!nameError && !descriptionError) {
                                viewModel.saveProject(
                                    id = projectId,
                                    name = name,
                                    description = description,
                                    problemSolved = problemSolved,
                                    features = features,
                                    techStack = techStack,
                                    challenges = challenges,
                                    fixes = fixes,
                                    testNotes = testNotes,
                                    version = version,
                                    portfolioNotes = portfolioNotes,
                                    status = status,
                                    onSuccess = { _ ->
                                        onSaveSuccess()
                                    }
                                )
                            }
                        },
                        modifier = Modifier.testTag("save_project_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Done,
                            contentDescription = "Save Project",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // General Info Section
            SectionHeader(title = "1. General Project Details")
            
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = it.isBlank()
                },
                label = { Text("Project Name *") },
                placeholder = { Text("e.g. ProjectForge AI") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("project_name_input"),
                isError = nameError,
                supportingText = {
                    if (nameError) Text("Project name is required", color = MaterialTheme.colorScheme.error)
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = description,
                onValueChange = {
                    description = it
                    descriptionError = it.isBlank()
                },
                label = { Text("Short Description *") },
                placeholder = { Text("Briefly explain what this project does...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .testTag("project_desc_input"),
                isError = descriptionError,
                supportingText = {
                    if (descriptionError) Text("Short description is required", color = MaterialTheme.colorScheme.error)
                },
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = version,
                onValueChange = { version = it },
                label = { Text("Release Version") },
                placeholder = { Text("e.g. 1.0.0") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Text(
                text = "Project Status *",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val statuses = listOf("Draft", "In Progress", "Completed", "Showcase Ready")
                statuses.forEach { opt ->
                    val isSelected = status == opt
                    val colors = getStatusColors(opt)
                    val bg = if (isSelected) colors.first else MaterialTheme.colorScheme.surface
                    val textCol = if (isSelected) colors.second else MaterialTheme.colorScheme.primary
                    val borderCol = if (isSelected) {
                        if (colors.third == androidx.compose.ui.graphics.Color.Transparent) colors.second.copy(alpha = 0.5f) else colors.third
                    } else {
                        MaterialTheme.colorScheme.outline
                    }
                    
                    Surface(
                        onClick = { status = opt },
                        shape = RoundedCornerShape(12.dp),
                        color = bg,
                        contentColor = textCol,
                        border = BorderStroke(1.dp, borderCol),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("status_option_$opt")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(
                                text = opt,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            // Technical Specifications Section
            SectionHeader(title = "2. Technical Specifications")

            OutlinedTextField(
                value = techStack,
                onValueChange = { techStack = it },
                label = { Text("Tech Stack (comma-separated)") },
                placeholder = { Text("e.g. Kotlin, Jetpack Compose, Room DB, Retrofit") },
                modifier = Modifier.fillMaxWidth(),
                supportingText = { Text("Separate tech nodes with commas") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = problemSolved,
                onValueChange = { problemSolved = it },
                label = { Text("Problem Solved") },
                placeholder = { Text("What engineering or business problem does this solve?") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = features,
                onValueChange = { features = it },
                label = { Text("Main Features (comma-separated)") },
                placeholder = { Text("e.g. Offline support, Room persistence, Dynamic theme") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                shape = RoundedCornerShape(12.dp)
            )

            // Showcase / Challenge Section
            SectionHeader(title = "3. Portfolio Showcase Details")

            OutlinedTextField(
                value = challenges,
                onValueChange = { challenges = it },
                label = { Text("Development Challenges") },
                placeholder = { Text("What obstacles or difficult bugs did you face?") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = fixes,
                onValueChange = { fixes = it },
                label = { Text("Fixes & Engineering Solutions") },
                placeholder = { Text("How did you solve those obstacles?") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = testNotes,
                onValueChange = { testNotes = it },
                label = { Text("Test Results & QA Notes") },
                placeholder = { Text("e.g. Tested locally, unit tests passing, UI behaves smoothly") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = portfolioNotes,
                onValueChange = { portfolioNotes = it },
                label = { Text("General Portfolio Notes") },
                placeholder = { Text("e.g. Built as a showcase for Google Play, highlights architecture") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    nameError = name.isBlank()
                    descriptionError = description.isBlank()

                    if (!nameError && !descriptionError) {
                        viewModel.saveProject(
                            id = projectId,
                            name = name,
                            description = description,
                            problemSolved = problemSolved,
                            features = features,
                            techStack = techStack,
                            challenges = challenges,
                            fixes = fixes,
                            testNotes = testNotes,
                            version = version,
                            portfolioNotes = portfolioNotes,
                            status = status,
                            onSuccess = { _ ->
                                onSaveSuccess()
                            }
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_project_button_bottom"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Done, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Forge and Save Project", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}
