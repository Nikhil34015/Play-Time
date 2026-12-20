package com.example.auth

import android.content.Context
import android.util.Base64
import com.example.BuildConfig
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object AdminAuthManager {
    private const val PREFS_NAME = "playtime_admin_auth"
    private const val KEY_SALT = "admin_salt"
    private const val KEY_USER_HASH = "admin_user_hash"
    private const val KEY_PASS_HASH = "admin_pass_hash"
    private const val KEY_RESET_SALT = "admin_reset_salt"
    private const val KEY_RESET_HASH = "admin_reset_hash"
    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256

    private const val UNSET_PLACEHOLDER = "SET_IN_SECRETS"

    fun isResetCodeBuildConfigConfigured(): Boolean =
        BuildConfig.ADMIN_RESET_CODE.isNotBlank() &&
            BuildConfig.ADMIN_RESET_CODE != UNSET_PLACEHOLDER

    fun hasCustomResetCode(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hasHash = !prefs.getString(KEY_RESET_HASH, null).isNullOrBlank()
        val hasSalt = !prefs.getString(KEY_RESET_SALT, null).isNullOrBlank()
        return hasHash && hasSalt
    }

    fun isAnyResetCodeConfigured(context: Context): Boolean =
        hasCustomResetCode(context) || isResetCodeBuildConfigConfigured()

    fun isBuildConfigConfigured(): Boolean =
        BuildConfig.ADMIN_USERNAME.isNotBlank() &&
            BuildConfig.ADMIN_PASSWORD.isNotBlank() &&
            BuildConfig.ADMIN_USERNAME != UNSET_PLACEHOLDER &&
            BuildConfig.ADMIN_PASSWORD != UNSET_PLACEHOLDER

    private fun hasCustomOverride(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hasUser = !prefs.getString(KEY_USER_HASH, null).isNullOrBlank()
        val hasPass = !prefs.getString(KEY_PASS_HASH, null).isNullOrBlank()
        val hasSalt = !prefs.getString(KEY_SALT, null).isNullOrBlank()
        return hasUser && hasPass && hasSalt
    }

    fun isUsingCustomOverride(context: Context): Boolean = hasCustomOverride(context)

    fun isFirstRunSetupNeeded(context: Context): Boolean {
        if (hasCustomOverride(context)) return false
        if (isBuildConfigConfigured()) return false
        return true
    }

    fun claimAdminCredentials(
        context: Context,
        username: String,
        password: String,
    ): Result<Unit> {
        if (!isFirstRunSetupNeeded(context)) {
            return Result.failure(IllegalStateException("Admin credentials are already configured."))
        }
        return saveHashedCredentials(context, username, password)
    }

    /**
     * Constant-time verification of the admin reset code against either the
     * device-saved PBKDF2 hash or [BuildConfig.ADMIN_RESET_CODE].
     */
    fun verifyResetCode(context: Context, resetCode: String): Boolean {
        val cleanCode = resetCode.trim()
        if (cleanCode.isEmpty()) return false

        if (hasCustomResetCode(context)) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val saltB64 = prefs.getString(KEY_RESET_SALT, null) ?: return false
            val hashB64 = prefs.getString(KEY_RESET_HASH, null) ?: return false
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val storedHash = Base64.decode(hashB64, Base64.NO_WRAP)
            return MessageDigest.isEqual(pbkdf2(cleanCode, salt), storedHash)
        }

        if (isResetCodeBuildConfigConfigured()) {
            return MessageDigest.isEqual(
                sha256(cleanCode),
                sha256(BuildConfig.ADMIN_RESET_CODE.trim()),
            )
        }

        return false
    }

    /**
     * Resets the admin username and password after re-verifying [resetCode].
     */
    fun setCredentialsWithResetCode(
        context: Context,
        resetCode: String,
        username: String,
        password: String,
    ): Result<Unit> {
        if (!isAnyResetCodeConfigured(context)) {
            return Result.failure(
                IllegalStateException("Reset code is not configured yet. Set ADMIN_RESET_CODE in AI Studio Secrets or inside Admin Profile.")
            )
        }
        if (!verifyResetCode(context, resetCode)) {
            return Result.failure(
                SecurityException("Invalid reset code. Please check your code and try again.")
            )
        }
        return saveHashedCredentials(context, username, password)
    }

    /**
     * Saves or updates the device-local reset code after verifying [currentPassword].
     */
    fun updateResetCode(
        context: Context,
        currentPassword: String,
        newResetCode: String,
    ): Result<Unit> {
        val cleanCurrent = currentPassword.trim()
        if (cleanCurrent.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter your current admin password."))
        }
        if (!verifyPasswordOnly(context, cleanCurrent)) {
            return Result.failure(IllegalArgumentException("Current password is incorrect."))
        }
        val cleanCode = newResetCode.trim()
        if (cleanCode.length < 6) {
            return Result.failure(IllegalArgumentException("Reset code must be at least 6 characters."))
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(cleanCode, salt)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_RESET_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_RESET_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .apply()
        return Result.success(Unit)
    }

    /**
     * Changes the admin username and password on this device after verifying [currentPassword].
     * Stored as salted PBKDF2WithHmacSHA256 hashes (never plaintext).
     */
    fun updateAdminCredentials(
        context: Context,
        currentPassword: String,
        newUsername: String,
        newPassword: String,
    ): Result<Unit> {
        val cleanCurrent = currentPassword.trim()
        if (cleanCurrent.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter your current password."))
        }
        if (!verifyPasswordOnly(context, cleanCurrent)) {
            return Result.failure(IllegalArgumentException("Current password is incorrect."))
        }
        return saveHashedCredentials(context, newUsername, newPassword)
    }

    fun resetToBuildConfigDefault(context: Context): Result<Unit> {
        if (!isBuildConfigConfigured()) {
            return Result.failure(
                IllegalStateException("No default credentials configured in AI Studio Secrets.")
            )
        }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove(KEY_SALT)
            .remove(KEY_USER_HASH)
            .remove(KEY_PASS_HASH)
            .apply()
        return Result.success(Unit)
    }

    private fun saveHashedCredentials(
        context: Context,
        username: String,
        password: String,
    ): Result<Unit> {
        val cleanUser = username.trim()
        val cleanPass = password.trim()
        if (cleanUser.length < 4 || cleanPass.length < 6) {
            return Result.failure(
                IllegalArgumentException("Username must be at least 4 characters and password at least 6 characters.")
            )
        }

        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val userHash = pbkdf2(cleanUser.lowercase(java.util.Locale.ROOT), salt)
        val passHash = pbkdf2(cleanPass, salt)

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_USER_HASH, Base64.encodeToString(userHash, Base64.NO_WRAP))
            .putString(KEY_PASS_HASH, Base64.encodeToString(passHash, Base64.NO_WRAP))
            .apply()

        return Result.success(Unit)
    }

    private fun verifyPasswordOnly(context: Context, cleanPass: String): Boolean {
        if (hasCustomOverride(context)) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val saltB64 = prefs.getString(KEY_SALT, null) ?: return false
            val passHashB64 = prefs.getString(KEY_PASS_HASH, null) ?: return false
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val storedPassHash = Base64.decode(passHashB64, Base64.NO_WRAP)
            return MessageDigest.isEqual(pbkdf2(cleanPass, salt), storedPassHash)
        }
        if (isBuildConfigConfigured()) {
            return MessageDigest.isEqual(
                sha256(cleanPass),
                sha256(BuildConfig.ADMIN_PASSWORD.trim()),
            )
        }
        return false
    }

    fun verifyAdminLogin(
        context: Context,
        username: String,
        password: String,
    ): Boolean {
        val cleanUser = username.trim()
        val cleanPass = password.trim()
        if (cleanUser.isEmpty() || cleanPass.isEmpty()) return false

        if (hasCustomOverride(context)) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val saltB64 = prefs.getString(KEY_SALT, null) ?: return false
            val userHashB64 = prefs.getString(KEY_USER_HASH, null) ?: return false
            val passHashB64 = prefs.getString(KEY_PASS_HASH, null) ?: return false

            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val storedUserHash = Base64.decode(userHashB64, Base64.NO_WRAP)
            val storedPassHash = Base64.decode(passHashB64, Base64.NO_WRAP)

            val userLowerHash = pbkdf2(cleanUser.lowercase(java.util.Locale.ROOT), salt)
            // Backwards compatibility if an older device saved a mixed-case hash
            val userExactHash = pbkdf2(cleanUser, salt)
            val candidatePassHash = pbkdf2(cleanPass, salt)

            val userOk = MessageDigest.isEqual(userLowerHash, storedUserHash) ||
                MessageDigest.isEqual(userExactHash, storedUserHash)
            val passOk = MessageDigest.isEqual(candidatePassHash, storedPassHash)
            return userOk && passOk
        }

        if (isBuildConfigConfigured()) {
            val userMatches = MessageDigest.isEqual(
                sha256(cleanUser.lowercase(java.util.Locale.ROOT)),
                sha256(BuildConfig.ADMIN_USERNAME.trim().lowercase(java.util.Locale.ROOT)),
            )
            val passMatches = MessageDigest.isEqual(
                sha256(cleanPass),
                sha256(BuildConfig.ADMIN_PASSWORD.trim()),
            )
            return userMatches && passMatches
        }

        return false
    }

    private fun pbkdf2(value: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(value.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val factory = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        } catch (_: java.security.NoSuchAlgorithmException) {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
        }
        return factory.generateSecret(spec).encoded
    }

    private fun sha256(value: String): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
}
