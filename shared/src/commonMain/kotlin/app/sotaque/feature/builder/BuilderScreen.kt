package app.sotaque.feature.builder

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.core.Expression
import app.sotaque.core.LocalEffects
import app.sotaque.core.Loadable
import app.sotaque.core.Sfx
import app.sotaque.core.load
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.ExerciseBar
import app.sotaque.designsystem.GrammarBlocks
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SpeakButton
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.TicoSays
import app.sotaque.designsystem.arabicFamily
import app.sotaque.designsystem.roleStyle
import app.sotaque.designsystem.solidEdge
import app.sotaque.designsystem.tappable
import app.sotaque.feature.lesson.pieces
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Uma pecinha; `id` separa duas palavras iguais na mesma frase. [romanization] é o pinyin ou a transliteração, quando o conteúdo tem. */
data class Piece(val id: Int, val text: String, val role: String?, val romanization: String = "")

data class BuildRound(
    val languageCode: String,
    val sentences: List<Expression>,
    val index: Int = 0,
    val tray: List<Piece> = emptyList(),
    val answer: List<Piece> = emptyList(),
    val result: Boolean? = null, // null enquanto não conferiu
    val correct: Int = 0,
) {
    val current: Expression? get() = sentences.getOrNull(index)
}

/** Montar a frase: a tradução em cima, as pecinhas embaralhadas embaixo. */
class BuilderViewModel(private val api: CoreApi, private val lessonId: Int, private val random: Random = Random) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<BuildRound>>(Loadable.Loading)
    val state: StateFlow<Loadable<BuildRound>> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = Loadable.Loading
        viewModelScope.launch {
            _state.value = load {
                val lesson = api.lesson(lessonId)
                val code = lesson.language.code
                val sentences = lesson.expressions.filter { pieces(it, code).size > 1 }
                deal(BuildRound(code, sentences))
            }
        }
    }

    private fun deal(round: BuildRound): BuildRound {
        val sentence = round.current ?: return round.copy(tray = emptyList(), answer = emptyList(), result = null)
        val texts = pieces(sentence, round.languageCode)
        val all = texts.mapIndexed { i, text ->
            val block = sentence.blocks.getOrNull(i)
            Piece(i, text, block?.role, block?.romanization.orEmpty())
        }
        var mixed = all.shuffled(random)
        // Embaralhar pode devolver a ordem certa: aí roda uma casa.
        if (mixed.map { it.text } == texts) mixed = mixed.drop(1) + mixed.first()
        return round.copy(tray = mixed, answer = emptyList(), result = null)
    }

    fun add(piece: Piece) = edit { if (it.result != null) it else it.copy(tray = it.tray - piece, answer = it.answer + piece) }

    fun remove(piece: Piece) = edit { if (it.result != null) it else it.copy(tray = it.tray + piece, answer = it.answer - piece) }

    fun check() = edit { round ->
        val sentence = round.current ?: return@edit round
        if (round.result != null) return@edit round
        val right = round.answer.map { it.text } == pieces(sentence, round.languageCode)
        round.copy(result = right, correct = round.correct + if (right) 1 else 0)
    }

    fun next() = edit { deal(it.copy(index = it.index + 1)) }

    private fun edit(change: (BuildRound) -> BuildRound) {
        val current = _state.value
        if (current is Loadable.Loaded) _state.value = Loadable.Loaded(change(current.value))
    }
}

@Composable
fun BuilderScreen(viewModel: BuilderViewModel, onClose: () -> Unit, onFinished: (() -> Unit)? = null, finishLabel: String = "Voltar") {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val content = state) {
        Loadable.Loading -> LoadingScreen()
        is Loadable.Failed -> ErrorScreen(content.message, viewModel::refresh)
        is Loadable.Loaded -> BuilderContent(content.value, viewModel, onClose, onFinished ?: onClose, finishLabel)
    }
}

