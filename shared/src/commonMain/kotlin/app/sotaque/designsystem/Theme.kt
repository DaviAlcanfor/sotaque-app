package app.sotaque.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SotaqueColorScheme = lightColorScheme(
    primary = SotaqueColors.Floresta,
    onPrimary = SotaqueColors.Creme,
    secondary = SotaqueColors.Mostarda,
    onSecondary = SotaqueColors.Floresta,
    background = SotaqueColors.Background,
    onBackground = SotaqueColors.Ink,
    surface = SotaqueColors.Surface,
    onSurface = SotaqueColors.Ink,
    surfaceVariant = SotaqueColors.SurfaceSunk,
    onSurfaceVariant = SotaqueColors.InkMuted,
    outline = SotaqueColors.LineStrong,
    error = SotaqueColors.Danger,
    errorContainer = SotaqueColors.DangerSoft,
)

/** Raios do design system: md em botões e bolhas, lg em cartões. */
private val SotaqueShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(28.dp),
)

@Composable
fun SotaqueTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SotaqueColorScheme,
        typography = sotaqueTypography(),
        shapes = SotaqueShapes,
        content = content,
    )
}
