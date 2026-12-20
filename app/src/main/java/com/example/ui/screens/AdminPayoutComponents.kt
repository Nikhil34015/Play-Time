package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.ui.theme.AdminEmeraldContainer
import com.example.ui.theme.AdminGoldContainer
import com.example.ui.theme.AdminNeonEmerald
import com.example.ui.theme.AdminObsidianBg
import com.example.ui.theme.AdminSteelSurface
import com.example.ui.theme.AdminTextPrimary
import com.example.ui.theme.AdminTextSecondary
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Composable
internal fun AdminApprovePayoutDialog(
    payout: PayoutRecord,
    isBusy: Boolean,
    onCopyDestination: (String) -> Unit,
    onConfirm: (redeemCode: String, adminNote: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val parsedMethod = payout.parsedMethod()
    val requiresCode = parsedMethod == PayoutMethod.PLAY_CARD || parsedMethod == PayoutMethod.AMAZON

    var redeemCode by remember(payout.id) { mutableStateOf("") }
    var adminNote by remember(payout.id) { mutableStateOf("") }

    val trimmedCode = redeemCode.trim()
    val canApprove = !isBusy && (!requiresCode || trimmedCode.isNotEmpty())

    val destLabel = when (parsedMethod) {
        PayoutMethod.UPI -> "UPI ID"
        PayoutMethod.PLAY_CARD, PayoutMethod.AMAZON -> "DELIVERY EMAIL"
        PayoutMethod.OTHER -> "DESTINATION"
    }

    val codeLabel = when (parsedMethod) {
        PayoutMethod.PLAY_CARD -> "Google Play Redeem Code *"
        PayoutMethod.AMAZON -> "Amazon Gift Card Code *"
        PayoutMethod.UPI -> "UTR / Payment Ref (Optional)"
        PayoutMethod.OTHER -> "Redeem Code / Ref (Optional)"
    }

    val codePlaceholder = when (parsedMethod) {
        PayoutMethod.PLAY_CARD -> "e.g. ABCD-EFGH-IJKL-MNOP"
        PayoutMethod.AMAZON -> "e.g. AQ2X-9B7KLM-P4N8"
        PayoutMethod.UPI -> "e.g. 431298765432"
        PayoutMethod.OTHER -> "Optional code or ref"
    }

    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = AdminCarbonSurface,
            border = BorderStroke(1.5.dp, AdminNeonEmerald.copy(alpha = 0.65f)),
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
                    RewardIconBadge(iconKey = payout.parsedIconKey(), sizeDp = 44)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Approve & Pay",
                            style = MaterialTheme.typography.titleLarge,
                            color = AdminNeonEmerald,
                        )
                        Text(
                            text = "${payout.rewardTitle} • ₹${payout.rupeesValue}",
                            style = MaterialTheme.typography.bodySmall,
                            color = AdminTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Text(
                    text = "${payout.userDisplayName} • ${payout.userEmail.orEmpty().ifBlank { payout.userId.take(10) }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (payout.payoutDestination.isNotBlank()) {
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
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                    color = AdminTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { onCopyDestination(payout.payoutDestination) },
                                modifier = Modifier.testTag("admin_approve_copy_dest"),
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

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AdminNeonEmerald,
                    unfocusedBorderColor = AdminBorderGlow,
                    focusedTextColor = AdminTextPrimary,
                    unfocusedTextColor = AdminTextPrimary,
                    focusedLabelColor = AdminNeonEmerald,
                    unfocusedLabelColor = AdminTextSecondary,
                )

                OutlinedTextField(
                    value = redeemCode,
                    onValueChange = { if (it.length <= 120) redeemCode = it },
                    label = { Text(codeLabel) },
                    placeholder = { Text(codePlaceholder) },
                    singleLine = true,
                    isError = requiresCode && trimmedCode.isEmpty(),
                    supportingText = {
                        Text(
                            text = if (requiresCode) {
                                "Code directly delivered to user's My Rewards screen."
                            } else {
                                "Optional payment ref shown to user on Success."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminTextSecondary,
                        )
                    },
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_approve_code_input"),
                )

                OutlinedTextField(
                    value = adminNote,
                    onValueChange = { if (it.length <= 160) adminNote = it },
                    label = { Text("Note for User (Optional)") },
                    placeholder = { Text("e.g. Paid via Play Time Admin") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_approve_note_input"),
                )

                Text(
                    text = "Approving clears this request from Pending and marks it Success for the user.",
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminCyberGold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, AdminBorderGlow),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_approve_cancel_button"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text("Back")
                    }
                    Button(
                        onClick = { onConfirm(trimmedCode, adminNote.trim()) },
                        enabled = canApprove,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdminNeonEmerald,
                            contentColor = AdminObsidianBg,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_approve_confirm_button"),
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
        }
    }
}

@Composable
internal fun AdminRefusePayoutDialog(
    payout: PayoutRecord,
    isBusy: Boolean,
    onConfirm: (reason: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var reasonText by remember(payout.id) { mutableStateOf("") }

    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = AdminCarbonSurface,
            border = BorderStroke(1.5.dp, AdminCrimson.copy(alpha = 0.65f)),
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
                    Icon(
                        imageVector = Icons.Rounded.ReportProblem,
                        contentDescription = null,
                        tint = AdminCrimson,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = "Refuse Payout",
                        style = MaterialTheme.typography.titleLarge,
                        color = AdminCrimson,
                    )
                }

                Text(
                    text = "${payout.rewardTitle} (₹${payout.rupeesValue} / ${formatPoints(payout.pointsSpent)} Coins) for ${payout.userDisplayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminTextPrimary,
                )

                OutlinedTextField(
                    value = reasonText,
                    onValueChange = { if (it.length <= 160) reasonText = it },
                    label = { Text("Refusal Reason (Optional)") },
                    placeholder = { Text("e.g. Invalid UPI ID or suspicious activity") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AdminCrimson,
                        unfocusedBorderColor = AdminBorderGlow,
                        focusedTextColor = AdminTextPrimary,
                        unfocusedTextColor = AdminTextPrimary,
                        focusedLabelColor = AdminCrimson,
                        unfocusedLabelColor = AdminTextSecondary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_refuse_reason_input"),
                )

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = AdminSteelSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "The user will see \"Refused\". This request moves to the Compose tab where you can refund points, transfer coins, freeze, or ban the account.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminTextSecondary,
                        modifier = Modifier.padding(10.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, AdminBorderGlow),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_refuse_cancel_button"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text("Back")
                    }
                    Button(
                        onClick = { onConfirm(reasonText.trim()) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdminCrimson,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_refuse_confirm_button"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text("Refuse", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminBanConfirmDialog(
    displayName: String,
    isCurrentlyBanned: Boolean,
    isBusy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val accent = if (isCurrentlyBanned) AdminNeonEmerald else AdminCrimson
    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = AdminCarbonSurface,
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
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
                    Icon(
                        imageVector = if (isCurrentlyBanned) Icons.Rounded.VerifiedUser else Icons.Rounded.Gavel,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = if (isCurrentlyBanned) "Unban Account?" else "Ban Account?",
                        style = MaterialTheme.typography.titleLarge,
                        color = accent,
                    )
                }

                Text(
                    text = if (isCurrentlyBanned) {
                        "Restore $displayName's access so they can spin, scratch, and redeem rewards again."
                    } else {
                        "Permanently ban $displayName. Their account will be frozen and blocked from earning or withdrawing rewards."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminTextSecondary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, AdminBorderGlow),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_ban_cancel_button"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = onConfirm,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = if (isCurrentlyBanned) AdminObsidianBg else Color.White,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_ban_confirm_button"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = if (isCurrentlyBanned) AdminObsidianBg else Color.White,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(if (isCurrentlyBanned) "Unban User" else "Ban User")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminDeleteConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isBusy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = AdminCarbonSurface,
            border = BorderStroke(1.5.dp, AdminCrimson.copy(alpha = 0.75f)),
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
                    Icon(
                        imageVector = Icons.Rounded.DeleteForever,
                        contentDescription = null,
                        tint = AdminCrimson,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = AdminCrimson,
                    )
                }

                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminTextSecondary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, AdminBorderGlow),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_delete_cancel_button"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = onConfirm,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdminCrimson,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_delete_confirm_button"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(confirmLabel, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminComposeSection(
    currentUser: FirebaseUser?,
    repository: PerkVaultRepository,
    onAuthConnected: () -> Unit,
    onAuthError: (String) -> Unit,
) {
    if (currentUser == null) {
        AdminAuthRequiredCard(
            title = "Compose Queue",
            subtitle = "Connect your verified Google Admin account to review refused payouts, refund points, freeze accounts, or ban users.",
            icon = Icons.Rounded.Gavel,
            onAuthConnected = onAuthConnected,
            onAuthError = onAuthError,
        )
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var actionBusyKey by remember { mutableStateOf<String?>(null) }
    var noticeMsg by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var coinTransferTarget by remember { mutableStateOf<WalletProfile?>(null) }
    var banTarget by remember { mutableStateOf<WalletProfile?>(null) }
    var deletePayoutTarget by remember { mutableStateOf<PayoutRecord?>(null) }
    var deleteUserTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    val payoutsState by remember(currentUser.uid) {
        repository.observeAllPayouts()
            .map<List<PayoutRecord>, UiState<List<PayoutRecord>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(
                    UiState.Error(
                        error.localizedMessage ?: "Only verified admin Google accounts can access Compose."
                    )
                )
            }
    }.collectAsStateWithLifecycle(initialValue = UiState.Loading)

    val usersState by remember(currentUser.uid) {
        repository.observeAllUsers()
            .map<List<WalletProfile>, Map<String, WalletProfile>> { list -> list.associateBy { it.userId } }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyMap())
            }
    }.collectAsStateWithLifecycle(initialValue = emptyMap())

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        when (val state = payoutsState) {
            is UiState.Loading -> AdminLoadingBox()
            is UiState.Error -> AdminErrorBox(title = "Unable to load Compose Queue", message = state.message)
            is UiState.Success -> {
                val refusedPayouts = state.data.filter { it.parsedStatus() == PayoutStatus.CANCELLED }
                val unrefundedCount = refusedPayouts.count { !it.refunded }
                val refundedCount = refusedPayouts.count { it.refunded }
                val totalRefusedRupees = refusedPayouts.sumOf { it.rupeesValue }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PayoutSummaryTile(
                        label = "Refused",
                        value = refusedPayouts.size.toString(),
                        containerColor = AdminCrimsonContainer,
                        contentColor = AdminCrimson,
                        borderColor = AdminCrimson.copy(alpha = 0.45f),
                        modifier = Modifier.weight(1f),
                    )
                    PayoutSummaryTile(
                        label = "To Refund",
                        value = unrefundedCount.toString(),
                        containerColor = AdminGoldContainer,
                        contentColor = AdminCyberGold,
                        borderColor = AdminCyberGold.copy(alpha = 0.45f),
                        modifier = Modifier.weight(1f),
                    )
                    PayoutSummaryTile(
                        label = "Refunded",
                        value = refundedCount.toString(),
                        containerColor = AdminEmeraldContainer,
                        contentColor = AdminNeonEmerald,
                        borderColor = AdminNeonEmerald.copy(alpha = 0.45f),
                        modifier = Modifier.weight(1f),
                    )
                    PayoutSummaryTile(
                        label = "Value ₹",
                        value = "₹$totalRefusedRupees",
                        containerColor = AdminSteelSurface,
                        contentColor = AdminTextPrimary,
                        borderColor = AdminBorderGlow,
                        modifier = Modifier.weight(1f),
                    )
                }

                AnimatedVisibility(visible = noticeMsg != null) {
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
                                text = noticeMsg.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFA7F3D0),
                            )
                        }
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
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("admin_compose_search_clear"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = AdminTextSecondary,
                                )
                            }
                        }
                    },
                    placeholder = { Text("Search user name, email, UPI, reward, or UID") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AdminElectricCyan,
                        unfocusedBorderColor = AdminBorderGlow,
                        focusedTextColor = AdminTextPrimary,
                        unfocusedTextColor = AdminTextPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_compose_search_input"),
                )

                val q = searchQuery.trim().lowercase()
                val filteredRefused = if (q.isEmpty()) {
                    refusedPayouts
                } else {
                    refusedPayouts.filter { p ->
                        p.userDisplayName.lowercase().contains(q) ||
                            p.userEmail.orEmpty().lowercase().contains(q) ||
                            p.payoutDestination.lowercase().contains(q) ||
                            p.rewardTitle.lowercase().contains(q) ||
                            p.userId.lowercase().contains(q)
                    }
                }

                if (filteredRefused.isEmpty()) {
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
                                imageVector = Icons.Rounded.Gavel,
                                contentDescription = null,
                                tint = AdminElectricCyan,
                                modifier = Modifier.size(32.dp),
                            )
                            Text(
                                text = if (q.isEmpty()) "Compose Queue is Clear" else "No matching refused entries",
                                style = MaterialTheme.typography.titleMedium,
                                color = AdminTextPrimary,
                            )
                            Text(
                                text = if (q.isEmpty()) {
                                    "When you refuse a pending payout request, it lands here so you can refund points, transfer coins, freeze, ban, or delete the user."
                                } else {
                                    "Try another name, email, UPI ID, or clear the search filter."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminTextSecondary,
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        filteredRefused.forEach { payout ->
                            val liveUser = usersState[payout.userId]
                            val isBusy = actionBusyKey == payout.id || actionBusyKey == payout.userId
                            AdminComposePayoutCard(
                                payout = payout,
                                userProfile = liveUser,
                                isSelf = payout.userId == currentUser.uid,
                                isBusy = isBusy,
                                onCopyDestination = { dest ->
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("Payout Destination", dest))
                                    noticeMsg = "Copied: $dest"
                                },
                                onRefund = {
                                    actionBusyKey = payout.id
                                    noticeMsg = null
                                    errorMsg = null
                                    scope.launch {
                                        val note = payout.adminNote.ifBlank { "Points refunded by admin" }
                                        repository.adminRefundCancelledPayout(payout, note)
                                            .onSuccess { refunded ->
                                                noticeMsg = "Refunded ${formatPoints(refunded)} Coins to ${payout.userDisplayName}."
                                            }
                                            .onFailure { err ->
                                                errorMsg = err.localizedMessage ?: "Failed to refund points."
                                            }
                                        actionBusyKey = null
                                    }
                                },
                                onTransferCoins = {
                                    coinTransferTarget = liveUser ?: WalletProfile(
                                        userId = payout.userId,
                                        displayName = payout.userDisplayName,
                                        userEmail = payout.userEmail,
                                    )
                                },
                                onToggleFreeze = {
                                    val target = liveUser ?: return@AdminComposePayoutCard
                                    val nextState = !target.suspended
                                    actionBusyKey = target.userId
                                    noticeMsg = null
                                    errorMsg = null
                                    scope.launch {
                                        repository.adminSetUserSuspended(target.userId, nextState)
                                            .onSuccess {
                                                noticeMsg = if (nextState) {
                                                    "${target.displayName} account frozen."
                                                } else {
                                                    "${target.displayName} account unfrozen."
                                                }
                                            }
                                            .onFailure { err ->
                                                errorMsg = err.localizedMessage ?: "Failed to update account state."
                                            }
                                        actionBusyKey = null
                                    }
                                },
                                onBanClick = {
                                    val target = liveUser ?: return@AdminComposePayoutCard
                                    banTarget = target
                                },
                                onDeleteEntryClick = {
                                    deletePayoutTarget = payout
                                },
                                onDeleteUserClick = {
                                    deleteUserTarget = payout.userId to payout.userDisplayName
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    val transferUser = coinTransferTarget
    if (transferUser != null) {
        AdminAdjustCoinsDialog(
            user = transferUser,
            isBusy = actionBusyKey == transferUser.userId,
            onConfirm = { delta, reason ->
                actionBusyKey = transferUser.userId
                noticeMsg = null
                errorMsg = null
                scope.launch {
                    repository.adminAdjustUserCoins(transferUser.userId, delta, reason)
                        .onSuccess { applied ->
                            val sign = if (applied >= 0) "+" else ""
                            noticeMsg = "Transferred $sign${formatPoints(applied)} Coins for ${transferUser.displayName}."
                            coinTransferTarget = null
                        }
                        .onFailure { err ->
                            errorMsg = err.localizedMessage ?: "Coin transfer failed."
                        }
                    actionBusyKey = null
                }
            },
            onDismiss = { coinTransferTarget = null },
        )
    }

    val pendingBan = banTarget
    if (pendingBan != null) {
        AdminBanConfirmDialog(
            displayName = pendingBan.displayName,
            isCurrentlyBanned = pendingBan.banned,
            isBusy = actionBusyKey == pendingBan.userId,
            onConfirm = {
                val nextBanned = !pendingBan.banned
                actionBusyKey = pendingBan.userId
                noticeMsg = null
                errorMsg = null
                scope.launch {
                    repository.adminSetUserBanned(pendingBan.userId, nextBanned)
                        .onSuccess {
                            noticeMsg = if (nextBanned) {
                                "${pendingBan.displayName} has been permanently banned."
                            } else {
                                "${pendingBan.displayName} has been unbanned."
                            }
                            banTarget = null
                        }
                        .onFailure { err ->
                            errorMsg = err.localizedMessage ?: "Failed to update ban status."
                        }
                    actionBusyKey = null
                }
            },
            onDismiss = { banTarget = null },
        )
    }
    val pendingDeletePayout = deletePayoutTarget
    if (pendingDeletePayout != null) {
        AdminDeleteConfirmDialog(
            title = "Delete Refused Record?",
            message = "Remove \"${pendingDeletePayout.rewardTitle}\" for ${pendingDeletePayout.userDisplayName} from Compose history? Summary counts will update automatically.",
            confirmLabel = "Delete Entry",
            isBusy = actionBusyKey == pendingDeletePayout.id,
            onConfirm = {
                actionBusyKey = pendingDeletePayout.id
                noticeMsg = null
                errorMsg = null
                scope.launch {
                    repository.adminDeletePayout(pendingDeletePayout.id)
                        .onSuccess {
                            noticeMsg = "Deleted refused entry for ${pendingDeletePayout.userDisplayName}."
                            deletePayoutTarget = null
                        }
                        .onFailure { err ->
                            errorMsg = err.localizedMessage ?: "Failed to delete entry."
                        }
                    actionBusyKey = null
                }
            },
            onDismiss = { deletePayoutTarget = null },
        )
    }

    val pendingDeleteUser = deleteUserTarget
    if (pendingDeleteUser != null) {
        val (targetUid, targetName) = pendingDeleteUser
        AdminDeleteConfirmDialog(
            title = "Delete User & History?",
            message = "Permanently delete $targetName's profile and all of their payout records so they no longer appear or count in Compose or Payouts?",
            confirmLabel = "Delete User",
            isBusy = actionBusyKey == targetUid,
            onConfirm = {
                actionBusyKey = targetUid
                noticeMsg = null
                errorMsg = null
                scope.launch {
                    repository.adminDeleteUserAndHistory(targetUid)
                        .onSuccess { removedCount ->
                            noticeMsg = "Deleted $targetName and cleared $removedCount payout record(s)."
                            deleteUserTarget = null
                        }
                        .onFailure { err ->
                            errorMsg = err.localizedMessage ?: "Failed to delete user."
                        }
                    actionBusyKey = null
                }
            },
            onDismiss = { deleteUserTarget = null },
        )
    }
}

@Composable
private fun AdminComposePayoutCard(
    payout: PayoutRecord,
    userProfile: WalletProfile?,
    isSelf: Boolean,
    isBusy: Boolean,
    onCopyDestination: (String) -> Unit,
    onRefund: () -> Unit,
    onTransferCoins: () -> Unit,
    onToggleFreeze: () -> Unit,
    onBanClick: () -> Unit,
    onDeleteEntryClick: () -> Unit,
    onDeleteUserClick: () -> Unit,
) {
    val parsedMethod = payout.parsedMethod()
    val userStatusLabel = when {
        userProfile?.banned == true -> "BANNED"
        userProfile?.suspended == true -> "FROZEN"
        userProfile != null -> "ACTIVE"
        else -> "LOADING"
    }
    val userStatusBg = when {
        userProfile?.banned == true -> AdminCrimson
        userProfile?.suspended == true -> AdminCrimsonContainer
        else -> AdminEmeraldContainer
    }
    val userStatusFg = when {
        userProfile?.banned == true -> Color.White
        userProfile?.suspended == true -> AdminCrimson
        else -> AdminNeonEmerald
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = AdminCarbonSurface,
        border = BorderStroke(1.dp, AdminCrimson.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_compose_card_${payout.id}"),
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
                RewardIconBadge(iconKey = payout.parsedIconKey(), sizeDp = 46)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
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
                    Text(
                        text = "${formatPoints(payout.pointsSpent)} Pts",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = AdminCyberGold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = AdminCrimsonContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cancel,
                                    contentDescription = null,
                                    tint = AdminCrimson,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "Refused",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AdminCrimson,
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = userStatusBg,
                        ) {
                            Text(
                                text = userStatusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = userStatusFg,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }

            if (payout.payoutDestination.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = AdminSteelSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = payout.payoutDestination,
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                            color = AdminElectricCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { onCopyDestination(payout.payoutDestination) },
                            modifier = Modifier.testTag("admin_compose_copy_dest_${payout.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy destination",
                                tint = AdminElectricCyan,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            if (payout.adminNote.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = AdminCrimsonContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Reason: ${payout.adminNote}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFECDD3),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (payout.refunded) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = AdminEmeraldContainer,
                        border = BorderStroke(1.dp, AdminNeonEmerald.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("admin_compose_refunded_badge_${payout.id}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = AdminNeonEmerald,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Points Refunded",
                                style = MaterialTheme.typography.labelLarge,
                                color = AdminNeonEmerald,
                                maxLines = 1,
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = onRefund,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdminNeonEmerald,
                            contentColor = AdminObsidianBg,
                        ),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("admin_compose_refund_${payout.id}"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = AdminObsidianBg,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Refund ${formatPoints(payout.pointsSpent)}", maxLines = 1)
                        }
                    }
                }

                FilledTonalButton(
                    onClick = onTransferCoins,
                    enabled = !isBusy,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AdminGoldContainer,
                        contentColor = AdminCyberGold,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_compose_transfer_${payout.id}"),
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
            }

            if (userProfile != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onToggleFreeze,
                        enabled = !isBusy,
                        border = BorderStroke(
                            1.dp,
                            if (userProfile.suspended) AdminNeonEmerald else AdminCyberGold,
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (userProfile.suspended) AdminNeonEmerald else AdminCyberGold,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_compose_freeze_${payout.id}"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Icon(
                            imageVector = if (userProfile.suspended) Icons.Rounded.LockOpen else Icons.Rounded.Block,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (userProfile.suspended) "Unfreeze" else "Freeze", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onBanClick,
                        enabled = !isBusy,
                        border = BorderStroke(
                            1.dp,
                            if (userProfile.banned) AdminNeonEmerald else AdminCrimson,
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (userProfile.banned) AdminNeonEmerald else AdminCrimson,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_compose_ban_${payout.id}"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Icon(
                            imageVector = if (userProfile.banned) Icons.Rounded.VerifiedUser else Icons.Rounded.Gavel,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (userProfile.banned) "Unban" else "Ban", maxLines = 1)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onDeleteEntryClick,
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, AdminBorderGlow),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = AdminTextSecondary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_compose_delete_entry_${payout.id}"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear Entry", maxLines = 1)
                }

                if (!isSelf) {
                    OutlinedButton(
                        onClick = onDeleteUserClick,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, AdminCrimson.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = AdminCrimson,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_compose_delete_user_${payout.id}"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete User", maxLines = 1)
                    }
                }
            }
        }
    }
}
