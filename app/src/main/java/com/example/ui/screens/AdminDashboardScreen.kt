package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.auth.GoogleSignInButton
import com.example.data.AppSettings
import com.example.data.PayoutMethod
import com.example.data.PayoutRecord
import com.example.data.PayoutStatus
import com.example.data.PerkVaultRepository
import com.example.data.WalletProfile
import com.example.ui.UiState
import com.example.ui.components.RewardIconBadge
import com.example.ui.components.formatPoints
import com.example.ui.theme.AdminBorderGlow
import com.example.ui.theme.AdminCarbonSurface
import com.example.ui.theme.AdminCrimson
import com.example.ui.theme.AdminCrimsonContainer
import com.example.ui.theme.AdminCyberGold
import com.example.ui.theme.AdminElectricCyan
import com.example.ui.theme.AdminElevatedSurface
import com.example.ui.theme.AdminEmeraldContainer
import com.example.ui.theme.AdminGoldContainer
import com.example.ui.theme.AdminNeonEmerald
import com.example.ui.theme.AdminObsidianBg
import com.example.ui.theme.AdminSteelSurface
import com.example.ui.theme.AdminTextPrimary
import com.example.ui.theme.AdminTextSecondary
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

private val AdminDarkColorScheme = darkColorScheme(
    primary = AdminNeonEmerald,
    onPrimary = AdminObsidianBg,
    primaryContainer = AdminEmeraldContainer,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = AdminCyberGold,
    onSecondary = AdminObsidianBg,
    secondaryContainer = AdminGoldContainer,
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = AdminElectricCyan,
    onTertiary = AdminObsidianBg,
    error = AdminCrimson,
    onError = Color.White,
    errorContainer = AdminCrimsonContainer,
    onErrorContainer = Color(0xFFFECDD3),
    background = AdminObsidianBg,
    onBackground = AdminTextPrimary,
    surface = AdminCarbonSurface,
    onSurface = AdminTextPrimary,
    surfaceVariant = AdminSteelSurface,
    onSurfaceVariant = AdminTextSecondary,
    outline = AdminBorderGlow,
    outlineVariant = AdminBorderGlow,
    surfaceContainerLowest = AdminObsidianBg,
    surfaceContainerLow = AdminCarbonSurface,
    surfaceContainer = AdminSteelSurface,
    surfaceContainerHigh = AdminElevatedSurface,
    surfaceContainerHighest = AdminBorderGlow,
)

private enum class AdminTab {
    PAYOUTS,
    SUPER_OFFERS,
    COMPOSE,
    USERS,
    CONTROLS,
    PROFILE,
}

private enum class PayoutFilter(val label: String) {
    ALL("All Pending"),
    UPI("UPI"),
    PLAY_CARD("Google Play"),
    AMAZON("Amazon"),
    CLEARED("History"),
}

@Composable
fun AdminDashboardScreen(
    currentUser: FirebaseUser?,
    onExitAdmin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onExitAdmin() }

    MaterialTheme(
        colorScheme = AdminDarkColorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
    ) {
        AdminDashboardContent(
            currentUser = currentUser,
            onExitAdmin = onExitAdmin,
            modifier = modifier,
        )
    }
}

