package com.postme.app.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.postme.app.data.db.ChannelAccountEntity
import com.postme.app.data.model.PlatformType
import com.postme.app.social.SocialProvider
import com.postme.app.ui.components.CoralSwitch
import com.postme.app.ui.components.DiagonalActionButton
import com.postme.app.ui.components.Pill
import com.postme.app.ui.components.PlatformBadge
import com.postme.app.ui.components.PostMeCard
import com.postme.app.ui.components.ScreenHeader
import com.postme.app.ui.components.softPressScale
import com.postme.app.ui.platformIcon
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
    val enabledCount = accounts.count { it.isEnabled }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PostMeColors.Canvas)
            .padding(horizontal = 18.dp)
    ) {
        ScreenHeader(title = "Social Channels")

        Surface(
            color = PostMeColors.ElectricBlue,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Connections",
                        style = MaterialTheme.typography.labelSmall,
                        color = PostMeColors.White.copy(alpha = 0.8f)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "$enabledCount of ${providers.size} active",
                        style = MaterialTheme.typography.titleLarge,
                        color = PostMeColors.White
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Keys stay encrypted on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PostMeColors.White.copy(alpha = 0.85f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    accounts.take(3).forEach { account ->
                        PlatformBadge(
                            iconRes = platformIcon(account.platform),
                            contentDescription = account.platform.displayName,
                            size = 34.dp,
                            container = PostMeColors.White
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(providers, key = { it.platform.name }) { provider ->
                val account = accountByPlatform[provider.platform]
                val isConnected = account != null

                PostMeCard(padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlatformBadge(
                            iconRes = platformIcon(provider.platform),
                            contentDescription = provider.platform.displayName,
                            size = 44.dp,
                            container = if (isConnected) PostMeColors.CoralSoft else PostMeColors.White
                        )
                        Spacer(Modifier.size(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(provider.platform.displayName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                account?.handle ?: "Not connected",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (account != null) {
                            CoralSwitch(
                                checked = account.isEnabled,
                                onCheckedChange = { onToggleChannel(account, it) }
                            )
                        } else {
                            Surface(
                                onClick = {
                                    configuringProvider = provider
                                    configuringExisting = null
                                },
                                color = PostMeColors.Coral,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.softPressScale(0.95f)
                            ) {
                                Text(
                                    "Connect",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PostMeColors.White,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    if (account != null) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Pill(
                                text = if (account.isEnabled) "Active" else "Paused",
                                background = if (account.isEnabled) PostMeColors.CoralSoft else PostMeColors.White,
                                color = if (account.isEnabled) PostMeColors.Coral else PostMeColors.Muted
                            )
                            Spacer(Modifier.weight(1f))
                            SmallIconButton(
                                icon = Icons.Default.CheckCircle,
                                contentDescription = "Test connection",
                                onClick = { onTestChannel(account) }
                            )
                            Spacer(Modifier.size(6.dp))
                            SmallIconButton(
                                icon = Icons.Default.Delete,
                                contentDescription = "Disconnect",
                                onClick = { onDeleteChannel(account) }
                            )
                            Spacer(Modifier.size(6.dp))
                            DiagonalActionButton(
                                onClick = {
                                    configuringProvider = provider
                                    configuringExisting = account
                                },
                                size = 32.dp,
                                contentDescription = "Edit channel"
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(112.dp)) }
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

@Composable
private fun SmallIconButton(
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
        shape = RoundedCornerShape(28.dp),
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlatformBadge(
                    iconRes = platformIcon(provider.platform),
                    contentDescription = null,
                    size = 34.dp,
                    container = PostMeColors.CoralSoft
                )
                Spacer(Modifier.size(10.dp))
                Text(provider.platform.displayName, color = PostMeColors.Black)
            }
        },
        text = {
            val context = LocalContext.current
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Surface(
                    color = PostMeColors.CoralSoft,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Setup Guide",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PostMeColors.Coral,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            provider.portalUrl?.let { url ->
                                Surface(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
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
                                            text = "Open Portal",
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
                        }

                        provider.setupSteps.forEachIndexed { idx, step ->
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
                Spacer(Modifier.height(12.dp))

                TextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Label", color = PostMeColors.Muted) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                provider.credentialFields.forEach { field ->
                    Spacer(Modifier.height(8.dp))
                    TextField(
                        value = fieldValues[field.key].orEmpty(),
                        onValueChange = { fieldValues[field.key] = it },
                        label = { Text(field.label, color = PostMeColors.Muted) },
                        placeholder = { Text(field.hint, color = PostMeColors.Muted) },
                        visualTransformation = if (field.isSecret) {
                            PasswordVisualTransformation()
                        } else {
                            VisualTransformation.None
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = dialogFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = verifyFirst,
                        onCheckedChange = { verifyFirst = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = PostMeColors.Coral,
                            checkmarkColor = PostMeColors.White,
                            uncheckedColor = PostMeColors.Muted
                        )
                    )
                    Text(
                        "Verify connection before saving",
                        style = MaterialTheme.typography.bodySmall,
                        color = PostMeColors.Black
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(displayName, fieldValues.toMap(), verifyFirst) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = PostMeColors.Coral,
                    contentColor = PostMeColors.White
                ),
                shape = RoundedCornerShape(50)
            ) { Text("Save", fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = PostMeColors.Black)
            }
        }
    )
}

@Composable
private fun dialogFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = PostMeColors.SurfaceSubtle,
    unfocusedContainerColor = PostMeColors.SurfaceSubtle,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    focusedTextColor = PostMeColors.Black,
    unfocusedTextColor = PostMeColors.Black
)
