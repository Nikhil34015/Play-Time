package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class VaultTier(
    val label: String,
    val minLifetimePoints: Long,
    val nextTierPoints: Long?,
) {
    BRONZE("Bronze Member", 0L, 500L),
    SILVER("Silver Vault", 500L, 2_000L),
    GOLD("Gold Reserve", 2_000L, 5_000L),
    OBSIDIAN("Obsidian Elite", 5_000L, null);

    companion object {
        fun forLifetimePoints(points: Long): VaultTier = when {
            points >= OBSIDIAN.minLifetimePoints -> OBSIDIAN
            points >= GOLD.minLifetimePoints -> GOLD
            points >= SILVER.minLifetimePoints -> SILVER
            else -> BRONZE
        }
    }
}

@Keep
@IgnoreExtraProperties
data class WalletProfile(
    val userId: String = "",
    val displayName: String = "Vault Member",
    val pointsBalance: Long = 0L,
    val lifetimeEarned: Long = 0L,
    val currentStreak: Long = 0L,
    val bestStreak: Long = 0L,
    val lastCheckInDate: String? = null,
    val lastSpinDate: String? = null,
    val spinDate: String? = null,
    val spinsUsedToday: Long = 0L,
    val scratchDate: String? = null,
    val scratchUsedToday: Long = 0L,
    val userEmail: String? = null,
    val referralCode: String = "",
    val referredBy: String? = null,
    val referralRewarded: Boolean = false,
    val referralCount: Long = 0L,
    val referralBonusEarned: Long = 0L,
    val suspended: Boolean = false,
    val banned: Boolean = false,
    val greenGems: Long = 0L,
    val mathsGamesCompleted: Long = 0L,
    val superOffersOpened: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun isRestricted(): Boolean = suspended || banned
    fun canOpenSuperOffer(): Boolean =
        !isRestricted() &&
            greenGems >= SUPER_OFFER_GEMS_REQUIRED &&
            superOffersOpened < MAX_SUPER_OFFER_OPENS

    fun remainingSuperOffers(): Int =
        (MAX_SUPER_OFFER_OPENS - superOffersOpened.toInt()).coerceAtLeast(0)
    fun currentTier(): VaultTier = VaultTier.forLifetimePoints(lifetimeEarned)

    fun effectiveReferralCode(): String =
        referralCode.ifBlank { referralCodeFor(userId) }

    fun usedSpinsToday(todayIso: String): Int =
        if (spinDate == todayIso) spinsUsedToday.toInt().coerceIn(0, MAX_DAILY_SPINS) else 0

    fun remainingSpinsToday(todayIso: String): Int =
        (MAX_DAILY_SPINS - usedSpinsToday(todayIso)).coerceAtLeast(0)

    fun usedScratchCardsToday(todayIso: String): Int =
        if (scratchDate == todayIso) scratchUsedToday.toInt().coerceIn(0, MAX_DAILY_SCRATCH_CARDS) else 0

    fun remainingScratchCardsToday(todayIso: String): Int =
        (MAX_DAILY_SCRATCH_CARDS - usedScratchCardsToday(todayIso)).coerceAtLeast(0)

    fun hasSpunToday(todayIso: String): Boolean = remainingSpinsToday(todayIso) == 0

    companion object {
        const val MAX_DAILY_SPINS = 20
        const val MAX_DAILY_SCRATCH_CARDS = 20
        const val REFERRAL_BONUS_COINS = 300L
        const val SUPER_OFFER_GEMS_REQUIRED = 25
        const val MATHS_GAMES_PER_GEM = 3
        const val SUPER_OFFER_REWARD_COINS = 300L
        const val MAX_SUPER_OFFER_OPENS = 50
        const val SUPER_OFFER_WAIT_SECONDS = 120

        fun referralCodeFor(uid: String): String {
            val clean = uid.filter { it.isLetterOrDigit() }.take(6).uppercase()
            return "PT-" + clean.ifBlank { "VAULT" }
        }
    }
}

enum class QuestCategory(val displayName: String) {
    DAILY("Daily"),
    WELLNESS("Wellness"),
    FOCUS("Focus"),
    MILESTONE("Milestone"),
}

@Keep
@IgnoreExtraProperties
data class RewardQuest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = QuestCategory.DAILY.name,
    val pointsReward: Long = 25L,
    val completedCount: Long = 0L,
    val lastCompletedDate: String? = null,
    val repeatableDaily: Boolean = true,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedCategory(): QuestCategory =
        QuestCategory.entries.firstOrNull { it.name == category } ?: QuestCategory.DAILY

    fun isCompletedToday(todayIso: String): Boolean =
        repeatableDaily && lastCompletedDate == todayIso
}

enum class RewardCategory(val displayName: String) {
    TREAT("Treat"),
    EXPERIENCE("Experience"),
    LEISURE("Leisure"),
    CUSTOM("Custom"),
}

