package com.rarekeyboard.ime

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.rarekeyboard.engine.KeyCenter
import com.rarekeyboard.engine.KeyLayouts
import com.rarekeyboard.engine.KeySpec
import com.rarekeyboard.engine.KeyType
import com.rarekeyboard.engine.KeyboardPage
import com.rarekeyboard.model.KeyShape
import com.rarekeyboard.model.KeyboardConfig
import com.rarekeyboard.model.ThemeBrightnessMode
import kotlin.math.abs
import kotlin.math.hypot

class KeyboardGridView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    interface Listener {
        fun onKeyPressFeedback()
        fun onCharacterKey(output: String, keySpec: KeySpec)
        fun onBackspace()
        fun onShiftToggle()
        fun onEnter()
        fun onLanguageSwitch()
        fun onModeSwitch()
        fun onCursorMove(delta: Int)
        fun onSwipePathCompleted(points: List<Pair<Float, Float>>, keyCenters: List<KeyCenter>)
    }

    private data class RenderedKey(
        val spec: KeySpec,
        val rect: RectF
    )

    var listener: Listener? = null

    private var config: KeyboardConfig = KeyboardConfig()
    private var page: KeyboardPage = KeyboardPage.LETTERS
    private var isShifted: Boolean = false
    private var isCapsLock: Boolean = false
    private var backgroundBitmap: Bitmap? = null

    private val renderedKeys = mutableListOf<RenderedKey>()
    private var activeKey: RenderedKey? = null
    private var downX = 0f
    private var downY = 0f
    private var isSwiping = false
    private var isSpaceCursorDragging = false
    private var spaceLastX = 0f
    private var longPressTriggered = false

    private val swipePoints = mutableListOf<Pair<Float, Float>>()
    private val swipePath = Path()
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()

    private val handler = Handler(Looper.getMainLooper())
    private var altPopupWindow: PopupWindow? = null

    private val backspaceRepeatRunnable = object : Runnable {
        override fun run() {
            if (activeKey?.spec?.type == KeyType.BACKSPACE && !longPressTriggered) {
                listener?.onBackspace()
                listener?.onKeyPressFeedback()
                handler.postDelayed(this, 65L)
            }
        }
    }

    private val longPressRunnable = Runnable {
        val current = activeKey ?: return@Runnable
        if (isSwiping || isSpaceCursorDragging) return@Runnable
        val alts = if (isShifted || isCapsLock) current.spec.shiftAlternates else current.spec.alternates
        if (alts.isNotEmpty() && current.spec.type in setOf(
                KeyType.CHAR, KeyType.COMMA, KeyType.PERIOD
            )
        ) {
            longPressTriggered = true
            showAlternatesPopup(current, alts)
        }
    }

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = resources.displayMetrics.density * 1f
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val swipePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = resources.displayMetrics.density * 5f
        color = Color.parseColor("#00E5C4")
    }

    fun updateState(
        newConfig: KeyboardConfig,
        newPage: KeyboardPage,
        shifted: Boolean,
        capsLock: Boolean,
        bgBitmap: Bitmap?
    ) {
        val heightChanged = config.keyboardHeightDp != newConfig.keyboardHeightDp ||
            config.numberRowEnabled != newConfig.numberRowEnabled
        config = newConfig
        page = newPage
        isShifted = shifted
        isCapsLock = capsLock
        backgroundBitmap = bgBitmap
        if (heightChanged) {
            requestLayout()
        }
        rebuildKeyRects(width, height)
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredHeightPx = (config.keyboardHeightDp * resources.displayMetrics.density).toInt()
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = resolveSize(desiredHeightPx, heightMeasureSpec)
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuildKeyRects(w, h)
    }

    private fun rebuildKeyRects(w: Int, h: Int) {
        renderedKeys.clear()
        if (w <= 0 || h <= 0) return

        val rows = KeyLayouts.rowsFor(
            language = config.activeLanguage,
            page = page,
            includeNumberRow = config.numberRowEnabled
        )
        if (rows.isEmpty()) return

        val density = resources.displayMetrics.density
        val hPad = 4f * density
        val vPad = 5f * density
        val keyGapX = (5f * density) / config.keySizeScale.coerceIn(0.8f, 1.2f)
        val keyGapY = (6f * density) / config.keySizeScale.coerceIn(0.8f, 1.2f)

        val usableH = (h - vPad * 2).coerceAtLeast(1f)
        val rowHeight = usableH / rows.size

        rows.forEachIndexed { rowIndex, row ->
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
            val usableW = (w - hPad * 2).coerceAtLeast(1f)
            // Center 9-key middle row neatly like standard mobile keyboards
            val rowFillRatio = if (row.size == 9 && row.none { it.type == KeyType.SHIFT }) 0.92f else 1.0f
            val rowWidth = usableW * rowFillRatio
            var cursorX = hPad + (usableW - rowWidth) / 2f
            val top = vPad + rowIndex * rowHeight + keyGapY / 2f
            val bottom = vPad + (rowIndex + 1) * rowHeight - keyGapY / 2f

            row.forEach { spec ->
                val cellWidth = (spec.weight / totalWeight) * rowWidth
                val rect = RectF(
                    cursorX + keyGapX / 2f,
                    top,
                    cursorX + cellWidth - keyGapX / 2f,
                    bottom
                )
                renderedKeys.add(RenderedKey(spec, rect))
                cursorX += cellWidth
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val isLight = config.brightnessMode == ThemeBrightnessMode.LIGHT
        val baseBgColor = if (isLight && config.activeThemeId == "default_navy_cyan") {
            Color.parseColor("#EEF2FA")
        } else {
            config.keyboardBackgroundColor.toInt()
        }

        val bmp = backgroundBitmap
        if (bmp != null && !bmp.isRecycled) {
            val scale = maxOf(w / bmp.width, h / bmp.height)
            val drawW = bmp.width * scale
            val drawH = bmp.height * scale
            val left = (w - drawW) / 2f
            val top = (h - drawH) / 2f
            canvas.drawBitmap(
                bmp,
                Rect(0, 0, bmp.width, bmp.height),
                RectF(left, top, left + drawW, top + drawH),
                null
            )
            bgPaint.color = Color.argb(if (isLight) 75 else 115, 4, 10, 26)
            canvas.drawRect(0f, 0f, w, h, bgPaint)
        } else {
            bgPaint.shader = LinearGradient(
                0f, 0f, 0f, h,
                baseBgColor,
                ColorUtils.blendARGB(baseBgColor, Color.BLACK, 0.25f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, bgPaint)
            bgPaint.shader = null
        }

        val density = resources.displayMetrics.density
        val cornerRadius = when (config.keyShape) {
            KeyShape.NORMAL -> 7f * density
            KeyShape.BOX -> 2.5f * density
            KeyShape.ROUNDED -> 18f * density
        }

        val baseKeyColor = if (isLight && config.activeThemeId == "default_navy_cyan") {
            Color.parseColor("#FFFFFF")
        } else {
            config.keyBackgroundColor.toInt()
        }
        val baseTextColor = if (isLight && config.activeThemeId == "default_navy_cyan") {
            Color.parseColor("#0B1633")
        } else {
            config.keyTextColor.toInt()
        }
        val alphaInt = (config.keyBackgroundAlpha.coerceIn(0.15f, 1.0f) * 255).toInt()

        textPaint.textSize = config.fontSizeSp * resources.displayMetrics.scaledDensity *
            config.keySizeScale.coerceIn(0.85f, 1.15f)
        hintPaint.textSize = (config.fontSizeSp * 0.52f) * resources.displayMetrics.scaledDensity

        for (key in renderedKeys) {
            val isPressed = activeKey == key
            val isSpecial = key.spec.type != KeyType.CHAR && key.spec.type != KeyType.SPACE

            val rawKeyFill = when {
                key.spec.type == KeyType.ENTER -> Color.parseColor("#00D9B8")
                key.spec.type == KeyType.SHIFT && (isShifted || isCapsLock) -> Color.parseColor("#00D9B8")
                isSpecial -> ColorUtils.blendARGB(baseKeyColor, if (isLight) Color.GRAY else Color.BLACK, 0.22f)
                else -> baseKeyColor
            }
            val finalFill = if (isPressed) {
                ColorUtils.blendARGB(rawKeyFill, Color.parseColor("#00E5C4"), 0.35f)
            } else {
                rawKeyFill
            }
            keyFillPaint.color = ColorUtils.setAlphaComponent(finalFill, alphaInt)
            canvas.drawRoundRect(key.rect, cornerRadius, cornerRadius, keyFillPaint)

            if (config.keyBorderEnabled) {
                keyBorderPaint.color = ColorUtils.setAlphaComponent(
                    if (isLight) Color.parseColor("#B8C4DC") else Color.parseColor("#4DA8DA"),
                    (alphaInt * 0.45f).toInt()
                )
                canvas.drawRoundRect(key.rect, cornerRadius, cornerRadius, keyBorderPaint)
            }

            val label = when {
                key.spec.type == KeyType.SPACE -> config.activeLanguage.displayName
                isShifted || isCapsLock -> key.spec.shiftLabel
                else -> key.spec.label
            }

            textPaint.color = if (key.spec.type == KeyType.ENTER ||
                (key.spec.type == KeyType.SHIFT && (isShifted || isCapsLock))
            ) {
                Color.parseColor("#04152D")
            } else {
                baseTextColor
            }

            if (key.spec.type == KeyType.SPACE || key.spec.type == KeyType.MODE_SYMBOLS) {
                textPaint.textSize = 13f * resources.displayMetrics.scaledDensity
            } else {
                textPaint.textSize = config.fontSizeSp * resources.displayMetrics.scaledDensity *
                    config.keySizeScale.coerceIn(0.85f, 1.15f)
            }

            val fontMetrics = textPaint.fontMetrics
            val textY = key.rect.centerY() - (fontMetrics.ascent + fontMetrics.descent) / 2f
            canvas.drawText(label, key.rect.centerX(), textY, textPaint)

            // Draw subtle alternate-character hint on top-right
            val alts = if (isShifted || isCapsLock) key.spec.shiftAlternates else key.spec.alternates
            if (alts.isNotEmpty() && key.spec.type == KeyType.CHAR) {
                hintPaint.color = ColorUtils.setAlphaComponent(baseTextColor, 145)
                canvas.drawText(
                    alts.first(),
                    key.rect.right - 5f * density,
                    key.rect.top + 11f * density,
                    hintPaint
                )
            }
        }

        if (isSwiping && swipePoints.size > 1) {
            canvas.drawPath(swipePath, swipePaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dismissAltPopup()
                downX = event.x
                downY = event.y
                spaceLastX = event.x
                isSwiping = false
                isSpaceCursorDragging = false
                longPressTriggered = false
                swipePoints.clear()
                swipePath.reset()

                val hit = findKeyAt(event.x, event.y)
                activeKey = hit
                if (hit != null) {
                    listener?.onKeyPressFeedback()
                    if (hit.spec.type == KeyType.BACKSPACE) {
                        listener?.onBackspace()
                        handler.postDelayed(backspaceRepeatRunnable, 360L)
                    } else if (hit.spec.alternates.isNotEmpty() &&
                        hit.spec.type in setOf(KeyType.CHAR, KeyType.COMMA, KeyType.PERIOD)
                    ) {
                        handler.postDelayed(longPressRunnable, 380L)
                    }
                    if (config.swipeTypingEnabled && hit.spec.type == KeyType.CHAR && page == KeyboardPage.LETTERS) {
                        swipePoints.add(event.x to event.y)
                        swipePath.moveTo(event.x, event.y)
                    }
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val current = activeKey ?: return true
                if (longPressTriggered) return true

                if (current.spec.type == KeyType.SPACE) {
                    val dx = event.x - spaceLastX
                    val stepPx = 18f * resources.displayMetrics.density
                    if (abs(dx) >= stepPx) {
                        isSpaceCursorDragging = true
                        handler.removeCallbacks(longPressRunnable)
                        val steps = (dx / stepPx).toInt()
                        if (steps != 0) {
                            listener?.onCursorMove(steps)
                            spaceLastX += steps * stepPx
                        }
                    }
                    return true
                }

                val distFromDown = hypot(event.x - downX, event.y - downY)
                if (config.swipeTypingEnabled &&
                    current.spec.type == KeyType.CHAR &&
                    page == KeyboardPage.LETTERS &&
                    distFromDown > touchSlop * 2.2f
                ) {
                    if (!isSwiping) {
                        isSwiping = true
                        handler.removeCallbacks(longPressRunnable)
                    }
                    swipePoints.add(event.x to event.y)
                    swipePath.lineTo(event.x, event.y)
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                handler.removeCallbacks(backspaceRepeatRunnable)

                val pressed = activeKey
                if (isSwiping && swipePoints.size >= 4) {
                    val centers = renderedKeys
                        .filter { it.spec.type == KeyType.CHAR && it.spec.output.length == 1 }
                        .map { KeyCenter(it.spec.output.first(), it.rect.centerX(), it.rect.centerY()) }
                    listener?.onSwipePathCompleted(swipePoints.toList(), centers)
                } else if (!longPressTriggered && !isSpaceCursorDragging && pressed != null &&
                    event.actionMasked == MotionEvent.ACTION_UP
                ) {
                    val releaseKey = findKeyAt(event.x, event.y) ?: pressed
                    dispatchKey(releaseKey.spec)
                }

                activeKey = null
                isSwiping = false
                isSpaceCursorDragging = false
                swipePoints.clear()
                swipePath.reset()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun dispatchKey(spec: KeySpec) {
        when (spec.type) {
            KeyType.CHAR, KeyType.COMMA, KeyType.PERIOD -> {
                val out = if (isShifted || isCapsLock) spec.shiftOutput else spec.output
                listener?.onCharacterKey(out, spec)
            }
            KeyType.SPACE -> listener?.onCharacterKey(" ", spec)
            KeyType.SHIFT -> listener?.onShiftToggle()
            KeyType.ENTER -> listener?.onEnter()
            KeyType.LANGUAGE -> listener?.onLanguageSwitch()
            KeyType.MODE_SYMBOLS -> listener?.onModeSwitch()
            KeyType.BACKSPACE -> Unit // already handled on ACTION_DOWN + repeat
            KeyType.EMOJI_SHORTCUT -> Unit
        }
    }

    private fun findKeyAt(x: Float, y: Float): RenderedKey? {
        return renderedKeys.firstOrNull { it.rect.contains(x, y) }
            ?: renderedKeys.minByOrNull { hypot(x - it.rect.centerX(), y - it.rect.centerY()) }
    }

    private fun showAlternatesPopup(key: RenderedKey, alts: List<String>) {
        dismissAltPopup()
        val density = resources.displayMetrics.density
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#0D214D"))
            setPadding((6 * density).toInt(), (4 * density).toInt(), (6 * density).toInt(), (4 * density).toInt())
        }
        alts.forEach { ch ->
            val tv = TextView(context).apply {
                text = ch
                textSize = 18f
                setTextColor(Color.WHITE)
                setPadding((10 * density).toInt(), (6 * density).toInt(), (10 * density).toInt(), (6 * density).toInt())
                setOnClickListener {
                    listener?.onCharacterKey(ch, key.spec)
                    dismissAltPopup()
                }
            }
            container.addView(tv)
        }
        val popup = PopupWindow(
            container,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            false
        ).apply {
            isOutsideTouchable = true
            elevation = 12f * density
        }
        val loc = IntArray(2)
        getLocationInWindow(loc)
        val popupX = (loc[0] + key.rect.centerX() - (alts.size * 18 * density)).toInt().coerceAtLeast(8)
        val popupY = (loc[1] + key.rect.top - 52 * density).toInt().coerceAtLeast(8)
        popup.showAtLocation(this, Gravity.NO_GRAVITY, popupX, popupY)
        altPopupWindow = popup
    }

    fun dismissAltPopup() {
        altPopupWindow?.dismiss()
        altPopupWindow = null
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        handler.removeCallbacksAndMessages(null)
        dismissAltPopup()
    }
}
