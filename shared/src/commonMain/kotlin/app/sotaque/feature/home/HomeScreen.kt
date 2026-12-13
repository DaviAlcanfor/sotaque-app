package app.sotaque.feature.home

import androidx.compose.foundation.layout.FlowRow
import app.sotaque.designsystem.StreakPill
import app.sotaque.designsystem.tappable
import app.sotaque.resources.Res
import app.sotaque.resources.ic_flame
import app.sotaque.resources.ic_grammar
import app.sotaque.resources.ic_school
import app.sotaque.resources.ic_sound
import app.sotaque.resources.ic_vocab
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.Loadable
import app.sotaque.core.Route
import app.sotaque.core.tabRoute
import app.sotaque.designsystem.ArabicText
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

/** Home = aba "Conversar" (referência `Main`): cabeçalho verde com o convite do dia, tópicos e a barra. */
@Composable
private fun HomeContentView(content: HomeContent, actions: HomeActions) {
    val language = content.language
    val chat = Route.Chat(language.code, language.name, language.tutorName, content.level, withMission = content.mission != null)
    val topics = topics(content)
    val openSections = remember { mutableStateMapOf<String, Boolean>() }

    Column(Modifier.fillMaxSize().background(SotaqueColors.Background)) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                HomeHeader(content, actions.onChangeLanguage, onStart = { actions.onPractice(chat) })
            }

            item(span = { GridItemSpan(maxLineSpan) }) { Shortcuts(content, actions) }

            if (content.lessons.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    TicoSays(
                        "Ainda não tem lição de ${language.name.lowercase()}. ${language.tutorName} está preparando!",
                        Modifier.padding(horizontal = 20.dp),
                    )
                }
            }

            topics.groupBy { it.section }.forEach { (section, list) ->
                // Só a primeira seção começa aberta; as outras abrem quando o aluno toca.
                val open = openSections[section] ?: (section == topics.firstOrNull()?.section)
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionHeader(section, open, onToggle = { openSections[section] = !open })
                }
                if (open) {
                    items(list.size) { i ->
                        val topic = list[i]
                        TopicCard(
                            topic,
                            // As colunas ficam com 20 dp até a borda, como na referência.
                            Modifier.padding(start = if (i % 2 == 0) 20.dp else 0.dp, end = if (i % 2 == 1) 20.dp else 0.dp),
                            onClick = {
                                topic.lessonId?.let(actions.onOpenLesson)
                                    ?: actions.onPractice(Route.AlphabetTrack(language.code, language.name, language.tutorName))
                            },
                        )
                    }
                }
            }
        }

        TabBar(Tab.Conversar, onSelect = { tab ->
            if (tab != Tab.Conversar) actions.onTab(tabRoute(tab, language.code, language.name, language.tutorName, content.level))
        })
    }
}

/** Cabeçalho de seção que abre e fecha; o leitor de tela anuncia o estado e que é um botão. */
@Composable
private fun SectionHeader(title: String, open: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(start = 20.dp, end = 20.dp, top = 10.dp)
            .semantics { stateDescription = if (open) "aberta" else "fechada" }
            .clickable(role = Role.Button, onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
        Text(if (open) "▴" else "▾", style = MaterialTheme.typography.titleMedium, color = SotaqueColors.InkMuted)
    }
}

@Composable
private fun HomeHeader(content: HomeContent, onChangeLanguage: () -> Unit, onStart: () -> Unit) {
    val language = content.language
    Column(
        Modifier
            .fillMaxWidth()
            .background(SotaqueColors.Floresta, RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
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
            modifier = Modifier.padding(top = 22.dp, bottom = 2.dp),
        )
        Text("Bora conversar?", style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp, lineHeight = 44.sp), color = SotaqueColors.Creme)

        // Sem missão (ainda carregando ou o tutor fora), o convite do dia é a conversa.
        Row(
            Modifier
                .padding(top = 18.dp)
                .fillMaxWidth()
                .background(SotaqueColors.Creme.copy(alpha = .08f), MaterialTheme.shapes.medium)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                val mission = content.mission
                val label = when {
                    mission == null -> "Para hoje"
                    mission.completed -> "Missão concluída ✓"
                    else -> "Missão de hoje"
                }
                Text(label, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.Salvia)
                Text(mission?.title ?: "Converse com ${language.tutorName}", style = MaterialTheme.typography.labelLarge, color = SotaqueColors.Creme)
            }
            SqButton("Começar", onStart, Modifier.width(120.dp), kind = ButtonKind.Accent)
        }
    }
}

