package app.sotaque

import androidx.compose.ui.geometry.Offset
import app.sotaque.feature.alphabet.Grid
import app.sotaque.feature.alphabet.rasterize
import app.sotaque.feature.alphabet.scoreTrace
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Uma "letra" simples: barra vertical de 4 células de largura, do 10 ao 54. */
private fun bar(): Grid {
    val grid = Grid(64)
    for (y in 10..54) for (x in 30..33) grid.stamp(x.toFloat(), y.toFloat(), 0)
    return grid
}

/** Traço vertical em x = 31.5, num quadro de 64 px (1 px = 1 célula). */
private fun line(fromY: Float, toY: Float) = listOf(Offset(31.5f, fromY), Offset(31.5f, toY))

class TracingTest {

    @Test
    fun followingTheLetterPasses() {
        val score = scoreTrace(bar(), rasterize(listOf(line(10f, 54f)), padSize = 64f))
        assertTrue(score.passed, "$score")
    }

    @Test
    fun halfTheLetterFailsOnCoverage() {
        val score = scoreTrace(bar(), rasterize(listOf(line(10f, 30f)), padSize = 64f))
        assertFalse(score.passed)
        assertTrue(score.coverage < 0.6f, "$score")
    }

    @Test
    fun scribblingOverEverythingFailsOnPrecision() {
        val zigzag = (0..16).map { i -> Offset(if (i % 2 == 0) 2f else 62f, i * 4f) }
        val score = scoreTrace(bar(), rasterize(listOf(zigzag), padSize = 64f))
        assertFalse(score.passed)
        assertTrue(score.precision < 0.65f, "$score")
    }

    @Test
    fun theSameTraceOnABiggerScreenScoresTheSame() {
        val small = scoreTrace(bar(), rasterize(listOf(line(10f, 54f)), padSize = 64f))
        val big = scoreTrace(bar(), rasterize(listOf(listOf(Offset(31.5f * 5, 50f), Offset(31.5f * 5, 270f))), padSize = 320f))
        assertEquals(small.passed, big.passed)
    }

    @Test
    fun aFastStrokeHasNoGaps() {
        // Dois pontos distantes (dedo rápido) viram uma linha contínua, não dois pontos.
        val drawn = rasterize(listOf(line(10f, 54f)), padSize = 64f)
        assertTrue((10..54).all { y -> drawn[31, y] })
    }

    @Test
    fun nothingDrawnScoresZero() {
        assertEquals(0f, scoreTrace(bar(), rasterize(emptyList(), padSize = 64f)).coverage)
    }
}

class TracingDotTest {
    @Test
    fun aSingleTapMarksADot() {
        val drawn = rasterize(listOf(listOf(Offset(20f, 20f))), padSize = 64f)
        assertTrue(drawn[20, 20] && drawn.count > 1)
    }
}
