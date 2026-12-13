package app.sotaque.feature.builder

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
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
import app.sotaque.designsystem.FinishScreen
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
import app.sotaque.feature.lesson.buildable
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
    val tray: List<Piece> = emptyList(), // todas as peças, embaralhadas; as que estão em [answer] aparecem como lugar vazio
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
                val sentences = lesson.expressions.filter { buildable(it, lesson) }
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

    /** A peça vai para a resposta; no banco fica o lugar vazio dela, então nada pula de lugar. */
    fun add(piece: Piece) = edit { if (it.result != null || piece in it.answer) it else it.copy(answer = it.answer + piece) }

    fun remove(piece: Piece) = edit { if (it.result != null) it else it.copy(answer = it.answer - piece) }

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
        is Loadable.Loaded -> BuilderContent(content.value, viewModel, onClose, onFinished ?: onClose, finishLabel, summary = onFinished == null)
    }
}

@Composable
private fun BuilderContent(
    round: BuildRound,
    viewModel: BuilderViewModel,
    onClose: () -> Unit,
    onFinished: () -> Unit,
    finishLabel: String,
    summary: Boolean,
) {
    val effects = LocalEffects.current
    val sentence = round.current
    val total = round.sentences.size

    // Dentro da lição, a última frase já leva à etapa seguinte: a festa fica para o fim da lição.
    if (sentence == null && !summary) {
        LaunchedEffect(Unit) { onFinished() }
        return
    }
    if (sentence == null) {
        FinishScreen(
            title = if (round.correct == total) "Todas certinhas!" else "Frases montadas",
            message = "${round.correct} de $total frases montadas na primeira tentativa.",
            primaryLabel = finishLabel,
            onPrimary = onFinished,
        )
        return
    }

    // Acertou: a resposta dá um pulinho. Errou: treme. Sem movimento se o aparelho pediu.
    val bounce = remember { Animatable(1f) }
    val shake = remember { Animatable(0f) }
    LaunchedEffect(round.result, round.index) {
        bounce.snapTo(1f)
        shake.snapTo(0f)
        if (effects.reduceMotion) return@LaunchedEffect
        when (round.result) {
            true -> {
                bounce.animateTo(1.06f, tween(120))
                bounce.animateTo(1f, spring(dampingRatio = .3f))
            }
            false -> {
                repeat(3) {
                    shake.animateTo(12f, tween(45))
                    shake.animateTo(-12f, tween(45))
                }
                shake.animateTo(0f, tween(45))
            }
            null -> Unit
        }
    }

    Column(Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().navigationBarsPadding()) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            ExerciseBar(onClose, "${round.index + 1}/$total", progress = round.index / total.toFloat())
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Text("Monte a frase", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            TicoSays(sentence.translation)

            val direction = if (round.languageCode == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                AnswerArea(
                    round,
                    Modifier.graphicsLayer {
                        scaleX = bounce.value
                        scaleY = bounce.value
                        translationX = shake.value
                    },
                    onRemove = viewModel::remove,
                )
                // O banco: cada peça deixa o lugar vazio quando sai, então as outras não pulam.
                FlowRow(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    round.tray.forEach { piece ->
                        key(piece.id) {
                            if (piece in round.answer) {
                                PieceView(piece, round.languageCode, ghost = true) {}
                            } else {
                                PieceView(piece, round.languageCode) {
                                    effects.speak(piece.text, round.languageCode)
                                    viewModel.add(piece)
                                }
                            }
                        }
                    }
                }
            }
        }

        val result = round.result
        if (result == null) {
            Box(Modifier.padding(16.dp)) {
                SqButton(
                    "Conferir",
                    onClick = {
                        val right = round.answer.map { it.text } == pieces(sentence, round.languageCode)
                        effects.play(if (right) Sfx.Correct else Sfx.Wrong)
                        viewModel.check()
                    },
                    enabled = round.answer.isNotEmpty(),
                )
            }
        } else {
            ResultPanel(result, sentence, round.languageCode, viewModel::next)
        }
    }
}

