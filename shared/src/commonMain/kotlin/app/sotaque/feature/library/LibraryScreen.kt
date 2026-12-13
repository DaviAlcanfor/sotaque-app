package app.sotaque.feature.library

import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.sotaque.core.CoreApi
import app.sotaque.feature.alphabet.GlyphExamples
import app.sotaque.core.AlphabetLesson
import app.sotaque.core.Glyph
import app.sotaque.core.Loadable
import app.sotaque.core.load
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.ScreenHeader
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SpeakButton
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.arabicFamily
import app.sotaque.designsystem.solidEdge
import app.sotaque.designsystem.tappable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Um assunto da biblioteca ("Números", "Comida"); [title] vazio quando o idioma não tem assuntos. */
data class LibrarySection(val title: String, val about: String, val glyphs: List<Glyph>)

data class LibraryState(
    val glyphs: List<Glyph>,
    val sections: List<LibrarySection>,
    val lessonOf: Map<String, AlphabetLesson>, // símbolo -> a lição da trilha que o ensina
    val selected: Glyph? = null,
    val saved: Set<String> = emptySet(), // o que já está no baralho
)

/**
 * Todas as letras ou caracteres para consultar, agrupados por assunto. Só consulta: o que vai para a
 * revisão é decidido pela trilha (concluir a lição guarda as letras), então aqui não tem "guardar".
 */
class LibraryViewModel(private val api: CoreApi, private val languageCode: String) : ViewModel() {

    private val _state = MutableStateFlow<Loadable<LibraryState>>(Loadable.Loading)
    val state: StateFlow<Loadable<LibraryState>> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = Loadable.Loading
        viewModelScope.launch {
            _state.value = load {
                val track = api.alphabet(languageCode)
                val glyphs = track.lessons.flatMap { it.glyphs }
                val sections = if (track.groups.isEmpty()) {
                    listOf(LibrarySection("", "", glyphs))
                } else {
                    track.groups
                        .map { group -> LibrarySection(group.title, group.about, track.lessons.filter { it.group == group.slug }.flatMap { it.glyphs }) }
                        .filter { it.glyphs.isNotEmpty() }
                }
                val lessonOf = track.lessons.flatMap { lesson -> lesson.glyphs.map { it.symbol to lesson } }.toMap()
                LibraryState(glyphs, sections, lessonOf, saved = api.deck(languageCode).map { it.front }.toSet())
            }
        }
    }

    fun select(glyph: Glyph) = edit { it.copy(selected = if (it.selected == glyph) null else glyph) }

    private fun edit(change: (LibraryState) -> LibraryState) {
        _state.update { if (it is Loadable.Loaded) Loadable.Loaded(change(it.value)) else it }
    }
}

private enum class Page(val label: String) { All("Todos"), Alike("Parecidos"), Ladder("Evolução") }

@Composable
fun LibraryScreen(viewModel: LibraryViewModel, languageCode: String, languageName: String, onBack: () -> Unit, onStudy: (Int) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val content = state) {
        Loadable.Loading -> LoadingScreen()
        is Loadable.Failed -> ErrorScreen(content.message, viewModel::refresh)
        is Loadable.Loaded -> LibraryContent(content.value, languageCode, languageName, viewModel, onBack, onStudy)
    }
}

@Composable
private fun LibraryContent(state: LibraryState, code: String, languageName: String, viewModel: LibraryViewModel, onBack: () -> Unit, onStudy: (Int) -> Unit) {
    var page by rememberSaveable { mutableStateOf(Page.All) }
    LazyColumn(
        Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                if (code == "ar") "Alfabeto árabe" else "Caracteres chineses",
                "$languageName · toque para ver e ouvir",
                onBack,
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Page.entries.forEach { entry ->
                    val on = entry == page
                    Text(
                        entry.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (on) SotaqueColors.Creme else SotaqueColors.Ink,
                        modifier = Modifier
                            .semantics { selected = on }
                            .tappable { page = entry }
                            .background(if (on) SotaqueColors.Floresta else SotaqueColors.Surface, MaterialTheme.shapes.extraLarge)
                            .border(2.dp, if (on) SotaqueColors.Floresta else SotaqueColors.LineStrong, MaterialTheme.shapes.extraLarge)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }

        when (page) {
            Page.All -> {
                state.sections.forEach { section ->
                    if (section.title.isNotBlank()) {
                        item(key = "section-${section.title}") { SectionTitle(section) }
                    }
                    // Em fileiras, para o detalhe abrir logo abaixo da letra tocada.
                    items(section.glyphs.chunked(4), key = { row -> row.first().symbol }) { row ->
                        Column(Modifier.animateContentSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { glyph ->
                                    Tile(glyph, code, state.selected == glyph, glyph.symbol in state.saved, Modifier.weight(1f)) {
                                        viewModel.select(glyph)
                                    }
                                }
                                repeat(4 - row.size) { Box(Modifier.weight(1f)) }
                            }
                            state.selected?.takeIf { it in row }?.let { glyph ->
                                Detail(glyph, code, glyph.symbol in state.saved, state.lessonOf[glyph.symbol], onStudy)
                            }
                        }
                    }
                }
            }
            Page.Alike -> items(lookalikes(code)) { LookalikeCard(it, code) }
            Page.Ladder -> items(ladders(code)) { LadderCard(it, code) }
        }
    }
}

