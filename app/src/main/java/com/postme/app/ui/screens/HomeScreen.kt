package com.postme.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.postme.app.data.db.AppLogEntity
import com.postme.app.data.db.ChannelAccountEntity
import com.postme.app.data.db.ScheduledPostEntity
import com.postme.app.data.model.PostStatus
import com.postme.app.ui.platformIcon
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
    onNavigateToLogs: () -> Unit
) {
    val enabledAccounts = remember(accounts) { accounts.filter { it.isEnabled } }
    val scheduledPosts = remember(posts) { posts.filter { it.status == PostStatus.SCHEDULED } }
    val publishedPosts = remember(posts) { posts.filter { it.status == PostStatus.PUBLISHED } }
    val failedPosts = remember(posts) { posts.filter { it.status == PostStatus.FAILED } }
    val formatter = remember { SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PostMeColors.White)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("PostMe Studio", style = MaterialTheme.typography.headlineSmall)
                Text("Phone-only social scheduler", style = MaterialTheme.typography.bodySmall)
            }
            Surface(
                color = PostMeColors.Yellow,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.clickable { onNavigateToCompose() }
            ) {
                Text(
                    text = "+ New Post",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatTile("Channels", enabledAccounts.size.toString(), Modifier.weight(1f), highlight = true)
            StatTile("Scheduled", scheduledPosts.size.toString(), Modifier.weight(1f))
            StatTile("Posted", publishedPosts.size.toString(), Modifier.weight(1f))
            StatTile("Failed", failedPosts.size.toString(), Modifier.weight(1f))
        }

        SectionCard(
            title = "Connected Social Media",
            actionLabel = "Manage",
            onAction = onNavigateToChannels
        ) {
            if (accounts.isEmpty()) {
                Text(
                    "No channels configured yet. Tap Manage to connect Bluesky, Mastodon, X, Telegram, Discord, Meta, or Dev.to.",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    accounts.forEach { acct ->
                        Surface(
                            color = if (acct.isEnabled) PostMeColors.YellowSoft else PostMeColors.SurfaceSubtle,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, PostMeColors.Hairline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(
                                            if (acct.isEnabled) PostMeColors.SuccessGreen else PostMeColors.Muted,
                                            CircleShape
                                        )
                                )
                                Icon(
                                    painter = painterResource(platformIcon(acct.platform)),
                                    contentDescription = acct.platform.displayName,
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${acct.platform.displayName} (${acct.handle})",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }

        SectionCard(
            title = "Upcoming Scheduled",
            actionLabel = "Calendar",
            onAction = onNavigateToQueue
        ) {
            if (scheduledPosts.isEmpty()) {
                Text("No upcoming posts scheduled.", style = MaterialTheme.typography.bodySmall)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    scheduledPosts.take(3).forEach { post ->
                        CompactPostRow(
                            title = post.title.ifBlank { post.content },
                            time = formatter.format(Date(post.scheduledAtMillis)),
                            badge = "${post.targetAccountIds.size} ch",
                            badgeColor = PostMeColors.Yellow
                        )
                    }
                }
            }
        }

        SectionCard(
            title = "Recently Posted",
            actionLabel = "View All",
            onAction = onNavigateToQueue
        ) {
            if (publishedPosts.isEmpty()) {
                Text("No posts published yet.", style = MaterialTheme.typography.bodySmall)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    publishedPosts.sortedByDescending { it.scheduledAtMillis }.take(3).forEach { post ->
                        CompactPostRow(
                            title = post.title.ifBlank { post.content },
                            time = formatter.format(Date(post.scheduledAtMillis)),
                            badge = "Sent",
                            badgeColor = PostMeColors.SuccessSoft
                        )
                    }
                }
            }
        }

        SectionCard(
            title = "Activity & Error Logs",
            actionLabel = "Open Logs",
            onAction = onNavigateToLogs
        ) {
            if (logs.isEmpty()) {
                Text("No activity logged yet.", style = MaterialTheme.typography.bodySmall)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    logs.take(4).forEach { log ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = if (log.level == "ERROR") PostMeColors.ErrorSoft else PostMeColors.YellowSoft,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = log.level,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (log.level == "ERROR") PostMeColors.ErrorRed else PostMeColors.Black,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "${log.source}: ${log.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = PostMeColors.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (highlight) PostMeColors.YellowSoft else PostMeColors.SurfaceSubtle
        ),
        border = BorderStroke(0.8.dp, PostMeColors.Hairline),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.labelSmall, color = PostMeColors.Muted)
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    actionLabel: String,
    onAction: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PostMeColors.White),
        border = BorderStroke(0.8.dp, PostMeColors.Hairline),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = PostMeColors.Black,
                    modifier = Modifier
                        .background(PostMeColors.Yellow, RoundedCornerShape(6.dp))
                        .clickable { onAction() }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun CompactPostRow(
    title: String,
    time: String,
    badge: String,
    badgeColor: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PostMeColors.SurfaceSubtle, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title.ifBlank { "(Media post)" },
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(time, style = MaterialTheme.typography.labelSmall, color = PostMeColors.Muted)
        }
        Surface(color = badgeColor, shape = RoundedCornerShape(6.dp)) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }
    }
}
