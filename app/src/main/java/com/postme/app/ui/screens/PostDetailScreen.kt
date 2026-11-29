package com.postme.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.postme.app.data.db.ChannelAccountEntity
import com.postme.app.data.db.ScheduledPostEntity
import com.postme.app.data.model.PostStatus
import com.postme.app.ui.components.DetailHeader
import com.postme.app.ui.components.DiagonalActionButton
import com.postme.app.ui.components.IconTile
import com.postme.app.ui.components.PlatformBadge
import com.postme.app.ui.components.softPressScale
import com.postme.app.ui.platformIcon
import com.postme.app.ui.theme.PostMeColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PostDetailScreen(
    post: ScheduledPostEntity,
    accounts: List<ChannelAccountEntity>,
    onBack: () -> Unit,
    onPublishNow: () -> Unit,
    onDelete: () -> Unit,
    onCopied: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val targetAccounts = remember(post.targetAccountIds, accountMap) {
        post.targetAccountIds.mapNotNull { accountMap[it] }
    }
    val dateFormatter = remember { SimpleDateFormat("EEE, d MMM", Locale.getDefault()) }
    val timeFormatter = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    val statusText = when (post.status) {
        PostStatus.SCHEDULED -> "Scheduled"
        PostStatus.PUBLISHED -> "Published"
        PostStatus.FAILED -> "Failed"
        PostStatus.PUBLISHING -> "Publishing"
        PostStatus.DRAFT -> "Draft"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PostMeColors.Canvas)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        DetailHeader(title = "Post details", onBack = onBack)

        Text(
            text = post.title.ifBlank { "Scheduled Post" },
            style = MaterialTheme.typography.titleLarge,
            color = PostMeColors.Black
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = post.content.ifBlank { "Media-only scheduled post" },
            style = MaterialTheme.typography.bodyMedium,
            color = PostMeColors.Muted
        )

        Spacer(Modifier.height(18.dp))

        // 2x2 Metadata Grid matching reference screen
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetadataTile(
                icon = Icons.Default.CalendarMonth,
                label = "Date",
                value = dateFormatter.format(Date(post.scheduledAtMillis)),
                modifier = Modifier.weight(1f)
            )
            MetadataTile(
                icon = Icons.Default.Flag,
                label = "Status",
                value = statusText,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetadataTile(
                icon = Icons.Default.Hub,
                label = "Channels",
                value = "${targetAccounts.size} Active",
                modifier = Modifier.weight(1f)
            )
            MetadataTile(
                icon = Icons.Default.Schedule,
                label = "Time",
                value = timeFormatter.format(Date(post.scheduledAtMillis)),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(20.dp))

        Text("Publishing Summary", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))

        // Highlighted Electric Blue card matching the Zoom card in reference
        Surface(
            color = PostMeColors.ElectricBlue,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PostMe Dispatch",
                        style = MaterialTheme.typography.titleLarge,
                        color = PostMeColors.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ID: ${post.id.take(8).uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PostMeColors.White.copy(alpha = 0.85f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                val copyPayload = post.mediaUri ?: post.publishedSummary ?: post.content.ifBlank { post.title }
                Surface(
                    color = PostMeColors.White,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = copyPayload.ifBlank { "Ready to publish" },
                            style = MaterialTheme.typography.bodySmall,
                            color = PostMeColors.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            onClick = {
                                clipboard.setText(AnnotatedString(copyPayload))
                                onCopied()
                            },
                            color = PostMeColors.SurfaceSubtle,
                            shape = CircleShape,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.ContentCopy,
                                    contentDescription = "Copy",
                                    tint = PostMeColors.Black,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        post.errorMessage?.let { err ->
            Spacer(Modifier.height(12.dp))
            Surface(
                color = PostMeColors.ErrorSoft,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = PostMeColors.ErrorRed,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Text("Target Channels", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))

        if (targetAccounts.isEmpty()) {
            Surface(
                color = PostMeColors.SurfaceSubtle,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "No active channels linked to this post.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                targetAccounts.forEach { account ->
                    Surface(
                        color = PostMeColors.SurfaceSubtle,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PlatformBadge(
                                iconRes = platformIcon(account.platform),
                                contentDescription = account.platform.displayName,
                                size = 40.dp,
                                container = PostMeColors.White
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = account.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${account.platform.displayName} • ${account.handle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            DiagonalActionButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(account.handle))
                                    onCopied()
                                },
                                size = 34.dp,
                                contentDescription = "Copy handle"
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        if (post.status != PostStatus.PUBLISHED) {
            Button(
                onClick = onPublishNow,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PostMeColors.Coral,
                    contentColor = PostMeColors.White
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .softPressScale(0.97f)
            ) {
                Text(
                    text = if (post.status == PostStatus.FAILED) "Retry publish now" else "Publish now",
                    style = MaterialTheme.typography.labelLarge,
                    color = PostMeColors.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        OutlinedButton(
            onClick = onDelete,
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = PostMeColors.White,
                contentColor = PostMeColors.Coral
            ),
            border = BorderStroke(1.dp, PostMeColors.CoralBorder),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .softPressScale(0.97f)
        ) {
            Text(
                text = if (post.status == PostStatus.PUBLISHED) "Remove from history" else "Cancel post",
                style = MaterialTheme.typography.labelLarge,
                color = PostMeColors.Coral,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun MetadataTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconTile(icon = icon, contentDescription = label, size = 40.dp)
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = PostMeColors.Muted)
            Text(
                value,
                style = MaterialTheme.typography.titleSmall,
                color = PostMeColors.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
