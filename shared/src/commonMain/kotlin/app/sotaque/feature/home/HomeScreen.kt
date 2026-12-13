package app.sotaque.feature.home

import app.sotaque.designsystem.StreakPill
import app.sotaque.designsystem.tappable
import app.sotaque.resources.Res
import app.sotaque.resources.ic_grammar
import app.sotaque.resources.ic_games
import app.sotaque.resources.ic_vocab
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import app.sotaque.core.LocalEffects
import app.sotaque.designsystem.grammarKeyForm
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.itemsIndexed
import app.sotaque.core.LessonSummary
import app.sotaque.designsystem.ArabicText
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.Loadable
import app.sotaque.core.Route
import app.sotaque.core.tabRoute
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.CircleArt
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.PixelImage
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.Tab
import app.sotaque.designsystem.TabBar
import app.sotaque.designsystem.TicoSays
import app.sotaque.designsystem.languageArt
import app.sotaque.designsystem.lessonIcon
import app.sotaque.designsystem.solidEdge
import org.jetbrains.compose.resources.DrawableResource

data class HomeActions(
    val onOpenLesson: (Int) -> Unit,
    val onPractice: (Route) -> Unit,
    val onChangeLanguage: () -> Unit,
    val onTab: (Route) -> Unit,
    val onLoggedOut: () -> Unit,
)

@Composable
fun HomeScreen(viewModel: HomeViewModel, actions: HomeActions) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose {}
    }

    when (val content = state) {
        Loadable.Loading -> LoadingScreen()
        is Loadable.Failed -> if (content.sessionExpired) {
            LaunchedEffect(Unit) { actions.onLoggedOut() }
        } else {
            ErrorScreen(content.message, viewModel::refresh)
        }
        is Loadable.Loaded -> HomeContentView(content.value, actions)
    }
}

/** Home = aba "Aprender": cabeçalho curto, a próxima lição e os tópicos, cada um uma trilha de lições. */
@Composable
private fun HomeContentView(content: HomeContent, actions: HomeActions) {
    val language = content.language
    val sections = topics(content).groupBy { it.section }
    val next = topics(content).firstOrNull { !it.done }
    val openSections = remember { mutableStateMapOf<String, Boolean>() }

    Column(Modifier.fillMaxSize().background(SotaqueColors.Background)) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
            item { HomeHeader(content, actions.onChangeLanguage) }

            if (content.lessons.isEmpty()) {
                item {
                    TicoSays(
                        "Ainda não tem lição de ${language.name.lowercase()}. ${language.tutorName} está preparando!",
                        Modifier.padding(20.dp),
                    )
                }
            }

            next?.let { topic ->
                item { ContinueCard(topic, content.lessons.any { content.progress[it.id]?.saved?.let { saved -> saved > 0 } == true }) { actions.onOpenLesson(topic.lessonId) } }
            }
            item { Shortcut(Res.drawable.ic_games, "Do que você curte", "Palavras, criadores, músicas e séries") { actions.onPractice(Route.Discover(language.code, language.name)) } }
            item { Shortcut(Res.drawable.ic_vocab, "Meus cartões") { actions.onPractice(Route.Deck(language.code, language.name)) } }

            sections.forEach { (section, list) ->
                // Só a primeira seção começa aberta; as outras abrem quando o aluno toca.
                val open = openSections[section] ?: (section == sections.keys.first())
                item(key = "section-$section") {
                    SectionHeader(section, open, "${list.count { it.done }} de ${list.size} feitas", onToggle = { openSections[section] = !open })
                }
                if (open) {
                    itemsIndexed(list, key = { _, topic -> topic.lessonId }) { i, topic ->
                        LessonNode(topic, index = i, highlight = topic == next) { actions.onOpenLesson(topic.lessonId) }
                    }
                }
            }
        }

        TabBar(Tab.Aprender, onSelect = { tab ->
            if (tab != Tab.Aprender) actions.onTab(tabRoute(tab, language.code, language.name, language.tutorName, content.level))
        })
    }
}

