package com.example.ui.components

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.model.AvatarStyle
import com.example.data.model.MediaType
import com.example.data.model.Post
import com.example.data.model.StudioMediaPreset
import com.example.ui.theme.AmberSpark
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PulseCoral
import com.example.util.ImageHelper
import kotlinx.coroutines.delay
import java.io.File

@DrawableRes
fun presetDrawableRes(mediaKey: String?): Int? {
    return when (mediaKey) {
        StudioMediaPreset.NEON_CITY.key -> R.drawable.img_reel_neon_city_1796728817237
        StudioMediaPreset.VINYL_STUDIO.key -> R.drawable.img_reel_vinyl_studio_1796728817313
        StudioMediaPreset.ALPINE_RIDGE.key -> R.drawable.img_reel_alpine_ridge_1796728818300
        StudioMediaPreset.ESPRESSO_ART.key -> R.drawable.img_reel_espresso_art_1796728817599
        else -> null
    }
}

@OptIn(UnstableApi::class)
@Composable
fun PostMediaCanvas(
    post: Post,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    autoPlay: Boolean = true,
    onDoubleTapLike: () -> Unit = {}
) {
    val context = LocalContext.current
    val decodedBitmap = remember(post.imageBase64) {
        ImageHelper.decodeBase64ToImageBitmap(post.imageBase64)
    }
    val presetRes = remember(post.mediaKey) { presetDrawableRes(post.mediaKey) }
    val isReel = MediaType.fromWire(post.mediaType) == MediaType.REEL

    val playableVideoUri = remember(post.localVideoUri, interactive) {
        if (!interactive || post.localVideoUri.isNullOrBlank()) null
        else {
            val parsed = Uri.parse(post.localVideoUri)
            if (parsed.scheme == "file") {
                val path = parsed.path
                if (path != null && File(path).exists()) parsed else null
            } else {
                parsed
            }
        }
    }

    var isPlaying by remember(post.id, autoPlay) { mutableStateOf(autoPlay) }
    var showHeartBurst by remember { mutableStateOf(false) }
    var showPlayIndicator by remember { mutableStateOf(false) }

    val exoPlayer = remember(playableVideoUri) {
        if (playableVideoUri != null) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(playableVideoUri))
                repeatMode = Player.REPEAT_MODE_ALL
                playWhenReady = autoPlay
                prepare()
            }
        } else null
    }

    LaunchedEffect(exoPlayer, isPlaying) {
        exoPlayer?.playWhenReady = isPlaying
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer?.release()
        }
    }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(700L)
            showHeartBurst = false
        }
    }

    LaunchedEffect(showPlayIndicator) {
        if (showPlayIndicator) {
            delay(550L)
            showPlayIndicator = false
        }
    }

    val gestureModifier = if (interactive) {
        Modifier.pointerInput(post.id) {
            detectTapGestures(
                onDoubleTap = {
                    showHeartBurst = true
                    onDoubleTapLike()
                },
                onTap = {
                    if (isReel || playableVideoUri != null) {
                        isPlaying = !isPlaying
                        showPlayIndicator = true
                    }
                }
            )
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .background(ObsidianBg)
            .then(gestureModifier)
    ) {
        // Poster / fallback image layer
        when {
            decodedBitmap != null -> {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = post.caption,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            presetRes != null -> {
                Image(
                    painter = painterResource(id = presetRes),
                    contentDescription = post.caption,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                AmbientGradientPoster(category = post.category, modifier = Modifier.fillMaxSize())
            }
        }

        // Live ExoPlayer layer for edited/uploaded video reels
        if (exoPlayer != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    }
                },
                update = { view ->
                    if (view.player != exoPlayer) view.player = exoPlayer
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top & bottom contrast scrims for legibility over full-bleed visuals
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.55f),
                        0.28f to Color.Transparent,
                        0.55f to Color.Transparent,
                        1.0f to ObsidianBg.copy(alpha = 0.92f)
                    )
                )
        )

        // Subtle ambient progress bar at very bottom of REEL posts
        if (isReel && interactive) {
            ReelProgressLine(
                isPlaying = isPlaying,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            )
        }

        // Double-tap heart burst animation
        AnimatedVisibility(
            visible = showHeartBurst,
            enter = scaleIn(
                initialScale = 0.35f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f)
            ) + fadeIn(tween(100)),
            exit = scaleOut(targetScale = 1.35f, animationSpec = tween(260)) + fadeOut(tween(260)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = "Liked",
                tint = PulseCoral,
                modifier = Modifier.size(104.dp)
            )
        }

        // Tap-to-pause/play feedback indicator
        AnimatedVisibility(
            visible = showPlayIndicator && !showHeartBurst,
            enter = scaleIn(initialScale = 0.7f) + fadeIn(tween(120)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = if (isPlaying) "Playing reel" else "Paused reel",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReelProgressLine(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "reelProgress")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "progressFraction"
    )
    val displayedProgress = if (isPlaying) progress else 0.42f

    Box(
        modifier = modifier
            .height(2.5.dp)
            .background(Color.White.copy(alpha = 0.22f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(displayedProgress.coerceIn(0.02f, 1f))
                .height(2.5.dp)
                .background(
                    Brush.horizontalGradient(listOf(PulseCoral, NeonCyan))
                )
        )
    }
}

@Composable
fun AmbientGradientPoster(
    category: String,
    modifier: Modifier = Modifier
) {
    val palette = when (category.lowercase()) {
        "music" -> listOf(Color(0xFF2B1055), PulseCoral, Color(0xFF1A0E2E))
        "travel" -> listOf(Color(0xFF0A2E38), NeonCyan, Color(0xFF12182B))
        "food" -> listOf(Color(0xFF3A1C12), AmberSpark, Color(0xFF1B1218))
        "tech", "gaming" -> listOf(Color(0xFF0E1330), NeonCyan, Color(0xFF2D124B))
        else -> listOf(Color(0xFF281238), PulseCoral, Color(0xFF0D0B14))
    }
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.linearGradient(
                colors = palette,
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.08f),
            radius = size.minDimension * 0.42f,
            center = Offset(size.width * 0.78f, size.height * 0.28f)
        )
        drawCircle(
            color = NeonCyan.copy(alpha = 0.10f),
            radius = size.minDimension * 0.32f,
            center = Offset(size.width * 0.22f, size.height * 0.65f)
        )
    }
}

