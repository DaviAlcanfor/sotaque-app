package app.sotaque

import app.sotaque.designsystem.pixelKey
import kotlin.test.Test
import kotlin.test.assertEquals

class PixelEmojiTest {

    @Test
    fun theFileNameIsTheCodepointsWithoutTheVariationSelector() {
        assertEquals("1f34e", pixelKey("🍎"))
        assertEquals("2600", pixelKey("☀️"))
        assertEquals("31_20e3", pixelKey("1️⃣"))
        assertEquals("1f1eb_1f1f7", pixelKey("🇫🇷"))
    }
}
