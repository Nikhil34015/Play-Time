package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PayoutMethod
import com.example.data.PayoutRecord
import com.example.data.PayoutStatus
import com.example.data.PointTransaction
import com.example.data.TransactionType
import com.example.data.WalletProfile
import com.example.ui.UiState
import com.example.ui.components.RewardIconBadge
import com.example.ui.components.formatPoints
import com.example.ui.theme.EarnedGreen
import com.example.ui.theme.RedeemedAmber
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private enum class ActivityTab(val label: String) {
    REWARDS("My Rewards"),
    LEDGER("Coin Ledger"),
}

@Composable
fun ActivityLedgerScreen(
    walletState: UiState<WalletProfile?>,
    transactionsState: UiState<List<PointTransaction>>,
    userPayoutsState: UiState<List<PayoutRecord>>,
    onDeletePayout: (PayoutRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(ActivityTab.REWARDS) }
    var selectedPayoutFilter by remember { mutableStateOf<PayoutStatus?>(null) }
    var selectedType by remember { mutableStateOf<TransactionType?>(null) }
    var deleteTarget by remember { mutableStateOf<PayoutRecord?>(null) }
    val wallet = (walletState as? UiState.Success)?.data
    val payouts = (userPayoutsState as? UiState.Success)?.data.orEmpty()
    val context = LocalContext.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        when (transactionsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                ErrorStateCard(
                    message = transactionsState.message,
                    modifier = Modifier.padding(24.dp),
                )
            }
            is UiState.Success -> {
                val allTransactions = transactionsState.data
                val filteredTx = if (selectedType == null) {
                    allTransactions
                } else {
                    allTransactions.filter { it.parsedType() == selectedType }
                }

                val filteredPayouts = if (selectedPayoutFilter == null) {
                    payouts
                } else {
                    payouts.filter { it.parsedStatus() == selectedPayoutFilter }
                }

                val pendingCount = payouts.count { it.parsedStatus() == PayoutStatus.PENDING }
                val successCount = payouts.count { it.parsedStatus() == PayoutStatus.COMPLETED }
                val refusedCount = payouts.count { it.parsedStatus() == PayoutStatus.CANCELLED }

                val totalEarned = allTransactions
                    .filter { it.pointsDelta > 0L }
                    .sumOf { it.pointsDelta }
                val totalRedeemed = allTransactions
                    .filter { it.pointsDelta < 0L }
                    .sumOf { -it.pointsDelta }

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "History & Rewards",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Track Pending, Success redeem codes & Refused payouts",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StatSummaryTile(
                                label = "Pending",
                                value = pendingCount.toString(),
                                modifier = Modifier.weight(1f),
                            )
                            StatSummaryTile(
                                label = "Success",
                                value = successCount.toString(),
                                modifier = Modifier.weight(1f),
                            )
                            StatSummaryTile(
                                label = "Refused",
                                value = refusedCount.toString(),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FilterChip(
                                selected = selectedTab == ActivityTab.REWARDS,
                                onClick = { selectedTab = ActivityTab.REWARDS },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.CardGiftcard,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = { Text("My Rewards (${payouts.size})") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("history_tab_rewards"),
                            )
                            FilterChip(
                                selected = selectedTab == ActivityTab.LEDGER,
                                onClick = { selectedTab = ActivityTab.LEDGER },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = { Text("Coin Ledger") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("history_tab_ledger"),
                            )
                        }
                    }

                    if (selectedTab == ActivityTab.REWARDS) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = selectedPayoutFilter == null,
                                    onClick = { selectedPayoutFilter = null },
                                    label = { Text("All (${payouts.size})") },
                                    modifier = Modifier.height(48.dp),
                                )
                                FilterChip(
                                    selected = selectedPayoutFilter == PayoutStatus.PENDING,
                                    onClick = {
                                        selectedPayoutFilter = if (selectedPayoutFilter == PayoutStatus.PENDING) null else PayoutStatus.PENDING
                                    },
                                    label = { Text("Pending ($pendingCount)") },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("user_payout_filter_pending"),
                                )
                                FilterChip(
                                    selected = selectedPayoutFilter == PayoutStatus.COMPLETED,
                                    onClick = {
                                        selectedPayoutFilter = if (selectedPayoutFilter == PayoutStatus.COMPLETED) null else PayoutStatus.COMPLETED
                                    },
                                    label = { Text("Success ($successCount)") },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("user_payout_filter_success"),
                                )
                                FilterChip(
                                    selected = selectedPayoutFilter == PayoutStatus.CANCELLED,
                                    onClick = {
                                        selectedPayoutFilter = if (selectedPayoutFilter == PayoutStatus.CANCELLED) null else PayoutStatus.CANCELLED
                                    },
                                    label = { Text("Refused ($refusedCount)") },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("user_payout_filter_refused"),
                                )
                            }
                        }

                        when (userPayoutsState) {
                            is UiState.Loading -> {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }
                            is UiState.Error -> {
                                item { ErrorStateCard(message = userPayoutsState.message) }
                            }
                            is UiState.Success -> {
                                if (filteredPayouts.isEmpty()) {
                                    item {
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
                                                    imageVector = Icons.Rounded.CardGiftcard,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(36.dp),
                                                )
                                                Text(
                                                    text = "No redemptions yet",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = "Redeem UPI, Google Play, or Amazon rewards to track Pending, Success codes, or Refused updates here.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    items(filteredPayouts, key = { it.id }) { payout ->
                                        UserPayoutStatusCard(
                                            payout = payout,
                                            onCopyCode = { code ->
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                clipboard?.setPrimaryClip(ClipData.newPlainText("Reward Code", code))
                                            },
                                            onDeleteClick = { deleteTarget = payout },
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                StatSummaryTile(
                                    label = "Earned",
                                    value = "+${formatPoints(wallet?.lifetimeEarned ?: totalEarned)}",
                                    modifier = Modifier.weight(1f),
                                )
                                StatSummaryTile(
                                    label = "Redeemed",
                                    value = formatPoints(totalRedeemed),
                                    modifier = Modifier.weight(1f),
                                )
                                StatSummaryTile(
                                    label = "Best Streak",
                                    value = "${wallet?.bestStreak ?: 0}d",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = selectedType == null,
                                    onClick = { selectedType = null },
                                    label = { Text("All") },
                                    modifier = Modifier.height(48.dp),
                                )
                                FilterChip(
                                    selected = selectedType == TransactionType.EARN,
                                    onClick = {
                                        selectedType = if (selectedType == TransactionType.EARN) null else TransactionType.EARN
                                    },
                                    label = { Text("Quests") },
                                    modifier = Modifier.height(48.dp),
                                )
                                FilterChip(
                                    selected = selectedType == TransactionType.CHECKIN,
                                    onClick = {
                                        selectedType = if (selectedType == TransactionType.CHECKIN) null else TransactionType.CHECKIN
                                    },
                                    label = { Text("Check-Ins") },
                                    modifier = Modifier.height(48.dp),
                                )
                                FilterChip(
                                    selected = selectedType == TransactionType.SPIN,
                                    onClick = {
                                        selectedType = if (selectedType == TransactionType.SPIN) null else TransactionType.SPIN
                                    },
                                    label = { Text("Spin") },
                                    modifier = Modifier.height(48.dp),
                                )
                                FilterChip(
                                    selected = selectedType == TransactionType.SCRATCH,
                                    onClick = {
                                        selectedType = if (selectedType == TransactionType.SCRATCH) null else TransactionType.SCRATCH
                                    },
                                    label = { Text("Scratch") },
                                    modifier = Modifier.height(48.dp),
                                )
                                FilterChip(
                                    selected = selectedType == TransactionType.SUPER_OFFER,
                                    onClick = {
                                        selectedType = if (selectedType == TransactionType.SUPER_OFFER) null else TransactionType.SUPER_OFFER
                                    },
                                    label = { Text("Super Offer") },
                                    modifier = Modifier.height(48.dp),
                                )
                                FilterChip(
                                    selected = selectedType == TransactionType.REDEEM,
                                    onClick = {
                                        selectedType = if (selectedType == TransactionType.REDEEM) null else TransactionType.REDEEM
                                    },
                                    label = { Text("Redeemed") },
                                    modifier = Modifier.height(48.dp),
                                )
                                FilterChip(
                                    selected = selectedType == TransactionType.ADMIN_ADJUST,
                                    onClick = {
                                        selectedType = if (selectedType == TransactionType.ADMIN_ADJUST) null else TransactionType.ADMIN_ADJUST
                                    },
                                    label = { Text("Admin / Refund") },
                                    modifier = Modifier.height(48.dp),
                                )
                            }
                        }

                        if (filteredTx.isEmpty()) {
                            item {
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
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(36.dp),
                                        )
                                        Text(
                                            text = "No activity yet",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "Claim your daily check-in or complete a quest to see your ledger update in real time.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        } else {
                            items(filteredTx, key = { it.id }) { tx ->
                                TransactionRow(transaction = tx)
                            }
                        }
                    }
                }
            }
        }
    }

    val pendingDelete = deleteTarget
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete payment record?") },
            text = {
                Text(
                    "Remove \"${pendingDelete.rewardTitle}\" (${pendingDelete.parsedStatus().label}) from your history? This cannot be undone."
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteTarget = null },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("user_delete_payout_cancel"),
                ) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePayout(pendingDelete)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("user_delete_payout_confirm"),
                ) {
                    Text("Delete")
                }
            },
        )
    }
}

