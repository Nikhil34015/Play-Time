package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ads.SponsoredAdDialog
import com.example.data.PerkVaultRepository
import com.example.data.WalletProfile
import com.example.ui.UiState
import com.example.ui.components.formatPoints
import com.example.ui.theme.CoralTertiary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryDark
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.StreakFlameGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// Mean = 130 / 8 = 16.25 coins/spin → 20 spins ≈ 325 coins
private val spinSlices = listOf(10L, 15L, 18L, 12L, 25L, 14L, 20L, 16L)

// Mean = 163 / 10 = 16.30 coins/card → 20 cards ≈ 326 coins
// Combined 20 spins + 20 scratch cards avg ≈ 651 coins (600–700 target)
private val scratchPrizePool = listOf(10L, 12L, 14L, 15L, 16L, 16L, 18L, 18L, 20L, 24L)

enum class BonusMode {
    SPIN,
    SCRATCH,
}

// 6 x 3 = 18 scratch grid cells; 8 / 18 = 44.4% (right inside 40–50% reveal target)
private const val SCRATCH_GRID_COLS = 6
private const val SCRATCH_GRID_ROWS = 3
private const val SCRATCH_TOTAL_CELLS = SCRATCH_GRID_COLS * SCRATCH_GRID_ROWS
private const val SCRATCH_REVEAL_CELLS = 8
private const val AUTO_AD_DELAY_MS = 450L

private data class PendingAdReward(
    val mode: BonusMode,
    val points: Long,
)

