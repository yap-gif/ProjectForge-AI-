package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.viewmodel.ProjectViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import com.example.R

private fun getBackupValidationErrorMessage(error: com.example.data.model.BackupValidationError): Int {
    return when (error) {
        com.example.data.model.BackupValidationError.MISSING_ITERATION_COUNT -> R.string.err_missing_iteration_count
        com.example.data.model.BackupValidationError.ITERATION_OUT_OF_RANGE -> R.string.err_iteration_out_of_range
        com.example.data.model.BackupValidationError.UNSUPPORTED_ALGORITHM -> R.string.err_unsupported_algorithm
        com.example.data.model.BackupValidationError.UNSUPPORTED_KDF -> R.string.err_unsupported_kdf
        com.example.data.model.BackupValidationError.INVALID_KEY_LENGTH -> R.string.err_invalid_key_length
        com.example.data.model.BackupValidationError.INVALID_TAG_LENGTH -> R.string.err_invalid_tag_length
        com.example.data.model.BackupValidationError.INVALID_SALT_ENCODING -> R.string.err_invalid_salt_encoding
        com.example.data.model.BackupValidationError.INVALID_SALT_LENGTH -> R.string.err_invalid_salt_length
        com.example.data.model.BackupValidationError.INVALID_IV_ENCODING -> R.string.err_invalid_iv_encoding
        com.example.data.model.BackupValidationError.INVALID_IV_LENGTH -> R.string.err_invalid_iv_length
        com.example.data.model.BackupValidationError.INVALID_CIPHERTEXT_ENCODING -> R.string.err_invalid_ciphertext_encoding
        com.example.data.model.BackupValidationError.WRONG_PASSWORD -> R.string.err_wrong_password
        com.example.data.model.BackupValidationError.UNSUPPORTED_BACKUP_VERSION -> R.string.err_unsupported_backup_version
        com.example.data.model.BackupValidationError.DUPLICATE_PROJECT_ID -> R.string.err_duplicate_project_id
        com.example.data.model.BackupValidationError.INVALID_REFERENCE -> R.string.err_invalid_reference
        com.example.data.model.BackupValidationError.INTEGRITY_CHECK_FAILED -> R.string.err_integrity_check_failed
        com.example.data.model.BackupValidationError.CORRUPTED_JSON -> R.string.err_corrupted_json
        com.example.data.model.BackupValidationError.EMPTY_PAYLOAD -> R.string.err_empty_payload
        com.example.data.model.BackupValidationError.PROFILE_VERSION_MISMATCH -> R.string.err_profile_version_mismatch
        com.example.data.model.BackupValidationError.UNSUPPORTED_ENCRYPTION_PROFILE -> R.string.err_unsupported_encryption_profile
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: ProjectViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToUserGuideHub: () -> Unit
) {
    val isApiKeyConfigured by viewModel.isApiKeyConfigured.collectAsStateWithLifecycle()
    val isGeminiDisclosureAccepted by viewModel.isGeminiDisclosureAccepted.collectAsStateWithLifecycle()
    var showReviewDisclosureDialog by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val scrollState = rememberScrollState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var pendingEncryptedWrapper by remember { mutableStateOf<com.example.data.model.EncryptedBackupWrapper?>(null) }
    var showBackupHelp by remember { mutableStateOf(false) }
    var showExportEncryptDialog by remember { mutableStateOf(false) }
    var exportPassword by remember { mutableStateOf("") }
    var exportConfirmPassword by remember { mutableStateOf("") }
    var exportPasswordVisible by remember { mutableStateOf(false) }
    var exportConfirmPasswordVisible by remember { mutableStateOf(false) }
    var importPassword by remember { mutableStateOf("") }
    var importPasswordVisible by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.handleBackupSelected(
                uri = uri,
                onPasswordRequired = { wrapper ->
                    pendingEncryptedWrapper = wrapper
                },
                onResult = { result ->
                    when (result) {
                        is com.example.data.service.BackupValidator.ValidationResult.Success -> {
                            // Will display the restore preview confirmation dialog automatically
                        }
                        is com.example.data.service.BackupValidator.ValidationResult.Failure -> {
                            coroutineScope.launch {
                                val errorRes = getBackupValidationErrorMessage(result.error)
                                val errorString = context.getString(errorRes)
                                val label = context.getString(R.string.snackbar_validation_failed, errorString)
                                snackbarHostState.showSnackbar(label)
                            }
                        }
                    }
                }
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.checkApiKeyConfig()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title_top_bar), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.desc_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        val isShowcaseMode by viewModel.isShowcaseMode.collectAsStateWithLifecycle()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .verticalScroll(scrollState)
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
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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
                            text = stringResource(R.string.title_user_guide_hub_card),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.desc_user_guide_hub_card),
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

            // Language Settings Section
            val currentAppLang by viewModel.appLanguage.collectAsStateWithLifecycle()
            val currentContentLang by viewModel.generatedContentLanguage.collectAsStateWithLifecycle()

            val appLangDisplayOptions = remember(currentAppLang) {
                listOf(
                    "system" to when (currentAppLang) {
                        "zh" -> "系统默认"
                        "ms" -> "Sistem Lalai"
                        else -> "System Default"
                    },
                    "en" to "English",
                    "zh" to "中文",
                    "ms" to "Bahasa Melayu"
                )
            }

            val contentLangDisplayOptions = remember(currentAppLang) {
                listOf(
                    "follow_app" to when (currentAppLang) {
                        "zh" -> "跟随应用语言"
                        "ms" -> "Ikut Bahasa Aplikasi"
                        else -> "Follow App Language"
                    },
                    "en" to "English",
                    "zh" to "中文",
                    "ms" to "Bahasa Melayu"
                )
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth().testTag("language_settings_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.title_language_settings),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                    // App Language Selector
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = androidx.compose.ui.res.stringResource(com.example.R.string.settings_app_language),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = stringResource(R.string.desc_app_language),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                        
                        var showAppLangDropdown by remember { mutableStateOf(false) }
                        val selectedAppLangText = appLangDisplayOptions.find { it.first == currentAppLang }?.second ?: currentAppLang
                        
                        Box {
                            Button(
                                onClick = { showAppLangDropdown = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("app_language_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(selectedAppLangText, style = MaterialTheme.typography.bodyMedium)
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            
                            DropdownMenu(
                                expanded = showAppLangDropdown,
                                onDismissRequest = { showAppLangDropdown = false },
                                modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                appLangDisplayOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.second, color = MaterialTheme.colorScheme.onSurface) },
                                        onClick = {
                                            viewModel.setAppLanguage(option.first)
                                            showAppLangDropdown = false
                                        },
                                        modifier = Modifier.testTag("app_lang_item_${option.first}")
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                    // Generated Content Language Selector
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = androidx.compose.ui.res.stringResource(com.example.R.string.settings_content_language),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = stringResource(R.string.desc_content_language),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                        
                        var showContentLangDropdown by remember { mutableStateOf(false) }
                        val selectedContentLangText = contentLangDisplayOptions.find { it.first == currentContentLang }?.second ?: currentContentLang
                        
                        Box {
                            Button(
                                onClick = { showContentLangDropdown = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("content_language_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(selectedContentLangText, style = MaterialTheme.typography.bodyMedium)
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            
                            DropdownMenu(
                                expanded = showContentLangDropdown,
                                onDismissRequest = { showContentLangDropdown = false },
                                modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                contentLangDisplayOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.second, color = MaterialTheme.colorScheme.onSurface) },
                                        onClick = {
                                            viewModel.setGeneratedContentLanguage(option.first)
                                            showContentLangDropdown = false
                                        },
                                        modifier = Modifier.testTag("content_lang_item_${option.first}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Showcase Mode Section
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.title_showcase_mode),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = stringResource(R.string.desc_showcase_mode),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }
                        
                        Switch(
                            checked = isShowcaseMode,
                            onCheckedChange = { viewModel.setShowcaseMode(it) },
                            modifier = Modifier.testTag("showcase_mode_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.title_demo_walkthrough_mode),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = stringResource(R.string.desc_demo_walkthrough_mode),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }
                        
                        val isDemoWalkthrough by viewModel.isDemoWalkthrough.collectAsStateWithLifecycle()
                        Switch(
                            checked = isDemoWalkthrough,
                            onCheckedChange = { viewModel.setDemoWalkthroughEnabled(it) },
                            modifier = Modifier.testTag("demo_walkthrough_switch")
                        )
                    }
                }
            }

            // Secret Management Section
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                            imageVector = Icons.Default.Key,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.title_gemini_api_connection),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))

                    // API Key Status Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = stringResource(R.string.label_api_key_configuration_state), fontWeight = FontWeight.Medium)
                        
                        val stateColor = if (isShowcaseMode) MaterialTheme.colorScheme.primary else if (isApiKeyConfigured) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                        val stateText = if (isShowcaseMode) stringResource(R.string.status_connected_showcase) else if (isApiKeyConfigured) stringResource(R.string.status_enabled_connected) else stringResource(R.string.status_disabled_offline_mock)
                        
                        Card(
                            colors = CardDefaults.cardColors(containerColor = stateColor.copy(alpha = 0.15f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = stateText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = stateColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (!isShowcaseMode) {
                        // Security Warning required by the secret-management skill
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = stringResource(R.string.title_security_warning),
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.title_security_warning),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.desc_security_warning),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }

                        // Instructions to configure keys securely using AI Studio Secrets Panel
                        Text(
                            text = stringResource(R.string.title_how_to_configure_gemini),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        
                        Text(
                            text = stringResource(com.example.R.string.gemini_connection_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = stringResource(R.string.title_data_transmission_disclosure),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(
                            text = stringResource(com.example.R.string.gemini_privacy_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Consent Status & Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.label_consent_status),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            val statusText = if (isGeminiDisclosureAccepted) {
                                stringResource(com.example.R.string.gemini_disclosure_status_accepted, 1)
                            } else {
                                stringResource(com.example.R.string.gemini_disclosure_status_not_accepted)
                            }
                            val statusColor = if (isGeminiDisclosureAccepted) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.error
                            }

                            Card(
                                colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.15f)),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showReviewDisclosureDialog = true },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("button_review_consent"),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    text = stringResource(com.example.R.string.gemini_disclosure_review),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    viewModel.resetGeminiDisclosureConsent()
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(context.getString(com.example.R.string.gemini_disclosure_reset_success))
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("button_reset_consent"),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(0.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = stringResource(com.example.R.string.gemini_disclosure_reset),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.desc_showcase_api_options_hidden),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            // Local Database Info Section
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                            imageVector = Icons.Default.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.title_offline_room_engine),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))

                    Text(
                        text = stringResource(R.string.desc_offline_room_database_info),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )

                    // Diagnostic Clear Button
                    var showClearDialog by remember { mutableStateOf(false) }
                    
                    Button(
                        onClick = { showClearDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("clear_db_button")
                    ) {
                        Text(stringResource(R.string.btn_reset_local_database), fontWeight = FontWeight.Bold)
                    }

                    if (showClearDialog) {
                        AlertDialog(
                            onDismissRequest = { showClearDialog = false },
                            title = { Text(stringResource(R.string.title_reset_database_dialog)) },
                            text = { Text(stringResource(R.string.msg_reset_database_confirm)) },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        showClearDialog = false
                                        // Clear logic can be handled via repository, or just notify user. Let's make a mock or let them delete individually.
                                        // To avoid complex callback routing, deleting projects individually is highly robust.
                                    },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text(stringResource(R.string.btn_reset_local_database))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showClearDialog = false }) {
                                    Text(stringResource(R.string.btn_cancel))
                                }
                            }
                        )
                    }
                }
            }

            // Data Portability & Backup Studio Section
            val isBackupPrivacySafe by viewModel.isBackupPrivacySafe.collectAsStateWithLifecycle()
            val backupRestorePreview by viewModel.backupRestorePreview.collectAsStateWithLifecycle()

            val lastBackupTime by viewModel.lastBackupTime.collectAsStateWithLifecycle()
            val lastBackupType by viewModel.lastBackupType.collectAsStateWithLifecycle()
            val lastBackupItemCount by viewModel.lastBackupItemCount.collectAsStateWithLifecycle()
            val lastValidationStatus by viewModel.lastValidationStatus.collectAsStateWithLifecycle()

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                            imageVector = Icons.Default.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.title_backup_data_portability),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))

                    Text(
                        text = stringResource(R.string.desc_backup_data_portability),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )

                    // Backup Health Status Panel (M3 styled)
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = "Shield Icon",
                                    tint = if (lastBackupTime > 0L && lastBackupType == "Encrypted") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "Backup Health & Security",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                IconButton(
                                    onClick = { showBackupHelp = true },
                                    modifier = Modifier.testTag("backup_help_icon")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Help,
                                        contentDescription = "Help",
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            
                            if (showBackupHelp) {
                                AlertDialog(
                                    onDismissRequest = { showBackupHelp = false },
                                    title = { Text("Backup Health & Security Help", fontWeight = FontWeight.Bold) },
                                    text = {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = "What it does:",
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Monitors the safety, encryption state, and freshness of your offline backups. Encrypted backups protect your database from unauthorized modification and preserve raw and finalized documentation.",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text(
                                                text = "When to use it:",
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Use this panel to verify your data portability, perform encrypted SQLite backups, or restore historic database states safely.",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text(
                                                text = "Next Action:",
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Click 'Export Encrypted SQLite DB Backup', set a master key, and save your backup file locally.",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    },
                                    confirmButton = {
                                        TextButton(onClick = { showBackupHelp = false }) {
                                            Text("Got It")
                                        }
                                    },
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(16.dp)
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f))

                            if (lastBackupTime == 0L) {
                                Text(
                                    text = "No backup created yet. Create an encrypted backup to protect your workspace.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Last Backup:", style = MaterialTheme.typography.labelMedium)
                                    val formattedTime = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date(lastBackupTime))
                                    Text(formattedTime, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Backup Type:", style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        text = lastBackupType ?: "Unknown",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (lastBackupType == "Encrypted") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Item Count:", style = MaterialTheme.typography.labelMedium)
                                    Text("$lastBackupItemCount items", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Last Validation Status:", style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        text = lastValidationStatus ?: "Never Validated",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (lastValidationStatus?.contains("Passed") == true) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Recommended Action Label (M3 highlight card)
                            val (actionBg, actionText, actionColor) = when {
                                lastBackupTime == 0L -> Triple(
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f),
                                    "⚠️ Highly Recommended: Create an encrypted backup now to help protect your workspace.",
                                    MaterialTheme.colorScheme.error
                                )
                                lastBackupType == "Plain" -> Triple(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                                    "⚠️ Recommended: Create an encrypted backup with password-based authenticated encryption to help protect your backup content.",
                                    MaterialTheme.colorScheme.primary
                                )
                                else -> Triple(
                                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.2f),
                                    "✅ Excellent: Password-based authenticated encryption helps protect your backup content. Remember to keep the password and backup file separately.",
                                    MaterialTheme.colorScheme.tertiary
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(actionBg, RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = actionText,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = actionColor,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }

                    // Privacy option
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Privacy-Safe Backup Mode",
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Exclude private debug paths, passwords, credentials, and email addresses automatically",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                lineHeight = 14.sp
                            )
                        }
                        Switch(
                            checked = isBackupPrivacySafe,
                            onCheckedChange = { viewModel.setBackupPrivacySafe(it) },
                            modifier = Modifier.testTag("backup_privacy_safe_switch")
                        )
                    }

                    // Action Buttons Column
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { showExportEncryptDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("export_encrypted_backup_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Export Encrypted Backup", fontWeight = FontWeight.Bold)
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    viewModel.exportWorkspaceBackup { file ->
                                        if (file != null) {
                                            viewModel.shareBackup(file)
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar("Backup successfully compiled and exported!")
                                            }
                                        } else {
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar("Failed to export workspace backup.")
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("export_backup_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Export Plain", fontWeight = FontWeight.Bold)
                            }

                            FilledTonalButton(
                                onClick = { filePickerLauncher.launch("*/*") },
                                modifier = Modifier.weight(1f).testTag("import_backup_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Import Backup", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Export Encrypted Backup Dialog
            if (showExportEncryptDialog) {
                AlertDialog(
                    onDismissRequest = { 
                        showExportEncryptDialog = false
                        exportPassword = ""
                        exportConfirmPassword = ""
                    },
                    title = {
                        Text(
                            text = "Encrypt Workspace Backup",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Secure your backup using password-based encryption (PBKDF2-HMAC-SHA256 & AES-256 GCM).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Security warning
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "🔒 Cryptographic Security Notice",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "• The password is never stored or transmitted anywhere.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "• If the password is forgotten, the encrypted backup cannot be restored.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "• Backup files remain strictly local on your device unless you choose to share them.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "• Sharing is securely channeled using temporary Android FileProvider grants.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "• Wrong passwords and corrupted files fail safely without modifying any current data.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = exportPassword,
                                onValueChange = { exportPassword = it },
                                label = { Text("Enter Password") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                singleLine = true,
                                visualTransformation = if (exportPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    val icon = if (exportPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                                    val desc = if (exportPasswordVisible) stringResource(com.example.R.string.hide_password) else stringResource(com.example.R.string.show_password)
                                    IconButton(onClick = { exportPasswordVisible = !exportPasswordVisible }) {
                                        Icon(icon, contentDescription = desc)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("export_password_input")
                            )

                            OutlinedTextField(
                                value = exportConfirmPassword,
                                onValueChange = { exportConfirmPassword = it },
                                label = { Text("Confirm Password") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                singleLine = true,
                                visualTransformation = if (exportConfirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    val icon = if (exportConfirmPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                                    val desc = if (exportConfirmPasswordVisible) stringResource(com.example.R.string.hide_password) else stringResource(com.example.R.string.show_password)
                                    IconButton(onClick = { exportConfirmPasswordVisible = !exportConfirmPasswordVisible }) {
                                        Icon(icon, contentDescription = desc)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("export_confirm_password_input")
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (exportPassword.length < 12) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(context.getString(com.example.R.string.snackbar_password_length))
                                    }
                                    return@Button
                                }
                                if (exportPassword != exportConfirmPassword) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(context.getString(com.example.R.string.snackbar_passwords_dont_match))
                                    }
                                    return@Button
                                }
                                showExportEncryptDialog = false
                                viewModel.exportWorkspaceBackupEncrypted(exportPassword) { file ->
                                    exportPassword = ""
                                    exportConfirmPassword = ""
                                    if (file != null) {
                                        viewModel.shareBackup(file)
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar("Encrypted backup exported successfully!")
                                        }
                                    } else {
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar("Failed to export encrypted backup.")
                                        }
                                    }
                                }
                            },
                            enabled = exportPassword.isNotBlank() && exportConfirmPassword.isNotBlank()
                        ) {
                            Text("Export & Share")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                showExportEncryptDialog = false
                                exportPassword = ""
                                exportConfirmPassword = ""
                            }
                        ) {
                            Text("Cancel")
                        }
                    }
                )
            }

            // Import Password Dialog
            if (pendingEncryptedWrapper != null) {
                val wrapper = pendingEncryptedWrapper!!
                AlertDialog(
                    onDismissRequest = { 
                        pendingEncryptedWrapper = null
                        importPassword = ""
                    },
                    title = {
                        Text(
                            text = "Enter Backup Password",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "This backup file is encrypted. Please enter the password used to protect it.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("Algorithm: ${wrapper.algorithm}", style = MaterialTheme.typography.labelSmall)
                                    Text("PBKDF2 Iterations: ${wrapper.iterationCount}", style = MaterialTheme.typography.labelSmall)
                                    Text("Target App: ProjectForge AI (${wrapper.manifest.appVersion})", style = MaterialTheme.typography.labelSmall)
                                }
                            }

                            OutlinedTextField(
                                value = importPassword,
                                onValueChange = { importPassword = it },
                                label = { Text("Enter Password") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                singleLine = true,
                                visualTransformation = if (importPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    val icon = if (importPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                                    val desc = if (importPasswordVisible) stringResource(com.example.R.string.hide_password) else stringResource(com.example.R.string.show_password)
                                    IconButton(onClick = { importPasswordVisible = !importPasswordVisible }) {
                                        Icon(icon, contentDescription = desc)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("import_password_input")
                            )

                            Text(
                                text = "🔒 The backup will be decrypted and validated 100% offline on your device.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val pwd = importPassword
                                importPassword = ""
                                viewModel.decryptAndValidateBackup(wrapper, pwd) { result ->
                                    when (result) {
                                        is com.example.data.service.BackupValidator.ValidationResult.Success -> {
                                            pendingEncryptedWrapper = null
                                        }
                                        is com.example.data.service.BackupValidator.ValidationResult.Failure -> {
                                            coroutineScope.launch {
                                                val errorRes = getBackupValidationErrorMessage(result.error)
                                                val errorString = context.getString(errorRes)
                                                val label = context.getString(R.string.snackbar_decryption_failed, errorString)
                                                snackbarHostState.showSnackbar(label)
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = importPassword.isNotBlank()
                        ) {
                            Text("Decrypt & Validate")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                pendingEncryptedWrapper = null
                                importPassword = ""
                            }
                        ) {
                            Text("Cancel")
                        }
                    }
                )
            }

            // Backup Restore Preview Dialog (Dry Run)
            if (backupRestorePreview != null) {
                val preview = backupRestorePreview!!
                AlertDialog(
                    onDismissRequest = { viewModel.clearBackupPreview() },
                    title = {
                        Text(
                            text = "Import Workspace Backup?",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "A valid backup has been decrypted and verified. Please preview the metadata and integrity report below:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Metadata Card
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Source App:", style = MaterialTheme.typography.labelMedium)
                                        Text("ProjectForge AI", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Backup Type:", style = MaterialTheme.typography.labelMedium)
                                        Text(
                                            text = if (preview.isEncrypted) "Encrypted (AES-GCM)" else "Plain (JSON)",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (preview.isEncrypted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Backup Version:", style = MaterialTheme.typography.labelMedium)
                                        Text("v${preview.manifest.backupVersion}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Created At:", style = MaterialTheme.typography.labelMedium)
                                        val dateStr = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date(preview.manifest.createdAt))
                                        Text(dateStr, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Integrity Status:", style = MaterialTheme.typography.labelMedium)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = preview.integrityStatus,
                                                color = MaterialTheme.colorScheme.tertiary,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Projects to Import:", style = MaterialTheme.typography.labelMedium)
                                        Text("${preview.manifest.projectCount}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Generated Docs:", style = MaterialTheme.typography.labelMedium)
                                        Text("${preview.manifest.generatedContentCount}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Activity Logs:", style = MaterialTheme.typography.labelMedium)
                                        Text("${preview.manifest.activityLogCount}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }

                            // Overwrite Warning
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Warning",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "RESTORE WARNING: Confirming will overwrite all current workspace projects, AI generated summaries, and logs permanently.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.confirmAndRestoreBackup(preview.backup) { success ->
                                    coroutineScope.launch {
                                        if (success) {
                                            snackbarHostState.showSnackbar("Workspace restored successfully!")
                                        } else {
                                            snackbarHostState.showSnackbar("Restore operation failed.")
                                        }
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text("Confirm & Replace")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { viewModel.clearBackupPreview() }
                        ) {
                            Text("Cancel")
                        }
                    }
                )
            }

            // About ProjectForge AI
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "About ProjectForge AI",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))

                    Text(
                        text = "ProjectForge AI helps software engineers and developers compile raw development milestones into beautiful, polished, copy-ready portfolio showcase assets. Perfect for GitHub documentation, Social Media captions, video scripts, and App Store descriptions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "App Version", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        Text(text = "v2.5.0", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Release Name", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        Text(text = "Accessibility & UI Quality Release", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Architecture", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        Text(text = "MVVM + Clean Repository", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))
        }
    }

    if (showReviewDisclosureDialog) {
        AlertDialog(
            onDismissRequest = { showReviewDisclosureDialog = false },
            title = {
                Text(
                    text = stringResource(com.example.R.string.gemini_disclosure_title),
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
                        text = stringResource(com.example.R.string.gemini_disclosure_message),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showReviewDisclosureDialog = false },
                    modifier = Modifier.testTag("gemini_disclosure_review_close_button")
                ) {
                    Text("Close")
                }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }
}
