package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class PerkVaultRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Play Time.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeWallet(userId: String): Flow<WalletProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val docRef = userDoc(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            WalletProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.GET, docRef.path, userId)
                    throw error
                }
        )
    }

    fun observeQuests(userId: String): Flow<List<RewardQuest>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val colRef = userDoc(userId).collection("quests")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RewardQuest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<RewardQuest> { it.archived }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, colRef.path, userId)
                    throw error
                }
        )
    }

    fun observeRewards(userId: String): Flow<List<RewardPerk>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val colRef = userDoc(userId).collection("rewards")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RewardPerk::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<RewardPerk> { it.featured }
                            .thenBy { it.pointsCost }
                    )
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, colRef.path, userId)
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<PointTransaction>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val colRef = userDoc(userId).collection("transactions")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PointTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, colRef.path, userId)
                    throw error
                }
        )
    }

    fun observeAllPayouts(): Flow<List<PayoutRecord>> = flow {
        val uid = requireUserId()
        val colRef = db.collection("payouts")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PayoutRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    fun observeUserPayouts(userId: String): Flow<List<PayoutRecord>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val colRef = db.collection("payouts")
        emitAll(
            colRef.whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PayoutRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, colRef.path, userId)
                    throw error
                }
        )
    }

    fun observeAllSuperOfferClaims(): Flow<List<SuperOfferClaim>> = flow {
        val uid = requireUserId()
        val colRef = db.collection("super_offer_claims")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SuperOfferClaim::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    fun observeUserSuperOfferClaims(userId: String): Flow<List<SuperOfferClaim>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val colRef = db.collection("super_offer_claims")
        emitAll(
            colRef.whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SuperOfferClaim::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, colRef.path, userId)
                    throw error
                }
        )
    }

    fun observeAllUsers(): Flow<List<WalletProfile>> = flow {
        val uid = requireUserId()
        val colRef = db.collection("users")
        emitAll(
            colRef.limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WalletProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureWalletInitialized(userId: String, defaultDisplayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val walletRef = userDoc(uid)
            val existing = walletRef.get().await()
            val referralCode = WalletProfile.referralCodeFor(uid)
            val userEmail = auth.currentUser?.email?.trim()?.take(120)?.ifBlank { null }
            val cleanName = defaultDisplayName.trim().ifBlank { "Vault Member" }.take(60)

            if (existing.exists()) {
                val existingCode = existing.getString("referralCode")
                val existingEmail = existing.getString("userEmail")
                val existingName = existing.getString("displayName")?.ifBlank { cleanName } ?: cleanName
                if (existingCode != referralCode || (userEmail != null && existingEmail != userEmail)) {
                    val patch = buildMap<String, Any> {
                        put("referralCode", referralCode)
                        if (userEmail != null) put("userEmail", userEmail)
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    walletRef.update(patch).await()
                }
                val codeRef = db.collection("referral_codes").document(referralCode)
                if (!codeRef.get().await().exists()) {
                    codeRef.set(
                        mapOf(
                            "code" to referralCode,
                            "userId" to uid,
                            "displayName" to existingName.take(60),
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }

                val existingRewards = walletRef.collection("rewards").get().await()
                val existingIds = existingRewards.documents.map { it.id }.toSet()
                val starterGifts = giftCardStarterRewards(uid)
                val missingGifts = starterGifts.filter { (docId, _) ->
                    docId !in existingIds
                }
                if (missingGifts.isNotEmpty()) {
                    val giftBatch = db.batch()
                    missingGifts.forEach { (docId, payload) ->
                        giftBatch.set(walletRef.collection("rewards").document(docId), payload)
                    }
                    giftBatch.commit().await()
                }
                return Result.success(Unit)
            }

            val batch = db.batch()

            val walletPayload = buildMap<String, Any> {
                put("userId", uid)
                put("displayName", cleanName)
                put("pointsBalance", 50L)
                put("lifetimeEarned", 50L)
                put("currentStreak", 0L)
                put("bestStreak", 0L)
                put("referralCode", referralCode)
                put("referralRewarded", false)
                put("referralCount", 0L)
                put("referralBonusEarned", 0L)
                put("suspended", false)
                put("banned", false)
                put("greenGems", 0L)
                put("mathsGamesCompleted", 0L)
                put("superOffersOpened", 0L)
                if (userEmail != null) put("userEmail", userEmail)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(walletRef, walletPayload)

            batch.set(
                db.collection("referral_codes").document(referralCode),
                mapOf(
                    "code" to referralCode,
                    "userId" to uid,
                    "displayName" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )

            val welcomeTxRef = walletRef.collection("transactions").document("welcome_bonus")
            batch.set(
                welcomeTxRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Welcome Vault Bonus",
                    "entryType" to TransactionType.EARN.name,
                    "pointsDelta" to 50L,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )

            starterQuests(uid).forEach { (docId, payload) ->
                batch.set(walletRef.collection("quests").document(docId), payload)
            }

            starterRewards(uid).forEach { (docId, payload) ->
                batch.set(walletRef.collection("rewards").document(docId), payload)
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun performDailyCheckIn(
        userId: String,
        todayIso: String = currentIsoDate(),
        yesterdayIso: String = yesterdayIsoDate(),
    ): Result<Long> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val walletRef = userDoc(uid)
            val txRef = walletRef.collection("transactions").document()

            val bonusEarned = db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                if (!walletSnap.exists()) {
                    throw IllegalStateException("Wallet profile is still initializing.")
                }
                val lastCheckIn = walletSnap.getString("lastCheckInDate")
                if (lastCheckIn == todayIso) {
                    throw IllegalStateException("You already claimed today's check-in bonus.")
                }
                val currentBalance = walletSnap.getLong("pointsBalance") ?: 0L
                val lifetimeEarned = walletSnap.getLong("lifetimeEarned") ?: 0L
                val prevStreak = walletSnap.getLong("currentStreak") ?: 0L
                val prevBest = walletSnap.getLong("bestStreak") ?: 0L

                val newStreak = if (lastCheckIn == yesterdayIso) prevStreak + 1L else 1L
                val newBest = maxOf(prevBest, newStreak)
                val bonus = 25L + minOf(newStreak - 1L, 6L) * 5L

                tx.update(
                    walletRef,
                    mapOf(
                        "pointsBalance" to (currentBalance + bonus),
                        "lifetimeEarned" to (lifetimeEarned + bonus),
                        "currentStreak" to newStreak,
                        "bestStreak" to newBest,
                        "lastCheckInDate" to todayIso,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Daily Check-In (Day $newStreak)",
                        "entryType" to TransactionType.CHECKIN.name,
                        "pointsDelta" to bonus,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )

                bonus
            }.await()

            Result.success(bonusEarned)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun performDailySpin(
        userId: String,
        pointsAwarded: Long,
        todayIso: String = currentIsoDate(),
    ): Result<Pair<Long, Int>> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(pointsAwarded in 1L..500L) { "Invalid spin prize amount" }
            val walletRef = userDoc(uid)
            val txRef = walletRef.collection("transactions").document()

            val remainingAfter = db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                if (!walletSnap.exists()) {
                    throw IllegalStateException("Wallet profile is still initializing.")
                }
                val spinDate = walletSnap.getString("spinDate")
                val usedSoFar = if (spinDate == todayIso) {
                    (walletSnap.getLong("spinsUsedToday") ?: 0L).toInt()
                } else {
                    0
                }
                if (usedSoFar >= WalletProfile.MAX_DAILY_SPINS) {
                    throw IllegalStateException("All 20 daily spins used! Come back tomorrow.")
                }
                val newUsed = usedSoFar + 1
                val currentBalance = walletSnap.getLong("pointsBalance") ?: 0L
                val lifetimeEarned = walletSnap.getLong("lifetimeEarned") ?: 0L

                tx.update(
                    walletRef,
                    mapOf(
                        "pointsBalance" to (currentBalance + pointsAwarded),
                        "lifetimeEarned" to (lifetimeEarned + pointsAwarded),
                        "lastSpinDate" to todayIso,
                        "spinDate" to todayIso,
                        "spinsUsedToday" to newUsed.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Daily Spin #$newUsed (+$pointsAwarded Coins)",
                        "entryType" to TransactionType.SPIN.name,
                        "pointsDelta" to pointsAwarded,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )

                WalletProfile.MAX_DAILY_SPINS - newUsed
            }.await()

            Result.success(pointsAwarded to remainingAfter)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimScratchCard(
        userId: String,
        pointsAwarded: Long,
        todayIso: String = currentIsoDate(),
    ): Result<Pair<Long, Int>> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(pointsAwarded in 1L..500L) { "Invalid scratch card prize amount" }
            val walletRef = userDoc(uid)
            val txRef = walletRef.collection("transactions").document()

            val remainingAfter = db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                if (!walletSnap.exists()) {
                    throw IllegalStateException("Wallet profile is still initializing.")
                }
                val scratchDate = walletSnap.getString("scratchDate")
                val usedSoFar = if (scratchDate == todayIso) {
                    (walletSnap.getLong("scratchUsedToday") ?: 0L).toInt()
                } else {
                    0
                }
                if (usedSoFar >= WalletProfile.MAX_DAILY_SCRATCH_CARDS) {
                    throw IllegalStateException("All 20 daily scratch cards used! Come back tomorrow.")
                }
                val newUsed = usedSoFar + 1
                val currentBalance = walletSnap.getLong("pointsBalance") ?: 0L
                val lifetimeEarned = walletSnap.getLong("lifetimeEarned") ?: 0L

                tx.update(
                    walletRef,
                    mapOf(
                        "pointsBalance" to (currentBalance + pointsAwarded),
                        "lifetimeEarned" to (lifetimeEarned + pointsAwarded),
                        "scratchDate" to todayIso,
                        "scratchUsedToday" to newUsed.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Scratch Card #$newUsed (+$pointsAwarded Pts)",
                        "entryType" to TransactionType.SCRATCH.name,
                        "pointsDelta" to pointsAwarded,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )

                WalletProfile.MAX_DAILY_SCRATCH_CARDS - newUsed
            }.await()

            Result.success(pointsAwarded to remainingAfter)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeQuest(
        userId: String,
        questId: String,
        todayIso: String = currentIsoDate(),
    ): Result<Long> {
        val path = "users/$userId/quests/$questId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(questId.isNotBlank()) { "Quest ID must not be blank" }
            val walletRef = userDoc(uid)
            val questRef = walletRef.collection("quests").document(questId)
            val txRef = walletRef.collection("transactions").document()

            val pointsAwarded = db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                val questSnap = tx.get(questRef)
                if (!walletSnap.exists() || !questSnap.exists()) {
                    throw IllegalStateException("Quest or wallet not found.")
                }

                val repeatableDaily = questSnap.getBoolean("repeatableDaily") ?: true
                val lastCompletedDate = questSnap.getString("lastCompletedDate")
                if (repeatableDaily && lastCompletedDate == todayIso) {
                    throw IllegalStateException("Already completed today! Check back tomorrow.")
                }

                val questTitle = questSnap.getString("title") ?: "Quest Completed"
                val rewardPoints = questSnap.getLong("pointsReward") ?: 0L
                val prevCompletedCount = questSnap.getLong("completedCount") ?: 0L

                val currentBalance = walletSnap.getLong("pointsBalance") ?: 0L
                val lifetimeEarned = walletSnap.getLong("lifetimeEarned") ?: 0L

                tx.update(
                    walletRef,
                    mapOf(
                        "pointsBalance" to (currentBalance + rewardPoints),
                        "lifetimeEarned" to (lifetimeEarned + rewardPoints),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                tx.update(
                    questRef,
                    mapOf(
                        "completedCount" to (prevCompletedCount + 1L),
                        "lastCompletedDate" to todayIso,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to questTitle,
                        "entryType" to TransactionType.EARN.name,
                        "pointsDelta" to rewardPoints,
                        "referenceId" to questId,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )

                rewardPoints
            }.await()

            Result.success(pointsAwarded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun applyReferralCode(userId: String, rawCode: String): Result<String> {
        val code = rawCode.trim().uppercase()
        val path = "referral_codes/$code"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(code.matches(Regex("^[A-Z0-9_\\-]{4,24}$"))) {
                "Enter a valid invite code (e.g., PT-ABC123)."
            }
            val codeSnap = db.collection("referral_codes").document(code).get().await()
            if (!codeSnap.exists()) {
                throw IllegalStateException("Invite code \"$code\" was not found.")
            }
            val referrerId = codeSnap.getString("userId")
                ?: throw IllegalStateException("Invalid invite code record.")
            val referrerName = codeSnap.getString("displayName")?.ifBlank { "Friend" } ?: "Friend"
            if (referrerId == uid) {
                throw IllegalStateException("You cannot apply your own invite code.")
            }

            val walletRef = userDoc(uid)
            db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                if (!walletSnap.exists()) {
                    throw IllegalStateException("Wallet is still initializing.")
                }
                if (walletSnap.getBoolean("suspended") == true) {
                    throw IllegalStateException("Your account is currently suspended by admin.")
                }
                if (!walletSnap.getString("referredBy").isNullOrBlank()) {
                    throw IllegalStateException("An invite code is already linked to this account.")
                }
                tx.update(
                    walletRef,
                    mapOf(
                        "referredBy" to referrerId,
                        "referralRewarded" to false,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()

            Result.success(referrerName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemReward(
        userId: String,
        rewardId: String,
        payoutDestination: String = "",
    ): Result<Long> {
        val path = "users/$userId/rewards/$rewardId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(rewardId.isNotBlank()) { "Reward ID must not be blank" }
            val cleanDestination = payoutDestination.trim().take(120)
            val userEmail = auth.currentUser?.email?.trim()?.take(120)?.ifBlank { null }
            val walletRef = userDoc(uid)
            val rewardRef = walletRef.collection("rewards").document(rewardId)
            val txRef = walletRef.collection("transactions").document()
            val payoutRef = db.collection("payouts").document(txRef.id)

            val pointsSpent = db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                val rewardSnap = tx.get(rewardRef)
                if (!walletSnap.exists() || !rewardSnap.exists()) {
                    throw IllegalStateException("Reward or wallet not found.")
                }
                if (walletSnap.getBoolean("banned") == true) {
                    throw IllegalStateException("Your account is banned by admin.")
                }
                if (walletSnap.getBoolean("suspended") == true) {
                    throw IllegalStateException("Your account is suspended by admin.")
                }

                val userDisplayName = walletSnap.getString("displayName")
                    ?.trim()
                    ?.take(60)
                    ?.ifBlank { "Vault Member" }
                    ?: "Vault Member"
                val rewardTitle = rewardSnap.getString("title")
                    ?.trim()
                    ?.take(80)
                    ?.ifBlank { "Reward" }
                    ?: "Reward"
                val rewardIconKey = rewardSnap.getString("iconKey")
                    ?.trim()
                    ?.take(30)
                    ?.ifBlank { RewardIconKey.GIFT.name }
                    ?: RewardIconKey.GIFT.name
                val cost = rewardSnap.getLong("pointsCost") ?: 0L
                val prevRedeemedCount = rewardSnap.getLong("redeemedCount") ?: 0L
                val currentBalance = walletSnap.getLong("pointsBalance") ?: 0L

                if (cost <= 0L) {
                    throw IllegalStateException("Invalid reward point cost.")
                }
                if (currentBalance < cost) {
                    throw IllegalStateException("Need ${cost - currentBalance} more coins to redeem this reward.")
                }

                val rewardMethod = when (rewardIconKey) {
                    RewardIconKey.UPI.name -> PayoutMethod.UPI.name
                    RewardIconKey.PLAY_CARD.name -> PayoutMethod.PLAY_CARD.name
                    RewardIconKey.AMAZON.name -> PayoutMethod.AMAZON.name
                    else -> PayoutMethod.OTHER.name
                }
                if (rewardMethod == PayoutMethod.UPI.name && !UPI_REGEX.matches(cleanDestination)) {
                    throw IllegalStateException("Please enter a valid UPI ID (e.g., name@upi) before redeeming.")
                }
                if ((rewardMethod == PayoutMethod.PLAY_CARD.name || rewardMethod == PayoutMethod.AMAZON.name) &&
                    !EMAIL_REGEX.matches(cleanDestination)
                ) {
                    throw IllegalStateException("Please enter a valid email address before redeeming.")
                }

                val rupeesValue = if (rewardMethod != PayoutMethod.OTHER.name || cost >= AppSettings.COINS_PER_10_RS) {
                    (cost / AppSettings.COINS_PER_RUPEE).coerceIn(0L, AppSettings.MAX_PAYOUT_RUPEES)
                } else {
                    0L
                }

                val referredBy = walletSnap.getString("referredBy")
                val alreadyRewarded = walletSnap.getBoolean("referralRewarded") == true
                val qualifiesReferralBonus = !referredBy.isNullOrBlank() &&
                    referredBy != uid &&
                    !alreadyRewarded &&
                    rupeesValue > 0L

                val referrerRef = if (qualifiesReferralBonus) userDoc(referredBy!!) else null
                val referrerSnap = referrerRef?.let { tx.get(it) }
                val awardReferralNow = referrerSnap != null && referrerSnap.exists()

                val walletUpdate = buildMap<String, Any> {
                    put("pointsBalance", currentBalance - cost)
                    if (awardReferralNow) put("referralRewarded", true)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                tx.update(walletRef, walletUpdate)

                tx.update(
                    rewardRef,
                    mapOf(
                        "redeemedCount" to (prevRedeemedCount + 1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Redeemed: $rewardTitle".take(100),
                        "entryType" to TransactionType.REDEEM.name,
                        "pointsDelta" to -cost,
                        "referenceId" to rewardId,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )

                if (awardReferralNow && referrerRef != null && referrerSnap != null) {
                    val refBal = referrerSnap.getLong("pointsBalance") ?: 0L
                    val refLife = referrerSnap.getLong("lifetimeEarned") ?: 0L
                    val refCount = referrerSnap.getLong("referralCount") ?: 0L
                    val refBonus = referrerSnap.getLong("referralBonusEarned") ?: 0L
                    tx.update(
                        referrerRef,
                        mapOf(
                            "pointsBalance" to (refBal + WalletProfile.REFERRAL_BONUS_COINS),
                            "lifetimeEarned" to (refLife + WalletProfile.REFERRAL_BONUS_COINS),
                            "referralCount" to (refCount + 1L),
                            "referralBonusEarned" to (refBonus + WalletProfile.REFERRAL_BONUS_COINS),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                val payoutPayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("userDisplayName", userDisplayName)
                    put("rewardId", rewardId)
                    put("rewardTitle", rewardTitle)
                    put("rewardMethod", rewardMethod)
                    put("iconKey", rewardIconKey)
                    put("pointsSpent", cost)
                    put("rupeesValue", rupeesValue)
                    put("status", PayoutStatus.PENDING.name)
                    if (cleanDestination.isNotEmpty()) put("payoutDestination", cleanDestination)
                    if (userEmail != null) put("userEmail", userEmail)
                    if (awardReferralNow && referredBy != null) {
                        put("referralBonusAwarded", true)
                        put("referrerId", referredBy)
                    }
                    put("refunded", false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                tx.set(payoutRef, payoutPayload)

                cost
            }.await()

            Result.success(pointsSpent)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createQuest(
        userId: String,
        title: String,
        category: QuestCategory,
        pointsReward: Long,
        repeatableDaily: Boolean,
    ): Result<Unit> {
        var docPath = "users/$userId/quests"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val trimmed = title.trim()
            require(trimmed.length in 1..80) { "Quest title must be between 1 and 80 characters." }
            require(pointsReward in 1L..10_000L) { "Quest points must be between 1 and 10,000." }

            val docRef = userDoc(uid).collection("quests").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to trimmed,
                    "category" to category.name,
                    "pointsReward" to pointsReward,
                    "completedCount" to 0L,
                    "repeatableDaily" to repeatableDaily,
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteQuest(userId: String, questId: String): Result<Unit> {
        val path = "users/$userId/quests/$questId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(questId.isNotBlank()) { "Quest ID must not be blank" }
            userDoc(uid).collection("quests").document(questId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createReward(
        userId: String,
        title: String,
        description: String,
        category: RewardCategory,
        pointsCost: Long,
        iconKey: RewardIconKey,
        featured: Boolean,
    ): Result<Unit> {
        var docPath = "users/$userId/rewards"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            require(cleanTitle.length in 1..80) { "Reward title must be between 1 and 80 characters." }
            require(cleanDesc.length <= 200) { "Description must be 200 characters or less." }
            require(pointsCost in 1L..AppSettings.MAX_PAYOUT_COINS) {
                "Reward cost must be between 1 and ${AppSettings.MAX_PAYOUT_COINS} Coins (₹${AppSettings.MAX_PAYOUT_RUPEES} max)."
            }

            val docRef = userDoc(uid).collection("rewards").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "category" to category.name,
                    "pointsCost" to pointsCost,
                    "redeemedCount" to 0L,
                    "iconKey" to iconKey.name,
                    "featured" to featured,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleRewardFeatured(
        userId: String,
        reward: RewardPerk,
    ): Result<Unit> {
        val path = "users/$userId/rewards/${reward.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(reward.id.isNotBlank()) { "Reward ID must not be blank" }
            userDoc(uid).collection("rewards").document(reward.id)
                .update(
                    mapOf(
                        "featured" to !reward.featured,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReward(userId: String, rewardId: String): Result<Unit> {
        val path = "users/$userId/rewards/$rewardId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(rewardId.isNotBlank()) { "Reward ID must not be blank" }
            userDoc(uid).collection("rewards").document(rewardId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(userId: String, displayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val clean = displayName.trim()
            require(clean.length in 1..60) { "Display name must be between 1 and 60 characters." }
            userDoc(uid).update(
                mapOf(
                    "displayName" to clean,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun getAppSettings(): Result<AppSettings?> {
        val path = "config/app_settings"
        return try {
            requireUserId()
            val snap = db.collection("config").document("app_settings").get().await()
            val settings = if (snap.exists()) {
                snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
            Result.success(settings)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun saveAppSettings(
        dailyCheckInBase: Long,
        dailyScratchLimit: Long,
        dailySpinLimit: Long = 20L,
        maxPayoutRupees: Long = AppSettings.MAX_PAYOUT_RUPEES,
    ): Result<Unit> {
        val path = "config/app_settings"
        return try {
            val uid = requireUserId()
            require(dailyCheckInBase in 5L..500L) { "Check-in base must be between 5 and 500." }
            require(dailyScratchLimit in 1L..20L) { "Scratch card cap must be between 1 and 20." }
            require(dailySpinLimit in 1L..20L) { "Daily spin cap must be between 1 and 20." }
            require(maxPayoutRupees in 10L..AppSettings.MAX_PAYOUT_RUPEES) {
                "Max payout must be between ₹10 and ₹${AppSettings.MAX_PAYOUT_RUPEES}."
            }
            val docRef = db.collection("config").document("app_settings")
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "dailyCheckInBase" to dailyCheckInBase,
                        "dailyScratchLimit" to dailyScratchLimit,
                        "dailySpinLimit" to dailySpinLimit,
                        "maxPayoutRupees" to maxPayoutRupees,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "dailyCheckInBase" to dailyCheckInBase,
                        "dailyScratchLimit" to dailyScratchLimit,
                        "dailySpinLimit" to dailySpinLimit,
                        "maxPayoutRupees" to maxPayoutRupees,
                        "updatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePayoutStatus(
        payoutId: String,
        newStatus: PayoutStatus,
        redeemCode: String? = null,
        adminNote: String? = null,
    ): Result<Unit> {
        val path = "payouts/$payoutId"
        return try {
            requireUserId()
            require(payoutId.isNotBlank()) { "Payout ID must not be blank" }
            val cleanCode = redeemCode?.trim()?.take(120)
            val cleanNote = adminNote?.trim()?.take(160)
            val payload = buildMap<String, Any> {
                put("status", newStatus.name)
                if (!cleanCode.isNullOrEmpty()) put("redeemCode", cleanCode)
                if (!cleanNote.isNullOrEmpty()) put("adminNote", cleanNote)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("payouts").document(payoutId)
                .update(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminRefundCancelledPayout(
        payout: PayoutRecord,
        note: String = "Points refunded by admin",
    ): Result<Long> {
        val path = "payouts/${payout.id}"
        return try {
            requireUserId()
            require(payout.id.isNotBlank()) { "Payout ID required" }
            require(payout.userId.isNotBlank()) { "User ID required" }
            require(payout.pointsSpent > 0L) { "Invalid refund amount" }

            val payoutRef = db.collection("payouts").document(payout.id)
            val walletRef = userDoc(payout.userId)
            val txRef = walletRef.collection("transactions").document()
            val cleanNote = note.trim().ifBlank { "Points refunded by admin" }.take(160)

            val refundedAmount = db.runTransaction { tx ->
                val payoutSnap = tx.get(payoutRef)
                val walletSnap = tx.get(walletRef)
                if (!payoutSnap.exists()) {
                    throw IllegalStateException("Payout record not found.")
                }
                if (!walletSnap.exists()) {
                    throw IllegalStateException("User wallet not found.")
                }
                if (payoutSnap.getBoolean("refunded") == true) {
                    throw IllegalStateException("Points were already refunded for this request.")
                }
                val spent = payoutSnap.getLong("pointsSpent") ?: payout.pointsSpent
                val currentBalance = walletSnap.getLong("pointsBalance") ?: 0L

                tx.update(
                    walletRef,
                    mapOf(
                        "pointsBalance" to (currentBalance + spent),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to payout.userId,
                        "title" to "Refund: ${payout.rewardTitle}".take(100),
                        "entryType" to TransactionType.ADMIN_ADJUST.name,
                        "pointsDelta" to spent,
                        "referenceId" to payout.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.update(
                    payoutRef,
                    mapOf(
                        "status" to PayoutStatus.CANCELLED.name,
                        "refunded" to true,
                        "adminNote" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                spent
            }.await()

            Result.success(refundedAmount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminAdjustUserCoins(
        targetUserId: String,
        deltaCoins: Long,
        reason: String = "Admin Coin Adjustment",
    ): Result<Long> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "Target user ID required" }
            require(deltaCoins != 0L && deltaCoins in -100_000L..100_000L) {
                "Coin adjustment must be between -100,000 and +100,000 (non-zero)."
            }
            val walletRef = userDoc(targetUserId)
            val txRef = walletRef.collection("transactions").document()
            val cleanReason = reason.trim().ifBlank { "Admin Adjustment" }.take(80)

            val appliedDelta = db.runTransaction { tx ->
                val snap = tx.get(walletRef)
                if (!snap.exists()) {
                    throw IllegalStateException("User wallet not found.")
                }
                val currentBalance = snap.getLong("pointsBalance") ?: 0L
                val lifetimeEarned = snap.getLong("lifetimeEarned") ?: 0L
                val nextBalance = (currentBalance + deltaCoins).coerceAtLeast(0L)
                val actualDelta = nextBalance - currentBalance
                if (actualDelta == 0L) {
                    throw IllegalStateException("User balance is already 0 Coins.")
                }
                val nextLifetime = if (actualDelta > 0L) lifetimeEarned + actualDelta else lifetimeEarned

                tx.update(
                    walletRef,
                    mapOf(
                        "pointsBalance" to nextBalance,
                        "lifetimeEarned" to nextLifetime,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                val sign = if (actualDelta > 0L) "+" else ""
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to targetUserId,
                        "title" to "$cleanReason ($sign$actualDelta Coins)".take(100),
                        "entryType" to TransactionType.ADMIN_ADJUST.name,
                        "pointsDelta" to actualDelta,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )

                actualDelta
            }.await()

            Result.success(appliedDelta)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetUserSuspended(targetUserId: String, suspended: Boolean): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "Target user ID required" }
            userDoc(targetUserId).update(
                mapOf(
                    "suspended" to suspended,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetUserBanned(targetUserId: String, banned: Boolean): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "Target user ID required" }
            userDoc(targetUserId).update(
                mapOf(
                    "banned" to banned,
                    "suspended" to banned,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResetUserDailyLimits(targetUserId: String): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "Target user ID required" }
            userDoc(targetUserId).update(
                mapOf(
                    "spinsUsedToday" to 0L,
                    "scratchUsedToday" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMathsGameCompleted(userId: String): Result<Int> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val walletRef = userDoc(uid)

            val updatedCount = db.runTransaction { tx ->
                val snap = tx.get(walletRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Wallet profile is still initializing.")
                }
                if (snap.getBoolean("banned") == true || snap.getBoolean("suspended") == true) {
                    throw IllegalStateException("Your account is restricted by admin.")
                }
                val current = (snap.getLong("mathsGamesCompleted") ?: 0L).toInt()
                val next = (current + 1).coerceAtMost(WalletProfile.MATHS_GAMES_PER_GEM)
                tx.update(
                    walletRef,
                    mapOf(
                        "mathsGamesCompleted" to next.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                next
            }.await()

            Result.success(updatedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimGreenGem(userId: String): Result<Int> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val walletRef = userDoc(uid)

            val totalGems = db.runTransaction { tx ->
                val snap = tx.get(walletRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Wallet profile is still initializing.")
                }
                if (snap.getBoolean("banned") == true || snap.getBoolean("suspended") == true) {
                    throw IllegalStateException("Your account is restricted by admin.")
                }
                val gamesDone = (snap.getLong("mathsGamesCompleted") ?: 0L).toInt()
                if (gamesDone < WalletProfile.MATHS_GAMES_PER_GEM) {
                    throw IllegalStateException("Complete all 3 maths games first to claim 1 Green Gem.")
                }
                val currentGems = (snap.getLong("greenGems") ?: 0L).toInt()
                val nextGems = currentGems + 1
                tx.update(
                    walletRef,
                    mapOf(
                        "greenGems" to nextGems.toLong(),
                        "mathsGamesCompleted" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                nextGems
            }.await()

            Result.success(totalGems)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitSuperOfferClaim(
        userId: String,
        timerElapsedSeconds: Long,
        awayAppSeconds: Long,
        sessionOpenSeconds: Long,
    ): Result<String> {
        val path = "super_offer_claims"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val walletRef = userDoc(uid)
            val claimRef = db.collection("super_offer_claims").document()
            val safeTimer = timerElapsedSeconds.coerceIn(0L, 86_400L)
            val safeAway = awayAppSeconds.coerceIn(0L, 86_400L)
            val safeSession = sessionOpenSeconds.coerceIn(0L, 86_400L)
            val userEmail = auth.currentUser?.email?.trim()?.take(120)?.ifBlank { null }

            val claimId = db.runTransaction { tx ->
                val snap = tx.get(walletRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Wallet profile is still initializing.")
                }
                if (snap.getBoolean("banned") == true || snap.getBoolean("suspended") == true) {
                    throw IllegalStateException("Your account is restricted by admin.")
                }
                val opened = (snap.getLong("superOffersOpened") ?: 0L).toInt()
                if (opened >= WalletProfile.MAX_SUPER_OFFER_OPENS) {
                    throw IllegalStateException("Maximum 50 Super Offer Boxes already opened!")
                }
                val currentGems = snap.getLong("greenGems") ?: 0L
                val required = WalletProfile.SUPER_OFFER_GEMS_REQUIRED.toLong()
                if (currentGems < required) {
                    throw IllegalStateException("Need ${required - currentGems} more Green Gems to submit the box.")
                }
                val displayName = snap.getString("displayName")?.trim()?.ifBlank { "Vault Member" }?.take(60)
                    ?: "Vault Member"
                val storedEmail = snap.getString("userEmail")?.trim()?.take(120)?.ifBlank { null } ?: userEmail

                tx.update(
                    walletRef,
                    mapOf(
                        "greenGems" to (currentGems - required),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                val claimPayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("userDisplayName", displayName)
                    if (storedEmail != null) put("userEmail", storedEmail)
                    put("gemsSpent", required)
                    put("rewardCoins", WalletProfile.SUPER_OFFER_REWARD_COINS)
                    put("adWatched", true)
                    put("installConfirmed", true)
                    put("timerElapsedSeconds", safeTimer)
                    put("awayAppSeconds", safeAway)
                    put("sessionOpenSeconds", safeSession)
                    put("status", SuperOfferStatus.PENDING.name)
                    put("refunded", false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                tx.set(claimRef, claimPayload)
                claimRef.id
            }.await()

            Result.success(claimId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminApproveSuperOfferClaim(
        claim: SuperOfferClaim,
        adminNote: String = "",
    ): Result<Int> {
        val path = "super_offer_claims/${claim.id}"
        return try {
            requireUserId()
            require(claim.id.isNotBlank() && claim.userId.isNotBlank()) { "Invalid claim record" }
            val claimRef = db.collection("super_offer_claims").document(claim.id)
            val walletRef = userDoc(claim.userId)
            val txRef = walletRef.collection("transactions").document()
            val cleanNote = adminNote.trim().take(160)

            val newOpened = db.runTransaction { tx ->
                val claimSnap = tx.get(claimRef)
                if (!claimSnap.exists()) {
                    throw IllegalStateException("Super Offer request not found.")
                }
                if (claimSnap.getString("status") != SuperOfferStatus.PENDING.name) {
                    throw IllegalStateException("This request has already been processed.")
                }
                val walletSnap = tx.get(walletRef)
                if (!walletSnap.exists()) {
                    throw IllegalStateException("User wallet no longer exists.")
                }
                val currentOpened = (walletSnap.getLong("superOffersOpened") ?: 0L).toInt()
                if (currentOpened >= WalletProfile.MAX_SUPER_OFFER_OPENS) {
                    throw IllegalStateException("User has already reached the 50 Super Offer limit.")
                }
                val rewardCoins = claimSnap.getLong("rewardCoins") ?: WalletProfile.SUPER_OFFER_REWARD_COINS
                val currentBalance = walletSnap.getLong("pointsBalance") ?: 0L
                val lifetimeEarned = walletSnap.getLong("lifetimeEarned") ?: 0L
                val updatedOpened = currentOpened + 1

                val claimUpdate = buildMap<String, Any> {
                    put("status", SuperOfferStatus.APPROVED.name)
                    if (cleanNote.isNotEmpty()) put("adminNote", cleanNote)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                tx.update(claimRef, claimUpdate)

                tx.update(
                    walletRef,
                    mapOf(
                        "pointsBalance" to (currentBalance + rewardCoins),
                        "lifetimeEarned" to (lifetimeEarned + rewardCoins),
                        "superOffersOpened" to updatedOpened.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                tx.set(
                    txRef,
                    mapOf(
                        "userId" to claim.userId,
                        "title" to "Super Offer Box #$updatedOpened Approved (+$rewardCoins Coins)",
                        "entryType" to TransactionType.SUPER_OFFER.name,
                        "pointsDelta" to rewardCoins,
                        "referenceId" to claim.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                updatedOpened
            }.await()

            Result.success(newOpened)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminRefuseSuperOfferClaim(
        claim: SuperOfferClaim,
        adminNote: String = "",
    ): Result<Long> {
        val path = "super_offer_claims/${claim.id}"
        return try {
            requireUserId()
            require(claim.id.isNotBlank() && claim.userId.isNotBlank()) { "Invalid claim record" }
            val claimRef = db.collection("super_offer_claims").document(claim.id)
            val walletRef = userDoc(claim.userId)
            val cleanNote = adminNote.trim().take(160)

            val refundedGems = db.runTransaction { tx ->
                val claimSnap = tx.get(claimRef)
                if (!claimSnap.exists()) {
                    throw IllegalStateException("Super Offer request not found.")
                }
                if (claimSnap.getString("status") != SuperOfferStatus.PENDING.name) {
                    throw IllegalStateException("This request has already been processed.")
                }
                val gems = claimSnap.getLong("gemsSpent") ?: WalletProfile.SUPER_OFFER_GEMS_REQUIRED.toLong()
                val walletSnap = tx.get(walletRef)
                if (walletSnap.exists()) {
                    val currentGems = walletSnap.getLong("greenGems") ?: 0L
                    tx.update(
                        walletRef,
                        mapOf(
                            "greenGems" to (currentGems + gems),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                val claimUpdate = buildMap<String, Any> {
                    put("status", SuperOfferStatus.REFUSED.name)
                    put("refunded", true)
                    if (cleanNote.isNotEmpty()) put("adminNote", cleanNote)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                tx.update(claimRef, claimUpdate)
                gems
            }.await()

            Result.success(refundedGems)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserSuperOfferClaim(userId: String, claimId: String): Result<Unit> {
        val path = "super_offer_claims/$claimId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(claimId.isNotBlank()) { "Claim ID must not be blank" }
            db.collection("super_offer_claims").document(claimId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteSuperOfferClaim(claimId: String): Result<Unit> {
        val path = "super_offer_claims/$claimId"
        return try {
            requireUserId()
            require(claimId.isNotBlank()) { "Claim ID must not be blank" }
            db.collection("super_offer_claims").document(claimId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserPayout(userId: String, payoutId: String): Result<Unit> {
        val path = "payouts/$payoutId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(payoutId.isNotBlank()) { "Payout ID must not be blank" }
            db.collection("payouts").document(payoutId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeletePayout(payoutId: String): Result<Unit> {
        val path = "payouts/$payoutId"
        return try {
            requireUserId()
            require(payoutId.isNotBlank()) { "Payout ID must not be blank" }
            db.collection("payouts").document(payoutId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteUserAndHistory(targetUserId: String): Result<Int> {
        val path = "users/$targetUserId"
        return try {
            val adminUid = requireUserId()
            require(targetUserId.isNotBlank()) { "Target user ID required" }
            require(targetUserId != adminUid) { "You cannot delete your own active admin account." }

            val payoutsSnap = db.collection("payouts")
                .whereEqualTo("userId", targetUserId)
                .get()
                .await()
            val claimsSnap = db.collection("super_offer_claims")
                .whereEqualTo("userId", targetUserId)
                .get()
                .await()

            val allRefs = payoutsSnap.documents.map { it.reference } + claimsSnap.documents.map { it.reference }
            allRefs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref -> batch.delete(ref) }
                batch.commit().await()
            }

            userDoc(targetUserId).delete().await()
            Result.success(allRefs.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun handleStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        userId: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    private fun starterQuests(uid: String): List<Pair<String, Map<String, Any>>> = listOf(
        "starter_quest_hydrate" to mapOf(
            "userId" to uid,
            "title" to "Morning Hydration & Stretch",
            "category" to QuestCategory.WELLNESS.name,
            "pointsReward" to 30L,
            "completedCount" to 0L,
            "repeatableDaily" to true,
            "archived" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
        "starter_quest_focus" to mapOf(
            "userId" to uid,
            "title" to "25-Min Deep Focus Sprint",
            "category" to QuestCategory.FOCUS.name,
            "pointsReward" to 60L,
            "completedCount" to 0L,
            "repeatableDaily" to true,
            "archived" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
        "starter_quest_walk" to mapOf(
            "userId" to uid,
            "title" to "Unplugged Sunset Walk",
            "category" to QuestCategory.DAILY.name,
            "pointsReward" to 45L,
            "completedCount" to 0L,
            "repeatableDaily" to true,
            "archived" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
        "starter_quest_milestone" to mapOf(
            "userId" to uid,
            "title" to "Weekly Digital Declutter",
            "category" to QuestCategory.MILESTONE.name,
            "pointsReward" to 120L,
            "completedCount" to 0L,
            "repeatableDaily" to false,
            "archived" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
    )

    private fun giftCardStarterRewards(uid: String): List<Pair<String, Map<String, Any>>> = listOf(
        "starter_reward_upi_10" to mapOf(
            "userId" to uid,
            "title" to "₹10 UPI Gift Voucher",
            "description" to "Redeem 1,200 coins for a ₹10 UPI reward voucher.",
            "category" to RewardCategory.TREAT.name,
            "pointsCost" to 1200L,
            "redeemedCount" to 0L,
            "iconKey" to RewardIconKey.UPI.name,
            "featured" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
        "starter_reward_play_10" to mapOf(
            "userId" to uid,
            "title" to "₹10 Google Play Card",
            "description" to "Redeem 1,200 coins for a ₹10 Google Play gift card.",
            "category" to RewardCategory.CUSTOM.name,
            "pointsCost" to 1200L,
            "redeemedCount" to 0L,
            "iconKey" to RewardIconKey.PLAY_CARD.name,
            "featured" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
        "starter_reward_amazon_10" to mapOf(
            "userId" to uid,
            "title" to "₹10 Amazon Gift Card",
            "description" to "Redeem 1,200 coins for a ₹10 Amazon Pay gift card.",
            "category" to RewardCategory.TREAT.name,
            "pointsCost" to 1200L,
            "redeemedCount" to 0L,
            "iconKey" to RewardIconKey.AMAZON.name,
            "featured" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
        "starter_reward_upi_50" to mapOf(
            "userId" to uid,
            "title" to "₹50 UPI Gift Voucher",
            "description" to "Redeem 6,000 coins for a ₹50 UPI reward voucher.",
            "category" to RewardCategory.TREAT.name,
            "pointsCost" to 6000L,
            "redeemedCount" to 0L,
            "iconKey" to RewardIconKey.UPI.name,
            "featured" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
        "starter_reward_play_50" to mapOf(
            "userId" to uid,
            "title" to "₹50 Google Play Card",
            "description" to "Redeem 6,000 coins for a ₹50 Google Play gift card.",
            "category" to RewardCategory.CUSTOM.name,
            "pointsCost" to 6000L,
            "redeemedCount" to 0L,
            "iconKey" to RewardIconKey.PLAY_CARD.name,
            "featured" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
        "starter_reward_amazon_50" to mapOf(
            "userId" to uid,
            "title" to "₹50 Amazon Gift Card",
            "description" to "Redeem 6,000 coins for a ₹50 Amazon Pay gift card.",
            "category" to RewardCategory.TREAT.name,
            "pointsCost" to 6000L,
            "redeemedCount" to 0L,
            "iconKey" to RewardIconKey.AMAZON.name,
            "featured" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
        "starter_reward_upi_100" to mapOf(
            "userId" to uid,
            "title" to "₹100 UPI Gift Voucher",
            "description" to "Redeem 12,000 coins for a ₹100 UPI reward voucher.",
            "category" to RewardCategory.TREAT.name,
            "pointsCost" to 12000L,
            "redeemedCount" to 0L,
            "iconKey" to RewardIconKey.UPI.name,
            "featured" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
        "starter_reward_play_100" to mapOf(
            "userId" to uid,
            "title" to "₹100 Google Play Card",
            "description" to "Redeem 12,000 coins for a ₹100 Google Play gift card.",
            "category" to RewardCategory.CUSTOM.name,
            "pointsCost" to 12000L,
            "redeemedCount" to 0L,
            "iconKey" to RewardIconKey.PLAY_CARD.name,
            "featured" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
        "starter_reward_amazon_100" to mapOf(
            "userId" to uid,
            "title" to "₹100 Amazon Gift Card",
            "description" to "Redeem 12,000 coins for a ₹100 Amazon Pay gift card.",
            "category" to RewardCategory.TREAT.name,
            "pointsCost" to 12000L,
            "redeemedCount" to 0L,
            "iconKey" to RewardIconKey.AMAZON.name,
            "featured" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
        "starter_reward_upi_250" to mapOf(
            "userId" to uid,
            "title" to "₹250 UPI Max Payout",
            "description" to "Maximum payout tier! Redeem 30,000 coins for ₹250 UPI.",
            "category" to RewardCategory.TREAT.name,
            "pointsCost" to AppSettings.MAX_PAYOUT_COINS,
            "redeemedCount" to 0L,
            "iconKey" to RewardIconKey.UPI.name,
            "featured" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
        "starter_reward_play_250" to mapOf(
            "userId" to uid,
            "title" to "₹250 Google Play Card",
            "description" to "Maximum payout tier! Redeem 30,000 coins for ₹250 Play Card.",
            "category" to RewardCategory.CUSTOM.name,
            "pointsCost" to AppSettings.MAX_PAYOUT_COINS,
            "redeemedCount" to 0L,
            "iconKey" to RewardIconKey.PLAY_CARD.name,
            "featured" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
        "starter_reward_amazon_250" to mapOf(
            "userId" to uid,
            "title" to "₹250 Amazon Gift Card",
            "description" to "Maximum payout tier! Redeem 30,000 coins for ₹250 Amazon Card.",
            "category" to RewardCategory.TREAT.name,
            "pointsCost" to AppSettings.MAX_PAYOUT_COINS,
            "redeemedCount" to 0L,
            "iconKey" to RewardIconKey.AMAZON.name,
            "featured" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
    )

    private fun starterRewards(uid: String): List<Pair<String, Map<String, Any>>> =
        giftCardStarterRewards(uid) + listOf(
            "starter_reward_coffee" to mapOf(
                "userId" to uid,
                "title" to "Specialty Coffee Treat",
                "description" to "Grab your favorite iced latte or matcha from a local cafe.",
                "category" to RewardCategory.TREAT.name,
                "pointsCost" to 120L,
                "redeemedCount" to 0L,
                "iconKey" to RewardIconKey.COFFEE.name,
                "featured" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            "starter_reward_gaming" to mapOf(
                "userId" to uid,
                "title" to "Guilt-Free Gaming Hour",
                "description" to "One full hour of uninterrupted couch co-op or solo play.",
                "category" to RewardCategory.LEISURE.name,
                "pointsCost" to 180L,
                "redeemedCount" to 0L,
                "iconKey" to RewardIconKey.GAMING.name,
                "featured" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            "starter_reward_movie" to mapOf(
                "userId" to uid,
                "title" to "Weekend Cinema Night",
                "description" to "Tickets, popcorn, and a premiere film without checking emails.",
                "category" to RewardCategory.EXPERIENCE.name,
                "pointsCost" to 350L,
                "redeemedCount" to 0L,
                "iconKey" to RewardIconKey.MOVIE.name,
                "featured" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            "starter_reward_book" to mapOf(
                "userId" to uid,
                "title" to "New Hardcover Book",
                "description" to "Pick up the next title sitting on your reading wishlist.",
                "category" to RewardCategory.CUSTOM.name,
                "pointsCost" to 500L,
                "redeemedCount" to 0L,
                "iconKey" to RewardIconKey.BOOK.name,
                "featured" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )

    companion object {
        val UPI_REGEX = Regex("^[a-zA-Z0-9._\\-]{2,}@[a-zA-Z0-9]{2,}$")
        val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

        fun isValidDestination(method: PayoutMethod, input: String): Boolean {
            val trimmed = input.trim()
            return when (method) {
                PayoutMethod.UPI -> UPI_REGEX.matches(trimmed)
                PayoutMethod.PLAY_CARD, PayoutMethod.AMAZON -> EMAIL_REGEX.matches(trimmed)
                PayoutMethod.OTHER -> true
            }
        }

        fun currentIsoDate(): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return fmt.format(Calendar.getInstance().time)
        }

        fun yesterdayIsoDate(): String {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -1)
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return fmt.format(cal.time)
        }
    }
}
