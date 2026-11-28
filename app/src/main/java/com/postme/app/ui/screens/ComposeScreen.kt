package com.postme.app.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.postme.app.data.db.ChannelAccountEntity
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
    val formatter = remember { SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PostMeColors.White)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Compose", style = MaterialTheme.typography.headlineSmall)

        // Channels
        Card(
            colors = CardDefaults.cardColors(containerColor = PostMeColors.SurfaceSubtle),
            border = BorderStroke(0.8.dp, PostMeColors.Hairline),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text("Channels", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                if (enabledAccounts.isEmpty()) {
                    Text(
                        "No active channels. Configure one in the Channels tab.",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        enabledAccounts.forEach { acct ->
                            val checked = acct.id in selectedIds
                            FilterChip(
                                selected = checked,
                                onClick = {
                                    selectedIds = if (checked) selectedIds - acct.id else selectedIds + acct.id
                                },
                                label = {
                                    Text("${acct.platform.displayName} (${acct.handle})", color = PostMeColors.Black)
                                },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(platformIcon(acct.platform)),
                                        contentDescription = acct.platform.displayName,
                                        tint = Color.Unspecified,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PostMeColors.Yellow,
                                    containerColor = PostMeColors.White
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = checked,
                                    borderColor = PostMeColors.Hairline,
                                    selectedBorderColor = PostMeColors.Yellow
                                )
                            )
                        }
                    }
                }
            }
        }

        // Title + Caption + Gemini AI
        Card(
            colors = CardDefaults.cardColors(containerColor = PostMeColors.White),
            border = BorderStroke(0.8.dp, PostMeColors.Hairline),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Post Name / Topic", color = PostMeColors.Black) },
                    placeholder = { Text("Optional title or AI topic", color = PostMeColors.Muted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PostMeColors.Black,
                        unfocusedTextColor = PostMeColors.Black,
                        focusedBorderColor = PostMeColors.Black,
                        unfocusedBorderColor = PostMeColors.Hairline,
                        cursorColor = PostMeColors.Black
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Caption", color = PostMeColors.Black) },
                    placeholder = { Text("Write your caption or use Gemini AI below...", color = PostMeColors.Muted) },
                    minLines = 4,
                    maxLines = 9,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PostMeColors.Black,
                        unfocusedTextColor = PostMeColors.Black,
                        focusedBorderColor = PostMeColors.Black,
                        unfocusedBorderColor = PostMeColors.Hairline,
                        cursorColor = PostMeColors.Black
                    ),
                    supportingText = {
                        val over = content.length > minLimit
                        Text(
                            text = "${content.length} / $minLimit",
                            color = if (over) PostMeColors.ErrorRed else PostMeColors.Muted
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Gemini AI Tools Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (aiBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = PostMeColors.Black
                        )
                    }
                    AssistChip(
                        onClick = {
                            if (!aiBusy) {
                                onGeneratePost(title.ifBlank { content }) { generated -> content = generated }
                            }
                        },
                        label = { Text("Auto Post", color = PostMeColors.Black) },
                        leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp), tint = PostMeColors.Black) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = PostMeColors.YellowSoft),
                        border = BorderStroke(0.8.dp, PostMeColors.Hairline)
                    )
                    AssistChip(
                        onClick = {
                            if (!aiBusy) {
                                onGenerateHashtags(content.ifBlank { title }) { tags ->
                                    content = if (content.isBlank()) tags else "$content\n\n$tags"
                                }
                            }
                        },
                        label = { Text("Hashtags", color = PostMeColors.Black) },
                        leadingIcon = { Icon(Icons.Default.Tag, contentDescription = null, modifier = Modifier.size(15.dp), tint = PostMeColors.Black) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = PostMeColors.White),
                        border = BorderStroke(0.8.dp, PostMeColors.Hairline)
                    )
                    AssistChip(
                        onClick = {
                            if (!aiBusy) {
                                onGenerateImage(title.ifBlank { content }) { uri -> mediaUri = uri }
                            }
                        },
                        label = { Text("AI Image", color = PostMeColors.Black) },
                        leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(15.dp), tint = PostMeColors.Black) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = PostMeColors.White),
                        border = BorderStroke(0.8.dp, PostMeColors.Hairline)
                    )
                }

                // Media Attachment (Image / Video)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            mediaPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PostMeColors.Black),
                        border = BorderStroke(0.8.dp, PostMeColors.Hairline),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp), tint = PostMeColors.Black)
                        Spacer(Modifier.size(6.dp))
                        Text(if (mediaUri == null) "Attach Image / Video" else "Change Media")
                    }

                    if (mediaUri != null) {
                        AsyncImage(
                            model = mediaUri,
                            contentDescription = "Selected media",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        TextButton(onClick = { mediaUri = null }) {
                            Text("Remove", color = PostMeColors.ErrorRed)
                        }
                    }
                }
            }
        }

        // Schedule time selector
        Surface(
            color = PostMeColors.SurfaceSubtle,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(0.8.dp, PostMeColors.Hairline),
            onClick = { showDatePicker = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp), tint = PostMeColors.Black)
                    Spacer(Modifier.size(8.dp))
                    Text("Schedule Time", style = MaterialTheme.typography.labelLarge)
                }
                Text(formatter.format(Date(scheduledMillis)), style = MaterialTheme.typography.bodyMedium)
            }
        }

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
                    contentColor = PostMeColors.Black
                ),
                border = BorderStroke(1.dp, PostMeColors.Black),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp), tint = PostMeColors.Black)
                Spacer(Modifier.size(6.dp))
                Text("Post Now")
            }

            Button(
                onClick = {
                    onSubmitPost(title, content, mediaUri, selectedIds.toList(), scheduledMillis, false)
                    title = ""
                    content = ""
                    mediaUri = null
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = PostMeColors.Yellow,
                    contentColor = PostMeColors.Black
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = PostMeColors.Black)
                Spacer(Modifier.size(6.dp))
                Text("Schedule", fontWeight = FontWeight.SemiBold)
            }
        }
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
                ) { Text("Next", color = PostMeColors.Black) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel", color = PostMeColors.Black) }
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
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Time", color = PostMeColors.Black) },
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
                        containerColor = PostMeColors.Yellow,
                        contentColor = PostMeColors.Black
                    )
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel", color = PostMeColors.Black) }
            }
        )
    }
}