@Composable
private fun AdminDashboardContent(
    currentUser: FirebaseUser?,
    onExitAdmin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember(context) {
        val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
        PerkVaultRepository(db)
    }

    var selectedTab by remember { mutableStateOf(AdminTab.PAYOUTS) }
    var checkInBaseText by remember { mutableStateOf("25") }
    var spinLimitText by remember { mutableStateOf("20") }
    var scratchLimitText by remember { mutableStateOf("20") }
    var maxPayoutText by remember { mutableStateOf("250") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var cloudSettingsLoaded by remember { mutableStateOf<AppSettings?>(null) }
    var codeCopiedNotice by remember { mutableStateOf(false) }

    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null) {
            repository.getAppSettings()
                .onSuccess { settings ->
                    if (settings != null) {
                        cloudSettingsLoaded = settings
                        checkInBaseText = settings.dailyCheckInBase.toString()
                        spinLimitText = settings.dailySpinLimit.toString()
                        scratchLimitText = settings.dailyScratchLimit.toString()
                        maxPayoutText = settings.maxPayoutRupees.toString()
                    }
                }
        }
    }

    val parsedCheckInBase = checkInBaseText.toLongOrNull()?.takeIf { it in 5L..500L }
    val parsedSpinLimit = spinLimitText.toLongOrNull()?.takeIf { it in 1L..20L }
    val parsedScratchLimit = scratchLimitText.toLongOrNull()?.takeIf { it in 1L..20L }
    val parsedMaxPayout = maxPayoutText.toLongOrNull()?.takeIf { it in 10L..AppSettings.MAX_PAYOUT_RUPEES }
    val canSaveCloud = currentUser != null &&
        parsedCheckInBase != null &&
        parsedSpinLimit != null &&
        parsedScratchLimit != null &&
        parsedMaxPayout != null &&
        !isSaving

    val appCode = stringResource(R.string.admin_app_code)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(AdminObsidianBg, Color(0xFF0A1116), AdminObsidianBg)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                // Katarnak Dark Cyber Command Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF0F1F24),
                                    Color(0xFF15222E),
                                    Color(0xFF1A1B27),
                                )
                            )
                        )
                        .padding(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = AdminEmeraldContainer,
                                border = BorderStroke(1.5.dp, AdminNeonEmerald),
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = AdminNeonEmerald,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "COMMAND CENTER",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = AdminCyberGold,
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = if (currentUser != null) AdminEmeraldContainer else AdminGoldContainer,
                                    ) {
                                        Text(
                                            text = if (currentUser != null) "LIVE" else "OFFLINE",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = if (currentUser != null) AdminNeonEmerald else AdminCyberGold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "Play Time Admin",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AdminTextPrimary,
                                )
                                Text(
                                    text = "Payouts • Accounts • Controls",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AdminTextSecondary,
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onExitAdmin,
                            border = BorderStroke(1.dp, AdminCrimson.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCrimson),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("admin_exit_button"),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.admin_exit))
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val chipColors = FilterChipDefaults.filterChipColors(
                        containerColor = AdminCarbonSurface,
                        labelColor = AdminTextSecondary,
                        iconColor = AdminTextSecondary,
                        selectedContainerColor = AdminEmeraldContainer,
                        selectedLabelColor = AdminNeonEmerald,
                        selectedLeadingIconColor = AdminNeonEmerald,
                    )
                    FilterChip(
                        selected = selectedTab == AdminTab.PAYOUTS,
                        onClick = { selectedTab = AdminTab.PAYOUTS },
                        colors = chipColors,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        label = { Text("Payouts") },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_tab_payouts"),
                    )
                    FilterChip(
                        selected = selectedTab == AdminTab.SUPER_OFFERS,
                        onClick = { selectedTab = AdminTab.SUPER_OFFERS },
                        colors = chipColors,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Diamond,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        label = { Text("Super Offers") },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_tab_super_offers"),
                    )
                    FilterChip(
                        selected = selectedTab == AdminTab.COMPOSE,
                        onClick = { selectedTab = AdminTab.COMPOSE },
                        colors = chipColors,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Gavel,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        label = { Text("Compose") },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_tab_compose"),
                    )
                    FilterChip(
                        selected = selectedTab == AdminTab.USERS,
                        onClick = { selectedTab = AdminTab.USERS },
                        colors = chipColors,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        label = { Text("Users") },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_tab_users"),
                    )
                    FilterChip(
                        selected = selectedTab == AdminTab.CONTROLS,
                        onClick = { selectedTab = AdminTab.CONTROLS },
                        colors = chipColors,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        label = { Text("Controls") },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_tab_controls"),
                    )
                    FilterChip(
                        selected = selectedTab == AdminTab.PROFILE,
                        onClick = {
                            selectedTab = AdminTab.PROFILE
                            codeCopiedNotice = false
                        },
                        colors = chipColors,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        label = { Text("Profile") },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_tab_profile"),
                    )
                }
            }

            when (selectedTab) {
                AdminTab.PAYOUTS -> {
                    item {
                        AdminPayoutHistorySection(
                            currentUser = currentUser,
                            repository = repository,
                            onAuthConnected = {
                                errorMessage = null
                                statusMessage = "Google account connected."
                            },
                            onAuthError = { msg ->
                                errorMessage = msg
                            },
                        )
                    }
                }
                AdminTab.SUPER_OFFERS -> {
                    item {
                        AdminSuperOffersSection(
                            currentUser = currentUser,
                            repository = repository,
                            onAuthConnected = {
                                errorMessage = null
                                statusMessage = "Google account connected."
                            },
                            onAuthError = { msg ->
                                errorMessage = msg
                            },
                        )
                    }
                }
                AdminTab.COMPOSE -> {
                    item {
                        AdminComposeSection(
                            currentUser = currentUser,
                            repository = repository,
                            onAuthConnected = {
                                errorMessage = null
                                statusMessage = "Google account connected."
                            },
                            onAuthError = { msg ->
                                errorMessage = msg
                            },
                        )
                    }
                }
                AdminTab.USERS -> {
                    item {
                        AdminUsersControlSection(
                            currentUser = currentUser,
                            repository = repository,
                            onAuthConnected = {
                                errorMessage = null
                                statusMessage = "Google account connected."
                            },
                            onAuthError = { msg ->
                                errorMessage = msg
                            },
                        )
                    }
                }
                AdminTab.PROFILE -> {
                    item {
                        AdminProfileSection(
                            appCode = appCode,
                            currentUser = currentUser,
                            codeCopiedNotice = codeCopiedNotice,
                            onCopyCode = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Play Time App Code", appCode))
                                codeCopiedNotice = true
                            },
                        )
                    }
                }
                AdminTab.CONTROLS -> {
                    item {
                        AdminCloudSyncBanner(
                            currentUser = currentUser,
                            cloudSettingsLoaded = cloudSettingsLoaded,
                            onAuthConnected = {
                                errorMessage = null
                                statusMessage = "Google account connected."
                            },
                            onAuthError = { msg ->
                                errorMessage = msg
                            },
                        )
                    }

                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = AdminCarbonSurface,
                            border = BorderStroke(1.dp, AdminBorderGlow),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = null,
                                        tint = AdminNeonEmerald,
                                    )
                                    Text(
                                        text = "Global Reward Parameters",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = AdminTextPrimary,
                                    )
                                }

                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = AdminGoldContainer,
                                    border = BorderStroke(1.dp, AdminCyberGold.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "1,200 Coins = ₹10 • Max Payout ₹250 • Referral Bonus = +300 Coins on 1st withdrawal",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AdminCyberGold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    )
                                }

                                val fieldColors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = AdminNeonEmerald,
                                    unfocusedBorderColor = AdminBorderGlow,
                                    focusedTextColor = AdminTextPrimary,
                                    unfocusedTextColor = AdminTextPrimary,
                                    focusedLabelColor = AdminNeonEmerald,
                                    unfocusedLabelColor = AdminTextSecondary,
                                )

                                OutlinedTextField(
                                    value = checkInBaseText,
                                    onValueChange = { input ->
                                        if (input.all { it.isDigit() } && input.length <= 3) {
                                            checkInBaseText = input
                                        }
                                    },
                                    label = { Text("Daily Check-In Base Coins (5 – 500)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_checkin_base_input"),
                                )

                                OutlinedTextField(
                                    value = spinLimitText,
                                    onValueChange = { input ->
                                        if (input.all { it.isDigit() } && input.length <= 2) {
                                            spinLimitText = input
                                        }
                                    },
                                    label = { Text("Daily Spin Wheel Cap (1 – 20)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_spin_limit_input"),
                                )

                                OutlinedTextField(
                                    value = scratchLimitText,
                                    onValueChange = { input ->
                                        if (input.all { it.isDigit() } && input.length <= 2) {
                                            scratchLimitText = input
                                        }
                                    },
                                    label = { Text("Daily Scratch Card Cap (1 – 20)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_scratch_limit_input"),
                                )

                                OutlinedTextField(
                                    value = maxPayoutText,
                                    onValueChange = { input ->
                                        if (input.all { it.isDigit() } && input.length <= 3) {
                                            maxPayoutText = input
                                        }
                                    },
                                    label = { Text("Max Payout Cap in ₹ (10 – 250)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_max_payout_input"),
                                )

                                AnimatedVisibility(visible = statusMessage != null) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = AdminEmeraldContainer,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = AdminNeonEmerald,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = statusMessage.orEmpty(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFA7F3D0),
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = errorMessage != null) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = AdminCrimsonContainer,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = errorMessage.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFFECDD3),
                                            modifier = Modifier.padding(12.dp),
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        val base = parsedCheckInBase ?: return@Button
                                        val spins = parsedSpinLimit ?: return@Button
                                        val cap = parsedScratchLimit ?: return@Button
                                        val maxPayout = parsedMaxPayout ?: return@Button
                                        isSaving = true
                                        errorMessage = null
                                        statusMessage = null
                                        scope.launch {
                                            repository.saveAppSettings(base, cap, spins, maxPayout)
                                                .onSuccess {
                                                    cloudSettingsLoaded = AppSettings(
                                                        dailyCheckInBase = base,
                                                        dailyScratchLimit = cap,
                                                        dailySpinLimit = spins,
                                                        maxPayoutRupees = maxPayout,
                                                        updatedBy = currentUser?.uid.orEmpty(),
                                                    )
                                                    statusMessage = "Cloud settings saved successfully."
                                                }
                                                .onFailure { err ->
                                                    errorMessage = err.localizedMessage
                                                        ?: "Only verified admin Google accounts can write global cloud settings."
                                                }
                                            isSaving = false
                                        }
                                    },
                                    enabled = canSaveCloud,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("admin_save_settings_button"),
                                    shape = MaterialTheme.shapes.medium,
                                ) {
                                    if (isSaving) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = AdminObsidianBg,
                                            strokeWidth = 2.dp,
                                        )
                                    } else {
                                        Text(
                                            text = if (currentUser != null) {
                                                "Save Cloud Admin Settings"
                                            } else {
                                                "Connect Google Account Above to Save"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCloudSyncBanner(
    currentUser: FirebaseUser?,
    cloudSettingsLoaded: AppSettings?,
    onAuthConnected: () -> Unit,
    onAuthError: (String) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = AdminCarbonSurface,
        border = BorderStroke(1.dp, AdminBorderGlow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudDone,
                    contentDescription = null,
                    tint = if (currentUser != null) AdminNeonEmerald else AdminCyberGold,
                )
                Text(
                    text = if (currentUser != null) {
                        "Connected: ${currentUser.email ?: currentUser.uid}"
                    } else {
                        "Cloud Sync Not Connected"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = AdminTextPrimary,
                )
            }

            if (currentUser == null) {
                Text(
                    text = "Sign in with your verified Google Admin account to manage users, payouts, and cloud limits.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminTextSecondary,
                )
                GoogleSignInButton(
                    onAuthSuccess = onAuthConnected,
                    onAuthError = onAuthError,
                )
            } else {
                Text(
                    text = if (cloudSettingsLoaded != null) {
                        "Base: ${cloudSettingsLoaded.dailyCheckInBase} Coins • Spins: ${cloudSettingsLoaded.dailySpinLimit}/day • Scratch: ${cloudSettingsLoaded.dailyScratchLimit}/day • Max Payout: ₹${cloudSettingsLoaded.maxPayoutRupees}"
                    } else {
                        "Ready to sync global Play Time rules & user controls."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminTextSecondary,
                )
            }
        }
    }
}

@Composable
private fun AdminUsersControlSection(
    currentUser: FirebaseUser?,
    repository: PerkVaultRepository,
    onAuthConnected: () -> Unit,
    onAuthError: (String) -> Unit,
) {
    if (currentUser == null) {
        AdminAuthRequiredCard(
            title = "User Account Control",
            subtitle = "Connect your verified Google Admin account to inspect accounts, adjust coins, reset daily limits, or freeze/activate users.",
            icon = Icons.Rounded.Group,
            onAuthConnected = onAuthConnected,
            onAuthError = onAuthError,
        )
        return
    }

    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var actionBusyUid by remember { mutableStateOf<String?>(null) }
    var noticeMsg by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var coinAdjustTarget by remember { mutableStateOf<WalletProfile?>(null) }
    var banTarget by remember { mutableStateOf<WalletProfile?>(null) }
    var deleteUserTarget by remember { mutableStateOf<WalletProfile?>(null) }

    val usersState by remember(currentUser.uid) {
        repository.observeAllUsers()
            .map<List<WalletProfile>, UiState<List<WalletProfile>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(
                    UiState.Error(
                        error.localizedMessage
                            ?: "Only verified admin Google accounts can manage user accounts."
                    )
                )
            }
    }.collectAsStateWithLifecycle(initialValue = UiState.Loading)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        when (val state = usersState) {
            is UiState.Loading -> {
                AdminLoadingBox()
            }
            is UiState.Error -> {
                AdminErrorBox(title = "Unable to load User Accounts", message = state.message)
            }
            is UiState.Success -> {
                val allUsers = state.data
                val activeCount = allUsers.count { !it.isRestricted() }
                val suspendedCount = allUsers.count { it.suspended && !it.banned }
                val bannedCount = allUsers.count { it.banned }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PayoutSummaryTile(
                        label = "Users",
                        value = allUsers.size.toString(),
                        containerColor = AdminSteelSurface,
                        contentColor = AdminTextPrimary,
                        borderColor = AdminBorderGlow,
                        modifier = Modifier.weight(1f),
                    )
                    PayoutSummaryTile(
                        label = "Active",
                        value = activeCount.toString(),
                        containerColor = AdminEmeraldContainer,
                        contentColor = AdminNeonEmerald,
                        borderColor = AdminNeonEmerald.copy(alpha = 0.4f),
                        modifier = Modifier.weight(1f),
                    )
                    PayoutSummaryTile(
                        label = "Frozen",
                        value = suspendedCount.toString(),
                        containerColor = AdminGoldContainer,
                        contentColor = AdminCyberGold,
                        borderColor = AdminCyberGold.copy(alpha = 0.4f),
                        modifier = Modifier.weight(1f),
                    )
                    PayoutSummaryTile(
                        label = "Banned",
                        value = bannedCount.toString(),
                        containerColor = AdminCrimsonContainer,
                        contentColor = AdminCrimson,
                        borderColor = AdminCrimson.copy(alpha = 0.4f),
                        modifier = Modifier.weight(1f),
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = AdminElectricCyan,
                        )
                    },
                    placeholder = { Text("Search name, email, invite code, or UID") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AdminElectricCyan,
                        unfocusedBorderColor = AdminBorderGlow,
                        focusedTextColor = AdminTextPrimary,
                        unfocusedTextColor = AdminTextPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_users_search_input"),
                )

                AnimatedVisibility(visible = noticeMsg != null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = AdminEmeraldContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = noticeMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFA7F3D0),
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                AnimatedVisibility(visible = errorMsg != null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = AdminCrimsonContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFECDD3),
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                val q = searchQuery.trim().lowercase()
                val filteredUsers = if (q.isEmpty()) {
                    allUsers
                } else {
                    allUsers.filter { u ->
                        u.displayName.lowercase().contains(q) ||
                            u.userEmail.orEmpty().lowercase().contains(q) ||
                            u.effectiveReferralCode().lowercase().contains(q) ||
                            u.userId.lowercase().contains(q)
                    }
                }

                if (filteredUsers.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = AdminCarbonSurface,
                        border = BorderStroke(1.dp, AdminBorderGlow),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No matching user accounts found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AdminTextSecondary,
                            modifier = Modifier.padding(24.dp),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        filteredUsers.forEach { user ->
                            AdminUserControlCard(
                                user = user,
                                isSelf = user.userId == currentUser.uid,
                                isBusy = actionBusyUid == user.userId,
                                onAdjustCoins = { coinAdjustTarget = user },
                                onResetDaily = {
                                    actionBusyUid = user.userId
                                    noticeMsg = null
                                    errorMsg = null
                                    scope.launch {
                                        repository.adminResetUserDailyLimits(user.userId)
                                            .onSuccess {
                                                noticeMsg = "Reset daily Spin & Scratch limits for ${user.displayName}."
                                            }
                                            .onFailure { err ->
                                                errorMsg = err.localizedMessage ?: "Failed to reset limits."
                                            }
                                        actionBusyUid = null
                                    }
                                },
                                onToggleSuspend = {
                                    val nextState = !user.suspended
                                    actionBusyUid = user.userId
                                    noticeMsg = null
                                    errorMsg = null
                                    scope.launch {
                                        repository.adminSetUserSuspended(user.userId, nextState)
                                            .onSuccess {
                                                noticeMsg = if (nextState) {
                                                    "${user.displayName} account frozen."
                                                } else {
                                                    "${user.displayName} account reactivated."
                                                }
                                            }
                                            .onFailure { err ->
                                                errorMsg = err.localizedMessage ?: "Failed to update account state."
                                            }
                                        actionBusyUid = null
                                    }
                                },
                                onToggleBan = { banTarget = user },
                                onDeleteUser = { deleteUserTarget = user },
                            )
                        }
                    }
                }
            }
        }
    }

    val targetUser = coinAdjustTarget
    if (targetUser != null) {
        AdminAdjustCoinsDialog(
            user = targetUser,
            isBusy = actionBusyUid == targetUser.userId,
            onConfirm = { delta, reason ->
                actionBusyUid = targetUser.userId
                noticeMsg = null
                errorMsg = null
                scope.launch {
                    repository.adminAdjustUserCoins(targetUser.userId, delta, reason)
                        .onSuccess { appliedDelta ->
                            val sign = if (appliedDelta >= 0) "+" else ""
                            noticeMsg = "Transferred $sign${formatPoints(appliedDelta)} Coins for ${targetUser.displayName}."
                            coinAdjustTarget = null
                        }
                        .onFailure { err ->
                            errorMsg = err.localizedMessage ?: "Coin transfer failed."
                        }
                    actionBusyUid = null
                }
            },
            onDismiss = { coinAdjustTarget = null },
        )
    }

    val pendingBanUser = banTarget
    if (pendingBanUser != null) {
        AdminBanConfirmDialog(
            displayName = pendingBanUser.displayName,
            isCurrentlyBanned = pendingBanUser.banned,
            isBusy = actionBusyUid == pendingBanUser.userId,
            onConfirm = {
                val nextBanned = !pendingBanUser.banned
                actionBusyUid = pendingBanUser.userId
                noticeMsg = null
                errorMsg = null
                scope.launch {
                    repository.adminSetUserBanned(pendingBanUser.userId, nextBanned)
                        .onSuccess {
                            noticeMsg = if (nextBanned) {
                                "${pendingBanUser.displayName} has been permanently banned."
                            } else {
                                "${pendingBanUser.displayName} has been unbanned."
                            }
                            banTarget = null
                        }
                        .onFailure { err ->
                            errorMsg = err.localizedMessage ?: "Failed to update ban status."
                        }
                    actionBusyUid = null
                }
            },
            onDismiss = { banTarget = null },
        )
    }

    val pendingDeleteUser = deleteUserTarget
    if (pendingDeleteUser != null) {
        AdminDeleteConfirmDialog(
            title = "Delete User & History?",
            message = "Permanently delete ${pendingDeleteUser.displayName}'s profile and all of their payout records? This clears them from user counts and payout queues.",
            confirmLabel = "Delete User",
            isBusy = actionBusyUid == pendingDeleteUser.userId,
            onConfirm = {
                actionBusyUid = pendingDeleteUser.userId
                noticeMsg = null
                errorMsg = null
                scope.launch {
                    repository.adminDeleteUserAndHistory(pendingDeleteUser.userId)
                        .onSuccess { removedCount ->
                            noticeMsg = "Deleted ${pendingDeleteUser.displayName} and cleared $removedCount payout record(s)."
                            deleteUserTarget = null
                        }
                        .onFailure { err ->
                            errorMsg = err.localizedMessage ?: "Failed to delete user."
                        }
                    actionBusyUid = null
                }
            },
            onDismiss = { deleteUserTarget = null },
        )
    }
}

