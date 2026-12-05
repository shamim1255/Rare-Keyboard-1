package com.rarekeyboard.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.rarekeyboard.engine.KeyLayouts
import com.rarekeyboard.engine.KeyType
import com.rarekeyboard.engine.KeyboardPage
import com.rarekeyboard.model.KeyShape
import com.rarekeyboard.model.KeyboardConfig
import java.io.File

@Composable
fun KeyboardPreviewCard(
    config: KeyboardConfig,
    modifier: Modifier = Modifier,
    overrideImageUrl: String? = null,
    overrideLocalPath: String? = null,
    overrideImageUri: Uri? = null
) {
    val bgColor = Color(config.keyboardBackgroundColor)
    val keyColor = Color(config.keyBackgroundColor).copy(alpha = config.keyBackgroundAlpha.coerceIn(0.15f, 1f))
    val textColor = Color(config.keyTextColor)
    val keyCorner = when (config.keyShape) {
        KeyShape.NORMAL -> 6.dp
        KeyShape.BOX -> 2.dp
        KeyShape.ROUNDED -> 14.dp
    }
    val rows = KeyLayouts.rowsFor(
        language = config.activeLanguage,
        page = KeyboardPage.LETTERS,
        includeNumberRow = config.numberRowEnabled
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        tonalElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((config.keyboardHeightDp * 0.78f).coerceIn(175f, 250f).dp)
                .background(
                    Brush.verticalGradient(
                        listOf(bgColor, bgColor.copy(alpha = 0.85f))
                    )
                )
        ) {
            val imageModel: Any? = overrideImageUri
                ?: overrideLocalPath?.let { File(it).takeIf { f -> f.exists() } }
                ?: overrideImageUrl?.takeIf { it.isNotBlank() }
                ?: config.activeThemeImagePath?.let { File(it).takeIf { f -> f.exists() } }
                ?: config.activeThemeImageUrl?.takeIf { it.isNotBlank() }

            if (imageModel != null) {
                AsyncImage(
                    model = imageModel,
                    contentDescription = "Keyboard theme background preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Mini toolbar preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = config.activeThemeName,
                        color = textColor.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${config.activeLanguage.nativeLabel} • ${config.keyShape.label}",
                        color = Color(0xFF00E5C4),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                rows.forEach { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        row.forEach { key ->
                            val isAccent = key.type == KeyType.ENTER
                            val cellColor = if (isAccent) Color(0xFF00E5C4) else keyColor
                            val cellTextColor = if (isAccent) Color(0xFF04152D) else textColor
                            val label = if (key.type == KeyType.SPACE) config.activeLanguage.displayName else key.label

                            Box(
                                modifier = Modifier
                                    .weight(key.weight)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(keyCorner))
                                    .background(cellColor)
                                    .then(
                                        if (config.keyBorderEnabled) {
                                            Modifier.border(
                                                0.8.dp,
                                                Color(0xFF4DA8DA).copy(alpha = 0.45f),
                                                RoundedCornerShape(keyCorner)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = cellTextColor,
                                    fontSize = if (key.type == KeyType.SPACE || key.type == KeyType.MODE_SYMBOLS) {
                                        10.sp
                                    } else {
                                        (config.fontSizeSp * 0.72f).coerceIn(10f, 17f).sp
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(1.dp))
            }
        }
    }
}
