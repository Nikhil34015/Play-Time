package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.auth.AdminAuthManager
import com.example.ui.theme.AdminBorderGlow
import com.example.ui.theme.AdminCarbonSurface
import com.example.ui.theme.AdminCrimson
import com.example.ui.theme.AdminCrimsonContainer
import com.example.ui.theme.AdminCyberGold
import com.example.ui.theme.AdminEmeraldContainer
import com.example.ui.theme.AdminNeonEmerald
import com.example.ui.theme.AdminObsidianBg
import com.example.ui.theme.AdminTextPrimary
import com.example.ui.theme.AdminTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun AdminChangeLoginCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var usingCustom by remember { mutableStateOf(AdminAuthManager.isUsingCustomOverride(context)) }
    val hasSecretsDefault = remember { AdminAuthManager.isBuildConfigConfigured() }
    var hasCustomReset by remember { mutableStateOf(AdminAuthManager.hasCustomResetCode(context)) }
    val hasSecretsReset = remember { AdminAuthManager.isResetCodeBuildConfigConfigured() }

    var currentPassword by remember { mutableStateOf("") }
    var newUsername by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var newResetCode by remember { mutableStateOf("") }
    var showPasswords by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var successMsg by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AdminNeonEmerald,
        unfocusedBorderColor = AdminBorderGlow,
        focusedTextColor = AdminTextPrimary,
        unfocusedTextColor = AdminTextPrimary,
        focusedLabelColor = AdminNeonEmerald,
        unfocusedLabelColor = AdminTextSecondary,
    )

    val visual = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation()

    Surface(
        shape = MaterialTheme.shapes.large,
        color = AdminCarbonSurface,
        border = BorderStroke(1.dp, AdminBorderGlow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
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
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = AdminCyberGold,
                    )
                    Column {
                        Text(
                            text = "Change Admin Login",
                            style = MaterialTheme.typography.titleMedium,
                            color = AdminTextPrimary,
                        )
                        Text(
                            text = if (usingCustom) {
                                "Using custom device login (saved securely)"
                            } else {
                                "Using AI Studio Secrets default"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminTextSecondary,
                        )
                    }
                }
                IconButton(
                    onClick = { showPasswords = !showPasswords },
                    modifier = Modifier.testTag("admin_change_toggle_visibility"),
                ) {
                    Icon(
                        imageVector = if (showPasswords) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (showPasswords) "Hide passwords" else "Show passwords",
                        tint = AdminTextSecondary,
                    )
                }
            }

            OutlinedTextField(
                value = currentPassword,
                onValueChange = {
                    currentPassword = it
                    errorMsg = null
                    successMsg = null
                },
                label = { Text("Current Password") },
                singleLine = true,
                enabled = !isSaving,
                visualTransformation = visual,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next,
                ),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_current_password_input"),
            )

            OutlinedTextField(
                value = newUsername,
                onValueChange = {
                    newUsername = it
                    errorMsg = null
                    successMsg = null
                },
                label = { Text("New Username (min 4 chars)") },
                singleLine = true,
                enabled = !isSaving,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Next,
                ),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_new_username_input"),
            )

            OutlinedTextField(
                value = newPassword,
                onValueChange = {
                    newPassword = it
                    errorMsg = null
                    successMsg = null
                },
                label = { Text("New Password (min 6 chars)") },
                singleLine = true,
                enabled = !isSaving,
                visualTransformation = visual,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next,
                ),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_new_password_input"),
            )

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    errorMsg = null
                    successMsg = null
                },
                label = { Text("Confirm New Password") },
                singleLine = true,
                enabled = !isSaving,
                visualTransformation = visual,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_confirm_new_password_input"),
            )

            AnimatedVisibility(visible = successMsg != null) {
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
                            text = successMsg.orEmpty(),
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

            Button(
                onClick = {
                    if (newPassword.trim() != confirmPassword.trim()) {
                        errorMsg = "New password and confirm password do not match."
                        return@Button
                    }
                    isSaving = true
                    errorMsg = null
                    successMsg = null
                    scope.launch {
                        val result = withContext(Dispatchers.Default) {
                            AdminAuthManager.updateAdminCredentials(
                                context = context,
                                currentPassword = currentPassword,
                                newUsername = newUsername,
                                newPassword = newPassword,
                            )
                        }
                        isSaving = false
                        result.fold(
                            onSuccess = {
                                usingCustom = true
                                currentPassword = ""
                                newUsername = ""
                                newPassword = ""
                                confirmPassword = ""
                                successMsg = "Admin username & password updated securely on this device!"
                            },
                            onFailure = { err ->
                                errorMsg = err.message ?: "Could not update admin login."
                            },
                        )
                    }
                },
                enabled = !isSaving &&
                    currentPassword.isNotBlank() &&
                    newUsername.isNotBlank() &&
                    newPassword.isNotBlank() &&
                    confirmPassword.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AdminCyberGold,
                    contentColor = AdminObsidianBg,
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_save_new_login_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = AdminObsidianBg,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("Save New Username & Password")
                }
            }

            if (usingCustom && hasSecretsDefault) {
                OutlinedButton(
                    onClick = {
                        AdminAuthManager.resetToBuildConfigDefault(context)
                            .onSuccess {
                                usingCustom = false
                                successMsg = "Reset back to AI Studio Secrets default."
                                errorMsg = null
                            }
                            .onFailure { err ->
                                errorMsg = err.message
                            }
                    },
                    enabled = !isSaving,
                    border = BorderStroke(1.dp, AdminCrimson.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCrimson),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_reset_login_default_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset to Secrets Default")
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when {
                    hasCustomReset -> "Reset Code: Custom device code is active"
                    hasSecretsReset -> "Reset Code: Using AI Studio Secrets default"
                    else -> "Reset Code: Not set yet — enter Current Password & set one below"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (hasCustomReset || hasSecretsReset) AdminNeonEmerald else AdminCyberGold,
            )

            OutlinedTextField(
                value = newResetCode,
                onValueChange = {
                    newResetCode = it
                    errorMsg = null
                    successMsg = null
                },
                label = { Text("Set / Change Reset Code (min 6 chars)") },
                singleLine = true,
                enabled = !isSaving,
                visualTransformation = visual,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_new_reset_code_input"),
            )

            OutlinedButton(
                onClick = {
                    isSaving = true
                    errorMsg = null
                    successMsg = null
                    scope.launch {
                        val result = withContext(Dispatchers.Default) {
                            AdminAuthManager.updateResetCode(
                                context = context,
                                currentPassword = currentPassword,
                                newResetCode = newResetCode,
                            )
                        }
                        isSaving = false
                        result.fold(
                            onSuccess = {
                                hasCustomReset = true
                                newResetCode = ""
                                currentPassword = ""
                                successMsg = "Admin reset code saved securely on this device!"
                            },
                            onFailure = { err ->
                                errorMsg = err.message ?: "Could not save reset code."
                            },
                        )
                    }
                },
                enabled = !isSaving && currentPassword.isNotBlank() && newResetCode.isNotBlank(),
                border = BorderStroke(1.dp, AdminNeonEmerald.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminNeonEmerald),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_save_reset_code_button"),
            ) {
                Text("Save Reset Code")
            }

            Text(
                text = "To change defaults across all phones, update ADMIN_USERNAME, ADMIN_PASSWORD & ADMIN_RESET_CODE in AI Studio Secrets and rebuild.",
                style = MaterialTheme.typography.labelSmall,
                color = AdminTextSecondary,
            )
        }
    }
}