@Composable
private fun AdminUserControlCard(
    user: WalletProfile,
    isSelf: Boolean,
    isBusy: Boolean,
    onAdjustCoins: () -> Unit,
    onResetDaily: () -> Unit,
    onToggleSuspend: () -> Unit,
    onToggleBan: () -> Unit,
    onDeleteUser: () -> Unit,
) {
    val todayIso = PerkVaultRepository.currentIsoDate()
    val statusLabel = when {
        user.banned -> "BANNED"
        user.suspended -> "FROZEN"
        else -> "ACTIVE"
    }
    val statusBg = when {
        user.banned -> AdminCrimson
        user.suspended -> AdminCrimsonContainer
        else -> AdminEmeraldContainer
    }
    val statusFg = when {
        user.banned -> Color.White
        user.suspended -> AdminCrimson
        else -> AdminNeonEmerald
    }
    val borderColor = when {
        user.banned -> AdminCrimson.copy(alpha = 0.8f)
        user.suspended -> AdminCyberGold.copy(alpha = 0.55f)
        isSelf -> AdminElectricCyan.copy(alpha = 0.7f)
        else -> AdminBorderGlow
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = AdminCarbonSurface,
        border = BorderStroke(width = 1.dp, color = borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_user_card_${user.userId}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = user.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = AdminTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isSelf) {
                            Surface(
                                shape = CircleShape,
                                color = AdminElectricCyan.copy(alpha = 0.2f),
                            ) {
                                Text(
                                    text = "YOU",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = AdminElectricCyan,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = user.userEmail.orEmpty().ifBlank { "UID: ${user.userId.take(12)}…" },
                        style = MaterialTheme.typography.bodySmall,
                        color = AdminTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Invite Code: ${user.effectiveReferralCode()} • Referrals: ${user.referralCount}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = AdminElectricCyan,
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "${formatPoints(user.pointsBalance)} Coins",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = AdminCyberGold,
                    )
                    Surface(
                        shape = CircleShape,
                        color = statusBg,
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = statusFg,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = AdminSteelSurface,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "Lifetime: ${formatPoints(user.lifetimeEarned)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminTextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = AdminSteelSurface,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "Spins ${user.usedSpinsToday(todayIso)}/20 • Scratch ${user.usedScratchCardsToday(todayIso)}/20",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminTextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onAdjustCoins,
                    enabled = !isBusy,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AdminGoldContainer,
                        contentColor = AdminCyberGold,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_adjust_coins_${user.userId}"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CurrencyExchange,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Transfer", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onResetDaily,
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, AdminBorderGlow),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_reset_daily_${user.userId}"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset", maxLines = 1)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onToggleSuspend,
                    enabled = !isBusy,
                    border = BorderStroke(
                        1.dp,
                        if (user.suspended) AdminNeonEmerald else AdminCyberGold,
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (user.suspended) AdminNeonEmerald else AdminCyberGold,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_toggle_suspend_${user.userId}"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(
                        imageVector = if (user.suspended) Icons.Rounded.LockOpen else Icons.Rounded.Block,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (user.suspended) "Unfreeze" else "Freeze", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onToggleBan,
                    enabled = !isBusy,
                    border = BorderStroke(
                        1.dp,
                        if (user.banned) AdminNeonEmerald else AdminCrimson,
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (user.banned) AdminNeonEmerald else AdminCrimson,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_toggle_ban_${user.userId}"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(
                        imageVector = if (user.banned) Icons.Rounded.VerifiedUser else Icons.Rounded.Gavel,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (user.banned) "Unban" else "Ban", maxLines = 1)
                }
            }
            if (!isSelf) {
                OutlinedButton(
                    onClick = onDeleteUser,
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, AdminCrimson.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCrimson),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_delete_user_${user.userId}"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete User & Payout History", maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun AdminAdjustCoinsDialog(
    user: WalletProfile,
    isBusy: Boolean,
    onConfirm: (Long, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var deltaText by remember { mutableStateOf("500") }
    var reasonText by remember { mutableStateOf("Admin Coin Adjustment") }

    val parsedDelta = deltaText.trim().toLongOrNull()?.takeIf { it != 0L }
    val newProjectedBalance = parsedDelta?.let { (user.pointsBalance + it).coerceAtLeast(0L) }

    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = AdminCarbonSurface,
            border = BorderStroke(1.5.dp, AdminCyberGold.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Adjust Coins",
                    style = MaterialTheme.typography.titleLarge,
                    color = AdminTextPrimary,
                )
                Text(
                    text = "${user.displayName} • Current: ${formatPoints(user.pointsBalance)} Coins",
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminCyberGold,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("+100", "+500", "+1200", "-100", "-500").forEach { preset ->
                        FilterChip(
                            selected = deltaText == preset.removePrefix("+"),
                            onClick = { deltaText = preset.removePrefix("+") },
                            label = { Text(preset) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = deltaText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input == "-" || input.removePrefix("-").all { it.isDigit() }) {
                            if (input.length <= 7) deltaText = input
                        }
                    },
                    label = { Text("Coins Delta (use - to deduct)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_coin_delta_input"),
                )

                OutlinedTextField(
                    value = reasonText,
                    onValueChange = { if (it.length <= 80) reasonText = it },
                    label = { Text("Reason / Note") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_coin_reason_input"),
                )

                if (newProjectedBalance != null) {
                    Text(
                        text = "Projected Balance: ${formatPoints(newProjectedBalance)} Coins",
                        style = MaterialTheme.typography.labelLarge,
                        color = AdminNeonEmerald,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val d = parsedDelta ?: return@Button
                            onConfirm(d, reasonText.trim().ifBlank { "Admin Adjustment" })
                        },
                        enabled = !isBusy && parsedDelta != null,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_confirm_coin_adjust_button"),
                    ) {
                        Text("Apply")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminProfileSection(
    appCode: String,
    currentUser: FirebaseUser?,
    codeCopiedNotice: Boolean,
    onCopyCode: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = AdminCarbonSurface,
            border = BorderStroke(1.dp, AdminBorderGlow),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = AdminGoldContainer,
                        modifier = Modifier.size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = AdminCyberGold,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "App Identification Code",
                            style = MaterialTheme.typography.titleMedium,
                            color = AdminTextPrimary,
                        )
                        Text(
                            text = "Share this code anytime to identify this app for future updates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AdminTextSecondary,
                        )
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = AdminEmeraldContainer,
                    border = BorderStroke(1.dp, AdminNeonEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "APP CODE",
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminNeonEmerald,
                        )
                        Text(
                            text = appCode,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = AdminTextPrimary,
                            modifier = Modifier.testTag("admin_app_code_text"),
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onCopyCode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_copy_app_code_button"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(
                        imageVector = if (codeCopiedNotice) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (codeCopiedNotice) "Copied: $appCode" else stringResource(R.string.copy_code),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.large,
            color = AdminCarbonSurface,
            border = BorderStroke(1.dp, AdminBorderGlow),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.admin_profile_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = AdminTextPrimary,
                )
                ProfileDetailRow(label = "App Name", value = stringResource(R.string.app_name))
                ProfileDetailRow(label = "Package ID", value = BuildConfig.APPLICATION_ID)
                ProfileDetailRow(label = "Version", value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                ProfileDetailRow(
                    label = "Admin Google Account",
                    value = currentUser?.email ?: "Not connected",
                )
                ProfileDetailRow(
                    label = "Daily Limits",
                    value = "20 Spins • 20 Scratch Cards",
                )
                ProfileDetailRow(
                    label = "Gift Exchange",
                    value = "1,200 Coins = ₹10 (Max ₹250)",
                )
                ProfileDetailRow(
                    label = "Invite Reward",
                    value = "+300 Coins on 1st withdrawal",
                )
                ProfileDetailRow(
                    label = "AdMob Ads",
                    value = if (com.example.ads.RewardedAdManager.isUsingTestAds) {
                        "Test Mode (Add IDs in Secrets)"
                    } else {
                        "Live (Earning Enabled)"
                    },
                )
            }
        }

        AdminChangeLoginCard()
    }
}

@Composable
private fun ProfileDetailRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = AdminTextSecondary,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = AdminTextPrimary,
        )
    }
}

@Composable
private fun AdminPayoutHistorySection(
    currentUser: FirebaseUser?,
    repository: PerkVaultRepository,
    onAuthConnected: () -> Unit,
    onAuthError: (String) -> Unit,
) {
    if (currentUser == null) {
        AdminAuthRequiredCard(
            title = "Payout History",
            subtitle = "Connect your verified Google Admin account to inspect all UPI, Google Play Card, and Amazon Gift Card redemptions with destination UPI IDs & emails.",
            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
            onAuthConnected = onAuthConnected,
            onAuthError = onAuthError,
        )
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedFilter by remember { mutableStateOf(PayoutFilter.ALL) }
    var actionBusyId by remember { mutableStateOf<String?>(null) }
    var payoutActionNotice by remember { mutableStateOf<String?>(null) }
    var payoutActionError by remember { mutableStateOf<String?>(null) }
    var approveTarget by remember { mutableStateOf<PayoutRecord?>(null) }
    var refuseTarget by remember { mutableStateOf<PayoutRecord?>(null) }
    var deletePayoutTarget by remember { mutableStateOf<PayoutRecord?>(null) }

    val payoutsState by remember(currentUser.uid) {
        repository.observeAllPayouts()
            .map<List<PayoutRecord>, UiState<List<PayoutRecord>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(
                    UiState.Error(
                        error.localizedMessage
                            ?: "Only verified admin Google accounts can view payout history."
                    )
                )
            }
    }.collectAsStateWithLifecycle(initialValue = UiState.Loading)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        when (val state = payoutsState) {
            is UiState.Loading -> AdminLoadingBox()
            is UiState.Error -> AdminErrorBox(title = "Unable to load Payout Queue", message = state.message)
            is UiState.Success -> {
                val allPayouts = state.data
                val pendingPayouts = allPayouts.filter { it.parsedStatus() == PayoutStatus.PENDING }
                val completedPayouts = allPayouts.filter { it.parsedStatus() == PayoutStatus.COMPLETED }
                val clearedCount = completedPayouts.size
                val composeCount = allPayouts.count { it.parsedStatus() == PayoutStatus.CANCELLED }
                val pendingRupees = pendingPayouts.sumOf { it.rupeesValue }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PayoutSummaryTile(
                        label = "Pending",
                        value = pendingPayouts.size.toString(),
                        containerColor = AdminGoldContainer,
                        contentColor = AdminCyberGold,
                        borderColor = AdminCyberGold.copy(alpha = 0.45f),
                        modifier = Modifier.weight(1f),
                    )
                    PayoutSummaryTile(
                        label = "Cleared",
                        value = clearedCount.toString(),
                        containerColor = AdminEmeraldContainer,
                        contentColor = AdminNeonEmerald,
                        borderColor = AdminNeonEmerald.copy(alpha = 0.45f),
                        modifier = Modifier.weight(1f),
                    )
                    PayoutSummaryTile(
                        label = "Compose",
                        value = composeCount.toString(),
                        containerColor = AdminCrimsonContainer,
                        contentColor = AdminCrimson,
                        borderColor = AdminCrimson.copy(alpha = 0.45f),
                        modifier = Modifier.weight(1f),
                    )
                    PayoutSummaryTile(
                        label = "Due ₹",
                        value = "₹$pendingRupees",
                        containerColor = AdminSteelSurface,
                        contentColor = AdminTextPrimary,
                        borderColor = AdminBorderGlow,
                        modifier = Modifier.weight(1f),
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = AdminSteelSurface,
                    border = BorderStroke(1.dp, AdminBorderGlow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Approved payouts clear from this queue automatically; refused payouts move to Compose.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminTextSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PayoutFilter.entries.forEach { filter ->
                        val leadingIconRes = when (filter) {
                            PayoutFilter.UPI -> R.drawable.ic_reward_upi
                            PayoutFilter.PLAY_CARD -> R.drawable.ic_reward_google_play
                            PayoutFilter.AMAZON -> R.drawable.ic_reward_amazon
                            else -> null
                        }
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            leadingIcon = if (leadingIconRes != null) {
                                {
                                    Image(
                                        painter = painterResource(id = leadingIconRes),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else null,
                            label = { Text(filter.label) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("admin_payout_filter_${filter.name.lowercase()}"),
                        )
                    }
                }

                AnimatedVisibility(visible = payoutActionNotice != null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = AdminEmeraldContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = AdminNeonEmerald,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = payoutActionNotice.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFA7F3D0),
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = payoutActionError != null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = AdminCrimsonContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = payoutActionError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFECDD3),
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                val filteredPayouts = when (selectedFilter) {
                    PayoutFilter.ALL -> pendingPayouts
                    PayoutFilter.UPI -> pendingPayouts.filter { it.parsedMethod() == PayoutMethod.UPI }
                    PayoutFilter.PLAY_CARD -> pendingPayouts.filter { it.parsedMethod() == PayoutMethod.PLAY_CARD }
                    PayoutFilter.AMAZON -> pendingPayouts.filter { it.parsedMethod() == PayoutMethod.AMAZON }
                    PayoutFilter.CLEARED -> completedPayouts
                }

                if (filteredPayouts.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = AdminCarbonSurface,
                        border = BorderStroke(1.dp, AdminBorderGlow),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = AdminNeonEmerald,
                                modifier = Modifier.size(32.dp),
                            )
                            Text(
                                text = if (selectedFilter == PayoutFilter.CLEARED) {
                                    "No cleared payout history"
                                } else {
                                    "All caught up — no pending payouts"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = AdminTextPrimary,
                            )
                            Text(
                                text = if (selectedFilter == PayoutFilter.CLEARED) {
                                    "Approved payouts appear here so you can review codes or delete old history."
                                } else {
                                    "Approved payouts automatically clear from here. Refused requests live in the Compose tab."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminTextSecondary,
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        filteredPayouts.forEach { payout ->
                            AdminPayoutRowCard(
                                payout = payout,
                                isBusy = actionBusyId == payout.id,
                                onCopyDestination = { dest ->
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("Payout Destination", dest))
                                    payoutActionNotice = "Copied: $dest"
                                },
                                onRefuseClick = { refuseTarget = payout },
                                onApproveClick = { approveTarget = payout },
                                onDeleteClick = { deletePayoutTarget = payout },
                            )
                        }
                    }
                }
            }
        }
    }

    val pendingApprove = approveTarget
    if (pendingApprove != null) {
        AdminApprovePayoutDialog(
            payout = pendingApprove,
            isBusy = actionBusyId == pendingApprove.id,
            onCopyDestination = { dest ->
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("Payout Destination", dest))
                payoutActionNotice = "Copied: $dest"
            },
            onConfirm = { redeemCode, adminNote ->
                actionBusyId = pendingApprove.id
                payoutActionError = null
                payoutActionNotice = null
                scope.launch {
                    repository.updatePayoutStatus(
                        payoutId = pendingApprove.id,
                        newStatus = PayoutStatus.COMPLETED,
                        redeemCode = redeemCode.ifBlank { null },
                        adminNote = adminNote.ifBlank { null },
                    )
                        .onSuccess {
                            payoutActionNotice = "${pendingApprove.rewardTitle} approved & cleared from pending queue!"
                            approveTarget = null
                        }
                        .onFailure { err ->
                            payoutActionError = err.localizedMessage ?: "Could not approve payout."
                        }
                    actionBusyId = null
                }
            },
            onDismiss = { approveTarget = null },
        )
    }

    val pendingRefuse = refuseTarget
    if (pendingRefuse != null) {
        AdminRefusePayoutDialog(
            payout = pendingRefuse,
            isBusy = actionBusyId == pendingRefuse.id,
            onConfirm = { reason ->
                actionBusyId = pendingRefuse.id
                payoutActionError = null
                payoutActionNotice = null
                scope.launch {
                    repository.updatePayoutStatus(
                        payoutId = pendingRefuse.id,
                        newStatus = PayoutStatus.CANCELLED,
                        redeemCode = null,
                        adminNote = reason.ifBlank { null },
                    )
                        .onSuccess {
                            payoutActionNotice = "${pendingRefuse.rewardTitle} refused and moved to Compose."
                            refuseTarget = null
                        }
                        .onFailure { err ->
                            payoutActionError = err.localizedMessage ?: "Could not refuse payout."
                        }
                    actionBusyId = null
                }
            },
            onDismiss = { refuseTarget = null },
        )
    }

    val pendingDelete = deletePayoutTarget
    if (pendingDelete != null) {
        AdminDeleteConfirmDialog(
            title = "Delete Payout Record?",
            message = "Permanently delete \"${pendingDelete.rewardTitle}\" (${pendingDelete.parsedStatus().label}) for ${pendingDelete.userDisplayName} from history?",
            confirmLabel = "Delete",
            isBusy = actionBusyId == pendingDelete.id,
            onConfirm = {
                actionBusyId = pendingDelete.id
                payoutActionError = null
                payoutActionNotice = null
                scope.launch {
                    repository.adminDeletePayout(pendingDelete.id)
                        .onSuccess {
                            payoutActionNotice = "Deleted payout record for ${pendingDelete.userDisplayName}."
                            deletePayoutTarget = null
                        }
                        .onFailure { err ->
                            payoutActionError = err.localizedMessage ?: "Failed to delete payout record."
                        }
                    actionBusyId = null
                }
            },
            onDismiss = { deletePayoutTarget = null },
        )
    }
}

@Composable
internal fun AdminAuthRequiredCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onAuthConnected: () -> Unit,
    onAuthError: (String) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = AdminCarbonSurface,
        border = BorderStroke(1.dp, AdminBorderGlow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = AdminNeonEmerald)
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = AdminTextPrimary)
            }
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = AdminTextSecondary)
            GoogleSignInButton(onAuthSuccess = onAuthConnected, onAuthError = onAuthError)
        }
    }
}

