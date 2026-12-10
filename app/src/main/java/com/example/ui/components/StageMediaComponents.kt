package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.data.CommissionStatus
import com.example.ui.theme.StageAmberProgress
import com.example.ui.theme.StageChampagneGold
import com.example.ui.theme.StageCrimsonLike
import com.example.ui.theme.StageEmeraldSuccess
import com.example.ui.utils.ImageCodec
import kotlin.math.abs
import kotlin.math.sin

object StudioArtPresets {
    data class Preset(val key: String, val label: String, val resId: Int)

    val all = listOf(
        Preset("charcoal", "Charcoal Study", R.drawable.img_art_charcoal),
        Preset("courtyard", "Campus Courtyard", R.drawable.img_art_courtyard),
        Preset("vinyl", "Analog Vinyl", R.drawable.img_music_vinyl),
        Preset("hero", "Studio Session", R.drawable.img_stage_hero)
    )

    fun resolveResId(key: String): Int = when (key) {
        "charcoal" -> R.drawable.img_art_charcoal
        "courtyard" -> R.drawable.img_art_courtyard
        "vinyl" -> R.drawable.img_music_vinyl
        "hero" -> R.drawable.img_stage_hero
        else -> R.drawable.img_art_charcoal
    }
}

@Composable
fun StageArtworkImage(
    artworkKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val decodedBitmap = remember(artworkKey) { ImageCodec.decodeDataUri(artworkKey) }
    when {
        decodedBitmap != null -> {
            Image(
                bitmap = decodedBitmap,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        artworkKey.startsWith("http") || artworkKey.startsWith("content://") -> {
            AsyncImage(
                model = artworkKey,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        else -> {
            Image(
                painter = painterResource(id = StudioArtPresets.resolveResId(artworkKey)),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
    }
}

@Composable
fun ArtistAvatar(
    avatarKey: String,
    displayName: String,
    size: Dp = 40.dp,
    highlightRing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ringModifier = if (highlightRing) {
        Modifier.border(
            width = 2.dp,
            brush = Brush.linearGradient(
                colors = listOf(StageChampagneGold, MaterialTheme.colorScheme.primary)
            ),
            shape = CircleShape
        ).padding(2.5.dp)
    } else {
        Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
    }

    Box(
        modifier = modifier
            .size(size)
            .then(ringModifier)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (avatarKey.isNotBlank()) {
            StageArtworkImage(
                artworkKey = avatarKey,
                contentDescription = "$displayName avatar",
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = displayName.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun DoubleTapHeartOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(
            initialScale = 0.4f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
        ) + fadeIn(tween(120)),
        exit = scaleOut(targetScale = 1.25f) + fadeOut(tween(240)),
        modifier = modifier
    ) {
        Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.94f),
            modifier = Modifier.size(88.dp)
        )
    }
}

@Composable
fun MusicTrackPlayerCard(
    postId: String,
    title: String,
    artistName: String,
    artworkKey: String,
    durationSec: Long,
    playbackState: AudioPlaybackState,
    onTogglePlay: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onDoubleTap: () -> Unit,
    showHeartOverlay: Boolean,
    modifier: Modifier = Modifier
) {
    val isThisActive = playbackState.activePostId == postId
    val isPlaying = isThisActive && playbackState.isPlaying
    val progress = if (isThisActive) playbackState.progress else 0f

    val wavePhase = if (isPlaying) {
        val infiniteTransition = rememberInfiniteTransition(label = "wave")
        val animatedPhase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 6.283f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wavePhase"
        )
        animatedPhase
    } else {
        0f
    }

    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveBarColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(postId) {
                detectTapGestures(onDoubleTap = { onDoubleTap() })
            }
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF141418),
                        Color(0xFF1E1E24)
                    )
                )
            )
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    StageArtworkImage(
                        artworkKey = artworkKey,
                        contentDescription = "$title album art",
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(14.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = artistName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isPlaying) "Playing campus audio stem" else "Audio preview • ${formatDuration(durationSec)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StageChampagneGold
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier
                        .size(52.dp)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onTogglePlay)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause track" else "Play track",
                            tint = Color(0xFF111113),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            // Animated Waveform Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
            ) {
                val barCount = 34
                val gap = 4.dp.toPx()
                val totalGaps = gap * (barCount - 1)
                val barWidth = ((size.width - totalGaps) / barCount).coerceAtLeast(2f)
                val activeCut = (progress * barCount).toInt()

                for (i in 0 until barCount) {
                    val baseAmp = 0.28f + 0.52f * abs(sin(i * 0.63f + 0.4f))
                    val liveBoost = if (isPlaying) {
                        0.2f * abs(sin(wavePhase + i * 0.45f))
                    } else 0f
                    val barH = size.height * (baseAmp + liveBoost).coerceIn(0.18f, 1f)
                    val x = i * (barWidth + gap)
                    val y = (size.height - barH) / 2f
                    val color = when {
                        isThisActive && i <= activeCut -> activeColor
                        else -> Color.White.copy(alpha = 0.24f)
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }
            }

            if (isThisActive) {
                Slider(
                    value = progress,
                    onValueChange = onSeekFraction,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = activeColor,
                        inactiveTrackColor = inactiveBarColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        DoubleTapHeartOverlay(
            visible = showHeartOverlay,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

fun formatDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val mins = safe / 60L
    val secs = safe % 60L
    return "%d:%02d".format(mins, secs)
}

@Composable
fun CommissionStatusChip(status: CommissionStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        CommissionStatus.REQUESTED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
        CommissionStatus.ACCEPTED -> Color(0xFFE0F2FE) to Color(0xFF0369A1)
        CommissionStatus.IN_PROGRESS -> StageAmberProgress.copy(alpha = 0.14f) to StageAmberProgress
        CommissionStatus.COMPLETED -> StageEmeraldSuccess.copy(alpha = 0.14f) to StageEmeraldSuccess
        CommissionStatus.DECLINED -> StageCrimsonLike.copy(alpha = 0.14f) to StageCrimsonLike
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun StageEmptyState(
    icon: ImageVector = Icons.Filled.Brush,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(4.dp))
            Surface(
                color = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onAction)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp)
                )
            }
        }
    }
}
