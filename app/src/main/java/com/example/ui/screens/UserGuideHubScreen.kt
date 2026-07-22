package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.viewmodel.ProjectViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserGuideHubScreen(
    viewModel: ProjectViewModel,
    onNavigateBack: () -> Unit
) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val allGeneratedContents by viewModel.allGeneratedContents.collectAsStateWithLifecycle()
    val lastBackupTime by viewModel.lastBackupTime.collectAsStateWithLifecycle()
    val lastBackupType by viewModel.lastBackupType.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()

    val scrollState = rememberScrollState()

    // Determine state for the lightweight Guided Workflow Checklist
    val hasCreatedProject = projects.isNotEmpty()
    val hasProjectDetails = projects.any { it.description.isNotBlank() && it.problemSolved.isNotBlank() }
    val hasGeneratedReadme = allGeneratedContents.any { it.contentType == "GITHUB_README" }
    val hasEditedMarkdown = allGeneratedContents.isNotEmpty()
    val hasFinalDocuments = allGeneratedContents.any { it.status == "Final" }
    val hasGeneratedChangelog = allGeneratedContents.any { it.contentType == "CHANGELOG" }
    val hasBuiltReleasePack = allGeneratedContents.any { it.contentType == "RELEASE_PACK" }
    val hasExportedZip = allGeneratedContents.any { it.contentType == "ZIP_EXPORT" || it.title.contains("ZIP", ignoreCase = true) } || hasBuiltReleasePack // zip exports or release packs
    val hasEncryptedBackup = lastBackupTime > 0 && lastBackupType == "Encrypted"

    val resolvedLang = when (appLanguage) {
        "zh" -> "zh"
        "ms" -> "ms"
        "en" -> "en"
        else -> {
            val defaultLang = java.util.Locale.getDefault().language
            if (defaultLang == "zh" || defaultLang == "ms") defaultLang else "en"
        }
    }

    val titleText = stringResource(com.example.R.string.guide_hub_welcome_title)
    val subtitleText = stringResource(com.example.R.string.guide_hub_welcome_desc)
    val guideTitleText = stringResource(com.example.R.string.guide_hub_title_text)
    val checklistTitle = stringResource(com.example.R.string.guide_hub_checklist_title)
    val checklistSubtitle = stringResource(com.example.R.string.guide_hub_checklist_desc)
    val docGuidesTitle = stringResource(com.example.R.string.guide_hub_feature_guides_title)
    val replayTutorialTitle = stringResource(com.example.R.string.guide_hub_replay_tutorial_title)
    val replayTutorialSubtitle = stringResource(com.example.R.string.guide_hub_replay_tutorial_desc)

    val checklistItems = listOf(
        stringResource(com.example.R.string.guide_checklist_create_project) to hasCreatedProject,
        stringResource(com.example.R.string.guide_checklist_add_details) to hasProjectDetails,
        stringResource(com.example.R.string.guide_checklist_generate_readme) to hasGeneratedReadme,
        stringResource(com.example.R.string.guide_checklist_edit_markdown) to hasEditedMarkdown,
        stringResource(com.example.R.string.guide_checklist_mark_final) to hasFinalDocuments,
        stringResource(com.example.R.string.guide_checklist_generate_changelog) to hasGeneratedChangelog,
        stringResource(com.example.R.string.guide_checklist_build_release) to hasBuiltReleasePack,
        stringResource(com.example.R.string.guide_checklist_export_zip) to hasExportedZip,
        stringResource(com.example.R.string.guide_checklist_encrypted_backup) to hasEncryptedBackup
    )

    data class GuideInfoRes(
        val titleRes: Int,
        val icon: ImageVector,
        val explanationRes: Int,
        val stepsRes: List<Int>
    )

    val guideCardsRes = listOf(
        GuideInfoRes(
            titleRes = com.example.R.string.guide_card_1_title,
            icon = Icons.Default.PlayArrow,
            explanationRes = com.example.R.string.guide_card_1_exp,
            stepsRes = listOf(
                com.example.R.string.guide_card_1_step_1,
                com.example.R.string.guide_card_1_step_2,
                com.example.R.string.guide_card_1_step_3
            )
        ),
        GuideInfoRes(
            titleRes = com.example.R.string.guide_card_2_title,
            icon = Icons.Default.Add,
            explanationRes = com.example.R.string.guide_card_2_exp,
            stepsRes = listOf(
                com.example.R.string.guide_card_2_step_1,
                com.example.R.string.guide_card_2_step_2,
                com.example.R.string.guide_card_2_step_3
            )
        ),
        GuideInfoRes(
            titleRes = com.example.R.string.guide_card_3_title,
            icon = Icons.Default.AutoAwesome,
            explanationRes = com.example.R.string.guide_card_3_exp,
            stepsRes = listOf(
                com.example.R.string.guide_card_3_step_1,
                com.example.R.string.guide_card_3_step_2,
                com.example.R.string.guide_card_3_step_3
            )
        ),
        GuideInfoRes(
            titleRes = com.example.R.string.guide_card_4_title,
            icon = Icons.Default.Dashboard,
            explanationRes = com.example.R.string.guide_card_4_exp,
            stepsRes = listOf(
                com.example.R.string.guide_card_4_step_1,
                com.example.R.string.guide_card_4_step_2,
                com.example.R.string.guide_card_4_step_3
            )
        ),
        GuideInfoRes(
            titleRes = com.example.R.string.guide_card_5_title,
            icon = Icons.Default.Edit,
            explanationRes = com.example.R.string.guide_card_5_exp,
            stepsRes = listOf(
                com.example.R.string.guide_card_5_step_1,
                com.example.R.string.guide_card_5_step_2,
                com.example.R.string.guide_card_5_step_3
            )
        ),
        GuideInfoRes(
            titleRes = com.example.R.string.guide_card_6_title,
            icon = Icons.Default.Spellcheck,
            explanationRes = com.example.R.string.guide_card_6_exp,
            stepsRes = listOf(
                com.example.R.string.guide_card_6_step_1,
                com.example.R.string.guide_card_6_step_2,
                com.example.R.string.guide_card_6_step_3
            )
        ),
        GuideInfoRes(
            titleRes = com.example.R.string.guide_card_7_title,
            icon = Icons.Default.DoneAll,
            explanationRes = com.example.R.string.guide_card_7_exp,
            stepsRes = listOf(
                com.example.R.string.guide_card_7_step_1,
                com.example.R.string.guide_card_7_step_2,
                com.example.R.string.guide_card_7_step_3
            )
        ),
        GuideInfoRes(
            titleRes = com.example.R.string.guide_card_8_title,
            icon = Icons.Default.Compare,
            explanationRes = com.example.R.string.guide_card_8_exp,
            stepsRes = listOf(
                com.example.R.string.guide_card_8_step_1,
                com.example.R.string.guide_card_8_step_2,
                com.example.R.string.guide_card_8_step_3
            )
        ),
        GuideInfoRes(
            titleRes = com.example.R.string.guide_card_9_title,
            icon = Icons.Default.FolderZip,
            explanationRes = com.example.R.string.guide_card_9_exp,
            stepsRes = listOf(
                com.example.R.string.guide_card_9_step_1,
                com.example.R.string.guide_card_9_step_2,
                com.example.R.string.guide_card_9_step_3
            )
        ),
        GuideInfoRes(
            titleRes = com.example.R.string.guide_card_10_title,
            icon = Icons.Default.Share,
            explanationRes = com.example.R.string.guide_card_10_exp,
            stepsRes = listOf(
                com.example.R.string.guide_card_10_step_1,
                com.example.R.string.guide_card_10_step_2,
                com.example.R.string.guide_card_10_step_3
            )
        ),
        GuideInfoRes(
            titleRes = com.example.R.string.guide_card_11_title,
            icon = Icons.Default.Backup,
            explanationRes = com.example.R.string.guide_card_11_exp,
            stepsRes = listOf(
                com.example.R.string.guide_card_11_step_1,
                com.example.R.string.guide_card_11_step_2,
                com.example.R.string.guide_card_11_step_3
            )
        ),
        GuideInfoRes(
            titleRes = com.example.R.string.guide_card_12_title,
            icon = Icons.Default.Lock,
            explanationRes = com.example.R.string.guide_card_12_exp,
            stepsRes = listOf(
                com.example.R.string.guide_card_12_step_1,
                com.example.R.string.guide_card_12_step_2,
                com.example.R.string.guide_card_12_step_3
            )
        )
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(guideTitleText, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("guide_back_button")
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            // Title Header
            Column {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // SECTION 1: Guided Workflow Checklist
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = checklistTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = checklistSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                    checklistItems.forEach { (text, isChecked) ->
                        ChecklistItem(text = text, isChecked = isChecked)
                    }
                }
            }

            // SECTION 2: Interactive Guide Hub Card List
            Text(
                text = docGuidesTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 8.dp)
            )

            guideCardsRes.forEach { card ->
                GuideCard(
                    title = stringResource(card.titleRes),
                    icon = card.icon,
                    explanation = stringResource(card.explanationRes),
                    steps = card.stepsRes.map { stringResource(it) },
                    resolvedLang = resolvedLang
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // SECTION 3: Replay Tutorial Trigger
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                ),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .clickable { viewModel.setCompletedOnboarding(false) }
                        .padding(16.dp)
                        .testTag("replay_tutorial_card"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Replay Tutorial",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = replayTutorialTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = replayTutorialSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun ChecklistItem(
    text: String,
    isChecked: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (isChecked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = if (isChecked) "Completed" else "Incomplete",
            tint = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isChecked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
fun GuideCard(
    title: String,
    icon: ImageVector,
    explanation: String,
    steps: List<String>,
    resolvedLang: String
) {
    var isExpanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded }
            .testTag("guide_card_${title.replace(" ", "_").lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.outline
                )
            }

            Text(
                text = explanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                    Text(
                        text = when (resolvedLang) {
                            "zh" -> "实用步骤："
                            "ms" -> "Langkah-langkah Praktikal:"
                            else -> "Practical Steps:"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    steps.forEachIndexed { index, step ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            Text(
                                text = "${index + 1}.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