@Composable
fun BonusArcadeScreen(
    walletState: UiState<WalletProfile?>,
    selectedMode: BonusMode,
    onSelectMode: (BonusMode) -> Unit,
    isBusy: Boolean,
    onClaimDailySpin: (Long) -> Unit,
    onClaimScratchCard: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val todayIso = PerkVaultRepository.currentIsoDate()

    var pendingSpinPrize by remember { mutableStateOf<Long?>(null) }
    var lastClaimedSpinPrize by remember { mutableStateOf<Long?>(null) }

    var scratchCardGeneration by remember { mutableIntStateOf(0) }
    var pendingScratchPrize by remember(scratchCardGeneration) {
        mutableStateOf(scratchPrizePool[Random.nextInt(scratchPrizePool.size)])
    }
    var scratchRevealed by remember(scratchCardGeneration) { mutableStateOf(false) }
    var scratchClaimed by remember(scratchCardGeneration) { mutableStateOf(false) }

    var activeSponsoredAd by remember { mutableStateOf<PendingAdReward?>(null) }
    var adErrorMessage by remember { mutableStateOf<String?>(null) }
    var adNoticeMessage by remember { mutableStateOf<String?>(null) }
    var pendingAutoAd by remember { mutableStateOf<PendingAdReward?>(null) }
    val currentSelectedMode by rememberUpdatedState(selectedMode)
    val isWaitingForAd = activeSponsoredAd != null

    val resetAttemptFor: (BonusMode, String?, String?) -> Unit = { mode, notice, error ->
        activeSponsoredAd = null
        pendingAutoAd = null
        adNoticeMessage = notice
        adErrorMessage = error
        when (mode) {
            BonusMode.SPIN -> {
                pendingSpinPrize = null
            }
            BonusMode.SCRATCH -> {
                scratchCardGeneration++
            }
        }
    }

    val launchRewardedAdFor: (PendingAdReward) -> Unit = { request ->
        if (activeSponsoredAd == null) {
            adErrorMessage = null
            adNoticeMessage = null
            activeSponsoredAd = request
        }
    }

    LaunchedEffect(pendingAutoAd) {
        val request = pendingAutoAd ?: return@LaunchedEffect
        delay(AUTO_AD_DELAY_MS)
        pendingAutoAd = null
        if (request.mode == currentSelectedMode && activeSponsoredAd == null) {
            launchRewardedAdFor(request)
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
                val usedSpins = wallet.usedSpinsToday(todayIso)
                val remainingSpins = wallet.remainingSpinsToday(todayIso)
                val remainingScratches = wallet.remainingScratchCardsToday(todayIso)
                val usedScratches = wallet.usedScratchCardsToday(todayIso)

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (selectedMode == BonusMode.SPIN) "Spin Wheel" else "Scratch Cards",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    text = if (selectedMode == BonusMode.SPIN) {
                                        "20 Daily Spins • Ad opens when wheel stops, coins auto-add"
                                    } else {
                                        "20 Daily Scratch Cards • Ad opens at 44% scratch, coins auto-add"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = "${formatPoints(wallet.pointsBalance)} Coins",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }

                    if (wallet.isRestricted()) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (wallet.banned) {
                                        "Account banned by admin. Daily spins and scratch cards are disabled."
                                    } else {
                                        "Account paused by admin. Daily spins and scratch cards are temporarily disabled."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            BonusModeSelectorCard(
                                title = "Spin Wheel",
                                subtitle = "$remainingSpins / 20 left",
                                icon = Icons.Rounded.Casino,
                                selected = selectedMode == BonusMode.SPIN,
                                onClick = { onSelectMode(BonusMode.SPIN) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("bonus_mode_spin"),
                            )
                            BonusModeSelectorCard(
                                title = "Scratch Card",
                                subtitle = "$remainingScratches / 20 left",
                                icon = Icons.Rounded.Style,
                                selected = selectedMode == BonusMode.SCRATCH,
                                onClick = { onSelectMode(BonusMode.SCRATCH) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("bonus_mode_scratch"),
                            )
                        }
                    }

                    if (adNoticeMessage != null) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = GoldContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = adNoticeMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldPrimaryDark,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }

                    if (adErrorMessage != null) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = adErrorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }

                    if (selectedMode == BonusMode.SPIN) {
                        item {
                            DailySpinWheelCard(
                                usedToday = usedSpins,
                                remainingToday = remainingSpins,
                                isBusy = isBusy || isWaitingForAd || wallet.isRestricted(),
                                pendingClaimPoints = pendingSpinPrize,
                                lastClaimedPoints = lastClaimedSpinPrize,
                                onSpinStopped = { prize ->
                                    lastClaimedSpinPrize = null
                                    adNoticeMessage = null
                                    adErrorMessage = null
                                    pendingSpinPrize = prize
                                    pendingAutoAd = PendingAdReward(BonusMode.SPIN, prize)
                                },
                                onClaimClick = { prize ->
                                    pendingAutoAd = null
                                    launchRewardedAdFor(PendingAdReward(BonusMode.SPIN, prize))
                                },
                            )
                        }
                    } else {
                        item {
                            DailyScratchCardSection(
                                cardGeneration = scratchCardGeneration,
                                pendingPrize = pendingScratchPrize,
                                isRevealed = scratchRevealed,
                                claimedThisCard = scratchClaimed,
                                usedToday = usedScratches,
                                remainingToday = remainingScratches,
                                isBusy = isBusy || isWaitingForAd || wallet.isRestricted(),
                                onReveal = {
                                    adNoticeMessage = null
                                    adErrorMessage = null
                                    scratchRevealed = true
                                    pendingAutoAd = PendingAdReward(BonusMode.SCRATCH, pendingScratchPrize)
                                },
                                onClaimClick = { prize ->
                                    pendingAutoAd = null
                                    launchRewardedAdFor(PendingAdReward(BonusMode.SCRATCH, prize))
                                },
                                onNextCard = {
                                    pendingAutoAd = null
                                    adNoticeMessage = null
                                    adErrorMessage = null
                                    scratchCardGeneration++
                                },
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(8.dp)) }
                }
            }
        }
    }

    val adRequest = activeSponsoredAd
    if (adRequest != null) {
        SponsoredAdDialog(
            title = if (adRequest.mode == BonusMode.SPIN) "Spin Reward Ad" else "Scratch Card Ad",
            rewardLabel = "+${adRequest.points} Coins",
            onCompleted = {
                activeSponsoredAd = null
                adErrorMessage = null
                when (adRequest.mode) {
                    BonusMode.SPIN -> {
                        pendingSpinPrize = null
                        lastClaimedSpinPrize = adRequest.points
                        onClaimDailySpin(adRequest.points)
                    }
                    BonusMode.SCRATCH -> {
                        scratchClaimed = true
                        onClaimScratchCard(adRequest.points)
                    }
                }
            },
            onDismissedEarly = {
                val action = if (adRequest.mode == BonusMode.SPIN) "spin" else "scratch"
                resetAttemptFor(
                    adRequest.mode,
                    "Ad closed early. Please $action again to earn coins.",
                    null,
                )
            },
        )
    }
}

