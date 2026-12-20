package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PayoutRecord
import com.example.data.PerkVaultRepository
import com.example.data.PointTransaction
import com.example.data.QuestCategory
import com.example.data.RewardCategory
import com.example.data.RewardIconKey
import com.example.data.RewardPerk
import com.example.data.RewardQuest
import com.example.data.SuperOfferClaim
import com.example.data.WalletProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface CelebrationEvent {
    data object None : CelebrationEvent
    data class RewardRedeemed(val title: String, val pointsSpent: Long) : CelebrationEvent
}

class PerkVaultViewModel(
    private val repository: PerkVaultRepository,
    private val currentUserId: String,
    private val defaultDisplayName: String,
) : ViewModel() {

    val walletState: StateFlow<UiState<WalletProfile?>> = repository.observeWallet(currentUserId)
        .asUiState("Failed to load wallet")

    val questsState: StateFlow<UiState<List<RewardQuest>>> = repository.observeQuests(currentUserId)
        .asUiState("Failed to load quests")

    val rewardsState: StateFlow<UiState<List<RewardPerk>>> = repository.observeRewards(currentUserId)
        .asUiState("Failed to load rewards")

    val transactionsState: StateFlow<UiState<List<PointTransaction>>> = repository.observeTransactions(currentUserId)
        .asUiState("Failed to load activity ledger")

    val userPayoutsState: StateFlow<UiState<List<PayoutRecord>>> = repository.observeUserPayouts(currentUserId)
        .asUiState("Failed to load reward payout status")

    val userSuperOffersState: StateFlow<UiState<List<SuperOfferClaim>>> =
        repository.observeUserSuperOfferClaims(currentUserId)
            .asUiState("Failed to load Super Offer requests")

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _celebration = MutableStateFlow<CelebrationEvent>(CelebrationEvent.None)
    val celebration: StateFlow<CelebrationEvent> = _celebration.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureWalletInitialized(currentUserId, defaultDisplayName)
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.localizedMessage ?: "Failed to initialize wallet")
                }
        }
    }

    fun claimDailyCheckIn() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.performDailyCheckIn(currentUserId)
                    .onSuccess { points ->
                        _snackbarMessages.tryEmit("Daily check-in claimed! +$points Pts added to your vault.")
                    }
                    .onFailure { error ->
                        _snackbarMessages.tryEmit(error.localizedMessage ?: "Could not claim daily check-in.")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun claimDailySpin(pointsAwarded: Long) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.performDailySpin(currentUserId, pointsAwarded)
                    .onSuccess { (points, remaining) ->
                        _snackbarMessages.tryEmit("Spin Wheel won +$points Coins! ($remaining spins left today)")
                    }
                    .onFailure { error ->
                        _snackbarMessages.tryEmit(error.localizedMessage ?: "Could not claim daily spin.")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun claimScratchCard(pointsAwarded: Long) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.claimScratchCard(currentUserId, pointsAwarded)
                    .onSuccess { (points, remaining) ->
                        _snackbarMessages.tryEmit("Scratch Card won +$points Coins! ($remaining left today)")
                    }
                    .onFailure { error ->
                        _snackbarMessages.tryEmit(error.localizedMessage ?: "Could not claim scratch card.")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun completeMathsGame() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.recordMathsGameCompleted(currentUserId)
                    .onSuccess { done ->
                        if (done >= WalletProfile.MATHS_GAMES_PER_GEM) {
                            _snackbarMessages.tryEmit("3/3 Maths games done! Tap \"Claim 1 Gem • Watch Ad\" now.")
                        } else {
                            _snackbarMessages.tryEmit("Maths game $done/3 completed!")
                        }
                    }
                    .onFailure { error ->
                        _snackbarMessages.tryEmit(error.localizedMessage ?: "Could not save maths game progress.")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun claimGreenGem() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.claimGreenGem(currentUserId)
                    .onSuccess { totalGems ->
                        _snackbarMessages.tryEmit("+1 Green Gem added! ($totalGems / ${WalletProfile.SUPER_OFFER_GEMS_REQUIRED})")
                    }
                    .onFailure { error ->
                        _snackbarMessages.tryEmit(error.localizedMessage ?: "Could not claim Green Gem.")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun submitSuperOfferClaim(
        timerElapsedSeconds: Long,
        awayAppSeconds: Long,
        sessionOpenSeconds: Long,
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.submitSuperOfferClaim(
                    userId = currentUserId,
                    timerElapsedSeconds = timerElapsedSeconds,
                    awayAppSeconds = awayAppSeconds,
                    sessionOpenSeconds = sessionOpenSeconds,
                )
                    .onSuccess {
                        _snackbarMessages.tryEmit(
                            "Super Offer sent for Admin approval! 25 Gems reserved. +300 Coins will be added once approved."
                        )
                    }
                    .onFailure { error ->
                        _snackbarMessages.tryEmit(error.localizedMessage ?: "Could not submit Super Offer request.")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun deleteUserSuperOfferClaim(claim: SuperOfferClaim) {
        viewModelScope.launch {
            repository.deleteUserSuperOfferClaim(currentUserId, claim.id)
                .onSuccess {
                    _snackbarMessages.tryEmit("Removed Super Offer request from history.")
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.localizedMessage ?: "Could not delete Super Offer request.")
                }
        }
    }

    fun deleteUserPayout(payout: PayoutRecord) {
        viewModelScope.launch {
            repository.deleteUserPayout(currentUserId, payout.id)
                .onSuccess {
                    _snackbarMessages.tryEmit("Deleted \"${payout.rewardTitle}\" from your payment history.")
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.localizedMessage ?: "Could not delete this payment record.")
                }
        }
    }

    fun completeQuest(quest: RewardQuest) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.completeQuest(currentUserId, quest.id)
                    .onSuccess { points ->
                        _snackbarMessages.tryEmit("Completed \"${quest.title}\"! +$points Pts")
                    }
                    .onFailure { error ->
                        _snackbarMessages.tryEmit(error.localizedMessage ?: "Could not complete quest.")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun redeemReward(reward: RewardPerk, payoutDestination: String = "") {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.redeemReward(currentUserId, reward.id, payoutDestination)
                    .onSuccess { spent ->
                        _celebration.value = CelebrationEvent.RewardRedeemed(reward.title, spent)
                    }
                    .onFailure { error ->
                        _snackbarMessages.tryEmit(error.localizedMessage ?: "Could not redeem reward.")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun applyReferralCode(rawCode: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.applyReferralCode(currentUserId, rawCode)
                    .onSuccess { referrerName ->
                        _snackbarMessages.tryEmit("Invite linked to $referrerName! They earn +300 Coins on your 1st payout withdrawal.")
                    }
                    .onFailure { error ->
                        _snackbarMessages.tryEmit(error.localizedMessage ?: "Could not apply invite code.")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun dismissCelebration() {
        _celebration.value = CelebrationEvent.None
    }

    fun createQuest(
        title: String,
        category: QuestCategory,
        pointsReward: Long,
        repeatableDaily: Boolean,
    ) {
        viewModelScope.launch {
            repository.createQuest(currentUserId, title, category, pointsReward, repeatableDaily)
                .onSuccess {
                    _snackbarMessages.tryEmit("Quest \"$title\" added.")
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.localizedMessage ?: "Failed to create quest.")
                }
        }
    }

    fun deleteQuest(quest: RewardQuest) {
        viewModelScope.launch {
            repository.deleteQuest(currentUserId, quest.id)
                .onSuccess {
                    _snackbarMessages.tryEmit("Removed quest \"${quest.title}\".")
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.localizedMessage ?: "Failed to delete quest.")
                }
        }
    }

    fun createReward(
        title: String,
        description: String,
        category: RewardCategory,
        pointsCost: Long,
        iconKey: RewardIconKey,
        featured: Boolean,
    ) {
        viewModelScope.launch {
            repository.createReward(
                userId = currentUserId,
                title = title,
                description = description,
                category = category,
                pointsCost = pointsCost,
                iconKey = iconKey,
                featured = featured,
            )
                .onSuccess {
                    _snackbarMessages.tryEmit("Reward \"$title\" added to catalog.")
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.localizedMessage ?: "Failed to create reward.")
                }
        }
    }

    fun toggleRewardFeatured(reward: RewardPerk) {
        viewModelScope.launch {
            repository.toggleRewardFeatured(currentUserId, reward)
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.localizedMessage ?: "Could not update reward.")
                }
        }
    }

    fun deleteReward(reward: RewardPerk) {
        viewModelScope.launch {
            repository.deleteReward(currentUserId, reward.id)
                .onSuccess {
                    _snackbarMessages.tryEmit("Removed reward \"${reward.title}\".")
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.localizedMessage ?: "Failed to delete reward.")
                }
        }
    }

    fun updateDisplayName(newName: String) {
        viewModelScope.launch {
            repository.updateDisplayName(currentUserId, newName)
                .onSuccess {
                    _snackbarMessages.tryEmit("Profile name updated.")
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.localizedMessage ?: "Failed to update name.")
                }
        }
    }

    private fun <T> Flow<T>.asUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private companion object {
        const val TAG = "PerkVaultVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
