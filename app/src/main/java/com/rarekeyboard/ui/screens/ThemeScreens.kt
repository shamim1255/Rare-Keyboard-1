package com.rarekeyboard.ui.screens

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import com.rarekeyboard.data.local.CachedThemeEntity
import com.rarekeyboard.model.CloudinaryConfig
import com.rarekeyboard.model.KeyShape
import com.rarekeyboard.model.RemoteTheme
import com.rarekeyboard.ui.RareKeyboardViewModel
import com.rarekeyboard.ui.components.KeyboardPreviewCard
import java.io.File

object ColorSwatchPalette {
    val backgroundHexes = listOf("#061539", "#0B1120", "#1B102E", "#0B2924", "#2B111C", "#EEF2FA")
    val keyHexes = listOf("#1A284D", "#1E293B", "#2F1C52", "#13423A", "#4A1E30", "#FFFFFF")
    val textHexes = listOf("#FFFFFF", "#00E5C4", "#38BDF8", "#FFD166", "#FF8FA3", "#0B1633")
}

@Composable
fun ThemeStoreScreen(
    viewModel: RareKeyboardViewModel,
    onOpenThemeDetails: (String) -> Unit,
    onOpenThemeStudio: () -> Unit
) {
    val remoteThemes by viewModel.remoteThemes.collectAsStateWithLifecycle()
    val cachedThemes by viewModel.cachedThemes.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val isLoading by viewModel.themesLoading.collectAsStateWithLifecycle()
    val errorMsg by viewModel.themesError.collectAsStateWithLifecycle()
    val config by viewModel.keyboardConfig.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    // Combine live remote themes with offline cached themes cleanly
    val displayThemes = remember(remoteThemes, cachedThemes) {
        if (remoteThemes.isNotEmpty()) {
            remoteThemes
        } else {
            cachedThemes.map { c ->
                RemoteTheme(
                    themeId = c.themeId,
                    themeName = c.themeName,
                    description = c.description,
                    imageUrl = c.imageUrl,
                    category = c.category,
                    creatorId = c.creatorId,
                    creatorName = c.creatorName,
                    isPublic = c.isPublic,
                    isPublished = c.isPublished,
                    isAdRequired = c.isAdRequired,
                    bgColorHex = c.bgColorHex,
                    keyColorHex = c.keyColorHex,
                    textColorHex = c.textColorHex,
                    keyShape = c.keyShape,
                    borderEnabled = c.borderEnabled,
                    keyTransparency = c.keyTransparency
                )
            }
        }
    }

    val favoriteIds = remember(favorites) { favorites.map { it.themeId }.toSet() }
    val categories = remember(displayThemes) {
        listOf("All", "Favorites") + displayThemes.map { it.category }.filter { it.isNotBlank() }.distinct()
    }

    val filtered = remember(displayThemes, searchQuery, selectedCategory, favoriteIds) {
        displayThemes.filter { theme ->
            val matchesQuery = searchQuery.isBlank() ||
                theme.themeName.contains(searchQuery, ignoreCase = true) ||
                theme.description.contains(searchQuery, ignoreCase = true) ||
                theme.category.contains(searchQuery, ignoreCase = true)
            val matchesCat = when (selectedCategory) {
                "All" -> true
                "Favorites" -> theme.themeId in favoriteIds
                else -> theme.category.equals(selectedCategory, ignoreCase = true)
            }
            matchesQuery && matchesCat
        }
    }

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
                    Text("Theme Store", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        if (remoteThemes.isEmpty() && cachedThemes.isNotEmpty()) {
                            "Offline Cached Themes (${cachedThemes.size})"
                        } else {
                            "Cloudinary & Community Themes"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(
                        onClick = { viewModel.refreshThemes() },
                        modifier = Modifier.testTag("theme_store_refresh_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh themes")
                    }
                    Button(
                        onClick = onOpenThemeStudio,
                        modifier = Modifier.testTag("theme_store_create_button")
                    ) {
                        Text("Create")
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search themes or categories...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("theme_store_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        if (isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        if (errorMsg != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMsg ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (!isLoading && filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No Published Themes Yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Admin-published themes and public community themes will appear here automatically. You can also design your own in Theme Studio!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(onClick = onOpenThemeStudio) {
                            Text("Open Custom Theme Studio")
                        }
                    }
                }
            }
        }

        items(filtered, key = { it.themeId }) { theme ->
            val cached = cachedThemes.firstOrNull { it.themeId == theme.themeId }
            val isFav = theme.themeId in favoriteIds
            val isActive = config.activeThemeId == theme.themeId
            ThemeStoreCard(
                theme = theme,
                cached = cached,
                isFavorite = isFav,
                isActive = isActive,
                onClick = { onOpenThemeDetails(theme.themeId) },
                onToggleFavorite = { viewModel.toggleFavoriteTheme(theme) }
            )
        }
    }
}

