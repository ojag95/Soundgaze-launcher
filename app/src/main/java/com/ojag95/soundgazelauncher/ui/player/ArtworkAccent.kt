package com.ojag95.soundgazelauncher.ui.player

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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

@Immutable
data class ArtworkColors(
    val accent: Color? = null,
    val dominant: Color? = null,
)

@Composable
fun rememberArtworkColors(
    artwork: ImageBitmap?,
    extractAccent: Boolean,
    extractDominant: Boolean,
): ArtworkColors {
    val enabled = extractAccent || extractDominant
    val colors by produceState(initialValue = ArtworkColors(), artwork, extractAccent, extractDominant) {
        value = if (!enabled || artwork == null) {
            ArtworkColors()
        } else {
            withContext(Dispatchers.Default) {
                extractColors(artwork, extractAccent = extractAccent, extractDominant = extractDominant)
            }
        }
    }
    return colors
}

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

private const val PALETTE_BITMAP_SIZE = 112

private fun extractColors(
    image: ImageBitmap,
    extractAccent: Boolean,
    extractDominant: Boolean,
): ArtworkColors {
    val raw = image.asAndroidBitmap()
    val scaled = Bitmap.createScaledBitmap(raw, PALETTE_BITMAP_SIZE, PALETTE_BITMAP_SIZE, true)
    val softwareBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        scaled.config == Bitmap.Config.HARDWARE
    ) {
        scaled.copy(Bitmap.Config.ARGB_8888, false) ?: return ArtworkColors()
    } else {
        scaled
    }
    val palette = Palette.from(softwareBitmap)
        .resizeBitmapArea(0)
        .maximumColorCount(16)
        .generate()

    val accent = if (extractAccent) {
        val swatch = palette.vibrantSwatch
            ?: palette.lightVibrantSwatch
            ?: palette.dominantSwatch
        swatch?.let { ensureReadableOnDark(Color(it.rgb)) }
    } else null

    val dominant = if (extractDominant) {
        val swatch = palette.dominantSwatch
            ?: palette.darkVibrantSwatch
            ?: palette.darkMutedSwatch
            ?: palette.vibrantSwatch
        swatch?.let { ensureDarkBackground(Color(it.rgb)) }
    } else null

    return ArtworkColors(accent = accent, dominant = dominant)
}

private fun ensureReadableOnDark(color: Color): Color = when {
    color.luminance() < 0.08f -> lerp(color, Color.White, 0.55f)
    color.luminance() < 0.2f -> lerp(color, Color.White, 0.3f)
    else -> color
}

private fun ensureDarkBackground(color: Color): Color = when {
    color.luminance() > 0.35f -> lerp(color, Color.Black, 0.65f)
    color.luminance() > 0.18f -> lerp(color, Color.Black, 0.45f)
    color.luminance() > 0.08f -> lerp(color, Color.Black, 0.25f)
    else -> color
}
