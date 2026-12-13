package app.sotaque.feature.deck

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.Loadable
import app.sotaque.core.OwnCard
import app.sotaque.core.ReviewCard
import app.sotaque.core.load
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.ScreenHeader
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SpeakButton
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.TicoSays
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeckState(
    val cards: List<ReviewCard>,
    val front: String = "",
    val back: String = "",
    val error: String? = null,
)

/** "Meus cartões": ver tudo, escrever os próprios e apagar. */
class DeckViewModel(private val api: CoreApi, private val languageCode: String) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<DeckState>>(Loadable.Loading)
    val state: StateFlow<Loadable<DeckState>> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = Loadable.Loading
        viewModelScope.launch { _state.value = load { DeckState(api.deck(languageCode)) } }
    }

    fun onFront(text: String) = edit { it.copy(front = text.take(200), error = null) }

    fun onBack(text: String) = edit { it.copy(back = text.take(200), error = null) }

    fun add() {
        val deck = (_state.value as? Loadable.Loaded)?.value ?: return
        if (deck.front.isBlank() || deck.back.isBlank()) {
            edit { it.copy(error = "Preencha os dois lados.") }
            return
        }
        viewModelScope.launch {
            when (val card = load { api.createCard(languageCode, OwnCard(deck.front.trim(), deck.back.trim())) }) {
                is Loadable.Loaded -> edit { it.copy(cards = listOf(card.value) + it.cards, front = "", back = "") }
                is Loadable.Failed -> edit { it.copy(error = card.message) }
                Loadable.Loading -> Unit
            }
        }
    }

    fun delete(card: ReviewCard) {
        viewModelScope.launch {
            if (load { api.deleteCard(card.id) } is Loadable.Loaded) edit { it.copy(cards = it.cards - card) }
        }
    }

    private fun edit(change: (DeckState) -> DeckState) {
        _state.update { if (it is Loadable.Loaded) Loadable.Loaded(change(it.value)) else it }
    }
}

@Composable
fun DeckScreen(viewModel: DeckViewModel, languageCode: String, languageName: String, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val content = state) {
        Loadable.Loading -> LoadingScreen()
        is Loadable.Failed -> ErrorScreen(content.message, viewModel::refresh)
        is Loadable.Loaded -> DeckContent(content.value, languageCode, languageName, viewModel, onBack)
    }
}

@Composable
private fun DeckContent(deck: DeckState, code: String, languageName: String, viewModel: DeckViewModel, onBack: () -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().navigationBarsPadding().imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { ScreenHeader("Meus cartões", "$languageName · ${deck.cards.size} no baralho", onBack) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    deck.front,
                    viewModel::onFront,
                    Modifier.fillMaxWidth(),
                    label = { Text("Em ${languageName.lowercase()}") },
                )
                OutlinedTextField(deck.back, viewModel::onBack, Modifier.fillMaxWidth(), label = { Text("Em português") })
                deck.error?.let { Text(it, color = SotaqueColors.Danger, style = MaterialTheme.typography.labelMedium) }
                SqButton("Criar cartão", viewModel::add)
            }
        }
        if (deck.cards.isEmpty()) {
            item { TicoSays("Baralho vazio. Abra uma lição ou escreva o primeiro cartão aqui.") }
        }
        items(deck.cards, key = { it.id }) { card ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .background(SotaqueColors.Surface, MaterialTheme.shapes.medium)
                    .border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.medium)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SpeakButton(card.front, code)
                Column(Modifier.weight(1f)) {
                    Text(card.front, style = MaterialTheme.typography.titleMedium)
                    Text(card.back, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
                }
                TextButton(onClick = { viewModel.delete(card) }) { Text("✕", color = SotaqueColors.Danger) }
            }
        }
    }
}
