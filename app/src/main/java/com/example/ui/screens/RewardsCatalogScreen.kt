package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.BannerAdSlot
import com.example.data.AppSettings
import com.example.data.RewardCategory
import com.example.data.RewardIconKey
import com.example.data.RewardPerk
import com.example.data.WalletProfile
import com.example.ui.UiState
import com.example.ui.components.RedeemDestinationDialog
import com.example.ui.components.RewardIconBadge
import com.example.ui.components.formatPoints
import com.example.ui.components.iconForRewardKey

private enum class RewardFilter(val label: String) {
    ALL("All"),
    UPI("UPI"),
    PLAY_CARD("Google Play"),
    AMAZON("Amazon"),
    UNLOCKED("Unlocked"),
    PERSONAL("Personal"),
}

@Composable
fun RewardsCatalogScreen(
    walletState: UiState<WalletProfile?>,
    rewardsState: UiState<List<RewardPerk>>,
    userEmail: String?,
    isBusy: Boolean,
    onRedeemReward: (RewardPerk, String) -> Unit,
    onToggleFeatured: (RewardPerk) -> Unit,
    onCreateReward: (String, String, RewardCategory, Long, RewardIconKey, Boolean) -> Unit,
    onDeleteReward: (RewardPerk) -> Unit,
    modifier: Modifier = Modifier,
) {
    val wallet = (walletState as? UiState.Success)?.data
    val currentBalance = wallet?.pointsBalance ?: 0L
    val isSuspended = wallet?.isRestricted() == true
    var selectedFilter by remember { mutableStateOf(RewardFilter.ALL) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var pendingRedeemReward by remember { mutableStateOf<RewardPerk?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateSheet = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.create_reward)) },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.testTag("add_reward_fab"),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (rewardsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    ErrorStateCard(
                        message = rewardsState.message,
                        modifier = Modifier.padding(24.dp),
                    )
                }
                is UiState.Success -> {
                    val rewards = rewardsState.data
                    val upiRewards = rewards.filter { it.parsedIconKey() == RewardIconKey.UPI }.sortedBy { it.pointsCost }
                    val playRewards = rewards.filter { it.parsedIconKey() == RewardIconKey.PLAY_CARD }.sortedBy { it.pointsCost }
                    val amazonRewards = rewards.filter { it.parsedIconKey() == RewardIconKey.AMAZON }.sortedBy { it.pointsCost }
                    val personalRewards = rewards.filter {
                        val icon = it.parsedIconKey()
                        icon != RewardIconKey.UPI && icon != RewardIconKey.PLAY_CARD && icon != RewardIconKey.AMAZON
                    }

                    val filtered = when (selectedFilter) {
                        RewardFilter.ALL -> rewards
                        RewardFilter.UPI -> upiRewards
                        RewardFilter.PLAY_CARD -> playRewards
                        RewardFilter.AMAZON -> amazonRewards
                        RewardFilter.UNLOCKED -> rewards.filter { currentBalance >= it.pointsCost }
                        RewardFilter.PERSONAL -> personalRewards
                    }

                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 16.dp,
                            bottom = 96.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = "Rewards Vault",
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = "Separate UPI, Google Play & Amazon options • Max ₹250",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = "${formatPoints(currentBalance)} Coins",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }

                        item {
                            BannerAdSlot(tag = "banner_ad_rewards")
                        }

                        item {
                            PayoutMethodSelectorRow(
                                selectedFilter = selectedFilter,
                                upiCount = upiRewards.size,
                                playCount = playRewards.size,
                                amazonCount = amazonRewards.size,
                                onSelectMethod = { methodFilter ->
                                    selectedFilter = if (selectedFilter == methodFilter) {
                                        RewardFilter.ALL
                                    } else {
                                        methodFilter
                                    }
                                },
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                RewardFilter.entries.forEach { filter ->
                                    val leadingRes = when (filter) {
                                        RewardFilter.UPI -> R.drawable.ic_reward_upi
                                        RewardFilter.PLAY_CARD -> R.drawable.ic_reward_google_play
                                        RewardFilter.AMAZON -> R.drawable.ic_reward_amazon
                                        else -> null
                                    }
                                    FilterChip(
                                        selected = selectedFilter == filter,
                                        onClick = { selectedFilter = filter },
                                        leadingIcon = if (leadingRes != null) {
                                            {
                                                Image(
                                                    painter = painterResource(id = leadingRes),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        label = { Text(filter.label) },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("reward_filter_${filter.name.lowercase()}"),
                                    )
                                }
                            }
                        }

                        if (selectedFilter == RewardFilter.UPI ||
                            selectedFilter == RewardFilter.PLAY_CARD ||
                            selectedFilter == RewardFilter.AMAZON
                        ) {
                            item {
                                PayoutMethodBannerCard(filter = selectedFilter)
                            }
                        }

                        if (filtered.isEmpty()) {
                            item {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_reward_celebration),
                                            contentDescription = stringResource(R.string.cd_celebration_artwork),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(150.dp)
                                                .clip(MaterialTheme.shapes.medium),
                                        )
                                        Text(
                                            text = "No matching rewards yet",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "Complete daily quests to unlock rewards or tap \"New Reward\" to add your own wishlist treat.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        } else if (selectedFilter == RewardFilter.ALL) {
                            if (upiRewards.isNotEmpty()) {
                                item {
                                    RewardSectionHeader(
                                        title = "UPI Payout Options",
                                        subtitle = "Instant UPI vouchers • ₹10 to ₹250",
                                        drawableRes = R.drawable.ic_reward_upi,
                                    )
                                }
                                items(upiRewards, key = { it.id }) { reward ->
                                    RewardPerkCard(
                                        reward = reward,
                                        currentBalance = currentBalance,
                                        isBusy = isBusy || isSuspended,
                                        onRedeem = { pendingRedeemReward = reward },
                                        onToggleFeatured = { onToggleFeatured(reward) },
                                        onDelete = { onDeleteReward(reward) },
                                    )
                                }
                            }
                            if (playRewards.isNotEmpty()) {
                                item {
                                    RewardSectionHeader(
                                        title = "Google Play Card Options",
                                        subtitle = "Play Store redeem codes • ₹10 to ₹250",
                                        drawableRes = R.drawable.ic_reward_google_play,
                                    )
                                }
                                items(playRewards, key = { it.id }) { reward ->
                                    RewardPerkCard(
                                        reward = reward,
                                        currentBalance = currentBalance,
                                        isBusy = isBusy || isSuspended,
                                        onRedeem = { pendingRedeemReward = reward },
                                        onToggleFeatured = { onToggleFeatured(reward) },
                                        onDelete = { onDeleteReward(reward) },
                                    )
                                }
                            }
                            if (amazonRewards.isNotEmpty()) {
                                item {
                                    RewardSectionHeader(
                                        title = "Amazon Gift Card Options",
                                        subtitle = "Amazon Pay gift cards • ₹10 to ₹250",
                                        drawableRes = R.drawable.ic_reward_amazon,
                                    )
                                }
                                items(amazonRewards, key = { it.id }) { reward ->
                                    RewardPerkCard(
                                        reward = reward,
                                        currentBalance = currentBalance,
                                        isBusy = isBusy || isSuspended,
                                        onRedeem = { pendingRedeemReward = reward },
                                        onToggleFeatured = { onToggleFeatured(reward) },
                                        onDelete = { onDeleteReward(reward) },
                                    )
                                }
                            }
                            if (personalRewards.isNotEmpty()) {
                                item {
                                    RewardSectionHeader(
                                        title = "Personal Vault Treats",
                                        subtitle = "Custom self-rewards & milestones",
                                        drawableRes = null,
                                    )
                                }
                                items(personalRewards, key = { it.id }) { reward ->
                                    RewardPerkCard(
                                        reward = reward,
                                        currentBalance = currentBalance,
                                        isBusy = isBusy || isSuspended,
                                        onRedeem = { pendingRedeemReward = reward },
                                        onToggleFeatured = { onToggleFeatured(reward) },
                                        onDelete = { onDeleteReward(reward) },
                                    )
                                }
                            }
                        } else {
                            items(filtered, key = { it.id }) { reward ->
                                RewardPerkCard(
                                    reward = reward,
                                    currentBalance = currentBalance,
                                    isBusy = isBusy || isSuspended,
                                    onRedeem = { pendingRedeemReward = reward },
                                    onToggleFeatured = { onToggleFeatured(reward) },
                                    onDelete = { onDeleteReward(reward) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val targetReward = pendingRedeemReward
    if (targetReward != null) {
        RedeemDestinationDialog(
            reward = targetReward,
            defaultEmail = userEmail,
            isBusy = isBusy,
            onConfirm = { destination ->
                onRedeemReward(targetReward, destination)
                pendingRedeemReward = null
            },
            onDismiss = { pendingRedeemReward = null },
        )
    }

    if (showCreateSheet) {
        val defaultIcon = when (selectedFilter) {
            RewardFilter.UPI -> RewardIconKey.UPI
            RewardFilter.PLAY_CARD -> RewardIconKey.PLAY_CARD
            RewardFilter.AMAZON -> RewardIconKey.AMAZON
            else -> RewardIconKey.GIFT
        }
        CreateRewardSheet(
            initialIconKey = defaultIcon,
            onDismiss = { showCreateSheet = false },
            onCreate = { title, desc, category, cost, iconKey, featured ->
                onCreateReward(title, desc, category, cost, iconKey, featured)
                showCreateSheet = false
            },
        )
    }
}

@Composable
private fun RewardPerkCard(
    reward: RewardPerk,
    currentBalance: Long,
    isBusy: Boolean,
    onRedeem: () -> Unit,
    onToggleFeatured: () -> Unit,
    onDelete: () -> Unit,
) {
    val unlocked = currentBalance >= reward.pointsCost
    val progress = (currentBalance.toFloat() / reward.pointsCost.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (unlocked) 3.dp else 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RewardIconBadge(iconKey = reward.parsedIconKey(), sizeDp = 50)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = reward.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${reward.parsedCategory().displayName} • Redeemed ${reward.redeemedCount}x",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onToggleFeatured,
                    modifier = Modifier.testTag("feature_reward_${reward.id}"),
                ) {
                    Icon(
                        imageVector = if (reward.featured) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = stringResource(R.string.cd_toggle_featured),
                        tint = if (reward.featured) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_reward_${reward.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_reward),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (reward.description.isNotBlank()) {
                Text(
                    text = reward.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${formatPoints(reward.pointsCost)} Coins",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (unlocked) {
                    Button(
                        onClick = onRedeem,
                        enabled = !isBusy,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("redeem_reward_${reward.id}"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(stringResource(R.string.redeem_now))
                    }
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Need ${formatPoints(reward.pointsCost - currentBalance)} more",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PayoutMethodSelectorRow(
    selectedFilter: RewardFilter,
    upiCount: Int,
    playCount: Int,
    amazonCount: Int,
    onSelectMethod: (RewardFilter) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PayoutMethodOptionCard(
            title = "UPI",
            subtitle = "$upiCount tiers",
            iconKey = RewardIconKey.UPI,
            selected = selectedFilter == RewardFilter.UPI,
            onClick = { onSelectMethod(RewardFilter.UPI) },
            modifier = Modifier
                .weight(1f)
                .testTag("reward_option_upi"),
        )
        PayoutMethodOptionCard(
            title = "Google Play",
            subtitle = "$playCount tiers",
            iconKey = RewardIconKey.PLAY_CARD,
            selected = selectedFilter == RewardFilter.PLAY_CARD,
            onClick = { onSelectMethod(RewardFilter.PLAY_CARD) },
            modifier = Modifier
                .weight(1f)
                .testTag("reward_option_play"),
        )
        PayoutMethodOptionCard(
            title = "Amazon",
            subtitle = "$amazonCount tiers",
            iconKey = RewardIconKey.AMAZON,
            selected = selectedFilter == RewardFilter.AMAZON,
            onClick = { onSelectMethod(RewardFilter.AMAZON) },
            modifier = Modifier
                .weight(1f)
                .testTag("reward_option_amazon"),
        )
    }
}

@Composable
private fun PayoutMethodOptionCard(
    title: String,
    subtitle: String,
    iconKey: RewardIconKey,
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
        border = if (selected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            RewardIconBadge(iconKey = iconKey, sizeDp = 42)
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PayoutMethodBannerCard(filter: RewardFilter) {
    val (iconKey, title, subtitle) = when (filter) {
        RewardFilter.UPI -> Triple(
            RewardIconKey.UPI,
            "UPI Payout Option",
            "1,200 Coins = ₹10 • Max ₹250 (30,000 Coins)",
        )
        RewardFilter.PLAY_CARD -> Triple(
            RewardIconKey.PLAY_CARD,
            "Google Play Card Option",
            "1,200 Coins = ₹10 • Max ₹250 (30,000 Coins)",
        )
        else -> Triple(
            RewardIconKey.AMAZON,
            "Amazon Gift Card Option",
            "1,200 Coins = ₹10 • Max ₹250 (30,000 Coins)",
        )
    }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RewardIconBadge(iconKey = iconKey, sizeDp = 44)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f),
                )
            }
        }
    }
}

@Composable
private fun RewardSectionHeader(
    title: String,
    subtitle: String,
    @DrawableRes drawableRes: Int?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (drawableRes != null) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateRewardSheet(
    initialIconKey: RewardIconKey = RewardIconKey.GIFT,
    onDismiss: () -> Unit,
    onCreate: (String, String, RewardCategory, Long, RewardIconKey, Boolean) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(RewardCategory.TREAT) }
    var selectedIcon by remember(initialIconKey) { mutableStateOf(initialIconKey) }
    var costText by remember { mutableStateOf("1200") }
    var featured by remember { mutableStateOf(true) }

    val parsedCost = costText.toLongOrNull()?.takeIf { it in 1L..AppSettings.MAX_PAYOUT_COINS }
    val canSubmit = title.trim().isNotEmpty() && parsedCost != null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Add Personal Reward",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 80) title = it },
                label = { Text("Reward title") },
                placeholder = { Text("e.g., Sunday Brunch Out") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reward_title_input"),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 200) description = it },
                label = { Text("Short note (optional)") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reward_desc_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Icon & Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RewardIconKey.entries.forEach { key ->
                        val drawableRes = when (key) {
                            RewardIconKey.UPI -> R.drawable.ic_reward_upi
                            RewardIconKey.PLAY_CARD -> R.drawable.ic_reward_google_play
                            RewardIconKey.AMAZON -> R.drawable.ic_reward_amazon
                            else -> null
                        }
                        FilterChip(
                            selected = selectedIcon == key,
                            onClick = { selectedIcon = key },
                            leadingIcon = {
                                if (drawableRes != null) {
                                    Image(
                                        painter = painterResource(id = drawableRes),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = iconForRewardKey(key),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            },
                            label = { Text(key.label) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RewardCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category.displayName) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = costText,
                onValueChange = { input ->
                    if (input.all { it.isDigit() } && input.length <= 5) {
                        costText = input
                    }
                },
                label = { Text("Coins required (1 – 30,000 • ₹250 max)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reward_cost_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Pin as Next Goal on Home",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Switch(
                    checked = featured,
                    onCheckedChange = { featured = it },
                )
            }

            Button(
                onClick = {
                    val cost = parsedCost ?: return@Button
                    onCreate(title.trim(), description.trim(), selectedCategory, cost, selectedIcon, featured)
                },
                enabled = canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_create_reward_button"),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text("Save Reward")
            }
        }
    }
}
