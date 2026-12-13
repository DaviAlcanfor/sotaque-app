package app.sotaque.feature.placement

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.Loadable
import app.sotaque.core.PlacementAnswers
import app.sotaque.core.PlacementResult
import app.sotaque.core.PlacementTest
import app.sotaque.core.load
import app.sotaque.core.rememberVoiceRecorder
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.ExerciseBar
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.ProgressTrack
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.TicoSays
import app.sotaque.designsystem.solidEdge
import app.sotaque.designsystem.tappable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** O teste em andamento. `step` anda pelas perguntas de marcar, depois a escrita, depois cada frase falada. */
data class PlacementState(
    val test: PlacementTest,
    val step: Int = 0,
    val reading: List<String> = emptyList(),
    val vocabulary: List<String> = emptyList(),
    val writing: List<String> = List(test.writing.size) { "" },
    val speaking: List<Int> = emptyList(),
    val heard: String? = null, // o que o app entendeu da última frase
    val busy: Boolean = false,
    val error: String? = null,
    val result: PlacementResult? = null,
) {
    val writingStep: Int get() = test.choices.size
    val speakingIndex: Int get() = step - writingStep - 1
    val total: Int get() = test.choices.size + 1 + test.speaking.size
}

class PlacementViewModel(private val api: CoreApi, private val languageCode: String) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<PlacementState>>(Loadable.Loading)
    val state: StateFlow<Loadable<PlacementState>> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = Loadable.Loading
        viewModelScope.launch { _state.value = load { PlacementState(api.placementTest(languageCode)) } }
    }

    fun choose(option: String) = edit { state ->
        val question = state.test.choices.getOrNull(state.step) ?: return@edit state
        val next = state.copy(step = state.step + 1)
        if (question.area == "reading") next.copy(reading = state.reading + option) else next.copy(vocabulary = state.vocabulary + option)
    }

    fun write(index: Int, text: String) = edit { it.copy(writing = it.writing.toMutableList().apply { set(index, text.take(200)) }) }

    fun finishWriting() = edit { it.copy(step = it.writingStep + 1) }

    fun speak(audio: ByteArray) {
        val current = loaded() ?: return
        if (current.busy) return
        edit { it.copy(busy = true, error = null, heard = null) }
        viewModelScope.launch {
            when (val graded = load { api.gradeSpeaking(languageCode, current.speakingIndex, audio) }) {
                is Loadable.Loaded -> advance(graded.value.score, graded.value.heard)
                is Loadable.Failed -> edit { it.copy(busy = false, error = graded.message) }
                Loadable.Loading -> Unit
            }
        }
    }

    /** Sem microfone ou sem vontade: a frase vale zero. */
    fun skipSpeaking() {
        if (loaded()?.busy == false) advance(0, null)
    }

    private fun advance(score: Int, heard: String?) {
        edit { it.copy(step = it.step + 1, speaking = it.speaking + score, heard = heard, busy = false, error = null) }
        if (loaded()?.let { it.step >= it.total } == true) submit()
    }

    fun submit() {
        val current = loaded() ?: return
        edit { it.copy(busy = true, error = null) }
        val answers = PlacementAnswers(current.reading, current.vocabulary, current.writing, current.speaking)
        viewModelScope.launch {
            when (val result = load { api.submitPlacement(languageCode, answers) }) {
                is Loadable.Loaded -> edit { it.copy(busy = false, result = result.value) }
                is Loadable.Failed -> edit { it.copy(busy = false, error = result.message) }
                Loadable.Loading -> Unit
            }
        }
    }

    private fun loaded() = (_state.value as? Loadable.Loaded)?.value

    private fun edit(change: (PlacementState) -> PlacementState) {
        _state.update { if (it is Loadable.Loaded) Loadable.Loaded(change(it.value)) else it }
    }
}

private val AREAS = listOf("reading" to "Leitura", "vocabulary" to "Vocabulário", "writing" to "Escrita", "speaking" to "Pronúncia")

@Composable
fun PlacementScreen(viewModel: PlacementViewModel, languageName: String, onClose: () -> Unit, onDone: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val content = state) {
        Loadable.Loading -> LoadingScreen()
        is Loadable.Failed -> ErrorScreen(content.message, viewModel::refresh)
        is Loadable.Loaded -> PlacementContent(content.value, languageName, viewModel, onClose, onDone)
    }
}

