package com.postme.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.postme.app.data.db.ScheduledPostEntity
import com.postme.app.ui.PostMeViewModel
import com.postme.app.ui.components.PostMeMotion
import com.postme.app.ui.components.softPressScale
import com.postme.app.ui.screens.AppLockScreen
import com.postme.app.ui.screens.ChannelsScreen
import com.postme.app.ui.screens.ComposeScreen
import com.postme.app.ui.screens.HomeScreen
import com.postme.app.ui.screens.MandatoryLockSetupScreen
import com.postme.app.ui.screens.OnboardingScreen
import com.postme.app.ui.screens.PostDetailScreen
import com.postme.app.ui.screens.QueueScreen
import com.postme.app.ui.screens.SettingsScreen
import com.postme.app.ui.theme.PostMeColors
import com.postme.app.ui.theme.PostMeTheme
import com.postme.app.update.installApk
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestHighestRefreshRate()

        val white = android.graphics.Color.WHITE
        val darkNav = android.graphics.Color.rgb(28, 28, 30)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(white, white),
            navigationBarStyle = SystemBarStyle.dark(darkNav)
        )
        setContent {
            PostMeTheme {
                PostMeRoot()
            }
        }
    }

    private fun requestHighestRefreshRate() {
        val modes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display?.supportedModes
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay?.supportedModes
        }
        val bestMode = modes?.maxByOrNull { it.refreshRate } ?: return
        window.attributes = window.attributes.apply {
            preferredDisplayModeId = bestMode.modeId
        }
    }
}

