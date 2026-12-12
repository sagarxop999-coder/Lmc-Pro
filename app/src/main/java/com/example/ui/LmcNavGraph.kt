package com.example.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.AiEnhanceStudioScreen
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.ExportSettingsScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.LutImportScreen
import com.example.ui.screens.LutLibraryScreen
import com.example.ui.screens.LutStudioScreen
import com.example.ui.screens.StudiosHubScreen
import com.example.ui.screens.SuperZoomStudioScreen
import com.example.ui.screens.UltraHdrStudioScreen
import kotlinx.serialization.Serializable

@Serializable object CameraRoute
@Serializable object StudiosHubRoute
@Serializable object LutStudioRoute
@Serializable object LutImportRoute
@Serializable object LutLibraryRoute
@Serializable object SuperZoomStudioRoute
@Serializable object AiEnhanceStudioRoute
@Serializable object UltraHdrStudioRoute
@Serializable object ExportSettingsRoute
@Serializable object GalleryRoute

@Composable
fun Lmc8NavGraph(
    viewModel: LmcCameraViewModel = viewModel()
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = CameraRoute
    ) {
        composable<CameraRoute> {
            CameraScreen(
                viewModel = viewModel,
                onOpenStudiosHub = { navController.navigate(StudiosHubRoute) },
                onOpenLutImport = { navController.navigate(LutImportRoute) },
                onOpenSettings = { navController.navigate(ExportSettingsRoute) },
                onOpenGallery = { navController.navigate(GalleryRoute) }
            )
        }

        composable<StudiosHubRoute> {
            StudiosHubScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenLutStudio = { navController.navigate(LutStudioRoute) },
                onOpenLutImport = { navController.navigate(LutImportRoute) },
                onOpenLutLibrary = { navController.navigate(LutLibraryRoute) },
                onOpenSuperZoomStudio = { navController.navigate(SuperZoomStudioRoute) },
                onOpenAiEnhanceStudio = { navController.navigate(AiEnhanceStudioRoute) },
                onOpenUltraHdrStudio = { navController.navigate(UltraHdrStudioRoute) },
                onOpenExportSettings = { navController.navigate(ExportSettingsRoute) },
                onOpenGallery = { navController.navigate(GalleryRoute) }
            )
        }

        composable<LutStudioRoute> {
            LutStudioScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenImport = { navController.navigate(LutImportRoute) },
                onOpenLibrary = { navController.navigate(LutLibraryRoute) }
            )
        }

        composable<LutImportRoute> {
            LutImportScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onImportComplete = {
                    viewModel.setCaptureMode(CaptureMode.LUTS_MANU)
                    navController.popBackStack(CameraRoute, inclusive = false)
                }
            )
        }

        composable<LutLibraryRoute> {
            LutLibraryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenImport = { navController.navigate(LutImportRoute) },
                onOpenLutStudio = { navController.navigate(LutStudioRoute) },
                onShootWithLut = {
                    viewModel.setCaptureMode(CaptureMode.LUTS_MANU)
                    navController.popBackStack(CameraRoute, inclusive = false)
                }
            )
        }

        composable<SuperZoomStudioRoute> {
            SuperZoomStudioScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onLaunchZoomCamera = {
                    navController.popBackStack(CameraRoute, inclusive = false)
                }
            )
        }

        composable<AiEnhanceStudioRoute> {
            AiEnhanceStudioScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable<UltraHdrStudioRoute> {
            UltraHdrStudioScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable<ExportSettingsRoute> {
            ExportSettingsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable<GalleryRoute> {
            GalleryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenInLutStudio = { navController.navigate(LutStudioRoute) },
                onOpenInAiEnhance = { navController.navigate(AiEnhanceStudioRoute) },
                onOpenInUltraHdr = { navController.navigate(UltraHdrStudioRoute) }
            )
        }
    }
}
