package app.sotaque.feature.alphabet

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.AlphabetLesson
import app.sotaque.core.AlphabetTrack
import app.sotaque.core.Glyph
import app.sotaque.core.GlyphGroup
import app.sotaque.core.Loadable
import app.sotaque.core.LocalEffects
import app.sotaque.core.Route
import app.sotaque.core.tabRoute
import app.sotaque.designsystem.ArabicText
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.CircleArt
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.FinishScreen
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.PixelEmoji
import app.sotaque.designsystem.ProgressTrack
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SpeakButton
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.Tab
import app.sotaque.designsystem.TabBar
import app.sotaque.designsystem.TicoSays
import app.sotaque.designsystem.arabicFamily
import app.sotaque.designsystem.languageArt
import app.sotaque.designsystem.solidEdge
import app.sotaque.designsystem.tappable

private const val ARABIC = "ar"
private val OTHER_SCRIPTS = setOf("ar", "zh")

/** Texto na escrita estudada: árabe com a fonte e a direção dele; chinês com a fonte do sistema. */
@Composable
private fun ScriptText(text: String, code: String, style: TextStyle, modifier: Modifier = Modifier) {
    if (code == ARABIC) ArabicText(text, style, modifier) else Text(text, style = style, modifier = modifier)
}

/** Trilha de escrita: lições de três letras, cada uma liberada pela anterior. */
@Composable
fun AlphabetTrackScreen(
    viewModel: AlphabetTrackViewModel,
    header: Route.AlphabetTrack,
    onTab: (Route) -> Unit,
    onOpenLesson: (Int) -> Unit,
    onLibrary: () -> Unit,
    onLoggedOut: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Ao voltar de uma lição concluída, a trilha muda: recarrega sempre que a tela reaparece.
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose {}
    }

    Column(Modifier.fillMaxSize().background(SotaqueColors.Background)) {
        Box(Modifier.weight(1f)) {
            when (val content = state) {
                Loadable.Loading -> LoadingScreen()
                is Loadable.Failed -> if (content.sessionExpired) {
                    LaunchedEffect(Unit) { onLoggedOut() }
                } else {
                    ErrorScreen(content.message, viewModel::refresh)
                }
                is Loadable.Loaded -> TrackContent(content.value, header, onOpenLesson, onLibrary)
            }
        }
        TabBar(Tab.Alfabeto, onSelect = { tab ->
            if (tab != Tab.Alfabeto) onTab(tabRoute(tab, header.languageCode, header.languageName, header.tutorName, header.level))
        })
    }
}

@Composable
private fun TrackContent(track: AlphabetTrack, header: Route.AlphabetTrack, onOpenLesson: (Int) -> Unit, onLibrary: () -> Unit) {
    val arabic = header.languageCode == ARABIC
    val latin = header.languageCode !in OTHER_SCRIPTS
    val unit = if (arabic) "letras" else if (latin) "sons" else "caracteres"
    val current = track.lessons.firstOrNull { it.current }
    LazyColumn(
        Modifier.fillMaxSize().background(SotaqueColors.Background).navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(SotaqueColors.Floresta, RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .statusBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(if (arabic) "Alfabeto árabe" else if (latin) "Sons de ${header.languageName.lowercase()}" else "Escrita chinesa", style = MaterialTheme.typography.headlineSmall, color = SotaqueColors.Creme)
                        Text(
                            "Com ${header.tutorName} · " + if (arabic) "da direita para a esquerda" else if (latin) "como se lê" else "traço a traço",
                            style = MaterialTheme.typography.labelMedium,
                            color = SotaqueColors.Salvia,
                        )
                    }
                    languageArt(header.languageCode)?.let { CircleArt(it.tutor, 48.dp) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val fraction = if (track.total == 0) 0f else track.learned / track.total.toFloat()
                    ProgressTrack(fraction, Modifier.weight(1f), color = SotaqueColors.Mostarda, track = SotaqueColors.Creme.copy(alpha = .15f))
                    Text("${track.learned} de ${track.total} $unit", style = MaterialTheme.typography.labelLarge, color = SotaqueColors.Creme)
                }
            }
        }

        // Chinês: a trilha vem em assuntos (Números, Comida...); cada um abre com título e explicação.
        track.lessons.forEachIndexed { i, lesson ->
            val group = track.groups.firstOrNull { it.slug == lesson.group }
            if (group != null && track.lessons.getOrNull(i - 1)?.group != lesson.group) {
                item(key = "group-${group.slug}") {
                    val inGroup = track.lessons.filter { it.group == group.slug }
                    GroupHeader(group, done = inGroup.count { it.done }, total = inGroup.size)
                }
            }
            item(key = lesson.number) { TrackRow(lesson, header.languageCode) { onOpenLesson(lesson.number) } }
        }

        if (header.languageCode in OTHER_SCRIPTS) {
            item {
                SqButton(
                    if (arabic) "Consultar todas as letras" else "Consultar todos os caracteres",
                    onLibrary,
                    Modifier.padding(horizontal = 16.dp),
                    kind = ButtonKind.Secondary,
                )
            }
        }

        item {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                TicoSays(
                    if (current == null) {
                        "Você passou por todas! As $unit continuam voltando na sua revisão."
                    } else {
                        "3 $unit por lição. Cada uma vira carta na sua revisão."
                    },
                )
                current?.let { SqButton("Continuar lição ${it.number}", { onOpenLesson(it.number) }) }
            }
        }
    }
}

