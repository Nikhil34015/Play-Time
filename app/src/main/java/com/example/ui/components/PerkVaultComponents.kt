package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.AppSettings
import com.example.data.PayoutMethod
import com.example.data.PerkVaultRepository
import com.example.data.RewardIconKey
import com.example.data.RewardPerk
import com.example.data.VaultTier
import com.example.data.WalletProfile
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryDark
import com.example.ui.theme.StreakFlameGold
import java.text.NumberFormat
import java.util.Locale

fun formatPoints(points: Long): String =
    NumberFormat.getNumberInstance(Locale.US).format(points)

fun iconForRewardKey(key: RewardIconKey): ImageVector = when (key) {
    RewardIconKey.UPI -> Icons.Rounded.AccountBalanceWallet
    RewardIconKey.PLAY_CARD -> Icons.Rounded.SportsEsports
    RewardIconKey.AMAZON -> Icons.Rounded.ShoppingBag
    RewardIconKey.COFFEE -> Icons.Rounded.Coffee
    RewardIconKey.MOVIE -> Icons.Rounded.Movie
    RewardIconKey.BOOK -> Icons.Rounded.MenuBook
    RewardIconKey.GAMING -> Icons.Rounded.SportsEsports
    RewardIconKey.SPA -> Icons.Rounded.Spa
    RewardIconKey.GIFT -> Icons.Rounded.CardGiftcard
}

@Composable
fun RewardIconBadge(
    iconKey: RewardIconKey,
    modifier: Modifier = Modifier,
    sizeDp: Int = 46,
) {
    val containerColor = when (iconKey) {
        RewardIconKey.UPI -> MaterialTheme.colorScheme.primaryContainer
        RewardIconKey.PLAY_CARD -> MaterialTheme.colorScheme.surfaceContainerHigh
        RewardIconKey.AMAZON -> MaterialTheme.colorScheme.secondaryContainer
        RewardIconKey.COFFEE -> MaterialTheme.colorScheme.secondaryContainer
        RewardIconKey.MOVIE -> MaterialTheme.colorScheme.tertiaryContainer
        RewardIconKey.BOOK -> MaterialTheme.colorScheme.primaryContainer
        RewardIconKey.GAMING -> MaterialTheme.colorScheme.secondaryContainer
        RewardIconKey.SPA -> MaterialTheme.colorScheme.primaryContainer
        RewardIconKey.GIFT -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val contentColor = when (iconKey) {
        RewardIconKey.UPI -> MaterialTheme.colorScheme.onPrimaryContainer
        RewardIconKey.PLAY_CARD -> MaterialTheme.colorScheme.onSurface
        RewardIconKey.AMAZON -> MaterialTheme.colorScheme.onSecondaryContainer
        RewardIconKey.COFFEE -> MaterialTheme.colorScheme.onSecondaryContainer
        RewardIconKey.MOVIE -> MaterialTheme.colorScheme.onTertiaryContainer
        RewardIconKey.BOOK -> MaterialTheme.colorScheme.onPrimaryContainer
        RewardIconKey.GAMING -> MaterialTheme.colorScheme.onSecondaryContainer
        RewardIconKey.SPA -> MaterialTheme.colorScheme.onPrimaryContainer
        RewardIconKey.GIFT -> MaterialTheme.colorScheme.onTertiaryContainer
    }

    val customDrawableRes = when (iconKey) {
        RewardIconKey.UPI -> R.drawable.ic_reward_upi
        RewardIconKey.PLAY_CARD -> R.drawable.ic_reward_google_play
        RewardIconKey.AMAZON -> R.drawable.ic_reward_amazon
        else -> null
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        modifier = modifier.size(sizeDp.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (customDrawableRes != null) {
                Image(
                    painter = painterResource(id = customDrawableRes),
                    contentDescription = null,
                    modifier = Modifier.size((sizeDp * 0.60f).dp),
                )
            } else {
                Icon(
                    imageVector = iconForRewardKey(iconKey),
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size((sizeDp * 0.52f).dp),
                )
            }
        }
    }
}

@Composable
fun VaultPointsCard(
    wallet: WalletProfile,
    modifier: Modifier = Modifier,
) {
    val animatedBalance by animateIntAsState(
        targetValue = wallet.pointsBalance.toInt(),
        animationSpec = spring(stiffness = 280f),
        label = "points_balance_anim",
    )
    val tier = wallet.currentTier()
    val nextPoints = tier.nextTierPoints
    val tierProgress = if (nextPoints == null) {
        1f
    } else {
        val span = (nextPoints - tier.minLifetimePoints).coerceAtLeast(1L)
        ((wallet.lifetimeEarned - tier.minLifetimePoints).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_vault_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            EmeraldPrimaryDark.copy(alpha = 0.92f),
                            EmeraldPrimary.copy(alpha = 0.84f),
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stars,
                            contentDescription = null,
                            tint = StreakFlameGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = tier.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                    }
                }
                Text(
                    text = "${formatPoints(wallet.lifetimeEarned)} Lifetime",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.82f),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.vault_balance_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.80f),
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = formatPoints(animatedBalance.toLong()),
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.points_suffix),
                        style = MaterialTheme.typography.titleLarge,
                        color = StreakFlameGold,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                    progress = { tierProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = StreakFlameGold,
                    trackColor = Color.White.copy(alpha = 0.22f),
                )
                val nextLabel = if (nextPoints == null) {
                    "Maximum Obsidian tier unlocked"
                } else {
                    val remaining = (nextPoints - wallet.lifetimeEarned).coerceAtLeast(0L)
                    val nextTierName = when (tier) {
                        VaultTier.BRONZE -> VaultTier.SILVER.label
                        VaultTier.SILVER -> VaultTier.GOLD.label
                        VaultTier.GOLD -> VaultTier.OBSIDIAN.label
                        VaultTier.OBSIDIAN -> VaultTier.OBSIDIAN.label
                    }
                    "${formatPoints(remaining)} Coins to $nextTierName"
                }
                Text(
                    text = nextLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                )
            }
        }
    }
}

