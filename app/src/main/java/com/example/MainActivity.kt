package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.ProjectForgeDatabase
import com.example.data.repository.ProjectForgeRepository
import com.example.ui.screens.AddEditProjectScreen
import com.example.ui.screens.GenerateContentScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProjectDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UserGuideHubScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ProjectViewModel
import com.example.ui.viewmodel.ProjectViewModelFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale

@Composable
fun LocalizationWrapper(
    language: String,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val sysLocale = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
        android.content.res.Resources.getSystem().configuration.locales.get(0)
    } else {
        @Suppress("DEPRECATION")
        android.content.res.Resources.getSystem().configuration.locale
    } ?: Locale.getDefault()

    val locale = when (language) {
        "zh" -> Locale.SIMPLIFIED_CHINESE
        "ms" -> Locale.forLanguageTag("ms")
        "en" -> Locale.ENGLISH
        "system" -> {
            val sysLang = sysLocale.language
            if (sysLang == "zh") {
                Locale.SIMPLIFIED_CHINESE
            } else if (sysLang == "ms") {
                Locale.forLanguageTag("ms")
            } else {
                Locale.ENGLISH
            }
        }
        else -> {
            // Safe fallback to English for invalid or unsupported selection
            Locale.ENGLISH
        }
    }
    
    val resources = context.resources
    val config = android.content.res.Configuration(resources.configuration)
    config.setLocale(locale)
    config.setLayoutDirection(locale)
    val localizedContext = context.createConfigurationContext(config)
    
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        content = content
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Initialize Core Dependencies
        val database = ProjectForgeDatabase.getDatabase(this)
        val repository = ProjectForgeRepository(database, database.projectDao(), database.generatedContentDao(), database.activityLogDao())

        setContent {
            val viewModel: ProjectViewModel = viewModel(
                factory = ProjectViewModelFactory(repository, this@MainActivity)
            )
            val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
            
            LocalizationWrapper(language = appLanguage) {
                MyApplicationTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val navController = rememberNavController()

                    NavHost(
                        navController = navController,
                        startDestination = "home"
                    ) {
                        composable("home") {
                            HomeScreen(
                                viewModel = viewModel,
                                onNavigateToAddProject = { navController.navigate("add_edit/0") },
                                onNavigateToEditProject = { id -> navController.navigate("add_edit/$id") },
                                onNavigateToProjectDetail = { id -> navController.navigate("detail/$id") },
                                onNavigateToSettings = { navController.navigate("settings") },
                                onNavigateToGenerate = { id -> navController.navigate("generate/$id") },
                                onNavigateToUserGuideHub = { navController.navigate("user_guide_hub") }
                            )
                        }

                        composable(
                            route = "add_edit/{projectId}",
                            arguments = listOf(navArgument("projectId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val projectId = backStackEntry.arguments?.getInt("projectId") ?: 0
                            AddEditProjectScreen(
                                viewModel = viewModel,
                                projectId = projectId,
                                onNavigateBack = { navController.popBackStack() },
                                onSaveSuccess = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable(
                            route = "detail/{projectId}",
                            arguments = listOf(navArgument("projectId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val projectId = backStackEntry.arguments?.getInt("projectId") ?: 0
                            ProjectDetailScreen(
                                viewModel = viewModel,
                                projectId = projectId,
                                onNavigateBack = { navController.popBackStack() },
                                onNavigateToEdit = { id -> navController.navigate("add_edit/$id") },
                                onNavigateToGenerate = { id -> navController.navigate("generate/$id") }
                            )
                        }

                        composable(
                            route = "generate/{projectId}",
                            arguments = listOf(navArgument("projectId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val projectId = backStackEntry.arguments?.getInt("projectId") ?: 0
                            GenerateContentScreen(
                                viewModel = viewModel,
                                projectId = projectId,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("settings") {
                            SettingsScreen(
                                viewModel = viewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onNavigateToUserGuideHub = { navController.navigate("user_guide_hub") }
                            )
                        }

                        composable("user_guide_hub") {
                            UserGuideHubScreen(
                                viewModel = viewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
}