@Composable
private fun ThemeStoreCard(
    theme: RemoteTheme,
    cached: CachedThemeEntity?,
    isFavorite: Boolean,
    isActive: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        border = if (isActive) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("theme_card_${theme.themeId}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(Color(parseColorLong(theme.bgColorHex, 0xFF061539L)))
            ) {
                val localFile = cached?.localImagePath?.let { File(it).takeIf { f -> f.exists() } }
                val imageModel: Any? = localFile ?: theme.imageUrl.takeIf { it.isNotBlank() }

                if (imageModel != null) {
                    SubcomposeAsyncImage(
                        model = imageModel,
                        contentDescription = theme.themeName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        error = {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Default.BrokenImage,
                                        contentDescription = "Broken theme image",
                                        tint = Color.White.copy(alpha = 0.7f)
                                    )
                                    Text(
                                        "Color Fallback Active",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            theme.themeName,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(parseColorLong(theme.textColorHex, 0xFFFFFFFFL))
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (theme.isAdRequired) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiary,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                "Ad / Pro",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (localFile != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                "Cached",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(theme.themeName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${theme.category} • by ${theme.creatorName.ifBlank { "Rare Team" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Toggle Favorite",
                        tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun ThemeDetailsScreen(
    themeId: String,
    viewModel: RareKeyboardViewModel
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val remoteThemes by viewModel.remoteThemes.collectAsStateWithLifecycle()
    val cachedThemes by viewModel.cachedThemes.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val config by viewModel.keyboardConfig.collectAsStateWithLifecycle()

    val cached = cachedThemes.firstOrNull { it.themeId == themeId }
    val theme = remoteThemes.firstOrNull { it.themeId == themeId } ?: cached?.let {
        RemoteTheme(
            themeId = it.themeId,
            themeName = it.themeName,
            description = it.description,
            imageUrl = it.imageUrl,
            category = it.category,
            creatorId = it.creatorId,
            creatorName = it.creatorName,
            isPublic = it.isPublic,
            isPublished = it.isPublished,
            isAdRequired = it.isAdRequired,
            bgColorHex = it.bgColorHex,
            keyColorHex = it.keyColorHex,
            textColorHex = it.textColorHex,
            keyShape = it.keyShape,
            borderEnabled = it.borderEnabled,
            keyTransparency = it.keyTransparency
        )
    }

    var showReportDialog by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("") }

    if (theme == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Theme not found or offline cache unavailable.")
        }
        return
    }

    val isFav = favorites.any { it.themeId == theme.themeId }
    val previewConfig = remember(config, theme) {
        config.copy(
            activeThemeName = theme.themeName,
            keyboardBackgroundColor = parseColorLong(theme.bgColorHex, config.keyboardBackgroundColor),
            keyBackgroundColor = parseColorLong(theme.keyColorHex, config.keyBackgroundColor),
            keyTextColor = parseColorLong(theme.textColorHex, config.keyTextColor),
            keyShape = KeyShape.fromName(theme.keyShape),
            keyBorderEnabled = theme.borderEnabled,
            keyBackgroundAlpha = theme.keyTransparency
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            KeyboardPreviewCard(
                config = previewConfig,
                overrideLocalPath = cached?.localImagePath,
                overrideImageUrl = theme.imageUrl
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(theme.themeName, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Category: ${theme.category} • Creator: ${theme.creatorName.ifBlank { "Rare Team" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (theme.description.isNotBlank()) {
                        Text(theme.description, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (theme.isAdRequired) {
                        Text(
                            "Requires active Pro subscription or Rewarded Ad (when configured).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = { viewModel.applyRemoteOrCachedTheme(activity, theme) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("apply_theme_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Download & Apply Theme")
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { viewModel.toggleFavoriteTheme(theme) },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Icon(
                        if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isFav) "Favorited" else "Favorite")
                }
                if (theme.isPublic) {
                    OutlinedButton(
                        onClick = { showReportDialog = true },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Flag, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Report")
                    }
                }
            }
        }
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report Public Theme") },
            text = {
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it },
                    label = { Text("Reason for moderation review") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.reportTheme(theme.themeId, reportReason)
                    showReportDialog = false
                    reportReason = ""
                }) {
                    Text("Submit Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun CustomThemeStudioScreen(
    viewModel: RareKeyboardViewModel
) {
    val config by viewModel.keyboardConfig.collectAsStateWithLifecycle()
    val customThemes by viewModel.customThemes.collectAsStateWithLifecycle()
    val cloudinaryCfg by viewModel.cloudinaryConfig.collectAsStateWithLifecycle()

    var themeName by remember { mutableStateOf("My Studio Theme") }
    var description by remember { mutableStateOf("") }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var bgHex by remember { mutableStateOf(ColorSwatchPalette.backgroundHexes.first()) }
    var keyHex by remember { mutableStateOf(ColorSwatchPalette.keyHexes.first()) }
    var textHex by remember { mutableStateOf(ColorSwatchPalette.textHexes.first()) }
    var keyShape by remember { mutableStateOf(config.keyShape) }
    var borderEnabled by remember { mutableStateOf(config.keyBorderEnabled) }
    var transparency by remember { mutableFloatStateOf(config.keyBackgroundAlpha) }
    var isPublic by remember { mutableStateOf(false) }

    var showCloudinaryConfigDialog by remember { mutableStateOf(false) }
    var cloudNameInput by remember(cloudinaryCfg) { mutableStateOf(cloudinaryCfg.cloudName) }
    var uploadPresetInput by remember(cloudinaryCfg) { mutableStateOf(cloudinaryCfg.uploadPreset) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedPhotoUri = uri
    }

    val livePreview = remember(config, themeName, bgHex, keyHex, textHex, keyShape, borderEnabled, transparency) {
        config.copy(
            activeThemeName = themeName.ifBlank { "Studio Preview" },
            keyboardBackgroundColor = parseColorLong(bgHex, config.keyboardBackgroundColor),
            keyBackgroundColor = parseColorLong(keyHex, config.keyBackgroundColor),
            keyTextColor = parseColorLong(textHex, config.keyTextColor),
            keyShape = keyShape,
            keyBorderEnabled = borderEnabled,
            keyBackgroundAlpha = transparency
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Custom Theme Studio", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Design your keyboard look, preview live, and save privately or publish publicly.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            KeyboardPreviewCard(
                config = livePreview,
                overrideImageUri = pickedPhotoUri
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = themeName,
                        onValueChange = { themeName = it },
                        label = { Text("Theme Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("studio_theme_name_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("studio_pick_photo_button")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (pickedPhotoUri != null) "Change Photo" else "Gallery Photo")
                        }
                        if (pickedPhotoUri != null) {
                            TextButton(onClick = { pickedPhotoUri = null }) {
                                Text("Clear")
                            }
                        }
                    }

                    ColorSwatchPicker("Background Color", ColorSwatchPalette.backgroundHexes, bgHex) { bgHex = it }
                    ColorSwatchPicker("Key Background Color", ColorSwatchPalette.keyHexes, keyHex) { keyHex = it }
                    ColorSwatchPicker("Letter Color", ColorSwatchPalette.textHexes, textHex) { textHex = it }

                    Text("Key Shape", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyShape.entries.forEach { shape ->
                            FilterChip(
                                selected = keyShape == shape,
                                onClick = { keyShape = shape },
                                label = { Text(shape.label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Key Borders", style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = borderEnabled, onCheckedChange = { borderEnabled = it })
                    }

                    Text("Key Transparency: ${(transparency * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = transparency,
                        onValueChange = { transparency = it },
                        valueRange = 0.25f..1.0f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Publish Publicly", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                if (isPublic) "Public themes appear in Theme Store (uses Cloudinary for photos)"
                                else "Private themes stay on your device",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isPublic,
                            onCheckedChange = { isPublic = it },
                            modifier = Modifier.testTag("studio_public_switch")
                        )
                    }

                    if (isPublic && pickedPhotoUri != null && !cloudinaryCfg.isConfigured) {
                        OutlinedButton(
                            onClick = { showCloudinaryConfigDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Configure Cloudinary Upload Preset")
                        }
                    }

                    Button(
                        onClick = {
                            viewModel.saveAndApplyCustomTheme(
                                themeName = themeName,
                                description = description,
                                pickedPhotoUri = pickedPhotoUri,
                                bgColorHex = bgHex,
                                keyColorHex = keyHex,
                                textColorHex = textHex,
                                keyShape = keyShape,
                                borderEnabled = borderEnabled,
                                keyTransparency = transparency,
                                isPublic = isPublic,
                                applyImmediately = true
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("studio_save_apply_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(if (isPublic) "Publish & Apply Theme" else "Save & Apply Theme")
                    }
                }
            }
        }

        if (customThemes.isNotEmpty()) {
            item {
                Text("My Saved Studio Themes", style = MaterialTheme.typography.titleMedium)
            }
            items(customThemes, key = { it.localId }) { saved ->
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
                            Text(saved.themeName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${saved.keyShape} • ${if (saved.isPublic) "Public" else "Private"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            TextButton(onClick = { viewModel.applyCustomTheme(saved) }) {
                                Text("Apply")
                            }
                            IconButton(onClick = { viewModel.deleteCustomTheme(saved.localId) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete custom theme")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCloudinaryConfigDialog) {
        AlertDialog(
            onDismissRequest = { showCloudinaryConfigDialog = false },
            title = { Text("Cloudinary Unsigned Upload") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter your Cloudinary Cloud Name and Unsigned Upload Preset (never enter API secrets in the app).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = cloudNameInput,
                        onValueChange = { cloudNameInput = it },
                        label = { Text("Cloud Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = uploadPresetInput,
                        onValueChange = { uploadPresetInput = it },
                        label = { Text("Unsigned Upload Preset") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveCloudinaryConfig(
                        CloudinaryConfig(cloudName = cloudNameInput, uploadPreset = uploadPresetInput)
                    )
                    showCloudinaryConfigDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCloudinaryConfigDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ColorSwatchPicker(
    label: String,
    hexOptions: List<String>,
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            hexOptions.forEach { hex ->
                val color = Color(parseColorLong(hex, 0xFF061539L))
                val isSelected = selectedHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}

fun parseColorLong(hex: String, fallback: Long): Long {
    return try {
        val clean = hex.trim().removePrefix("#")
        when (clean.length) {
            6 -> ("FF$clean").toLong(16)
            8 -> clean.toLong(16)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
