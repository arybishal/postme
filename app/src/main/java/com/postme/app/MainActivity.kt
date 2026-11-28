package com.postme.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.postme.app.BuildConfig
import com.postme.app.ui.PostMeViewModel
import com.postme.app.ui.screens.ChannelsScreen
import com.postme.app.ui.screens.ComposeScreen
import com.postme.app.ui.screens.HomeScreen
import com.postme.app.ui.screens.QueueScreen
import com.postme.app.ui.screens.SettingsScreen
import com.postme.app.ui.theme.PostMeColors
import com.postme.app.ui.theme.PostMeTheme
import com.postme.app.update.installApk
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            )
        )
        setContent {
            PostMeTheme {
                PostMeRoot()
            }
        }
    }
}

private enum class NavTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    QUEUE("Queue", Icons.Default.CalendarMonth),
    COMPOSE("Compose", Icons.Default.Create),
    CHANNELS("Channels", Icons.Default.Hub),
    SETTINGS("Settings", Icons.Default.Settings)
}

@Composable
private fun PostMeRoot(vm: PostMeViewModel = viewModel()) {
    var currentTab by remember { mutableStateOf(NavTab.HOME) }
    val accounts by vm.accounts.collectAsState()
    val posts by vm.posts.collectAsState()
    val logs by vm.logs.collectAsState()
    val aiBusy by vm.aiBusy.collectAsState()
    val updateState by vm.updateState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        vm.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        vm.checkForUpdate(background = true)
    }

    LaunchedEffect(updateState.downloadedFile) {
        val file = updateState.downloadedFile ?: return@LaunchedEffect
        if (installApk(context, file)) {
            vm.dismissUpdate()
        } else {
            snackbarHostState.showSnackbar("Allow installs from PostMe, then tap Install")
        }
    }

    Scaffold(
        containerColor = PostMeColors.White,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = PostMeColors.Black,
                    contentColor = PostMeColors.Yellow
                )
            }
        },
        bottomBar = {
            Column(modifier = Modifier.background(PostMeColors.White)) {
                HorizontalDivider(thickness = 0.8.dp, color = PostMeColors.Hairline)
                NavigationBar(
                    containerColor = PostMeColors.White,
                    tonalElevation = 0.dp
                ) {
                    NavTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = {
                                Text(
                                    tab.label,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = PostMeColors.Black
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PostMeColors.Black,
                                selectedTextColor = PostMeColors.Black,
                                unselectedIconColor = PostMeColors.Muted,
                                unselectedTextColor = PostMeColors.Black,
                                indicatorColor = PostMeColors.Yellow
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PostMeColors.White)
                .padding(padding)
        ) {
            when (currentTab) {
                NavTab.HOME -> HomeScreen(
                    accounts = accounts,
                    posts = posts,
                    logs = logs,
                    onNavigateToChannels = { currentTab = NavTab.CHANNELS },
                    onNavigateToQueue = { currentTab = NavTab.QUEUE },
                    onNavigateToCompose = { currentTab = NavTab.COMPOSE },
                    onNavigateToLogs = { currentTab = NavTab.SETTINGS }
                )
                NavTab.QUEUE -> QueueScreen(
                    posts = posts,
                    accounts = accounts,
                    onRetryOrPublishNow = vm::retryOrPublishNow,
                    onDelete = vm::deletePost,
                    onImportBulkCsv = vm::importBulkCsv
                )
                NavTab.COMPOSE -> ComposeScreen(
                    accounts = accounts,
                    aiBusy = aiBusy,
                    onGeneratePost = vm::generatePostWithAi,
                    onGenerateHashtags = vm::generateHashtagsWithAi,
                    onGenerateImage = vm::generateImageWithAi,
                    onSubmitPost = vm::schedulePost
                )
                NavTab.CHANNELS -> ChannelsScreen(
                    accounts = accounts,
                    providers = vm.providers,
                    getAccountCredentials = vm::getAccountCredentials,
                    onSaveChannel = vm::addOrUpdateChannel,
                    onTestChannel = vm::testChannel,
                    onToggleChannel = vm::toggleChannel,
                    onDeleteChannel = vm::deleteChannel
                )
                NavTab.SETTINGS -> SettingsScreen(
                    initialGeminiKey = vm.getGeminiApiKey(),
                    initialMediaHost = vm.getMediaHostConfig(),
                    logs = logs,
                    currentVersion = BuildConfig.VERSION_NAME,
                    checkingUpdate = updateState.checking,
                    onCheckForUpdate = { vm.checkForUpdate() },
                    onSaveGeminiKey = vm::saveGeminiApiKey,
                    onSaveMediaHost = vm::saveMediaHostConfig,
                    onClearLogs = vm::clearLogs,
                    onLogsCopied = {
                        scope.launch { snackbarHostState.showSnackbar("Logs copied to clipboard") }
                    }
                )
            }
        }
    }

    val update = updateState.available
    if (update != null) {
        AlertDialog(
            onDismissRequest = { if (!updateState.downloading) vm.dismissUpdate() },
            containerColor = PostMeColors.White,
            title = { Text("Update available", color = PostMeColors.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "PostMe v${update.versionName} is available. You are on v${BuildConfig.VERSION_NAME}.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    when {
                        updateState.downloading -> {
                            LinearProgressIndicator(
                                progress = { updateState.progress / 100f },
                                modifier = Modifier.fillMaxWidth(),
                                color = PostMeColors.Black,
                                trackColor = PostMeColors.Hairline
                            )
                            Text(
                                "Downloading ${updateState.progress}%",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        updateState.downloadedFile != null -> Text(
                            "Download complete. Tap Install to finish.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        update.notes.isNotBlank() -> Text(
                            text = update.notes,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 8,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .heightIn(max = 200.dp)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                }
            },
            confirmButton = {
                when {
                    updateState.downloading -> TextButton(onClick = {}) {
                        Text("Downloading...", color = PostMeColors.Muted)
                    }
                    updateState.downloadedFile != null -> Button(
                        onClick = {
                            val file = updateState.downloadedFile
                            if (file != null && installApk(context, file)) {
                                vm.dismissUpdate()
                            } else {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Allow installs from PostMe, then tap Install")
                                }
                            }
                        }
                    ) { Text("Install") }
                    else -> Button(onClick = vm::downloadUpdate) { Text("Download") }
                }
            },
            dismissButton = {
                TextButton(onClick = vm::dismissUpdate, enabled = !updateState.downloading) {
                    Text("Later", color = PostMeColors.Black)
                }
            }
        )
    }
}
