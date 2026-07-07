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
import com.example.data.local.AppDatabase
import com.example.data.repository.ProjectRepository
import com.example.data.service.AiService
import com.example.ui.screens.AddEditProjectScreen
import com.example.ui.screens.GenerateContentScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProjectDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ProjectViewModel
import com.example.ui.viewmodel.ProjectViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Initialize Core Dependencies
        val database = AppDatabase.getDatabase(this)
        val repository = ProjectRepository(database.projectDao(), database.generatedContentDao())
        val aiService = AiService()

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val navController = rememberNavController()
                    val viewModel: ProjectViewModel = viewModel(
                        factory = ProjectViewModelFactory(repository, aiService, this@MainActivity)
                    )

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
                                onNavigateToGenerate = { id -> navController.navigate("generate/$id") }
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
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
