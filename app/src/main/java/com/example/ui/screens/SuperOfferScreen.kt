package com.example.ui.screens

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ads.RewardedAdManager
import com.example.ads.RewardedAdState
import com.example.ads.findActivity
import com.example.data.SuperOfferClaim
import com.example.data.SuperOfferStatus
import com.example.data.WalletProfile
import com.example.data.formatDurationShort
import com.example.ui.UiState
import com.example.ui.theme.EarnedGreen
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryDark
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.RedeemedAmber
import com.google.firebase.Timestamp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.random.Random

private data class MathsQuestion(
    val prompt: String,
    val correctAnswer: Int,
    val options: List<Int>,
)

private fun generateMathsQuestion(): MathsQuestion {
    val op = Random.nextInt(3)
    val a: Int
    val b: Int
    val answer: Int
    val symbol: String
    when (op) {
        0 -> {
            a = Random.nextInt(12, 60)
            b = Random.nextInt(8, 45)
            answer = a + b
            symbol = "+"
        }
        1 -> {
            a = Random.nextInt(25, 95)
            b = Random.nextInt(5, a - 5)
            answer = a - b
            symbol = "−"
        }
        else -> {
            a = Random.nextInt(3, 13)
            b = Random.nextInt(3, 11)
            answer = a * b
            symbol = "×"
        }
    }

    val choices = mutableSetOf(answer)
    while (choices.size < 4) {
        val offset = listOf(-10, -6, -4, -3, -2, -1, 1, 2, 3, 4, 6, 10).random()
        val candidate = (answer + offset).coerceAtLeast(1)
        choices.add(candidate)
    }
    return MathsQuestion(
        prompt = "$a $symbol $b = ?",
        correctAnswer = answer,
        options = choices.toList().shuffled(),
    )
}

