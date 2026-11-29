package com.postme.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.postme.app.ui.BiometricHelper
import com.postme.app.ui.components.CoralSwitch
import com.postme.app.ui.components.Pill
import com.postme.app.ui.components.softPressScale
import com.postme.app.ui.theme.PostMeColors

@Composable
fun MandatoryLockSetupScreen(
    onSaveLock: (passcode: String, enableBiometric: Boolean) -> Unit
) {
    val context = LocalContext.current
    val deviceAuthAvailable = remember(context) { BiometricHelper.isDeviceAuthAvailable(context) }
    var passcode by remember { mutableStateOf("") }
    var enableBiometric by remember { mutableStateOf(deviceAuthAvailable) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val submitSetup: () -> Unit = {
        val clean = passcode.trim()
        if (clean.length < 4) {
            errorMsg = "Enter at least 4 characters for your mobile number or password"
        } else {
            errorMsg = null
            onSaveLock(clean, enableBiometric && deviceAuthAvailable)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PostMeColors.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(76.dp)
                .background(PostMeColors.CoralSoft, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = "Mandatory App Lock",
                tint = PostMeColors.Coral,
                modifier = Modifier.size(34.dp)
            )
        }

        Spacer(Modifier.height(16.dp))
        Pill(text = "REQUIRED SECURITY", background = PostMeColors.CoralSoft, color = PostMeColors.Coral)
        Spacer(Modifier.height(12.dp))

        Text(
            text = "Secure PostMe",
            style = MaterialTheme.typography.headlineSmall,
            color = PostMeColors.Black
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Set a mobile number or password to protect your social API keys, passwords, and scheduled posts.",
            style = MaterialTheme.typography.bodySmall,
            color = PostMeColors.Muted,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(24.dp))

        TextField(
            value = passcode,
            onValueChange = {
                passcode = it
                errorMsg = null
            },
            placeholder = { Text("Mobile number or password (min 4 chars)", color = PostMeColors.Muted) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { submitSetup() }),
            shape = RoundedCornerShape(18.dp),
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

        if (deviceAuthAvailable) {
            Spacer(Modifier.height(12.dp))
            Surface(
                color = PostMeColors.SurfaceSubtle,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = null,
                        tint = PostMeColors.Coral,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fingerprint / Device PIN", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Allow side-by-side biometric unlock",
                            style = MaterialTheme.typography.labelSmall,
                            color = PostMeColors.Muted
                        )
                    }
                    CoralSwitch(
                        checked = enableBiometric,
                        onCheckedChange = { enableBiometric = it }
                    )
                }
            }
        }

        AnimatedVisibility(visible = errorMsg != null) {
            Text(
                text = errorMsg.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = PostMeColors.ErrorRed,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp)
            )
        }

        Spacer(Modifier.height(18.dp))

        Button(
            onClick = submitSetup,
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
                "Enable Lock & Continue",
                style = MaterialTheme.typography.labelLarge,
                color = PostMeColors.White,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun AppLockScreen(
    biometricEnabled: Boolean,
    hasPasscode: Boolean,
    onVerifyPasscode: (String) -> Boolean,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val triggerBiometric: () -> Unit = {
        BiometricHelper.authenticate(
            context = context,
            onSuccess = onUnlocked,
            onError = { msg -> errorMsg = msg }
        )
    }

    LaunchedEffect(biometricEnabled) {
        if (biometricEnabled && BiometricHelper.isDeviceAuthAvailable(context)) {
            triggerBiometric()
        }
    }

    val attemptUnlock: () -> Unit = {
        if (input.isBlank()) {
            errorMsg = "Enter your mobile number or password"
        } else if (onVerifyPasscode(input)) {
            errorMsg = null
            onUnlocked()
        } else {
            errorMsg = "Incorrect mobile number or password"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PostMeColors.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(76.dp)
                .background(PostMeColors.CoralSoft, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "App Locked",
                tint = PostMeColors.Coral,
                modifier = Modifier.size(34.dp)
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = "PostMe Locked",
            style = MaterialTheme.typography.headlineSmall,
            color = PostMeColors.Black
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (biometricEnabled && hasPasscode) {
                "Enter your mobile number / password, or unlock with fingerprint or device PIN."
            } else if (biometricEnabled) {
                "Verify with your fingerprint or device PIN to continue."
            } else {
                "Enter your mobile number or password to unlock."
            },
            style = MaterialTheme.typography.bodySmall,
            color = PostMeColors.Muted,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(24.dp))

        if (hasPasscode) {
            TextField(
                value = input,
                onValueChange = {
                    input = it
                    errorMsg = null
                },
                placeholder = { Text("Mobile number or password", color = PostMeColors.Muted) },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { attemptUnlock() }),
                shape = RoundedCornerShape(18.dp),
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

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = attemptUnlock,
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
                    "Unlock",
                    style = MaterialTheme.typography.labelLarge,
                    color = PostMeColors.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (biometricEnabled && BiometricHelper.isDeviceAuthAvailable(context)) {
            if (hasPasscode) Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = triggerBiometric,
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
                Icon(
                    imageVector = Icons.Default.Fingerprint,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    "Use Fingerprint / Device PIN",
                    style = MaterialTheme.typography.labelLarge,
                    color = PostMeColors.Coral,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        AnimatedVisibility(visible = errorMsg != null) {
            Text(
                text = errorMsg.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = PostMeColors.ErrorRed,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}
