package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.AppstolicRepository
import com.example.ui.components.ApostolicAnimatedLogo
import com.example.ui.screens.BarterDreamsScreen
import com.example.ui.screens.CommunitiesScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.ReticulumZapScreen
import com.example.ui.screens.WorshipMapScreen
import com.example.ui.theme.AppstolicTheme
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldRoyal
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLiturgical
import com.example.ui.theme.IvoryBackground
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WineRed
import com.example.ui.viewmodel.AppstolicViewModel
import com.example.ui.viewmodel.MainTab
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppstolicTheme {
                AppstolicRoot()
            }
        }
    }
}

@Composable
fun AppstolicRoot(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedAppstolicShell(
                currentUserId = user.uid,
                displayName = user.displayName ?: "Irmão APP'stolic",
                onSignedOut = { currentUser = null },
            )
        }
    }
}

@Composable
fun AuthenticatedAppstolicShell(
    currentUserId: String,
    displayName: String,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: AppstolicViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AppstolicViewModel(
                    repository = AppstolicRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                )
            }
        },
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showZkpDialog by remember { mutableStateOf(false) }

    val snackMsg = (uiState as? UiState.Success)?.data?.local?.snackMessage
    LaunchedEffect(snackMsg) {
        if (snackMsg != null) {
            snackbarHostState.showSnackbar(snackMsg)
            viewModel.clearSnackMessage()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = IvoryBackground,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                AppstolicTopHeader(
                    score = (uiState as? UiState.Success)?.data?.account?.testimonyScore?.toInt() ?: 68,
                    onClickScore = { showZkpDialog = true },
                    onSignOut = {
                        signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
                    },
                )
            },
            bottomBar = {
                if (!useRail) {
                    val activeTab = (uiState as? UiState.Success)?.data?.local?.selectedTab ?: MainTab.FEED
                    AppstolicBottomBar(
                        selectedTab = activeTab,
                        onSelectTab = viewModel::selectTab,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    val activeTab = (uiState as? UiState.Success)?.data?.local?.selectedTab ?: MainTab.FEED
                    AppstolicNavRail(
                        selectedTab = activeTab,
                        onSelectTab = viewModel::selectTab,
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (val state = uiState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = EmeraldRoyal)
                            }
                        }
                        is UiState.Error -> {
                            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                Text("Erro ao carregar APP'stolic: ${state.message}", color = WineRed)
                            }
                        }
                        is UiState.Success -> {
                            val data = state.data
                            BackHandler(enabled = data.local.selectedTab != MainTab.FEED) {
                                viewModel.selectTab(MainTab.FEED)
                            }
                            when (data.local.selectedTab) {
                                MainTab.FEED -> FeedScreen(
                                    data = data,
                                    showZkpDialog = showZkpDialog,
                                    onDismissZkpDialog = { showZkpDialog = false },
                                    onOpenZkpDialog = { showZkpDialog = true },
                                    onCreatePost = viewModel::createPost,
                                    onToggleAmen = viewModel::toggleAmen,
                                    onTogglePraying = viewModel::togglePraying,
                                    onSelectPostingIdentity = viewModel::setActivePostingIdentity,
                                    onRunZkpScan = viewModel::runEncryptedZkpScan,
                                    onSimulateSlip = viewModel::simulateDiscreteSlip,
                                )
                                MainTab.COMMUNITIES -> CommunitiesScreen(
                                    data = data,
                                    onCreateEntity = viewModel::createCommunityEntity,
                                    onToggleJoin = viewModel::toggleEntityJoin,
                                )
                                MainTab.BARTER -> BarterDreamsScreen(
                                    data = data,
                                    onSwapUusdToCrp = viewModel::swapUusdToCrp,
                                    onCreateBarterItem = viewModel::createBarterItem,
                                    onSubmitBarterProposal = viewModel::submitBarterProposal,
                                    onCreateDream = viewModel::createDream,
                                    onSupportDream = viewModel::supportDream,
                                )
                                MainTab.MAP -> WorshipMapScreen(
                                    data = data,
                                    onLocationUpdated = viewModel::updateUserLocation,
                                    onCreateCaravan = viewModel::createCaravan,
                                    onToggleCaravanJoin = viewModel::toggleCaravanJoin,
                                    onOpenCaravanZap = viewModel::openCaravanInZap,
                                )
                                MainTab.ZAP -> ReticulumZapScreen(
                                    data = data,
                                    onSelectPeer = viewModel::openZapPeer,
                                    onSendMessage = viewModel::sendRnsMessage,
                                    onBroadcastAnnounce = viewModel::broadcastRnsAnnounce,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppstolicTopHeader(
    score: Int,
    onClickScore: () -> Unit,
    onSignOut: () -> Unit,
) {
    Surface(
        color = EmeraldDeep,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ApostolicAnimatedLogo(
                    fontSize = 22.sp,
                    crownSize = 24.dp,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        onClick = onClickScore,
                        color = WineRed,
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier
                            .border(1.dp, GoldLiturgical, RoundedCornerShape(99.dp))
                            .testTag("header_zkp_score_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = "Score ZKP", tint = GoldBright, modifier = Modifier.size(14.dp))
                            Text(
                                text = "$score",
                                color = GoldBright,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                            )
                        }
                    }

                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sair",
                            tint = PureWhite,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GoldLiturgical)
                    .padding(vertical = 1.dp),
            )
        }
    }
}

@Composable
private fun AppstolicBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
) {
    NavigationBar(
        containerColor = PureWhite,
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .border(1.dp, GoldLiturgical.copy(alpha = 0.35f)),
    ) {
        MainTab.entries.forEach { tab ->
            val icon = tabIcon(tab)
            NavigationBarItem(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                icon = { Icon(icon, contentDescription = tab.label) },
                label = { Text(tab.label, fontSize = 10.sp, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = GoldBright,
                    selectedTextColor = EmeraldDeep,
                    indicatorColor = EmeraldRoyal,
                    unselectedIconColor = WineRed,
                    unselectedTextColor = WineRed,
                ),
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun AppstolicNavRail(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
) {
    NavigationRail(containerColor = PureWhite) {
        MainTab.entries.forEach { tab ->
            NavigationRailItem(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                icon = { Icon(tabIcon(tab), contentDescription = tab.label) },
                label = { Text(tab.label, fontSize = 11.sp) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = GoldBright,
                    selectedTextColor = EmeraldDeep,
                    indicatorColor = EmeraldRoyal,
                    unselectedIconColor = WineRed,
                    unselectedTextColor = WineRed,
                ),
            )
        }
    }
}

private fun tabIcon(tab: MainTab) = when (tab) {
    MainTab.FEED -> Icons.Default.Home
    MainTab.COMMUNITIES -> Icons.Default.Groups
    MainTab.BARTER -> Icons.Default.Balance
    MainTab.MAP -> Icons.Default.Map
    MainTab.ZAP -> Icons.AutoMirrored.Filled.Chat
}
