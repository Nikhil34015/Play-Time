package com.example.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.History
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.signOut
import com.example.data.PerkVaultRepository
import com.example.ui.components.CelebrationDialog
import com.example.ui.components.ProfileSettingsSheet
import com.example.ui.screens.ActivityLedgerScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BonusArcadeScreen
import com.example.ui.screens.BonusMode
import com.example.ui.screens.EarnQuestsScreen
import com.example.ui.screens.RewardsCatalogScreen
import com.example.ui.screens.SuperOfferScreen
import com.example.ui.screens.VaultHomeScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

const val ROUTE_VAULT = "vault"
const val ROUTE_BONUS = "bonus"
const val ROUTE_EARN = "earn"
const val ROUTE_REWARDS = "rewards"
const val ROUTE_ACTIVITY = "activity"
const val ROUTE_SUPER_OFFER = "super_offer"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val perkVaultTabs = listOf(
    NavTab(
        route = ROUTE_VAULT,
        labelRes = R.string.nav_vault,
        selectedIcon = Icons.Rounded.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
        testTag = "nav_tab_vault",
    ),
    NavTab(
        route = ROUTE_BONUS,
        labelRes = R.string.nav_bonus,
        selectedIcon = Icons.Rounded.Casino,
        unselectedIcon = Icons.Outlined.Casino,
        testTag = "nav_tab_bonus",
    ),
    NavTab(
        route = ROUTE_EARN,
        labelRes = R.string.nav_earn,
        selectedIcon = Icons.Rounded.Bolt,
        unselectedIcon = Icons.Outlined.Bolt,
        testTag = "nav_tab_earn",
    ),
    NavTab(
        route = ROUTE_REWARDS,
        labelRes = R.string.nav_rewards,
        selectedIcon = Icons.Rounded.CardGiftcard,
        unselectedIcon = Icons.Outlined.CardGiftcard,
        testTag = "nav_tab_rewards",
    ),
    NavTab(
        route = ROUTE_ACTIVITY,
        labelRes = R.string.nav_activity,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_tab_activity",
    ),
)

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun PerkVaultApp(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    var isAdminAuthenticated by remember { mutableStateOf(false) }
    var holdAuthForAdminSetup by remember { mutableStateOf(false) }

    when {
        isAdminAuthenticated -> {
            AdminDashboardScreen(
                currentUser = user,
                onExitAdmin = {
                    holdAuthForAdminSetup = false
                    isAdminAuthenticated = false
                },
            )
        }
        user == null || holdAuthForAdminSetup -> {
            AuthScreen(
                onAuthSuccess = {
                    // Wait if user is verifying Google Admin inside the Set Own Login dialog.
                },
                onAdminAuthenticated = {
                    holdAuthForAdminSetup = false
                    isAdminAuthenticated = true
                },
                onAdminDialogVisibilityChange = { visible ->
                    holdAuthForAdminSetup = visible
                },
            )
        }
        else -> {
            key(user.uid) {
                PerkVaultAuthenticatedShell(
                    currentUserId = user.uid,
                    defaultDisplayName = user.displayName ?: "Vault Member",
                    userEmail = user.email,
                )
            }
        }
    }
}