/** O que se usa todo dia, além da conversa: revisar, o baralho e a biblioteca. O teste de nível fica no Perfil. */
@Composable
private fun Shortcuts(content: HomeContent, actions: HomeActions) {
    val language = content.language
    val shortcuts = buildList {
        add(Triple("Revisão geral", Res.drawable.ic_flame, Route.Review() as Route))
        add(Triple("Meus cartões", Res.drawable.ic_vocab, Route.Deck(language.code, language.name)))
        if (language.writingSystem == "different_alphabet") {
            add(Triple("Biblioteca", Res.drawable.ic_school, Route.Library(language.code, language.name)))
        }
    }
    FlowRow(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        maxItemsInEachRow = 2,
    ) {
        shortcuts.forEach { (label, icon, route) ->
            Row(
                Modifier
                    .weight(1f)
                    .tappable { actions.onPractice(route) }
                    .solidEdge(SotaqueColors.MostardaEdge, 16.dp)
                    .background(SotaqueColors.MostardaSoft, MaterialTheme.shapes.medium)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PixelImage(icon, 28.dp)
                Text(label, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Um cartão de tópico: lição do catálogo ou a trilha de letras, caracteres ou sons. */
internal data class Topic(
    val title: String,
    val meta: String,
    val lessonId: Int?,
    val art: DrawableResource?,
    val glyphs: String?,
    val section: String = "Frases",
)

private const val TRAIL = "Alfabeto e sons"

internal fun topics(content: HomeContent): List<Topic> = buildList {
    add(
        when (content.language.code) {
            "ar" -> Topic("Alfabeto", "3 letras por lição", null, null, "ا ب", TRAIL)
            "zh" -> Topic("Caracteres", "3 caracteres por lição", null, null, "你好", TRAIL)
            else -> Topic("Sons e letras", "como se lê", null, Res.drawable.ic_sound, null, TRAIL)
        },
    )
    val kinds = listOf("phrases" to "Frases", "vocabulary" to "Vocabulário", "grammar" to "Gramática")
    kinds.forEach { (kind, section) ->
        content.lessons.filter { it.kind == kind }.forEach { lesson ->
            val saved = content.progress[lesson.id]?.let { " · ${it.saved} de ${it.total} salvas" }.orEmpty()
            val art = when (kind) {
                "vocabulary" -> Res.drawable.ic_vocab
                "grammar" -> Res.drawable.ic_grammar
                else -> lessonIcon(lesson.slug)
            }
            add(Topic(lesson.title, lesson.level + saved, lesson.id, art, null, section))
        }
    }
}

@Composable
private fun TopicCard(topic: Topic, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .tappable(onClick = onClick)
            .solidEdge(SotaqueColors.Line, 28.dp, depth = 2.dp)
            .background(SotaqueColors.Surface, MaterialTheme.shapes.large)
            .border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.large)
            .padding(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(64.dp).background(SotaqueColors.MostardaSoft, CircleShape), contentAlignment = Alignment.Center) {
                when {
                    topic.glyphs != null && topic.glyphs.any { it in '؀'..'ۿ' } ->
                        ArabicText(topic.glyphs, MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp))
                    topic.glyphs != null -> Text(topic.glyphs, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp))
                    topic.art != null -> PixelImage(topic.art, 48.dp)
                }
            }
            Column {
                Text(topic.title, style = MaterialTheme.typography.titleMedium)
                Text(topic.meta, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
            }
        }
        Box(
            Modifier.align(Alignment.TopEnd).size(32.dp).border(2.dp, SotaqueColors.Line, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text("›", style = MaterialTheme.typography.labelLarge) }
    }
}