/** Cabeçalho de seção que abre e fecha; o leitor de tela anuncia o estado e que é um botão. */
@Composable
private fun SectionHeader(title: String, open: Boolean, count: String, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(start = 20.dp, end = 20.dp, top = 14.dp)
            .semantics { stateDescription = if (open) "aberta" else "fechada" }
            .clickable(role = Role.Button, onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            Text(count, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
        }
        Text(if (open) "▴" else "▾", style = MaterialTheme.typography.titleMedium, color = SotaqueColors.InkMuted)
    }
}

@Composable
private fun HomeHeader(content: HomeContent, onChangeLanguage: () -> Unit) {
    val language = content.language
    Column(
        Modifier
            .fillMaxWidth()
            .background(SotaqueColors.Floresta, RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .border(2.dp, SotaqueColors.Creme.copy(alpha = .35f), CircleShape)
                    .clickable(onClick = onChangeLanguage)
                    .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                languageArt(language.code)?.let { CircleArt(it.flag, 28.dp, pixelated = false) }
                Text(language.name, color = SotaqueColors.Creme, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.weight(1f))
            StreakPill(content.streakDays)
        }

        Text(
            if (content.firstName.isBlank()) "Olá!" else "Olá, ${content.firstName}",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
            color = SotaqueColors.Salvia,
            modifier = Modifier.padding(top = 20.dp, bottom = 2.dp),
        )
        Text("O que vamos aprender hoje?", style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, lineHeight = 38.sp), color = SotaqueColors.Creme)
    }
}

/** A próxima lição do caminho: um toque e o aluno continua de onde parou. */
@Composable
private fun ContinueCard(topic: Topic, started: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .padding(start = 20.dp, end = 20.dp, top = 16.dp)
            .fillMaxWidth()
            .tappable(onClick = onClick)
            .solidEdge(SotaqueColors.MostardaEdge, 16.dp)
            .background(SotaqueColors.MostardaSoft, MaterialTheme.shapes.medium)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { NodeFace(topic, 36.dp) }
        Column(Modifier.weight(1f)) {
            Text(if (started) "Continuar" else "Próxima lição", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
            Text(topic.title, style = MaterialTheme.typography.titleMedium)
        }
        Text("›", style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun Shortcut(icon: DrawableResource, title: String, subtitle: String? = null, onClick: () -> Unit) {
    Row(
        Modifier
            .padding(start = 20.dp, end = 20.dp, top = 10.dp)
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .tappable(onClick = onClick)
            .solidEdge(SotaqueColors.Line, 16.dp, depth = 2.dp)
            .background(SotaqueColors.Surface, MaterialTheme.shapes.medium)
            .border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.medium)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PixelImage(icon, 28.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            subtitle?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted) }
        }
        Text("›", style = MaterialTheme.typography.titleMedium, color = SotaqueColors.InkMuted)
    }
}

/** Uma lição do caminho: [Topic.fraction] vira o anel em volta do círculo e ✓ quando termina. */
internal data class Topic(
    val title: String,
    val meta: String,
    val lessonId: Int,
    val art: DrawableResource?,
    val keyForm: String?,
    val section: String,
    val fraction: Float,
) {
    val done: Boolean get() = fraction >= 1f
}

/** As seções, na ordem em que aparecem; o core-api manda o tópico de cada lição. */
private val SECTIONS = listOf("dia-a-dia" to "Dia a dia", "situacoes" to "Situações", "vocabulario" to "Vocabulário", "gramatica" to "Gramática")

/** Core-api antigo não manda o tópico: o tipo da lição decide a seção. */
private fun sectionOf(lesson: LessonSummary): String {
    val topic = lesson.topic.ifBlank {
        when (lesson.kind) {
            "vocabulary" -> "vocabulario"
            "grammar" -> "gramatica"
            else -> "situacoes"
        }
    }
    return SECTIONS.firstOrNull { it.first == topic }?.second ?: "Dia a dia"
}