@Composable
private fun PlacementContent(state: PlacementState, languageName: String, viewModel: PlacementViewModel, onClose: () -> Unit, onDone: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().navigationBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        state.result?.let {
            Result(it, onDone)
            return@Column
        }
        ExerciseBar(onClose, "${minOf(state.step + 1, state.total)}/${state.total}", progress = state.step / state.total.toFloat())

        val question = state.test.choices.getOrNull(state.step)
        when {
            question != null -> {
                Text(AREAS.first { it.first == question.area }.second, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
                if (question.text.isNotBlank()) Text(question.text, style = MaterialTheme.typography.headlineSmall)
                Text(question.question, style = MaterialTheme.typography.titleMedium)
                question.options.forEach { option ->
                    Text(
                        option,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .tappable { viewModel.choose(option) }
                            .solidEdge(SotaqueColors.Line, 16.dp)
                            .background(SotaqueColors.Surface, MaterialTheme.shapes.medium)
                            .border(2.dp, SotaqueColors.LineStrong, MaterialTheme.shapes.medium)
                            .padding(16.dp),
                    )
                }
                TextButton(onClick = { viewModel.choose("") }) { Text("Não sei", color = SotaqueColors.InkMuted) }
            }
            state.step == state.writingStep -> {
                Text("Escrita", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
                Text("Escreva em ${languageName.lowercase()}. Deixe em branco o que não souber.", style = MaterialTheme.typography.titleMedium)
                state.test.writing.forEachIndexed { i, sentence ->
                    OutlinedTextField(state.writing[i], { viewModel.write(i, it) }, Modifier.fillMaxWidth(), label = { Text(sentence) })
                }
                SqButton("Continuar", viewModel::finishWriting)
            }
            state.speakingIndex in state.test.speaking.indices -> Speaking(state, viewModel)
            else -> {
                TicoSays(if (state.busy) "Corrigindo o seu teste…" else "Não consegui corrigir agora.")
                state.error?.let { Text(it, color = SotaqueColors.Danger) }
                if (!state.busy) SqButton("Tentar de novo", viewModel::submit)
            }
        }
    }
}

@Composable
private fun Speaking(state: PlacementState, viewModel: PlacementViewModel) {
    val recorder = rememberVoiceRecorder()
    var recording by remember(state.step) { mutableStateOf(false) }
    Text("Pronúncia", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
    Text("Leia em voz alta:", style = MaterialTheme.typography.titleMedium)
    Text(state.test.speaking[state.speakingIndex], style = MaterialTheme.typography.displaySmall)
    state.heard?.takeIf { it.isNotBlank() }?.let {
        Text("Na anterior entendi: \"$it\"", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
    }
    state.error?.let { Text(it, color = SotaqueColors.Danger) }
    SqButton(
        when {
            state.busy -> "Ouvindo…"
            recording -> "■ Parar e enviar"
            else -> "Gravar"
        },
        onClick = {
            if (recording) {
                recording = false
                recorder.stop()?.let(viewModel::speak)
            } else {
                recording = recorder.start()
            }
        },
        kind = if (recording) ButtonKind.Accent else ButtonKind.Primary,
        enabled = !state.busy,
    )
    TextButton(onClick = viewModel::skipSpeaking, enabled = !state.busy) { Text("Pular esta frase", color = SotaqueColors.InkMuted) }
}

@Composable
private fun Result(result: PlacementResult, onDone: () -> Unit) {
    TicoSays("Pronto! Pelo teste, comece no ${result.level}. Dá para refazer quando quiser.")
    AREAS.forEach { (key, label) ->
        val score = result.scores[key] ?: 0
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row {
                Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Text("$score%", style = MaterialTheme.typography.labelLarge)
            }
            ProgressTrack(score / 100f)
        }
    }
    Text(
        "A nota de pronúncia só mede se deu para entender o que você falou, não o sotaque.",
        style = MaterialTheme.typography.labelMedium,
        color = SotaqueColors.InkMuted,
    )
    SqButton("Começar a estudar", onDone)
}
