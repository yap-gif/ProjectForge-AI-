package com.example

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccessibilityAndSemanticTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testBottomNavigationSelectedSemantics() {
        var activeTab by mutableStateOf("Dashboard")
        composeTestRule.setContent {
            NavigationBar {
                NavigationBarItem(
                    selected = activeTab == "Dashboard",
                    onClick = { activeTab = "Dashboard" },
                    icon = { Icon(Icons.Default.Info, contentDescription = null) },
                    label = { Text("Dashboard") },
                    modifier = Modifier.testTag("tab_dashboard")
                )
                NavigationBarItem(
                    selected = activeTab == "Workspace",
                    onClick = { activeTab = "Workspace" },
                    icon = { Icon(Icons.Default.Build, contentDescription = null) },
                    label = { Text("Workspace") },
                    modifier = Modifier.testTag("tab_workspace")
                )
            }
        }

        // Verify "Dashboard" is selected initially
        composeTestRule.onNodeWithTag("tab_dashboard").assertIsSelected()
        composeTestRule.onNodeWithTag("tab_workspace").assertIsNotSelected()

        // Click Workspace
        composeTestRule.onNodeWithTag("tab_workspace").performClick()

        // Verify activeTab is updated and Workspace is selected
        composeTestRule.onNodeWithTag("tab_workspace").assertIsSelected()
        composeTestRule.onNodeWithTag("tab_dashboard").assertIsNotSelected()
    }

    @Test
    fun testCollapsibleSectionSemantics() {
        var isExpanded by mutableStateOf(false)
        composeTestRule.setContent {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("collapsible_section")
            ) {
                TextButton(
                    onClick = { isExpanded = !isExpanded },
                    modifier = Modifier.testTag("toggle_button")
                ) {
                    Text(if (isExpanded) "Collapse" else "Expand")
                }
            }
        }

        // Initially expanded is false
        composeTestRule.onNodeWithTag("toggle_button").assertTextEquals("Expand")

        // Click to expand
        composeTestRule.onNodeWithTag("toggle_button").performClick()
        composeTestRule.onNodeWithTag("toggle_button").assertTextEquals("Collapse")
    }

    @Test
    fun testProgressPercentageSemantics() {
        val score = 85
        composeTestRule.setContent {
            LinearProgressIndicator(
                progress = { score / 100f },
                modifier = Modifier
                    .testTag("progress_indicator")
                    .semantics { stateDescription = "$score%" }
            )
        }

        // Verify progress percentage is set in semantics as stateDescription
        composeTestRule.onNodeWithTag("progress_indicator")
            .assert(SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.StateDescription, "85%"))
    }

    @Test
    fun testPasswordVisibilityDescriptions() {
        var passwordVisible by mutableStateOf(false)
        composeTestRule.setContent {
            val iconDesc = if (passwordVisible) "Hide password" else "Show password"
            IconButton(
                onClick = { passwordVisible = !passwordVisible },
                modifier = Modifier.testTag("password_toggle")
            ) {
                Text(iconDesc)
            }
        }

        // Initially should show "Show password"
        composeTestRule.onNodeWithTag("password_toggle").assertTextEquals("Show password")

        // Toggle visibility
        composeTestRule.onNodeWithTag("password_toggle").performClick()
        composeTestRule.onNodeWithTag("password_toggle").assertTextEquals("Hide password")
    }

    @Test
    fun testDecorativeIconsHaveNoContentDescription() {
        composeTestRule.setContent {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                modifier = Modifier.testTag("decorative_icon")
            )
        }

        // Semantics should not contain contentDescription
        composeTestRule.onNodeWithTag("decorative_icon")
            .assert(SemanticsMatcher.keyNotDefined(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription))
    }

    @Test
    fun testErrorMessagesAreVisibleAndAccessible() {
        val errorMessage = "Passwords do not match."
        composeTestRule.setContent {
            Text(
                text = errorMessage,
                modifier = Modifier.testTag("error_message"),
                color = MaterialTheme.colorScheme.error
            )
        }

        // Verify error message is visible and matches correct text
        composeTestRule.onNodeWithTag("error_message")
            .assertIsDisplayed()
            .assertTextEquals(errorMessage)
    }

    @Test
    fun testSettingsScreenSemanticsAndControls() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.ProjectForgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repository = com.example.data.repository.ProjectForgeRepository(db, db.projectDao(), db.generatedContentDao(), db.activityLogDao())
        val viewModel = com.example.ui.viewmodel.ProjectViewModelFactory(repository, context).create(com.example.ui.viewmodel.ProjectViewModel::class.java)

        composeTestRule.setContent {
            com.example.ui.screens.SettingsScreen(
                viewModel = viewModel,
                onNavigateBack = {},
                onNavigateToUserGuideHub = {}
            )
        }

        // Verify major section card and toggles are visible and have accessible semantics
        composeTestRule.onNodeWithTag("language_settings_card").assertExists()
        composeTestRule.onNodeWithTag("showcase_mode_switch").assertExists()
        composeTestRule.onNodeWithTag("demo_walkthrough_switch").assertExists()
        composeTestRule.onNodeWithTag("backup_privacy_safe_switch").assertExists()

        // Verify we can toggle showcase mode on ViewModel and see Switch state update
        viewModel.setShowcaseMode(true)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("showcase_mode_switch").assertIsOn()

        viewModel.setShowcaseMode(false)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("showcase_mode_switch").assertIsOff()
        
        // Verify backup export / import buttons exist
        composeTestRule.onNodeWithTag("export_backup_button").assertExists()
        composeTestRule.onNodeWithTag("import_backup_button").assertExists()
        composeTestRule.onNodeWithTag("export_encrypted_backup_button").assertExists()

        db.close()
    }

    @Test
    fun testHomeScreenAccessibilityAndNav() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.ProjectForgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repository = com.example.data.repository.ProjectForgeRepository(db, db.projectDao(), db.generatedContentDao(), db.activityLogDao())
        val viewModel = com.example.ui.viewmodel.ProjectViewModelFactory(repository, context).create(com.example.ui.viewmodel.ProjectViewModel::class.java)

        viewModel.setCompletedOnboarding(true)

        composeTestRule.setContent {
            com.example.ui.screens.HomeScreen(
                viewModel = viewModel,
                onNavigateToAddProject = {},
                onNavigateToEditProject = {},
                onNavigateToProjectDetail = {},
                onNavigateToSettings = {},
                onNavigateToGenerate = {},
                onNavigateToUserGuideHub = {}
            )
        }

        // Verify bottom tabs exist and are selectable
        composeTestRule.onNodeWithTag("tab_workspace").assertExists().assertIsSelected()
        composeTestRule.onNodeWithTag("tab_dashboard").assertExists().assertIsNotSelected()
        composeTestRule.onNodeWithTag("tab_release_studio").assertExists().assertIsNotSelected()
        composeTestRule.onNodeWithTag("tab_settings").assertExists().assertIsNotSelected()

        // Verify FAB exists for adding projects
        composeTestRule.onNodeWithTag("add_project_fab").assertExists()

        // Click on settings bottom tab
        composeTestRule.onNodeWithTag("tab_settings").performClick()
        composeTestRule.waitForIdle()

        // Verify user guide hub card is accessible under settings
        composeTestRule.onNodeWithTag("user_guide_hub_card").assertExists()

        db.close()
    }

    @Test
    fun testProjectDetailScreenAccessibilityAndNav() = kotlinx.coroutines.runBlocking {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.ProjectForgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repository = com.example.data.repository.ProjectForgeRepository(db, db.projectDao(), db.generatedContentDao(), db.activityLogDao())
        val viewModel = com.example.ui.viewmodel.ProjectViewModelFactory(repository, context).create(com.example.ui.viewmodel.ProjectViewModel::class.java)

        viewModel.setCompletedOnboarding(true)

        // Seed a dummy project
        val project = com.example.data.model.ProjectEntity(
            id = 1,
            name = "Test Accessibility Project",
            description = "A description",
            problemSolved = "None",
            features = "None",
            techStack = "Kotlin",
            challenges = "None",
            fixes = "None",
            testNotes = "None",
            version = "1.0",
            portfolioNotes = "None",
            status = "In Progress",
            publishStatus = "Draft",
            createdAt = System.currentTimeMillis()
        )
        repository.insertProject(project)

        viewModel.selectProject(1)

        composeTestRule.setContent {
            com.example.ui.screens.ProjectDetailScreen(
                viewModel = viewModel,
                projectId = 1,
                onNavigateBack = {},
                onNavigateToEdit = {},
                onNavigateToGenerate = {}
            )
        }

        // Wait for screen state to load from database
        composeTestRule.waitForIdle()

        // Verify primary accessibility targets
        composeTestRule.onNodeWithTag("edit_project_button").assertExists()
        composeTestRule.onNodeWithTag("detail_generate_content_button").assertExists()

        db.close()
    }

    @Test
    fun testLocalizationWrapperSwitching() {
        var appLanguage by mutableStateOf("en")
        composeTestRule.setContent {
            LocalizationWrapper(language = appLanguage) {
                Text(
                    text = stringResource(id = R.string.got_it),
                    modifier = Modifier.testTag("got_it_text")
                )
            }
        }

        // In English, it should show "Got It"
        composeTestRule.onNodeWithTag("got_it_text").assertTextEquals("Got It")

        // Change language to Chinese
        appLanguage = "zh"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("got_it_text").assertTextEquals("知道了")

        // Change language to Malay
        appLanguage = "ms"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("got_it_text").assertTextEquals("Faham")
    }
}
