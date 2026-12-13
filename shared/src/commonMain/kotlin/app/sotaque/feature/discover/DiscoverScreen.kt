package app.sotaque.feature.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.InterestLesson
import app.sotaque.core.LessonProgress
import app.sotaque.core.Loadable
import app.sotaque.core.Recommendation
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.PixelImage
import app.sotaque.designsystem.ProgressTrack
import app.sotaque.designsystem.ScreenHeader
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.TicoSays
import app.sotaque.designsystem.solidEdge
import app.sotaque.designsystem.tappable
import app.sotaque.resources.Res
import app.sotaque.resources.ic_games
import app.sotaque.resources.ic_music
import app.sotaque.resources.ic_screen
import app.sotaque.resources.ic_sports
import app.sotaque.resources.ic_tech
import app.sotaque.resources.ic_vocab
import org.jetbrains.compose.resources.DrawableResource

data class DiscoverActions(
    val onBack: () -> Unit,
    val onOpenLesson: (Int) -> Unit,
    val onEditInterests: () -> Unit,
    val onLoggedOut: () -> Unit,
)

/** "Do que você curte": palavras dos interesses do aluno e onde ouvir o idioma de verdade. */
@Composable
fun DiscoverScreen(viewModel: DiscoverViewModel, languageName: String, actions: DiscoverActions) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    when (val current = state) {
        Loadable.Loading -> LoadingScreen()
        is Loadable.Failed -> if (current.sessionExpired) {
            LaunchedEffect(Unit) { actions.onLoggedOut() }
        } else {
            ErrorScreen(current.message, viewModel::refresh)
        }
        is Loadable.Loaded -> DiscoverContentView(current.value, languageName, actions, viewModel::show)
    }
}

@Composable
private fun DiscoverContentView(content: DiscoverContent, languageName: String, actions: DiscoverActions, onKind: (PickKind) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(SotaqueColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Do que você curte", "Palavras e conteúdo em ${languageName.lowercase()} pelo seu gosto", actions.onBack)

        if (!content.hasInterests) {
            TicoSays("Marque seus interesses que eu escolho melhor o que te mostrar.")
            SqButton("Escolher interesses", actions.onEditInterests, kind = ButtonKind.Secondary)
        }

        SectionTitle("Palavras")
        content.forYou.forEach { lesson -> LessonCard(lesson, content.progress[lesson.id]) { actions.onOpenLesson(lesson.id) } }
        if (content.others.isNotEmpty()) {
            Text("Outros assuntos", style = MaterialTheme.typography.labelLarge, color = SotaqueColors.InkMuted, modifier = Modifier.padding(top = 4.dp))
            content.others.forEach { lesson -> LessonCard(lesson, content.progress[lesson.id]) { actions.onOpenLesson(lesson.id) } }
        }

        SectionTitle("Para ouvir ${languageName.lowercase()} de verdade")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PickKind.entries.forEach { kind -> KindChip(kind, kind == content.kind) { onKind(kind) } }
        }
        val picks = content.shownPicks
        if (picks.isEmpty()) {
            Text("Ainda não tenho ${content.kind.label.lowercase()} para esse idioma.", style = MaterialTheme.typography.bodyMedium, color = SotaqueColors.InkMuted)
        }
        picks.forEach { PickCard(it) }
        Text(
            "Os links abrem uma busca no YouTube ou no Google.",
            style = MaterialTheme.typography.labelMedium,
            color = SotaqueColors.InkMuted,
            modifier = Modifier.padding(bottom = 16.dp),
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 8.dp).semantics { heading() })
}

private fun iconFor(slug: String): DrawableResource = when (slug) {
    "interesse-games" -> Res.drawable.ic_games
    "interesse-futebol" -> Res.drawable.ic_sports
    "interesse-musica" -> Res.drawable.ic_music
    "interesse-telas" -> Res.drawable.ic_screen
    "interesse-tecnologia" -> Res.drawable.ic_tech
    else -> Res.drawable.ic_vocab
}

@Composable
private fun LessonCard(lesson: InterestLesson, progress: LessonProgress?, onClick: () -> Unit) {
    val done = progress != null && progress.total > 0 && progress.saved >= progress.total
    Row(
        Modifier
            .fillMaxWidth()
            .tappable(onClick = onClick)
            .solidEdge(SotaqueColors.Line, 16.dp, depth = 2.dp)
            .background(SotaqueColors.Surface, MaterialTheme.shapes.medium)
            .border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.medium)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(48.dp).background(SotaqueColors.MostardaSoft, CircleShape), contentAlignment = Alignment.Center) {
            PixelImage(iconFor(lesson.slug), 32.dp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(lesson.title, style = MaterialTheme.typography.titleMedium)
            Text(lesson.summary, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
            if (progress != null && progress.saved > 0 && !done) ProgressTrack(progress.saved.toFloat() / progress.total)
        }
        Text(if (done) "✓" else "›", style = MaterialTheme.typography.titleLarge, color = if (done) SotaqueColors.Success else SotaqueColors.Ink)
    }
}

@Composable
private fun KindChip(kind: PickKind, selected: Boolean, onClick: () -> Unit) {
    Text(
        kind.label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) SotaqueColors.Creme else SotaqueColors.Ink,
        modifier = Modifier
            .heightIn(min = 40.dp)
            .background(if (selected) SotaqueColors.Floresta else SotaqueColors.Surface, CircleShape)
            .border(1.dp, if (selected) SotaqueColors.Floresta else SotaqueColors.LineStrong, CircleShape)
            .semantics { this.selected = selected }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

@Composable
private fun PickCard(pick: Recommendation) {
    val uri = LocalUriHandler.current
    Column(
        Modifier
            .fillMaxWidth()
            .tappable { runCatching { uri.openUri(pick.url) } }
            .solidEdge(SotaqueColors.Line, 16.dp, depth = 2.dp)
            .background(SotaqueColors.Surface, MaterialTheme.shapes.medium)
            .border(1.dp, if (pick.forYou) SotaqueColors.Mostarda else SotaqueColors.Line, MaterialTheme.shapes.medium)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(pick.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (pick.forYou) {
                Text(
                    "Para você",
                    style = MaterialTheme.typography.labelMedium,
                    color = SotaqueColors.Floresta,
                    modifier = Modifier.background(SotaqueColors.MostardaSoft, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        if (pick.by.isNotBlank()) Text(pick.by, style = MaterialTheme.typography.labelLarge, color = SotaqueColors.InkMuted)
        Text(pick.about, style = MaterialTheme.typography.bodyMedium)
        Text(if (pick.url.contains("youtube")) "Abrir no YouTube ›" else "Ver onde assistir ›", style = MaterialTheme.typography.labelLarge, color = SotaqueColors.Success)
    }
}
