package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.onGoogleSignInClicked
import com.example.ui.theme.StageAlabaster
import com.example.ui.theme.StageAzure
import com.example.ui.theme.StageChampagneGold
import com.example.ui.theme.StageEditorialSerif
import com.example.ui.theme.StageNight
import com.example.ui.theme.StageObsidianInk
import com.example.ui.theme.StagePorcelain
import com.example.ui.theme.StageSlateMuted
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PreLoginLandingScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var heroRevealed by remember { mutableStateOf(false) }
    var showcaseRevealed by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        heroRevealed = true
        delay(160)
        showcaseRevealed = true
    }

    val triggerGoogleSignIn = {
        authError = null
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                authError = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StagePorcelain)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Editorial Spacer for sticky glass bar
            Spacer(modifier = Modifier.statusBarsPadding().height(68.dp))

            // Error Notice (if Google Sign-In returned an error)
            AnimatedVisibility(visible = authError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                ) {
                    Text(
                        text = authError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // 1. Apple-Style Editorial Hero Section
            AnimatedVisibility(
                visible = heroRevealed,
                enter = fadeIn(tween(500)) + slideInVertically(
                    initialOffsetY = { 32 },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
                )
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "STAGE FOR CAMPUS CREATORS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.8.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = StageAzure
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Your craft.\nCenter stage.",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 42.sp,
                            lineHeight = 46.sp
                        ),
                        color = StageObsidianInk,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "A dedicated portfolio network for university sketch artists, musicians, and illustrators. Share work, build a following, and accept paid commissions seamlessly.",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp),
                        color = StageSlateMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 500.dp)
                    )
                    Spacer(modifier = Modifier.height(24.dp))

                    // Primary Apple-Style Pill CTAs
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = triggerGoogleSignIn,
                            enabled = !isLoading,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StageObsidianInk,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("google_sign_in_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("Signing in...")
                            } else {
                                Text(
                                    text = "Sign in with Gmail",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                scope.launch { scrollState.animateScrollTo(780) }
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, StageObsidianInk.copy(alpha = 0.2f)),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("explore_preview_button")
                        ) {
                            Text(
                                text = "Learn more",
                                style = MaterialTheme.typography.labelLarge,
                                color = StageObsidianInk
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = StageSlateMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Verified Gmail sign-in required for campus creators & clients",
                            style = MaterialTheme.typography.labelSmall,
                            color = StageSlateMuted
                        )
                    }
                }
            }

            // 2. Editorial Hero Studio Frame
            AnimatedVisibility(
                visible = showcaseRevealed,
                enter = fadeIn(tween(650)) + slideInVertically(
                    initialOffsetY = { 48 },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
                )
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    shadowElevation = 2.dp,
                    border = BorderStroke(0.5.dp, Color(0xFFE5E5EA)),
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_stage_hero),
                            contentDescription = "Sunlit university art and music studio",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(20.dp)
                        ) {
                            Text(
                                text = "STUDIO EDITION",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "Designed for visual artists & musicians.",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // 3. Light Alabaster Medium Showcase Section (Apple Product Strip)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StageAlabaster)
                    .padding(vertical = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = "Built for every medium.",
                        style = MaterialTheme.typography.headlineLarge,
                        color = StageObsidianInk
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Curate a gallery-grade portfolio with lossless audio previews, high-resolution sketches, and transparent commission rates.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = StageSlateMuted
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    EditorialShowcaseCard(
                        category = "FINE ART & SKETCH",
                        title = "Charcoal & Graphite Studies",
                        caption = "Full-frame gallery presentation with instant appreciation & critique.",
                        imageRes = R.drawable.img_art_charcoal
                    )
                    EditorialShowcaseCard(
                        category = "MUSIC & PRODUCTION",
                        title = "Original Stems & Acoustic EPs",
                        caption = "Interactive waveform player built right into the campus feed.",
                        imageRes = R.drawable.img_music_vinyl
                    )
                    EditorialShowcaseCard(
                        category = "ARCHITECTURE & INK",
                        title = "Campus Courtyard Illustrations",
                        caption = "Offer custom prints and editorial commissions at your own rates.",
                        imageRes = R.drawable.img_art_courtyard
                    )
                }
            }

            // 4. Apple-Style Obsidian Contrast Section: Commissions & Direct Studio Chat
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StageNight)
                    .padding(horizontal = 24.dp, vertical = 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "COMMISSIONS, REIMAGINED",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                            color = StageChampagneGold
                        )
                        Text(
                            text = "From portfolio discovery to finished piece.",
                            style = MaterialTheme.typography.displayMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Need a custom portrait, club poster, or original soundtrack? Browse verified campus portfolios, review starting prices upfront, and collaborate in real time.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }

                    AppleFeatureRow(
                        icon = Icons.Filled.Brush,
                        title = "Instagram-Familiar Feed & Profiles",
                        body = "Follow campus creators, double-tap works, leave thoughtful comments, and explore by discipline."
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    AppleFeatureRow(
                        icon = Icons.Filled.GraphicEq,
                        title = "Live Music Previews",
                        body = "Play studio stems and acoustic recordings directly inside your feed with synchronized waveforms."
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    AppleFeatureRow(
                        icon = Icons.Filled.Handshake,
                        title = "Direct Messaging & Order Tracking",
                        body = "Submit commission briefs with clear budgets and track progress from Requested to Completed."
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFF16161A),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Step onto Stage.",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = StageEditorialSerif
                                ),
                                color = Color.White
                            )
                            Text(
                                text = "Sign in with your Google account to unlock the campus feed, message artists, and access Stage Studio AI feedback.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = triggerGoogleSignIn,
                                enabled = !isLoading,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = StageObsidianInk
                                ),
                                contentPadding = PaddingValues(horizontal = 26.dp, vertical = 14.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("footer_google_sign_in_button")
                            ) {
                                Text(
                                    text = "Continue with Google",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sticky Glassmorphic Apple-Style Top Navigation Bar
        Surface(
            color = StagePorcelain.copy(alpha = 0.92f),
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_stage_logo),
                            contentDescription = "Stage emblem",
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Text(
                            text = "Stage",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = StageEditorialSerif,
                                fontSize = 22.sp
                            ),
                            color = StageObsidianInk
                        )
                    }

                    Surface(
                        color = StageAzure,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(enabled = !isLoading, onClick = triggerGoogleSignIn)
                            .testTag("header_sign_in_pill")
                    ) {
                        Text(
                            text = if (isLoading) "Signing in..." else "Sign in",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
                HorizontalDivider(color = Color(0xFFE5E5EA), thickness = 0.5.dp)
            }
        }
    }
}

@Composable
private fun EditorialShowcaseCard(
    category: String,
    title: String,
    caption: String,
    imageRes: Int
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier.width(252.dp)
    ) {
        Column {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = category,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = StageAzure
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = StageObsidianInk
                )
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = StageSlateMuted
                )
            }
        }
    }
}

@Composable
private fun AppleFeatureRow(
    icon: ImageVector,
    title: String,
    body: String
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            color = Color(0xFF1F1F24),
            shape = CircleShape,
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.68f)
            )
        }
    }
}
