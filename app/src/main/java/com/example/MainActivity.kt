package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.MultiplayerRepository
import com.example.data.PlayerRepository
import com.example.data.UiState
import com.example.data.signOutSafely
import com.example.game.core.GameType
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChkobaTableScreen
import com.example.ui.screens.GameSetupSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MultiplayerScreen
import com.example.ui.screens.OnlineRoomScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RamiTableScreen
import com.example.ui.screens.RondaTableScreen
import com.example.ui.theme.CartaMarocTheme
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldNight
import com.example.ui.theme.EmeraldSalon
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MoroccanGold
import com.example.ui.theme.MoroccanGoldLight
import com.example.ui.theme.MutedSage
import com.example.ui.viewmodel.CartaMainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CartaMarocTheme {
                CartaRootApp()
            }
        }
    }
}

private enum class HubTab(
    val route: String,
    val labelAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "الطاولات", Icons.Rounded.Home, Icons.Outlined.Home),
    ONLINE("online", "أونلاين", Icons.Rounded.Groups, Icons.Outlined.Groups),
    LEADERBOARD("leaderboard", "التصنيف", Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents),
    PROFILE("profile", "حسابي", Icons.Rounded.Person, Icons.Outlined.Person)
}

private sealed interface ActiveDestination {
    data object Hub : ActiveDestination
    data class PlayAiTable(val gameType: GameType) : ActiveDestination
    data class OnlineRoom(val roomCode: String) : ActiveDestination
}

@Composable
private fun CartaRootApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedCartaShell(currentUserId = user.uid)
        }
    }
}

