package app.sotaque

import androidx.compose.animation.core.tween
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.CompositionLocalProvider
import app.sotaque.core.Effects
import app.sotaque.core.LocalEffects
import app.sotaque.core.NoEffects
import app.sotaque.feature.builder.BuilderScreen
import app.sotaque.feature.builder.BuilderViewModel
import app.sotaque.feature.deck.DeckScreen
import app.sotaque.feature.deck.DeckViewModel
import app.sotaque.feature.discover.DiscoverActions
import app.sotaque.feature.discover.DiscoverScreen
import app.sotaque.feature.discover.DiscoverViewModel
import app.sotaque.feature.converse.ConverseActions
import app.sotaque.feature.converse.ConverseScreen
import app.sotaque.feature.converse.ConverseViewModel
import app.sotaque.feature.lesson.LessonFlowScreen
import app.sotaque.feature.lesson.LessonFlowViewModel
import app.sotaque.feature.lesson.LessonParts
import app.sotaque.feature.library.LibraryScreen
import app.sotaque.feature.library.LibraryViewModel
import app.sotaque.feature.placement.PlacementScreen
import app.sotaque.feature.placement.PlacementViewModel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import app.sotaque.core.CoreApi
import app.sotaque.core.GoogleCredential
import app.sotaque.core.Route
import app.sotaque.core.destinationFor
import app.sotaque.core.SessionStore
import app.sotaque.core.sotaqueHttpClient
import app.sotaque.designsystem.SotaqueTheme
import app.sotaque.designsystem.StatusBarIcons
import app.sotaque.feature.alphabet.AlphabetLessonScreen
import app.sotaque.feature.alphabet.AlphabetLessonViewModel
import app.sotaque.feature.alphabet.AlphabetTrackScreen
import app.sotaque.feature.alphabet.AlphabetTrackViewModel
import app.sotaque.feature.auth.AuthViewModel
import app.sotaque.feature.auth.LoginScreen
import app.sotaque.feature.chat.ChatScreen
import app.sotaque.feature.chat.ChatViewModel
import app.sotaque.feature.home.HomeActions
import app.sotaque.feature.home.HomeScreen
import app.sotaque.feature.home.HomeViewModel
import app.sotaque.feature.languages.LanguagePickerScreen
import app.sotaque.feature.languages.LanguagePickerViewModel
import app.sotaque.feature.live.LiveViewModel
import app.sotaque.feature.live.VoiceScreen
import app.sotaque.feature.practice.RemindersScreen
import app.sotaque.feature.practice.RemindersViewModel
import app.sotaque.feature.profile.AboutYouScreen
import app.sotaque.feature.profile.AboutYouViewModel
import app.sotaque.feature.profile.ConnectChatScreen
import app.sotaque.feature.profile.ConnectChatViewModel
import app.sotaque.feature.profile.ProfileActions
import app.sotaque.feature.profile.ProfileScreen
import app.sotaque.feature.profile.ProfileViewModel
import app.sotaque.feature.progress.ProgressScreen
import app.sotaque.feature.progress.ProgressViewModel
import app.sotaque.feature.quiz.QuizScreen
import app.sotaque.feature.quiz.QuizViewModel
import app.sotaque.feature.review.ReviewScreen
import app.sotaque.feature.review.ReviewViewModel
import app.sotaque.feature.start.StartScreen
import app.sotaque.feature.start.StartViewModel

/** O que cada plataforma entrega ao app: endereço do core-api e onde guardar a sessão. */
class AppConfig(
    val apiBaseUrl: String,
    val sessionStore: SessionStore,
    /** Token de push do aparelho; `null` onde não há push (iPhone, por enquanto). */
    val pushToken: suspend () -> String? = { null },
    /** Login com Google; `null` esconde o botão (sem client ID, ou no iPhone). */
    val googleSignIn: (suspend () -> GoogleCredential?)? = null,
    /** Sons e voz do aparelho. */
    val effects: Effects = NoEffects,
)