private enum class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    QUEUE("Schedule", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    COMPOSE("Compose", Icons.Filled.AutoFixHigh, Icons.Filled.AutoFixHigh),
    CHANNELS("Channels", Icons.Filled.Hub, Icons.Outlined.Hub),
    SETTINGS("Account", Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
private fun PostMeRoot(vm: PostMeViewModel = viewModel()) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { NavTab.entries.size })
    val accounts by vm.accounts.collectAsState()
    val posts by vm.posts.collectAsState()
    val logs by vm.logs.collectAsState()
    val aiBusy by vm.aiBusy.collectAsState()
    val updateState by vm.updateState.collectAsState()
    val geminiState by vm.geminiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var selectedPostForDetail by remember { mutableStateOf<ScheduledPostEntity?>(null) }
    var showOnboarding by remember { mutableStateOf(!vm.isOnboardingCompleted()) }
    var needsLockSetup by remember { mutableStateOf(!vm.isAppLockConfigured()) }
    var isAppLocked by remember { mutableStateOf(vm.isAppLockConfigured()) }

    val navigateToTab: (NavTab) -> Unit = { tab ->
        scope.launch {
            pagerState.animateScrollToPage(
                page = tab.ordinal,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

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

    BackHandler(enabled = selectedPostForDetail != null) {
        selectedPostForDetail = null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = PostMeColors.Canvas,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = PostMeColors.NavBarDark,
                        contentColor = PostMeColors.White,
                        actionColor = PostMeColors.Coral,
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            },
            bottomBar = {
                ReferenceDarkBottomBar(
                    currentPage = pagerState.currentPage,
                    onSelectTab = navigateToTab
                )
            }
        ) { padding ->
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .background(PostMeColors.Canvas)
                    .padding(top = padding.calculateTopPadding())
            ) { page ->
                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                val scale = (1f - (pageOffset * 0.03f)).coerceIn(0.95f, 1f)
                val alpha = (1f - (pageOffset * 0.25f)).coerceIn(0.75f, 1f)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                        }
                ) {
                    when (NavTab.entries[page]) {
                        NavTab.HOME -> HomeScreen(
                            accounts = accounts,
                            posts = posts,
                            logs = logs,
                            onNavigateToChannels = { navigateToTab(NavTab.CHANNELS) },
                            onNavigateToQueue = { navigateToTab(NavTab.QUEUE) },
                            onNavigateToCompose = { navigateToTab(NavTab.COMPOSE) },
                            onNavigateToLogs = { navigateToTab(NavTab.SETTINGS) },
                            onOpenPostDetail = { post -> selectedPostForDetail = post }
                        )
                        NavTab.QUEUE -> QueueScreen(
                            posts = posts,
                            accounts = accounts,
                            onRetryOrPublishNow = vm::retryOrPublishNow,
                            onDelete = vm::deletePost,
                            onImportBulkCsv = vm::importBulkCsv,
                            onOpenPostDetail = { post -> selectedPostForDetail = post }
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
                            },
                            onExportBackup = vm::exportEncryptedBackup,
                            onImportBackup = vm::importEncryptedBackup,
                            initialAppLockEnabled = vm.isAppLockEnabled(),
                            initialBiometricEnabled = vm.isBiometricLockEnabled(),
                            initialHasPasscode = vm.hasAppLockPasscode(),
                            onSaveLockPasscode = vm::saveAppLockPasscode,
                            onToggleAppLock = vm::setAppLockEnabled,
                            onToggleBiometricLock = vm::setBiometricLockEnabled,
                            onClearAppLock = vm::clearAppLock,
                            onLockNow = { isAppLocked = true },
                            geminiState = geminiState,
                            onFetchGeminiModels = vm::fetchGeminiModels,
                            onSelectGeminiModel = vm::selectGeminiModel,
                            onTestGeminiModel = vm::testAndActivateGeminiModel
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = selectedPostForDetail != null,
            enter = slideInVertically(
                initialOffsetY = { it / 6 },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(animationSpec = PostMeMotion.SoftSpring),
            exit = slideOutVertically(
                targetOffsetY = { it / 6 },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeOut(animationSpec = PostMeMotion.SoftSpring)
        ) {
            selectedPostForDetail?.let { post ->
                val livePost = posts.find { it.id == post.id } ?: post
                PostDetailScreen(
                    post = livePost,
                    accounts = accounts,
                    onBack = { selectedPostForDetail = null },
                    onPublishNow = {
                        vm.retryOrPublishNow(livePost)
                        selectedPostForDetail = null
                    },
                    onDelete = {
                        vm.deletePost(livePost)
                        selectedPostForDetail = null
                    },
                    onCopied = {
                        scope.launch { snackbarHostState.showSnackbar("Copied to clipboard") }
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = showOnboarding,
            enter = fadeIn(animationSpec = PostMeMotion.SoftSpring),
            exit = fadeOut(animationSpec = PostMeMotion.SoftSpring)
        ) {
            OnboardingScreen(
                onFinish = {
                    vm.completeOnboarding()
                    showOnboarding = false
                }
            )
        }

        AnimatedVisibility(
            visible = needsLockSetup && !showOnboarding,
            enter = fadeIn(animationSpec = PostMeMotion.SoftSpring),
            exit = fadeOut(animationSpec = PostMeMotion.SoftSpring)
        ) {
            MandatoryLockSetupScreen(
                onSaveLock = { passcode, enableBio ->
                    vm.saveAppLockPasscode(passcode)
                    if (enableBio) {
                        vm.setBiometricLockEnabled(true)
                    }
                    needsLockSetup = false
                    isAppLocked = false
                }
            )
        }

        AnimatedVisibility(
            visible = isAppLocked && !needsLockSetup && !showOnboarding,
            enter = fadeIn(animationSpec = PostMeMotion.SoftSpring),
            exit = fadeOut(animationSpec = PostMeMotion.SoftSpring)
        ) {
            AppLockScreen(
                biometricEnabled = vm.isBiometricLockEnabled(),
                hasPasscode = vm.hasAppLockPasscode(),
                onVerifyPasscode = vm::verifyAppLockPasscode,
                onUnlocked = { isAppLocked = false }
            )
        }
    }

    val update = updateState.available
    if (update != null) {
        AlertDialog(
            onDismissRequest = { if (!updateState.downloading) vm.dismissUpdate() },
            containerColor = PostMeColors.White,
            shape = RoundedCornerShape(28.dp),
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
                                color = PostMeColors.Coral,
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
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PostMeColors.Coral,
                            contentColor = PostMeColors.White
                        ),
                        shape = RoundedCornerShape(50)
                    ) { Text("Install", fontWeight = FontWeight.SemiBold) }
                    else -> Button(
                        onClick = vm::downloadUpdate,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PostMeColors.Coral,
                            contentColor = PostMeColors.White
                        ),
                        shape = RoundedCornerShape(50)
                    ) { Text("Download", fontWeight = FontWeight.SemiBold) }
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

@Composable
private fun ReferenceDarkBottomBar(
    currentPage: Int,
    onSelectTab: (NavTab) -> Unit
) {
    val barHeight = 56.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = PostMeColors.NavBarDark,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavTab.entries.forEachIndexed { index, tab ->
                    val selected = currentPage == index
                    val interactionSource = remember { MutableInteractionSource() }

                    if (tab == NavTab.COMPOSE) {
                        // Reserve space in the row; the actual full circle is rendered above without clipping
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        val badgeColor by animateColorAsState(
                            targetValue = if (selected) PostMeColors.White else Color.Transparent,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "navBadge"
                        )
                        val iconTint by animateColorAsState(
                            targetValue = if (selected) PostMeColors.Coral else PostMeColors.Muted,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "navTint"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.05f else 1f,
                            animationSpec = PostMeMotion.SnappySpring,
                            label = "navScale"
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .softPressScale(0.92f, interactionSource)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) { onSelectTab(tab) }
                                .semantics { contentDescription = tab.label }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                                    .background(badgeColor, CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    tint = iconTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                fontSize = 9.sp,
                                lineHeight = 10.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) PostMeColors.White else PostMeColors.Muted
                            )
                        }
                    }
                }
            }
        }

        // Unclipped full-circle center Compose button floating cleanly over the bar
        val composeSelected = currentPage == NavTab.COMPOSE.ordinal
        val composeInteraction = remember { MutableInteractionSource() }
        val centerScale by animateFloatAsState(
            targetValue = if (composeSelected) 1.08f else 1f,
            animationSpec = PostMeMotion.SnappySpring,
            label = "centerScale"
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 5.dp)
                .softPressScale(0.92f, composeInteraction)
                .clickable(
                    interactionSource = composeInteraction,
                    indication = null
                ) { onSelectTab(NavTab.COMPOSE) }
                .semantics { contentDescription = NavTab.COMPOSE.label }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(y = (-8).dp)
                    .size(46.dp)
                    .graphicsLayer {
                        scaleX = centerScale
                        scaleY = centerScale
                    }
                    .background(PostMeColors.White, CircleShape)
                    .border(
                        width = 3.5.dp,
                        color = PostMeColors.NavBarDark,
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = NavTab.COMPOSE.selectedIcon,
                    contentDescription = NavTab.COMPOSE.label,
                    tint = if (composeSelected) PostMeColors.Coral else PostMeColors.Black,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = NavTab.COMPOSE.label,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                fontWeight = if (composeSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (composeSelected) PostMeColors.White else PostMeColors.Muted,
                modifier = Modifier.offset(y = (-5).dp)
            )
        }
    }
}