@Composable
fun CreatorAvatar(
    avatarKey: String?,
    displayName: String,
    size: Dp = 44.dp,
    showStoryRing: Boolean = true,
    avatarBase64: String? = null
) {
    val style = AvatarStyle.fromKey(avatarKey)
    val decodedPhoto = remember(avatarBase64) {
        ImageHelper.decodeBase64ToImageBitmap(avatarBase64)
    }
    val gradientColors = when (style) {
        AvatarStyle.CORAL -> listOf(PulseCoral, AmberSpark)
        AvatarStyle.CYAN -> listOf(NeonCyan, Color(0xFF4B7BFF))
        AvatarStyle.AMBER -> listOf(AmberSpark, PulseCoral)
        AvatarStyle.VIOLET -> listOf(Color(0xFF9B5DE5), NeonCyan)
        AvatarStyle.EMERALD -> listOf(Color(0xFF00F5D4), Color(0xFF00BBF9))
    }

    val ringModifier = if (showStoryRing) {
        Modifier
            .size(size)
            .clip(CircleShape)
            .border(2.dp, Brush.linearGradient(gradientColors), CircleShape)
            .padding(3.dp)
    } else {
        Modifier.size(size)
    }

    Box(
        modifier = ringModifier
            .clip(CircleShape)
            .background(Brush.linearGradient(gradientColors.map { it.copy(alpha = 0.35f) })),
        contentAlignment = Alignment.Center
    ) {
        if (decodedPhoto != null) {
            Image(
                bitmap = decodedPhoto,
                contentDescription = "$displayName profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = style.emoji,
                fontSize = (size.value * 0.44f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun RankingInsightChip(
    reason: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.55f),
        border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = reason,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

fun formatCompactCount(count: Long): String {
    return when {
        count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0)
        count >= 1_000 -> String.format("%.1fK", count / 1_000.0)
        else -> count.toString()
    }
}
