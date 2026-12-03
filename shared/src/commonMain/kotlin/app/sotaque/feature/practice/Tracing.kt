package app.sotaque.feature.practice

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Lado da grade em que letra e traço são comparados. */
const val TRACE_GRID = 64

/** Raio do pincel em células da grade (o traço na tela tem o mesmo tamanho; ~30 px num quadro de 980). */
const val BRUSH_CELLS = 2

/** A letra ocupa esta fração do quadro, no desenho-guia e na máscara. */
private const val GLYPH_SCALE = 0.62f

/** Uma grade quadrada de células marcadas (a letra ou o traço do aluno). */
class Grid(val size: Int, private val cells: BooleanArray = BooleanArray(size * size)) {
    val count: Int get() = cells.count { it }

    operator fun get(x: Int, y: Int): Boolean = x in 0 until size && y in 0 until size && cells[y * size + x]

    /** Marca um disco de raio [radius] em volta de ([cx], [cy]). */
    fun stamp(cx: Float, cy: Float, radius: Int) {
        val x0 = cx.roundToInt()
        val y0 = cy.roundToInt()
        for (y in y0 - radius..y0 + radius) {
            for (x in x0 - radius..x0 + radius) {
                if (x in 0 until size && y in 0 until size && hypot((x - cx), (y - cy)) <= radius) cells[y * size + x] = true
            }
        }
    }

    /** As células a até [radius] de alguma célula marcada. */
    fun dilate(radius: Int): Grid {
        val out = Grid(size)
        for (y in 0 until size) for (x in 0 until size) if (this[x, y]) out.stamp(x.toFloat(), y.toFloat(), radius)
        return out
    }

    fun overlap(other: Grid): Int = cells.indices.count { cells[it] && other.cells[it] }
}

/** Nota do traçado. Cobertura: quanto da letra o traço passou por cima. Precisão: quanto do
 * traço caiu sobre a letra (com a margem do pincel). As duas importam: rabiscar o quadro todo
 * cobre a letra, mas erra na precisão. */
data class TraceScore(val coverage: Float, val precision: Float) {
    val passed: Boolean get() = coverage >= MIN_COVERAGE && precision >= MIN_PRECISION

    companion object {
        const val MIN_COVERAGE = 0.6f
        const val MIN_PRECISION = 0.65f
    }
}

/** Os traços (em pixels de um quadro de lado [padSize]) na grade, com o pincel de [brush] células. */
fun rasterize(strokes: List<List<Offset>>, padSize: Float, grid: Int = TRACE_GRID, brush: Int = BRUSH_CELLS): Grid {
    val out = Grid(grid)
    if (padSize <= 0f) return out
    val scale = grid / padSize
    for (stroke in strokes) {
        stroke.forEachIndexed { i, point ->
            val from = if (i == 0) point else stroke[i - 1]
            // Preenche entre pontos distantes (dedo rápido) a cada meia célula.
            val steps = ceil(hypot(point.x - from.x, point.y - from.y) * scale * 2).toInt().coerceAtLeast(1)
            for (s in 0..steps) {
                val t = s / steps.toFloat()
                out.stamp((from.x + (point.x - from.x) * t) * scale, (from.y + (point.y - from.y) * t) * scale, brush)
            }
        }
    }
    return out
}

fun scoreTrace(glyph: Grid, drawn: Grid, brush: Int = BRUSH_CELLS): TraceScore {
    if (glyph.count == 0 || drawn.count == 0) return TraceScore(0f, 0f)
    return TraceScore(
        coverage = glyph.overlap(drawn.dilate(brush)) / glyph.count.toFloat(),
        precision = drawn.overlap(glyph.dilate(brush)) / drawn.count.toFloat(),
    )
}