enum class RewardIconKey(val label: String) {
    UPI("UPI"),
    PLAY_CARD("Play Card"),
    AMAZON("Amazon"),
    COFFEE("Coffee"),
    MOVIE("Movie"),
    BOOK("Reading"),
    GAMING("Gaming"),
    SPA("Relax"),
    GIFT("Gift"),
}

@Keep
@IgnoreExtraProperties
data class RewardPerk(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = RewardCategory.TREAT.name,
    val pointsCost: Long = 100L,
    val redeemedCount: Long = 0L,
    val iconKey: String = RewardIconKey.GIFT.name,
    val featured: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedCategory(): RewardCategory =
        RewardCategory.entries.firstOrNull { it.name == category } ?: RewardCategory.CUSTOM

    fun parsedIconKey(): RewardIconKey =
        RewardIconKey.entries.firstOrNull { it.name == iconKey } ?: RewardIconKey.GIFT
}

enum class TransactionType(val label: String) {
    EARN("Quest Earned"),
    REDEEM("Reward Redeemed"),
    CHECKIN("Daily Check-In"),
    SPIN("Daily Spin Wheel"),
    SCRATCH("Scratch Card"),
    SUPER_OFFER("Super Offer Box"),
    ADMIN_ADJUST("Admin Adjustment"),
}

@Keep
@IgnoreExtraProperties
data class PointTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val entryType: String = TransactionType.EARN.name,
    val pointsDelta: Long = 0L,
    val referenceId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun parsedType(): TransactionType =
        TransactionType.entries.firstOrNull { it.name == entryType } ?: TransactionType.EARN
}

@Keep
@IgnoreExtraProperties
data class AppSettings(
    val dailyCheckInBase: Long = 25L,
    val dailyScratchLimit: Long = 20L,
    val dailySpinLimit: Long = 20L,
    val maxPayoutRupees: Long = MAX_PAYOUT_RUPEES,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        const val COINS_PER_10_RS = 1200L
        const val COINS_PER_RUPEE = 120L
        const val MAX_PAYOUT_RUPEES = 250L
        const val MAX_PAYOUT_COINS = MAX_PAYOUT_RUPEES * COINS_PER_RUPEE // 30,000 Coins
    }
}

enum class PayoutMethod(val label: String) {
    UPI("UPI"),
    PLAY_CARD("Google Play"),
    AMAZON("Amazon"),
    OTHER("Reward"),
}

enum class PayoutStatus(val label: String) {
    PENDING("Pending"),
    COMPLETED("Success"),
    CANCELLED("Refused"),
}

@Keep
@IgnoreExtraProperties
data class PayoutRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userDisplayName: String = "Vault Member",
    val rewardId: String = "",
    val rewardTitle: String = "",
    val rewardMethod: String = PayoutMethod.OTHER.name,
    val iconKey: String = RewardIconKey.GIFT.name,
    val pointsSpent: Long = 0L,
    val rupeesValue: Long = 0L,
    val status: String = PayoutStatus.PENDING.name,
    val payoutDestination: String = "",
    val userEmail: String? = null,
    val referralBonusAwarded: Boolean = false,
    val referrerId: String? = null,
    val redeemCode: String = "",
    val adminNote: String = "",
    val refunded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedMethod(): PayoutMethod =
        PayoutMethod.entries.firstOrNull { it.name == rewardMethod } ?: PayoutMethod.OTHER

    fun parsedIconKey(): RewardIconKey =
        RewardIconKey.entries.firstOrNull { it.name == iconKey } ?: RewardIconKey.GIFT

    fun parsedStatus(): PayoutStatus =
        PayoutStatus.entries.firstOrNull { it.name == status } ?: PayoutStatus.PENDING
}

enum class SuperOfferStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REFUSED("Refused"),
}

@Keep
@IgnoreExtraProperties
data class SuperOfferClaim(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userDisplayName: String = "Vault Member",
    val userEmail: String? = null,
    val gemsSpent: Long = WalletProfile.SUPER_OFFER_GEMS_REQUIRED.toLong(),
    val rewardCoins: Long = WalletProfile.SUPER_OFFER_REWARD_COINS,
    val adWatched: Boolean = true,
    val installConfirmed: Boolean = true,
    val timerElapsedSeconds: Long = 0L,
    val awayAppSeconds: Long = 0L,
    val sessionOpenSeconds: Long = 0L,
    val status: String = SuperOfferStatus.PENDING.name,
    val refunded: Boolean = false,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedStatus(): SuperOfferStatus =
        SuperOfferStatus.entries.firstOrNull { it.name == status } ?: SuperOfferStatus.PENDING
}

fun formatDurationShort(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val mins = (safe % 3600L) / 60L
    val secs = safe % 60L
    return when {
        hours > 0L -> "${hours}h ${mins}m ${secs}s"
        mins > 0L -> "${mins}m ${secs}s"
        else -> "${secs}s"
    }
}

