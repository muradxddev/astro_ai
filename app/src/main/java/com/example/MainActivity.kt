package com.example

import android.os.Bundle
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.data.AstroWakeWordService
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.configureAppCheck
import com.example.ui.AstraViewModel
import com.example.ui.agent.AgentScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.chat.ChatScreen
import com.example.ui.components.AstraAmbientBackground
import com.example.ui.creator.VideoCreatorScreen
import com.example.ui.home.HomeScreen
import com.example.ui.hub.AndroidControlScreen
import com.example.ui.hub.CloudAdminScreen
import com.example.ui.hub.HubScreen
import com.example.ui.hub.LifeAssistantScreen
import com.example.ui.hub.MediaGalleryScreen
import com.example.ui.hub.MemoryScreen
import com.example.ui.hub.MultiAiBrainScreen
import com.example.ui.hub.SettingsScreen
import com.example.ui.hub.SoulAvatarScreen
import com.example.ui.theme.AstraTheme
import com.example.ui.vision.VisionScreen
import com.example.ui.voice.VoiceScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private const val ROUTE_HOME = "home"
private const val ROUTE_CHAT = "chat"
private const val ROUTE_VOICE = "voice"
private const val ROUTE_STUDIO = "studio"
private const val ROUTE_AGENT = "agent"
private const val ROUTE_HUB = "hub"
private const val ROUTE_VISION = "vision"
private const val ROUTE_MEMORY = "memory"
private const val ROUTE_LIFE = "life"
private const val ROUTE_CONTROL = "control"
private const val ROUTE_SOUL = "soul"
private const val ROUTE_MULTI_AI = "multi_ai"
private const val ROUTE_CLOUD = "cloud"
private const val ROUTE_MEDIA = "media"
private const val ROUTE_SETTINGS = "settings"

private data class TopNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

private val topNavItems = listOf(
    TopNavItem(ROUTE_HOME, "Home", Icons.Outlined.AutoAwesome, Icons.Filled.AutoAwesome),
    TopNavItem(ROUTE_CHAT, "Chat", Icons.Outlined.ChatBubbleOutline, Icons.Filled.ChatBubble),
    TopNavItem(ROUTE_VOICE, "Voice", Icons.Outlined.Mic, Icons.Filled.Mic),
    TopNavItem(ROUTE_STUDIO, "Studio", Icons.Outlined.MovieCreation, Icons.Filled.MovieCreation),
    TopNavItem(ROUTE_HUB, "Hub", Icons.Outlined.GridView, Icons.Filled.GridView),
)

class MainActivity : ComponentActivity() {
    private val wakeWordPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startAstroWakeWord()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Initialize Firebase App Check with launch intent BEFORE Compose/ViewModels/Firebase calls
        configureAppCheck(this)

        // Ask explicitly before enabling microphone-based ASTRO wake word.
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED) {
            startAstroWakeWord()
        } else {
            wakeWordPermission.launch(Manifest.permission.RECORD_AUDIO)
        }

        // STEP 2: Enable edge-to-edge display
        enableEdgeToEdge()

        setContent {
            AstraRootApp()
        }
    }

    private fun startAstroWakeWord() {
        val intent = Intent(this, AstroWakeWordService::class.java)
            .setAction(AstroWakeWordService.ACTION_START)
        try {
            ContextCompat.startForegroundService(this, intent)
        } catch (e: Exception) {
            android.util.Log.e("ASTRO", "Wake-word service could not start", e)
        }
    }
}

@Composable
private fun AstraRootApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AstraTheme(darkTheme = true) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            val context = LocalContext.current
            val vm: AstraViewModel = viewModel(
                key = uid,
                factory = AstraViewModel.factory(context),
            )
            val prefs by vm.preferences.collectAsStateWithLifecycle()

            AstraTheme(
                darkTheme = prefs.darkMode,
                accent = prefs.accent,
                animationsEnabled = prefs.animationsEnabled,
                fontScaleMultiplier = prefs.fontScaleMultiplier,
            ) {
                AstraMainScaffold(
                    viewModel = vm,
                    onSignedOut = { currentUser = Firebase.auth.currentUser },
                )
            }
        }
    }
}