@Composable
private fun BuilderContent(round: BuildRound, viewModel: BuilderViewModel, onClose: () -> Unit, onFinished: () -> Unit, finishLabel: String) {
    val effects = LocalEffects.current
    val sentence = round.current
    // Acertou: a resposta dá um pulinho. Errou: treme. Sem movimento se o aparelho pediu.
    val bounce = remember { Animatable(1f) }
    val shake = remember { Animatable(0f) }
    LaunchedEffect(round.result, round.index) {
        bounce.snapTo(1f)
        shake.snapTo(0f)
        if (effects.reduceMotion) return@LaunchedEffect
        when (round.result) {
            true -> {
                bounce.animateTo(1.04f, tween(120))
                bounce.animateTo(1f, spring(dampingRatio = .3f))
            }
            false -> {
                repeat(3) {
                    shake.animateTo(10f, tween(45))
                    shake.animateTo(-10f, tween(45))
                }
                shake.animateTo(0f, tween(45))
            }
            null -> Unit
        }
    }
    Column(
        Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().navigationBarsPadding().padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val total = round.sentences.size
        ExerciseBar(onClose, "${minOf(round.index + 1, total)}/$total", progress = if (total == 0) 1f else round.index / total.toFloat())

        if (sentence == null) {
            TicoSays("Pronto! ${round.correct} de $total frases montadas certinho.")
            SqButton(finishLabel, onFinished)
            return@Column
        }

        Text("Monte a frase", style = MaterialTheme.typography.headlineMedium)
        Text(sentence.translation, style = MaterialTheme.typography.bodyLarge)

        val direction = if (round.languageCode == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            // O espaço da resposta.
            FlowRow(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp)
                    .graphicsLayer {
                        scaleX = bounce.value
                        scaleY = bounce.value
                        translationX = shake.value
                    }
                    .background(SotaqueColors.SurfaceSunk, MaterialTheme.shapes.large)
                    .animateContentSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                round.answer.forEach { PieceView(it, round.languageCode) { viewModel.remove(it) } }
            }
            FlowRow(
                Modifier.fillMaxWidth().animateContentSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                round.tray.forEach { piece ->
                    PieceView(piece, round.languageCode) {
                        effects.speak(piece.text, round.languageCode)
                        viewModel.add(piece)
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f, fill = false))
        val result = round.result
        if (result == null) {
            SqButton(
                "Conferir",
                onClick = {
                    val right = round.answer.map { it.text } == pieces(sentence, round.languageCode)
                    effects.play(if (right) Sfx.Correct else Sfx.Wrong)
                    viewModel.check()
                },
                enabled = round.answer.isNotEmpty(),
            )
        } else {
            Text(
                if (result) "✓ Isso!" else "✕ Quase! O certo é:",
                style = MaterialTheme.typography.titleMedium,
                color = if (result) SotaqueColors.Success else SotaqueColors.Danger,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(sentence.text, style = MaterialTheme.typography.headlineSmall)
                if (sentence.romanization.isNotBlank()) Text(sentence.romanization, color = SotaqueColors.Success)
                SpeakButton(sentence.text, round.languageCode)
                if (sentence.blocks.isNotEmpty()) GrammarBlocks(sentence.blocks, round.languageCode)
            }
            SqButton("Continuar", viewModel::next, kind = ButtonKind.Accent)
        }
    }
}

/** Pecinha com a cor da função dela (sujeito azul, verbo vermelho...). */
@Composable
private fun PieceView(piece: Piece, languageCode: String, onClick: () -> Unit) {
    val style = piece.role?.let(::roleStyle)
    val shape = RoundedCornerShape(12.dp)
    val text = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    Column(
        Modifier
            .tappable(onClick = onClick)
            .solidEdge(style?.strong ?: SotaqueColors.LineStrong, 12.dp)
            .background(style?.soft ?: Color.White, shape)
            .border(2.dp, style?.strong ?: SotaqueColors.LineStrong, shape)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(piece.text, style = if (languageCode == "ar") text.copy(fontFamily = arabicFamily()) else text)
        // Pinyin ou transliteração por baixo, para o aluno ligar o caractere ao som.
        if (piece.romanization.isNotBlank()) {
            Text(piece.romanization, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
        }
    }
}
