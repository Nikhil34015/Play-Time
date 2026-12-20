package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PerkVaultRepository
import com.example.data.SuperOfferClaim
import com.example.data.SuperOfferStatus
import com.example.data.WalletProfile
import com.example.data.formatDurationShort
import com.example.ui.UiState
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

private enum class SuperOfferFilter(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REFUSED("Refused"),
    ALL("All"),
}

@Composable
internal fun AdminSuperOffersSection(
    currentUser: FirebaseUser?,
    repository: PerkVaultRepository,
    onAuthConnected: () -> Unit,
    onAuthError: (String) -> Unit,
) {
    if (currentUser == null) {
        AdminAuthRequiredCard(
            title = "Super Offer Approvals",
            subtitle = "Connect your verified Google Admin account to review user Super Offer claims, check exact app-open duration, and approve or refuse +300 Coins.",
            icon = Icons.Rounded.Diamond,
            onAuthConnected = onAuthConnected,
            onAuthError = onAuthError,
        )
        return
    }

    val scope = rememberCoroutineScope()
    var filter by remember { mutableStateOf(SuperOfferFilter.PENDING) }
    var searchQuery by remember { mutableStateOf("") }
    var actionBusyId by remember { mutableStateOf<String?>(null) }
    var noticeMsg by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var approveTarget by remember { mutableStateOf<SuperOfferClaim?>(null) }
    var refuseTarget by remember { mutableStateOf<SuperOfferClaim?>(null) }
    var deleteTarget by remember { mutableStateOf<SuperOfferClaim?>(null) }

    val claimsState by remember(currentUser.uid) {
        repository.observeAllSuperOfferClaims()
            .map<List<SuperOfferClaim>, UiState<List<SuperOfferClaim>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(
                    UiState.Error(
                        error.localizedMessage ?: "Only verified admin Google accounts can review Super Offer claims."
                    )
                )
            }
    }.collectAsStateWithLifecycle(initialValue = UiState.Loading)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        when (val state = claimsState) {
            is UiState.Loading -> AdminLoadingBox()
            is UiState.Error -> AdminErrorBox(title = "Unable to load Super Offers", message = state.message)
            is UiState.Success -> {
                val allClaims = state.data
                val pendingClaims = allClaims.filter { it.parsedStatus() == SuperOfferStatus.PENDING }
                val approvedClaims = allClaims.filter { it.parsedStatus() == SuperOfferStatus.APPROVED }
                val refusedClaims = allClaims.filter { it.parsedStatus() == SuperOfferStatus.REFUSED }
                val dueCoins = pendingClaims.sumOf { it.rewardCoins }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PayoutSummaryTile(
                        label = "Pending",
                        value = pendingClaims.size.toString(),
                        containerColor = AdminGoldContainer,
                        contentColor = AdminCyberGold,
                        borderColor = AdminCyberGold.copy(alpha = 0.45f),
                        modifier = Modifier.weight(1f),
                    )
                    PayoutSummaryTile(
                        label = "Approved",
                        value = approvedClaims.size.toString(),
                        containerColor = AdminEmeraldContainer,
                        contentColor = AdminNeonEmerald,
                        borderColor = AdminNeonEmerald.copy(alpha = 0.45f),
                        modifier = Modifier.weight(1f),
                    )
                    PayoutSummaryTile(
                        label = "Refused",
                        value = refusedClaims.size.toString(),
                        containerColor = AdminCrimsonContainer,
                        contentColor = AdminCrimson,
                        borderColor = AdminCrimson.copy(alpha = 0.45f),
                        modifier = Modifier.weight(1f),
                    )
                    PayoutSummaryTile(
                        label = "Due Coins",
                        value = dueCoins.toString(),
                        containerColor = AdminSteelSurface,
                        contentColor = AdminElectricCyan,
                        borderColor = AdminBorderGlow,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SuperOfferFilter.entries.forEach { item ->
                        val count = when (item) {
                            SuperOfferFilter.PENDING -> pendingClaims.size
                            SuperOfferFilter.APPROVED -> approvedClaims.size
                            SuperOfferFilter.REFUSED -> refusedClaims.size
                            SuperOfferFilter.ALL -> allClaims.size
                        }
                        FilterChip(
                            selected = filter == item,
                            onClick = { filter = item },
                            label = { Text("${item.label} ($count)") },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("admin_super_filter_${item.name.lowercase()}"),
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
                                modifier = Modifier.testTag("admin_super_search_clear"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = AdminTextSecondary,
                                )
                            }
                        }
                    },
                    placeholder = { Text("Search user name, email, or UID") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AdminElectricCyan,
                        unfocusedBorderColor = AdminBorderGlow,
                        focusedTextColor = AdminTextPrimary,
                        unfocusedTextColor = AdminTextPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_super_search_input"),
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

                val baseList = when (filter) {
                    SuperOfferFilter.PENDING -> pendingClaims
                    SuperOfferFilter.APPROVED -> approvedClaims
                    SuperOfferFilter.REFUSED -> refusedClaims
                    SuperOfferFilter.ALL -> allClaims
                }
                val q = searchQuery.trim().lowercase()
                val filtered = if (q.isEmpty()) {
                    baseList
                } else {
                    baseList.filter { c ->
                        c.userDisplayName.lowercase().contains(q) ||
                            c.userEmail.orEmpty().lowercase().contains(q) ||
                            c.userId.lowercase().contains(q)
                    }
                }

                if (filtered.isEmpty()) {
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
                                imageVector = Icons.Rounded.Diamond,
                                contentDescription = null,
                                tint = AdminNeonEmerald,
                                modifier = Modifier.size(32.dp),
                            )
                            Text(
                                text = "No Super Offer claims in ${filter.label}",
                                style = MaterialTheme.typography.titleMedium,
                                color = AdminTextPrimary,
                            )
                            Text(
                                text = "When users finish the 3 Super Offer steps, their requests and exact app-open durations appear here for approval.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminTextSecondary,
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        filtered.forEach { claim ->
                            AdminSuperOfferClaimCard(
                                claim = claim,
                                isBusy = actionBusyId == claim.id,
                                onApproveClick = { approveTarget = claim },
                                onRefuseClick = { refuseTarget = claim },
                                onDeleteClick = { deleteTarget = claim },
                            )
                        }
                    }
                }
            }
        }
    }

    val pendingApprove = approveTarget
    if (pendingApprove != null) {
        AdminSuperOfferDecisionDialog(
            title = "Approve Super Offer?",
            subtitle = "Credit +${pendingApprove.rewardCoins} Coins to ${pendingApprove.userDisplayName} (Left app: ${formatDurationShort(pendingApprove.awayAppSeconds)} • Play Time: ${formatDurationShort(pendingApprove.sessionOpenSeconds)}).",
            noteLabel = "Approval Note (Optional)",
            notePlaceholder = "e.g. Verified 2 min app open",
            confirmLabel = "Approve +${pendingApprove.rewardCoins}",
            accent = AdminNeonEmerald,
            confirmTextColor = AdminObsidianBg,
            isBusy = actionBusyId == pendingApprove.id,
            onConfirm = { note ->
                actionBusyId = pendingApprove.id
                noticeMsg = null
                errorMsg = null
                scope.launch {
                    repository.adminApproveSuperOfferClaim(pendingApprove, note)
                        .onSuccess { openedNum ->
                            noticeMsg = "Approved! +${pendingApprove.rewardCoins} Coins credited to ${pendingApprove.userDisplayName} (Box #$openedNum)."
                            approveTarget = null
                        }
                        .onFailure { err ->
                            errorMsg = err.localizedMessage ?: "Failed to approve Super Offer."
                        }
                    actionBusyId = null
                }
            },
            onDismiss = { approveTarget = null },
        )
    }

    val pendingRefuse = refuseTarget
    if (pendingRefuse != null) {
        AdminSuperOfferDecisionDialog(
            title = "Refuse & Refund Gems?",
            subtitle = "Refuse ${pendingRefuse.userDisplayName}'s Super Offer and refund +${pendingRefuse.gemsSpent} Green Gems back to their wallet.",
            noteLabel = "Refusal Reason (Optional)",
            notePlaceholder = "e.g. App was not kept open for 2 minutes",
            confirmLabel = "Refuse & Refund",
            accent = AdminCrimson,
            confirmTextColor = Color.White,
            isBusy = actionBusyId == pendingRefuse.id,
            onConfirm = { note ->
                actionBusyId = pendingRefuse.id
                noticeMsg = null
                errorMsg = null
                scope.launch {
                    repository.adminRefuseSuperOfferClaim(pendingRefuse, note)
                        .onSuccess { gems ->
                            noticeMsg = "Refused Super Offer and refunded +$gems Green Gems to ${pendingRefuse.userDisplayName}."
                            refuseTarget = null
                        }
                        .onFailure { err ->
                            errorMsg = err.localizedMessage ?: "Failed to refuse Super Offer."
                        }
                    actionBusyId = null
                }
            },
            onDismiss = { refuseTarget = null },
        )
    }

    val pendingDelete = deleteTarget
    if (pendingDelete != null) {
        AdminDeleteConfirmDialog(
            title = "Delete Super Offer Record?",
            message = "Remove ${pendingDelete.userDisplayName}'s ${pendingDelete.parsedStatus().label} Super Offer request from history?",
            confirmLabel = "Delete",
            isBusy = actionBusyId == pendingDelete.id,
            onConfirm = {
                actionBusyId = pendingDelete.id
                noticeMsg = null
                errorMsg = null
                scope.launch {
                    repository.adminDeleteSuperOfferClaim(pendingDelete.id)
                        .onSuccess {
                            noticeMsg = "Deleted Super Offer record for ${pendingDelete.userDisplayName}."
                            deleteTarget = null
                        }
                        .onFailure { err ->
                            errorMsg = err.localizedMessage ?: "Failed to delete Super Offer record."
                        }
                    actionBusyId = null
                }
            },
            onDismiss = { deleteTarget = null },
        )
    }
}