@Composable
private fun AuthenticatedCartaShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CartaMainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CartaMainViewModel(
                    playerRepo = PlayerRepository(db),
                    multiplayerRepo = MultiplayerRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val matchHistoryState by viewModel.matchHistoryState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val publicRoomsState by viewModel.publicRoomsState.collectAsStateWithLifecycle()
    val myRoomsState by viewModel.myRoomsState.collectAsStateWithLifecycle()
    val invitationsState by viewModel.invitationsState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()

    val rondaRules by viewModel.rondaRules.collectAsStateWithLifecycle()
    val chkobaRules by viewModel.chkobaRules.collectAsStateWithLifecycle()
    val ramiRules by viewModel.ramiRules.collectAsStateWithLifecycle()
    val difficulty by viewModel.selectedDifficulty.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(HubTab.HOME) }
    var activeDestination by remember { mutableStateOf<ActiveDestination>(ActiveDestination.Hub) }
    var setupSheetGame by remember { mutableStateOf<GameType?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val pendingInvitesCount = ((invitationsState as? UiState.Success)?.data ?: emptyList())
        .count { it.status == "PENDING" }

    when (val dest = activeDestination) {
        is ActiveDestination.PlayAiTable -> {
            val myName = viewModel.currentDisplayName()
            val oppName = "الذكي (${difficulty.labelAr})"
            when (dest.gameType) {
                GameType.RONDA -> RondaTableScreen(
                    playerName = myName,
                    opponentName = oppName,
                    difficulty = difficulty,
                    rules = rondaRules,
                    onMatchFinished = { p, o, r -> viewModel.recordAiMatch(GameType.RONDA, difficulty, p, o, r) },
                    onExit = { activeDestination = ActiveDestination.Hub }
                )
                GameType.CHKOBA -> ChkobaTableScreen(
                    playerName = myName,
                    opponentName = oppName,
                    difficulty = difficulty,
                    rules = chkobaRules,
                    onMatchFinished = { p, o, r -> viewModel.recordAiMatch(GameType.CHKOBA, difficulty, p, o, r) },
                    onExit = { activeDestination = ActiveDestination.Hub }
                )
                GameType.RAMI -> RamiTableScreen(
                    playerName = myName,
                    opponentName = oppName,
                    difficulty = difficulty,
                    rules = ramiRules,
                    onMatchFinished = { p, o, r -> viewModel.recordAiMatch(GameType.RAMI, difficulty, p, o, r) },
                    onExit = { activeDestination = ActiveDestination.Hub }
                )
            }
        }
        is ActiveDestination.OnlineRoom -> {
            OnlineRoomScreen(
                roomCode = dest.roomCode,
                viewModel = viewModel,
                onExit = { activeDestination = ActiveDestination.Hub }
            )
        }
        ActiveDestination.Hub -> {
            BoxWithConstraints(modifier = Modifier.fillMaxSize().background(EmeraldDeep)) {
                val useRail = maxWidth >= 700.dp

                Scaffold(
                    containerColor = EmeraldDeep,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = EmeraldNight,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                HubTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        modifier = Modifier.testTag("nav_${tab.route}"),
                                        icon = {
                                            if (tab == HubTab.ONLINE && pendingInvitesCount > 0) {
                                                BadgedBox(badge = { Badge { Text("$pendingInvitesCount") } }) {
                                                    Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, tab.labelAr)
                                                }
                                            } else {
                                                Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, tab.labelAr)
                                            }
                                        },
                                        label = { Text(tab.labelAr, style = MaterialTheme.typography.labelSmall) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = EmeraldDeep,
                                            selectedTextColor = MoroccanGoldLight,
                                            indicatorColor = MoroccanGold,
                                            unselectedIconColor = MutedSage,
                                            unselectedTextColor = MutedSage
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = EmeraldNight,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                HubTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, tab.labelAr)
                                        },
                                        label = { Text(tab.labelAr) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = EmeraldDeep,
                                            selectedTextColor = MoroccanGoldLight,
                                            indicatorColor = MoroccanGold,
                                            unselectedIconColor = MutedSage,
                                            unselectedTextColor = MutedSage
                                        )
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when (currentTab) {
                                HubTab.HOME -> HomeScreen(
                                    profileState = profileState,
                                    pendingInvitesCount = pendingInvitesCount,
                                    onQuickPlayAi = { gameType -> activeDestination = ActiveDestination.PlayAiTable(gameType) },
                                    onOpenRulesSetup = { gameType -> setupSheetGame = gameType },
                                    onOpenMultiplayer = { currentTab = HubTab.ONLINE },
                                    onOpenLeaderboard = { currentTab = HubTab.LEADERBOARD }
                                )
                                HubTab.ONLINE -> MultiplayerScreen(
                                    currentUserId = currentUserId,
                                    publicRoomsState = publicRoomsState,
                                    myRoomsState = myRoomsState,
                                    invitationsState = invitationsState,
                                    busy = busy,
                                    onCreateRoom = { gameType, isPrivate ->
                                        viewModel.createRoom(gameType, isPrivate) { code ->
                                            activeDestination = ActiveDestination.OnlineRoom(code)
                                        }
                                    },
                                    onJoinByCode = { code ->
                                        viewModel.joinRoomByCode(code) { joinedCode ->
                                            activeDestination = ActiveDestination.OnlineRoom(joinedCode)
                                        }
                                    },
                                    onOpenRoom = { code -> activeDestination = ActiveDestination.OnlineRoom(code) },
                                    onRespondInvitation = { invite, accept ->
                                        viewModel.respondInvitation(invite, accept) { joinedCode ->
                                            activeDestination = ActiveDestination.OnlineRoom(joinedCode)
                                        }
                                    }
                                )
                                HubTab.LEADERBOARD -> LeaderboardScreen(
                                    currentUserId = currentUserId,
                                    leaderboardState = leaderboardState,
                                    busy = busy,
                                    onChallengePlayer = { entry, gameType ->
                                        viewModel.challengePlayer(
                                            recipientId = entry.userId,
                                            recipientName = entry.displayName,
                                            gameType = gameType
                                        ) { code ->
                                            activeDestination = ActiveDestination.OnlineRoom(code)
                                        }
                                    }
                                )
                                HubTab.PROFILE -> ProfileScreen(
                                    profileState = profileState,
                                    matchHistoryState = matchHistoryState,
                                    busy = busy,
                                    onSaveProfile = { name, city -> viewModel.updateProfile(name, city) },
                                    onSignOut = { signOutSafely(credentialManager, scope) }
                                )
                            }
                        }
                    }
                }
            }

            setupSheetGame?.let { gameType ->
                GameSetupSheet(
                    gameType = gameType,
                    difficulty = difficulty,
                    rondaRules = rondaRules,
                    chkobaRules = chkobaRules,
                    ramiRules = ramiRules,
                    onDifficultyChange = { viewModel.selectedDifficulty.value = it },
                    onRondaRulesChange = { viewModel.rondaRules.value = it },
                    onChkobaRulesChange = { viewModel.chkobaRules.value = it },
                    onRamiRulesChange = { viewModel.ramiRules.value = it },
                    onPlayAi = {
                        setupSheetGame = null
                        activeDestination = ActiveDestination.PlayAiTable(gameType)
                    },
                    onCreateOnlineRoom = { isPrivate ->
                        setupSheetGame = null
                        viewModel.createRoom(gameType, isPrivate) { code ->
                            activeDestination = ActiveDestination.OnlineRoom(code)
                        }
                    },
                    onDismiss = { setupSheetGame = null }
                )
            }
        }
    }
}
