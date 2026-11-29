package com.postme.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.postme.app.data.db.AppLogEntity
import com.postme.app.data.db.ChannelAccountEntity
import com.postme.app.data.db.ScheduledPostEntity
import com.postme.app.data.model.PostStatus
import com.postme.app.ui.components.DiagonalActionButton
import com.postme.app.ui.components.OverlappingPlatformBadges
import com.postme.app.ui.components.PostMeCard
import com.postme.app.ui.components.PostMeMotion
import com.postme.app.ui.components.ScreenHeader
import com.postme.app.ui.components.SectionTitle
import com.postme.app.ui.components.scheduleCardPalette
import com.postme.app.ui.components.softPressScale
import com.postme.app.ui.theme.PostMeColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    accounts: List<ChannelAccountEntity>,
    posts: List<ScheduledPostEntity>,
    logs: List<AppLogEntity>,
    onNavigateToChannels: () -> Unit,
    onNavigateToQueue: () -> Unit,
    onNavigateToCompose: () -> Unit,
    onNavigateToLogs: () -> Unit,
    onOpenPostDetail: (ScheduledPostEntity) -> Unit
) {
    val enabledAccounts = remember(accounts) { accounts.filter { it.isEnabled } }
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val scheduledPosts = remember(posts) {
        posts.filter { it.status == PostStatus.SCHEDULED }.sortedBy { it.scheduledAtMillis }
    }
    val publishedPosts = remember(posts) { posts.filter { it.status == PostStatus.PUBLISHED } }
    val failedPosts = remember(posts) { posts.filter { it.status == PostStatus.FAILED } }
    val timeFormatter = remember { SimpleDateFormat("hh:mm a • MMM d", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PostMeColors.Canvas)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .animateContentSize(animationSpec = androidx.compose.animation.core.spring(
                dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
                stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
            ))
    ) {
        ScreenHeader(
            title = "PostMe Studio",
            actionOneIcon = Icons.Default.Hub,
            actionOneDescription = "Channels",
            onActionOneClick = onNavigateToChannels,
            actionTwoIcon = Icons.Default.Edit,
            actionTwoDescription = "Compose post",
            onActionTwoClick = onNavigateToCompose
        )

        // Workspace & Stats Overview Card
        PostMeCard(padding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .background(PostMeColors.Coral, CircleShape)
                ) {
                    Text(
                        text = "PM",
                        style = MaterialTheme.typography.titleMedium,
                        color = PostMeColors.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Social Workspace", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${enabledAccounts.size} active ${if (enabledAccounts.size == 1) "channel" else "channels"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Surface(
                    onClick = onNavigateToChannels,
                    color = PostMeColors.CoralSoft,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.softPressScale(0.95f)
                ) {
                    Text(
                        text = "Manage",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = PostMeColors.Coral,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = PostMeColors.Hairline)
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                HomeStat(scheduledPosts.size.toString(), "Scheduled", Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(32.dp)
                        .background(PostMeColors.Hairline)
                )
                HomeStat(publishedPosts.size.toString(), "Posted", Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(32.dp)
                        .background(PostMeColors.Hairline)
                )
                HomeStat(failedPosts.size.toString(), "Failed", Modifier.weight(1f))
            }
        }

        Spacer(Modifier.height(20.dp))

        SectionTitle(
            title = "Upcoming Schedule",
            actionLabel = "View all",
            onAction = onNavigateToQueue
        )
        Spacer(Modifier.height(12.dp))

        // Stacked Overlapping Colorful Cards matching the right reference screen ("Event Schedule")
        val deckPosts = scheduledPosts.take(4)
        if (deckPosts.isEmpty()) {
            val emptyPalette = scheduleCardPalette(0)
            val interactionSource = remember { MutableInteractionSource() }
            Surface(
                onClick = onNavigateToCompose,
                interactionSource = interactionSource,
                color = emptyPalette.background,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .softPressScale(0.97f, interactionSource)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ready to publish",
                                style = MaterialTheme.typography.titleLarge,
                                color = emptyPalette.content
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = emptyPalette.subtext,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Tap to compose your next post",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = emptyPalette.subtext
                                )
                            }
                        }
                        DiagonalActionButton(
                            onClick = onNavigateToCompose,
                            contentDescription = "Compose post"
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                deckPosts.forEachIndexed { index, post ->
                    val palette = scheduleCardPalette(index)
                    val isLast = index == deckPosts.lastIndex
                    val targetAccounts = post.targetAccountIds.mapNotNull { accountMap[it] }
                    val interactionSource = remember { MutableInteractionSource() }

                    Surface(
                        onClick = { onOpenPostDetail(post) },
                        interactionSource = interactionSource,
                        color = palette.background,
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = (-16 * index).dp)
                            .zIndex(index.toFloat())
                            .softPressScale(0.97f, interactionSource)
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                start = 20.dp,
                                end = 20.dp,
                                top = 18.dp,
                                bottom = if (isLast) 20.dp else 32.dp
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = post.title.ifBlank {
                                            post.content.ifBlank { "Scheduled Post" }
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        color = palette.content,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = palette.subtext,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = timeFormatter.format(Date(post.scheduledAtMillis)),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.subtext
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                DiagonalActionButton(
                                    onClick = { onOpenPostDetail(post) },
                                    contentDescription = "Open post details"
                                )
                            }

                            if (isLast && targetAccounts.isNotEmpty()) {
                                Spacer(Modifier.height(14.dp))
                                OverlappingPlatformBadges(
                                    accounts = targetAccounts,
                                    ringColor = palette.background,
                                    textColor = palette.content
                                )
                            }
                        }
                    }
                }
                // Compensate for the negative offset of stacked cards
                if (deckPosts.size > 1) {
                    Spacer(Modifier.height(((-16 * (deckPosts.size - 1)).coerceAtMost(0)).dp))
                }
            }
        }

        Spacer(Modifier.height(if (deckPosts.size > 1) 4.dp else 20.dp))

        SectionTitle(
            title = "Recent Activity",
            actionLabel = "Logs",
            onAction = onNavigateToLogs
        )
        Spacer(Modifier.height(10.dp))

        PostMeCard(padding = 16.dp) {
            if (logs.isEmpty()) {
                Text("No activity yet", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Channel tests, AI calls, and scheduled posts appear here.",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                logs.take(3).forEachIndexed { index, log ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = PostMeColors.Hairline,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    if (log.level == "ERROR") PostMeColors.ErrorRed else PostMeColors.Coral,
                                    CircleShape
                                )
                        )
                        Text(
                            text = "${log.source}: ${log.message}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PostMeColors.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = log.level,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (log.level == "ERROR") PostMeColors.ErrorRed else PostMeColors.Muted
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(112.dp))
    }
}

@Composable
private fun HomeStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = PostMeColors.Black)
        Text(label, style = MaterialTheme.typography.labelSmall, color = PostMeColors.Muted)
    }
}
