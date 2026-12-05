package com.rarekeyboard.ime

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Region
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.rarekeyboard.RareKeyboardApp
import com.rarekeyboard.data.local.ClipboardEntity
import com.rarekeyboard.engine.BengaliPhoneticEngine
import com.rarekeyboard.engine.EmojiAndKaomojiCatalog
import com.rarekeyboard.engine.KeyCenter
import com.rarekeyboard.engine.KeySpec
import com.rarekeyboard.engine.KeyboardPage
import com.rarekeyboard.engine.TranslationProviderClient
import com.rarekeyboard.engine.WordPredictorAndSwipeEngine
import com.rarekeyboard.model.KeyboardConfig
import com.rarekeyboard.model.KeyboardLanguage
import com.rarekeyboard.model.ToolbarAction
import com.rarekeyboard.model.TranslationProviderConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class RareKeyboardImeService : InputMethodService(), KeyboardGridView.Listener {

    private enum class DrawerMode {
        NONE, EMOJI, CLIPBOARD, VOICE
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var rootFrame: FrameLayout
    private lateinit var floatingContainer: LinearLayout
    private lateinit var floatingHandleBar: LinearLayout
    private lateinit var toolbarRow: LinearLayout
    private lateinit var suggestionScroll: HorizontalScrollView
    private lateinit var suggestionRow: LinearLayout
    private lateinit var emojiQuickRow: HorizontalScrollView
    private lateinit var translationBar: LinearLayout
    private lateinit var translationStatusText: TextView
    private lateinit var translationTranslateBtn: TextView
    private lateinit var drawerContainer: LinearLayout
    private lateinit var keyboardGrid: KeyboardGridView

    private var currentConfig = KeyboardConfig()
    private var translationProviderConfig = TranslationProviderConfig()
    private var currentPage = KeyboardPage.LETTERS
    private var isShifted = false
    private var isCapsLock = false
    private var lastShiftTapTime = 0L
    private var drawerMode = DrawerMode.NONE

    private var composingBuffer = StringBuilder()
    private var isSensitiveField = false
    private var loadedThemePath: String? = null
    private var loadedThemeBitmap: Bitmap? = null

    private var cachedShortcuts: Map<String, String> = emptyMap()
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListeningVoice = false
    private val translationClient = TranslationProviderClient()
    private var translationJob: Job? = null

    private val density: Float
        get() = resources.displayMetrics.density

    private fun dp(value: Int): Int = (value * density).toInt()

    override fun onCreate() {
        super.onCreate()
        val container = (application as RareKeyboardApp).container

        serviceScope.launch {
            container.preferences.keyboardConfig.collectLatest { cfg ->
                val prevPath = currentConfig.activeThemeImagePath
                currentConfig = cfg
                if (prevPath != cfg.activeThemeImagePath) {
                    loadThemeBitmapAsync(cfg.activeThemeImagePath)
                }
                if (::keyboardGrid.isInitialized) {
                    applyConfigToUi()
                }
            }
        }

        serviceScope.launch {
            container.preferences.translationProviderConfig.collectLatest { prov ->
                translationProviderConfig = prov
                if (::translationBar.isInitialized) {
                    updateTranslationBarUi()
                }
            }
        }

        serviceScope.launch {
            container.database.textShortcutDao().observeAll().collectLatest { list ->
                cachedShortcuts = list.associate { it.abbreviation.lowercase() to it.expansion }
            }
        }
    }

    override fun onCreateInputView(): View {
        rootFrame = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        floatingContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipToOutline = true
        }

        floatingHandleBar = buildFloatingHandleBar()
        toolbarRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(4), dp(6), dp(4))
        }

        suggestionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(2), dp(8), dp(4))
        }
        suggestionScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(suggestionRow)
        }

        emojiQuickRow = buildEmojiQuickRow()
        translationBar = buildTranslationBar()
        drawerContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        keyboardGrid = KeyboardGridView(this).apply {
            listener = this@RareKeyboardImeService
        }

        floatingContainer.addView(floatingHandleBar)
        floatingContainer.addView(toolbarRow)
        floatingContainer.addView(suggestionScroll)
        floatingContainer.addView(emojiQuickRow)
        floatingContainer.addView(translationBar)
        floatingContainer.addView(drawerContainer)
        floatingContainer.addView(
            keyboardGrid,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        rootFrame.addView(
            floatingContainer,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        applyConfigToUi()
        refreshSuggestions()
        return rootFrame
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        composingBuffer.clear()
        isSensitiveField = detectSensitiveInput(info)
        currentPage = if ((info?.inputType ?: 0) and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_NUMBER ||
            (info?.inputType ?: 0) and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_PHONE
        ) {
            KeyboardPage.SYMBOLS_1
        } else {
            KeyboardPage.LETTERS
        }
        if (currentConfig.autoCapitalize && !isSensitiveField) {
            updateAutoCapsState()
        } else {
            isShifted = false
            isCapsLock = false
        }
        captureClipboardIfAllowed()
        applyConfigToUi()
        refreshSuggestions()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        commitComposingIfNeeded()
        stopVoiceRecognition()
        if (::keyboardGrid.isInitialized) {
            keyboardGrid.dismissAltPopup()
        }
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        if (!::floatingContainer.isInitialized) return
        if (currentConfig.floatingMode && ::rootFrame.isInitialized && floatingContainer.width > 0) {
            val loc = IntArray(2)
            floatingContainer.getLocationInWindow(loc)
            outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
            outInsets.touchableRegion.set(
                Region(
                    loc[0],
                    loc[1],
                    loc[0] + floatingContainer.width,
                    loc[1] + floatingContainer.height
                )
            )
            outInsets.contentTopInsets = rootFrame.height
            outInsets.visibleTopInsets = rootFrame.height
        } else {
            outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_FRAME
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopVoiceRecognition()
        serviceScope.cancel()
    }

    private fun detectSensitiveInput(info: EditorInfo?): Boolean {
        val inputType = info?.inputType ?: return false
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val isPassword = variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        val noSuggestions = (inputType and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0
        return isPassword || noSuggestions
    }

    private fun captureClipboardIfAllowed() {
        if (isSensitiveField || currentConfig.incognitoMode || !currentConfig.clipboardHistoryEnabled) {
            return
        }
        try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
            val clip = cm.primaryClip ?: return
            if (clip.itemCount <= 0) return
            val text = clip.getItemAt(0).coerceToText(this)?.toString()?.trim().orEmpty()
            if (text.isBlank() || text.length > 1000) return
            val dao = (application as RareKeyboardApp).container.database.clipboardDao()
            serviceScope.launch(Dispatchers.IO) {
                val existing = dao.findByText(text)
                if (existing == null) {
                    dao.upsert(ClipboardEntity(text = text, pinned = false, timestamp = System.currentTimeMillis()))
                }
            }
        } catch (_: SecurityException) {
            // Android 13+ restricts background clipboard reads; ignore gracefully
        } catch (_: Exception) {
        }
    }

    private fun loadThemeBitmapAsync(path: String?) {
        if (path.isNullOrBlank()) {
            loadedThemePath = null
            loadedThemeBitmap = null
            if (::keyboardGrid.isInitialized) {
                keyboardGrid.updateState(currentConfig, currentPage, isShifted, isCapsLock, null)
            }
            return
        }
        if (path == loadedThemePath && loadedThemeBitmap != null) return
        serviceScope.launch(Dispatchers.IO) {
            val bmp = try {
                val f = File(path)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
            } catch (_: Exception) {
                null
            }
            withContext(Dispatchers.Main) {
                loadedThemePath = path
                loadedThemeBitmap = bmp
                if (::keyboardGrid.isInitialized) {
                    keyboardGrid.updateState(currentConfig, currentPage, isShifted, isCapsLock, bmp)
                }
            }
        }
    }

    private fun applyConfigToUi() {
        if (!::floatingContainer.isInitialized) return

        val bg = currentConfig.keyboardBackgroundColor.toInt()
        floatingContainer.setBackgroundColor(bg)

        val screenWidth = resources.displayMetrics.widthPixels
        val lp = floatingContainer.layoutParams as FrameLayout.LayoutParams
        if (currentConfig.floatingMode) {
            floatingHandleBar.visibility = View.VISIBLE
            val targetWidth = (screenWidth * currentConfig.floatingWidthFraction.coerceIn(0.65f, 0.96f)).toInt()
            lp.width = targetWidth
            lp.leftMargin = currentConfig.floatingOffsetX.toInt().coerceIn(0, (screenWidth - targetWidth).coerceAtLeast(0))
            lp.topMargin = dp(8)
            lp.bottomMargin = dp(8)
            floatingContainer.background = GradientDrawable().apply {
                setColor(bg)
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.parseColor("#00E5C4"))
            }
        } else {
            floatingHandleBar.visibility = View.GONE
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT
            lp.leftMargin = 0
            lp.topMargin = 0
            lp.bottomMargin = 0
            floatingContainer.setBackgroundColor(bg)
        }
        floatingContainer.layoutParams = lp

        rebuildToolbar()
        emojiQuickRow.visibility = if (currentConfig.emojiRowEnabled && drawerMode == DrawerMode.NONE) {
            View.VISIBLE
        } else {
            View.GONE
        }

        translationBar.visibility = if (currentConfig.translationModeEnabled && !isSensitiveField) {
            View.VISIBLE
        } else {
            View.GONE
        }
        updateTranslationBarUi()

        keyboardGrid.visibility = if (drawerMode == DrawerMode.NONE) View.VISIBLE else View.GONE
        keyboardGrid.updateState(currentConfig, currentPage, isShifted, isCapsLock, loadedThemeBitmap)
    }

    private fun buildFloatingHandleBar(): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#0D214D"))
            setPadding(dp(10), dp(6), dp(10), dp(6))
        }

        val dragLabel = TextView(this).apply {
            text = "⠿ Drag Floating Keyboard"
            setTextColor(Color.parseColor("#00E5C4"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        var dragStartRawX = 0f
        var startMargin = 0
        bar.setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dragStartRawX = ev.rawX
                    startMargin = (floatingContainer.layoutParams as FrameLayout.LayoutParams).leftMargin
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (ev.rawX - dragStartRawX).toInt()
                    val screenWidth = resources.displayMetrics.widthPixels
                    val lp = floatingContainer.layoutParams as FrameLayout.LayoutParams
                    val maxMargin = (screenWidth - lp.width).coerceAtLeast(0)
                    val nextMargin = (startMargin + dx).coerceIn(0, maxMargin)
                    lp.leftMargin = nextMargin
                    floatingContainer.layoutParams = lp
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val lp = floatingContainer.layoutParams as FrameLayout.LayoutParams
                    saveFloatingGeometry(lp.leftMargin.toFloat(), currentConfig.floatingWidthFraction)
                    true
                }
                else -> false
            }
        }

        val shrinkBtn = makeSmallChipButton("−") {
            val next = (currentConfig.floatingWidthFraction - 0.06f).coerceIn(0.65f, 0.96f)
            saveFloatingGeometry(currentConfig.floatingOffsetX, next)
        }
        val growBtn = makeSmallChipButton("+") {
            val next = (currentConfig.floatingWidthFraction + 0.06f).coerceIn(0.65f, 0.96f)
            saveFloatingGeometry(currentConfig.floatingOffsetX, next)
        }
        val dockBtn = makeSmallChipButton("Dock") {
            serviceScope.launch {
                (application as RareKeyboardApp).container.preferences.updateConfig {
                    it.copy(floatingMode = false)
                }
            }
        }

        bar.addView(dragLabel)
        bar.addView(shrinkBtn)
        bar.addView(growBtn)
        bar.addView(dockBtn)
        return bar
    }

    private fun saveFloatingGeometry(offsetX: Float, widthFrac: Float) {
        serviceScope.launch {
            (application as RareKeyboardApp).container.preferences.updateConfig {
                it.copy(floatingOffsetX = offsetX, floatingWidthFraction = widthFrac)
            }
        }
    }

    private fun rebuildToolbar() {
        toolbarRow.removeAllViews()
        toolbarRow.setBackgroundColor(Color.parseColor("#091B42"))
        currentConfig.toolbarOrder.forEach { action ->
            val iconLabel = when (action) {
                ToolbarAction.EMOJI -> "😊"
                ToolbarAction.CLIPBOARD -> "📋"
                ToolbarAction.TRANSLATE -> if (currentConfig.translationModeEnabled) "🌐✓" else "🌐"
                ToolbarAction.VOICE -> if (isListeningVoice) "🔴" else "🎤"
                ToolbarAction.THEMES -> "🎨"
                ToolbarAction.FLOATING -> if (currentConfig.floatingMode) "⤓" else "❐"
                ToolbarAction.SETTINGS -> "⚙"
            }
            val btn = TextView(this).apply {
                text = iconLabel
                contentDescription = action.label
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                setTextColor(
                    if ((action == ToolbarAction.TRANSLATE && currentConfig.translationModeEnabled) ||
                        (action == ToolbarAction.EMOJI && drawerMode == DrawerMode.EMOJI) ||
                        (action == ToolbarAction.CLIPBOARD && drawerMode == DrawerMode.CLIPBOARD) ||
                        (action == ToolbarAction.VOICE && isListeningVoice)
                    ) {
                        Color.parseColor("#00E5C4")
                    } else {
                        Color.WHITE
                    }
                )
                layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f)
                setOnClickListener { handleToolbarAction(action) }
            }
            toolbarRow.addView(btn)
        }
    }

    private fun handleToolbarAction(action: ToolbarAction) {
        onKeyPressFeedback()
        when (action) {
            ToolbarAction.EMOJI -> {
                drawerMode = if (drawerMode == DrawerMode.EMOJI) DrawerMode.NONE else DrawerMode.EMOJI
                renderDrawer()
                applyConfigToUi()
            }
            ToolbarAction.CLIPBOARD -> {
                drawerMode = if (drawerMode == DrawerMode.CLIPBOARD) DrawerMode.NONE else DrawerMode.CLIPBOARD
                renderDrawer()
                applyConfigToUi()
            }
            ToolbarAction.TRANSLATE -> {
                serviceScope.launch {
                    (application as RareKeyboardApp).container.preferences.updateConfig {
                        it.copy(translationModeEnabled = !it.translationModeEnabled)
                    }
                }
            }
            ToolbarAction.VOICE -> {
                if (drawerMode == DrawerMode.VOICE && isListeningVoice) {
                    stopVoiceRecognition()
                    drawerMode = DrawerMode.NONE
                } else {
                    drawerMode = DrawerMode.VOICE
                    startVoiceRecognition()
                }
                renderDrawer()
                applyConfigToUi()
            }
            ToolbarAction.THEMES -> openAppRoute("theme_store")
            ToolbarAction.FLOATING -> {
                serviceScope.launch {
                    (application as RareKeyboardApp).container.preferences.updateConfig {
                        it.copy(floatingMode = !it.floatingMode)
                    }
                }
            }
            ToolbarAction.SETTINGS -> openAppRoute("keyboard_settings")
        }
    }

    private fun openAppRoute(route: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra("start_route", route)
        }
        startActivity(intent)
    }

    private fun buildEmojiQuickRow(): HorizontalScrollView {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(8), dp(2), dp(8), dp(2))
        }
        listOf("😂", "❤️", "👍", "🔥", "😍", "🙏", "😊", "🎉", "✨", "😎", "😭", "💯").forEach { emoji ->
            val tv = TextView(this).apply {
                text = emoji
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
                setPadding(dp(10), dp(4), dp(10), dp(4))
                setOnClickListener {
                    onKeyPressFeedback()
                    commitTextAndRecordEmoji(emoji, "quick")
                }
            }
            row.addView(tv)
        }
        return HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setBackgroundColor(Color.parseColor("#0A1D45"))
            addView(row)
        }
    }

    private fun buildTranslationBar(): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#0E2758"))
            setPadding(dp(10), dp(6), dp(10), dp(6))
        }
        translationStatusText = TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        translationTranslateBtn = makeSmallChipButton("Translate") {
            performLiveTranslation()
        }
        val configBtn = makeSmallChipButton("Setup") {
            openAppRoute("translation_settings")
        }
        bar.addView(translationStatusText)
        bar.addView(translationTranslateBtn)
        bar.addView(configBtn)
        return bar
    }

    private fun updateTranslationBarUi() {
        if (!::translationStatusText.isInitialized) return
        val src = currentConfig.translationSourceLang.nativeLabel
        val tgt = currentConfig.translationTargetLang.nativeLabel
        if (!translationProviderConfig.isConfigured) {
            translationStatusText.text = "$src → $tgt • Provider not configured"
            translationTranslateBtn.alpha = 0.5f
        } else {
            translationStatusText.text = "$src → $tgt • Ready (${translationProviderConfig.providerType.displayName})"
            translationTranslateBtn.alpha = 1.0f
        }
    }

    private fun performLiveTranslation() {
        val ic = currentInputConnection ?: return
        if (!translationProviderConfig.isConfigured) {
            translationStatusText.text = "Configure translation API in Translation Settings"
            return
        }
        commitComposingIfNeeded()
        val selected = ic.getSelectedText(0)?.toString()?.trim().orEmpty()
        val before = ic.getTextBeforeCursor(200, 0)?.toString().orEmpty()
        val sourceText = selected.ifBlank { before.trim() }
        if (sourceText.isBlank()) {
            translationStatusText.text = "Type text first, then tap Translate"
            return
        }
        translationJob?.cancel()
        translationStatusText.text = "Translating..."
        translationJob = serviceScope.launch {
            val result = translationClient.translate(
                text = sourceText,
                source = currentConfig.translationSourceLang,
                target = currentConfig.translationTargetLang,
                config = translationProviderConfig
            )
            result.onSuccess { translated ->
                if (selected.isNotBlank()) {
                    ic.commitText(translated, 1)
                } else {
                    ic.deleteSurroundingText(before.length, 0)
                    ic.commitText(translated, 1)
                }
                updateTranslationBarUi()
            }.onFailure { err ->
                translationStatusText.text = err.message?.take(64) ?: "Translation failed"
            }
        }
    }

    private fun renderDrawer() {
        drawerContainer.removeAllViews()
        when (drawerMode) {
            DrawerMode.NONE -> {
                drawerContainer.visibility = View.GONE
                return
            }
            DrawerMode.EMOJI -> renderEmojiDrawer()
            DrawerMode.CLIPBOARD -> renderClipboardDrawer()
            DrawerMode.VOICE -> renderVoiceDrawer()
        }
        drawerContainer.visibility = View.VISIBLE
    }

    private fun renderEmojiDrawer() {
        drawerContainer.setBackgroundColor(currentConfig.keyboardBackgroundColor.toInt())
        val tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#0D214D"))
            setPadding(dp(6), dp(4), dp(6), dp(4))
        }
        val gridContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(6), dp(8), dp(8))
        }
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(currentConfig.keyboardHeightDp - 40)
            )
            addView(gridContainer)
        }

        fun showItems(items: List<String>, categoryId: String) {
            gridContainer.removeAllViews()
            if (items.isEmpty()) {
                gridContainer.addView(TextView(this).apply {
                    text = "No items yet. Tap or long-press any emoji to favorite."
                    setTextColor(Color.parseColor("#B0C4DE"))
                    setPadding(dp(12), dp(24), dp(12), dp(24))
                })
                return
            }
            val perRow = if (categoryId == "kaomoji") 2 else 7
            items.chunked(perRow).forEach { rowItems ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                rowItems.forEach { item ->
                    val cell = TextView(this).apply {
                        text = item
                        gravity = Gravity.CENTER
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, if (categoryId == "kaomoji") 13f else 22f)
                        setPadding(dp(4), dp(8), dp(4), dp(8))
                        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                        setOnClickListener {
                            onKeyPressFeedback()
                            commitTextAndRecordEmoji(item, categoryId)
                        }
                        setOnLongClickListener {
                            toggleFavoriteEmoji(item, categoryId)
                            true
                        }
                    }
                    row.addView(cell)
                }
                gridContainer.addView(row)
            }
        }

        val emojiDao = (application as RareKeyboardApp).container.database.emojiUsageDao()
        tabBar.addView(makeSmallChipButton("ABC") {
            drawerMode = DrawerMode.NONE
            applyConfigToUi()
        })
        tabBar.addView(makeSmallChipButton("★Fav") {
            serviceScope.launch {
                val favs = emojiDao.getFavoritesSnapshot().map { it.emoji }
                showItems(favs, "favorites")
            }
        })
        tabBar.addView(makeSmallChipButton("🕒") {
            serviceScope.launch {
                val recents = emojiDao.getRecentSnapshot().map { it.emoji }
                showItems(recents, "recent")
            }
        })
        EmojiAndKaomojiCatalog.categories.forEach { cat ->
            tabBar.addView(makeSmallChipButton(cat.icon) {
                showItems(cat.items, cat.id)
            })
        }
        tabBar.addView(makeSmallChipButton("⌫") { onBackspace() })

        showItems(EmojiAndKaomojiCatalog.categories.first().items, "smileys")
        drawerContainer.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(tabBar)
        })
        drawerContainer.addView(scroll)
    }

    private fun renderClipboardDrawer() {
        drawerContainer.setBackgroundColor(currentConfig.keyboardBackgroundColor.toInt())
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#0D214D"))
            setPadding(dp(10), dp(6), dp(10), dp(6))
        }
        header.addView(TextView(this).apply {
            text = if (currentConfig.incognitoMode) "Smart Clipboard (Incognito Paused)" else "Smart Clipboard"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        header.addView(makeSmallChipButton("Close") {
            drawerMode = DrawerMode.NONE
            applyConfigToUi()
        })

        val listCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(6), dp(8), dp(8))
        }
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(currentConfig.keyboardHeightDp - 44)
            )
            addView(listCol)
        }

        val dao = (application as RareKeyboardApp).container.database.clipboardDao()
        serviceScope.launch {
            val entries = dao.getRecentSnapshot()
            listCol.removeAllViews()
            if (entries.isEmpty()) {
                listCol.addView(TextView(this@RareKeyboardImeService).apply {
                    text = "No clipboard history yet. Copied text appears here when Privacy allows."
                    setTextColor(Color.parseColor("#B0C4DE"))
                    setPadding(dp(12), dp(24), dp(12), dp(24))
                })
            } else {
                entries.forEach { entry ->
                    val card = LinearLayout(this@RareKeyboardImeService).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setBackgroundColor(Color.parseColor("#132859"))
                        setPadding(dp(10), dp(8), dp(10), dp(8))
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply { bottomMargin = dp(6) }
                    }
                    card.addView(TextView(this@RareKeyboardImeService).apply {
                        text = (if (entry.pinned) "📌 " else "") + entry.text.take(120)
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                        setOnClickListener {
                            commitComposingIfNeeded()
                            currentInputConnection?.commitText(entry.text, 1)
                            drawerMode = DrawerMode.NONE
                            applyConfigToUi()
                        }
                    })
                    card.addView(makeSmallChipButton(if (entry.pinned) "Unpin" else "Pin") {
                        serviceScope.launch(Dispatchers.IO) {
                            dao.setPinned(entry.id, !entry.pinned)
                            withContext(Dispatchers.Main) { renderClipboardDrawer() }
                        }
                    })
                    card.addView(makeSmallChipButton("✕") {
                        serviceScope.launch(Dispatchers.IO) {
                            dao.deleteById(entry.id)
                            withContext(Dispatchers.Main) { renderClipboardDrawer() }
                        }
                    })
                    listCol.addView(card)
                }
            }
        }

        drawerContainer.addView(header)
        drawerContainer.addView(scroll)
    }

    private fun renderVoiceDrawer() {
        drawerContainer.setBackgroundColor(currentConfig.keyboardBackgroundColor.toInt())
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(24), dp(16), dp(24))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(currentConfig.keyboardHeightDp)
            )
        }
        val status = TextView(this).apply {
            text = if (isListeningVoice) {
                "Listening (${currentConfig.activeLanguage.displayName})..."
            } else {
                "Tap Start to speak in ${currentConfig.activeLanguage.displayName}"
            }
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setPadding(0, 0, 0, dp(14))
        }
        val actionBtn = makeSmallChipButton(if (isListeningVoice) "Stop" else "Start Mic") {
            if (isListeningVoice) {
                stopVoiceRecognition()
                drawerMode = DrawerMode.NONE
                applyConfigToUi()
            } else {
                startVoiceRecognition()
                renderDrawer()
            }
        }
        val backBtn = makeSmallChipButton("Back to Keyboard") {
            stopVoiceRecognition()
            drawerMode = DrawerMode.NONE
            applyConfigToUi()
        }
        box.addView(status)
        box.addView(actionBtn)
        box.addView(backBtn)
        drawerContainer.addView(box)
    }

    private fun startVoiceRecognition() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            val intent = Intent(this, VoicePermissionActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
            drawerMode = DrawerMode.NONE
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            isListeningVoice = false
            return
        }
        stopVoiceRecognition()
        isListeningVoice = true
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() {
                    isListeningVoice = false
                    rebuildToolbar()
                }
                override fun onError(error: Int) {
                    isListeningVoice = false
                    drawerMode = DrawerMode.NONE
                    applyConfigToUi()
                }
                override fun onResults(results: Bundle?) {
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!spoken.isNullOrBlank()) {
                        commitComposingIfNeeded()
                        currentInputConnection?.commitText("$spoken ", 1)
                    }
                    isListeningVoice = false
                    drawerMode = DrawerMode.NONE
                    applyConfigToUi()
                }
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
        }
        val recogIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentConfig.activeLanguage.speechLocale)
        }
        speechRecognizer?.startListening(recogIntent)
    }

    private fun stopVoiceRecognition() {
        isListeningVoice = false
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    private fun commitTextAndRecordEmoji(emoji: String, category: String) {
        commitComposingIfNeeded()
        currentInputConnection?.commitText(emoji, 1)
        if (!isSensitiveField && !currentConfig.incognitoMode) {
            val dao = (application as RareKeyboardApp).container.database.emojiUsageDao()
            serviceScope.launch(Dispatchers.IO) {
                val prev = dao.find(emoji)
                dao.upsert(
                    com.rarekeyboard.data.local.EmojiUsageEntity(
                        emoji = emoji,
                        category = prev?.category ?: category,
                        isFavorite = prev?.isFavorite ?: false,
                        useCount = (prev?.useCount ?: 0) + 1,
                        lastUsedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    private fun toggleFavoriteEmoji(emoji: String, category: String) {
        val dao = (application as RareKeyboardApp).container.database.emojiUsageDao()
        serviceScope.launch(Dispatchers.IO) {
            val prev = dao.find(emoji)
            dao.upsert(
                com.rarekeyboard.data.local.EmojiUsageEntity(
                    emoji = emoji,
                    category = prev?.category ?: category,
                    isFavorite = !(prev?.isFavorite ?: false),
                    useCount = prev?.useCount ?: 0,
                    lastUsedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private fun makeSmallChipButton(label: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(dp(10), dp(5), dp(10), dp(5))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1D3975"))
                cornerRadius = dp(10).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(6) }
            setOnClickListener { onClick() }
        }
    }

    override fun onKeyPressFeedback() {
        if (currentConfig.soundEnabled) {
            try {
                val audio = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                audio?.playSoundEffect(AudioManager.FX_KEY_CLICK, currentConfig.soundVolume)
            } catch (_: Exception) {
            }
        }
        if (currentConfig.vibrateEnabled) {
            try {
                val ms = (10 + currentConfig.vibrateIntensity * 30).toLong().coerceIn(8L, 45L)
                val amp = (currentConfig.vibrateIntensity * 255).toInt().coerceIn(30, 255)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(ms, amp))
                } else {
                    @Suppress("DEPRECATION")
                    val vib = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vib?.vibrate(VibrationEffect.createOneShot(ms, amp))
                    } else {
                        @Suppress("DEPRECATION")
                        vib?.vibrate(ms)
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    override fun onCharacterKey(output: String, keySpec: KeySpec) {
        val ic = currentInputConnection ?: return

        if (isSensitiveField) {
            ic.commitText(output, 1)
            if (isShifted && !isCapsLock) {
                isShifted = false
                keyboardGrid.updateState(currentConfig, currentPage, false, false, loadedThemeBitmap)
            }
            return
        }

        if (output == " " || output in listOf(".", ",", "!", "?", "।", ";", ":")) {
            val shortcutExpanded = tryExpandShortcut(ic, output)
            if (!shortcutExpanded) {
                commitComposingIfNeeded()
                ic.commitText(output, 1)
            }
            if (output in listOf(".", "!", "?", "।") && currentConfig.autoCapitalize) {
                isShifted = false
            }
            updateAutoCapsState()
            refreshSuggestions()
            return
        }

        val isWordChar = output.length == 1 && (output[0].isLetter() || output[0] in '\u0900'..'\u097F')
        if (currentPage == KeyboardPage.LETTERS && isWordChar) {
            composingBuffer.append(output)
            val displayComposing = when (currentConfig.activeLanguage) {
                KeyboardLanguage.BENGALI -> BengaliPhoneticEngine.transliterate(composingBuffer.toString())
                else -> composingBuffer.toString()
            }
            ic.setComposingText(displayComposing, 1)
            if (isShifted && !isCapsLock) {
                isShifted = false
                keyboardGrid.updateState(currentConfig, currentPage, false, false, loadedThemeBitmap)
            }
            refreshSuggestions()
        } else {
            commitComposingIfNeeded()
            ic.commitText(output, 1)
            refreshSuggestions()
        }
    }

    private fun tryExpandShortcut(ic: android.view.inputmethod.InputConnection, trailingDelimiter: String): Boolean {
        if (!currentConfig.textShortcutsEnabled || currentConfig.incognitoMode) return false
        val raw = composingBuffer.toString().lowercase()
        val expansion = cachedShortcuts[raw] ?: return false
        composingBuffer.clear()
        ic.commitText(expansion + trailingDelimiter, 1)
        return true
    }

    private fun commitComposingIfNeeded() {
        if (composingBuffer.isEmpty()) return
        val ic = currentInputConnection ?: return
        val text = when (currentConfig.activeLanguage) {
            KeyboardLanguage.BENGALI -> BengaliPhoneticEngine.transliterate(composingBuffer.toString())
            else -> composingBuffer.toString()
        }
        ic.commitText(text, 1)
        composingBuffer.clear()
    }

    override fun onBackspace() {
        val ic = currentInputConnection ?: return
        if (composingBuffer.isNotEmpty() && !isSensitiveField) {
            composingBuffer.deleteCharAt(composingBuffer.length - 1)
            if (composingBuffer.isEmpty()) {
                ic.commitText("", 1)
            } else {
                val displayComposing = when (currentConfig.activeLanguage) {
                    KeyboardLanguage.BENGALI -> BengaliPhoneticEngine.transliterate(composingBuffer.toString())
                    else -> composingBuffer.toString()
                }
                ic.setComposingText(displayComposing, 1)
            }
            refreshSuggestions()
            return
        }
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
        updateAutoCapsState()
        refreshSuggestions()
    }

    override fun onShiftToggle() {
        val now = System.currentTimeMillis()
        if (isCapsLock) {
            isCapsLock = false
            isShifted = false
        } else if (isShifted && (now - lastShiftTapTime) < 350L) {
            isCapsLock = true
            isShifted = true
        } else {
            isShifted = !isShifted
        }
        lastShiftTapTime = now
        keyboardGrid.updateState(currentConfig, currentPage, isShifted, isCapsLock, loadedThemeBitmap)
    }

    override fun onEnter() {
        val ic = currentInputConnection ?: return
        commitComposingIfNeeded()
        val info = currentInputEditorInfo
        val imeAction = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        if (imeAction != EditorInfo.IME_ACTION_NONE && imeAction != EditorInfo.IME_ACTION_UNSPECIFIED &&
            (info.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) == 0
        ) {
            ic.performEditorAction(imeAction)
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
        updateAutoCapsState()
        refreshSuggestions()
    }

    override fun onLanguageSwitch() {
        commitComposingIfNeeded()
        val enabled = currentConfig.enabledLanguages.toList().ifEmpty { listOf(KeyboardLanguage.ENGLISH) }
        val idx = enabled.indexOf(currentConfig.activeLanguage)
        val next = enabled[(idx + 1) % enabled.size]
        serviceScope.launch {
            (application as RareKeyboardApp).container.preferences.updateConfig {
                it.copy(activeLanguage = next)
            }
        }
    }

    override fun onModeSwitch() {
        commitComposingIfNeeded()
        currentPage = when (currentPage) {
            KeyboardPage.LETTERS -> KeyboardPage.SYMBOLS_1
            KeyboardPage.SYMBOLS_1 -> KeyboardPage.SYMBOLS_2
            KeyboardPage.SYMBOLS_2 -> KeyboardPage.LETTERS
        }
        keyboardGrid.updateState(currentConfig, currentPage, isShifted, isCapsLock, loadedThemeBitmap)
    }

    override fun onCursorMove(delta: Int) {
        val ic = currentInputConnection ?: return
        commitComposingIfNeeded()
        val keyCode = if (delta > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        repeat(kotlin.math.abs(delta).coerceAtMost(6)) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    override fun onSwipePathCompleted(points: List<Pair<Float, Float>>, keyCenters: List<KeyCenter>) {
        if (isSensitiveField) return
        val candidates = WordPredictorAndSwipeEngine.decodeSwipePath(
            points = points,
            keyCenters = keyCenters,
            language = currentConfig.activeLanguage
        )
        if (candidates.isNotEmpty()) {
            commitComposingIfNeeded()
            currentInputConnection?.commitText("${candidates.first()} ", 1)
            renderSuggestionChips(candidates.drop(1))
        }
    }

    private fun updateAutoCapsState() {
        if (isCapsLock || !currentConfig.autoCapitalize || isSensitiveField ||
            currentConfig.activeLanguage != KeyboardLanguage.ENGLISH
        ) {
            return
        }
        val ic = currentInputConnection ?: return
        val capsMode = ic.getCursorCapsMode(InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)
        val shouldCap = capsMode != 0
        if (shouldCap != isShifted) {
            isShifted = shouldCap
            if (::keyboardGrid.isInitialized) {
                keyboardGrid.updateState(currentConfig, currentPage, isShifted, isCapsLock, loadedThemeBitmap)
            }
        }
    }

    private fun refreshSuggestions() {
        if (!::suggestionRow.isInitialized) return
        if (isSensitiveField) {
            renderSuggestionChips(listOf("🔒 Password Mode — No History or Logging"))
            return
        }
        val raw = composingBuffer.toString()
        val shortcutHit = if (currentConfig.textShortcutsEnabled && raw.isNotBlank()) {
            cachedShortcuts[raw.lowercase()]
        } else null

        val predictions = WordPredictorAndSwipeEngine.predict(raw, currentConfig.activeLanguage)
        val finalList = buildList {
            if (shortcutHit != null) add("⚡ $shortcutHit")
            addAll(predictions)
        }
        renderSuggestionChips(finalList)
    }

    private fun renderSuggestionChips(suggestions: List<String>) {
        if (!::suggestionRow.isInitialized) return
        suggestionRow.removeAllViews()
        suggestions.forEach { suggestion ->
            val cleanWord = suggestion.removePrefix("⚡ ")
            val tv = TextView(this).apply {
                text = suggestion
                setTextColor(
                    if (suggestion.startsWith("🔒")) Color.parseColor("#80CBC4")
                    else if (suggestion.startsWith("⚡")) Color.parseColor("#00E5C4")
                    else Color.WHITE
                )
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setPadding(dp(12), dp(6), dp(12), dp(6))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#132859"))
                    cornerRadius = dp(14).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(8) }
                if (!suggestion.startsWith("🔒")) {
                    setOnClickListener {
                        onKeyPressFeedback()
                        composingBuffer.clear()
                        currentInputConnection?.commitText("$cleanWord ", 1)
                        updateAutoCapsState()
                        refreshSuggestions()
                    }
                }
            }
            suggestionRow.addView(tv)
        }
    }
}