@Composable
private fun BonusModeSelectorCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        tonalElevation = if (selected) 4.dp else 1.dp,
        border = androidx.compose.foundation.BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun DailySpinWheelCard(
    usedToday: Int,
    remainingToday: Int,
    isBusy: Boolean,
    pendingClaimPoints: Long?,
    lastClaimedPoints: Long?,
    onSpinStopped: (Long) -> Unit,
    onClaimClick: (Long) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    val textMeasurer = rememberTextMeasurer()

    val sliceColors = remember {
        listOf(
            EmeraldPrimary,
            GoldSecondary,
            EmeraldPrimaryDark,
            CoralTertiary,
            StreakFlameGold,
            EmeraldPrimary,
            GoldSecondary,
            CoralTertiary,
        )
    }

    val startSpin = {
        if (!isSpinning && !isBusy && pendingClaimPoints == null && remainingToday > 0) {
            isSpinning = true
            scope.launch {
                val targetIndex = Random.nextInt(spinSlices.size)
                val sweep = 360f / spinSlices.size
                val currentTurns = (rotation.value / 360f).toInt()
                val jitter = (Random.nextFloat() - 0.5f) * (sweep * 0.45f)
                val targetAngle = (currentTurns + 6) * 360f + (360f - targetIndex * sweep) + jitter
                rotation.animateTo(
                    targetValue = targetAngle,
                    animationSpec = tween(
                        durationMillis = 2800,
                        easing = CubicBezierEasing(0.12f, 0.85f, 0.18f, 1.0f),
                    ),
                )
                val prize = spinSlices[targetIndex]
                isSpinning = false
                onSpinStopped(prize)
            }
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Casino,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "20 Daily Bonus Spins",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Win +10 to +25 Coins • Avg ~325 from 20 spins",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (remainingToday > 0) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                ) {
                    Text(
                        text = "$remainingToday / 20 left",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (remainingToday > 0) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (usedToday.toFloat() / WalletProfile.MAX_DAILY_SPINS.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )

            // Wheel + Pointer
            Box(
                modifier = Modifier
                    .widthIn(max = 260.dp)
                    .fillMaxWidth(0.76f)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val diameter = minOf(size.width, size.height)
                    val outerRadius = diameter / 2f - 10.dp.toPx()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val sweep = 360f / spinSlices.size
                    val rot = rotation.value

                    // Outer gold rim
                    drawCircle(
                        color = GoldContainer,
                        radius = outerRadius + 8.dp.toPx(),
                        center = center,
                    )
                    drawCircle(
                        color = GoldSecondary,
                        radius = outerRadius + 8.dp.toPx(),
                        center = center,
                        style = Stroke(width = 4.dp.toPx()),
                    )

                    val arcTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
                    val arcSize = Size(outerRadius * 2f, outerRadius * 2f)

                    spinSlices.forEachIndexed { index, points ->
                        val startAngle = index * sweep - 90f - (sweep / 2f) + rot
                        drawArc(
                            color = sliceColors[index % sliceColors.size],
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = arcTopLeft,
                            size = arcSize,
                        )
                        drawArc(
                            color = Color.White.copy(alpha = 0.35f),
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )

                        // Label along slice bisector
                        val midRad = ((index * sweep - 90f + rot) * PI / 180.0)
                        val labelRadius = outerRadius * 0.66f
                        val lx = center.x + (labelRadius * cos(midRad)).toFloat()
                        val ly = center.y + (labelRadius * sin(midRad)).toFloat()
                        val measured = textMeasurer.measure(
                            text = "+$points",
                            style = TextStyle(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White,
                            ),
                        )
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                x = lx - measured.size.width / 2f,
                                y = ly - measured.size.height / 2f,
                            ),
                        )
                    }

                    // Center hub
                    drawCircle(
                        color = Color.White,
                        radius = 24.dp.toPx(),
                        center = center,
                    )
                    drawCircle(
                        color = EmeraldPrimaryDark,
                        radius = 20.dp.toPx(),
                        center = center,
                    )

                    // Top pointer triangle
                    val pointerY = center.y - outerRadius - 6.dp.toPx()
                    val pointerPath = Path().apply {
                        moveTo(center.x, pointerY + 18.dp.toPx())
                        lineTo(center.x - 11.dp.toPx(), pointerY - 4.dp.toPx())
                        lineTo(center.x + 11.dp.toPx(), pointerY - 4.dp.toPx())
                        close()
                    }
                    drawPath(path = pointerPath, color = CoralTertiary)
                }

                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = StreakFlameGold,
                    modifier = Modifier.size(20.dp),
                )
            }

            AnimatedVisibility(visible = pendingClaimPoints != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = GoldContainer,
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "You Won +${pendingClaimPoints ?: 0} Coins!",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldPrimaryDark,
                        )
                        Text(
                            text = "Ad opens automatically — watch full ad to add coins to wallet.",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            AnimatedVisibility(visible = pendingClaimPoints == null && lastClaimedPoints != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "+${lastClaimedPoints ?: 0} Coins added to wallet! ($remainingToday left)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }

            when {
                pendingClaimPoints != null -> {
                    Button(
                        onClick = { onClaimClick(pendingClaimPoints) },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("spin_claim_button"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldSecondary,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Claim +$pendingClaimPoints Coins (Watch Ad)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
                remainingToday <= 0 -> {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.spin_claimed_today),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
                else -> {
                    Button(
                        onClick = startSpin,
                        enabled = !isSpinning && !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("spin_wheel_button"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Casino,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isSpinning) {
                                "Spinning…"
                            } else {
                                "${stringResource(R.string.spin_now)} ($remainingToday left)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyScratchCardSection(
    cardGeneration: Int,
    pendingPrize: Long,
    isRevealed: Boolean,
    claimedThisCard: Boolean,
    usedToday: Int,
    remainingToday: Int,
    isBusy: Boolean,
    onReveal: () -> Unit,
    onClaimClick: (Long) -> Unit,
    onNextCard: () -> Unit,
) {
    val scratchPoints = remember(cardGeneration) { mutableStateListOf<Offset>() }
    val hitCells = remember(cardGeneration) { mutableStateListOf<Int>() }
    val textMeasurer = rememberTextMeasurer()

    val showUnwrapped = claimedThisCard || isRevealed
    val foilAlpha by animateFloatAsState(
        targetValue = if (showUnwrapped) 0f else 1f,
        animationSpec = tween(durationMillis = 320),
        label = "scratch_foil_alpha",
    )

    val triggerReveal = {
        if (!claimedThisCard && !isRevealed && !isBusy && remainingToday > 0) {
            onReveal()
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Style,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "20 Daily Scratch Cards",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Win +10 to +24 Coins • Avg ~326 from 20 cards",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (remainingToday > 0) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                ) {
                    Text(
                        text = "$remainingToday / 20 left",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (remainingToday > 0) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (usedToday.toFloat() / WalletProfile.MAX_DAILY_SCRATCH_CARDS.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )

            if (remainingToday <= 0 && !claimedThisCard) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = "All 20 Scratch Cards Used Today!",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "20 fresh scratch cards unlock tomorrow at midnight.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                // Interactive Scratch-to-Reveal Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(MaterialTheme.shapes.large)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(GoldContainer, Color(0xFFFFF8E1))
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    // Prize layer underneath foil
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = EmeraldPrimary.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = "INSTANT BONUS",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldPrimaryDark,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                        Text(
                            text = "+$pendingPrize Coins",
                            style = MaterialTheme.typography.displayMedium,
                            color = EmeraldPrimaryDark,
                        )
                        Text(
                            text = when {
                                claimedThisCard -> "Added to your Play Time wallet!"
                                isRevealed -> "Ad opens automatically — coins auto-add after ad"
                                else -> "Scratch 44% to start ad automatically"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }

                    // Scratchable Foil Overlay
                    if (foilAlpha > 0.01f) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(foilAlpha)
                                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                .pointerInput(cardGeneration, claimedThisCard, isRevealed) {
                                    if (claimedThisCard || isRevealed) return@pointerInput
                                    fun registerPoint(offset: Offset) {
                                        scratchPoints.add(offset)
                                        val col = ((offset.x / size.width.coerceAtLeast(1)) * SCRATCH_GRID_COLS).toInt().coerceIn(0, SCRATCH_GRID_COLS - 1)
                                        val row = ((offset.y / size.height.coerceAtLeast(1)) * SCRATCH_GRID_ROWS).toInt().coerceIn(0, SCRATCH_GRID_ROWS - 1)
                                        val cell = row * SCRATCH_GRID_COLS + col
                                        if (cell !in hitCells) {
                                            hitCells.add(cell)
                                            if (hitCells.size >= SCRATCH_REVEAL_CELLS) {
                                                triggerReveal()
                                            }
                                        }
                                    }

                                    detectDragGestures(
                                        onDragStart = { start -> registerPoint(start) },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            registerPoint(change.position)
                                        },
                                    )
                                }
                                .pointerInput(cardGeneration, claimedThisCard, isRevealed) {
                                    if (claimedThisCard || isRevealed) return@pointerInput
                                    detectTapGestures { offset ->
                                        scratchPoints.add(offset)
                                        val col = ((offset.x / size.width.coerceAtLeast(1)) * SCRATCH_GRID_COLS).toInt().coerceIn(0, SCRATCH_GRID_COLS - 1)
                                        val row = ((offset.y / size.height.coerceAtLeast(1)) * SCRATCH_GRID_ROWS).toInt().coerceIn(0, SCRATCH_GRID_ROWS - 1)
                                        val cell = row * SCRATCH_GRID_COLS + col
                                        if (cell !in hitCells) {
                                            hitCells.add(cell)
                                            if (hitCells.size >= SCRATCH_REVEAL_CELLS) {
                                                triggerReveal()
                                            }
                                        }
                                    }
                                },
                        ) {
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(EmeraldPrimaryDark, EmeraldPrimary, GoldSecondary),
                                )
                            )

                            // Diagonal subtle foil sheen lines
                            val step = 36.dp.toPx()
                            var x = -size.height
                            while (x < size.width + size.height) {
                                drawLine(
                                    color = Color.White.copy(alpha = 0.12f),
                                    start = Offset(x, 0f),
                                    end = Offset(x + size.height, size.height),
                                    strokeWidth = 8.dp.toPx(),
                                )
                                x += step
                            }

                            val promptResult = textMeasurer.measure(
                                text = "SCRATCH HERE",
                                style = TextStyle(
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = Color.White,
                                    letterSpacing = 1.5.sp,
                                ),
                            )
                            drawText(
                                textLayoutResult = promptResult,
                                topLeft = Offset(
                                    x = (size.width - promptResult.size.width) / 2f,
                                    y = (size.height - promptResult.size.height) / 2f - 10.dp.toPx(),
                                ),
                            )

                            val subResult = textMeasurer.measure(
                                text = "Swipe to reveal +10 to +24 Coins",
                                style = TextStyle(
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = Color.White.copy(alpha = 0.85f),
                                ),
                            )
                            drawText(
                                textLayoutResult = subResult,
                                topLeft = Offset(
                                    x = (size.width - subResult.size.width) / 2f,
                                    y = (size.height - subResult.size.height) / 2f + 16.dp.toPx(),
                                ),
                            )

                            // Erase scratched regions
                            val brushRadius = 30.dp.toPx()
                            for (i in scratchPoints.indices) {
                                val pt = scratchPoints[i]
                                drawCircle(
                                    color = Color.Transparent,
                                    radius = brushRadius,
                                    center = pt,
                                    blendMode = BlendMode.Clear,
                                )
                                if (i > 0) {
                                    val prev = scratchPoints[i - 1]
                                    if ((pt - prev).getDistance() < 110f) {
                                        drawLine(
                                            color = Color.Transparent,
                                            start = prev,
                                            end = pt,
                                            strokeWidth = brushRadius * 2f,
                                            cap = StrokeCap.Round,
                                            blendMode = BlendMode.Clear,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                when {
                    claimedThisCard -> {
                        if (remainingToday > 0) {
                            Button(
                                onClick = onNextCard,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("next_scratch_card_button"),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${stringResource(R.string.scratch_next_card)} ($remainingToday left)",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        } else {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "That was your 20th card today! Come back tomorrow for 20 more.",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                    }
                    isRevealed -> {
                        Button(
                            onClick = { onClaimClick(pendingPrize) },
                            enabled = !isBusy && remainingToday > 0,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("scratch_claim_button"),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldSecondary,
                                contentColor = Color.White,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Claim +$pendingPrize Coins (Watch Ad)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                    else -> {
                        val scratchPercent = ((hitCells.size * 100) / SCRATCH_TOTAL_CELLS).coerceIn(0, 100)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Scratched: $scratchPercent%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "Ad starts automatically at 44%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (hitCells.size.toFloat() / SCRATCH_REVEAL_CELLS.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape),
                                color = GoldSecondary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            )
                            FilledTonalButton(
                                onClick = triggerReveal,
                                enabled = !isBusy && remainingToday > 0,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("quick_scratch_button"),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.scratch_quick_reveal),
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