@Composable
private fun AdminSuperOfferClaimCard(
    claim: SuperOfferClaim,
    isBusy: Boolean,
    onApproveClick: () -> Unit,
    onRefuseClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val status = claim.parsedStatus()
    val statusBg = when (status) {
        SuperOfferStatus.PENDING -> AdminGoldContainer
        SuperOfferStatus.APPROVED -> AdminEmeraldContainer
        SuperOfferStatus.REFUSED -> AdminCrimsonContainer
    }
    val statusFg = when (status) {
        SuperOfferStatus.PENDING -> AdminCyberGold
        SuperOfferStatus.APPROVED -> AdminNeonEmerald
        SuperOfferStatus.REFUSED -> AdminCrimson
    }
    val statusIcon = when (status) {
        SuperOfferStatus.PENDING -> Icons.Rounded.Schedule
        SuperOfferStatus.APPROVED -> Icons.Rounded.CheckCircle
        SuperOfferStatus.REFUSED -> Icons.Rounded.Cancel
    }

    val metAwayTarget = claim.awayAppSeconds >= WalletProfile.SUPER_OFFER_WAIT_SECONDS.toLong()
    val awayLabel = if (claim.awayAppSeconds <= 0L) {
        "0s (Stayed in app)"
    } else {
        formatDurationShort(claim.awayAppSeconds)
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = AdminCarbonSurface,
        border = BorderStroke(1.dp, statusFg.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_super_card_${claim.id}"),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = AdminEmeraldContainer,
                        modifier = Modifier.size(44.dp),
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Diamond,
                                contentDescription = null,
                                tint = AdminNeonEmerald,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = claim.userDisplayName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = AdminTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = claim.userEmail.orEmpty().ifBlank { "UID: ${claim.userId.take(12)}…" },
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = formatPayoutTimestamp(claim.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminTextSecondary.copy(alpha = 0.78f),
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "+${claim.rewardCoins} Coins",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = AdminCyberGold,
                    )
                    Surface(shape = CircleShape, color = statusBg) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = statusFg,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = status.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = statusFg,
                            )
                        }
                    }
                }
            }

            // Verification status chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(shape = CircleShape, color = AdminEmeraldContainer) {
                    Text(
                        text = "Ad Watched ✓",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminNeonEmerald,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
                Surface(shape = CircleShape, color = AdminGoldContainer) {
                    Text(
                        text = "Install Confirmed (Manual)",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminCyberGold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            // Honest App-Open Duration Report Box
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = AdminSteelSurface,
                border = BorderStroke(
                    1.dp,
                    if (metAwayTarget) AdminNeonEmerald.copy(alpha = 0.55f) else AdminCyberGold.copy(alpha = 0.55f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (metAwayTarget) Icons.Rounded.Timer else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (metAwayTarget) AdminNeonEmerald else AdminCyberGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "App Open Duration Report",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (metAwayTarget) AdminNeonEmerald else AdminCyberGold,
                        )
                    }
                    DurationMetricRow(
                        label = "Left Play Time (Installed App)",
                        value = awayLabel,
                        valueColor = if (metAwayTarget) AdminNeonEmerald else AdminCrimson,
                    )
                    DurationMetricRow(
                        label = "Step 3 Offer Timer Elapsed",
                        value = formatDurationShort(claim.timerElapsedSeconds),
                        valueColor = AdminTextPrimary,
                    )
                    DurationMetricRow(
                        label = "Play Time App Open (Session)",
                        value = formatDurationShort(claim.sessionOpenSeconds),
                        valueColor = AdminElectricCyan,
                    )
                }
            }

            if (claim.adminNote.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = statusBg.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Note: ${claim.adminNote}",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            if (status == SuperOfferStatus.PENDING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onRefuseClick,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, AdminCrimson.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCrimson),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_super_refuse_${claim.id}"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text("Refuse (+25 Gems)", maxLines = 1)
                    }
                    Button(
                        onClick = onApproveClick,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdminNeonEmerald,
                            contentColor = AdminObsidianBg,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_super_approve_${claim.id}"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = AdminObsidianBg,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text("Approve +300", maxLines = 1)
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
                        .testTag("admin_super_delete_${claim.id}"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete Super Offer record",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Record", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun DurationMetricRow(
    label: String,
    value: String,
    valueColor: Color,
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
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
            ),
            color = valueColor,
        )
    }
}

@Composable
private fun AdminSuperOfferDecisionDialog(
    title: String,
    subtitle: String,
    noteLabel: String,
    notePlaceholder: String,
    confirmLabel: String,
    accent: Color,
    confirmTextColor: Color,
    isBusy: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var noteText by remember { mutableStateOf("") }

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
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = accent,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminTextSecondary,
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 160) noteText = it },
                    label = { Text(noteLabel) },
                    placeholder = { Text(notePlaceholder) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = AdminBorderGlow,
                        focusedTextColor = AdminTextPrimary,
                        unfocusedTextColor = AdminTextPrimary,
                        focusedLabelColor = accent,
                        unfocusedLabelColor = AdminTextSecondary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_super_decision_note_input"),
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
                            .testTag("admin_super_decision_cancel"),
                        shape = MaterialTheme.shapes.medium,
                    ) { Text("Back") }
                    Button(
                        onClick = { onConfirm(noteText.trim()) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = confirmTextColor,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_super_decision_confirm"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = confirmTextColor,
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
