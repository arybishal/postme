package com.postme.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.postme.app.data.db.AppLogEntity
import com.postme.app.ui.BiometricHelper
import com.postme.app.ui.GeminiUiState
import com.postme.app.ui.components.CoralSwitch
import com.postme.app.ui.components.IconTile
import com.postme.app.ui.components.Pill
import com.postme.app.ui.components.PostMeCard
import com.postme.app.ui.components.ScreenHeader
import com.postme.app.ui.components.softPressScale
import com.postme.app.ui.theme.PostMeColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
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
    onLogsCopied: () -> Unit,
    onExportBackup: (Uri, String) -> Unit,
    onImportBackup: (Uri, String) -> Unit,
    initialAppLockEnabled: Boolean = false,
    initialBiometricEnabled: Boolean = false,
    initialHasPasscode: Boolean = false,
    onSaveLockPasscode: (String) -> Unit = {},
    onToggleAppLock: (Boolean) -> Unit = {},
    onToggleBiometricLock: (Boolean) -> Unit = {},
    onClearAppLock: () -> Unit = {},
    onLockNow: () -> Unit = {},
    geminiState: GeminiUiState = GeminiUiState(),
    onFetchGeminiModels: (String) -> Unit = {},
    onSelectGeminiModel: (String) -> Unit = {},
    onTestGeminiModel: (String, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var geminiKey by remember { mutableStateOf(initialGeminiKey) }
    var cloudName by remember { mutableStateOf(initialMediaHost.first) }
    var uploadPreset by remember { mutableStateOf(initialMediaHost.second) }
    val formatter = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    val fileDateFormatter = remember { SimpleDateFormat("yyyyMMdd-HHmm", Locale.getDefault()) }

    var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showSetPasscodeDialog by remember { mutableStateOf(false) }

    var appLockEnabled by remember(initialAppLockEnabled) { mutableStateOf(initialAppLockEnabled) }
    var biometricEnabled by remember(initialBiometricEnabled) { mutableStateOf(initialBiometricEnabled) }
    var hasPasscode by remember(initialHasPasscode) { mutableStateOf(initialHasPasscode) }
    val deviceAuthAvailable = remember(context) { BiometricHelper.isDeviceAuthAvailable(context) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val pass = pendingExportPassphrase
        pendingExportPassphrase = null
        if (uri != null && !pass.isNullOrBlank()) {
            onExportBackup(uri, pass)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
            showImportDialog = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PostMeColors.Canvas)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        ScreenHeader(title = "Account")

        PostMeCard(padding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .background(PostMeColors.Coral, CircleShape)
                ) {
                    Text(
                        "PM",
                        style = MaterialTheme.typography.titleMedium,
                        color = PostMeColors.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("PostMe Studio", style = MaterialTheme.typography.titleLarge)
                    Text("Version $currentVersion", style = MaterialTheme.typography.bodySmall)
                }
                Pill("BYOK", PostMeColors.CoralSoft, color = PostMeColors.Coral)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Bring your own keys. Everything runs on this phone and credentials stay encrypted.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(Modifier.height(12.dp))

        PostMeCard(padding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconTile(Icons.Default.Lock, contentDescription = "Encrypted backup")
                Column(modifier = Modifier.weight(1f)) {
                    Text("Encrypted Backup & Restore", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Export or import all posts, schedules, APIs, and social keys in a password-encrypted ZIP.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                    },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PostMeColors.White,
                        contentColor = PostMeColors.Coral
                    ),
                    border = BorderStroke(1.dp, PostMeColors.CoralBorder),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .softPressScale(0.97f)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Import ZIP", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { showExportDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PostMeColors.Coral,
                        contentColor = PostMeColors.White
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .softPressScale(0.97f)
                ) {
                    Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Export ZIP", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        PostMeCard(padding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconTile(Icons.Default.Lock, contentDescription = "App Lock")
                Column(modifier = Modifier.weight(1f)) {
                    Text("App Lock & Security", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Mandatory protection with mobile number / password and fingerprint / device PIN.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Pill("Active", PostMeColors.CoralSoft, color = PostMeColors.Coral)
            }

            if (deviceAuthAvailable) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = PostMeColors.Hairline)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconTile(Icons.Default.Fingerprint, contentDescription = "Biometric lock")
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fingerprint / Device PIN", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Unlock side-by-side using system biometrics",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    CoralSwitch(
                        checked = biometricEnabled,
                        onCheckedChange = { enabled ->
                            if (!enabled && !hasPasscode) {
                                showSetPasscodeDialog = true
                            } else {
                                biometricEnabled = enabled
                                onToggleBiometricLock(enabled)
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showSetPasscodeDialog = true },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PostMeColors.White,
                        contentColor = PostMeColors.Coral
                    ),
                    border = BorderStroke(1.dp, PostMeColors.CoralBorder),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .softPressScale(0.97f)
                ) {
                    Text(
                        if (hasPasscode) "Change Passcode" else "Set Passcode",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = onLockNow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PostMeColors.NavBarDark,
                        contentColor = PostMeColors.White
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .height(44.dp)
                        .softPressScale(0.97f)
                ) {
                    Text("Lock Now", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        PostMeCard(padding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Gemini AI key & model", style = MaterialTheme.typography.titleSmall)
                if (geminiState.verifiedModel.isNotBlank()) {
                    Pill(
                        text = "Verified: ${geminiState.verifiedModel}",
                        background = PostMeColors.SuccessSoft,
                        color = PostMeColors.SuccessGreen
                    )
                } else {
                    Pill(
                        text = "Not tested",
                        background = PostMeColors.White,
                        color = PostMeColors.Muted
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Load available models for your key, test one, and PostMe will use only the verified model.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(10.dp))
            TextField(
                value = geminiKey,
                onValueChange = { geminiKey = it },
                placeholder = { Text("AIza...", color = PostMeColors.Muted) },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = settingsFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onSaveGeminiKey(geminiKey) },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PostMeColors.White,
                        contentColor = PostMeColors.Coral
                    ),
                    border = BorderStroke(1.dp, PostMeColors.CoralBorder),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .softPressScale(0.97f)
                ) {
                    Text("Save key", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { onFetchGeminiModels(geminiKey) },
                    enabled = !geminiState.busy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PostMeColors.Coral,
                        contentColor = PostMeColors.White
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .softPressScale(0.97f)
                ) {
                    if (geminiState.busy && geminiState.models.isEmpty()) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = PostMeColors.White
                        )
                        Spacer(Modifier.size(6.dp))
                    }
                    Text("Load models", fontWeight = FontWeight.SemiBold)
                }
            }

            if (geminiState.models.isNotEmpty()) {
                var modelMenuExpanded by remember { mutableStateOf(false) }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Latest models",
                    style = MaterialTheme.typography.labelLarge,
                    color = PostMeColors.Black
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            onClick = { modelMenuExpanded = true },
                            color = PostMeColors.White,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .softPressScale(0.98f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = geminiState.selectedModel.ifBlank { "Select model" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = PostMeColors.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Choose Gemini model",
                                    tint = PostMeColors.Muted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = modelMenuExpanded,
                            onDismissRequest = { modelMenuExpanded = false },
                            containerColor = PostMeColors.White,
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            geminiState.models.forEach { model ->
                                val isSelected = geminiState.selectedModel == model.id
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = model.id,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) PostMeColors.Coral else PostMeColors.Black
                                        )
                                    },
                                    trailingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = PostMeColors.Coral,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        modelMenuExpanded = false
                                        onSelectGeminiModel(model.id)
                                    }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onTestGeminiModel(geminiKey, geminiState.selectedModel)
                        },
                        enabled = !geminiState.busy && geminiState.selectedModel.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PostMeColors.NavBarDark,
                            contentColor = PostMeColors.White
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .height(46.dp)
                            .softPressScale(0.96f)
                    ) {
                        if (geminiState.busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = PostMeColors.White
                            )
                            Spacer(Modifier.size(6.dp))
                        }
                        Text("Test", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            geminiState.lastTestMessage?.let { statusMsg ->
                Spacer(Modifier.height(8.dp))
                Text(
                    text = statusMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (geminiState.lastTestSuccess) PostMeColors.SuccessGreen else PostMeColors.ErrorRed
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        PostMeCard(padding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Public media host", style = MaterialTheme.typography.titleSmall)
                Pill("Instagram & TikTok", PostMeColors.CoralSoft, color = PostMeColors.Coral)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Optional. Required only for uploading local photos or videos from your phone to Instagram or TikTok.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(10.dp))

            Surface(
                color = PostMeColors.CoralSoft,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = PostMeColors.Coral,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Cloudinary Setup Guide",
                                style = MaterialTheme.typography.labelLarge,
                                color = PostMeColors.Coral,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://console.cloudinary.com/"))
                                    )
                                }
                            },
                            color = PostMeColors.White,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.softPressScale(0.95f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Open Console",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PostMeColors.Coral,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    imageVector = Icons.Default.NorthEast,
                                    contentDescription = null,
                                    tint = PostMeColors.Coral,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }

                    val cloudinarySteps = listOf(
                        "Create or sign in to a free Cloudinary account and copy your Cloud Name from the Dashboard.",
                        "Go to Settings > Upload > Upload presets and tap Add upload preset.",
                        "Set Signing Mode to Unsigned, save, and paste the preset name below."
                    )
                    cloudinarySteps.forEachIndexed { idx, step ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(18.dp)
                                    .background(PostMeColors.Coral, CircleShape)
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PostMeColors.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodySmall,
                                color = PostMeColors.Black,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            TextField(
                value = cloudName,
                onValueChange = { cloudName = it },
                placeholder = { Text("Cloud name", color = PostMeColors.Muted) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = settingsFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            TextField(
                value = uploadPreset,
                onValueChange = { uploadPreset = it },
                placeholder = { Text("Unsigned upload preset", color = PostMeColors.Muted) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = settingsFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Surface(
                onClick = { onSaveMediaHost(cloudName, uploadPreset) },
                color = PostMeColors.White,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .softPressScale(0.97f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Save media host", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        PostMeCard(padding = 14.dp) {
            SettingRow(
                icon = Icons.Default.BatterySaver,
                title = "Battery optimization",
                subtitle = "Keep scheduled publishing reliable",
                onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                }
            )
        }

        Spacer(Modifier.height(12.dp))

        PostMeCard(padding = 14.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("App logs", style = MaterialTheme.typography.titleSmall)
                    Text("${logs.size} entries", style = MaterialTheme.typography.labelSmall, color = PostMeColors.Muted)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CircleButton(
                        icon = Icons.Default.ContentCopy,
                        contentDescription = "Copy logs",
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
                        }
                    )
                    CircleButton(
                        icon = Icons.Default.DeleteOutline,
                        contentDescription = "Clear logs",
                        onClick = onClearLogs
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            if (logs.isEmpty()) {
                Text(
                    "No logs yet. Channel tests, AI calls, and scheduled posts appear here.",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    logs.take(20).forEachIndexed { index, log ->
                        if (index > 0) {
                            HorizontalDivider(color = PostMeColors.Hairline)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 5.dp)
                                    .size(6.dp)
                                    .background(
                                        if (log.level == "ERROR") PostMeColors.ErrorRed else PostMeColors.Coral,
                                        CircleShape
                                    )
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "${log.level} - ${log.source}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (log.level == "ERROR") PostMeColors.ErrorRed else PostMeColors.Muted
                                    )
                                    Text(
                                        formatter.format(Date(log.timestampMillis)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PostMeColors.Muted
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    log.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PostMeColors.Black,
                                    maxLines = 3,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconTile(Icons.Default.SystemUpdate, contentDescription = null)
                Column(modifier = Modifier.weight(1f)) {
                    Text("App updates", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Installed version $currentVersion",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onCheckForUpdate,
                enabled = !checkingUpdate,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PostMeColors.Coral,
                    contentColor = PostMeColors.White,
                    disabledContainerColor = PostMeColors.CoralSoft,
                    disabledContentColor = PostMeColors.Muted
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .softPressScale(0.97f)
            ) {
                if (checkingUpdate) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = PostMeColors.White
                    )
                    Spacer(Modifier.size(8.dp))
                }
                Text(
                    if (checkingUpdate) "Checking for updates..." else "Check for updates",
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "PostMe also checks on launch and installs updates inside the app.",
                style = MaterialTheme.typography.labelSmall,
                color = PostMeColors.Muted
            )
        }

        Spacer(Modifier.height(112.dp))
    }

    if (showExportDialog) {
        BackupPassphraseDialog(
            title = "Encrypt & Export ZIP",
            subtitle = "Set a passphrase to encrypt all posts, schedules, API keys, and passwords. Without it, the ZIP cannot be read.",
            confirmLabel = "Choose file",
            onDismiss = { showExportDialog = false },
            onConfirm = { pass ->
                showExportDialog = false
                pendingExportPassphrase = pass
                val stamp = fileDateFormatter.format(Date())
                exportLauncher.launch("postme-backup-$stamp.zip")
            }
        )
    }

    if (showImportDialog) {
        BackupPassphraseDialog(
            title = "Decrypt & Import ZIP",
            subtitle = "Enter the passphrase used when this PostMe backup ZIP was created.",
            confirmLabel = "Restore data",
            onDismiss = {
                showImportDialog = false
                pendingImportUri = null
            },
            onConfirm = { pass ->
                val uri = pendingImportUri
                showImportDialog = false
                pendingImportUri = null
                if (uri != null) {
                    onImportBackup(uri, pass)
                }
            }
        )
    }

    if (showSetPasscodeDialog) {
        BackupPassphraseDialog(
            title = "Set Mobile Number / Password",
            subtitle = "Enter at least 4 characters (e.g., your mobile number, PIN, or password) to lock PostMe.",
            confirmLabel = "Save Lock",
            minLength = 4,
            onDismiss = { showSetPasscodeDialog = false },
            onConfirm = { pass ->
                showSetPasscodeDialog = false
                hasPasscode = true
                appLockEnabled = true
                onSaveLockPasscode(pass)
            }
        )
    }
}

@Composable
private fun BackupPassphraseDialog(
    title: String,
    subtitle: String,
    confirmLabel: String,
    minLength: Int = 1,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var passphrase by remember { mutableStateOf("") }

    AlertDialog(
        containerColor = PostMeColors.White,
        shape = RoundedCornerShape(28.dp),
        onDismissRequest = onDismiss,
        title = { Text(title, color = PostMeColors.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
                TextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    placeholder = { Text("Enter passphrase", color = PostMeColors.Muted) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = PostMeColors.SurfaceSubtle,
                        unfocusedContainerColor = PostMeColors.SurfaceSubtle,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = PostMeColors.Black,
                        unfocusedTextColor = PostMeColors.Black,
                        cursorColor = PostMeColors.Coral
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(passphrase) },
                enabled = passphrase.trim().length >= minLength,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PostMeColors.Coral,
                    contentColor = PostMeColors.White
                ),
                shape = RoundedCornerShape(50)
            ) {
                Text(confirmLabel, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = PostMeColors.Black)
            }
        }
    )
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .softPressScale(0.98f)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconTile(icon, contentDescription = null)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = PostMeColors.Muted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = PostMeColors.White,
        shape = CircleShape,
        modifier = Modifier
            .size(32.dp)
            .softPressScale(0.92f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription, tint = PostMeColors.Black, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun settingsFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = PostMeColors.White,
    unfocusedContainerColor = PostMeColors.White,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    focusedTextColor = PostMeColors.Black,
    unfocusedTextColor = PostMeColors.Black,
    cursorColor = PostMeColors.Coral
)
