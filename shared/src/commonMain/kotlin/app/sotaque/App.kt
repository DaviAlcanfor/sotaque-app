package app.sotaque

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import app.sotaque.core.CoreApi
import app.sotaque.core.Route
import app.sotaque.core.SessionStore
import app.sotaque.core.sotaqueHttpClient
import app.sotaque.designsystem.SotaqueTheme
import app.sotaque.feature.auth.AuthViewModel
import app.sotaque.feature.auth.LoginScreen
import app.sotaque.feature.home.HomeActions
import app.sotaque.feature.home.HomeScreen
import app.sotaque.feature.home.HomeViewModel
import app.sotaque.feature.languages.LanguagePickerScreen
import app.sotaque.feature.languages.LanguagePickerViewModel
import app.sotaque.feature.lesson.LessonScreen
import app.sotaque.feature.lesson.LessonViewModel
import app.sotaque.feature.start.StartScreen
import app.sotaque.feature.start.StartViewModel

/** O que cada plataforma entrega ao app: endereço do core-api e onde guardar a sessão. */
class AppConfig(val apiBaseUrl: String, val sessionStore: SessionStore)

@Composable
fun App(config: AppConfig) {
    val api = remember(config) { CoreApi(sotaqueHttpClient(config.apiBaseUrl), config.sessionStore) }
    val navController = rememberNavController()

    SotaqueTheme {
        NavHost(navController, startDestination = Route.Start) {
            composable<Route.Start> {
                StartScreen(viewModel { StartViewModel(api) }, onResolved = navController::replaceAll)
            }
            composable<Route.Login> {
                LoginScreen(viewModel { AuthViewModel(api) }, onAuthenticated = navController::replaceAll)
            }
            composable<Route.LanguagePicker> {
                LanguagePickerScreen(viewModel { LanguagePickerViewModel(api) }, onEnrolled = navController::replaceAll)
            }
            composable<Route.Home> { entry ->
                val code = entry.toRoute<Route.Home>().languageCode
                HomeScreen(
                    viewModel { HomeViewModel(api, code) },
                    HomeActions(
                        onOpenLesson = { navController.navigate(Route.LessonDetail(it)) },
                        onChangeLanguage = { navController.navigate(Route.LanguagePicker) },
                        onLoggedOut = { navController.replaceAll(Route.Login) },
                    ),
                )
            }
            composable<Route.LessonDetail> { entry ->
                val id = entry.toRoute<Route.LessonDetail>().lessonId
                LessonScreen(viewModel { LessonViewModel(api, id) }, onBack = navController::popBackStack)
            }
        }
    }
}

/** Vai para [route] limpando a pilha: depois de login ou logout não tem "voltar". */
private fun NavHostController.replaceAll(route: Route) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
    }
}
