package so.notype.android.feature.dictation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import so.notype.android.feature.dictation.AppEnvironmentInfo
import so.notype.android.feature.dictation.DictationRoute
import so.notype.android.feature.dictation.DictationSessionController

@Composable
fun NotypeAppNavHost(
    controller: DictationSessionController,
    env: AppEnvironmentInfo,
    onRequestMicPermission: () -> Unit,
    onCopyTranscript: (String) -> Unit,
    keyboardSetupContent: @Composable (hasMicPermission: Boolean, modelInstalled: Boolean, onBack: () -> Unit) -> Unit =
        { _, _, _ -> },
    vocabularyContent: @Composable (onBack: () -> Unit) -> Unit = { _ -> },
    modelsContent: @Composable (onBack: () -> Unit) -> Unit = { _ -> },
    languagesContent: @Composable (selected: so.notype.android.core.common.LanguageMode, onSelect: (so.notype.android.core.common.LanguageMode) -> Unit, onOpenModels: () -> Unit, onBack: () -> Unit) -> Unit =
        { _, _, _, _ -> },
    historyContent: @Composable (onBack: () -> Unit) -> Unit = { _ -> },
    settingsContent: @Composable (onOpenPrivacy: () -> Unit, onBack: () -> Unit) -> Unit = { _, _ -> },
    privacyContent: @Composable (onBack: () -> Unit) -> Unit = { _ -> },
) {
    val navController = rememberNavController()
    val state by controller.uiState.collectAsStateWithLifecycle()

    val startDestination = if (state.onboardingCompleted) {
        DictationRoute.DASHBOARD.route
    } else {
        DictationRoute.ONBOARDING.route
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
    ) {
        composable(DictationRoute.ONBOARDING.route) {
            OnboardingScreen(
                state = state,
                env = env,
                onSelectLanguage = controller::selectLanguage,
                onContinue = {
                    controller.completeOnboarding()
                    navController.navigate(DictationRoute.DASHBOARD.route) {
                        popUpTo(DictationRoute.ONBOARDING.route) { inclusive = true }
                    }
                },
            )
        }
        composable(DictationRoute.DASHBOARD.route) {
            DashboardScreen(
                state = state,
                env = env,
                onOpenDictation = { navController.navigate(DictationRoute.DICTATION.route) },
                onOpenReadiness = { navController.navigate(DictationRoute.OFFLINE_READINESS.route) },
                onOpenKeyboardSetup = { navController.navigate(DictationRoute.KEYBOARD_SETUP.route) },
                onOpenVocabulary = { navController.navigate(DictationRoute.VOCABULARY.route) },
                onOpenModels = { navController.navigate(DictationRoute.MODELS.route) },
                onOpenLanguages = { navController.navigate(DictationRoute.LANGUAGES.route) },
                onOpenHistory = { navController.navigate(DictationRoute.HISTORY.route) },
                onOpenSettings = { navController.navigate(DictationRoute.SETTINGS.route) },
                onOpenTranscriptEdit = { navController.navigate(DictationRoute.TRANSCRIPT_EDIT.route) },
                onOpenAbout = { navController.navigate(DictationRoute.ABOUT_LICENSES.route) },
            )
        }
        composable(DictationRoute.KEYBOARD_SETUP.route) {
            keyboardSetupContent(
                state.hasMicrophonePermission,
                state.modelInstalled,
                { navController.popBackStack() },
            )
        }
        composable(DictationRoute.VOCABULARY.route) {
            vocabularyContent { navController.popBackStack() }
        }
        composable(DictationRoute.MODELS.route) {
            modelsContent { navController.popBackStack() }
        }
        composable(DictationRoute.LANGUAGES.route) {
            languagesContent(
                state.selectedLanguage,
                controller::selectLanguage,
                { navController.navigate(DictationRoute.MODELS.route) },
                { navController.popBackStack() },
            )
        }
        composable(DictationRoute.HISTORY.route) {
            historyContent { navController.popBackStack() }
        }
        composable(DictationRoute.SETTINGS.route) {
            settingsContent(
                { navController.navigate(DictationRoute.PRIVACY.route) },
                { navController.popBackStack() },
            )
        }
        composable(DictationRoute.PRIVACY.route) {
            privacyContent { navController.popBackStack() }
        }
        composable(DictationRoute.OFFLINE_READINESS.route) {
            OfflineReadinessScreen(
                state = state,
                env = env,
                onRequestMicPermission = onRequestMicPermission,
                onOpenDictation = { navController.navigate(DictationRoute.DICTATION.route) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(DictationRoute.DICTATION.route) {
            DictationScreen(
                state = state,
                onSelectLanguage = controller::selectLanguage,
                onToggleCleanupMode = controller::toggleCleanupMode,
                onStartOrStopClick = controller::onStartOrStopClicked,
                onCancelClick = controller::cancelRecording,
                onRequestMicPermission = onRequestMicPermission,
                onOpenTranscriptEdit = { navController.navigate(DictationRoute.TRANSCRIPT_EDIT.route) },
                onOpenReadiness = { navController.navigate(DictationRoute.OFFLINE_READINESS.route) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(DictationRoute.TRANSCRIPT_EDIT.route) {
            TranscriptEditScreen(
                state = state,
                onUpdateTranscript = controller::updateTranscript,
                onCopyTranscript = onCopyTranscript,
                onClearTranscript = controller::clearTranscript,
                onBack = { navController.popBackStack() },
            )
        }
        composable(DictationRoute.ABOUT_LICENSES.route) {
            AboutLicensesScreen(
                env = env,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
