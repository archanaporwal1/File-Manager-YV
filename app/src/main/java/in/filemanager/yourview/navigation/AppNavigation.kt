package `in`.filemanager.yourview.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import `in`.filemanager.yourview.ui.components.FileUtils
import `in`.filemanager.yourview.ui.screens.ExplorerScreen
import `in`.filemanager.yourview.ui.screens.HelpAndFeedbackScreen
import `in`.filemanager.yourview.ui.screens.HomeScreen
import `in`.filemanager.yourview.ui.screens.LegalDocType
import `in`.filemanager.yourview.ui.screens.LegalDocumentScreen
import `in`.filemanager.yourview.ui.screens.PermissionScreen
import `in`.filemanager.yourview.ui.screens.SafeFolderScreen
import `in`.filemanager.yourview.ui.screens.SearchScreen
import `in`.filemanager.yourview.ui.screens.SettingsScreen
import `in`.filemanager.yourview.ui.screens.StarredScreen
import `in`.filemanager.yourview.ui.screens.StorageAnalyzerScreen
import `in`.filemanager.yourview.ui.screens.TextEditorScreen
import `in`.filemanager.yourview.ui.screens.TrashScreen
import `in`.filemanager.yourview.viewmodel.FileManagerViewModel
import kotlinx.serialization.Serializable

@Serializable
object PermissionRoute

@Serializable
object HomeRoute

@Serializable
object ExplorerRoute

@Serializable
object SearchRoute

@Serializable
object SafeFolderRoute

@Serializable
object StorageAnalyzerRoute

@Serializable
object TextEditorRoute

@Serializable
object TrashRoute

@Serializable
object StarredRoute

@Serializable
object SettingsRoute

@Serializable
object HelpRoute

@Serializable
object PrivacyPolicyRoute

@Serializable
object TermsOfServiceRoute

@Composable
fun AppNavigation(
    viewModel: FileManagerViewModel,
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val startDestination: Any = if (FileUtils.hasAllFilesAccess(context)) {
        HomeRoute
    } else {
        PermissionRoute
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable<PermissionRoute> {
            PermissionScreen(
                onPermissionGranted = {
                    viewModel.refreshDashboard()
                    navController.navigate(HomeRoute) {
                        popUpTo(PermissionRoute) { inclusive = true }
                    }
                }
            )
        }

        composable<HomeRoute> {
            HomeScreen(
                viewModel = viewModel,
                onOpenExplorer = { path ->
                    viewModel.navigateTo(path)
                    navController.navigate(ExplorerRoute)
                },
                onOpenCategory = { category ->
                    viewModel.navigateToCategory(category)
                    navController.navigate(ExplorerRoute)
                },
                onOpenSearch = {
                    navController.navigate(SearchRoute)
                },
                onOpenSafeFolder = {
                    navController.navigate(SafeFolderRoute)
                },
                onOpenStorageAnalyzer = {
                    navController.navigate(StorageAnalyzerRoute)
                },
                onOpenTrash = {
                    navController.navigate(TrashRoute)
                },
                onOpenStarred = {
                    navController.navigate(StarredRoute)
                },
                onOpenSettings = {
                    navController.navigate(SettingsRoute)
                },
                onOpenHelp = {
                    navController.navigate(HelpRoute)
                },
                onOpenPrivacyPolicy = {
                    navController.navigate(PrivacyPolicyRoute)
                },
                onOpenTermsOfService = {
                    navController.navigate(TermsOfServiceRoute)
                },
                onRequestPermissionScreen = {
                    navController.navigate(PermissionRoute)
                }
            )
        }

        composable<ExplorerRoute> {
            ExplorerScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onOpenSearch = {
                    navController.navigate(SearchRoute)
                },
                onOpenTextEditor = { file ->
                    viewModel.openTextEditor(file)
                    navController.navigate(TextEditorRoute)
                }
            )
        }

        composable<SearchRoute> {
            SearchScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onOpenFolder = { folderPath ->
                    viewModel.navigateTo(folderPath)
                    navController.navigate(ExplorerRoute) {
                        popUpTo(HomeRoute)
                    }
                }
            )
        }

        composable<SafeFolderRoute> {
            SafeFolderScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    viewModel.lockSafeFolder()
                    navController.popBackStack()
                }
            )
        }

        composable<StorageAnalyzerRoute> {
            StorageAnalyzerScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable<TextEditorRoute> {
            TextEditorScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable<TrashRoute> {
            TrashScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable<StarredRoute> {
            StarredScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onOpenFolder = { folderPath ->
                    viewModel.navigateTo(folderPath)
                    navController.navigate(ExplorerRoute) {
                        popUpTo(HomeRoute)
                    }
                }
            )
        }

        composable<SettingsRoute> {
            SettingsScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onOpenHelp = {
                    navController.navigate(HelpRoute)
                },
                onOpenPrivacyPolicy = {
                    navController.navigate(PrivacyPolicyRoute)
                },
                onOpenTermsOfService = {
                    navController.navigate(TermsOfServiceRoute)
                }
            )
        }

        composable<HelpRoute> {
            HelpAndFeedbackScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onOpenPrivacyPolicy = {
                    navController.navigate(PrivacyPolicyRoute)
                },
                onOpenTermsOfService = {
                    navController.navigate(TermsOfServiceRoute)
                }
            )
        }

        composable<PrivacyPolicyRoute> {
            LegalDocumentScreen(
                docType = LegalDocType.PRIVACY_POLICY,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable<TermsOfServiceRoute> {
            LegalDocumentScreen(
                docType = LegalDocType.TERMS_OF_SERVICE,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
