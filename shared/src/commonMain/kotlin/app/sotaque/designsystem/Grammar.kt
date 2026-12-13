package app.sotaque.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sotaque.core.Block

/** Cada função da frase tem sempre a mesma cor, em todo o app. */
data class RoleStyle(val label: String, val strong: Color, val soft: Color)

private val Blue = Color(0xFF2F5FA8) to Color(0xFFDCE8FA)
private val Red = Color(0xFFB5432A) to Color(0xFFF8E1DA)
private val Green = Color(0xFF2A7246) to Color(0xFFDCEFE0)
private val Purple = Color(0xFF6D4691) to Color(0xFFEDE0F5)
private val Orange = Color(0xFF9A5B06) to Color(0xFFFCEBC8)
private val Teal = Color(0xFF17706B) to Color(0xFFD6F0EE)
private val Pink = Color(0xFF9C3565) to Color(0xFFF8DFEA)
private val Gray = Color(0xFF4C6158) to Color(0xFFE1EAE0)

private val ROLES: Map<String, RoleStyle> = listOf(
    Triple("subject", "sujeito", Blue),
    Triple("verb", "verbo", Red),
    Triple("object", "objeto", Green),
    Triple("noun", "nome", Green),
    Triple("time", "tempo", Purple),
    Triple("place", "lugar", Teal),
    Triple("adjective", "qualidade", Orange),
    Triple("negation", "negação", Pink),
    Triple("question", "pergunta", Pink),
    Triple("particle", "partícula", Gray),
    Triple("article", "artigo", Gray),
    Triple("preposition", "preposição", Gray),
    Triple("number", "número", Purple),
    Triple("classifier", "contador", Teal),
    Triple("other", "complemento", Gray),
).associate { (key, label, colors) -> key to RoleStyle(label, colors.first, colors.second) }

fun roleStyle(role: String): RoleStyle = ROLES[role] ?: ROLES.getValue("other")

/** A frase em blocos coloridos: palavra em cima, significado no meio, função embaixo. */
@Composable
fun GrammarBlocks(blocks: List<Block>, languageCode: String, modifier: Modifier = Modifier) {
    val direction = if (languageCode == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            blocks.forEach { block ->
                val style = roleStyle(block.role)
                val shape = RoundedCornerShape(12.dp)
                Column(
                    Modifier.background(style.soft, shape).border(2.dp, style.strong, shape).padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val word = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
                    Text(block.text, style = if (languageCode == "ar") word.copy(fontFamily = arabicFamily()) else word, color = SotaqueColors.Ink)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(block.gloss, style = MaterialTheme.typography.labelSmall, color = SotaqueColors.Ink)
                        Text(style.label.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = style.strong)
                    }
                }
            }
        }
    }
}