@Composable
fun DailyCheckInCard(
    wallet: WalletProfile,
    todayIso: String,
    yesterdayIso: String,
    isBusy: Boolean,
    onClaimCheckIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val checkedInToday = wallet.lastCheckInDate == todayIso
    val effectiveStreak = when (wallet.lastCheckInDate) {
        todayIso, yesterdayIso -> wallet.currentStreak
        else -> 0L
    }
    val nextDayStreak = if (checkedInToday) effectiveStreak else effectiveStreak + 1L
    val nextBonus = 25L + minOf((nextDayStreak - 1L).coerceAtLeast(0L), 6L) * 5L

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth(),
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.daily_checkin_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (effectiveStreak > 0L) {
                                "$effectiveStreak-day active streak • Best: ${wallet.bestStreak}"
                            } else {
                                "Start a streak for growing daily rewards"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // 7-day streak progress strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val activeDots = ((effectiveStreak % 7L).let {
                    if (effectiveStreak > 0L && it == 0L) 7L else it
                }).toInt()
                for (day in 1..7) {
                    val filled = day <= activeDots
                    val bonusForDay = 25 + (day - 1) * 5
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (filled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (filled) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else {
                                    Text(
                                        text = "+$bonusForDay",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        Text(
                            text = "D$day",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (filled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }

            if (checkedInToday) {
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
                            text = stringResource(R.string.checked_in_today),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            } else {
                Button(
                    onClick = onClaimCheckIn,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("claim_daily_checkin_button"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.claim_daily_bonus, nextBonus.toInt()),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
fun CelebrationDialog(
    title: String,
    pointsSpent: Long,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_reward_celebration),
                    contentDescription = stringResource(R.string.cd_celebration_artwork),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(MaterialTheme.shapes.large),
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "REWARD UNLOCKED",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "You redeemed ${formatPoints(pointsSpent)} Coins from your vault. Enjoy your well-earned reward!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("celebration_done_button"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(
                        text = "Awesome!",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsSheet(
    currentName: String,
    userEmail: String?,
    onSaveName: (String) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    var nameInput by remember(currentName) { mutableStateOf(currentName) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Vault Profile",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!userEmail.isNullOrBlank()) {
                Text(
                    text = "Signed in as $userEmail",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedTextField(
                value = nameInput,
                onValueChange = { if (it.length <= 60) nameInput = it },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_name_input"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sign_out_button"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(stringResource(R.string.sign_out))
                }
                Button(
                    onClick = {
                        val trimmed = nameInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onSaveName(trimmed)
                            onDismiss()
                        }
                    },
                    enabled = nameInput.trim().isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_profile_name_button"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text("Save Name")
                }
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text("Close")
            }
        }
    }
}

@Composable
fun RedeemDestinationDialog(
    reward: RewardPerk,
    defaultEmail: String?,
    isBusy: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val iconKey = reward.parsedIconKey()
    val method = when (iconKey) {
        RewardIconKey.UPI -> PayoutMethod.UPI
        RewardIconKey.PLAY_CARD -> PayoutMethod.PLAY_CARD
        RewardIconKey.AMAZON -> PayoutMethod.AMAZON
        else -> PayoutMethod.OTHER
    }

    val initialInput = when (method) {
        PayoutMethod.PLAY_CARD, PayoutMethod.AMAZON -> defaultEmail.orEmpty()
        else -> ""
    }
    var destinationInput by remember(reward.id, method) { mutableStateOf(initialInput) }
    var touched by remember(reward.id) { mutableStateOf(false) }

    val trimmed = destinationInput.trim()
    val isValid = PerkVaultRepository.isValidDestination(method, trimmed)
    val showError = touched && !isValid

    val rupeesEstimate = (reward.pointsCost / AppSettings.COINS_PER_RUPEE)
        .coerceIn(0L, AppSettings.MAX_PAYOUT_RUPEES)

    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RewardIconBadge(iconKey = iconKey, sizeDp = 48)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = reward.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (rupeesEstimate > 0L) {
                                "${formatPoints(reward.pointsCost)} Coins • ₹$rupeesEstimate value"
                            } else {
                                "${formatPoints(reward.pointsCost)} Coins"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                val promptText = when (method) {
                    PayoutMethod.UPI -> "Enter the UPI ID where you want to receive your payout."
                    PayoutMethod.PLAY_CARD -> "Enter the email address where your Google Play redeem code will be sent."
                    PayoutMethod.AMAZON -> "Enter the email address where your Amazon Gift Card voucher will be sent."
                    PayoutMethod.OTHER -> "Optional note for this reward redemption."
                }
                Text(
                    text = promptText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = destinationInput,
                    onValueChange = {
                        if (it.length <= 120) {
                            destinationInput = it
                            touched = true
                        }
                    },
                    label = {
                        Text(
                            when (method) {
                                PayoutMethod.UPI -> "UPI ID (Required)"
                                PayoutMethod.PLAY_CARD, PayoutMethod.AMAZON -> "Email Address (Required)"
                                PayoutMethod.OTHER -> "Note (Optional)"
                            }
                        )
                    },
                    placeholder = {
                        Text(
                            when (method) {
                                PayoutMethod.UPI -> "example@upi"
                                PayoutMethod.PLAY_CARD, PayoutMethod.AMAZON -> "you@gmail.com"
                                PayoutMethod.OTHER -> "Personal reward note"
                            }
                        )
                    },
                    isError = showError,
                    supportingText = if (showError) {
                        {
                            Text(
                                when (method) {
                                    PayoutMethod.UPI -> "Enter a valid UPI ID (e.g., name@okaxis)"
                                    PayoutMethod.PLAY_CARD, PayoutMethod.AMAZON -> "Enter a valid email address"
                                    PayoutMethod.OTHER -> ""
                                }
                            )
                        }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = when (method) {
                            PayoutMethod.PLAY_CARD, PayoutMethod.AMAZON -> KeyboardType.Email
                            else -> KeyboardType.Text
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("redeem_destination_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("cancel_redeem_destination_button"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            touched = true
                            if (isValid) {
                                onConfirm(trimmed)
                            }
                        },
                        enabled = !isBusy && isValid,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("confirm_redeem_destination_button"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text("Confirm")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InviteFriendsCard(
    wallet: WalletProfile,
    isBusy: Boolean,
    onApplyCode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val myCode = wallet.effectiveReferralCode()
    var friendCodeInput by remember { mutableStateOf("") }
    var codeCopied by remember { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(42.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Redeem,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Invite & Earn +300 Coins",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Get +300 Coins when your friend withdraws their first reward!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "YOUR INVITE CODE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                        )
                        Text(
                            text = myCode,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.testTag("user_referral_code_text"),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Play Time Invite Code", myCode))
                                codeCopied = true
                            },
                            modifier = Modifier.testTag("copy_referral_code_button"),
                        ) {
                            Icon(
                                imageVector = if (codeCopied) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                                contentDescription = "Copy invite code",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        IconButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Join Play Time & earn UPI, Google Play & Amazon rewards! Use my invite code $myCode before your first withdrawal!"
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Play Time Invite Code"))
                            },
                            modifier = Modifier.testTag("share_referral_code_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share invite code",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Invited Rewards",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${wallet.referralCount} friends",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Referral Bonus",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                        )
                        Text(
                            text = "+${formatPoints(wallet.referralBonusEarned)} Coins",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            if (wallet.referredBy.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = friendCodeInput,
                        onValueChange = { if (it.length <= 24) friendCodeInput = it.uppercase() },
                        label = { Text("Have a friend's code?") },
                        placeholder = { Text("PT-XXXXXX") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("referral_code_input"),
                    )
                    FilledTonalButton(
                        onClick = {
                            val code = friendCodeInput.trim()
                            if (code.isNotEmpty()) {
                                onApplyCode(code)
                            }
                        },
                        enabled = !isBusy && friendCodeInput.trim().length >= 4,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("apply_referral_code_button"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text("Apply")
                    }
                }
            } else {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (wallet.referralRewarded) {
                            "Referral bonus unlocked! Your friend received +300 Coins on your first withdrawal."
                        } else {
                            "Friend invite linked! Make your first reward withdrawal to unlock +300 Coins for your friend."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
    }
}

