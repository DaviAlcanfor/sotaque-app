package app.sotaque.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.LessonSummary
import app.sotaque.core.Route
import app.sotaque.core.Loadable
import app.sotaque.designsystem.CircleArt
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.TicoSays
import app.sotaque.designsystem.languageArt
import app.sotaque.designsystem.lessonIcon

data class HomeActions(
    val onOpenLesson: (Int) -> Unit,
    val onPractice: (Route) -> Unit,
    val onChangeLanguage: () -> Unit,
    val onLoggedOut: () -> Unit,
)

@Composable
fun HomeScreen(viewModel: HomeViewModel, actions: HomeActions) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val content = state) {
        Loadable.Loading -> LoadingScreen()
        is Loadable.Failed -> if (content.sessionExpired) {
            LaunchedEffect(Unit) { actions.onLoggedOut() }
        } else {
            ErrorScreen(content.message, viewModel::refresh)
        }
        is Loadable.Loaded -> HomeContentView(content.value, actions, onLogOut = { viewModel.logOut(actions.onLoggedOut) })
    }
}

@Composable
private fun HomeContentView(content: HomeContent, actions: HomeActions, onLogOut: () -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            HomeHeader(content, actions.onChangeLanguage, onLogOut)
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Text("Praticar", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 8.dp))
        }

        items(practiceTiles(content), key = { it.title }) { tile ->
            PracticeTileView(tile, onClick = { actions.onPractice(tile.route) })
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Text("Seus tópicos", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 8.dp))
        }

        if (content.lessons.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                TicoSays(
                    "Ainda não tem lição de ${content.language.name.lowercase()}. A ${content.language.tutorName} está preparando!",
                )
            }
        }

        items(content.lessons, key = { it.id }) { lesson ->
            TopicCard(lesson, onClick = { actions.onOpenLesson(lesson.id) })
        }
    }
}

@Composable
private fun HomeHeader(content: HomeContent, onChangeLanguage: () -> Unit, onLogOut: () -> Unit) {
    val art = languageArt(content.language.code)

    Column(
        Modifier
            .fillMaxWidth()
            .background(SotaqueColors.Floresta, MaterialTheme.shapes.large)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Olá!", style = MaterialTheme.typography.displaySmall, color = SotaqueColors.Creme, modifier = Modifier.weight(1f))
            TextButton(onClick = onLogOut) { Text("Sair", color = SotaqueColors.Salvia) }
        }

        Row(
            Modifier
                .border(2.dp, SotaqueColors.Salvia, MaterialTheme.shapes.extraLarge)
                .clickable(onClick = onChangeLanguage)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            art?.let { CircleArt(it.flag, 28.dp, pixelated = false) }
            Text("${content.language.name} · ${content.level}", color = SotaqueColors.Creme, style = MaterialTheme.typography.labelLarge)
            Text("trocar", color = SotaqueColors.Salvia, style = MaterialTheme.typography.labelMedium)
        }

        art?.let {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CircleArt(it.tutor, 48.dp)
                Text(
                    "${content.language.tutorName} te espera para conversar.",
                    color = SotaqueColors.Creme,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun TopicCard(lesson: LessonSummary, onClick: () -> Unit) {
    Column(
        Modifier
            .background(SotaqueColors.Surface, MaterialTheme.shapes.large)
            .border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CircleArt(lessonIcon(lesson.slug), 64.dp)
        Text(lesson.title, style = MaterialTheme.typography.titleMedium)
        Text(lesson.level, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
    }
}

private data class PracticeTile(val title: String, val caption: String, val route: Route, val color: Color, val dark: Boolean = false)

/** Atalhos para as telas de prática. O alfabeto só aparece em idioma de outra escrita. */
private fun practiceTiles(content: HomeContent): List<PracticeTile> = buildList {
    val language = content.language
    val chat = Route.Chat(language.code, language.name, language.tutorName, content.level)
    add(PracticeTile("Conversar", "com ${language.tutorName}", chat, SotaqueColors.Floresta, dark = true))
    val voice = Route.Voice(language.code, language.name, language.tutorName, content.level)
    add(PracticeTile("Ao vivo", "ligação com ${language.tutorName}", voice, SotaqueColors.Mostarda))
    add(PracticeTile("Revisão do dia", "cartas que vencem hoje", Route.Review(content.language.code), SotaqueColors.MostardaSoft))
    add(PracticeTile("Quiz rápido", "com os seus cartões", Route.Quiz(language.code), SotaqueColors.SuccessSoft))
    if (content.language.writingSystem == "different_alphabet") {
        add(PracticeTile("Alfabeto", "3 letras por lição", Route.AlphabetTrack, SotaqueColors.Surface))
    }
    val progress = Route.Progress(language.code, language.name, language.tutorName, content.level)
    add(PracticeTile("Progresso", "sequência e acertos", progress, SotaqueColors.Surface))
    add(PracticeTile("Lembretes", "horários e avisos", Route.Reminders, SotaqueColors.Surface))
}

@Composable
private fun PracticeTileView(tile: PracticeTile, onClick: () -> Unit) {
    Column(
        Modifier
            .background(tile.color, MaterialTheme.shapes.large)
            .border(1.dp, if (tile.color == SotaqueColors.Surface) SotaqueColors.Line else tile.color, MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(tile.title, style = MaterialTheme.typography.titleMedium, color = if (tile.dark) SotaqueColors.Creme else SotaqueColors.Ink)
        Text(tile.caption, style = MaterialTheme.typography.labelMedium, color = if (tile.dark) SotaqueColors.Salvia else SotaqueColors.InkMuted)
    }
}