@Composable
fun App(config: AppConfig) {
    val http = remember(config) { sotaqueHttpClient(config.apiBaseUrl) }
    val api = remember(config) { CoreApi(http, config.sessionStore) }
    val navController = rememberNavController()

    // Telas com o topo verde pedem ícones claros na barra de status.
    val top by navController.currentBackStackEntryAsState()
    // Na Home já há sessão: registra o aparelho para o push. Falhar aqui não atrapalha o estudo.
    val atHome = top?.destination?.hasRoute<Route.Home>() == true
    LaunchedEffect(atHome) {
        if (atHome) runCatching { config.pushToken()?.let { api.registerDevice(it) } }
    }

    val darkTop = top?.destination?.let { d ->
        d.hasRoute<Route.Start>() || d.hasRoute<Route.Home>() || d.hasRoute<Route.AlphabetTrack>() || d.hasRoute<Route.Voice>()
    } == true

    SotaqueTheme {
        CompositionLocalProvider(LocalEffects provides config.effects) {
        StatusBarIcons(light = darkTop)
        // A tela nova entra deslizando de leve; ao voltar, faz o caminho contrário. Sem movimento se o aparelho pediu.
        val still = config.effects.reduceMotion
        NavHost(
            navController,
            startDestination = Route.Start,
            enterTransition = { if (still) EnterTransition.None else slideInHorizontally(tween(260)) { it / 5 } + fadeIn(tween(260)) },
            exitTransition = { if (still) ExitTransition.None else fadeOut(tween(160)) },
            popEnterTransition = { if (still) EnterTransition.None else slideInHorizontally(tween(260)) { -it / 5 } + fadeIn(tween(260)) },
            popExitTransition = { if (still) ExitTransition.None else slideOutHorizontally(tween(200)) { it / 5 } + fadeOut(tween(160)) },
        ) {
            composable<Route.Start> {
                StartScreen(viewModel { StartViewModel(api) }, onResolved = navController::replaceAll)
            }
            composable<Route.Login> {
                LoginScreen(
                    viewModel { AuthViewModel(api) },
                    onAuthenticated = navController::replaceAll,
                    googleSignIn = config.googleSignIn,
                )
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
                        onPractice = { navController.navigate(it) },
                        onChangeLanguage = { navController.navigate(Route.LanguagePicker) },
                        onTab = navController::openTab,
                        onLoggedOut = { navController.replaceAll(Route.Login) },
                    ),
                )
            }
            composable<Route.LessonDetail> { entry ->
                val id = entry.toRoute<Route.LessonDetail>().lessonId
                LessonFlowScreen(
                    viewModel { LessonFlowViewModel(api, id) },
                    LessonParts(
                        build = { close, finished -> BuilderScreen(viewModel { BuilderViewModel(api, id) }, close, finished, "Continuar") },
                        quiz = { code, close, finished ->
                            QuizScreen(
                                viewModel { QuizViewModel(api, code, id, null) },
                                close,
                                onLoggedOut = { navController.replaceAll(Route.Login) },
                                onFinished = finished,
                                finishLabel = "Concluir",
                            )
                        },
                    ),
                    onClose = navController::popBackStack,
                    onNextLesson = { next -> navController.navigate(Route.LessonDetail(next)) { popUpTo<Route.LessonDetail> { inclusive = true } } },
                )
            }
            composable<Route.Discover> { entry ->
                val route = entry.toRoute<Route.Discover>()
                DiscoverScreen(
                    viewModel { DiscoverViewModel(api, route.languageCode) },
                    route.languageName,
                    DiscoverActions(
                        onBack = navController::popBackStack,
                        onOpenLesson = { navController.navigate(Route.LessonDetail(it)) },
                        onEditInterests = { navController.navigate(Route.AboutYou(route.languageCode, fromProfile = true)) },
                        onLoggedOut = { navController.replaceAll(Route.Login) },
                    ),
                )
            }
            composable<Route.Builder> { entry ->
                val id = entry.toRoute<Route.Builder>().lessonId
                BuilderScreen(viewModel { BuilderViewModel(api, id) }, onClose = navController::popBackStack)
            }
            composable<Route.Deck> { entry ->
                val route = entry.toRoute<Route.Deck>()
                DeckScreen(viewModel { DeckViewModel(api, route.languageCode) }, route.languageCode, route.languageName, onBack = navController::popBackStack)
            }
            composable<Route.Library> { entry ->
                val route = entry.toRoute<Route.Library>()
                LibraryScreen(
                    viewModel { LibraryViewModel(api, route.languageCode) },
                    route.languageCode,
                    route.languageName,
                    onBack = navController::popBackStack,
                    onStudy = { number -> navController.navigate(Route.AlphabetLesson(route.languageCode, number)) },
                )
            }
            composable<Route.Placement> { entry ->
                val route = entry.toRoute<Route.Placement>()
                PlacementScreen(
                    viewModel { PlacementViewModel(api, route.languageCode) },
                    route.languageName,
                    onClose = navController::popBackStack,
                    onDone = { navController.replaceAll(Route.Home(route.languageCode)) },
                )
            }
            composable<Route.Converse> { entry ->
                val header = entry.toRoute<Route.Converse>()
                ConverseScreen(
                    viewModel { ConverseViewModel(api, header.languageCode) },
                    header,
                    ConverseActions(
                        onChat = { navController.navigate(it) },
                        onCall = { navController.navigate(it) },
                        onTab = navController::openTab,
                    ),
                )
            }
            composable<Route.Chat> { entry ->
                val header = entry.toRoute<Route.Chat>()
                ChatScreen(
                    viewModel { ChatViewModel(api, header.languageCode, header.withMission) },
                    header,
                    onBack = navController::popBackStack,
                    onCall = { navController.navigate(Route.Voice(header.languageCode, header.languageName, header.tutorName, header.level)) },
                    onLoggedOut = { navController.replaceAll(Route.Login) },
                )
            }
            composable<Route.Voice> { entry ->
                val header = entry.toRoute<Route.Voice>()
                VoiceScreen(
                    viewModel { LiveViewModel(api, http, header.languageCode) },
                    header,
                    onBack = navController::popBackStack,
                    onLoggedOut = { navController.replaceAll(Route.Login) },
                )
            }
            composable<Route.Review> { entry ->
                val code = entry.toRoute<Route.Review>().languageCode
                ReviewScreen(
                    viewModel { ReviewViewModel(api, code) },
                    onClose = navController::popBackStack,
                    onQuiz = { language -> navController.navigate(Route.Quiz(language)) { popUpTo<Route.Review> { inclusive = true } } },
                    onLoggedOut = { navController.replaceAll(Route.Login) },
                )
            }
            composable<Route.Quiz> { entry ->
                val route = entry.toRoute<Route.Quiz>()
                QuizScreen(
                    viewModel { QuizViewModel(api, route.languageCode, route.lessonId, route.expressionId) },
                    onClose = navController::popBackStack,
                    onLoggedOut = { navController.replaceAll(Route.Login) },
                )
            }
            composable<Route.Progress> { entry ->
                val header = entry.toRoute<Route.Progress>()
                ProgressScreen(
                    viewModel { ProgressViewModel(api, header.languageCode) },
                    header,
                    onBack = navController::popBackStack,
                    onLoggedOut = { navController.replaceAll(Route.Login) },
                )
            }
            composable<Route.AlphabetTrack> { entry ->
                val header = entry.toRoute<Route.AlphabetTrack>()
                AlphabetTrackScreen(
                    viewModel { AlphabetTrackViewModel(api, header.languageCode) },
                    header,
                    onTab = navController::openTab,
                    onOpenLesson = { navController.navigate(Route.AlphabetLesson(header.languageCode, it)) },
                    onLibrary = { navController.navigate(Route.Library(header.languageCode, header.languageName)) },
                    onLoggedOut = { navController.replaceAll(Route.Login) },
                )
            }
            composable<Route.AlphabetLesson> { entry ->
                val route = entry.toRoute<Route.AlphabetLesson>()
                AlphabetLessonScreen(
                    viewModel { AlphabetLessonViewModel(api, route.languageCode, route.number) },
                    route.languageCode,
                    onClose = navController::popBackStack,
                    onLoggedOut = { navController.replaceAll(Route.Login) },
                )
            }
            composable<Route.AboutYou> { entry ->
                val route = entry.toRoute<Route.AboutYou>()
                AboutYouScreen(
                    viewModel { AboutYouViewModel(api) },
                    firstTime = !route.fromProfile,
                    onDone = { if (route.fromProfile) navController.popBackStack() else navController.replaceAll(Route.Home(route.languageCode)) },
                    onLoggedOut = { navController.replaceAll(Route.Login) },
                )
            }
            composable<Route.Profile> { entry ->
                val header = entry.toRoute<Route.Profile>()
                ProfileScreen(
                    viewModel { ProfileViewModel(api) },
                    header,
                    ProfileActions(
                        onChangeLanguage = { navController.navigate(Route.LanguagePicker) },
                        onProgress = { navController.navigate(Route.Progress(header.languageCode, header.languageName, header.tutorName, header.level)) },
                        onPlacement = { navController.navigate(Route.Placement(header.languageCode, header.languageName)) },
                        onReminders = { navController.navigate(Route.Reminders) },
                        onAboutYou = { navController.navigate(Route.AboutYou(header.languageCode, fromProfile = true)) },
                        onConnectChat = { navController.navigate(Route.ConnectChat) },
                        onLanguageRemoved = { me ->
                            // Tirou o idioma em que estava: vai para o que sobrou, ou para a escolha de idioma.
                            if (me.enrollments.none { it.language == header.languageCode }) navController.replaceAll(destinationFor(me))
                        },
                        onTab = navController::openTab,
                        onLoggedOut = { navController.replaceAll(Route.Login) },
                    ),
                )
            }
            composable<Route.ConnectChat> {
                ConnectChatScreen(
                    viewModel { ConnectChatViewModel(api) },
                    onBack = navController::popBackStack,
                    onLoggedOut = { navController.replaceAll(Route.Login) },
                )
            }
            composable<Route.Reminders> {
                RemindersScreen(
                    viewModel { RemindersViewModel(api) },
                    onBack = navController::popBackStack,
                    onLoggedOut = { navController.replaceAll(Route.Login) },
                )
            }
        }
        }
    }
}

/**
 * Troca de aba. As abas ficam por cima da Home (o "voltar" do sistema leva a ela);
 * Aprender volta para a Home; Revisar abre a revisão como exercício, com o ✕ para sair.
 */
private fun NavHostController.openTab(route: Route) {
    when (route) {
        is Route.Home -> if (!popBackStack<Route.Home>(inclusive = false)) navigate(route)
        is Route.Review -> navigate(route)
        else -> navigate(route) {
            popUpTo<Route.Home>()
            launchSingleTop = true
        }
    }
}

/** Vai para [route] limpando a pilha: depois de login ou logout não tem "voltar". */
private fun NavHostController.replaceAll(route: Route) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
    }
}
