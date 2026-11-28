package com.postme.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.postme.app.data.db.AppLogEntity
import com.postme.app.ui.theme.PostMeColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    initialGeminiKey: String,
    initialMediaHost: Pair<String, String>,
    logs: List<AppLogEntity>,
    currentVersion: String,
    checkingUpdate: Boolean,
    onCheckForUpdate: () -> Unit,
    onSaveGeminiKey: (String) -> Unit,
    onSaveMediaHost: (String, String) -> Unit,
    onClearLogs: () -> Unit,
    onLogsCopied: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var geminiKey by remember { mutableStateOf(initialGeminiKey) }
    var cloudName by remember { mutableStateOf(initialMediaHost.first) }
    var uploadPreset by remember { mutableStateOf(initialMediaHost.second) }
    val formatter = remember { SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PostMeColors.White)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Settings & Logs", style = MaterialTheme.typography.headlineSmall)

        // Gemini API Key
        Card(
            colors = CardDefaults.cardColors(containerColor = PostMeColors.White),
            border = BorderStroke(0.8.dp, PostMeColors.Hairline),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Gemini AI API Key", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Enables Auto Post, Hashtag generation, and AI Image generation in Compose.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = geminiKey,
                    onValueChange = { geminiKey = it },
                    label = { Text("Gemini API Key", color = PostMeColors.Black) },
                    placeholder = { Text("AIza...", color = PostMeColors.Muted) },
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PostMeColors.Black,
                        unfocusedTextColor = PostMeColors.Black,
                        focusedBorderColor = PostMeColors.Black,
                        unfocusedBorderColor = PostMeColors.Hairline
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onSaveGeminiKey(geminiKey) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PostMeColors.Yellow,
                        contentColor = PostMeColors.Black
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Gemini Key")
                }
            }
        }

        // Cloudinary Media Host
        Card(
            colors = CardDefaults.cardColors(containerColor = PostMeColors.White),
            border = BorderStroke(0.8.dp, PostMeColors.Hairline),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Public Media Host (Cloudinary)", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Optional: required only for Instagram local image uploads.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = cloudName,
                    onValueChange = { cloudName = it },
                    label = { Text("Cloud Name", color = PostMeColors.Black) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PostMeColors.Black,
                        unfocusedTextColor = PostMeColors.Black,
                        focusedBorderColor = PostMeColors.Black,
                        unfocusedBorderColor = PostMeColors.Hairline
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uploadPreset,
                    onValueChange = { uploadPreset = it },
                    label = { Text("Unsigned Upload Preset", color = PostMeColors.Black) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PostMeColors.Black,
                        unfocusedTextColor = PostMeColors.Black,
                        focusedBorderColor = PostMeColors.Black,
                        unfocusedBorderColor = PostMeColors.Hairline
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { onSaveMediaHost(cloudName, uploadPreset) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PostMeColors.Black),
                    border = BorderStroke(0.8.dp, PostMeColors.Hairline),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Media Host")
                }
            }
        }

        // Battery optimization
        OutlinedButton(
            onClick = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                context.startActivity(intent)
            },
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = PostMeColors.SurfaceSubtle,
                contentColor = PostMeColors.Black
            ),
            border = BorderStroke(0.8.dp, PostMeColors.Hairline),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Open Battery Optimization Settings")
        }

        // App Logs Viewer + Copy
        Card(
            colors = CardDefaults.cardColors(containerColor = PostMeColors.SurfaceSubtle),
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
                    Text("App & Error Logs (${logs.size})", style = MaterialTheme.typography.titleSmall)
                    Row {
                        IconButton(
                            onClick = {
                                val text = if (logs.isEmpty()) {
                                    "No logs recorded."
                                } else {
                                    logs.joinToString("\n") { log ->
                                        "[${formatter.format(Date(log.timestampMillis))}] [${log.level}] ${log.source}: ${log.message}"
                                    }
                                }
                                clipboard.setText(AnnotatedString(text))
                                onLogsCopied()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy Logs", tint = PostMeColors.Black, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onClearLogs, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Clear Logs", tint = PostMeColors.Black, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                if (logs.isEmpty()) {
                    Text("No logs yet. Channel tests, AI calls, and scheduled posts will appear here.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        logs.take(30).forEach { log ->
                            Surface(
                                color = PostMeColors.White,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.5.dp, PostMeColors.Hairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${log.level} • ${log.source}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (log.level == "ERROR") PostMeColors.ErrorRed else PostMeColors.Black
                                        )
                                        Text(
                                            text = formatter.format(Date(log.timestampMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PostMeColors.Muted
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(log.message, style = MaterialTheme.typography.bodySmall, color = PostMeColors.Black)
                                }
                            }
                        }
                    }
                }
            }
        }

        // App Updates
        Card(
            colors = CardDefaults.cardColors(containerColor = PostMeColors.White),
            border = BorderStroke(0.8.dp, PostMeColors.Hairline),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("App Updates", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Installed version $currentVersion. PostMe checks for updates when the app opens.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(
                    onClick = onCheckForUpdate,
                    enabled = !checkingUpdate,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PostMeColors.SurfaceSubtle,
                        contentColor = PostMeColors.Black
                    ),
                    border = BorderStroke(0.8.dp, PostMeColors.Hairline),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (checkingUpdate) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = PostMeColors.Black
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (checkingUpdate) "Checking for Updates..." else "Check for Updates")
                }
            }
        }
    }
}