/** Abre um assunto da trilha: o nome, quanto já foi e uma frase que diz para que ele serve. */
@Composable
private fun GroupHeader(group: GlyphGroup, done: Int, total: Int) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(group.title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            Text("$done de $total", style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted)
        }
        Text(group.about, style = MaterialTheme.typography.bodyMedium, color = SotaqueColors.InkMuted)
    }
}

@Composable
private fun TrackRow(lesson: AlphabetLesson, code: String, onOpen: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val edge = if (lesson.current) SotaqueColors.Ink else SotaqueColors.Line
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .alpha(if (lesson.locked) .55f else 1f)
            .solidEdge(if (lesson.locked) Color.Transparent else edge, 18.dp)
            .background(if (lesson.current) SotaqueColors.MostardaSoft else SotaqueColors.Surface, shape)
            .border(2.dp, edge, shape)
            // Lição feita pode ser revista; só a bloqueada não abre.
            .clickable(enabled = !lesson.locked, onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val (circle, number) = when {
            lesson.done -> SotaqueColors.Success to SotaqueColors.Surface
            lesson.current -> SotaqueColors.Floresta to SotaqueColors.Creme
            else -> SotaqueColors.SurfaceSunk to SotaqueColors.InkMuted
        }
        Box(Modifier.size(36.dp).background(circle, CircleShape), contentAlignment = Alignment.Center) {
            Text(if (lesson.done) "✓" else "${lesson.number}", color = number, style = MaterialTheme.typography.labelLarge)
        }
        ScriptText(lesson.glyphs.joinToString(" ") { it.symbol }, code, MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.weight(1f))
        Text(
            when {
                lesson.current -> "Começar ›"
                lesson.locked -> "bloqueada"
                lesson.due == 1 -> "1 vence hoje"
                lesson.due > 1 -> "${lesson.due} vencem hoje"
                else -> "revisado"
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (lesson.current) SotaqueColors.Ink else SotaqueColors.InkMuted,
        )
    }
}

/**
 * Lição da trilha, em duas etapas por letra: conhecer (a letra grande, o som ou o significado, as
 * formas por posição e uma palavra de exemplo) e traçar (desenhar por cima da guia). A última letra
 * conclui a lição no core-api: as três viram cartões de revisão.
 */
@Composable
fun AlphabetLessonScreen(viewModel: AlphabetLessonViewModel, languageCode: String, onClose: () -> Unit, onLoggedOut: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Concluir a lição guarda as letras no core-api; a tela de fim conta o que entrou na revisão.
    var finished by rememberSaveable { mutableStateOf(false) }

    when (val content = state) {
        Loadable.Loading -> LoadingScreen()
        is Loadable.Failed -> if (content.sessionExpired) {
            LaunchedEffect(Unit) { onLoggedOut() }
        } else {
            ErrorScreen(content.message, viewModel::refresh)
        }
        is Loadable.Loaded -> if (finished) {
            val count = content.value.lesson.glyphs.size
            val unit = when (languageCode) { "ar" -> "letras" ; "zh" -> "caracteres" ; else -> "sons" }
            FinishScreen(
                title = "Lição ${content.value.lesson.number} concluída!",
                message = "$count $unit entraram na sua revisão e voltam amanhã. Cada vez que você revisa, elas ficam mais fáceis.",
                primaryLabel = "Voltar à trilha",
                onPrimary = onClose,
            )
        } else {
            LessonContent(content.value, languageCode, onClose, onNext = { viewModel.next(onDone = { finished = true }) })
        }
    }
}

@Composable
private fun LessonContent(state: LessonState, code: String, onClose: () -> Unit, onNext: () -> Unit) {
    var tracing by remember(state.index) { mutableStateOf(false) }
    val glyph = state.glyph
    val nextLabel = when {
        state.saving -> "Salvando…"
        state.last -> "Concluir lição"
        else -> "Próxima letra"
    }

    Column(
        Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().navigationBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LessonBar(onClose, current = state.index, total = state.lesson.glyphs.size, number = state.lesson.number)

        if (tracing) {
            Text("Desenhe ${glyph.name} por cima da guia", style = MaterialTheme.typography.titleMedium)
            Text(
                if (code == ARABIC) "Comece pelo traço principal e não esqueça os pontos." else "De cima para baixo, da esquerda para a direita.",
                style = MaterialTheme.typography.bodyMedium,
                color = SotaqueColors.InkMuted,
            )
            TracingPad(glyph.symbol, if (code == ARABIC) arabicFamily() else FontFamily.Default)
            Spacer(Modifier.weight(1f))
            state.error?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.Danger) }
            SqButton(nextLabel, onClick = onNext, enabled = !state.saving)
            return@Column
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            GlyphCard(glyph, code)
            if (code == ARABIC) Forms(glyph)
            when {
                glyph.examples.isNotEmpty() -> GlyphExamples(glyph, code)
                glyph.exampleWord.isNotBlank() -> Example(glyph, code)
            }
        }

        state.error?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.Danger) }
        if (code in OTHER_SCRIPTS) SqButton("✍ Praticar o traçado", onClick = { tracing = true }, kind = ButtonKind.Secondary)
        SqButton(nextLabel, onClick = onNext, enabled = !state.saving)
    }
}