@Composable
private fun SectionTitle(section: LibrarySection) {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(section.title, style = MaterialTheme.typography.headlineSmall)
        Text(section.about, style = MaterialTheme.typography.bodyMedium, color = SotaqueColors.InkMuted)
    }
}

@Composable
private fun Script(text: String, code: String, size: Int, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.headlineSmall.copy(fontSize = size.sp, lineHeight = (size * 1.4f).sp)
    Text(text, style = if (code == "ar") style.copy(fontFamily = arabicFamily()) else style, modifier = modifier)
}

@Composable
private fun Tile(glyph: Glyph, code: String, selected: Boolean, saved: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val edge = if (selected) SotaqueColors.Ink else if (saved) SotaqueColors.Success else SotaqueColors.Line
    Column(
        modifier
            .semantics { this.selected = selected }
            .tappable(onClick = onClick)
            .solidEdge(edge, 16.dp)
            .background(if (selected) SotaqueColors.MostardaSoft else SotaqueColors.Surface, shape)
            .border(2.dp, edge, shape)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Script(glyph.symbol, code, 34)
        Text(glyph.name, style = MaterialTheme.typography.labelSmall, color = SotaqueColors.InkMuted, maxLines = 1)
        // O significado (chinês) ou o som (árabe): sem isso o aluno vê só um desenho.
        Text(glyph.hint, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp))
    }
}

@Composable
private fun Detail(glyph: Glyph, code: String, saved: Boolean, lesson: AlphabetLesson?, onStudy: (Int) -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(SotaqueColors.MostardaSoft, MaterialTheme.shapes.large).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Script(glyph.symbol, code, 64)
            Column(Modifier.weight(1f)) {
                Text(glyph.name, style = MaterialTheme.typography.titleMedium)
                Text(glyph.hint, style = MaterialTheme.typography.bodyMedium)
            }
            SpeakButton(glyph.examples.firstOrNull()?.word ?: glyph.exampleWord.ifBlank { glyph.symbol }, code)
        }
        if (glyph.examples.isNotEmpty()) {
            GlyphExamples(glyph, code)
        } else if (glyph.exampleWord.isNotBlank()) {
            Script(glyph.exampleWord, code, 24)
            Text("${glyph.exampleReading} · ${glyph.exampleMeaning}", style = MaterialTheme.typography.bodyMedium)
        }
        lookalikes(code).firstOrNull { glyph.symbol in it.symbols }?.let {
            Text("Dica: ${it.tip}", style = MaterialTheme.typography.bodyMedium)
        }
        when {
            saved -> Text("✓ Na sua revisão", style = MaterialTheme.typography.labelLarge, color = SotaqueColors.Success)
            lesson == null -> Unit
            lesson.current -> SqButton("Estudar agora (lição ${lesson.number})", { onStudy(lesson.number) }, kind = ButtonKind.Secondary)
            else -> Text("Você aprende na lição ${lesson.number}, depois das anteriores.", style = MaterialTheme.typography.labelLarge, color = SotaqueColors.InkMuted)
        }
    }
}

@Composable
private fun LookalikeCard(group: Lookalikes, code: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .solidEdge(SotaqueColors.Line, 28.dp, depth = 2.dp)
            .background(SotaqueColors.Surface, MaterialTheme.shapes.large)
            .border(1.dp, SotaqueColors.Line, MaterialTheme.shapes.large)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            group.symbols.forEach {
                Box(Modifier.size(72.dp).background(SotaqueColors.MostardaSoft, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Script(it, code, 38)
                }
            }
        }
        Text(group.tip, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Os degraus, do menor ao maior, cada um com sua cor. */
@Composable
private fun LadderCard(steps: List<Step>, code: String) {
    val colors = listOf(SotaqueColors.MostardaSoft, SotaqueColors.SuccessSoft, SotaqueColors.DangerSoft)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        steps.forEachIndexed { i, step ->
            FlowRow(
                Modifier
                    .padding(start = (i * 20).dp)
                    .fillMaxWidth()
                    .background(colors[i % colors.size], MaterialTheme.shapes.medium)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Script(step.text, code, 24)
                Text("${step.reading} · ${step.meaning}", style = MaterialTheme.typography.labelMedium)
                SpeakButton(step.text.replace(" + ", " "), code)
            }
        }
    }
}