@Composable
private fun AstraMainScaffold(
    viewModel: AstraViewModel,
    onSignedOut: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isTopTab = topNavItems.any { item -> currentDest?.hierarchy?.any { it.route == item.route } == true }

    AstraAmbientBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail && isTopTab) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
                    ) {
                        topNavItems.forEach { item ->
                            val selected = currentDest?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.icon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.statusBars,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useRail && isTopTab) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                topNavItems.forEach { item ->
                                    val selected = currentDest?.hierarchy?.any { it.route == item.route } == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTab(item.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.icon,
                                                contentDescription = item.label,
                                            )
                                        },
                                        label = { Text(item.label, maxLines = 1) },
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .then(
                                if (!isTopTab) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier,
                            ),
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME,
                        ) {
                            composable(ROUTE_HOME) {
                                HomeScreen(
                                    viewModel = viewModel,
                                    onOpenChat = { convId ->
                                        viewModel.selectConversation(convId)
                                        navigateTab(ROUTE_CHAT)
                                    },
                                    onOpenVoice = { navigateTab(ROUTE_VOICE) },
                                    onOpenAgent = { navController.navigate(ROUTE_AGENT) },
                                    onOpenVision = { navController.navigate(ROUTE_VISION) },
                                    onOpenVideoStudio = { navigateTab(ROUTE_STUDIO) },
                                    onOpenMemory = { navController.navigate(ROUTE_MEMORY) },
                                    onOpenLife = { navController.navigate(ROUTE_LIFE) },
                                    onOpenMedia = { navController.navigate(ROUTE_MEDIA) },
                                    onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                                    onOpenMultiAi = { navController.navigate(ROUTE_MULTI_AI) },
                                )
                            }
                            composable(ROUTE_CHAT) {
                                ChatScreen(
                                    viewModel = viewModel,
                                    onOpenVoice = { navigateTab(ROUTE_VOICE) },
                                )
                            }
                            composable(ROUTE_VOICE) {
                                VoiceScreen(viewModel = viewModel)
                            }
                            composable(ROUTE_STUDIO) {
                                VideoCreatorScreen(
                                    viewModel = viewModel,
                                    onOpenMedia = { navController.navigate(ROUTE_MEDIA) },
                                )
                            }
                            composable(ROUTE_AGENT) {
                                AgentScreen(viewModel = viewModel)
                            }
                            composable(ROUTE_HUB) {
                                HubScreen(
                                    onOpenMemory = { navController.navigate(ROUTE_MEMORY) },
                                    onOpenLife = { navController.navigate(ROUTE_LIFE) },
                                    onOpenControl = { navController.navigate(ROUTE_CONTROL) },
                                    onOpenSoul = { navController.navigate(ROUTE_SOUL) },
                                    onOpenMultiAi = { navController.navigate(ROUTE_MULTI_AI) },
                                    onOpenVision = { navController.navigate(ROUTE_VISION) },
                                    onOpenMedia = { navController.navigate(ROUTE_MEDIA) },
                                    onOpenCloud = { navController.navigate(ROUTE_CLOUD) },
                                    onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                                )
                            }
                            composable(ROUTE_VISION) {
                                VisionScreen(viewModel = viewModel)
                            }
                            composable(ROUTE_MEMORY) {
                                MemoryScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                            }
                            composable(ROUTE_LIFE) {
                                LifeAssistantScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                            }
                            composable(ROUTE_CONTROL) {
                                AndroidControlScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                            }
                            composable(ROUTE_SOUL) {
                                SoulAvatarScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenMedia = { navController.navigate(ROUTE_MEDIA) },
                                )
                            }
                            composable(ROUTE_MULTI_AI) {
                                MultiAiBrainScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                            }
                            composable(ROUTE_CLOUD) {
                                CloudAdminScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenMedia = { navController.navigate(ROUTE_MEDIA) },
                                )
                            }
                            composable(ROUTE_MEDIA) {
                                MediaGalleryScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenCloudSettings = { navController.navigate(ROUTE_CLOUD) },
                                )
                            }
                            composable(ROUTE_SETTINGS) {
                                SettingsScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onSignedOut = onSignedOut,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