@Composable
internal fun AdminLoadingBox() {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = AdminCarbonSurface,
        border = BorderStroke(1.dp, AdminBorderGlow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = AdminNeonEmerald)
        }
    }
}

@Composable
internal fun AdminErrorBox(title: String, message: String) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = AdminCrimsonContainer,
        border = BorderStroke(1.dp, AdminCrimson.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(text = message, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFECDD3))
        }
    }
}

@Composable
internal fun PayoutSummaryTile(
    label: String,
    value: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.85f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AdminPayoutRowCard(
    payout: PayoutRecord,
    isBusy: Boolean,
    onCopyDestination: (String) -> Unit,
    onRefuseClick: () -> Unit,
    onApproveClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val parsedStatus = payout.parsedStatus()
    val parsedMethod = payout.parsedMethod()
    val statusBg = when (parsedStatus) {
        PayoutStatus.PENDING -> AdminGoldContainer
        PayoutStatus.COMPLETED -> AdminEmeraldContainer
        PayoutStatus.CANCELLED -> AdminCrimsonContainer
    }
    val statusFg = when (parsedStatus) {
        PayoutStatus.PENDING -> AdminCyberGold
        PayoutStatus.COMPLETED -> AdminNeonEmerald
        PayoutStatus.CANCELLED -> AdminCrimson
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = AdminCarbonSurface,
        border = BorderStroke(1.dp, AdminBorderGlow),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_payout_card_${payout.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RewardIconBadge(
                    iconKey = payout.parsedIconKey(),
                    sizeDp = 48,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = payout.rewardTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = AdminTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${payout.userDisplayName} • ${parsedMethod.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AdminTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val userEmailText = payout.userEmail.orEmpty()
                    if (userEmailText.isNotBlank()) {
                        Text(
                            text = userEmailText,
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = formatPayoutTimestamp(payout.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminTextSecondary.copy(alpha = 0.78f),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (payout.rupeesValue > 0L) {
                        Text(
                            text = "₹${payout.rupeesValue}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = AdminNeonEmerald,
                        )
                    }
                    Text(
                        text = "${formatPoints(payout.pointsSpent)} Coins",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminTextSecondary,
                    )
                    Surface(
                        shape = CircleShape,
                        color = statusBg,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = when (parsedStatus) {
                                    PayoutStatus.PENDING -> Icons.Rounded.Schedule
                                    PayoutStatus.COMPLETED -> Icons.Rounded.CheckCircle
                                    PayoutStatus.CANCELLED -> Icons.Rounded.Cancel
                                },
                                contentDescription = null,
                                tint = statusFg,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = parsedStatus.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusFg,
                            )
                        }
                    }
                }
            }

            if (payout.payoutDestination.isNotBlank()) {
                val destLabel = when (parsedMethod) {
                    PayoutMethod.UPI -> "UPI ID"
                    PayoutMethod.PLAY_CARD, PayoutMethod.AMAZON -> "DELIVERY EMAIL"
                    PayoutMethod.OTHER -> "NOTE"
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = AdminSteelSurface,
                    border = BorderStroke(1.dp, AdminElectricCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = destLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminElectricCyan,
                            )
                            Text(
                                text = payout.payoutDestination,
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                                color = AdminTextPrimary,
                                modifier = Modifier.testTag("admin_payout_destination_${payout.id}"),
                            )
                        }
                        IconButton(
                            onClick = { onCopyDestination(payout.payoutDestination) },
                            modifier = Modifier.testTag("admin_copy_dest_${payout.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy destination",
                                tint = AdminElectricCyan,
                            )
                        }
                    }
                }
            }

            if (payout.referralBonusAwarded) {
                Surface(
                    shape = CircleShape,
                    color = AdminGoldContainer,
                    border = BorderStroke(1.dp, AdminCyberGold.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = "+300 Coins Referral Bonus Triggered",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminCyberGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            if (parsedStatus == PayoutStatus.COMPLETED && payout.redeemCode.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = AdminEmeraldContainer,
                    border = BorderStroke(1.dp, AdminNeonEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Code sent: ${payout.redeemCode}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = AdminNeonEmerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            if (parsedStatus == PayoutStatus.PENDING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onRefuseClick,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, AdminCrimson.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCrimson),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("payout_cancel_${payout.id}"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text("Refuse")
                    }
                    Button(
                        onClick = onApproveClick,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("payout_mark_paid_${payout.id}"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = AdminObsidianBg,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text("Approve & Pay", maxLines = 1)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                OutlinedButton(
                    onClick = onDeleteClick,
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, AdminBorderGlow),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminTextSecondary),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("admin_delete_payout_${payout.id}"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete payout history record",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Record", maxLines = 1)
                }
            }
        }
    }
}

internal fun formatPayoutTimestamp(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.US)
    return fmt.format(timestamp.toDate())
}