@Composable
fun SuperOfferScreen(
    walletState: UiState<WalletProfile?>,
    userSuperOffersState: UiState<List<SuperOfferClaim>>,
    isBusy: Boolean,
    sessionOpenSecondsProvider: () -> Long,
    onBack: () -> Unit,
    onCompleteMathsGame: () -> Unit,
    onClaimGreenGem: () -> Unit,
    onSubmitSuperOfferClaim: (timerElapsedSeconds: Long, awayAppSeconds: Long, sessionOpenSeconds: Long) -> Unit,
    onDeleteSuperOfferClaim: (SuperOfferClaim) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val adState by RewardedAdManager.adState.collectAsStateWithLifecycle()

    var isWaitingForAd by remember { mutableStateOf(false) }
    var adErrorMessage by remember { mutableStateOf<String?>(null) }
    var adNoticeMessage by remember { mutableStateOf<String?>(null) }
    var deleteClaimTarget by remember { mutableStateOf<SuperOfferClaim?>(null) }

    // Maths quiz state
    var questionSeed by remember { mutableIntStateOf(0) }
    val currentQuestion = remember(questionSeed) { generateMathsQuestion() }
    var selectedAnswer by remember(questionSeed) { mutableStateOf<Int?>(null) }
    var answerCorrect by remember(questionSeed) { mutableStateOf(false) }
    var wrongFeedback by remember(questionSeed) { mutableStateOf(false) }

    // 3-step Super Offer unlock & honest duration tracking state
    var showConditionsCard by remember { mutableStateOf(false) }
    var step1AdDone by remember { mutableStateOf(false) }
    var step2InstallConfirmed by remember { mutableStateOf(false) }
    var step3StartElapsedMs by remember { mutableStateOf<Long?>(null) }
    var step3EndElapsedMs by remember { mutableStateOf<Long?>(null) }
    var awayAppAccumulatedMs by remember { mutableLongStateOf(0L) }
    var backgroundStartedElapsedMs by remember { mutableStateOf<Long?>(null) }
    var step3RemainingSeconds by remember { mutableIntStateOf(WalletProfile.SUPER_OFFER_WAIT_SECONDS) }
    var step3Completed by remember { mutableStateOf(false) }
    var autoSubmitTriggered by remember { mutableStateOf(false) }
    var lastObservedClaimCount by remember { mutableIntStateOf(-1) }

    val claimsList = (userSuperOffersState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(Unit) {
        RewardedAdManager.initializeAndPreload(context)
    }

    // Track honest away-from-app duration while Step 3 timer is active (detects switching to installed app)
    DisposableEffect(lifecycleOwner, step3StartElapsedMs, step3Completed) {
        val observer = LifecycleEventObserver { _, event ->
            val timerActive = step3StartElapsedMs != null && !step3Completed
            if (!timerActive) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (backgroundStartedElapsedMs == null) {
                        backgroundStartedElapsedMs = SystemClock.elapsedRealtime()
                    }
                }
                Lifecycle.Event.ON_START -> {
                    val bgStart = backgroundStartedElapsedMs
                    if (bgStart != null) {
                        awayAppAccumulatedMs += (SystemClock.elapsedRealtime() - bgStart).coerceAtLeast(0L)
                        backgroundStartedElapsedMs = null
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val buildDurations: () -> Triple<Long, Long, Long> = {
        val now = SystemClock.elapsedRealtime()
        val elapsedSec = step3StartElapsedMs?.let { ((now - it).coerceAtLeast(0L)) / 1000L } ?: 0L
        val activeAwayMs = backgroundStartedElapsedMs?.let { (now - it).coerceAtLeast(0L) } ?: 0L
        val awaySec = (awayAppAccumulatedMs + activeAwayMs) / 1000L
        val sessionSec = sessionOpenSecondsProvider()
        Triple(elapsedSec, awaySec, sessionSec)
    }

    // Track real elapsed time for the 2-minute condition so app switches count accurately
    LaunchedEffect(step3EndElapsedMs, step3Completed) {
        val endMs = step3EndElapsedMs ?: return@LaunchedEffect
        if (step3Completed) return@LaunchedEffect
        while (true) {
            val leftMs = endMs - SystemClock.elapsedRealtime()
            val leftSec = ((leftMs + 999L) / 1000L).toInt().coerceAtLeast(0)
            step3RemainingSeconds = leftSec
            if (leftSec <= 0) {
                step3Completed = true
                if (!autoSubmitTriggered) {
                    autoSubmitTriggered = true
                    val (elapsedSec, awaySec, sessionSec) = buildDurations()
                    onSubmitSuperOfferClaim(elapsedSec, awaySec, sessionSec)
                }
                break
            }
            delay(500L)
        }
    }

    val runRewardedAd: (onEarnedAndClosed: () -> Unit, label: String) -> Unit = { onDone, label ->
        val activity = context.findActivity()
        if (activity == null) {
            adErrorMessage = "Unable to open ad right now. Please try again."
        } else {
            adErrorMessage = null
            adNoticeMessage = null
            isWaitingForAd = true
            RewardedAdManager.showRewardedAd(
                activity = activity,
                onRewardEarnedAndClosed = {
                    isWaitingForAd = false
                    adNoticeMessage = "$label verified!"
                    onDone()
                },
                onDismissedWithoutReward = {
                    isWaitingForAd = false
                    adErrorMessage = "Please watch the complete ad and close it to continue."
                },
                onFailed = { message ->
                    isWaitingForAd = false
                    adErrorMessage = message
                },
            )
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        when (walletState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                ErrorStateCard(
                    message = walletState.message,
                    modifier = Modifier.padding(24.dp),
                )
            }
            is UiState.Success -> {
                val wallet = walletState.data ?: WalletProfile()
                val greenGems = wallet.greenGems.toInt()
                val gamesDone = wallet.mathsGamesCompleted.toInt().coerceIn(0, WalletProfile.MATHS_GAMES_PER_GEM)
                val openedCount = wallet.superOffersOpened.toInt().coerceIn(0, WalletProfile.MAX_SUPER_OFFER_OPENS)
                val isMaxedOut = openedCount >= WalletProfile.MAX_SUPER_OFFER_OPENS
                val hasEnoughGems = greenGems >= WalletProfile.SUPER_OFFER_GEMS_REQUIRED
                val gemProgress = (greenGems.toFloat() / WalletProfile.SUPER_OFFER_GEMS_REQUIRED.toFloat()).coerceIn(0f, 1f)
                val controlsBlocked = isBusy || isWaitingForAd || wallet.isRestricted()

                // Reset 3-step checklist once a new Super Offer claim is recorded in Firestore
                LaunchedEffect(claimsList.size) {
                    if (lastObservedClaimCount >= 0 && claimsList.size > lastObservedClaimCount) {
                        step1AdDone = false
                        step2InstallConfirmed = false
                        step3StartElapsedMs = null
                        step3EndElapsedMs = null
                        awayAppAccumulatedMs = 0L
                        backgroundStartedElapsedMs = null
                        step3RemainingSeconds = WalletProfile.SUPER_OFFER_WAIT_SECONDS
                        step3Completed = false
                        autoSubmitTriggered = false
                        showConditionsCard = false
                    }
                    lastObservedClaimCount = claimsList.size
                }

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Header bar
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier.testTag("super_offer_back_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back to Vault",
                                    )
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.super_offer_title),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = "25 Green Gems = +300 Coins Box",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Diamond,
                                        contentDescription = "Green Gems",
                                        tint = EarnedGreen,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "$greenGems / ${WalletProfile.SUPER_OFFER_GEMS_REQUIRED}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.testTag("super_offer_gem_count"),
                                    )
                                }
                            }
                        }
                    }

                    // Hero Super Offer Treasure Box Card
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.extraLarge,
                            color = EmeraldPrimaryDark,
                            border = BorderStroke(
                                width = if (hasEnoughGems && !isMaxedOut) 2.dp else 1.dp,
                                color = if (hasEnoughGems && !isMaxedOut) GoldSecondary else EmeraldPrimary.copy(alpha = 0.45f),
                            ),
                            tonalElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp),
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_super_offer_box),
                                        contentDescription = stringResource(R.string.cd_super_offer_box),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.Black.copy(alpha = 0.15f),
                                                        EmeraldPrimaryDark.copy(alpha = 0.92f),
                                                    )
                                                )
                                            )
                                            .padding(16.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top,
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = GoldSecondary,
                                            ) {
                                                Text(
                                                    text = "+300 COINS",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = Color(0xFF1F1600),
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                )
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.Black.copy(alpha = 0.55f),
                                            ) {
                                                Text(
                                                    text = "Opened $openedCount / ${WalletProfile.MAX_SUPER_OFFER_OPENS}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold,
                                                    ),
                                                    color = Color.White,
                                                    modifier = Modifier
                                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                                        .testTag("super_offer_opened_count"),
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.align(Alignment.BottomStart),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = when {
                                                    isMaxedOut -> "All 50 Super Offers Completed!"
                                                    hasEnoughGems -> "Super Box Ready to Open!"
                                                    else -> "Collect ${WalletProfile.SUPER_OFFER_GEMS_REQUIRED - greenGems} More Green Gems"
                                                },
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                            )
                                            Text(
                                                text = if (isMaxedOut) {
                                                    "You unlocked the maximum 50 Super Offer boxes (15,000 bonus coins)."
                                                } else {
                                                    "Complete 3 Maths Games (+Ad each) → Claim 1 Green Gem (+Ad)."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.85f),
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "Green Gems Progress",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White.copy(alpha = 0.85f),
                                        )
                                        Text(
                                            text = "$greenGems / ${WalletProfile.SUPER_OFFER_GEMS_REQUIRED} Gems",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = GoldSecondary,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { gemProgress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(CircleShape),
                                        color = if (hasEnoughGems) GoldSecondary else EarnedGreen,
                                        trackColor = Color.White.copy(alpha = 0.18f),
                                    )

                                    Button(
                                        onClick = { showConditionsCard = true },
                                        enabled = !isMaxedOut && !wallet.isRestricted(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (hasEnoughGems) GoldSecondary else Color.White.copy(alpha = 0.18f),
                                            contentColor = if (hasEnoughGems) Color(0xFF1F1600) else Color.White,
                                        ),
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("super_offer_open_box_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (hasEnoughGems && !isMaxedOut) Icons.Rounded.Verified else Icons.Rounded.Lock,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = when {
                                                isMaxedOut -> "Limit Reached (50/50)"
                                                hasEnoughGems -> "Open Box & See 3 Conditions (+300)"
                                                else -> "View Box Conditions (Need 25 Gems)"
                                            },
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Ad status messages
                    item {
                        AnimatedVisibility(visible = adErrorMessage != null) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = adErrorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                        AnimatedVisibility(visible = adNoticeMessage != null) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.primaryContainer,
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
                                        tint = EarnedGreen,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = adNoticeMessage.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                    }

                    // 3-Step Unlock Conditions Card (always shown once ready or tapped!)
                    if ((hasEnoughGems || showConditionsCard) && !isMaxedOut) {
                        item {
                            SuperOfferConditionsCard(
                                hasEnoughGems = hasEnoughGems,
                                greenGems = greenGems,
                                step1AdDone = step1AdDone,
                                step2InstallConfirmed = step2InstallConfirmed,
                                step3Running = step3EndElapsedMs != null && !step3Completed,
                                step3RemainingSeconds = step3RemainingSeconds,
                                step3Completed = step3Completed,
                                isBusy = controlsBlocked,
                                adState = adState,
                                onStartStep1Ad = {
                                    runRewardedAd(
                                        { step1AdDone = true },
                                        "Step 1 Ad",
                                    )
                                },
                                onConfirmStep2Install = {
                                    step2InstallConfirmed = true
                                },
                                onStartStep3Timer = {
                                    if (step3EndElapsedMs == null) {
                                        val now = SystemClock.elapsedRealtime()
                                        step3StartElapsedMs = now
                                        awayAppAccumulatedMs = 0L
                                        backgroundStartedElapsedMs = null
                                        step3RemainingSeconds = WalletProfile.SUPER_OFFER_WAIT_SECONDS
                                        step3EndElapsedMs = now + WalletProfile.SUPER_OFFER_WAIT_SECONDS * 1000L
                                    }
                                },
                                onRetryClaim = {
                                    val (elapsedSec, awaySec, sessionSec) = buildDurations()
                                    onSubmitSuperOfferClaim(elapsedSec, awaySec, sessionSec)
                                },
                            )
                        }
                    }

                    // Maths Mini-Game Card (3 Games = 1 Green Gem)
                    if (!isMaxedOut) {
                        item {
                            MathsGemGameCard(
                                gamesDone = gamesDone,
                                question = currentQuestion,
                                selectedAnswer = selectedAnswer,
                                answerCorrect = answerCorrect,
                                wrongFeedback = wrongFeedback,
                                isBusy = controlsBlocked,
                                onSelectOption = { value ->
                                    selectedAnswer = value
                                    if (value == currentQuestion.correctAnswer) {
                                        answerCorrect = true
                                        wrongFeedback = false
                                    } else {
                                        answerCorrect = false
                                        wrongFeedback = true
                                    }
                                },
                                onNewQuestion = {
                                    questionSeed += 1
                                },
                                onWatchAdCompleteGame = {
                                    runRewardedAd(
                                        {
                                            onCompleteMathsGame()
                                            questionSeed += 1
                                        },
                                        "Maths Game Ad",
                                    )
                                },
                                onClaimGemWatchAd = {
                                    runRewardedAd(
                                        {
                                            onClaimGreenGem()
                                            questionSeed += 1
                                        },
                                        "Green Gem Claim Ad",
                                    )
                                },
                            )
                        }
                    }

                    if (claimsList.isNotEmpty()) {
                        item {
                            Text(
                                text = "My Super Offer Requests",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        claimsList.forEach { claim ->
                            item(key = "claim_${claim.id}") {
                                UserSuperOfferClaimCard(
                                    claim = claim,
                                    onDeleteClick = { deleteClaimTarget = claim },
                                )
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
            }
        }
    }

    val pendingDelete = deleteClaimTarget
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { deleteClaimTarget = null },
            title = { Text("Delete Super Offer record?") },
            text = { Text("Remove this ${pendingDelete.parsedStatus().label} Super Offer request from your history?") },
            dismissButton = {
                TextButton(
                    onClick = { deleteClaimTarget = null },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("super_offer_delete_cancel"),
                ) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSuperOfferClaim(pendingDelete)
                        deleteClaimTarget = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("super_offer_delete_confirm"),
                ) { Text("Delete") }
            },
        )
    }
}

