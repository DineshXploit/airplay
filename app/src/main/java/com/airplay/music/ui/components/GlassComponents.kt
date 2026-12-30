package com.airplay.music.ui.components

import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.airplay.music.ui.theme.LocalGlassTokens
import kotlin.math.abs

/**
 * Multi-tone ambient background canvas that makes Liquid Glass clearly visible
 * in BOTH dark mode and light mode (never flat white).
 */
@Composable
fun AmbientGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val accent = tokens.accent

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(tokens.backgroundBase, tokens.backgroundMid, tokens.backgroundEnd),
                    start = Offset.Zero,
                    end = Offset(1000f, 2200f)
                )
            )
    ) {
        content()
    }
}

/**
 * Reusable Liquid Glass surface with top specular rim, subtle bottom edge,
 * outer hairline border, and soft elevation shadow.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    strong: Boolean = false,
    elevation: Dp = 6.dp,
    tint: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val baseFill = tint ?: if (strong) tokens.surfaceStrong else tokens.surface
    val rimBrush = Brush.verticalGradient(
        colors = listOf(tokens.topHighlight, tokens.border, tokens.bottomEdge)
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (tokens.isDark) 0.45f else 0.14f),
                spotColor = Color.Black.copy(alpha = if (tokens.isDark) 0.45f else 0.14f)
            )
            .clip(shape)
            .background(baseFill)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (tokens.isDark) 0.11f else 0.28f),
                        Color.Transparent
                    )
                )
            )
            .border(width = 1.dp, brush = rimBrush, shape = shape),
        content = content
    )
}

/**
 * Unified Liquid Glass progress slider used across Now Playing and Mini Player.
 * Plain solid knob at rest; smoothly enlarges into a translucent glass lens while dragging.
 */
@Composable
fun LiquidProgressSlider(
    valueFraction: Float,
    onValueChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChanging: ((Float) -> Unit)? = null,
    interactive: Boolean = true,
    height: Dp = 32.dp
) {
    val tokens = LocalGlassTokens.current
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(valueFraction) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }

    val activeFraction = if (isDragging) dragFraction else valueFraction.coerceIn(0f, 1f)
    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.55f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "thumbScale"
    )
    val trackHeightDp by animateDpAsState(
        targetValue = if (isDragging) 6.dp else 4.dp,
        animationSpec = tween(140),
        label = "trackHeight"
    )

    val trackBg = if (tokens.isDark) Color.White.copy(alpha = 0.24f) else Color(0xFF0F172A).copy(alpha = 0.16f)
    val activeFill = tokens.accentReadable

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1).toFloat() }
            .then(
                if (interactive) {
                    Modifier
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val f = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                                onValueChanging?.invoke(f)
                                onValueChangeFinished(f)
                            }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    isDragging = true
                                    dragFraction = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                                    onValueChanging?.invoke(dragFraction)
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    dragFraction = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                                    onValueChanging?.invoke(dragFraction)
                                },
                                onDragEnd = {
                                    isDragging = false
                                    onValueChangeFinished(dragFraction)
                                },
                                onDragCancel = {
                                    isDragging = false
                                }
                            )
                        }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val th = trackHeightDp.toPx()
            val pad = if (interactive) 8.dp.toPx() else 0f
            val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
            val startX = pad

            // Track background
            drawRoundRect(
                color = trackBg,
                topLeft = Offset(startX, cy - th / 2f),
                size = Size(usableW, th),
                cornerRadius = CornerRadius(th / 2f, th / 2f)
            )
            // Active fill
            val filledW = usableW * activeFraction
            if (filledW > 0f) {
                drawRoundRect(
                    color = activeFill,
                    topLeft = Offset(startX, cy - th / 2f),
                    size = Size(filledW, th),
                    cornerRadius = CornerRadius(th / 2f, th / 2f)
                )
            }
            if (interactive) {
                val cx = startX + filledW
                val baseRadius = 7.dp.toPx()
                val r = baseRadius * thumbScale
                if (isDragging) {
                    // Liquid Glass lens while dragging
                    drawCircle(
                        color = Color.White.copy(alpha = 0.28f),
                        radius = r,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.92f),
                        radius = r,
                        center = Offset(cx, cy),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx())
                    )
                } else {
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.22f),
                        radius = r + 1.dp.toPx(),
                        center = Offset(cx, cy + 1.dp.toPx())
                    )
                    drawCircle(
                        color = if (tokens.isDark) Color.White else Color(0xFF0F172A),
                        radius = r,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}