internal fun topics(content: HomeContent): List<Topic> {
    val order = SECTIONS.map { it.second }
    return content.lessons
        .map { lesson ->
            val progress = content.progress[lesson.id]
            val fraction = progress?.takeIf { it.total > 0 }?.let { it.saved / it.total.toFloat() } ?: 0f
            val meta = progress?.takeIf { it.saved > 0 }?.let { "${it.saved} de ${it.total} salvas" } ?: lesson.level
            val art = when (lesson.kind) {
                "grammar" -> Res.drawable.ic_grammar
                else -> lessonIcon(lesson.slug)
            }
            val keyForm = if (lesson.kind == "grammar") grammarKeyForm(content.language.code, lesson.slug) else null
            Topic(lesson.title, meta, lesson.id, art, keyForm, sectionOf(lesson), fraction)
        }
        .sortedBy { order.indexOf(it.section) } // estável: dentro de cada seção, a ordem do core-api
}

/** O miolo do círculo: a forma-chave da regra (texto) ou o ícone da lição. */
@Composable
private fun NodeFace(topic: Topic, iconSize: Dp) {
    val key = topic.keyForm
    when {
        key != null && key.any { it in '\u0600'..'\u06FF' } ->
            ArabicText(key, MaterialTheme.typography.titleLarge)
        key != null -> Text(key, style = MaterialTheme.typography.titleLarge.copy(fontSize = if (key.length > 4) 16.sp else 22.sp), maxLines = 1)
        topic.art != null -> PixelImage(topic.art, iconSize)
    }
}

/** Um nó da trilha: círculo com anel de progresso, em zigue-zague como no Duolingo. */
@Composable
private fun LessonNode(topic: Topic, index: Int, highlight: Boolean, onClick: () -> Unit) {
    val still = LocalEffects.current.reduceMotion
    // O anel enche da primeira vez que o nó aparece e de novo quando o aluno volta de uma lição.
    val ring = remember { Animatable(if (still) topic.fraction else 0f) }
    val appear = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(topic.fraction, still) {
        if (still) ring.snapTo(topic.fraction) else ring.animateTo(topic.fraction, tween(700))
    }
    LaunchedEffect(Unit) {
        if (!still) appear.animateTo(1f, tween(300, delayMillis = (index * 60).coerceAtMost(360)))
    }
    val sweep = ring.value
    val shift = when (index % 4) { 1 -> 44.dp; 3 -> (-44).dp; else -> 0.dp }
    val state = if (topic.done) "feita" else if (topic.fraction > 0f) "em andamento" else "nova"
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            // O zigue-zague empurra com margem (não com offset), para o texto longo nunca sair da tela.
            .padding(start = shift.coerceAtLeast(0.dp), end = (-shift).coerceAtLeast(0.dp))
            .graphicsLayer { alpha = appear.value; translationY = (1f - appear.value) * 16.dp.toPx() }
            .semantics(mergeDescendants = true) { contentDescription = "${topic.title}, $state. ${topic.meta}" }
            .tappable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (highlight) {
            Text(
                "Começar",
                style = MaterialTheme.typography.labelMedium,
                color = SotaqueColors.Floresta,
                modifier = Modifier.background(SotaqueColors.Mostarda, CircleShape).padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }
        Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(84.dp)) {
                val width = 6.dp.toPx()
                val inset = width / 2
                val arc = Size(size.width - width, size.height - width)
                drawArc(SotaqueColors.Line, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(width))
                if (sweep > 0f) {
                    drawArc(SotaqueColors.Success, -90f, 360f * sweep, false, Offset(inset, inset), arc, style = Stroke(width, cap = StrokeCap.Round))
                }
            }
            Box(
                Modifier.size(64.dp).background(if (topic.done) SotaqueColors.SuccessSoft else SotaqueColors.MostardaSoft, CircleShape),
                contentAlignment = Alignment.Center,
            ) { NodeFace(topic, 44.dp) }
            if (topic.done) {
                Text(
                    "✓",
                    style = MaterialTheme.typography.labelLarge,
                    color = SotaqueColors.Surface,
                    modifier = Modifier.align(Alignment.TopEnd).size(24.dp).background(SotaqueColors.Success, CircleShape).padding(top = 2.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
        Text(topic.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
        Text(topic.meta, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
    }
}
