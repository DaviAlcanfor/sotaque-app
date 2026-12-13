package app.sotaque.feature.home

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp), verticalAlignment = Alignment.Bottom) {
                    Text("Seus tópicos", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    Text(
                        if (topics.size == 1) "1 tópico" else "${topics.size} tópicos",
                        style = MaterialTheme.typography.labelMedium,
                        color = SotaqueColors.InkMuted,
                    )
                }
            }

            if (topics.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    TicoSays(
                        "Ainda não tem lição de ${language.name.lowercase()}. ${language.tutorName} está preparando!",
                        Modifier.padding(horizontal = 20.dp),
                    )
                }
            }

            items(topics.size) { i ->
                val topic = topics[i]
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

        TabBar(Tab.Conversar, onSelect = { tab ->
            if (tab != Tab.Conversar) actions.onTab(tabRoute(tab, language.code, language.name, language.tutorName, content.level))
        })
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

@Composable
private fun StreakPill(days: Int) {
    Text(
        "🔥 $days",
        style = MaterialTheme.typography.titleMedium,
        color = if (days > 0) SotaqueColors.Floresta else SotaqueColors.InkMuted,
        modifier = Modifier
            .background(if (days > 0) SotaqueColors.Mostarda else SotaqueColors.SurfaceSunk, CircleShape)
            .padding(start = 10.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
    )
}

/** Um cartão de tópico: lição do catálogo ou, em idioma de outra escrita, a trilha do alfabeto. */
internal data class Topic(val title: String, val meta: String, val lessonId: Int?, val art: DrawableResource?, val glyphs: String?)

internal fun topics(content: HomeContent): List<Topic> = buildList {
    if (content.language.writingSystem == "different_alphabet") {
        val arabic = content.language.code == "ar"
        add(
            Topic(
                if (arabic) "Alfabeto" else "Caracteres",
                if (arabic) "3 letras por lição" else "3 caracteres por lição",
                lessonId = null,
                art = null,
                glyphs = if (arabic) "ا ب" else "你好",
            ),
        )
    }
    content.lessons.forEach { lesson ->
        val saved = content.progress[lesson.id]?.let { " · ${it.saved} de ${it.total} salvas" }.orEmpty()
        add(Topic(lesson.title, lesson.level + saved, lesson.id, lessonIcon(lesson.slug), glyphs = null))
    }
}

@Composable
private fun TopicCard(topic: Topic, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .solidEdge(SotaqueColors.Line, 28.dp, depth = 2.dp)
            .background(SotaqueColors.Surface, MaterialTheme.shapes.large)
            .border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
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