/**
 * Animated 3-bar playback indicator shown on the currently playing track row
 * so Home never displays duplicate pause buttons.
 */
@Composable
fun PlayingBarsIndicator(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    color: Color = LocalGlassTokens.current.accentReadable
) {
    val transition = rememberInfiniteTransition(label = "eqBars")
    val b1 by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "b1"
    )
    val b2 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "b2"
    )
    val b3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(370), RepeatMode.Reverse),
        label = "b3"
    )
    val heights = if (isPlaying) listOf(b1, b2, b3) else listOf(0.3f, 0.3f, 0.3f)

    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        heights.forEach { h ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((16f * h).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

/**
 * Deterministic unique fallback artwork palette so tracks without embedded covers
 * never show the same boring repeated placeholder.
 */
private val ArtPalettes = listOf(
    listOf(Color(0xFF0B3954), Color(0xFF0E6BA8), Color(0xFF19A7CE)),
    listOf(Color(0xFF7C2D12), Color(0xFFEA580C), Color(0xFFF59E0B)),
    listOf(Color(0xFF064E3B), Color(0xFF059669), Color(0xFF34D399)),
    listOf(Color(0xFF1E293B), Color(0xFF0284C7), Color(0xFF38BDF8)),
    listOf(Color(0xFF881337), Color(0xFFE11D48), Color(0xFFFB7185)),
    listOf(Color(0xFF14532D), Color(0xFF16A34A), Color(0xFF86EFAC)),
    listOf(Color(0xFF312E81), Color(0xFF0F766E), Color(0xFF2DD4BF)),
    listOf(Color(0xFF451A03), Color(0xFFB45309), Color(0xFFFCD34D))
)

@Composable
fun ArtworkImage(
    uri: Uri?,
    seedText: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    showInitial: Boolean = true
) {
    val context = LocalContext.current
    val paletteIndex = remember(seedText) { abs(seedText.hashCode()) % ArtPalettes.size }
    val colors = ArtPalettes[paletteIndex]
    val initial = remember(seedText) {
        seedText.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"
    }

    // Monochrome vinyl shown when a song has no artwork
    val fallback: @Composable () -> Unit = {
        Canvas(modifier = Modifier.fillMaxSize().background(Color(0xFF2C2C2E))) {
            val r = size.minDimension / 2f
            drawCircle(Color(0xFF0E0E0F), radius = r * 0.9f)
            for (i in 1..4) drawCircle(
                Color.White.copy(alpha = 0.09f),
                radius = r * (0.4f + i * 0.1f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f)
            )
            drawCircle(Color(0xFFD1D1D6), radius = r * 0.32f)
            drawCircle(Color(0xFF0E0E0F), radius = r * 0.07f)
        }
    }

    Box(modifier = modifier.clip(shape)) {
        if (uri != null) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(uri)
                    .crossfade(true)
                    .build(),
                contentDescription = seedText,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { fallback() },
                error = { fallback() }
            )
        } else {
            fallback()
        }
    }
}

fun formatDurationMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

/**
 * Clean 4-icon-free glass circular button used for header/player actions.
 */
@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    tint: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .pointerInput(onClick) {
                detectTapGestures { onClick() }
            },
        shape = CircleShape,
        elevation = 4.dp,
        tint = tint
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center, content = content)
    }
}
