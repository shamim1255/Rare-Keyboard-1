package com.rarekeyboard.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rarekeyboard.engine.EmojiAndKaomojiCatalog
import com.rarekeyboard.model.KeyboardLanguage
import com.rarekeyboard.model.TranslationProviderConfig
import com.rarekeyboard.model.TranslationProviderType
import com.rarekeyboard.ui.RareKeyboardViewModel
import kotlinx.coroutines.launch

@Composable
fun LanguageSettingsScreen(
    viewModel: RareKeyboardViewModel
) {
    val context = LocalContext.current
    val config by viewModel.keyboardConfig.collectAsStateWithLifecycle()
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        micGranted = granted
        viewModel.postMessage(
            if (granted) "Microphone enabled for multilingual Voice Typing"
            else "Microphone permission denied. Voice Typing stays disabled."
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Language Settings", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Enable languages for the keyboard globe key and phonetic typing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(KeyboardLanguage.entries) { lang ->
            val enabled = lang in config.enabledLanguages
            val isActive = config.activeLanguage == lang
            Card(
                shape = RoundedCornerShape(18.dp),
                border = if (isActive) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Checkbox(
                            checked = enabled,
                            onCheckedChange = { checked ->
                                viewModel.updateKeyboardConfig { current ->
                                    val nextSet = if (checked) {
                                        current.enabledLanguages + lang
                                    } else {
                                        (current.enabledLanguages - lang).ifEmpty { setOf(lang) }
                                    }
                                    val nextActive = if (current.activeLanguage in nextSet) {
                                        current.activeLanguage
                                    } else {
                                        nextSet.first()
                                    }
                                    current.copy(enabledLanguages = nextSet, activeLanguage = nextActive)
                                }
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("${lang.displayName} (${lang.nativeLabel})", style = MaterialTheme.typography.titleMedium)
                            Text(
                                when (lang) {
                                    KeyboardLanguage.ENGLISH -> "Standard QWERTY + swipe & suggestions"
                                    KeyboardLanguage.BENGALI -> "Avro-style phonetic (e.g. ami → আমি)"
                                    KeyboardLanguage.HINDI -> "Devanagari layout + Hindi word suggestions"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            viewModel.updateKeyboardConfig { current ->
                                current.copy(
                                    enabledLanguages = current.enabledLanguages + lang,
                                    activeLanguage = lang
                                )
                            }
                        }
                    ) {
                        Text(if (isActive) "Active" else "Set Active")
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gesture Swipe Typing", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Slide across keys to decode words geometrically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.swipeTypingEnabled,
                            onCheckedChange = { on ->
                                viewModel.updateKeyboardConfig { it.copy(swipeTypingEnabled = on) }
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Capitalization", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Capitalize first letter of English sentences.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.autoCapitalize,
                            onCheckedChange = { on ->
                                viewModel.updateKeyboardConfig { it.copy(autoCapitalize = on) }
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Voice Typing Microphone", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (micGranted) "Permission granted for BN / EN / HI speech"
                                else "Grant microphone permission for Voice Typing",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            modifier = Modifier.testTag("language_voice_permission_button")
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (micGranted) "Granted" else "Grant")
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Bengali Phonetic Quick Guide", style = MaterialTheme.typography.titleMedium)
                    Text("ami → আমি  |  bangla → বাংলা  |  dhaka → ঢাকা", style = MaterialTheme.typography.bodySmall)
                    Text("kemon acho → কেমন আছো  |  dhonnobad → ধন্যবাদ", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun TranslationSettingsScreen(
    viewModel: RareKeyboardViewModel
) {
    val config by viewModel.keyboardConfig.collectAsStateWithLifecycle()
    val providerConfig by viewModel.translationProviderConfig.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var providerType by remember(providerConfig) { mutableStateOf(providerConfig.providerType) }
    var endpointUrl by remember(providerConfig) { mutableStateOf(providerConfig.endpointUrl) }
    var apiKey by remember(providerConfig) { mutableStateOf(providerConfig.apiKey) }
    var sampleInput by remember { mutableStateOf("ami bangla bhalobashi") }
    var testResult by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Translation Mode", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Separate from regular multilingual typing. Requires a configured HTTP translation provider.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Translation Mode Bar", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Shows live translate bar inside Rare Keyboard.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.translationModeEnabled,
                            onCheckedChange = { on ->
                                viewModel.updateKeyboardConfig { it.copy(translationModeEnabled = on) }
                            },
                            modifier = Modifier.testTag("translation_mode_switch")
                        )
                    }

                    Text("Source → Target Language Pair", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("From", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                KeyboardLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = config.translationSourceLang == lang,
                                        onClick = {
                                            viewModel.updateKeyboardConfig { it.copy(translationSourceLang = lang) }
                                        },
                                        label = { Text(lang.nativeLabel) }
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                viewModel.updateKeyboardConfig {
                                    it.copy(
                                        translationSourceLang = it.translationTargetLang,
                                        translationTargetLang = it.translationSourceLang
                                    )
                                }
                            }
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = "Swap languages")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("To", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                KeyboardLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = config.translationTargetLang == lang,
                                        onClick = {
                                            viewModel.updateKeyboardConfig { it.copy(translationTargetLang = lang) }
                                        },
                                        label = { Text(lang.nativeLabel) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Configurable Translation Provider", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TranslationProviderType.entries.forEach { type ->
                            FilterChip(
                                selected = providerType == type,
                                onClick = {
                                    providerType = type
                                    if (type == TranslationProviderType.GOOGLE_CLOUD_TRANSLATE && endpointUrl.isBlank()) {
                                        endpointUrl = "https://translation.googleapis.com/language/translate/v2"
                                    }
                                },
                                label = { Text(type.displayName) }
                            )
                        }
                    }

                    if (providerType != TranslationProviderType.UNCONFIGURED) {
                        OutlinedTextField(
                            value = endpointUrl,
                            onValueChange = { endpointUrl = it },
                            label = { Text("Provider Endpoint URL") },
                            placeholder = { Text("https://libretranslate.com/translate") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("translation_endpoint_input")
                        )
                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            label = { Text("API Key (optional for self-hosted LibreTranslate)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("translation_apikey_input")
                        )
                    } else {
                        Text(
                            "No translation provider is configured. Select LibreTranslate, Google Cloud Translation, or a Custom Endpoint above — Rare Keyboard never fakes translations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.saveTranslationProvider(
                                TranslationProviderConfig(providerType, endpointUrl, apiKey)
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_translation_provider_button")
                    ) {
                        Text("Save Provider Configuration")
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Verify Live Translation", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = sampleInput,
                        onValueChange = { sampleInput = it },
                        label = { Text("Sample text") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            testing = true
                            testResult = null
                            scope.launch {
                                val res = viewModel.testTranslation(
                                    sampleInput,
                                    config.translationSourceLang,
                                    config.translationTargetLang
                                )
                                testResult = res.fold(
                                    onSuccess = { "Translated: $it" },
                                    onFailure = { "Error: ${it.message}" }
                                )
                                testing = false
                            }
                        },
                        enabled = !testing,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (testing) "Calling Provider..." else "Test Translation Call")
                    }
                    if (testResult != null) {
                        Text(
                            text = testResult ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (testResult?.startsWith("Error:") == true) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ClipboardManagerScreen(
    viewModel: RareKeyboardViewModel
) {
    val context = LocalContext.current
    val entries by viewModel.clipboardEntries.collectAsStateWithLifecycle()
    val config by viewModel.keyboardConfig.collectAsStateWithLifecycle()
    var newClipText by remember { mutableStateOf("") }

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
                    Text("Smart Clipboard", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        if (config.incognitoMode) "Paused (Incognito Mode active)"
                        else "Passwords & sensitive fields are never captured",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (entries.isNotEmpty()) {
                    TextButton(onClick = { viewModel.clearUnpinnedClipboard() }) {
                        Text("Clear Unpinned")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newClipText,
                    onValueChange = { newClipText = it },
                    label = { Text("Add quick snippet") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("clipboard_add_input")
                )
                Button(
                    onClick = {
                        viewModel.addClipboardEntry(newClipText)
                        newClipText = ""
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("clipboard_add_button")
                ) {
                    Text("Save")
                }
            }
        }

        if (entries.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "Your clipboard history is empty. Copy text or add quick snippets above to paste them from the keyboard toolbar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        }

        items(entries, key = { it.id }) { entry ->
            Card(
                shape = RoundedCornerShape(16.dp),
                border = if (entry.pinned) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.text,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.copyTextToSystemClipboard(context, entry.text) }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy clip")
                    }
                    IconButton(onClick = { viewModel.togglePinClipboard(entry) }) {
                        Icon(
                            Icons.Default.PushPin,
                            contentDescription = "Pin clip",
                            tint = if (entry.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { viewModel.deleteClipboardEntry(entry.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete clip")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmojiAndSymbolsScreen(
    viewModel: RareKeyboardViewModel
) {
    val context = LocalContext.current
    val recent by viewModel.recentEmojis.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteEmojis.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableStateOf("smileys") }

    val activeItems = remember(selectedTab, recent, favorites) {
        when (selectedTab) {
            "favorites" -> favorites.map { it.emoji }
            "recent" -> recent.map { it.emoji }
            else -> EmojiAndKaomojiCatalog.categories.firstOrNull { it.id == selectedTab }?.items.orEmpty()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Emoji, Kaomoji & Symbols", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Tap any item to copy, or tap ★ to add to Favorites (shared with keyboard drawer).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTab == "favorites",
                    onClick = { selectedTab = "favorites" },
                    label = { Text("★ Favorites (${favorites.size})") }
                )
                FilterChip(
                    selected = selectedTab == "recent",
                    onClick = { selectedTab = "recent" },
                    label = { Text("Recent (${recent.size})") }
                )
                EmojiAndKaomojiCatalog.categories.forEach { cat ->
                    FilterChip(
                        selected = selectedTab == cat.id,
                        onClick = { selectedTab = cat.id },
                        label = { Text("${cat.icon} ${cat.title}") }
                    )
                }
            }
        }

        item {
            if (activeItems.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        "No items in this category yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                val favSet = favorites.map { it.emoji }.toSet()
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeItems.forEach { symbol ->
                        val isFav = symbol in favSet
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = if (isFav) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    viewModel.copyTextToSystemClipboard(context, symbol)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = symbol,
                                    fontSize = if (selectedTab == "kaomoji") 14.sp else 22.sp
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Favorite $symbol",
                                    tint = if (isFav) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { viewModel.toggleFavoriteEmoji(symbol, selectedTab) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TextShortcutsScreen(
    viewModel: RareKeyboardViewModel
) {
    val shortcuts by viewModel.textShortcuts.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var abbrInput by remember { mutableStateOf("") }
    var expansionInput by remember { mutableStateOf("") }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("add_shortcut_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Text Shortcut")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Text Shortcuts", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Type an abbreviation followed by Space in Rare Keyboard to expand automatically (e.g., gm → Good Morning!).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(shortcuts, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = item.abbreviation,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = item.expansion, style = MaterialTheme.typography.bodyLarge)
                        }
                        IconButton(onClick = { viewModel.deleteShortcut(item.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete shortcut")
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Text Shortcut") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = abbrInput,
                        onValueChange = { abbrInput = it },
                        label = { Text("Abbreviation (e.g. gm)") },
                        singleLine = true,
                        modifier = Modifier.testTag("shortcut_abbr_input")
                    )
                    OutlinedTextField(
                        value = expansionInput,
                        onValueChange = { expansionInput = it },
                        label = { Text("Expanded Phrase (e.g. Good Morning!)") },
                        modifier = Modifier.testTag("shortcut_expansion_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.upsertShortcut(abbrInput, expansionInput)
                        abbrInput = ""
                        expansionInput = ""
                        showAddDialog = false
                    },
                    modifier = Modifier.testTag("save_shortcut_button")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}
