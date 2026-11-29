package com.postme.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.postme.app.data.db.ChannelAccountEntity
import com.postme.app.data.db.ScheduledPostEntity
import com.postme.app.data.model.PostStatus
import com.postme.app.ui.components.CircleIconButton
import com.postme.app.ui.components.OverlappingPlatformBadges
import com.postme.app.ui.components.PostMeCard
import com.postme.app.ui.components.ScreenHeader
import com.postme.app.ui.components.scheduleCardPalette
import com.postme.app.ui.components.softPressScale
import com.postme.app.ui.theme.PostMeColors
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale

@Composable
fun QueueScreen(
    posts: List<ScheduledPostEntity>,
    accounts: List<ChannelAccountEntity>,
    onRetryOrPublishNow: (ScheduledPostEntity) -> Unit,
    onDelete: (ScheduledPostEntity) -> Unit,
    onImportBulkCsv: (String) -> Unit,
    onOpenPostDetail: (ScheduledPostEntity) -> Unit
) {
    var selectedFilter by remember { mutableStateOf<PostStatus?>(null) }
    var weekAnchor by remember { mutableStateOf(LocalDate.now()) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    var showCsvDialog by remember { mutableStateOf(false) }
    var csvText by remember {
        mutableStateOf(
            "content,scheduled_at_iso,platforms,media_url\n" +
                "\"Hello from PostMe!\",2026-12-01T14:30,all,"
        )
    }

    val zone = remember { ZoneId.systemDefault() }
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val postDates = remember(posts) {
        posts.map { Instant.ofEpochMilli(it.scheduledAtMillis).atZone(zone).toLocalDate() }.toSet()
    }
    val weekDays = remember(weekAnchor) {
        val start = weekAnchor.minusDays(weekAnchor.dayOfWeek.value.toLong() - 1)
        (0L..6L).map { start.plusDays(it) }
    }

    val filtered = remember(posts, selectedFilter, selectedDate) {
        posts.filter { post ->
            val statusOk = selectedFilter == null || post.status == selectedFilter
            val dateOk = selectedDate == null ||
                Instant.ofEpochMilli(post.scheduledAtMillis).atZone(zone).toLocalDate() == selectedDate
            statusOk && dateOk
        }.sortedBy { it.scheduledAtMillis }
    }
    val timeFormatter = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
    val rangeFormatter = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PostMeColors.Canvas)
            .padding(horizontal = 18.dp)
    ) {
        ScreenHeader(
            title = "Post Schedule",
            actionOneIcon = Icons.Default.Today,
            actionOneDescription = "Jump to today",
            onActionOneClick = {
                weekAnchor = LocalDate.now()
                selectedDate = null
            },
            actionTwoIcon = Icons.Default.UploadFile,
            actionTwoDescription = "Bulk CSV import",
            onActionTwoClick = { showCsvDialog = true }
        )

        // 7-Day Horizontal Calendar Strip matching left reference screen
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val today = LocalDate.now()
            weekDays.forEach { day ->
                val isSelected = selectedDate == day
                val isToday = day == today
                val hasPosts = day in postDates
                val pillColor by animateColorAsState(
                    targetValue = when {
                        isSelected -> PostMeColors.Coral
                        isToday -> PostMeColors.CoralSoft
                        else -> Color.Transparent
                    },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dayPillColor"
                )
                val numberColor by animateColorAsState(
                    targetValue = when {
                        isSelected -> PostMeColors.White
                        isToday -> PostMeColors.Coral
                        else -> PostMeColors.Black
                    },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dayNumberColor"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(42.dp)
                        .softPressScale(0.92f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { selectedDate = if (isSelected) null else day }
                ) {
                    Text(
                        text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) PostMeColors.Coral else PostMeColors.Muted,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 36.dp, height = 38.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(pillColor)
                    ) {
                        Text(
                            text = day.dayOfMonth.toString(),
                            fontSize = 14.sp,
                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                            color = numberColor
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .background(
                                if (hasPosts) PostMeColors.Coral else Color.Transparent,
                                CircleShape
                            )
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Day Subheader with < light and > dark buttons matching reference
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                val heading = selectedDate?.let {
                    "${it.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${it.dayOfMonth}"
                } ?: "${weekDays.first().month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${weekDays.first().year}"
                Text(
                    text = heading,
                    style = MaterialTheme.typography.titleLarge,
                    color = PostMeColors.Black
                )
                val schedCount = filtered.count { it.status == PostStatus.SCHEDULED }
                val pubCount = filtered.count { it.status == PostStatus.PUBLISHED }
                Text(
                    text = "$schedCount Scheduled • $pubCount Published",
                    style = MaterialTheme.typography.bodySmall,
                    color = PostMeColors.Muted
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircleIconButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous week",
                    onClick = { weekAnchor = weekAnchor.minusWeeks(1) },
                    container = PostMeColors.SurfaceSubtle,
                    tint = PostMeColors.Black,
                    size = 34.dp
                )
                CircleIconButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next week",
                    onClick = { weekAnchor = weekAnchor.plusWeeks(1) },
                    container = PostMeColors.NavBarDark,
                    tint = PostMeColors.White,
                    size = 34.dp
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Filter Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterPill(
                label = "All (${posts.size})",
                selected = selectedFilter == null,
                onClick = { selectedFilter = null }
            )
            PostStatus.entries.forEach { status ->
                val count = posts.count { it.status == status }
                if (count > 0 || status == PostStatus.SCHEDULED || status == PostStatus.PUBLISHED || status == PostStatus.FAILED) {
                    FilterPill(
                        label = "${status.name.lowercase().replaceFirstChar { it.uppercase() }} ($count)",
                        selected = selectedFilter == status,
                        onClick = { selectedFilter = status }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        AnimatedContent(
            targetState = filtered,
            transitionSpec = {
                fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                    fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            },
            label = "queueList",
            modifier = Modifier.weight(1f)
        ) { itemsList ->
            if (itemsList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    PostMeCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Nothing scheduled here", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Tap Compose below or adjust your date & filters.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(itemsList, key = { _, post -> post.id }) { index, post ->
                        TimelinePostRow(
                            post = post,
                            index = index,
                            targetAccounts = post.targetAccountIds.mapNotNull { accountMap[it] },
                            timeLabel = timeFormatter.format(Date(post.scheduledAtMillis)),
                            rangeLabel = rangeFormatter.format(Date(post.scheduledAtMillis)),
                            onClick = { onOpenPostDetail(post) }
                        )
                    }
                    item { Spacer(Modifier.height(112.dp)) }
                }
            }
        }
    }

    if (showCsvDialog) {
        AlertDialog(
            containerColor = PostMeColors.White,
            onDismissRequest = { showCsvDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Bulk CSV import", color = PostMeColors.Black) },
            text = {
                Column {
                    Text(
                        "Paste CSV rows with the header below.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "content, scheduled_at_iso, platforms, media_url",
                        style = MaterialTheme.typography.labelSmall,
                        color = PostMeColors.Muted
                    )
                    Spacer(Modifier.height(10.dp))
                    TextField(
                        value = csvText,
                        onValueChange = { csvText = it },
                        minLines = 5,
                        maxLines = 9,
                        shape = RoundedCornerShape(18.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = PostMeColors.SurfaceSubtle,
                            unfocusedContainerColor = PostMeColors.SurfaceSubtle,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = PostMeColors.Black,
                            unfocusedTextColor = PostMeColors.Black
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportBulkCsv(csvText)
                        showCsvDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PostMeColors.Coral,
                        contentColor = PostMeColors.White
                    ),
                    shape = RoundedCornerShape(50)
                ) { Text("Import and schedule", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showCsvDialog = false }) {
                    Text("Cancel", color = PostMeColors.Black)
                }
            }
        )
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) PostMeColors.NavBarDark else PostMeColors.SurfaceSubtle,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "filterBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) PostMeColors.White else PostMeColors.Black,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "filterText"
    )
    Surface(
        onClick = onClick,
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = Modifier.softPressScale(0.95f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun TimelinePostRow(
    post: ScheduledPostEntity,
    index: Int,
    targetAccounts: List<ChannelAccountEntity>,
    timeLabel: String,
    rangeLabel: String,
    onClick: () -> Unit
) {
    val palette = scheduleCardPalette(index)
    val interactionSource = remember { MutableInteractionSource() }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Timeline time + horizontal hairline rule matching left reference screen
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = PostMeColors.Muted,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.width(60.dp)
            )
            HorizontalDivider(
                color = PostMeColors.Hairline,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(6.dp))

        // Colorful Pill Card indented under the hairline
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.width(70.dp))
            Surface(
                onClick = onClick,
                interactionSource = interactionSource,
                color = palette.background,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .weight(1f)
                    .softPressScale(0.97f, interactionSource)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = post.title.ifBlank { post.content.ifBlank { "Media post" } },
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        val statusTag = when (post.status) {
                            PostStatus.PUBLISHED -> "Published"
                            PostStatus.FAILED -> "Failed"
                            else -> rangeLabel
                        }
                        Text(
                            text = statusTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.subtext
                        )
                    }
                    if (targetAccounts.isNotEmpty()) {
                        Spacer(Modifier.width(8.dp))
                        OverlappingPlatformBadges(
                            accounts = targetAccounts,
                            ringColor = palette.background,
                            textColor = palette.content,
                            badgeSize = 24.dp,
                            maxVisible = 2
                        )
                    }
                }
            }
        }
    }
}