@Composable
private fun PerkVaultAuthenticatedShell(
    currentUserId: String,
    defaultDisplayName: String,
    userEmail: String?,
) {
    val viewModel: PerkVaultViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PerkVaultViewModel(
                    repository = PerkVaultRepository(db),
                    currentUserId = currentUserId,
                    defaultDisplayName = defaultDisplayName,
                )
            }
        },
    )

    val walletState by viewModel.walletState.collectAsStateWithLifecycle()
    val questsState by viewModel.questsState.collectAsStateWithLifecycle()
    val rewardsState by viewModel.rewardsState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val userPayoutsState by viewModel.userPayoutsState.collectAsStateWithLifecycle()
    val userSuperOffersState by viewModel.userSuperOffersState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val celebration by viewModel.celebration.collectAsStateWithLifecycle()

    // Honest foreground Play Time session duration tracker for Super Offer admin review
    val lifecycleOwner = LocalLifecycleOwner.current
    val sessionAccumulatedMs = remember(currentUserId) { mutableStateOf(0L) }
    val sessionResumeElapsedMs = remember(currentUserId) { mutableStateOf<Long?>(SystemClock.elapsedRealtime()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    if (sessionResumeElapsedMs.value == null) {
                        sessionResumeElapsedMs.value = SystemClock.elapsedRealtime()
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    val start = sessionResumeElapsedMs.value
                    if (start != null) {
                        sessionAccumulatedMs.value += (SystemClock.elapsedRealtime() - start).coerceAtLeast(0L)
                        sessionResumeElapsedMs.value = null
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val sessionOpenSecondsProvider: () -> Long = remember(currentUserId) {
        {
            val active = sessionResumeElapsedMs.value?.let { (SystemClock.elapsedRealtime() - it).coerceAtLeast(0L) } ?: 0L
            ((sessionAccumulatedMs.value + active) / 1000L).coerceIn(0L, 86_400L)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var selectedBonusMode by remember { mutableStateOf(BonusMode.SPIN) }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        perkVaultTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        perkVaultTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_VAULT,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(ROUTE_VAULT) {
                        VaultHomeScreen(
                            walletState = walletState,
                            questsState = questsState,
                            rewardsState = rewardsState,
                            userEmail = userEmail,
                            isBusy = isBusy,
                            onClaimCheckIn = viewModel::claimDailyCheckIn,
                            onCompleteQuest = viewModel::completeQuest,
                            onRedeemReward = viewModel::redeemReward,
                            onApplyReferralCode = viewModel::applyReferralCode,
                            onNavigateToSpin = {
                                selectedBonusMode = BonusMode.SPIN
                                navigateToTab(ROUTE_BONUS)
                            },
                            onNavigateToScratch = {
                                selectedBonusMode = BonusMode.SCRATCH
                                navigateToTab(ROUTE_BONUS)
                            },
                            onNavigateToSuperOffer = {
                                navController.navigate(ROUTE_SUPER_OFFER) {
                                    launchSingleTop = true
                                }
                            },
                            onNavigateToEarn = { navigateToTab(ROUTE_EARN) },
                            onNavigateToRewards = { navigateToTab(ROUTE_REWARDS) },
                            onOpenProfile = { showProfileSheet = true },
                        )
                    }
                    composable(ROUTE_SUPER_OFFER) {
                        SuperOfferScreen(
                            walletState = walletState,
                            userSuperOffersState = userSuperOffersState,
                            isBusy = isBusy,
                            sessionOpenSecondsProvider = sessionOpenSecondsProvider,
                            onBack = { navController.popBackStack() },
                            onCompleteMathsGame = viewModel::completeMathsGame,
                            onClaimGreenGem = viewModel::claimGreenGem,
                            onSubmitSuperOfferClaim = viewModel::submitSuperOfferClaim,
                            onDeleteSuperOfferClaim = viewModel::deleteUserSuperOfferClaim,
                        )
                    }
                    composable(ROUTE_BONUS) {
                        BonusArcadeScreen(
                            walletState = walletState,
                            selectedMode = selectedBonusMode,
                            onSelectMode = { selectedBonusMode = it },
                            isBusy = isBusy,
                            onClaimDailySpin = viewModel::claimDailySpin,
                            onClaimScratchCard = viewModel::claimScratchCard,
                        )
                    }
                    composable(ROUTE_EARN) {
                        EarnQuestsScreen(
                            questsState = questsState,
                            isBusy = isBusy,
                            onCompleteQuest = viewModel::completeQuest,
                            onCreateQuest = viewModel::createQuest,
                            onDeleteQuest = viewModel::deleteQuest,
                        )
                    }
                    composable(ROUTE_REWARDS) {
                        RewardsCatalogScreen(
                            walletState = walletState,
                            rewardsState = rewardsState,
                            userEmail = userEmail,
                            isBusy = isBusy,
                            onRedeemReward = viewModel::redeemReward,
                            onToggleFeatured = viewModel::toggleRewardFeatured,
                            onCreateReward = viewModel::createReward,
                            onDeleteReward = viewModel::deleteReward,
                        )
                    }
                    composable(ROUTE_ACTIVITY) {
                        ActivityLedgerScreen(
                            walletState = walletState,
                            transactionsState = transactionsState,
                            userPayoutsState = userPayoutsState,
                            onDeletePayout = viewModel::deleteUserPayout,
                        )
                    }
                }
            }
        }
    }

    val activeCelebration = celebration
    if (activeCelebration is CelebrationEvent.RewardRedeemed) {
        CelebrationDialog(
            title = activeCelebration.title,
            pointsSpent = activeCelebration.pointsSpent,
            onDismiss = viewModel::dismissCelebration,
        )
    }

    if (showProfileSheet) {
        val currentName = (walletState as? UiState.Success)?.data?.displayName ?: defaultDisplayName
        ProfileSettingsSheet(
            currentName = currentName,
            userEmail = userEmail,
            onSaveName = viewModel::updateDisplayName,
            onSignOut = {
                showProfileSheet = false
                signOut(credentialManager = credentialManager, scope = scope)
            },
            onDismiss = { showProfileSheet = false },
        )
    }
}