@Composable
private fun UserPayoutStatusCard(
    payout: PayoutRecord,
    onCopyCode: (String) -> Unit,
    onDeleteClick: () -> Unit,
) {
    val status = payout.parsedStatus()
    val method = payout.parsedMethod()
    var copied by remember(payout.id, payout.redeemCode) { mutableStateOf(false) }

    val statusBg = when (status) {
        PayoutStatus.PENDING -> MaterialTheme.colorScheme.secondaryContainer
        PayoutStatus.COMPLETED -> MaterialTheme.colorScheme.primaryContainer
        PayoutStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer
    }
    val statusFg = when (status) {
        PayoutStatus.PENDING -> RedeemedAmber
        PayoutStatus.COMPLETED -> EarnedGreen
        PayoutStatus.CANCELLED -> MaterialTheme.colorScheme.error
    }
    val statusIcon = when (status) {
        PayoutStatus.PENDING -> Icons.Rounded.Schedule
        PayoutStatus.COMPLETED -> Icons.Rounded.CheckCircle
        PayoutStatus.CANCELLED -> Icons.Rounded.Cancel
    }

    val dateFormatter = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }
    val timestamp = payout.createdAt ?: Timestamp.now()
    val formattedTime = remember(timestamp.seconds) {
        dateFormatter.format(timestamp.toDate())
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(
            width = 1.dp,
            color = when (status) {
                PayoutStatus.COMPLETED -> EarnedGreen.copy(alpha = 0.45f)
                PayoutStatus.CANCELLED -> MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                PayoutStatus.PENDING -> MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("user_payout_card_${payout.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RewardIconBadge(iconKey = payout.parsedIconKey(), sizeDp = 46)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = payout.rewardTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${method.label} • $formattedTime",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (payout.payoutDestination.isNotBlank()) {
                        Text(
                            text = if (method == PayoutMethod.UPI) {
                                "UPI: ${payout.payoutDestination}"
                            } else {
                                "To: ${payout.payoutDestination}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (payout.rupeesValue > 0L) {
                        Text(
                            text = "₹${payout.rupeesValue}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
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
                                modifier = Modifier.testTag("user_payout_status_${payout.id}"),
                            )
                        }
                    }
                }
            }

            // Show Success Redeem Code with Copy button
            if (status == PayoutStatus.COMPLETED && payout.redeemCode.isNotBlank()) {
                val codeLabel = when (method) {
                    PayoutMethod.PLAY_CARD -> "GOOGLE PLAY REDEEM CODE"
                    PayoutMethod.AMAZON -> "AMAZON GIFT CARD CODE"
                    PayoutMethod.UPI -> "UPI PAYMENT REF / UTR"
                    PayoutMethod.OTHER -> "REWARD CODE"
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, EarnedGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = codeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            )
                            Text(
                                text = payout.redeemCode,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.testTag("user_payout_code_${payout.id}"),
                            )
                        }
                        IconButton(
                            onClick = {
                                onCopyCode(payout.redeemCode)
                                copied = true
                            },
                            modifier = Modifier.testTag("user_copy_code_${payout.id}"),
                        ) {
                            Icon(
                                imageVector = if (copied) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                                contentDescription = "Copy redeem code",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            } else if (status == PayoutStatus.COMPLETED) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Approved & Paid! Reward delivered to your account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            } else if (status == PayoutStatus.CANCELLED) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (payout.refunded) {
                                "Request Refused • ${formatPoints(payout.pointsSpent)} Coins Refunded!"
                            } else {
                                "Request Refused by Admin"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        if (payout.adminNote.isNotBlank()) {
                            Text(
                                text = payout.adminNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Pending admin approval • Code/payment will appear here once approved.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (status == PayoutStatus.COMPLETED || status == PayoutStatus.CANCELLED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDeleteClick,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("user_delete_payout_${payout.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete payment record",
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Delete history",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatSummaryTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TransactionRow(transaction: PointTransaction) {
    val isPositive = transaction.pointsDelta > 0L
    val type = transaction.parsedType()
    val icon = when (type) {
        TransactionType.CHECKIN -> Icons.Rounded.LocalFireDepartment
        TransactionType.SPIN -> Icons.Rounded.Casino
        TransactionType.SCRATCH -> Icons.Rounded.Style
        TransactionType.SUPER_OFFER -> Icons.Rounded.Diamond
        TransactionType.EARN -> Icons.Rounded.ArrowUpward
        TransactionType.REDEEM -> Icons.Rounded.ArrowDownward
        TransactionType.ADMIN_ADJUST -> if (isPositive) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward
    }
    val iconTint = if (isPositive) EarnedGreen else RedeemedAmber
    val badgeBg = if (isPositive) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }

    val dateFormatter = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }
    val timestamp = transaction.createdAt ?: Timestamp.now()
    val formattedTime = remember(timestamp.seconds) {
        dateFormatter.format(timestamp.toDate())
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = badgeBg,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${type.label} • $formattedTime",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = if (isPositive) {
                    "+${formatPoints(transaction.pointsDelta)}"
                } else {
                    formatPoints(transaction.pointsDelta)
                },
                style = MaterialTheme.typography.titleMedium,
                color = iconTint,
            )
        }
    }
}
