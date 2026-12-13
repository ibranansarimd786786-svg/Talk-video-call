package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CallType
import com.example.data.UiState
import com.example.data.UserAccount
import com.example.data.VaaniRepository
import com.example.data.local.VaaniDatabase
import com.example.ui.call.ActiveCallScreen
import com.example.ui.call.ChatConversationSheet
import com.example.ui.call.IncomingCallOverlay
import com.example.ui.discover.DiscoverScreen
import com.example.ui.earnings.EarningsScreen
import com.example.ui.history.HistoryScreen
import com.example.ui.host.HostStudioScreen
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.RosePrimaryLight
import com.example.ui.theme.VaaniTalkTheme
import com.example.ui.theme.VelvetBackground
import com.example.ui.theme.VelvetSurface
import com.example.ui.theme.VelvetSurfaceElevated
import com.example.ui.wallet.WalletScreen
import com.example.viewmodel.MainViewModel

private enum class HomeTab(
    val route: String,
    val labelHi: String,
    val icon: ImageVector,
    val testTag: String
) {
    DISCOVER("discover", "प्रोफ़ाइल", Icons.Rounded.Explore, "nav_discover"),
    HOST("host", "होस्ट", Icons.Rounded.VideoCall, "nav_host"),
    EARNINGS("earnings", "कमाई", Icons.Rounded.CurrencyRupee, "nav_earnings"),
    HISTORY("history", "हिस्ट्री", Icons.Rounded.History, "nav_history"),
    WALLET("wallet", "वॉलेट", Icons.Rounded.AccountBalanceWallet, "nav_wallet")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VaaniTalkTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val viewModel: MainViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = VaaniDatabase.getInstance(app)
                MainViewModel(repository = VaaniRepository(db))
            }
        }
    )

    VaaniAppShell(viewModel = viewModel)
}