@Composable
private fun GlyphCard(glyph: Glyph, code: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .solidEdge(SotaqueColors.Line, 28.dp)
            .background(SotaqueColors.Surface, MaterialTheme.shapes.large)
            .border(2.dp, SotaqueColors.Line, MaterialTheme.shapes.large)
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ScriptText(glyph.symbol, code, MaterialTheme.typography.displaySmall.copy(fontSize = 100.sp, lineHeight = 124.sp, fontWeight = FontWeight.Bold))
        Text(glyph.name, style = MaterialTheme.typography.headlineSmall)
        Text(glyph.hint, style = MaterialTheme.typography.bodyMedium, color = SotaqueColors.InkMuted, textAlign = TextAlign.Center)
        // A voz do aparelho lê a palavra de exemplo (ou a própria letra).
        SpeakButton(glyph.examples.firstOrNull()?.word ?: glyph.exampleWord.ifBlank { glyph.symbol }, code, Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun Forms(glyph: Glyph) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("A letra muda conforme a posição", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
        // A linha se lê da direita para a esquerda, como a escrita: "sozinha" fica à direita.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            arabicForms(glyph.symbol, glyph.joinsNext).reversed().forEach { (form, place) ->
                Column(
                    Modifier.weight(1f).background(SotaqueColors.SurfaceSunk, RoundedCornerShape(14.dp)).padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ArabicText(form, MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, lineHeight = 44.sp))
                    Text(place, style = MaterialTheme.typography.labelSmall, color = SotaqueColors.InkMuted)
                }
            }
        }
    }
}

/** O som em destaque dentro da palavra ("bat**eau**"), sem diferenciar maiúscula. */
private fun highlighted(word: String, symbol: String) = buildAnnotatedString {
    val at = word.indexOf(symbol, ignoreCase = true)
    if (at < 0 || symbol.isBlank()) {
        append(word)
    } else {
        append(word.substring(0, at))
        withStyle(SpanStyle(color = SotaqueColors.Danger)) { append(word.substring(at, at + symbol.length)) }
        append(word.substring(at + symbol.length))
    }
}

/** Quatro palavras com o som, cada uma com imagem; tocar lê a palavra em voz alta. */
@Composable
internal fun GlyphExamples(glyph: Glyph, code: String) {
    val effects = LocalEffects.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Palavras com esse som", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        glyph.examples.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { example ->
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(bottom = 3.dp)
                            .tappable { effects.speak(example.word, code) }
                            .solidEdge(SotaqueColors.Line, 18.dp, depth = 3.dp)
                            .background(SotaqueColors.Surface, RoundedCornerShape(18.dp))
                            .border(2.dp, SotaqueColors.Line, RoundedCornerShape(18.dp))
                            .padding(12.dp)
                            .semantics(mergeDescendants = true) { contentDescription = "${example.word}, ${example.meaning}. Toque para ouvir." },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (example.image.isNotBlank()) PixelEmoji(example.image, 48.dp)
                        val style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        if (code == ARABIC) ArabicText(highlighted(example.word, glyph.symbol), style) else Text(highlighted(example.word, glyph.symbol), style = style)
                        Text(example.reading, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.Folha)
                        Text(example.meaning, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted, textAlign = TextAlign.Center)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Example(glyph: Glyph, code: String) {
    Column(
        Modifier.fillMaxWidth().background(SotaqueColors.MostardaSoft, RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        // A letra da lição em destaque dentro da palavra.
        val word = buildAnnotatedString {
            glyph.exampleWord.forEach { c ->
                if (c.toString() == glyph.symbol) withStyle(SpanStyle(color = SotaqueColors.Danger)) { append(c) } else append(c)
            }
        }
        val style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
        if (code == ARABIC) ArabicText(word, style) else Text(word, style = style)
        Text("${glyph.exampleReading} · ${glyph.exampleMeaning}", style = MaterialTheme.typography.bodyMedium)
    }
}

/** Cabeçalho da lição: um segmento por letra, verde até a atual. */
@Composable
private fun LessonBar(onClose: () -> Unit, current: Int, total: Int, number: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onClose) { Text("✕", color = SotaqueColors.Ink, style = MaterialTheme.typography.titleMedium) }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(total) { i ->
                Box(Modifier.weight(1f).height(10.dp).background(if (i <= current) SotaqueColors.Success else SotaqueColors.SurfaceSunk, CircleShape))
            }
        }
        Text("Lição $number", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(end = 8.dp))
    }
}