/** Onde a frase vai sendo montada: duas linhas pautadas, como num caderno. */
@Composable
private fun AnswerArea(round: BuildRound, modifier: Modifier, onRemove: (Piece) -> Unit) {
    val line = SotaqueColors.LineStrong
    FlowRow(
        modifier
            .fillMaxWidth()
            .heightIn(min = 132.dp)
            .drawBehind {
                // Uma linha embaixo de cada fileira de peças (cada fileira tem ~66 dp).
                val row = 66.dp.toPx()
                var y = row
                while (y <= size.height + 1f) {
                    drawLine(line.copy(alpha = .45f), Offset(0f, y), Offset(size.width, y), strokeWidth = 2.dp.toPx())
                    y += row
                }
            }
            .padding(top = 8.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        round.answer.forEach { piece ->
            key(piece.id) { PieceView(piece, round.languageCode, appear = true) { onRemove(piece) } }
        }
    }
}

/** O painel de baixo depois de conferir: verde no acerto, vermelho no erro, com a frase certa e o som. */
@Composable
private fun ResultPanel(right: Boolean, sentence: Expression, languageCode: String, onNext: () -> Unit) {
    val strong = if (right) SotaqueColors.Success else SotaqueColors.Danger
    Column(
        Modifier
            .fillMaxWidth()
            .background(if (right) SotaqueColors.SuccessSoft else SotaqueColors.DangerSoft, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .padding(20.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(if (right) "✓ Isso aí!" else "✕ Quase! O certo é:", style = MaterialTheme.typography.titleLarge, color = strong)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(sentence.text, style = MaterialTheme.typography.titleMedium, color = SotaqueColors.Ink)
                if (sentence.romanization.isNotBlank()) Text(sentence.romanization, style = MaterialTheme.typography.labelLarge, color = strong)
            }
            SpeakButton(sentence.text, languageCode)
        }
        if (sentence.blocks.isNotEmpty()) GrammarBlocks(sentence.blocks, languageCode)
        SqButton("Continuar", onNext, kind = if (right) ButtonKind.Primary else ButtonKind.Accent)
    }
}

/**
 * Pecinha com a cor da função dela (sujeito azul, verbo vermelho...). [ghost] é o lugar vazio
 * que fica no banco; [appear] faz a peça entrar na resposta com um pulinho.
 */
@Composable
private fun PieceView(piece: Piece, languageCode: String, ghost: Boolean = false, appear: Boolean = false, onClick: () -> Unit) {
    val style = piece.role?.let(::roleStyle)
    val shape = RoundedCornerShape(12.dp)
    val text = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    val still = LocalEffects.current.reduceMotion
    val grow = remember { Animatable(if (appear && !still) 0.6f else 1f) }
    LaunchedEffect(Unit) { if (grow.value < 1f) grow.animateTo(1f, spring(dampingRatio = .45f, stiffness = Spring.StiffnessMediumLow)) }

    val look = if (ghost) {
        Modifier.background(SotaqueColors.SurfaceSunk, shape)
    } else {
        Modifier
            .tappable(onClick = onClick)
            .solidEdge(style?.strong ?: SotaqueColors.LineStrong, 12.dp)
            .background(style?.soft ?: Color.White, shape)
            .border(2.dp, style?.strong ?: SotaqueColors.LineStrong, shape)
    }
    Column(
        Modifier
            .padding(bottom = 4.dp) // espaço para a borda de baixo (o "degrau") não ser cortada
            .graphicsLayer {
                scaleX = grow.value
                scaleY = grow.value
                alpha = ((grow.value - .6f) / .4f).coerceIn(0f, 1f)
            }
            .then(look)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .alpha(if (ghost) 0f else 1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(piece.text, style = if (languageCode == "ar") text.copy(fontFamily = arabicFamily()) else text)
        // Pinyin ou transliteração por baixo, para o aluno ligar o caractere ao som.
        if (piece.romanization.isNotBlank()) {
            Text(piece.romanization, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
        }
    }
}