@Composable
private fun VaaniAppShell(viewModel: MainViewModel) {
    val context = LocalContext.current
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val callHistoryState by viewModel.callHistoryState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val withdrawalsState by viewModel.withdrawalsState.collectAsStateWithLifecycle()
    val chatMessagesByProfile by viewModel.chatMessagesByProfile.collectAsStateWithLifecycle()
    val chatTargetProfile by viewModel.chatTargetProfile.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val activeCall by viewModel.activeCall.collectAsStateWithLifecycle()
    val incomingCall by viewModel.incomingCall.collectAsStateWithLifecycle()
    val insufficientCoinsPrompt by viewModel.insufficientCoinsPrompt.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableStateOf(HomeTab.DISCOVER) }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    when (val state = accountState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VelvetBackground),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = RosePrimary)
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VelvetBackground)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
        }

        is UiState.Success -> {
            val account = state.data
            Box(modifier = Modifier.fillMaxSize()) {
                HomeDashboardScaffold(
                    account = account,
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                    snackbarHostState = snackbarHostState
                ) { contentModifier ->
                    when (selectedTab) {
                        HomeTab.DISCOVER -> DiscoverScreen(
                            profiles = profiles,
                            selectedFilter = selectedFilter,
                            coinBalance = account.coinBalance,
                            onFilterChange = viewModel::setFilter,
                            onCallClick = viewModel::startCall,
                            onMessageClick = viewModel::openProfileChat,
                            onOpenWallet = { selectedTab = HomeTab.WALLET },
                            modifier = contentModifier
                        )

                        HomeTab.HOST -> HostStudioScreen(
                            account = account,
                            isBusy = isBusy,
                            onPickPhoto = { uri, onPathReady ->
                                viewModel.copyPickedImage(context, uri, "host_avatar", onPathReady)
                            },
                            onSaveHostProfile = viewModel::saveHostProfile,
                            onToggleOnline = viewModel::toggleHostOnline,
                            onReceiveIncomingCall = viewModel::triggerIncomingCall,
                            modifier = contentModifier
                        )

                        HomeTab.EARNINGS -> EarningsScreen(
                            account = account,
                            transactionsState = transactionsState,
                            withdrawalsState = withdrawalsState,
                            isBusy = isBusy,
                            onLinkBankAccount = viewModel::linkBankAccount,
                            onRequestWithdrawal = viewModel::requestWithdrawal,
                            modifier = contentModifier
                        )

                        HomeTab.HISTORY -> HistoryScreen(
                            callHistoryState = callHistoryState,
                            onRedial = viewModel::startCall,
                            onDeleteRecord = viewModel::deleteCallRecord,
                            onExploreProfiles = { selectedTab = HomeTab.DISCOVER },
                            modifier = contentModifier
                        )

                        HomeTab.WALLET -> WalletScreen(
                            account = account,
                            transactionsState = transactionsState,
                            isBusy = isBusy,
                            onRechargePack = { pack -> viewModel.rechargeCoins(pack) },
                            onUpdateName = viewModel::updateDisplayName,
                            modifier = contentModifier
                        )
                    }
                }

                // Incoming Call Ringing Overlay
                incomingCall?.let { request ->
                    IncomingCallOverlay(
                        request = request,
                        onAccept = viewModel::acceptIncomingCall,
                        onDecline = viewModel::declineIncomingCall
                    )
                }

                // Active Video/Audio Call Overlay
                activeCall?.let { callSession ->
                    ActiveCallScreen(
                        session = callSession,
                        remainingCoins = if (callSession.incomingHostCall) {
                            account.earnedCoins
                        } else {
                            account.coinBalance
                        },
                        userCoinBalance = account.coinBalance,
                        freeMessageUsed = account.freeMessageUsed,
                        chatMessages = chatMessagesByProfile[callSession.profile.id].orEmpty(),
                        isBusy = isBusy,
                        onToggleCamera = viewModel::toggleCamera,
                        onToggleCameraLens = viewModel::toggleCameraLens,
                        onToggleSwapView = viewModel::toggleSwapVideoView,
                        onToggleMic = viewModel::toggleMic,
                        onToggleSpeaker = viewModel::toggleSpeaker,
                        onOpenChat = viewModel::openInCallChat,
                        onCloseChat = viewModel::closeInCallChat,
                        onSendChatMessage = { text ->
                            viewModel.sendChatMessage(callSession.profile, text, inCall = true)
                        },
                        onOpenRecharge = viewModel::openInCallRecharge,
                        onCloseRecharge = viewModel::closeInCallRecharge,
                        onRechargePack = viewModel::rechargeDuringCall,
                        onEndCall = viewModel::endCall
                    )
                }

                // Profile Direct Chat Sheet (when opened from Discover tab)
                chatTargetProfile?.let { target ->
                    ChatConversationSheet(
                        profile = target,
                        messages = chatMessagesByProfile[target.id].orEmpty(),
                        isInCall = false,
                        coinBalance = account.coinBalance,
                        freeMessageUsed = account.freeMessageUsed,
                        isBusy = isBusy,
                        onSendMessage = { text ->
                            viewModel.sendChatMessage(target, text, inCall = false)
                        },
                        onRechargeStarterPack = {
                            viewModel.rechargeCoins(VaaniRepository.videoStarterPack)
                        },
                        onDismiss = viewModel::closeProfileChat,
                        onStartVideoCall = {
                            viewModel.closeProfileChat()
                            viewModel.startCall(target, CallType.VIDEO)
                        },
                        onStartAudioCall = {
                            viewModel.closeProfileChat()
                            viewModel.startCall(target, CallType.AUDIO)
                        }
                    )
                }
            }
        }
    }

    // Strict "No Free Video/Audio Call" Insufficient Coins Dialog (₹120 = 100 coins = 5 min video)
    insufficientCoinsPrompt?.let { prompt ->
        val isVideoPrompt = prompt.callType == CallType.VIDEO
        AlertDialog(
            onDismissRequest = viewModel::dismissInsufficientCoinsPrompt,
            containerColor = VelvetSurfaceElevated,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = null,
                    tint = GoldCoin,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = if (isVideoPrompt) "₹120 (100 कॉइन) रिचार्ज आवश्यक" else "कॉइन बैलेंस कम है",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isVideoPrompt) {
                            "₹120 = 100 कॉइन से शुरुआती 5 मिनट की वीडियो कॉल कनेक्ट होती है।"
                        } else {
                            "कोई फ्री ऑडियो या वीडियो कॉल उपलब्ध नहीं है।"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = GoldCoin
                    )
                    Text(
                        text = "${prompt.profileName} से ${prompt.callType.labelHi} शुरू करने के लिए कम से कम ${prompt.requiredCoins} कॉइन चाहिए। आपके पास अभी ${prompt.currentCoins} कॉइन हैं।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.dismissInsufficientCoinsPrompt()
                            viewModel.rechargeCoins(VaaniRepository.videoStarterPack)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_starter_recharge_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldCoin,
                            contentColor = Color(0xFF1F1400)
                        )
                    ) {
                        Text("₹120 • 100 कॉइन अभी रिचार्ज करें")
                    }
                    TextButton(
                        onClick = {
                            viewModel.dismissInsufficientCoinsPrompt()
                            selectedTab = HomeTab.WALLET
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_recharge_now_button")
                    ) {
                        Text("अन्य रिचार्ज पैक देखें", color = RosePrimaryLight)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissInsufficientCoinsPrompt) {
                    Text("बंद करें")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeDashboardScaffold(
    account: UserAccount,
    selectedTab: HomeTab,
    onSelectTab: (HomeTab) -> Unit,
    snackbarHostState: SnackbarHostState,
    content: @Composable (Modifier) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = VelvetBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = VelvetSurface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_art),
                                contentDescription = "VaaniTalk",
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "VaaniTalk",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    if (account.hostAccountActive && account.hostOnline) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(EmeraldOnline)
                                        )
                                    }
                                }
                                Text(
                                    text = account.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RosePrimaryLight
                                )
                            }
                        }
                    },
                    actions = {
                        // Earnings Coin Pill (if host active)
                        if (account.hostAccountActive) {
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onSelectTab(HomeTab.EARNINGS) }
                                    .testTag("topbar_earnings_pill"),
                                shape = CircleShape,
                                color = EmeraldOnline.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, EmeraldOnline.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CurrencyRupee,
                                        contentDescription = "कमाई बैलेंस",
                                        tint = EmeraldOnline,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "${account.earnedCoins}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF86EFAC)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }

                        // Caller Coin Balance Pill
                        Surface(
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .clip(CircleShape)
                                .clickable { onSelectTab(HomeTab.WALLET) }
                                .testTag("topbar_coin_pill"),
                            shape = CircleShape,
                            color = GoldCoin.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MonetizationOn,
                                    contentDescription = "कॉइन बैलेंस",
                                    tint = GoldCoin,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${account.coinBalance}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldCoin
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = VelvetSurface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        HomeTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { onSelectTab(tab) },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.labelHi
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.labelHi,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = RosePrimaryLight,
                                    selectedTextColor = RosePrimaryLight,
                                    indicatorColor = RosePrimary.copy(alpha = 0.2f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            if (useNavRail) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = VelvetSurface
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HomeTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = selectedTab == tab,
                                onClick = { onSelectTab(tab) },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.labelHi
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.labelHi,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = RosePrimaryLight,
                                    selectedTextColor = RosePrimaryLight,
                                    indicatorColor = RosePrimary.copy(alpha = 0.2f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                    content(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                content(Modifier.fillMaxSize().padding(innerPadding))
            }
        }
    }
}
