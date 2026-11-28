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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.postme.app.data.db.ChannelAccountEntity
import com.postme.app.data.db.ScheduledPostEntity
import com.postme.app.data.model.PostStatus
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
    onImportBulkCsv: (String) -> Unit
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
        }
    }
    val formatter = remember { SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()) }

    Scaffold(
        containerColor = PostMeColors.White,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCsvDialog = true },
                containerColor = PostMeColors.Yellow,
                contentColor = PostMeColors.Black,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp)
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = "Bulk CSV Import")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PostMeColors.White)
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Schedule Calendar", style = MaterialTheme.typography.headlineSmall)
                if (selectedDate != null) {
                    Text(
                        text = "Show All",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .background(PostMeColors.YellowSoft, RoundedCornerShape(6.dp))
                            .clickable { selectedDate = null }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Compact Calendar Strip
            Card(
                colors = CardDefaults.cardColors(containerColor = PostMeColors.SurfaceSubtle),
                border = BorderStroke(0.8.dp, PostMeColors.Hairline),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { weekAnchor = weekAnchor.minusWeeks(1) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous week", tint = PostMeColors.Black)
                        }
                        Text(
                            text = "${weekDays.first().month.getDisplayName(TextStyle.SHORT, Locale.getDefault())} ${weekDays.first().year}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        IconButton(
                            onClick = { weekAnchor = weekAnchor.plusWeeks(1) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next week", tint = PostMeColors.Black)
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val today = LocalDate.now()
                        weekDays.forEach { day ->
                            val isSelected = selectedDate == day
                            val isToday = day == today
                            val hasPosts = day in postDates
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> PostMeColors.Yellow
                                            isToday -> PostMeColors.YellowSoft
                                            else -> PostMeColors.White
                                        }
                                    )
                                    .clickable { selectedDate = if (isSelected) null else day }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PostMeColors.Muted
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                                )
                                Spacer(Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .background(
                                            if (hasPosts) PostMeColors.Black else androidx.compose.ui.graphics.Color.Transparent,
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { selectedFilter = null },
                    label = { Text("All (${posts.size})", color = PostMeColors.Black) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PostMeColors.Yellow,
                        containerColor = PostMeColors.White
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedFilter == null,
                        borderColor = PostMeColors.Hairline,
                        selectedBorderColor = PostMeColors.Yellow
                    )
                )
                PostStatus.entries.forEach { status ->
                    val count = posts.count { it.status == status }
                    val isSelected = selectedFilter == status
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFilter = status },
                        label = {
                            Text(
                                "${status.name.lowercase().replaceFirstChar { it.uppercase() }} ($count)",
                                color = PostMeColors.Black
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PostMeColors.Yellow,
                            containerColor = PostMeColors.White
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = PostMeColors.Hairline,
                            selectedBorderColor = PostMeColors.Yellow
                        )
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No posts for this selection",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { post ->
                        PostQueueCard(
                            post = post,
                            channelLabels = post.targetAccountIds.mapNotNull { id ->
                                accountMap[id]?.let { "${it.platform.displayName}: ${it.handle}" }
                            },
                            formattedTime = formatter.format(Date(post.scheduledAtMillis)),
                            onPublishNow = { onRetryOrPublishNow(post) },
                            onDelete = { onDelete(post) }
                        )
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }

    if (showCsvDialog) {
        AlertDialog(
            containerColor = PostMeColors.White,
            onDismissRequest = { showCsvDialog = false },
            title = { Text("Bulk CSV Import", color = PostMeColors.Black) },
            text = {
                Column {
                    Text(
                        "Columns: content,scheduled_at_iso,platforms,media_url",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = csvText,
                        onValueChange = { csvText = it },
                        minLines = 5,
                        maxLines = 9,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = PostMeColors.Black,
                            unfocusedTextColor = PostMeColors.Black,
                            focusedBorderColor = PostMeColors.Black,
                            unfocusedBorderColor = PostMeColors.Hairline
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
                        containerColor = PostMeColors.Yellow,
                        contentColor = PostMeColors.Black
                    )
                ) { Text("Import & Schedule") }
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
private fun PostQueueCard(
    post: ScheduledPostEntity,
    channelLabels: List<String>,
    formattedTime: String,
    onPublishNow: () -> Unit,
    onDelete: () -> Unit
) {
    val badgeBg = when (post.status) {
        PostStatus.SCHEDULED -> PostMeColors.YellowSoft
        PostStatus.PUBLISHED -> PostMeColors.SuccessSoft
        PostStatus.FAILED -> PostMeColors.ErrorSoft
        else -> PostMeColors.SurfaceSubtle
    }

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
                Surface(color = badgeBg, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = post.status.name,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = PostMeColors.Muted
                )
            }

            if (post.title.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(post.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = post.content.ifBlank { "(Media-only post)" },
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            if (channelLabels.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = channelLabels.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = PostMeColors.Muted
                )
            }

            post.publishedSummary?.let {
                Spacer(Modifier.height(4.dp))
                Text(it, style = MaterialTheme.typography.labelSmall, color = PostMeColors.SuccessGreen)
            }

            post.errorMessage?.let {
                Spacer(Modifier.height(4.dp))
                Text(it, style = MaterialTheme.typography.labelSmall, color = PostMeColors.ErrorRed)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (post.status != PostStatus.PUBLISHED) {
                    IconButton(onClick = onPublishNow, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Publish Now", tint = PostMeColors.Black)
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = PostMeColors.Black)
                }
            }
        }
    }
}
