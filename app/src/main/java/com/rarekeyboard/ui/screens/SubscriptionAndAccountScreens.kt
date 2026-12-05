package com.rarekeyboard.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rarekeyboard.model.KeyShape
import com.rarekeyboard.model.SubscriptionPlan
import com.rarekeyboard.model.ThemeBrightnessMode
import com.rarekeyboard.ui.RareKeyboardViewModel
import com.rarekeyboard.ui.components.KeyboardPreviewCard

@Composable
fun SubscriptionScreen(
    viewModel: RareKeyboardViewModel,
    onOpenPaymentHistory: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val plans by viewModel.subscriptionPlans.collectAsStateWithLifecycle()
    val plansLoading by viewModel.plansLoading.collectAsStateWithLifecycle()
    val plansError by viewModel.plansError.collectAsStateWithLifecycle()
    val userCountry by viewModel.userCountry.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()

    var selectedPlan by remember { mutableStateOf<SubscriptionPlan?>(null) }
    var selectedMethod by remember { mutableStateOf("") }
    var transactionId by remember { mutableStateOf("") }
    var referenceNumber by remember { mutableStateOf("") }

    val filteredPlans = remember(plans, userCountry) {
        if (userCountry == "ALL") plans
        else plans.filter {
            it.country.equals(userCountry, ignoreCase = true) ||
                it.country.equals("GLOBAL", ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Pro Subscription", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Ad-Free experience & premium theme access",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = { viewModel.refreshSubscriptionPlans() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh plans")
                    }
                    IconButton(
                        onClick = onOpenPaymentHistory,
                        modifier = Modifier.testTag("open_payment_history_button")
                    ) {
                        Icon(Icons.Default.History, contentDescription = "Payment History")
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (userProfile?.hasActiveSubscription == true) {
                                "Active Plan: ${userProfile?.activePlanName}"
                            } else {
                                "Current Status: Free Tier"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = if (userProfile?.hasActiveSubscription == true) {
                                "Ads disabled • Verified by Admin"
                            } else {
                                "Manual verification via bKash, Nagad (BD) or UPI (India)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            Text("Country & Payment Region", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("BD" to "Bangladesh", "IN" to "India", "ALL" to "All Regions").forEach { (code, label) ->
                    FilterChip(
                        selected = userCountry == code,
                        onClick = { viewModel.setUserCountry(code) },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (plansLoading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }

        if (plansError != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Text(plansError ?: "", modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (!plansLoading && filteredPlans.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("No Plans Published for This Region", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Subscription plans and regional payment instructions are loaded directly from Firestore (`subscriptions` and `appSettings/global`) as configured by your Admin Panel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(filteredPlans, key = { it.planId }) { plan ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(plan.planName, style = MaterialTheme.typography.titleLarge)
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = plan.priceDisplay.ifBlank { "${plan.priceAmount} ${plan.currency}" },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (plan.description.isNotBlank()) {
                        Text(plan.description, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        "Duration: ${plan.durationDays} days • Region: ${plan.country}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            if (currentUser == null) {
                                viewModel.postMessage("Please sign in on Profile tab before submitting a payment")
                                onOpenProfile()
                            } else {
                                val defaultMethods = plan.paymentMethods.ifEmpty {
                                    if (plan.country.equals("IN", ignoreCase = true)) listOf("UPI")
                                    else listOf("bKash", "Nagad")
                                }
                                selectedMethod = defaultMethods.first()
                                selectedPlan = plan
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("subscribe_plan_${plan.planId}")
                    ) {
                        Text("Select & Pay Manually")
                    }
                }
            }
        }
    }

    selectedPlan?.let { plan ->
        val methods = plan.paymentMethods.ifEmpty {
            if (plan.country.equals("IN", ignoreCase = true)) listOf("UPI")
            else listOf("bKash", "Nagad")
        }
        val paymentDetailText = when {
            selectedMethod.equals("bKash", ignoreCase = true) ->
                "bKash Number: ${appSettings?.bkashNumber?.ifBlank { "Configured by Admin in appSettings" }}\n${appSettings?.bkashInstructions.orEmpty()}"
            selectedMethod.equals("Nagad", ignoreCase = true) ->
                "Nagad Number: ${appSettings?.nagadNumber?.ifBlank { "Configured by Admin in appSettings" }}\n${appSettings?.nagadInstructions.orEmpty()}"
            else ->
                "UPI ID: ${appSettings?.upiId?.ifBlank { "Configured by Admin in appSettings" }}\n${appSettings?.upiInstructions.orEmpty()}"
        }

        AlertDialog(
            onDismissRequest = { selectedPlan = null },
            title = { Text("Manual Payment • ${plan.planName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        methods.forEach { method ->
                            FilterChip(
                                selected = selectedMethod == method,
                                onClick = { selectedMethod = method },
                                label = { Text(method) }
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = paymentDetailText.trim(),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    OutlinedTextField(
                        value = transactionId,
                        onValueChange = { transactionId = it },
                        label = { Text("Transaction ID *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("payment_txid_input")
                    )
                    OutlinedTextField(
                        value = referenceNumber,
                        onValueChange = { referenceNumber = it },
                        label = { Text("Sender Phone / Reference Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("payment_ref_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitManualPayment(
                            plan = plan,
                            paymentMethod = selectedMethod,
                            transactionId = transactionId,
                            referenceNumber = referenceNumber,
                            onSuccess = {
                                transactionId = ""
                                referenceNumber = ""
                                selectedPlan = null
                                onOpenPaymentHistory()
                            }
                        )
                    },
                    enabled = transactionId.isNotBlank(),
                    modifier = Modifier.testTag("submit_payment_button")
                ) {
                    Text("Submit Request")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedPlan = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun PaymentHistoryScreen(
    viewModel: RareKeyboardViewModel
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val payments by viewModel.paymentHistory.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Payment History", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Track manual payment requests and Admin verification status.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (currentUser == null) {
            item {
                Card(shape = RoundedCornerShape(18.dp)) {
                    Text(
                        "Sign in on the Profile screen to view your submitted payment history.",
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else if (payments.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(18.dp)) {
                    Text(
                        "No payment requests submitted yet.",
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(payments, key = { it.paymentId }) { p ->
                val statusColor = when (p.status.lowercase()) {
                    "approved" -> Color(0xFF22C55E)
                    "rejected" -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.tertiary
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(p.planName, style = MaterialTheme.typography.titleMedium)
                            Surface(
                                color = statusColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = p.status.replaceFirstChar { it.uppercase() },
                                    color = statusColor,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            "${p.paymentMethod} • ${p.amountDisplay.ifBlank { "${p.amount} ${p.currency}" }}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "TxID: ${p.transactionId}" + if (p.referenceNumber.isNotBlank()) " • Ref: ${p.referenceNumber}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (p.adminNote.isNotBlank()) {
                            Text(
                                "Admin Note: ${p.adminNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserProfileScreen(
    viewModel: RareKeyboardViewModel,
    onOpenSubscription: () -> Unit,
    onOpenPaymentHistory: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val authLoading by viewModel.authLoading.collectAsStateWithLifecycle()

    var isSignUpMode by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Account & Sync", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Guest mode works offline for typing & local themes. Sign in to sync favorite themes, publish public themes, and manage subscriptions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (currentUser == null) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            if (isSignUpMode) "Create Rare Account" else "Sign In to Rare Keyboard",
                            style = MaterialTheme.typography.titleLarge
                        )

                        Button(
                            onClick = { activity?.let { viewModel.signInWithGoogle(it) } },
                            enabled = !authLoading && activity != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            if (authLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Sign in with Google")
                            }
                        }

                        Text(
                            "Or continue with Email & Password",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (isSignUpMode) {
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it },
                                label = { Text("Display Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("auth_name_input")
                            )
                        }
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it },
                            label = { Text("Email Address") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
                        )
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it },
                            label = { Text("Password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
                        )

                        OutlinedButton(
                            onClick = {
                                if (isSignUpMode) {
                                    viewModel.signUpWithEmail(nameInput, emailInput, passwordInput)
                                } else {
                                    viewModel.signInWithEmail(emailInput, passwordInput)
                                }
                            },
                            enabled = !authLoading && emailInput.isNotBlank() && passwordInput.length >= 6,
                            modifier = Modifier.fillMaxWidth().testTag("email_auth_submit_button")
                        ) {
                            Text(if (isSignUpMode) "Create Account" else "Login with Email")
                        }

                        TextButton(
                            onClick = { isSignUpMode = !isSignUpMode },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                if (isSignUpMode) "Already have an account? Login"
                                else "New user? Create an account"
                            )
                        }
                    }
                }
            }
        } else {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = userProfile?.displayName?.ifBlank { currentUser?.displayName ?: "Rare User" }
                                        ?: currentUser?.displayName ?: "Rare User",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = currentUser?.email ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (userProfile?.hasActiveSubscription == true) {
                                    "Subscription: ${userProfile?.activePlanName} (Ad-Free Active)"
                                } else {
                                    "Plan: Free Tier"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = onOpenSubscription,
                                modifier = Modifier.weight(1f)
                            ) { Text("Upgrade Pro") }
                            OutlinedButton(
                                onClick = onOpenPaymentHistory,
                                modifier = Modifier.weight(1f)
                            ) { Text("Payments") }
                        }

                        TextButton(
                            onClick = { viewModel.signOut(context) },
                            modifier = Modifier.align(Alignment.End).testTag("sign_out_button")
                        ) {
                            Icon(Icons.Default.Logout, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Logout")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacySettingsScreen(
    viewModel: RareKeyboardViewModel
) {
    val config by viewModel.keyboardConfig.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Privacy & Security", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Transparent local-first privacy controls for Rare Keyboard.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Zero Keystroke Telemetry", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "• Passwords & sensitive fields automatically disable suggestions, clipboard capture, shortcuts, and translation.\n" +
                            "• Ordinary keystrokes are NEVER uploaded to Firebase.\n" +
                            "• Translation only sends text you explicitly trigger via the Translate button.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PrivacyToggleRow(
                        title = "Incognito Keyboard Mode",
                        subtitle = "Pause clipboard capture, emoji usage history, and learning.",
                        checked = config.incognitoMode,
                        testTag = "privacy_incognito_switch"
                    ) { on -> viewModel.updateKeyboardConfig { it.copy(incognitoMode = on) } }

                    PrivacyToggleRow(
                        title = "Clipboard History",
                        subtitle = "Remember copied snippets locally on-device.",
                        checked = config.clipboardHistoryEnabled,
                        testTag = "privacy_clipboard_switch"
                    ) { on -> viewModel.updateKeyboardConfig { it.copy(clipboardHistoryEnabled = on) } }

                    PrivacyToggleRow(
                        title = "Text Shortcuts Expansion",
                        subtitle = "Expand local abbreviations on Space.",
                        checked = config.textShortcutsEnabled,
                        testTag = "privacy_shortcuts_switch"
                    ) { on -> viewModel.updateKeyboardConfig { it.copy(textShortcutsEnabled = on) } }

                    OutlinedButton(
                        onClick = {
                            viewModel.clearAllClipboard()
                            viewModel.postMessage("Local clipboard history cleared")
                        },
                        modifier = Modifier.fillMaxWidth().testTag("privacy_clear_clipboard_button")
                    ) {
                        Text("Erase All Local Clipboard History")
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(testTag))
    }
}

@Composable
fun KeyboardSettingsScreen(
    viewModel: RareKeyboardViewModel
) {
    val config by viewModel.keyboardConfig.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Keyboard Customization", style = MaterialTheme.typography.headlineMedium)
            Text(
                "All changes apply immediately to the live Rare Keyboard.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            KeyboardPreviewCard(config = config)
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Dimensions & Typography", style = MaterialTheme.typography.titleMedium)

                    Text("Font Size: ${config.fontSizeSp.toInt()} sp")
                    Slider(
                        value = config.fontSizeSp,
                        onValueChange = { v -> viewModel.updateKeyboardConfig { it.copy(fontSizeSp = v) } },
                        valueRange = 14f..24f
                    )

                    Text("Key Scale: ${(config.keySizeScale * 100).toInt()}%")
                    Slider(
                        value = config.keySizeScale,
                        onValueChange = { v -> viewModel.updateKeyboardConfig { it.copy(keySizeScale = v) } },
                        valueRange = 0.85f..1.20f
                    )

                    Text("Keyboard Height: ${config.keyboardHeightDp} dp")
                    Slider(
                        value = config.keyboardHeightDp.toFloat(),
                        onValueChange = { v -> viewModel.updateKeyboardConfig { it.copy(keyboardHeightDp = v.toInt()) } },
                        valueRange = 210f..320f
                    )

                    Text("Key Transparency: ${(config.keyBackgroundAlpha * 100).toInt()}%")
                    Slider(
                        value = config.keyBackgroundAlpha,
                        onValueChange = { v -> viewModel.updateKeyboardConfig { it.copy(keyBackgroundAlpha = v) } },
                        valueRange = 0.25f..1.0f
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Key Shape, Borders & Theme Mode", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyShape.entries.forEach { shape ->
                            FilterChip(
                                selected = config.keyShape == shape,
                                onClick = { viewModel.updateKeyboardConfig { it.copy(keyShape = shape) } },
                                label = { Text(shape.label) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeBrightnessMode.entries.forEach { mode ->
                            FilterChip(
                                selected = config.brightnessMode == mode,
                                onClick = { viewModel.updateKeyboardConfig { it.copy(brightnessMode = mode) } },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    Text("Key Color", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ColorSwatchPalette.keyHexes.forEach { hex ->
                            val cLong = parseColorLong(hex, config.keyBackgroundColor)
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(cLong))
                                    .border(
                                        width = if (config.keyBackgroundColor == cLong) 3.dp else 1.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        viewModel.updateKeyboardConfig { it.copy(keyBackgroundColor = cLong) }
                                    }
                            )
                        }
                    }

                    Text("Letter Color", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ColorSwatchPalette.textHexes.forEach { hex ->
                            val cLong = parseColorLong(hex, config.keyTextColor)
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(cLong))
                                    .border(
                                        width = if (config.keyTextColor == cLong) 3.dp else 1.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        viewModel.updateKeyboardConfig { it.copy(keyTextColor = cLong) }
                                    }
                            )
                        }
                    }

                    PrivacyToggleRow(
                        title = "Key Borders",
                        subtitle = "Show crisp outlines around keys",
                        checked = config.keyBorderEnabled,
                        testTag = "settings_key_border_switch"
                    ) { on -> viewModel.updateKeyboardConfig { it.copy(keyBorderEnabled = on) } }

                    PrivacyToggleRow(
                        title = "Number Row",
                        subtitle = "Dedicated 1–0 row above letters",
                        checked = config.numberRowEnabled,
                        testTag = "settings_number_row_switch"
                    ) { on -> viewModel.updateKeyboardConfig { it.copy(numberRowEnabled = on) } }

                    PrivacyToggleRow(
                        title = "Quick Emoji Row",
                        subtitle = "Show quick emoji strip above keys",
                        checked = config.emojiRowEnabled,
                        testTag = "settings_emoji_row_switch"
                    ) { on -> viewModel.updateKeyboardConfig { it.copy(emojiRowEnabled = on) } }

                    PrivacyToggleRow(
                        title = "Floating Keyboard Mode",
                        subtitle = "Movable & resizable floating panel",
                        checked = config.floatingMode,
                        testTag = "settings_floating_switch"
                    ) { on -> viewModel.updateKeyboardConfig { it.copy(floatingMode = on) } }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sound & Haptic Feedback", style = MaterialTheme.typography.titleMedium)

                    PrivacyToggleRow(
                        title = "Keypress Sound",
                        subtitle = "Play soft click audio on key tap",
                        checked = config.soundEnabled,
                        testTag = "settings_sound_switch"
                    ) { on -> viewModel.updateKeyboardConfig { it.copy(soundEnabled = on) } }

                    if (config.soundEnabled) {
                        Text("Sound Volume: ${(config.soundVolume * 100).toInt()}%")
                        Slider(
                            value = config.soundVolume,
                            onValueChange = { v -> viewModel.updateKeyboardConfig { it.copy(soundVolume = v) } },
                            valueRange = 0.1f..1.0f
                        )
                    }

                    PrivacyToggleRow(
                        title = "Vibration on Keypress",
                        subtitle = "Tactile haptic response",
                        checked = config.vibrateEnabled,
                        testTag = "settings_vibrate_switch"
                    ) { on -> viewModel.updateKeyboardConfig { it.copy(vibrateEnabled = on) } }

                    if (config.vibrateEnabled) {
                        Text("Vibration Intensity: ${(config.vibrateIntensity * 100).toInt()}%")
                        Slider(
                            value = config.vibrateIntensity,
                            onValueChange = { v -> viewModel.updateKeyboardConfig { it.copy(vibrateIntensity = v) } },
                            valueRange = 0.1f..1.0f
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Toolbar Customization", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Reorder quick actions shown on the top keyboard bar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    config.toolbarOrder.forEachIndexed { index, action ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${index + 1}. ${action.label}", style = MaterialTheme.typography.bodyLarge)
                            Row {
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            viewModel.updateKeyboardConfig { cfg ->
                                                val list = cfg.toolbarOrder.toMutableList()
                                                val tmp = list[index - 1]
                                                list[index - 1] = list[index]
                                                list[index] = tmp
                                                cfg.copy(toolbarOrder = list)
                                            }
                                        }
                                    },
                                    enabled = index > 0
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move up")
                                }
                                IconButton(
                                    onClick = {
                                        if (index < config.toolbarOrder.lastIndex) {
                                            viewModel.updateKeyboardConfig { cfg ->
                                                val list = cfg.toolbarOrder.toMutableList()
                                                val tmp = list[index + 1]
                                                list[index + 1] = list[index]
                                                list[index] = tmp
                                                cfg.copy(toolbarOrder = list)
                                            }
                                        }
                                    },
                                    enabled = index < config.toolbarOrder.lastIndex
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move down")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnnouncementsScreen(
    viewModel: RareKeyboardViewModel
) {
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val loading by viewModel.announcementsLoading.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Announcements", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Updates & notices from Rare Keyboard",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { viewModel.refreshAnnouncements() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh announcements")
                }
            }
        }

        if (loading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }

        if (!loading && announcements.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("No active announcements right now.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        items(announcements, key = { it.id }) { item ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                item.category,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(item.message, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
