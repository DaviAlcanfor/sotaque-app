package app.sotaque.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import app.sotaque.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap

/** Ilustrações já carregadas, por emoji: a mesma palavra aparece em várias telas. */
private val cache = mutableMapOf<String, ImageBitmap?>()

/** Nome do arquivo em `files/px`: os codepoints em hexa, sem o seletor de variação (FE0F). */
internal fun pixelKey(emoji: String): String =
    buildList {
        var i = 0
        while (i < emoji.length) {
            val code = codePointAt(emoji, i)
            if (code != 0xFE0F) add(code.toString(16))
            i += if (code > 0xFFFF) 2 else 1
        }
    }.joinToString("_")

private fun codePointAt(text: String, index: Int): Int {
    val high = text[index]
    if (high.isHighSurrogate() && index + 1 < text.length && text[index + 1].isLowSurrogate()) {
        return 0x10000 + ((high.code - 0xD800) shl 10) + (text[index + 1].code - 0xDC00)
    }
    return high.code
}

@OptIn(ExperimentalResourceApi::class)
private suspend fun loadPixel(emoji: String): ImageBitmap? =
    cache.getOrPut(emoji) {
        runCatching { Res.readBytes("files/px/${pixelKey(emoji)}.png").decodeToImageBitmap() }.getOrNull()
    }

/**
 * A imagem de uma palavra em pixel art (tirada do emoji do Noto, 24 × 24, sem suavizar).
 * Enquanto carrega, ou se não houver desenho para esse emoji, mostra o próprio emoji.
 * É decoração: o significado já está escrito ao lado, então o leitor de tela pula.
 */
@Composable
fun PixelEmoji(emoji: String, size: Dp, modifier: Modifier = Modifier) {
    val bitmap by produceState(cache[emoji], emoji) { value = loadPixel(emoji) }
    Box(modifier.size(size).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        val image = bitmap
        if (image != null) {
            Image(image, contentDescription = null, filterQuality = FilterQuality.None, modifier = Modifier.size(size))
        } else {
            Text(emoji, fontSize = with(LocalDensity.current) { (size * 0.8f).toSp() })
        }
    }
}
