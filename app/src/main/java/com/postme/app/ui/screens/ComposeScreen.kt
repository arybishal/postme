package com.postme.app.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.postme.app.data.db.ChannelAccountEntity
import com.postme.app.ui.components.IconTile
import com.postme.app.ui.components.PostMeCard
import com.postme.app.ui.components.ScreenHeader
import com.postme.app.ui.components.softPressScale
import com.postme.app.ui.platformIcon
import com.postme.app.ui.theme.PostMeColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ComposeScreen(
    accounts: List<ChannelAccountEntity>,
    aiBusy: Boolean,
    onGeneratePost: (String, (String) -> Unit) -> Unit,
    onGenerateHashtags: (String, (String) -> Unit) -> Unit,
    onGenerateImage: (String, (String) -> Unit) -> Unit,
    onSubmitPost: (
        title: String,
        content: String,
        mediaUri: String?,
        targetAccountIds: List<String>,
        scheduledAtMillis: Long,
        postNow: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val enabledAccounts = remember(accounts) { accounts.filter { it.isEnabled } }

    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var mediaUri by remember { mutableStateOf<String?>(null) }
    var selectedIds by remember(enabledAccounts) {
        mutableStateOf(enabledAccounts.map { it.id }.toSet())
    }
    var scheduledMillis by remember {
        mutableLongStateOf(System.currentTimeMillis() + 30 * 60 * 1000L)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            mediaUri = uri.toString()
        }
    }

    val selectedAccounts = enabledAccounts.filter { it.id in selectedIds }
    val minLimit = selectedAccounts.minOfOrNull { it.platform.maxCharacters } ?: 500
    val dateFormatter = remember { SimpleDateFormat("EEE, d MMM", Locale.getDefault()) }
    val timeFormatter = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PostMeColors.Canvas)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
    ) {
        ScreenHeader(title = "Compose")

        PostMeCard(padding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Post to", style = MaterialTheme.typography.titleSmall)
                Text(
                    "${selectedAccounts.size} selected",
                    style = MaterialTheme.typography.labelSmall,
                    color = PostMeColors.Coral,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(10.dp))
            if (enabledAccounts.isEmpty()) {
                Text(
                    "No active channels. Connect one in the Channels tab.",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    enabledAccounts.forEach { account ->
                        val checked = account.id in selectedIds
                        val chipBg by animateColorAsState(
                            targetValue = if (checked) PostMeColors.Coral else PostMeColors.White,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "channelChipBg"
                        )
                        val chipText by animateColorAsState(
                            targetValue = if (checked) PostMeColors.White else PostMeColors.Black,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "channelChipText"
                        )
                        Surface(
                            onClick = {
                                selectedIds = if (checked) selectedIds - account.id else selectedIds + account.id
                            },
                            color = chipBg,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.softPressScale(0.95f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(platformIcon(account.platform)),
                                    contentDescription = null,
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = account.handle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = chipText,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        PostMeCard(padding = 16.dp) {
            Text("Content", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(10.dp))
            TextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("Post name or topic", color = PostMeColors.Muted) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            TextField(
                value = content,
                onValueChange = { content = it },
                placeholder = { Text("What do you want to share?", color = PostMeColors.Muted) },
                minLines = 5,
                maxLines = 10,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (content.isNotBlank()) {
                    ActionPill(
                        icon = Icons.Default.Tag,
                        label = if (aiBusy) "Fetching..." else "Auto trending hashtags",
                        highlighted = true,
                        onClick = {
                            if (!aiBusy) {
                                onGenerateHashtags(content) { tags ->
                                    content = "${content.trimEnd()}\n\n$tags"
                                }
                            }
                        }
                    )
                } else {
                    Spacer(Modifier.size(1.dp))
                }
                Text(
                    text = "${content.length} / $minLimit",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (content.length > minLimit) PostMeColors.ErrorRed else PostMeColors.Muted
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (aiBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = PostMeColors.Coral
                    )
                }
                ActionPill(
                    icon = Icons.Default.AutoAwesome,
                    label = "Auto post",
                    highlighted = true,
                    onClick = {
                        if (!aiBusy) {
                            onGeneratePost(title.ifBlank { content }) { generated -> content = generated }
                        }
                    }
                )
                ActionPill(
                    icon = Icons.Default.Tag,
                    label = "Trending tags",
                    onClick = {
                        if (!aiBusy) {
                            onGenerateHashtags(content.ifBlank { title }) { tags ->
                                content = if (content.isBlank()) tags else "${content.trimEnd()}\n\n$tags"
                            }
                        }
                    }
                )
                ActionPill(
                    icon = Icons.Default.Image,
                    label = "AI image",
                    onClick = {
                        if (!aiBusy) {
                            onGenerateImage(title.ifBlank { content }) { uri -> mediaUri = uri }
                        }
                    }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        PostMeCard(padding = 16.dp) {
            Text("Media", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(10.dp))
            if (mediaUri == null) {
                Surface(
                    onClick = {
                        mediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    color = PostMeColors.White,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .softPressScale(0.98f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconTile(Icons.Default.Image, contentDescription = null)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Add image or video", style = MaterialTheme.typography.titleSmall)
                            Text("Optional attachment", style = MaterialTheme.typography.labelSmall, color = PostMeColors.Muted)
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = PostMeColors.Muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AsyncImage(
                        model = mediaUri,
                        contentDescription = "Selected media",
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Media attached", style = MaterialTheme.typography.titleSmall)
                        TextButton(
                            onClick = {
                                mediaPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Change", color = PostMeColors.Coral, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Surface(
                        onClick = { mediaUri = null },
                        color = PostMeColors.White,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(34.dp)
                            .softPressScale(0.92f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Remove media",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        PostMeCard(padding = 16.dp) {
            Text("Schedule", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ScheduleRow(
                    icon = Icons.Default.CalendarMonth,
                    label = "Date",
                    value = dateFormatter.format(Date(scheduledMillis)),
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f)
                )
                ScheduleRow(
                    icon = Icons.Default.Schedule,
                    label = "Time",
                    value = timeFormatter.format(Date(scheduledMillis)),
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    onSubmitPost(title, content, mediaUri, selectedIds.toList(), scheduledMillis, true)
                    title = ""
                    content = ""
                    mediaUri = null
                },
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = PostMeColors.White,
                    contentColor = PostMeColors.Coral
                ),
                border = BorderStroke(1.dp, PostMeColors.CoralBorder),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .softPressScale(0.97f)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.size(6.dp))
                Text("Post now", fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = {
                    onSubmitPost(title, content, mediaUri, selectedIds.toList(), scheduledMillis, false)
                    title = ""
                    content = ""
                    mediaUri = null
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = PostMeColors.Coral,
                    contentColor = PostMeColors.White
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .softPressScale(0.97f)
            ) {
                Icon(
                    Icons.Default.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.size(6.dp))
                Text("Schedule", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(Modifier.height(112.dp))
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = scheduledMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dateState.selectedDateMillis?.let { pickedDate ->
                            val oldCal = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
                            val newCal = Calendar.getInstance().apply {
                                timeInMillis = pickedDate
                                set(Calendar.HOUR_OF_DAY, oldCal.get(Calendar.HOUR_OF_DAY))
                                set(Calendar.MINUTE, oldCal.get(Calendar.MINUTE))
                            }
                            scheduledMillis = newCal.timeInMillis
                        }
                        showDatePicker = false
                        showTimePicker = true
                    }
                ) { Text("Next", color = PostMeColors.Coral) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = PostMeColors.Black)
                }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTimePicker) {
        val cal = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
        val timeState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE)
        )
        AlertDialog(
            containerColor = PostMeColors.White,
            shape = RoundedCornerShape(28.dp),
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select time", color = PostMeColors.Black) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                Button(
                    onClick = {
                        cal.set(Calendar.HOUR_OF_DAY, timeState.hour)
                        cal.set(Calendar.MINUTE, timeState.minute)
                        cal.set(Calendar.SECOND, 0)
                        scheduledMillis = cal.timeInMillis
                        showTimePicker = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PostMeColors.Coral,
                        contentColor = PostMeColors.White
                    ),
                    shape = RoundedCornerShape(50)
                ) { Text("OK", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel", color = PostMeColors.Black)
                }
            }
        )
    }
}

@Composable
private fun fieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = PostMeColors.White,
    unfocusedContainerColor = PostMeColors.White,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    focusedTextColor = PostMeColors.Black,
    unfocusedTextColor = PostMeColors.Black,
    cursorColor = PostMeColors.Coral
)

@Composable
private fun ActionPill(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (highlighted) PostMeColors.CoralSoft else PostMeColors.White,
        shape = RoundedCornerShape(50),
        modifier = Modifier.softPressScale(0.95f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (highlighted) PostMeColors.Coral else PostMeColors.Black,
                modifier = Modifier.size(14.dp)
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) PostMeColors.Coral else PostMeColors.Black,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ScheduleRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = PostMeColors.White,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.softPressScale(0.97f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconTile(icon, contentDescription = null, size = 34.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = PostMeColors.Muted)
                Text(
                    value,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
