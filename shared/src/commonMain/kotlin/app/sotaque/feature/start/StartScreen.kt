package app.sotaque.feature.start

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.Loadable
import app.sotaque.core.Route
import app.sotaque.core.destinationFor
import app.sotaque.core.load
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.resources.Res
import app.sotaque.resources.logo_reverse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource

/** Decide a primeira tela: login, escolha de idioma ou Home. */
class StartViewModel(private val api: CoreApi) : ViewModel() {

    private val _destination = MutableStateFlow<Loadable<Route>>(Loadable.Loading)
    val destination: StateFlow<Loadable<Route>> = _destination.asStateFlow()

    init {
        resolve()
    }

    fun resolve() {
        if (!api.isLoggedIn) {
            _destination.value = Loadable.Loaded(Route.Login)
            return
        }

        _destination.value = Loadable.Loading
        viewModelScope.launch {
            val result = load { destinationFor(api.me()) }
            val sessionExpired = result is Loadable.Failed && result.sessionExpired

            _destination.value = if (sessionExpired) Loadable.Loaded(Route.Login) else result
        }
    }
}

@Composable
fun StartScreen(viewModel: StartViewModel, onResolved: (Route) -> Unit) {
    val destination by viewModel.destination.collectAsStateWithLifecycle()

    LaunchedEffect(destination) {
        (destination as? Loadable.Loaded)?.let { onResolved(it.value) }
    }

    when (val state = destination) {
        is Loadable.Failed -> ErrorScreen(state.message, viewModel::resolve)
        else -> Splash()
    }
}

@Composable
private fun Splash() {
    Box(Modifier.fillMaxSize().background(SotaqueColors.Floresta), contentAlignment = Alignment.Center) {
        Image(painterResource(Res.drawable.logo_reverse), contentDescription = "Sotaque", modifier = Modifier.width(220.dp))
    }
}
