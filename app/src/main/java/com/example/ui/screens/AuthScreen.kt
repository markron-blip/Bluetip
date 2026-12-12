package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PulseCoral

private data class InterestPreviewChip(
    val label: String,
    val dotColor: Color,
    val isSparkle: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingAutoSignIn by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var highlightedChip by remember { mutableStateOf("Interest-Based Feed") }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingAutoSignIn = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingAutoSignIn = false
            },
            scope = scope
        )
    }

    val topRowChips = remember {
        listOf(
            InterestPreviewChip("Interest-Based Feed", Color(0xFFDCE4FF), isSparkle = true),
            InterestPreviewChip("Photography", Color(0xFFC5CCDF))
        )
    }
    val bottomRowChips = remember {
        listOf(
            InterestPreviewChip("Travel", Color(0xFF39C878)),
            InterestPreviewChip("Cooking", Color(0xFFF3A73C)),
            InterestPreviewChip("Tech", Color(0xFF4993F0)),
            InterestPreviewChip("Music", Color(0xFFF25961))
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0E1B3E),
                        Color(0xFF1A224D),
                        Color(0xFF281949),
                        Color(0xFF171333)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(1100f, 2200f)
                )
            )
    ) {
        // Cosmic wave curves + radial emblem glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-left blue atmospheric glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF2B59A8).copy(alpha = 0.24f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.18f, h * 0.14f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.18f, h * 0.14f)
            )

            // Center-right purple atmospheric glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF7B3CA8).copy(alpha = 0.26f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.85f, h * 0.30f),
                    radius = w * 0.75f
                ),
                radius = w * 0.75f,
                center = Offset(w * 0.85f, h * 0.30f)
            )

            // Subtle flowing light ribbon curves around hero
            val wave1 = Path().apply {
                moveTo(-w * 0.1f, h * 0.31f)
                cubicTo(
                    w * 0.24f, h * 0.22f,
                    w * 0.56f, h * 0.39f,
                    w * 1.12f, h * 0.24f
                )
            }
            drawPath(
                path = wave1,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF6B7CFF).copy(alpha = 0.04f),
                        Color(0xFF9C7AFF).copy(alpha = 0.18f),
                        Color(0xFFE075C5).copy(alpha = 0.10f)
                    )
                ),
                style = Stroke(width = 36f, cap = StrokeCap.Round)
            )

            val wave2 = Path().apply {
                moveTo(-w * 0.1f, h * 0.25f)
                cubicTo(
                    w * 0.35f, h * 0.36f,
                    w * 0.72f, h * 0.20f,
                    w * 1.1f, h * 0.34f
                )
            }
            drawPath(
                path = wave2,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF4CC9FF).copy(alpha = 0.06f),
                        Color(0xFF8A76FF).copy(alpha = 0.14f),
                        Color(0xFFFF8F70).copy(alpha = 0.06f)
                    )
                ),
                style = Stroke(width = 20f, cap = StrokeCap.Round)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(10.dp))

                // Hero infinity emblem surrounded by floating arc icons
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(226.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Ambient glow directly behind the infinity mark
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF7D5FFF).copy(alpha = 0.30f),
                                    Color(0xFF4DC4FF).copy(alpha = 0.12f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width / 2f, size.height * 0.56f),
                                radius = size.width * 0.38f
                            ),
                            radius = size.width * 0.38f,
                            center = Offset(size.width / 2f, size.height * 0.56f)
                        )
                    }

                    // Semicircle arc of subtle creative icons
                    FloatingHeroIcon(Icons.Filled.Movie, offsetX = (-68).dp, offsetY = (-76).dp)
                    FloatingHeroIcon(Icons.Outlined.Image, offsetX = 68.dp, offsetY = (-76).dp)
                    FloatingHeroIcon(Icons.Filled.PhotoCamera, offsetX = (-122).dp, offsetY = (-34).dp)
                    FloatingHeroIcon(Icons.Filled.MusicNote, offsetX = 122.dp, offsetY = (-34).dp)
                    FloatingHeroIcon(Icons.Filled.Favorite, offsetX = (-140).dp, offsetY = 22.dp)
                    FloatingHeroIcon(Icons.Outlined.RestaurantMenu, offsetX = 140.dp, offsetY = 22.dp)
                    FloatingHeroIcon(Icons.Outlined.Explore, offsetX = (-110).dp, offsetY = 74.dp)
                    FloatingHeroIcon(Icons.AutoMirrored.Filled.DirectionsRun, offsetX = 110.dp, offsetY = 74.dp)

                    Image(
                        painter = painterResource(id = R.drawable.ic_bluetip_hero_emblem),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .offset(y = 12.dp)
                            .width(214.dp)
                            .height(136.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "INTERESTS / FEEDLOOP",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.6.sp
                    ),
                    color = Color(0xFFC5CCE6),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Social video, photo & interest feeds\nDiscover what moves you",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    ),
                    color = Color(0xFFD9E0F7),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Constellation lines + star nodes behind interest chips
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(94.dp)
                    ) {
                        val p1 = Offset(size.width * 0.52f, size.height * 0.08f)
                        val p2 = Offset(size.width * 0.85f, size.height * 0.56f)
                        val p3 = Offset(size.width * 0.30f, size.height * 0.88f)
                        val p4 = Offset(size.width * 0.14f, size.height * 0.52f)

                        val lineColor = Color(0xFF7B8FE6).copy(alpha = 0.28f)
                        drawLine(lineColor, p1, p2, strokeWidth = 2f)
                        drawLine(lineColor, p1, p4, strokeWidth = 2f)
                        drawLine(lineColor, p4, p3, strokeWidth = 2f)
                        drawLine(lineColor, p3, p2, strokeWidth = 2f)

                        drawStarNode(p1, Color(0xFF81B2FF))
                        drawStarNode(p2, Color(0xFFFFD08B))
                        drawStarNode(p3, Color(0xFFFF9866))
                        drawStarNode(p4, Color(0xFF9F84FF))
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            topRowChips.forEach { chip ->
                                InterestPill(
                                    chip = chip,
                                    selected = highlightedChip == chip.label,
                                    onClick = { highlightedChip = chip.label }
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            bottomRowChips.forEach { chip ->
                                InterestPill(
                                    chip = chip,
                                    selected = highlightedChip == chip.label,
                                    onClick = { highlightedChip = chip.label }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Frosted dark translucent bottom sign-in card
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF282B4D).copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Your customized feed is ready",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (highlightedChip == "Interest-Based Feed") {
                                "Sign in to explore your interests"
                            } else {
                                "Sign in to explore $highlightedChip & more"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = Color(0xFFB8C0DF),
                            textAlign = TextAlign.Center
                        )

                        if (!errorMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        val busy = isLoading || isCheckingAutoSignIn
                        Button(
                            onClick = {
                                isLoading = true
                                errorMessage = null
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { isLoading = false }
                                )
                            },
                            enabled = !busy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF1F2330),
                                disabledContainerColor = Color.White.copy(alpha = 0.78f),
                                disabledContentColor = Color(0xFF1F2330)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            if (busy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color(0xFF4285F4),
                                    strokeWidth = 2.4.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Signing in...",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp
                                    )
                                )
                            } else {
                                GoogleGMark(modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Sign in with Google",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color(0xFFA0A9CA))) {
                                    append("By signing in, you agree to our ")
                                }
                                withStyle(
                                    SpanStyle(
                                        color = Color(0xFF5CA8FF),
                                        fontWeight = FontWeight.Medium
                                    )
                                ) {
                                    append("Terms & Privacy Policy")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showTermsDialog = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("terms_privacy_button")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Discover • Watch • Share • Connect",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        letterSpacing = 0.4.sp
                    ),
                    color = Color(0xFF9EA7C9),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text("Terms, Privacy & Account Help") },
            text = {
                Text(
                    "Bluetip uses Google Sign-In so your profile, likes, reels, and creator connections stay linked securely to your account. Location sharing on the Explore map is strictly opt-in and can be turned off anytime.\n\nNeed help accessing your Google account? Open Google Account Recovery below."
                )
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) {
                    Text("Got it", color = NeonCyan)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showTermsDialog = false
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://accounts.google.com/signin/recovery")
                        )
                        context.startActivity(intent)
                    }
                ) {
                    Text("Account Recovery", color = PulseCoral)
                }
            }
        )
    }
}

