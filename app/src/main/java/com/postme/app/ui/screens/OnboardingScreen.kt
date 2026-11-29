package com.postme.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.postme.app.ui.components.Pill
import com.postme.app.ui.components.softPressScale
import com.postme.app.ui.theme.PostMeColors
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private data class OnboardingSlide(
    val badge: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val cardColor: Color,
    val contentColor: Color,
    val highlights: List<String>
)

private val onboardingSlides = listOf(
    OnboardingSlide(
        badge = "01 • MULTI-PLATFORM",
        title = "Schedule Everywhere",
        description = "Plan and publish posts across Bluesky, Mastodon, X, Telegram, Discord, Facebook, Instagram, and Dev.to from one color-coded timeline.",
        icon = Icons.Default.CalendarMonth,
        cardColor = PostMeColors.Amber,
        contentColor = PostMeColors.Black,
        highlights = listOf("8+ Channels", "7-Day Timeline", "120Hz Smooth UI")
    ),
    OnboardingSlide(
        badge = "02 • GEMINI STUDIO",
        title = "AI-Powered Studio",
        description = "Draft engaging captions, generate hashtags, and create custom images with Gemini AI — or bulk-schedule entire campaigns via CSV.",
        icon = Icons.Default.AutoAwesome,
        cardColor = PostMeColors.Periwinkle,
        contentColor = PostMeColors.White,
        highlights = listOf("Auto Post", "AI Hashtags & Art", "Bulk CSV Import")
    ),
    OnboardingSlide(
        badge = "03 • ZERO-CLOUD VAULT",
        title = "Private & Encrypted",
        description = "Your API keys, social passwords, and encrypted ZIP backups stay on your phone — protected by Android Keystore and built-in App Lock.",
        icon = Icons.Default.Lock,
        cardColor = PostMeColors.Mint,
        contentColor = PostMeColors.White,
        highlights = listOf("Encrypted ZIP", "PIN & Biometrics", "On-Device Vault")
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onFinish: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { onboardingSlides.size })
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == onboardingSlides.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PostMeColors.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Pill(
                text = "PostMe Studio",
                background = PostMeColors.CoralSoft,
                color = PostMeColors.Coral
            )
            TextButton(onClick = onFinish) {
                Text(
                    "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = PostMeColors.Muted
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { page ->
            val slide = onboardingSlides[page]
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
            val scale = (1f - pageOffset * 0.06f).coerceIn(0.92f, 1f)
            val alpha = (1f - pageOffset * 0.35f).coerceIn(0.6f, 1f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    },
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    color = slide.cardColor,
                    shape = RoundedCornerShape(32.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(26.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(68.dp)
                                .background(PostMeColors.White, CircleShape)
                        ) {
                            Icon(
                                imageVector = slide.icon,
                                contentDescription = slide.title,
                                tint = PostMeColors.Coral,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        Spacer(Modifier.height(22.dp))

                        Text(
                            text = slide.badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = slide.contentColor.copy(alpha = 0.78f),
                            letterSpacing = 0.8.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = slide.title,
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = slide.contentColor
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = slide.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = slide.contentColor.copy(alpha = 0.9f),
                            lineHeight = 22.sp
                        )

                        Spacer(Modifier.height(24.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            slide.highlights.forEach { tag ->
                                Surface(
                                    color = PostMeColors.White.copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PostMeColors.Black,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(onboardingSlides.size) { index ->
                    val active = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (active) 26.dp else 8.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "dotWidth"
                    )
                    val color by animateColorAsState(
                        targetValue = if (active) PostMeColors.Coral else PostMeColors.Hairline,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "dotColor"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .size(width = width, height = 8.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }

            Button(
                onClick = {
                    if (isLast) {
                        onFinish()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(
                                pagerState.currentPage + 1,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = PostMeColors.Coral,
                    contentColor = PostMeColors.White
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .height(50.dp)
                    .softPressScale(0.96f)
            ) {
                Text(
                    text = if (isLast) "Get Started" else "Next",
                    style = MaterialTheme.typography.labelLarge,
                    color = PostMeColors.White,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.size(8.dp))
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}