@Composable
private fun UserSuperOfferClaimCard(
    claim: SuperOfferClaim,
    onDeleteClick: () -> Unit,
) {
    val status = claim.parsedStatus()
    val statusBg = when (status) {
        SuperOfferStatus.PENDING -> MaterialTheme.colorScheme.secondaryContainer
        SuperOfferStatus.APPROVED -> MaterialTheme.colorScheme.primaryContainer
        SuperOfferStatus.REFUSED -> MaterialTheme.colorScheme.errorContainer
    }
    val statusFg = when (status) {
        SuperOfferStatus.PENDING -> RedeemedAmber
        SuperOfferStatus.APPROVED -> EarnedGreen
        SuperOfferStatus.REFUSED -> MaterialTheme.colorScheme.error
    }
    val statusIcon = when (status) {
        SuperOfferStatus.PENDING -> Icons.Rounded.Schedule
        SuperOfferStatus.APPROVED -> Icons.Rounded.CheckCircle
        SuperOfferStatus.REFUSED -> Icons.Rounded.Cancel
    }
    val fmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }
    val ts = claim.createdAt ?: Timestamp.now()
    val timeLabel = remember(ts.seconds) { fmt.format(ts.toDate()) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, statusFg.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("user_super_offer_card_${claim.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Super Offer Box (+${claim.rewardCoins} Coins)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${claim.gemsSpent} Gems • $timeLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(shape = CircleShape, color = statusBg) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusFg,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusFg,
                        )
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Timer: ${formatDurationShort(claim.timerElapsedSeconds)} • App away: ${formatDurationShort(claim.awayAppSeconds)} • Play Time: ${formatDurationShort(claim.sessionOpenSeconds)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }

            when (status) {
                SuperOfferStatus.PENDING -> Text(
                    text = "Waiting for admin approval. +300 Coins will credit once verified.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SuperOfferStatus.APPROVED -> Text(
                    text = if (claim.adminNote.isNotBlank()) "Approved! ${claim.adminNote}" else "Approved! +300 Coins added to your wallet.",
                    style = MaterialTheme.typography.labelSmall,
                    color = EarnedGreen,
                )
                SuperOfferStatus.REFUSED -> Text(
                    text = buildString {
                        append(if (claim.refunded) "Refused • 25 Green Gems refunded." else "Refused by Admin.")
                        if (claim.adminNote.isNotBlank()) append(" Reason: ${claim.adminNote}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            if (status == SuperOfferStatus.APPROVED || status == SuperOfferStatus.REFUSED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDeleteClick,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("user_delete_super_offer_${claim.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete Super Offer record",
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Delete",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuperOfferConditionsCard(
    hasEnoughGems: Boolean,
    greenGems: Int,
    step1AdDone: Boolean,
    step2InstallConfirmed: Boolean,
    step3Running: Boolean,
    step3RemainingSeconds: Int,
    step3Completed: Boolean,
    isBusy: Boolean,
    adState: RewardedAdState,
    onStartStep1Ad: () -> Unit,
    onConfirmStep2Install: () -> Unit,
    onStartStep3Timer: () -> Unit,
    onRetryClaim: () -> Unit,
) {
    val minutes = step3RemainingSeconds / 60
    val seconds = step3RemainingSeconds % 60
    val formattedTimer = String.format("%02d:%02d", minutes, seconds)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, GoldSecondary.copy(alpha = 0.65f)),
        tonalElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("super_offer_conditions_card"),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "3 Steps to Unlock +300 Coins",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (!hasEnoughGems) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "You have $greenGems/25 Green Gems. Collect ${WalletProfile.SUPER_OFFER_GEMS_REQUIRED - greenGems} more gems below to unlock these 3 steps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            // Step 1: Click Watch Ad
            ConditionStepRow(
                stepNumber = 1,
                title = "Click Watch Ad",
                subtitle = if (adState is RewardedAdState.Loading) "Loading rewarded ad…" else "Watch the full rewarded video ad and close it.",
                done = step1AdDone,
                icon = Icons.Rounded.PlayCircle,
            ) {
                Button(
                    onClick = onStartStep1Ad,
                    enabled = hasEnoughGems && !step1AdDone && !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("super_offer_step1_watch_ad"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    if (isBusy && !step1AdDone && hasEnoughGems) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (step1AdDone) "Step 1 Completed" else "Watch Ad")
                }
            }

            // Step 2: Install the app in ad
            ConditionStepRow(
                stepNumber = 2,
                title = "Install the app in ad",
                subtitle = "After viewing the featured app in the ad, tap confirm below. (Android does not auto-detect installs.)",
                done = step2InstallConfirmed,
                icon = Icons.Rounded.Download,
            ) {
                FilledTonalButton(
                    onClick = onConfirmStep2Install,
                    enabled = hasEnoughGems && step1AdDone && !step2InstallConfirmed && !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("super_offer_step2_install_confirm"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(if (step2InstallConfirmed) "Step 2 Confirmed" else "Confirm App Installed")
                }
            }

            // Step 3: Open for 2 min
            ConditionStepRow(
                stepNumber = 3,
                title = "Open for 2 min",
                subtitle = when {
                    step3Completed -> "2 minutes complete! Submitted for Admin approval (+300 Coins after review)."
                    step3Running -> "Open the installed app & return — timer sends request to Admin at 00:00."
                    else -> "Start the 2-minute timer. Admin reviews your app-open time and approves +300 Coins."
                },
                done = step3Completed,
                icon = Icons.Rounded.Timer,
            ) {
                when {
                    step3Completed -> {
                        OutlinedButton(
                            onClick = onRetryClaim,
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("super_offer_step3_retry_claim"),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Text("Send Request for Admin Approval")
                        }
                    }
                    step3Running -> {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = GoldContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = Color(0xFF7A5900),
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Sending to Admin in $formattedTimer",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color(0xFF7A5900),
                                    modifier = Modifier.testTag("super_offer_timer_text"),
                                )
                            }
                        }
                    }
                    else -> {
                        Button(
                            onClick = onStartStep3Timer,
                            enabled = hasEnoughGems && step1AdDone && step2InstallConfirmed && !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("super_offer_step3_start_timer"),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Text("Start 2-Min Timer (Admin Approval)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConditionStepRow(
    stepNumber: Int,
    title: String,
    subtitle: String,
    done: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    actionContent: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (done) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (done) EarnedGreen else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (done) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Done",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Text(
                                text = stepNumber.toString(),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (done) EarnedGreen else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            actionContent()
        }
    }
}

@Composable
private fun MathsGemGameCard(
    gamesDone: Int,
    question: MathsQuestion,
    selectedAnswer: Int?,
    answerCorrect: Boolean,
    wrongFeedback: Boolean,
    isBusy: Boolean,
    onSelectOption: (Int) -> Unit,
    onNewQuestion: () -> Unit,
    onWatchAdCompleteGame: () -> Unit,
    onClaimGemWatchAd: () -> Unit,
) {
    val readyToClaimGem = gamesDone >= WalletProfile.MATHS_GAMES_PER_GEM

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(
            1.dp,
            if (readyToClaimGem) EarnedGreen else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                    )
                    Column {
                        Text(
                            text = "Maths Gem Game",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "1 Game = 1 Ad • 3 Games = 1 Green Gem",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (!readyToClaimGem) {
                    IconButton(
                        onClick = onNewQuestion,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("maths_new_question_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "New maths question",
                        )
                    }
                }
            }

            // 3-Game progress indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(WalletProfile.MATHS_GAMES_PER_GEM) { idx ->
                    val filled = idx < gamesDone
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (filled) EarnedGreen else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            if (filled) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = "Game ${idx + 1}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (filled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (readyToClaimGem) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.5.dp, EarnedGreen.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Diamond,
                            contentDescription = "1 Green Gem",
                            tint = EarnedGreen,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = "3 / 3 Games Complete!",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "Watch a short ad to collect your +1 Green Gem.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onClaimGemWatchAd,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EarnedGreen,
                                contentColor = Color.White,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("claim_gem_watch_ad_button"),
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.PlayCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = stringResource(R.string.claim_gem_watch_ad),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            } else {
                // Active Maths Question
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = question.prompt,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp)
                            .testTag("maths_question_text"),
                    )
                }

                // 2x2 Options grid
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    question.options.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { option ->
                                val isPicked = selectedAnswer == option
                                val isRight = option == question.correctAnswer
                                val bgColor = when {
                                    isPicked && isRight -> EarnedGreen
                                    isPicked && !isRight -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.secondaryContainer
                                }
                                val fgColor = when {
                                    isPicked -> Color.White
                                    else -> MaterialTheme.colorScheme.onSecondaryContainer
                                }
                                Button(
                                    onClick = { onSelectOption(option) },
                                    enabled = !answerCorrect && !isBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = bgColor,
                                        contentColor = fgColor,
                                        disabledContainerColor = if (isRight && answerCorrect) EarnedGreen else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        disabledContentColor = if (isRight && answerCorrect) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("maths_option_$option"),
                                ) {
                                    Text(
                                        text = option.toString(),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                if (wrongFeedback) {
                    Text(
                        text = "Not quite! Try another answer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                if (answerCorrect) {
                    Button(
                        onClick = onWatchAdCompleteGame,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White,
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("maths_watch_ad_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = "Correct! Watch Ad (${gamesDone + 1}/3)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
    }
}