@Composable
private fun FloatingHeroIcon(
    icon: ImageVector,
    offsetX: Dp,
    offsetY: Dp
) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Color(0xFFB5BDE0).copy(alpha = 0.34f),
        modifier = Modifier
            .offset(x = offsetX, y = offsetY)
            .size(22.dp)
    )
}

@Composable
private fun InterestPill(
    chip: InterestPreviewChip,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) {
            Color(0xFF333963).copy(alpha = 0.92f)
        } else {
            Color(0xFF1F2445).copy(alpha = 0.78f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                chip.dotColor.copy(alpha = 0.75f)
            } else {
                Color.White.copy(alpha = 0.14f)
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (chip.isSparkle) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = chip.dotColor,
                    modifier = Modifier.size(13.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(chip.dotColor)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = chip.label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = Color(0xFFE7ECFF),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GoogleGMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.21f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        // Blue right-bottom arc
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -15f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 55f,
            sweepAngle = 92f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Yellow left arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 145f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Red top arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 213f,
            sweepAngle = 98f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Blue horizontal bar
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width - inset, size.height * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStarNode(
    center: Offset,
    color: Color
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.55f), Color.Transparent),
            center = center,
            radius = 22f
        ),
        radius = 22f,
        center = center
    )
    drawCircle(
        color = color.copy(alpha = 0.95f),
        radius = 5f,
        center = center
    )
}
