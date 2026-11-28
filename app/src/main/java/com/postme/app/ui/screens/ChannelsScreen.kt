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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.postme.app.data.db.ChannelAccountEntity
import com.postme.app.data.model.PlatformType
import com.postme.app.social.SocialProvider
import com.postme.app.ui.theme.PostMeColors

@Composable
fun ChannelsScreen(
    accounts: List<ChannelAccountEntity>,
    providers: List<SocialProvider>,
    getAccountCredentials: (String) -> Map<String, String>,
    onSaveChannel: (PlatformType, String, Map<String, String>, Boolean, ChannelAccountEntity?) -> Unit,
    onTestChannel: (ChannelAccountEntity) -> Unit,
    onToggleChannel: (ChannelAccountEntity, Boolean) -> Unit,
    onDeleteChannel: (ChannelAccountEntity) -> Unit
) {
    var configuringProvider by remember { mutableStateOf<SocialProvider?>(null) }
    var configuringExisting by remember { mutableStateOf<ChannelAccountEntity?>(null) }

    val accountByPlatform = remember(accounts) { accounts.associateBy { it.platform } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PostMeColors.White)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text("Social Channels", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Keys are encrypted on-device with Android Keystore.",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(providers, key = { it.platform.name }) { provider ->
                val account = accountByPlatform[provider.platform]
                val isConnected = account != null

                Card(
                    colors = CardDefaults.cardColors(containerColor = PostMeColors.White),
                    border = BorderStroke(0.8.dp, PostMeColors.Hairline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(
                                            if (isConnected) PostMeColors.Yellow else PostMeColors.SurfaceSubtle,
                                            RoundedCornerShape(9.dp)
                                        )
                                ) {
                                    Text(
                                        text = platformMonogram(provider.platform),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = PostMeColors.Black
                                    )
                                }

                                Column {
                                    Text(
                                        text = provider.platform.displayName,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = account?.handle ?: "Not configured",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = if (isConnected) PostMeColors.SuccessSoft else PostMeColors.SurfaceSubtle,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (isConnected) "Connected" else "Not Connected",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isConnected) PostMeColors.SuccessGreen else PostMeColors.Muted,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        configuringProvider = provider
                                        configuringExisting = account
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isConnected) PostMeColors.White else PostMeColors.Yellow,
                                        contentColor = PostMeColors.Black
                                    ),
                                    border = BorderStroke(0.8.dp, PostMeColors.Hairline),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(if (isConnected) "Edit" else "Configure", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        if (account != null) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = if (account.isEnabled) "Active" else "Paused",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PostMeColors.Muted,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                                Switch(
                                    checked = account.isEnabled,
                                    onCheckedChange = { onToggleChannel(account, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = PostMeColors.Black,
                                        checkedTrackColor = PostMeColors.Yellow,
                                        uncheckedThumbColor = PostMeColors.Black,
                                        uncheckedTrackColor = PostMeColors.SurfaceSubtle
                                    )
                                )
                                IconButton(onClick = { onTestChannel(account) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Test Connection", tint = PostMeColors.Black, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteChannel(account) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Disconnect", tint = PostMeColors.Black, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    configuringProvider?.let { provider ->
        val existingCreds = configuringExisting?.let { getAccountCredentials(it.id) }.orEmpty()
        ConfigureChannelDialog(
            provider = provider,
            existingAccount = configuringExisting,
            initialCredentials = existingCreds,
            onDismiss = {
                configuringProvider = null
                configuringExisting = null
            },
            onSave = { label, creds, verify ->
                onSaveChannel(provider.platform, label, creds, verify, configuringExisting)
                configuringProvider = null
                configuringExisting = null
            }
        )
    }
}

private fun platformMonogram(platform: PlatformType): String = when (platform) {
    PlatformType.BLUESKY -> "BS"
    PlatformType.MASTODON -> "MA"
    PlatformType.X_TWITTER -> "X"
    PlatformType.TELEGRAM -> "TG"
    PlatformType.DISCORD -> "DC"
    PlatformType.FACEBOOK_PAGE -> "FB"
    PlatformType.INSTAGRAM -> "IG"
    PlatformType.DEV_TO -> "DEV"
}

@Composable
private fun ConfigureChannelDialog(
    provider: SocialProvider,
    existingAccount: ChannelAccountEntity?,
    initialCredentials: Map<String, String>,
    onDismiss: () -> Unit,
    onSave: (String, Map<String, String>, Boolean) -> Unit
) {
    var displayName by remember { mutableStateOf(existingAccount?.displayName ?: provider.platform.displayName) }
    var verifyFirst by remember { mutableStateOf(true) }
    val fieldValues = remember(provider, existingAccount) {
        mutableStateMapOf<String, String>().apply {
            provider.credentialFields.forEach { field ->
                put(field.key, initialCredentials[field.key] ?: field.defaultValue)
            }
        }
    }

    AlertDialog(
        containerColor = PostMeColors.White,
        onDismissRequest = onDismiss,
        title = { Text("Configure ${provider.platform.displayName}", color = PostMeColors.Black) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Surface(
                    color = PostMeColors.YellowSoft,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = provider.setupInstructions,
                        style = MaterialTheme.typography.bodySmall,
                        color = PostMeColors.Black,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Label", color = PostMeColors.Black) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PostMeColors.Black,
                        unfocusedTextColor = PostMeColors.Black,
                        focusedBorderColor = PostMeColors.Black,
                        unfocusedBorderColor = PostMeColors.Hairline
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                provider.credentialFields.forEach { field ->
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = fieldValues[field.key].orEmpty(),
                        onValueChange = { fieldValues[field.key] = it },
                        label = { Text(field.label, color = PostMeColors.Black) },
                        placeholder = { Text(field.hint, color = PostMeColors.Muted) },
                        visualTransformation = if (field.isSecret) {
                            PasswordVisualTransformation()
                        } else {
                            VisualTransformation.None
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = PostMeColors.Black,
                            unfocusedTextColor = PostMeColors.Black,
                            focusedBorderColor = PostMeColors.Black,
                            unfocusedBorderColor = PostMeColors.Hairline
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = verifyFirst,
                        onCheckedChange = { verifyFirst = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = PostMeColors.Yellow,
                            checkmarkColor = PostMeColors.Black,
                            uncheckedColor = PostMeColors.Black
                        )
                    )
                    Text("Verify connection before saving", style = MaterialTheme.typography.bodySmall, color = PostMeColors.Black)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(displayName, fieldValues.toMap(), verifyFirst) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = PostMeColors.Yellow,
                    contentColor = PostMeColors.Black
                )
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = PostMeColors.Black)
            }
        }
    )
}
