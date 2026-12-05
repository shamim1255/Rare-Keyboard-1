package com.rarekeyboard.ui.screens

import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shortcut
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.rarekeyboard.ui.ImeStatus
import com.rarekeyboard.ui.RareKeyboardViewModel
import com.rarekeyboard.ui.components.KeyboardPreviewCard
import com.rarekeyboard.ui.navigation.Routes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    onboardingCompleted: Boolean?,
    imeStatus: ImeStatus,
    onNavigateNext: (String) -> Unit
) {
    var scaleTarget by remember { mutableStateOf(0.82f) }
    val scale by animateFloatAsState(
        targetValue = scaleTarget,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "splash_logo_scale"
    )

    LaunchedEffect(Unit) {
        scaleTarget = 1.0f
    }

    LaunchedEffect(onboardingCompleted) {
        if (onboardingCompleted != null) {
            delay(950L)
            val next = when {
                !onboardingCompleted -> Routes.ONBOARDING
                !imeStatus.isEnabled || !imeStatus.isSelectedDefault -> Routes.KEYBOARD_SETUP
                else -> Routes.HOME
            }
            onNavigateNext(next)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.rare_keyboard_logo),
                contentDescription = "Rare Keyboard Logo",
                modifier = Modifier
                    .size(156.dp)
                    .scale(scale)
                    .clip(RoundedCornerShape(36.dp))
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "RARE KEYBOARD",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Multilingual • Custom Themes • Smart Privacy",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private data class OnboardingPageData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val highlights: List<String>
)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit
) {
    val pages = remember {
        listOf(
            OnboardingPageData(
                title = "Type Naturally in 3 Languages",
                subtitle = "Switch effortlessly between Bengali Phonetic, English QWERTY, and Hindi Devanagari with live word predictions and optional translation mode.",
                icon = Icons.Default.Language,
                highlights = listOf("Avro-style Bengali phonetic", "Gesture swipe typing", "Configurable translation bar")
            ),
            OnboardingPageData(
                title = "Studio-Grade Theme Engine",
                subtitle = "Download community & curated themes for offline typing, or design your own in Custom Theme Studio with gallery photos and key shapes.",
                icon = Icons.Default.Palette,
                highlights = listOf("Normal, Box & Rounded keys", "Key borders & transparency", "Cloudinary theme store")
            ),
            OnboardingPageData(
                title = "Private by Architecture",
                subtitle = "Passwords and sensitive inputs are never recorded or uploaded. Clipboard history, shortcuts, and incognito mode stay under your control.",
                icon = Icons.Default.Security,
                highlights = listOf("Zero password logging", "Incognito toggle in toolbar", "Floating resizable keyboard")
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Rare Keyboard",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(
                onClick = onFinished,
                modifier = Modifier.testTag("onboarding_skip_button")
            ) {
                Text("Skip")
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { index ->
            val page = pages[index]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(104.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = page.icon,
                            contentDescription = page.title,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = page.title,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = page.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                page.highlights.forEach { bullet ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(text = bullet, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(pages.size) { i ->
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (pagerState.currentPage == i) 24.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (pagerState.currentPage == i) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            )
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    if (pagerState.currentPage < pages.lastIndex) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onFinished()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_next_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (pagerState.currentPage < pages.lastIndex) "Continue" else "Set Up Keyboard",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
fun KeyboardSetupScreen(
    viewModel: RareKeyboardViewModel,
    imeStatus: ImeStatus,
    onContinueToHome: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var testText by remember { mutableStateOf("") }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshImeStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Activate Rare Keyboard",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Follow these two system steps so Rare Keyboard works in WhatsApp, Messenger, browsers, and every Android app.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            SetupStepCard(
                stepNumber = "Step 1",
                title = "Enable Rare Keyboard in System Settings",
                description = "Turn on the Rare Keyboard toggle under Android On-screen Keyboard settings.",
                completed = imeStatus.isEnabled,
                buttonLabel = if (imeStatus.isEnabled) "Enabled in System" else "Open Keyboard Settings",
                testTag = "enable_keyboard_button",
                onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    )
                }
            )
        }

        item {
            SetupStepCard(
                stepNumber = "Step 2",
                title = "Select Rare Keyboard as Default",
                description = "Pick Rare Keyboard from the system Input Method chooser.",
                completed = imeStatus.isSelectedDefault,
                buttonLabel = if (imeStatus.isSelectedDefault) "Selected as Active" else "Choose Default Keyboard",
                testTag = "select_keyboard_button",
                onClick = {
                    val imm = context.getSystemService(InputMethodManager::class.java)
                    imm?.showInputMethodPicker()
                    viewModel.refreshImeStatus(context)
                }
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Test Typing Right Here",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap the field below to open Rare Keyboard and verify Bengali, English, Hindi, or swipe typing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = testText,
                        onValueChange = { testText = it },
                        label = { Text("Tap to test Rare Keyboard") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_test_input")
                    )
                }
            }
        }

        item {
            Button(
                onClick = onContinueToHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("setup_continue_home_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    if (imeStatus.isEnabled && imeStatus.isSelectedDefault) "Go to Dashboard"
                    else "Continue to Dashboard"
                )
            }
        }
    }
}

@Composable
private fun SetupStepCard(
    stepNumber: String,
    title: String,
    description: String,
    completed: Boolean,
    buttonLabel: String,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            1.dp,
            if (completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = stepNumber,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Icon(
                    imageVector = if (completed) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = if (completed) "Completed" else "Pending",
                    tint = if (completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            FilledTonalButton(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag(testTag)
            ) {
                Text(buttonLabel)
            }
        }
    }
}

@Composable
fun HomeDashboardScreen(
    viewModel: RareKeyboardViewModel,
    imeStatus: ImeStatus,
    onNavigate: (String) -> Unit
) {
    val config by viewModel.keyboardConfig.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    var quickTestInput by remember { mutableStateOf("") }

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.rare_keyboard_logo),
                        contentDescription = "Rare Keyboard",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Rare Keyboard",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = if (userProfile?.hasActiveSubscription == true) {
                                "Pro • Ad-Free (${userProfile?.activePlanName})"
                            } else {
                                "Active: ${config.activeLanguage.displayName}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Row {
                    FilledTonalButton(
                        onClick = { onNavigate(Routes.ANNOUNCEMENTS) },
                        modifier = Modifier.testTag("home_announcements_button")
                    ) {
                        Icon(Icons.Default.Campaign, contentDescription = "Announcements", modifier = Modifier.size(18.dp))
                        if (announcements.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${announcements.size}")
                        }
                    }
                }
            }
        }

        item {
            AnimatedVisibility(visible = !imeStatus.isEnabled || !imeStatus.isSelectedDefault) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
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
                                text = if (!imeStatus.isEnabled) "Keyboard Not Enabled" else "Select as Default Keyboard",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Complete setup so Rare Keyboard types in all apps.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = { onNavigate(Routes.KEYBOARD_SETUP) },
                            modifier = Modifier.testTag("home_setup_cta")
                        ) {
                            Text("Setup")
                        }
                    }
                }
            }
        }

        item {
            KeyboardPreviewCard(config = config)
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = quickTestInput,
                        onValueChange = { quickTestInput = it },
                        label = { Text("Quick Keyboard Sandbox (Tap to type)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_quick_test_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Translation Mode", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${config.translationSourceLang.nativeLabel} → ${config.translationTargetLang.nativeLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.translationModeEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.updateKeyboardConfig { it.copy(translationModeEnabled = enabled) }
                            },
                            modifier = Modifier.testTag("home_translation_switch")
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Studio & Customization",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardActionTile(
                    title = "Theme Store",
                    subtitle = "Cloud & offline themes",
                    icon = Icons.Default.Storefront,
                    modifier = Modifier.weight(1f).testTag("tile_theme_store"),
                    onClick = { onNavigate(Routes.THEME_STORE) }
                )
                DashboardActionTile(
                    title = "Theme Studio",
                    subtitle = "Design custom theme",
                    icon = Icons.Default.Palette,
                    modifier = Modifier.weight(1f).testTag("tile_theme_studio"),
                    onClick = { onNavigate(Routes.THEME_STUDIO) }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardActionTile(
                    title = "Key & Sound",
                    subtitle = "Size, shape, haptic",
                    icon = Icons.Default.Tune,
                    modifier = Modifier.weight(1f).testTag("tile_keyboard_settings"),
                    onClick = { onNavigate(Routes.KEYBOARD_SETTINGS) }
                )
                DashboardActionTile(
                    title = "Languages",
                    subtitle = "BN, EN, HI & Swipe",
                    icon = Icons.Default.Language,
                    modifier = Modifier.weight(1f).testTag("tile_language_settings"),
                    onClick = { onNavigate(Routes.LANGUAGE_SETTINGS) }
                )
            }
        }

        item {
            Text(
                text = "Smart Tools",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardActionTile(
                    title = "Clipboard",
                    subtitle = "Pinned & history",
                    icon = Icons.Default.ContentPaste,
                    modifier = Modifier.weight(1f).testTag("tile_clipboard"),
                    onClick = { onNavigate(Routes.CLIPBOARD_MANAGER) }
                )
                DashboardActionTile(
                    title = "Shortcuts",
                    subtitle = "gm → Good Morning",
                    icon = Icons.Default.Shortcut,
                    modifier = Modifier.weight(1f).testTag("tile_shortcuts"),
                    onClick = { onNavigate(Routes.TEXT_SHORTCUTS) }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardActionTile(
                    title = "Emoji & Kaomoji",
                    subtitle = "Favorites & symbols",
                    icon = Icons.Default.EmojiEmotions,
                    modifier = Modifier.weight(1f).testTag("tile_emoji"),
                    onClick = { onNavigate(Routes.EMOJI_SYMBOLS) }
                )
                DashboardActionTile(
                    title = "Translation",
                    subtitle = "Provider & pairs",
                    icon = Icons.Default.Translate,
                    modifier = Modifier.weight(1f).testTag("tile_translation"),
                    onClick = { onNavigate(Routes.TRANSLATION_SETTINGS) }
                )
            }
        }

        item {
            Text(
                text = "Account, Privacy & Plans",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardActionTile(
                    title = "Subscription",
                    subtitle = "bKash, Nagad & UPI",
                    icon = Icons.Default.Star,
                    modifier = Modifier.weight(1f).testTag("tile_subscription"),
                    onClick = { onNavigate(Routes.SUBSCRIPTION) }
                )
                DashboardActionTile(
                    title = "Privacy",
                    subtitle = "Incognito & guards",
                    icon = Icons.Default.Security,
                    modifier = Modifier.weight(1f).testTag("tile_privacy"),
                    onClick = { onNavigate(Routes.PRIVACY_SETTINGS) }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardActionTile(
                    title = "Profile",
                    subtitle = "Google & Email sync",
                    icon = Icons.Default.Person,
                    modifier = Modifier.weight(1f).testTag("tile_profile"),
                    onClick = { onNavigate(Routes.USER_PROFILE) }
                )
                DashboardActionTile(
                    title = "IME Setup",
                    subtitle = if (imeStatus.isSelectedDefault) "Active" else "Needs selection",
                    icon = Icons.Default.Keyboard,
                    modifier = Modifier.weight(1f).testTag("tile_ime_setup"),
                    onClick = { onNavigate(Routes.KEYBOARD_SETUP) }
                )
            }
        }
    }
}

@Composable
private fun DashboardActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
