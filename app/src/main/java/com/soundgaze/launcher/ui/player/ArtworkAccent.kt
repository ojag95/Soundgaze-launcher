package com.soundgaze.launcher.ui.player

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Extrae en segundo plano un color de acento legible a partir de la portada.
 * Mientras se calcula el nuevo, conserva el anterior para evitar parpadeos.
 * Devuelve `null` si está desactivado o no hay portada.
 */
@Composable
fun rememberArtworkAccent(artwork: ImageBitmap?, enabled: Boolean): Color? {
    val accent by produceState<Color?>(initialValue = null, artwork, enabled) {
        value = if (!enabled || artwork == null) {
            null
        } else {
            withContext(Dispatchers.Default) { extractAccent(artwork) }
        }
    }
    return accent
}

/**
 * Sustituye el color primario del tema por [accent] (animado), dejando el resto
 * del esquema intacto. Con `null` se vuelve suavemente al color del tema.
 */
@Composable
fun ArtworkAccentTheme(accent: Color?, content: @Composable () -> Unit) {
    val base = MaterialTheme.colorScheme
    val primary by animateColorAsState(
        targetValue = accent ?: base.primary,
        animationSpec = tween(durationMillis = 600),
        label = "accent",
    )
    val onPrimary = if (primary.luminance() > 0.5f) Color.Black else Color.White
    MaterialTheme(
        colorScheme = base.copy(primary = primary, onPrimary = onPrimary),
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content,
    )
}

private fun extractAccent(image: ImageBitmap): Color? {
    var bitmap = image.asAndroidBitmap()
    // Palette no puede leer bitmaps en memoria de GPU.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
        bitmap = bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: return null
    }
    val palette = Palette.from(bitmap).maximumColorCount(16).generate()
    val swatch = palette.vibrantSwatch
        ?: palette.lightVibrantSwatch
        ?: palette.dominantSwatch
        ?: return null
    return ensureReadableOnDark(Color(swatch.rgb))
}

/** Aclara colores demasiado oscuros para que destaquen sobre el fondo negro. */
private fun ensureReadableOnDark(color: Color): Color = when {
    color.luminance() < 0.08f -> lerp(color, Color.White, 0.55f)
    color.luminance() < 0.2f -> lerp(color, Color.White, 0.3f)
    else -> color
}