/** Desenha a letra centrada no quadro. A mesma função faz a guia na tela e a máscara da nota. */
private fun DrawScope.drawGlyph(measurer: TextMeasurer, letter: String, fontFamily: FontFamily, color: Color) {
    val style = TextStyle(fontFamily = fontFamily, fontSize = (size.minDimension * GLYPH_SCALE).toSp())
    val layout = measurer.measure(letter, style, density = this)
    drawText(layout, color, Offset((size.width - layout.size.width) / 2f, (size.height - layout.size.height) / 2f))
}

/** A letra como grade: desenhada num bitmap do tamanho da grade e lida pixel a pixel. */
private fun glyphMask(measurer: TextMeasurer, letter: String, fontFamily: FontFamily): Grid {
    val bitmap = ImageBitmap(TRACE_GRID, TRACE_GRID)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap), Size(TRACE_GRID.toFloat(), TRACE_GRID.toFloat())) {
        drawGlyph(measurer, letter, fontFamily, Color.Black)
    }
    val pixels = IntArray(TRACE_GRID * TRACE_GRID)
    bitmap.readPixels(pixels)
    return Grid(TRACE_GRID, BooleanArray(pixels.size) { (pixels[it] ushr 24) > 100 })
}

/** Quadro de traçado: a letra-guia apagada, o dedo desenha por cima, "Conferir" dá a nota. */
@Composable
fun TracingPad(letter: String, fontFamily: FontFamily, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val mask = remember(letter, fontFamily) { glyphMask(measurer, letter, fontFamily) }
    var strokes by remember(letter) { mutableStateOf(listOf<List<Offset>>()) }
    var current by remember(letter) { mutableStateOf(listOf<Offset>()) }
    var score by remember(letter) { mutableStateOf<TraceScore?>(null) }
    var padSize by remember { mutableStateOf(0f) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(SotaqueColors.Surface, MaterialTheme.shapes.large)
                .border(2.dp, SotaqueColors.Line, MaterialTheme.shapes.large)
                .onSizeChanged { padSize = it.width.toFloat() }
                .pointerInput(letter) {
                    // Captura desde o primeiro toque: o detector de arrasto do Compose ignora toques
                    // curtos, e no árabe os pontos (um toque) mudam a letra.
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        score = null
                        var points = listOf(down.position)
                        current = points
                        do {
                            val event = awaitPointerEvent()
                            event.changes.firstOrNull { it.pressed }?.let { change ->
                                points = points + change.position
                                current = points
                                change.consume()
                            }
                        } while (event.changes.any { it.pressed })
                        strokes = strokes + listOf(points)
                        current = emptyList()
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawGlyph(measurer, letter, fontFamily, SotaqueColors.Line)
                val width = size.minDimension / TRACE_GRID * BRUSH_CELLS * 2
                for (stroke in strokes + listOf(current)) {
                    if (stroke.isEmpty()) continue
                    if (stroke.size == 1) { // um toque: o ponto da letra
                        drawCircle(SotaqueColors.Floresta, width / 2, stroke.first())
                        continue
                    }
                    val path = Path().apply {
                        moveTo(stroke.first().x, stroke.first().y)
                        stroke.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(path, SotaqueColors.Floresta, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SqButton("Apagar", { strokes = emptyList(); score = null }, Modifier.weight(1f), kind = ButtonKind.Secondary)
            SqButton(
                "Conferir",
                { score = scoreTrace(mask, rasterize(strokes, padSize)) },
                Modifier.weight(1f),
                enabled = strokes.isNotEmpty(),
            )
        }

        score?.let { result ->
            Text(
                when {
                    result.passed -> "✓ Boa! A letra ficou reconhecível."
                    result.coverage < TraceScore.MIN_COVERAGE -> "Faltou parte da letra. Passe por todo o desenho, pontos também."
                    else -> "O traço saiu bastante da letra. Tente seguir o desenho."
                },
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (result.passed) SotaqueColors.SuccessSoft else SotaqueColors.MostardaSoft, MaterialTheme.shapes.large)
                    .padding(14.dp),
            )
        }
    }
}
