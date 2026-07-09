package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.service.GeneratedContentType
import com.example.ui.viewmodel.GenerationState
import com.example.ui.viewmodel.ProjectViewModel
import com.example.ui.theme.getStatusColors

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun GenerateContentScreen(
    viewModel: ProjectViewModel,
    projectId: Int,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val projectState by viewModel.currentProject.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val isApiKeyConfigured by viewModel.isApiKeyConfigured.collectAsStateWithLifecycle()
    
    val selectedTemplate by viewModel.selectedTemplate.collectAsStateWithLifecycle()
    val selectedTone by viewModel.selectedTone.collectAsStateWithLifecycle()
    val selectedSections by viewModel.selectedSections.collectAsStateWithLifecycle()
    
    var selectedType by remember { mutableStateOf(GeneratedContentType.GITHUB_README) }
    var optionsExpanded by remember { mutableStateOf(false) }
    var showPromptPreviewDialog by remember { mutableStateOf(false) }
    val resultScrollState = rememberScrollState()

    LaunchedEffect(projectId) {
        viewModel.selectProject(projectId)
        viewModel.clearGenerationState()
    }

    val project = projectState

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "AI Content Generator",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Project Header Card
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1.5f)) {
                            Text(
                                text = "Active Forge Target",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Text(
                                    text = project.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                
                                // Project Status Badge
                                val statusColors = getStatusColors(project.status)
                                val badgeBg = statusColors.first
                                val badgeColor = statusColors.second
                                val badgeBorder = statusColors.third
                                val borderStroke = if (badgeBorder != Color.Transparent) BorderStroke(1.dp, badgeBorder) else null
                                
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = badgeBg),
                                    shape = RoundedCornerShape(8.dp),
                                    border = borderStroke
                                ) {
                                    Text(
                                        text = project.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        
                        // Mode Badge
                        val badgeColor = if (isApiKeyConfigured) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                        val badgeText = if (isApiKeyConfigured) "Live Gemini" else "Offline Mode"
                        Card(
                            colors = CardDefaults.cardColors(containerColor = badgeColor.copy(alpha = 0.15f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor
                                )
                            }
                        }
                    }
                }

                // Selector Scroll Row
                Text(
                    text = "SELECT ASSET TYPE TO FORGE:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Grid of content types (6 options)
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val types = GeneratedContentType.values()
                    // Draw in 3 rows of 2 columns
                    for (i in types.indices step 2) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val type1 = types[i]
                            val type2 = if (i + 1 < types.size) types[i + 1] else null
                            
                            // Button 1
                            val isSelected1 = selectedType == type1
                            val borderCol1 = if (isSelected1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            Card(
                                onClick = { selectedType = type1 },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("type_card_${type1.name}"),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected1) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(1.dp, borderCol1),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = type1.displayName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            
                            // Button 2
                            if (type2 != null) {
                                val isSelected2 = selectedType == type2
                                val borderCol2 = if (isSelected2) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                Card(
                                    onClick = { selectedType = type2 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("type_card_${type2.name}"),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected2) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
                                    ),
                                    border = BorderStroke(1.dp, borderCol2),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = type2.displayName,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected2) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Template Studio & Options Card
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { optionsExpanded = !optionsExpanded }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Template Studio & Tone",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Text(
                                text = if (optionsExpanded) "Hide Options ▲" else "Customize Options ▼",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("toggle_options_button")
                            )
                        }

                        if (optionsExpanded) {
                            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), modifier = Modifier.padding(vertical = 4.dp))
                            
                            // 1. Template selection
                            Text(
                                text = "Select Template Structure:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val templates = listOf("GitHub Standard", "Portfolio Case Study", "Recruiter Friendly", "Technical Deep Dive", "Startup Pitch")
                            androidx.compose.foundation.lazy.LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                items(templates.size) { index ->
                                    val template = templates[index]
                                    val isSelected = selectedTemplate == template
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { viewModel.updateTemplate(template) },
                                        label = { Text(template, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("chip_template_${template.replace(" ", "_")}")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // 2. Tone selection
                            Text(
                                text = "Select Writing Tone:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val tones = listOf("Professional", "Concise", "Technical", "Beginner Friendly", "Product-focused")
                            androidx.compose.foundation.lazy.LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                items(tones.size) { index ->
                                    val tone = tones[index]
                                    val isSelected = selectedTone == tone
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { viewModel.updateTone(tone) },
                                        label = { Text(tone, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("chip_tone_${tone.replace(" ", "_")}")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // 3. Section Toggles
                            Text(
                                text = "Choose Sections to Include:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val sections = listOf("Overview", "Problem", "Solution", "Features", "Tech Stack", "Architecture", "Challenges", "Fixes", "Testing Notes", "Version", "Portfolio Notes")
                            androidx.compose.foundation.layout.FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                sections.forEach { section ->
                                    val isSelected = selectedSections.contains(section)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { viewModel.toggleSection(section) },
                                        label = { Text(section, style = MaterialTheme.typography.labelSmall) },
                                        leadingIcon = if (isSelected) {
                                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(12.dp)) }
                                        } else null,
                                        modifier = Modifier.testTag("chip_section_${section.replace(" ", "_")}")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = { showPromptPreviewDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp)
                                    .testTag("button_preview_prompt"),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Preview AI Prompt", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Generate Button
                Button(
                    onClick = { viewModel.generateAiContent(selectedType, project) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("generate_submit_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    enabled = generationState !is GenerationState.Loading
                ) {
                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate Content", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                Divider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))

                // Result Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    when (val state = generationState) {
                        is GenerationState.Idle -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.surfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Ready to Forge",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Select a type and press 'Generate Content' to build portfolio-ready showcase documentation.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                            }
                        }

                        is GenerationState.Loading -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Generating ${selectedType.displayName}...",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Assembling project details, technical specifications, and formatting...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }

                        is GenerationState.Success -> {
                            var draftContent by remember(state.content) { mutableStateOf(state.content) }
                            var isPreviewMode by remember { mutableStateOf(false) }

                            Column(
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = state.contentType.displayName,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val tempEntity = remember(draftContent) {
                                            com.example.data.model.GeneratedContentEntity(
                                                projectId = projectId,
                                                contentType = state.contentType.name,
                                                title = state.contentType.displayName,
                                                content = draftContent,
                                                createdAt = System.currentTimeMillis()
                                            )
                                        }

                                        // Copy Action
                                        IconButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                val clip = ClipData.newPlainText("ProjectForge Output", draftContent)
                                                clipboard.setPrimaryClip(clip)
                                                Toast.makeText(context, "Copied as Markdown!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.testTag("action_copy")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Copy as Markdown",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        
                                        // Save Action
                                        var hasSaved by remember(draftContent) { mutableStateOf(false) }
                                        IconButton(
                                            onClick = {
                                                viewModel.saveGeneratedContent(
                                                    projectId = projectId,
                                                    contentType = state.contentType,
                                                    title = state.contentType.displayName,
                                                    content = draftContent
                                                )
                                                hasSaved = true
                                                Toast.makeText(context, "Saved to local history!", Toast.LENGTH_SHORT).show()
                                            },
                                            enabled = !hasSaved,
                                            modifier = Modifier.testTag("action_save")
                                        ) {
                                            Icon(
                                                imageVector = if (hasSaved) Icons.Default.Check else Icons.Default.Save,
                                                contentDescription = "Save to History",
                                                tint = if (hasSaved) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        // Export Action
                                        IconButton(
                                            onClick = {
                                                val file = viewModel.exportGeneratedContent(project.name, tempEntity)
                                                if (file != null) {
                                                    Toast.makeText(context, "Exported: ${file.name}", Toast.LENGTH_LONG).show()
                                                } else {
                                                    Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.testTag("action_export")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Download,
                                                contentDescription = "Export as Markdown File",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        // Share Action
                                        IconButton(
                                            onClick = {
                                                viewModel.shareGeneratedContent(project.name, tempEntity)
                                            },
                                            modifier = Modifier.testTag("action_share")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Share,
                                                contentDescription = "Share Content",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        
                                        // Regenerate Action
                                        IconButton(
                                            onClick = {
                                                viewModel.generateAiContent(selectedType, project)
                                            },
                                            modifier = Modifier.testTag("action_regenerate")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = "Regenerate Content",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }

                                // Mode Tabs
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = { isPreviewMode = false },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = if (!isPreviewMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = if (!isPreviewMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f).height(36.dp).testTag("tab_raw_markdown")
                                    ) {
                                        Text("Raw Markdown", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    
                                    FilledTonalButton(
                                        onClick = { isPreviewMode = true },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = if (isPreviewMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = if (isPreviewMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f).height(36.dp).testTag("tab_preview")
                                    ) {
                                        Text("Preview", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                // Quality Checker Card
                                val qualityResult = remember(draftContent) {
                                    com.example.data.service.DocumentationQualityChecker.check(draftContent)
                                }
                                
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "📊 Documentation Quality: ${qualityResult.score}%",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            
                                            val badgeColor = when {
                                                qualityResult.score >= 80 -> MaterialTheme.colorScheme.tertiary
                                                qualityResult.score >= 50 -> MaterialTheme.colorScheme.secondary
                                                else -> MaterialTheme.colorScheme.error
                                            }
                                            Text(
                                                text = when {
                                                    qualityResult.score >= 80 -> "Excellent"
                                                    qualityResult.score >= 50 -> "Needs Polish"
                                                    else -> "Incomplete"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeColor,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(badgeColor.copy(alpha = 0.1f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        
                                        if (qualityResult.suggestions.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Suggestions to improve:",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            qualityResult.suggestions.take(2).forEach { suggestion ->
                                                Text(
                                                    text = "• $suggestion",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                
                                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 4.dp))
                                
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                ) {
                                    if (!isPreviewMode) {
                                        OutlinedTextField(
                                            value = draftContent,
                                            onValueChange = { draftContent = it },
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .testTag("draft_raw_input"),
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = FontFamily.Monospace,
                                                lineHeight = 18.sp
                                            ),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = Color.Transparent,
                                                unfocusedBorderColor = Color.Transparent,
                                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                            ),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .verticalScroll(resultScrollState)
                                                .testTag("draft_preview_container")
                                        ) {
                                            com.example.ui.components.MarkdownPreview(
                                                markdown = draftContent
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        is GenerationState.Error -> {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Generation Error",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = { viewModel.generateAiContent(selectedType, project) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)
                                ) {
                                    Text("Retry")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPromptPreviewDialog) {
        AlertDialog(
            onDismissRequest = { showPromptPreviewDialog = false },
            title = {
                Text(
                    text = "🔍 AI Prompt Preview",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 350.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "This is the exact structured prompt sent to Gemini based on your active selections:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = project?.let { viewModel.previewPrompt(it, selectedType) } ?: "",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 16.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showPromptPreviewDialog = false }
                ) {
                    Text("Dismiss")
                }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }
}
