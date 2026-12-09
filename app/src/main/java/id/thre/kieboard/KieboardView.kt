/*
 * Kieboard - Lightweight AOSP-style Keyboard for ThRE Ecosystem
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.kieboard

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

class KieboardView(context: Context) : View(context) {

    interface OnKeyboardActionListener {
        fun onKeyPress(primaryCode: Int, label: String?)
        fun onCursorMove(steps: Int)
        fun onOpenSettings()
    }

    private data class Key(
        val label: String,
        val subLabel: String? = null,
        val popupChars: Array<String>? = null,
        val code: Int,
        val weight: Float = 1f,
        val styleType: Int = 0, // 0: normal, 1: bottom pill/circle, 2: enter circle, 3: spacebar, 4: extra key
        val isCharKey: Boolean = false,
        val bounds: RectF = RectF()
    )

    private val prefs = KieboardPrefs(context)
    private val rows = ArrayList<List<Key>>()
    private var listener: OnKeyboardActionListener? = null

    var currentMode: Int = MODE_QWERTY
        private set
    var shiftState: Int = 1 // 0: lowercase, 1: shift once, 2: caps lock
        private set
    private var navBarInsetBottom: Int = 0

    // Extra Keys Modifier States (2-state Toggle: false = Off, true = On)
    var isCtrlActive: Boolean = false
        private set
    var isAltActive: Boolean = false
        private set
    var isExtShiftActive: Boolean = false
        private set

    // Background Bitmap, Scrim & Clip Path
    private var customBgBitmap: Bitmap? = null
    private var lastBgModified: Long = -1L
    private val srcBgRect = Rect()
    private val dstBgRect = Rect()
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val scrimPaint = Paint()
    private val bgClipPath = Path()
    private val bgBoundsRect = RectF()
    private val bgTopRadii = FloatArray(8)
    private var enjoyScrimColor: Int = Color.TRANSPARENT

    // Dynamic Monet & EnjoyTheme Colors
    private var colorBg: Int = 0
    private var colorCharKeyBg: Int = 0
    private var colorCharKeyPressed: Int = 0
    private var colorFuncKeyBg: Int = 0
    private var colorFuncKeyPressed: Int = 0
    private var colorKeyPressed: Int = 0
    private var colorAccent: Int = 0
    private var colorAccentPressed: Int = 0
    private var colorText: Int = 0
    private var colorSubText: Int = 0
    private var colorAccentText: Int = 0
    private var colorPopupBg: Int = 0
    private var colorSpacePillOutline: Int = 0

    // EnjoyTheme Card Colors (for BORDER_ENJOY mode)
    private var enjoySurfaceContainer: Int = 0
    private var enjoyDefaultBorderColor: Int = 0
    private var enjoyBorderConfig = prefs.getEnjoyBorderConfig()
    private var lastEnjoyShaderWidth: Int = -1
    private var enjoyGradientShader: LinearGradient? = null
    private var enjoyCustomUnitShader: LinearGradient? = null
    private val enjoyShaderMatrix = Matrix()
    private val enjoyCircleRect = RectF()

    private val bgPaint = Paint()
    private val keyBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val enjoyFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val enjoyStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val spaceOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private val ledPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val popupShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(95, 0, 0, 0)
    }
    private val gearStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val enterIconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val enterIconPath = Path()

    // Punctuation Popup (Long-press '.')
    private var isDotPopupActive = false
    private val popupBounds = RectF()
    private val popupCellBounds = Array(2) { Array(8) { RectF() } }
    private var selectedPopupRow = 1
    private var selectedPopupCol = 6

    // Symbol Variants Horizontal Popup (Long-press symbols)
    private var isSymbolPopupActive = false
    private var activeSymbolPopupChars: Array<String>? = null
    private val symbolPopupBounds = RectF()
    private var symbolPopupCellBounds = emptyArray<RectF>()
    private var selectedSymbolPopupIndex = 0

    // Settings Popup (Long-press ',')
    private var isCommaSettingsActive = false
    private val commaPopupBounds = RectF()

    // Spacebar Trackpad
    private var isSpaceTrackpadSliding = false
    private var lastTrackpadX = 0f

    private var pressedKey: Key? = null
    private var longPressHandled = false
    private val handler = Handler(Looper.getMainLooper())

    private var customBgColor1 = 0
    private var customBgColor2 = 0
    private var isCustomBgGradient = false
    private var lastGradientHeight = -1

    private val repeatKeyRunnable = object : Runnable {
        override fun run() {
            val key = pressedKey
            if (key != null && isRepeatableKey(key.code) && listener != null) {
                longPressHandled = true
                triggerKeyFeedback(false)
                listener?.onKeyPress(key.code, key.label)
                handler.postDelayed(this, 55L)
            }
        }
    }

    private val longPressCharRunnable = object : Runnable {
        override fun run() {
            val key = pressedKey
            if (key == null || isSpaceTrackpadSliding || key.styleType == 4) return

            when {
                key.code == CODE_ENTER -> {
                    longPressHandled = true
                    triggerKeyFeedback(true)
                    val nextState = !prefs.isExtraKeysEnabled
                    prefs.isExtraKeysEnabled = nextState
                    if (!nextState) {
                        resetAllExtraModifiers()
                    }
                    buildKeys()
                    requestLayout()
                    invalidate()
                }
                key.code == CODE_MODE_SYMBOLS -> {
                    longPressHandled = true
                    triggerKeyFeedback(true)
                    prefs.isNumberRowEnabled = !prefs.isNumberRowEnabled
                    buildKeys()
                    requestLayout()
                    invalidate()
                }
                key.code == CODE_SHIFT -> {
                    longPressHandled = true
                    triggerKeyFeedback(true)
                    if (!isExtShiftActive && shiftState == 1) {
                        shiftState = 0
                    }
                    toggleExtShift()
                }
                key.code == '.'.code -> {
                    longPressHandled = true
                    triggerKeyFeedback(true)
                    showDotPopup(key)
                    invalidate()
                }
                key.code == ','.code -> {
                    longPressHandled = true
                    triggerKeyFeedback(true)
                    showCommaSettingsPopup(key)
                    invalidate()
                }
                !key.popupChars.isNullOrEmpty() -> {
                    longPressHandled = true
                    triggerKeyFeedback(true)
                    showSymbolPopup(key)
                    invalidate()
                }
                key.subLabel != null && listener != null -> {
                    longPressHandled = true
                    triggerKeyFeedback(true)
                    val subChar = key.subLabel[0]
                    listener?.onKeyPress(subChar.code, key.subLabel)
                    invalidate()
                }
            }
        }
    }

    init {
        reloadSettingsAndColors()
    }

    fun setOnKeyboardActionListener(listener: OnKeyboardActionListener?) {
        this.listener = listener
    }

    fun reloadSettingsAndColors() {
        reloadMonetColors()
        reloadBackgroundBitmap()
        buildKeys()
        requestLayout()
        invalidate()
    }

    fun toggleCtrl() {
        isCtrlActive = !isCtrlActive
        invalidate()
    }

    fun toggleAlt() {
        isAltActive = !isAltActive
        invalidate()
    }

    fun toggleExtShift() {
        isExtShiftActive = !isExtShiftActive
        if (currentMode == MODE_QWERTY) {
            buildKeys()
            requestLayout()
        }
        invalidate()
    }

    fun resetAllExtraModifiers() {
        isCtrlActive = false
        isAltActive = false
        isExtShiftActive = false
        if (currentMode == MODE_QWERTY) {
            buildKeys()
            requestLayout()
        }
        invalidate()
    }

    private fun isRepeatableKey(code: Int): Boolean {
        return code == CODE_DELETE ||
            code == CODE_EXT_DEL ||
            code == CODE_EXT_LEFT ||
            code == CODE_EXT_RIGHT ||
            code == CODE_EXT_UP ||
            code == CODE_EXT_DOWN ||
            code == CODE_EXT_PGUP ||
            code == CODE_EXT_PGDN
    }

    private fun reloadBackgroundBitmap() {
        val mode = prefs.backgroundMode
        if (KieboardPrefs.BG_DEFAULT == mode) {
            customBgBitmap?.recycle()
            customBgBitmap = null
            lastBgModified = -1L
            return
        }

        val file = prefs.getBackgroundImageFile()
        if (!file.exists()) {
            customBgBitmap?.recycle()
            customBgBitmap = null
            lastBgModified = -1L
            return
        }

        val modified = file.lastModified()
        if (customBgBitmap == null || modified != lastBgModified) {
            customBgBitmap?.recycle()
            customBgBitmap = BitmapFactory.decodeFile(file.absolutePath)
            lastBgModified = modified
        }
    }

    fun updateShiftState(state: Int) {
        this.shiftState = state
        if (currentMode == MODE_QWERTY) {
            buildKeys()
            requestLayout()
            invalidate()
        }
    }

    fun updateKeyboardMode(mode: Int) {
        this.currentMode = mode
        isDotPopupActive = false
        isCommaSettingsActive = false
        isSymbolPopupActive = false
        buildKeys()
        requestLayout()
        invalidate()
    }

    fun getBackgroundColorValue(): Int {
        if (!hasCustomBackground() && customBgColor1 != 0) {
            if (isCustomBgGradient && customBgColor2 != 0) {
                return customBgColor2
            }
            return customBgColor1
        }
        return colorBg
    }

    fun hasCustomBackground(): Boolean {
        val bmp = customBgBitmap
        return bmp != null && !bmp.isRecycled
    }

    fun getTopPopupInset(): Int {
        if (!prefs.isPopupEnabled) return 0
        return (54f * resources.displayMetrics.density).toInt()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        rootWindowInsets?.let { insets ->
            val bottom = extractNavBarBottomInset(insets)
            if (bottom != navBarInsetBottom) {
                navBarInsetBottom = bottom
                requestLayout()
            }
        }
        requestApplyInsets()
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        val bottom = extractNavBarBottomInset(insets)
        if (bottom != navBarInsetBottom) {
            navBarInsetBottom = bottom
            requestLayout()
            invalidate()
        }
        return super.onApplyWindowInsets(insets)
    }

    private fun extractNavBarBottomInset(insets: WindowInsets): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            insets.getInsets(WindowInsets.Type.navigationBars()).bottom
        } else {
            @Suppress("DEPRECATION")
            insets.systemWindowInsetBottom
        }
    }

    /**
     * Unified bottom offset for both custom background and default/color backgrounds:
     * combines the actual system navigation bar inset with the user's `bottomOffsetDp` preference.
     */
    private fun getBottomNavigationOffset(): Int {
        val density = resources.displayMetrics.density
        val userOffsetPx = (prefs.bottomOffsetDp * density).roundToInt()
        return navBarInsetBottom + userOffsetPx
    }

    private fun resolveIsDarkMode(): Boolean {
        return when (prefs.getEnjoyThemeMode()) {
            "dark" -> true
            "light" -> false
            else -> {
                val nightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                nightMode == Configuration.UI_MODE_NIGHT_YES
            }
        }
    }

    fun reloadMonetColors() {
        val isDark = resolveIsDarkMode()
        val isAmoled = isDark && prefs.isEnjoyAmoledEnabled()

        val defaultTextColor: Int
        val defaultSubTextColor: Int

        if (isDark) {
            colorBg = if (isAmoled) {
                Color.BLACK
            } else {
                getSystemColor("system_neutral1_900", Color.parseColor("#13181B"))
            }
            colorCharKeyBg = getSystemColor("system_neutral2_800", Color.parseColor("#2B3439"))
            colorCharKeyPressed = getSystemColor("system_neutral2_700", Color.parseColor("#3E4B52"))
            colorFuncKeyBg = getSystemColor("system_neutral1_800", Color.parseColor("#20272B"))
            colorFuncKeyPressed = getSystemColor("system_neutral2_700", Color.parseColor("#354046"))
            colorKeyPressed = getSystemColor("system_neutral2_800", Color.parseColor("#2C363B"))
            colorAccent = getSystemColor("system_accent1_200", Color.parseColor("#8AB4F8"))
            colorAccentPressed = getSystemColor("system_accent1_300", Color.parseColor("#669DF6"))
            defaultTextColor = getSystemColor("system_neutral1_50", Color.parseColor("#ECEFF1"))
            defaultSubTextColor = getSystemColor("system_neutral2_300", Color.parseColor("#90A4AE"))
            colorAccentText = getSystemColor("system_neutral1_900", Color.parseColor("#111619"))
            colorPopupBg = getSystemColor("system_neutral1_800", Color.parseColor("#252D31"))

            enjoySurfaceContainer = if (isAmoled) {
                Color.parseColor("#0D0F12")
            } else {
                getSystemColor("system_neutral1_800", Color.parseColor("#1C1F26"))
            }
            enjoyDefaultBorderColor = Color.argb(38, 255, 255, 255)
        } else {
            colorBg = getSystemColor("system_neutral1_100", Color.parseColor("#E9EEF2"))
            colorCharKeyBg = getSystemColor("system_neutral1_10", Color.parseColor("#FFFFFF"))
            colorCharKeyPressed = getSystemColor("system_neutral2_200", Color.parseColor("#DCE2E8"))
            colorFuncKeyBg = getSystemColor("system_neutral2_200", Color.parseColor("#D5DCE3"))
            colorFuncKeyPressed = getSystemColor("system_neutral2_300", Color.parseColor("#C2CBD4"))
            colorKeyPressed = getSystemColor("system_neutral2_200", Color.parseColor("#DCE2E8"))
            colorAccent = getSystemColor("system_accent1_600", Color.parseColor("#1A73E8"))
            colorAccentPressed = getSystemColor("system_accent1_700", Color.parseColor("#1557B0"))
            defaultTextColor = getSystemColor("system_neutral1_900", Color.parseColor("#1C2024"))
            defaultSubTextColor = getSystemColor("system_neutral2_600", Color.parseColor("#5F6368"))
            colorAccentText = getSystemColor("system_neutral1_10", Color.WHITE)
            colorPopupBg = getSystemColor("system_neutral1_50", Color.WHITE)

            enjoySurfaceContainer = getSystemColor("system_neutral1_50", Color.parseColor("#F1F4F9"))
            enjoyDefaultBorderColor = Color.argb(31, 15, 23, 42)
        }

        val wallpaperOpacity = prefs.getEnjoyWallpaperOpacity()
        val dimAlpha = ((1f - wallpaperOpacity) * 255f).roundToInt().coerceIn(0, 255)
        val scrimBase = when {
            isAmoled -> Color.BLACK
            isDark -> Color.parseColor("#0B1218")
            else -> Color.WHITE
        }
        enjoyScrimColor = Color.argb(
            dimAlpha,
            Color.red(scrimBase),
            Color.green(scrimBase),
            Color.blue(scrimBase)
        )
        scrimPaint.color = enjoyScrimColor

        enjoyBorderConfig = prefs.getEnjoyBorderConfig()
        lastEnjoyShaderWidth = -1
        enjoyCustomUnitShader = null

        customBgColor1 = prefs.customBgColor1
        customBgColor2 = prefs.customBgColor2
        isCustomBgGradient = prefs.isBgGradientEnabled
        lastGradientHeight = -1

        val isDefaultBgMode = KieboardPrefs.BG_DEFAULT == prefs.backgroundMode
        if (isDefaultBgMode && customBgColor1 != 0) {
            val lum = (0.299 * Color.red(customBgColor1) +
                0.587 * Color.green(customBgColor1) +
                0.114 * Color.blue(customBgColor1)).toInt()
            if (lum < 140) {
                colorCharKeyBg = Color.argb(38, 255, 255, 255)
                colorCharKeyPressed = Color.argb(72, 255, 255, 255)
                colorFuncKeyBg = Color.argb(22, 255, 255, 255)
                colorFuncKeyPressed = Color.argb(56, 255, 255, 255)
                colorKeyPressed = Color.argb(55, 255, 255, 255)
            } else {
                colorCharKeyBg = Color.argb(28, 0, 0, 0)
                colorCharKeyPressed = Color.argb(55, 0, 0, 0)
                colorFuncKeyBg = Color.argb(45, 0, 0, 0)
                colorFuncKeyPressed = Color.argb(72, 0, 0, 0)
                colorKeyPressed = Color.argb(40, 0, 0, 0)
            }
        }

        val customFont = prefs.customFontColor
        if (customFont != 0) {
            colorText = customFont
            val subAlpha = max(120, (Color.alpha(customFont) * 0.72f).toInt())
            colorSubText = Color.argb(
                subAlpha,
                Color.red(customFont), Color.green(customFont), Color.blue(customFont)
            )
            val pillAlpha = max(140, (Color.alpha(customFont) * 0.78f).toInt())
            colorSpacePillOutline = Color.argb(
                pillAlpha,
                Color.red(customFont), Color.green(customFont), Color.blue(customFont)
            )
        } else {
            colorText = defaultTextColor
            colorSubText = defaultSubTextColor
            colorSpacePillOutline = Color.argb(
                150,
                Color.red(defaultTextColor), Color.green(defaultTextColor), Color.blue(defaultTextColor)
            )
        }

        bgPaint.color = colorBg
        subTextPaint.color = colorSubText
        gearStrokePaint.color = colorAccentText
        spaceOutlinePaint.color = colorSpacePillOutline
        invalidate()
    }

    private fun getSystemColor(resName: String, fallbackColor: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val id = resources.getIdentifier(resName, "color", "android")
            if (id != 0) {
                return resources.getColor(id, context.theme)
            }
        }
        return fallbackColor
    }

    private fun triggerKeyFeedback(isLongPress: Boolean) {
        if (prefs.isVibrateEnabled) {
            performHapticFeedback(
                if (isLongPress) HapticFeedbackConstants.LONG_PRESS
                else HapticFeedbackConstants.KEYBOARD_TAP
            )
        }
    }

    private fun showCommaSettingsPopup(commaKey: Key) {
        isCommaSettingsActive = true
        val density = resources.displayMetrics.density
        val boxSize = 48f * density
        val cx = commaKey.bounds.centerX()
        val bottom = commaKey.bounds.top - (6f * density)
        val top = bottom - boxSize
        val left = max(8f * density, cx - (boxSize / 2f))
        commaPopupBounds.set(left, top, left + boxSize, bottom)
    }

    private fun showSymbolPopup(key: Key) {
        val chars = key.popupChars ?: return
        activeSymbolPopupChars = chars
        val count = chars.size
        isSymbolPopupActive = true
        selectedSymbolPopupIndex = 0

        val density = resources.displayMetrics.density
        val pad = 5f * density
        val cellW = 38f * density
        val cellH = 46f * density
        val popupW = (cellW * count) + (pad * 2f)
        val popupH = cellH + (pad * 2f)

        var left = key.bounds.centerX() - (popupW / 2f)
        if (left < 6f * density) left = 6f * density
        if (left + popupW > width - (6f * density)) {
            left = width - (6f * density) - popupW
        }
        val bottom = key.bounds.top - (4f * density)
        val top = bottom - popupH

        symbolPopupBounds.set(left, top, left + popupW, bottom)

        var closestIdx = 0
        var minDist = Float.MAX_VALUE
        symbolPopupCellBounds = Array(count) { i ->
            val cLeft = left + pad + (i * cellW)
            val cTop = top + pad
            val rect = RectF(cLeft, cTop, cLeft + cellW, cTop + cellH)
            val dist = abs(key.bounds.centerX() - rect.centerX())
            if (dist < minDist) {
                minDist = dist
                closestIdx = i
            }
            rect
        }
        selectedSymbolPopupIndex = closestIdx
    }

    private fun updateSymbolPopupSelection(touchX: Float) {
        if (symbolPopupCellBounds.isEmpty()) return
        var bestIdx = selectedSymbolPopupIndex
        var minDist = Float.MAX_VALUE
        for (i in symbolPopupCellBounds.indices) {
            val dist = abs(touchX - symbolPopupCellBounds[i].centerX())
            if (dist < minDist) {
                minDist = dist
                bestIdx = i
            }
        }
        if (bestIdx != selectedSymbolPopupIndex) {
            selectedSymbolPopupIndex = bestIdx
            if (prefs.isVibrateEnabled) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            invalidate()
        }
    }

    private fun showDotPopup(dotKey: Key) {
        isDotPopupActive = true
        selectedPopupRow = 1
        selectedPopupCol = 6

        val density = resources.displayMetrics.density
        val pad = 6f * density
        val cellW = (width * 0.84f - (pad * 2f)) / 8f
        val cellH = 46f * density

        val popupW = (cellW * 8f) + (pad * 2f)
        val popupH = (cellH * 2f) + (pad * 2f)

        var right = min(width - (8f * density), dotKey.bounds.right + (12f * density))
        var left = right - popupW
        if (left < 8f * density) {
            left = 8f * density
            right = left + popupW
        }
        val bottom = dotKey.bounds.top - (4f * density)
        val top = bottom - popupH

        popupBounds.set(left, top, right, bottom)

        for (r in 0 until 2) {
            for (c in 0 until 8) {
                val cLeft = left + pad + (c * cellW)
                val cTop = top + pad + (r * cellH)
                popupCellBounds[r][c].set(cLeft, cTop, cLeft + cellW, cTop + cellH)
            }
        }
    }

    private fun updatePopupSelection(touchX: Float, touchY: Float) {
        var bestR = selectedPopupRow
        var bestC = selectedPopupCol
        var minDist = Float.MAX_VALUE

        for (r in 0 until 2) {
            for (c in 0 until 8) {
                val cell = popupCellBounds[r][c]
                val dx = touchX - cell.centerX()
                val dy = touchY - cell.centerY()
                val dist = (dx * dx) + (dy * dy)
                if (dist < minDist) {
                    minDist = dist
                    bestR = r
                    bestC = c
                }
            }
        }

        if (bestR != selectedPopupRow || bestC != selectedPopupCol) {
            selectedPopupRow = bestR
            selectedPopupCol = bestC
            if (prefs.isVibrateEnabled) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            invalidate()
        }
    }

    private fun getSymbolPopups(symbol: String): Array<String>? = when (symbol) {
        "1" -> arrayOf("\u00BD", "\u2153", "\u00BC", "\u00B9")
        "2" -> arrayOf("\u00B2", "\u2154")
        "3" -> arrayOf("\u00B3", "\u00BE")
        "4" -> arrayOf("\u2074")
        "0" -> arrayOf("\u00B0", "\u2205")
        "$" -> arrayOf("\u00A2", "\u00A3", "\u20AC", "\u00A5", "\u20B1")
        "%" -> arrayOf("\u2030")
        "&" -> arrayOf("\u00A7")
        "-" -> arrayOf("_", "\u2013", "\u2014", "\u00B7")
        "+" -> arrayOf("\u00B1")
        "(" -> arrayOf("[", "{", "<")
        ")" -> arrayOf("]", "}", ">")
        "*" -> arrayOf("\u2020", "\u2021", "\u2605")
        "\"" -> arrayOf("\u201C", "\u201D", "\u00AB", "\u00BB")
        "'" -> arrayOf("\u2018", "\u2019")
        ":" -> arrayOf(";")
        ";" -> arrayOf(":")
        "!" -> arrayOf("\u00A1")
        "?" -> arrayOf("\u00BF")
        "/" -> arrayOf("\\")
        "=" -> arrayOf("\u2260", "\u2248", "\u221E")
        "^" -> arrayOf("\u2191", "\u2193", "\u2190", "\u2192")
        "\u00B6" -> arrayOf("\u00A7")
        else -> null
    }

    private fun parseCustomNumberRowItems(): Array<String> {
        val raw = prefs.customNumberRowItems
        val parts = raw.split(",")
        val result = ArrayList<String>()
        for (part in parts) {
            if (result.size >= 10) break
            val trimmed = part.trim()
            if (trimmed.isNotEmpty()) {
                result.add(trimmed)
            }
        }
        return if (result.isEmpty()) {
            arrayOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        } else {
            result.toTypedArray()
        }
    }

    private fun buildExtraKeys() {
        val extRow1 = listOf(
            Key("Esc", code = CODE_EXT_ESC, styleType = 4),
            Key("Alt", code = CODE_EXT_ALT, styleType = 4),
            Key("Del", code = CODE_EXT_DEL, styleType = 4),
            Key("Home", code = CODE_EXT_HOME, styleType = 4),
            Key("\u25B2", code = CODE_EXT_UP, styleType = 4),
            Key("End", code = CODE_EXT_END, styleType = 4),
            Key("PgUp", code = CODE_EXT_PGUP, styleType = 4)
        )
        rows.add(extRow1)

        val extRow2 = listOf(
            Key("Ctrl", code = CODE_EXT_CTRL, styleType = 4),
            Key("Shift", code = CODE_EXT_SHIFT, styleType = 4),
            Key("Tab", code = CODE_EXT_TAB, styleType = 4),
            Key("\u25C4", code = CODE_EXT_LEFT, styleType = 4),
            Key("\u25BC", code = CODE_EXT_DOWN, styleType = 4),
            Key("\u25BA", code = CODE_EXT_RIGHT, styleType = 4),
            Key("PgDn", code = CODE_EXT_PGDN, styleType = 4)
        )
        rows.add(extRow2)
    }

    private fun buildKeys() {
        rows.clear()
        val hasExtraKeys = prefs.isExtraKeysEnabled
        val hasNumberRow = prefs.isNumberRowEnabled

        if (hasExtraKeys) {
            buildExtraKeys()
        }

        when (currentMode) {
            MODE_QWERTY -> {
                val upper = shiftState > 0 || isExtShiftActive
                val isOverridden = prefs.isOverrideNumberRowEnabled

                if (hasNumberRow) {
                    val numRow = ArrayList<Key>()
                    if (isOverridden) {
                        for (item in parseCustomNumberRowItems()) {
                            val keyCode = if (item.length == 1) item[0].code else CODE_CUSTOM_TEXT
                            numRow.add(Key(item, code = keyCode, isCharKey = true))
                        }
                    } else {
                        val nums = arrayOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
                        for (n in nums) {
                            numRow.add(Key(n, code = n[0].code, isCharKey = true))
                        }
                    }
                    rows.add(numRow)
                }

                val r1 = ArrayList<Key>()
                val l1 = arrayOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
                val s1 = arrayOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
                for (i in l1.indices) {
                    val ch = if (upper) l1[i].uppercase() else l1[i]
                    val sub = if (!hasNumberRow || isOverridden) s1[i] else null
                    r1.add(Key(ch, subLabel = sub, code = ch[0].code, isCharKey = true))
                }
                rows.add(r1)

                val r2 = ArrayList<Key>()
                val l2 = arrayOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
                val s2 = arrayOf("@", "#", "$", "%", "&", "-", "+", "(", ")")
                for (i in l2.indices) {
                    val ch = if (upper) l2[i].uppercase() else l2[i]
                    r2.add(Key(ch, subLabel = s2[i], code = ch[0].code, isCharKey = true))
                }
                rows.add(r2)

                val r3 = ArrayList<Key>()
                val shiftIcon = if (shiftState == 2) "\u21EA" else "\u21E7"
                r3.add(Key(shiftIcon, code = CODE_SHIFT, weight = 1.4f, isCharKey = false))
                val l3 = arrayOf("z", "x", "c", "v", "b", "n", "m")
                val s3 = arrayOf("*", "\"", "'", ":", ";", "!", "?")
                for (i in l3.indices) {
                    val ch = if (upper) l3[i].uppercase() else l3[i]
                    r3.add(Key(ch, subLabel = s3[i], code = ch[0].code, isCharKey = true))
                }
                r3.add(Key("\u232B", code = CODE_DELETE, weight = 1.4f, isCharKey = false))
                rows.add(r3)

                val bottomRow = listOf(
                    Key("?123", code = CODE_MODE_SYMBOLS, weight = 1.35f, styleType = 1, isCharKey = false),
                    Key(",", code = ','.code, weight = 1.0f, styleType = 0, isCharKey = true),
                    Key("", code = CODE_SPACE, weight = 4.3f, styleType = 3, isCharKey = false),
                    Key(".", code = '.'.code, weight = 1.0f, styleType = 0, isCharKey = true),
                    Key("\u21B5", code = CODE_ENTER, weight = 1.35f, styleType = 2, isCharKey = false)
                )
                rows.add(bottomRow)
            }

            MODE_SYMBOLS_1 -> {
                val l1 = arrayOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
                rows.add(l1.map { Key(it, popupChars = getSymbolPopups(it), code = it[0].code, isCharKey = true) })

                val l2 = arrayOf("@", "#", "$", "%", "&", "-", "+", "(", ")")
                rows.add(l2.map { Key(it, popupChars = getSymbolPopups(it), code = it[0].code, isCharKey = true) })

                val r3 = ArrayList<Key>()
                r3.add(Key("=\\<", code = CODE_MODE_MORE_SYMBOLS, weight = 1.4f, isCharKey = false))
                val l3 = arrayOf("*", "\"", "'", ":", ";", "!", "?")
                for (s in l3) {
                    r3.add(Key(s, popupChars = getSymbolPopups(s), code = s[0].code, isCharKey = true))
                }
                r3.add(Key("\u232B", code = CODE_DELETE, weight = 1.4f, isCharKey = false))
                rows.add(r3)

                val bottomRow = listOf(
                    Key("abc", code = CODE_MODE_QWERTY, weight = 1.35f, styleType = 1, isCharKey = false),
                    Key(",", code = ','.code, weight = 1.0f, styleType = 0, isCharKey = true),
                    Key("_", popupChars = getSymbolPopups("_"), code = '_'.code, weight = 1.0f, styleType = 0, isCharKey = true),
                    Key("", code = CODE_SPACE, weight = 3.3f, styleType = 3, isCharKey = false),
                    Key("/", popupChars = getSymbolPopups("/"), code = '/'.code, weight = 1.0f, styleType = 0, isCharKey = true),
                    Key(".", code = '.'.code, weight = 1.0f, styleType = 0, isCharKey = true),
                    Key("\u21B5", code = CODE_ENTER, weight = 1.35f, styleType = 2, isCharKey = false)
                )
                rows.add(bottomRow)
            }

            else -> {
                val l1 = arrayOf("~", "`", "|", "\u2022", "\u221A", "\u03C0", "\u00F7", "\u00D7", "\u00B6", "\u2206")
                rows.add(l1.map { Key(it, popupChars = getSymbolPopups(it), code = it[0].code, isCharKey = true) })

                val l2 = arrayOf("\u00A3", "\u00A2", "\u20AC", "\u00A5", "^", "\u00B0", "=", "{", "}")
                rows.add(l2.map { Key(it, popupChars = getSymbolPopups(it), code = it[0].code, isCharKey = true) })

                val r3 = ArrayList<Key>()
                r3.add(Key("?123", code = CODE_MODE_SYMBOLS, weight = 1.4f, isCharKey = false))
                val l3 = arrayOf("\\", "\u00A9", "\u00AE", "\u2122", "%", "[", "]")
                for (s in l3) {
                    r3.add(Key(s, popupChars = getSymbolPopups(s), code = s[0].code, isCharKey = true))
                }
                r3.add(Key("\u232B", code = CODE_DELETE, weight = 1.4f, isCharKey = false))
                rows.add(r3)

                val bottomRow = listOf(
                    Key("abc", code = CODE_MODE_QWERTY, weight = 1.35f, styleType = 1, isCharKey = false),
                    Key(",", code = ','.code, weight = 1.0f, styleType = 0, isCharKey = true),
                    Key("<", popupChars = getSymbolPopups("<"), code = '<'.code, weight = 1.0f, styleType = 0, isCharKey = true),
                    Key("", code = CODE_SPACE, weight = 3.3f, styleType = 3, isCharKey = false),
                    Key(">", popupChars = getSymbolPopups(">"), code = '>'.code, weight = 1.0f, styleType = 0, isCharKey = true),
                    Key(".", code = '.'.code, weight = 1.0f, styleType = 0, isCharKey = true),
                    Key("\u21B5", code = CODE_ENTER, weight = 1.35f, styleType = 2, isCharKey = false)
                )
                rows.add(bottomRow)
            }
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val density = resources.displayMetrics.density

        val hasExtraKeys = prefs.isExtraKeysEnabled
        val extraKeysHeight = if (hasExtraKeys) {
            (EXTRA_ROW_HEIGHT_DP * EXTRA_ROW_COUNT * density).toInt()
        } else {
            0
        }

        val hasExtraNumRow = currentMode == MODE_QWERTY && prefs.isNumberRowEnabled
        val baseDp = if (hasExtraNumRow) 276f else 234f
        val scale = prefs.heightScale / 100f
        val mainKeysHeight = (baseDp * density * scale).toInt()

        val topInset = getTopPopupInset()
        val totalHeight = topInset + extraKeysHeight + mainKeysHeight + getBottomNavigationOffset()
        setMeasuredDimension(width, totalHeight)
        calculateKeyBounds(width, topInset, extraKeysHeight, mainKeysHeight)
    }

    private fun calculateKeyBounds(width: Int, topOffset: Int, extraKeysHeight: Int, mainKeysHeight: Int) {
        if (rows.isEmpty() || width == 0) return

        val density = resources.displayMetrics.density
        val hasExtraKeys = prefs.isExtraKeysEnabled
        val extraRowsOffset = if (hasExtraKeys) EXTRA_ROW_COUNT else 0

        if (hasExtraKeys) {
            val extTopPad = topOffset + (4f * density)
            val extUsableH = extraKeysHeight - (4f * density)
            val extRowH = extUsableH / EXTRA_ROW_COUNT.toFloat()
            val extMargin = 4f * density
            val extUsableW = width - (extMargin * 2f)

            for (r in 0 until min(extraRowsOffset, rows.size)) {
                val row = rows[r]
                val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat()
                val yTop = extTopPad + (r * extRowH)
                val yBottom = yTop + extRowH
                var xCursor = extMargin
                for (k in row) {
                    val keyW = (k.weight / totalWeight) * extUsableW
                    k.bounds.set(xCursor, yTop, xCursor + keyW, yBottom)
                    xCursor += keyW
                }
            }
        }

        val mainRowCount = rows.size - extraRowsOffset
        if (mainRowCount <= 0) return

        val mainTopPad = topOffset + extraKeysHeight + (if (hasExtraKeys) 3f * density else 6f * density)
        val mainUsableH = mainKeysHeight - (if (hasExtraKeys) 9f * density else 12f * density)
        val mainRowH = mainUsableH / mainRowCount.toFloat()

        val homeRowRelativeIdx = if (currentMode == MODE_QWERTY && prefs.isNumberRowEnabled) 2 else 1
        val homeRowIdx = extraRowsOffset + homeRowRelativeIdx

        for (r in extraRowsOffset until rows.size) {
            val row = rows[r]
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat()

            val horizontalMargin = if (r == homeRowIdx) width * 0.045f else 4f * density
            val usableWidth = width - (horizontalMargin * 2f)

            val relRow = r - extraRowsOffset
            val yTop = mainTopPad + (relRow * mainRowH)
            val yBottom = yTop + mainRowH

            var xCursor = horizontalMargin
            for (k in row) {
                val keyW = (k.weight / totalWeight) * usableWidth
                k.bounds.set(xCursor, yTop, xCursor + keyW, yBottom)
                xCursor += keyW
            }
        }
    }

    private fun isExtraModifierKey(code: Int): Boolean {
        return code == CODE_EXT_CTRL || code == CODE_EXT_ALT || code == CODE_EXT_SHIFT
    }

    private fun isExtraModifierActive(code: Int): Boolean = when (code) {
        CODE_EXT_CTRL -> isCtrlActive
        CODE_EXT_ALT -> isAltActive
        CODE_EXT_SHIFT -> isExtShiftActive
        else -> false
    }

    private fun blendColors(base: Int, overlay: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
        val inv = 1f - r
        val red = (Color.red(base) * inv + Color.red(overlay) * r).roundToInt()
        val green = (Color.green(base) * inv + Color.green(overlay) * r).roundToInt()
        val blue = (Color.blue(base) * inv + Color.blue(overlay) * r).roundToInt()
        return Color.rgb(red, green, blue)
    }

    private fun computeCenterCropSrcRect(
        bmpWidth: Int,
        bmpHeight: Int,
        dstWidth: Int,
        dstHeight: Int,
        outRect: Rect
    ) {
        if (bmpWidth <= 0 || bmpHeight <= 0 || dstWidth <= 0 || dstHeight <= 0) {
            outRect.set(0, 0, max(1, bmpWidth), max(1, bmpHeight))
            return
        }

        val srcAspect = bmpWidth.toFloat() / bmpHeight.toFloat()
        val dstAspect = dstWidth.toFloat() / dstHeight.toFloat()

        if (srcAspect > dstAspect) {
            val cropW = (bmpHeight * dstAspect).roundToInt().coerceIn(1, bmpWidth)
            val left = (bmpWidth - cropW) / 2
            outRect.set(left, 0, left + cropW, bmpHeight)
        } else {
            val cropH = (bmpWidth / dstAspect).roundToInt().coerceIn(1, bmpHeight)
            val top = (bmpHeight - cropH) / 2
            outRect.set(0, top, bmpWidth, top + cropH)
        }
    }

    private fun resolveEnjoyBorderMode(): String {
        return when (enjoyBorderConfig.style) {
            "accent", "gradient", "color", "disable" -> enjoyBorderConfig.style
            else -> if (enjoyBorderConfig.hasCustomBg || hasCustomBackground()) "gradient" else "accent"
        }
    }

    private fun getOrBuildCustomUnitShader(): LinearGradient {
        enjoyCustomUnitShader?.let { return it }

        val cTop = if (enjoyBorderConfig.colorTop != 0) enjoyBorderConfig.colorTop else COLOR_THRE_MINT
        val cBottom = if (enjoyBorderConfig.colorBottom != 0) enjoyBorderConfig.colorBottom else COLOR_GEMINI_PURPLE
        val cLeft = if (enjoyBorderConfig.colorLeft != 0) enjoyBorderConfig.colorLeft else COLOR_THRE_BLUE
        val cRight = if (enjoyBorderConfig.colorRight != 0) enjoyBorderConfig.colorRight else COLOR_GEMINI_PINK

        val activeEntries = ArrayList<Pair<Int, Int>>(4)
        if (enjoyBorderConfig.gradTop) activeEntries.add(0 to cTop)
        if (enjoyBorderConfig.gradBottom) activeEntries.add(1 to cBottom)
        if (enjoyBorderConfig.gradLeft) activeEntries.add(2 to cLeft)
        if (enjoyBorderConfig.gradRight) activeEntries.add(3 to cRight)

        val shader = when {
            activeEntries.isEmpty() -> LinearGradient(
                0f, 0f, 0f, 1f, cTop, cBottom, Shader.TileMode.CLAMP
            )
            activeEntries.size == 1 -> {
                val c = activeEntries[0].second
                LinearGradient(0f, 0f, 0f, 1f, c, c, Shader.TileMode.CLAMP)
            }
            activeEntries.size == 2 -> {
                val pair = setOf(activeEntries[0].first, activeEntries[1].first)
                when (pair) {
                    setOf(0, 1) -> LinearGradient(0f, 0f, 0f, 1f, cTop, cBottom, Shader.TileMode.CLAMP)
                    setOf(2, 3) -> LinearGradient(0f, 0f, 1f, 0f, cLeft, cRight, Shader.TileMode.CLAMP)
                    setOf(0, 3) -> LinearGradient(0f, 0f, 1f, 1f, cTop, cRight, Shader.TileMode.CLAMP)
                    setOf(0, 2) -> LinearGradient(1f, 0f, 0f, 1f, cTop, cLeft, Shader.TileMode.CLAMP)
                    setOf(1, 3) -> LinearGradient(0f, 1f, 1f, 0f, cBottom, cRight, Shader.TileMode.CLAMP)
                    setOf(1, 2) -> LinearGradient(1f, 1f, 0f, 0f, cBottom, cLeft, Shader.TileMode.CLAMP)
                    else -> LinearGradient(
                        0f, 0f, 1f, 1f, activeEntries[0].second, activeEntries[1].second, Shader.TileMode.CLAMP
                    )
                }
            }
            else -> {
                val clockwise = ArrayList<Int>(4)
                if (enjoyBorderConfig.gradTop) clockwise.add(cTop)
                if (enjoyBorderConfig.gradRight) clockwise.add(cRight)
                if (enjoyBorderConfig.gradBottom) clockwise.add(cBottom)
                if (enjoyBorderConfig.gradLeft) clockwise.add(cLeft)
                LinearGradient(0f, 0f, 1f, 1f, clockwise.toIntArray(), null, Shader.TileMode.CLAMP)
            }
        }

        enjoyCustomUnitShader = shader
        return shader
    }

    private fun applyEnjoyBorderStroke(rect: RectF, density: Float): Boolean {
        val mode = resolveEnjoyBorderMode()
        if (mode == "disable") return false

        enjoyStrokePaint.strokeWidth = enjoyBorderConfig.widthDp * density

        when (mode) {
            "gradient" -> {
                if (lastEnjoyShaderWidth != width || enjoyGradientShader == null) {
                    enjoyGradientShader = LinearGradient(
                        0f, 0f, max(1f, width.toFloat()), 0f,
                        intArrayOf(colorAccent, COLOR_GEMINI_PURPLE, COLOR_GEMINI_PINK),
                        null,
                        Shader.TileMode.CLAMP
                    )
                    lastEnjoyShaderWidth = width
                }
                enjoyStrokePaint.shader = enjoyGradientShader
            }
            "color" -> {
                if (enjoyBorderConfig.isGradient) {
                    val unitShader = getOrBuildCustomUnitShader()
                    enjoyShaderMatrix.reset()
                    enjoyShaderMatrix.setScale(max(1f, rect.width()), max(1f, rect.height()))
                    enjoyShaderMatrix.postTranslate(rect.left, rect.top)
                    unitShader.setLocalMatrix(enjoyShaderMatrix)
                    enjoyStrokePaint.shader = unitShader
                } else {
                    enjoyStrokePaint.shader = null
                    enjoyStrokePaint.color = if (enjoyBorderConfig.colorSolid != 0) {
                        enjoyBorderConfig.colorSolid
                    } else {
                        colorAccent
                    }
                }
            }
            "accent" -> {
                enjoyStrokePaint.shader = null
                enjoyStrokePaint.color = colorAccent
            }
            else -> {
                enjoyStrokePaint.shader = null
                enjoyStrokePaint.color = enjoyDefaultBorderColor
            }
        }
        return true
    }

    private fun drawEnjoyKeyRect(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        isPressed: Boolean,
        density: Float,
        isFuncKey: Boolean = false,
        isAccentHighlighted: Boolean = false
    ) {
        val opacity = prefs.enjoyKeyOpacity
        val baseAlpha = (opacity * 255f).toInt().coerceIn(0, 255)
        val effectiveAlpha = if (isPressed) {
            min(255, baseAlpha + 55)
        } else {
            baseAlpha
        }

        val fillBaseColor = when {
            isAccentHighlighted -> blendColors(enjoySurfaceContainer, colorAccent, 0.34f)
            isFuncKey -> blendColors(enjoySurfaceContainer, colorAccent, 0.12f)
            else -> enjoySurfaceContainer
        }

        if (effectiveAlpha > 0) {
            enjoyFillPaint.color = Color.argb(
                effectiveAlpha,
                Color.red(fillBaseColor),
                Color.green(fillBaseColor),
                Color.blue(fillBaseColor)
            )
            canvas.drawRoundRect(rect, radius, radius, enjoyFillPaint)
        }

        if (applyEnjoyBorderStroke(rect, density)) {
            canvas.drawRoundRect(rect, radius, radius, enjoyStrokePaint)
        }
    }

    private fun drawEnjoyKeyCircle(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        isPressed: Boolean,
        density: Float,
        isFuncKey: Boolean = true,
        isAccentHighlighted: Boolean = false
    ) {
        val opacity = prefs.enjoyKeyOpacity
        val baseAlpha = (opacity * 255f).toInt().coerceIn(0, 255)
        val effectiveAlpha = if (isPressed) {
            min(255, baseAlpha + 55)
        } else {
            baseAlpha
        }

        val fillBaseColor = when {
            isAccentHighlighted -> blendColors(enjoySurfaceContainer, colorAccent, 0.38f)
            isFuncKey -> blendColors(enjoySurfaceContainer, colorAccent, 0.14f)
            else -> enjoySurfaceContainer
        }

        if (effectiveAlpha > 0) {
            enjoyFillPaint.color = Color.argb(
                effectiveAlpha,
                Color.red(fillBaseColor),
                Color.green(fillBaseColor),
                Color.blue(fillBaseColor)
            )
            canvas.drawCircle(cx, cy, radius, enjoyFillPaint)
        }

        enjoyCircleRect.set(cx - radius, cy - radius, cx + radius, cy + radius)
        if (applyEnjoyBorderStroke(enjoyCircleRect, density)) {
            canvas.drawCircle(cx, cy, radius, enjoyStrokePaint)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val density = resources.displayMetrics.density
        val showHints = prefs.isShowHintsEnabled
        val showKeyPopup = prefs.isPopupEnabled
        val hasCustomBg = hasCustomBackground()
        val hasCustomBgColor = !hasCustomBg && customBgColor1 != 0
        val hasCustomFont = prefs.customFontColor != 0
        val borderMode = prefs.keyBorderMode
        val isEnjoyBorder = borderMode == KieboardPrefs.BORDER_ENJOY
        val isKieboardBorder = borderMode == KieboardPrefs.BORDER_KIEBOARD
        val topInset = getTopPopupInset()

        val cornerRadius = prefs.topCornerRadius * density
        bgTopRadii[0] = cornerRadius
        bgTopRadii[1] = cornerRadius
        bgTopRadii[2] = cornerRadius
        bgTopRadii[3] = cornerRadius
        bgTopRadii[4] = 0f
        bgTopRadii[5] = 0f
        bgTopRadii[6] = 0f
        bgTopRadii[7] = 0f

        bgBoundsRect.set(0f, topInset.toFloat(), width.toFloat(), height.toFloat())
        if (cornerRadius > 0f) {
            bgClipPath.reset()
            bgClipPath.addRoundRect(bgBoundsRect, bgTopRadii, Path.Direction.CW)
            canvas.save()
            canvas.clipPath(bgClipPath)
        }

        val bgBmp = customBgBitmap
        if (hasCustomBg && bgBmp != null) {
            val activeDstH = max(1, height - topInset)
            computeCenterCropSrcRect(bgBmp.width, bgBmp.height, width, activeDstH, srcBgRect)
            dstBgRect.set(0, topInset, width, height)
            canvas.drawBitmap(bgBmp, srcBgRect, dstBgRect, bitmapPaint)

            if (Color.alpha(enjoyScrimColor) > 0) {
                canvas.drawRect(0f, topInset.toFloat(), width.toFloat(), height.toFloat(), scrimPaint)
            }
        } else if (customBgColor1 != 0) {
            if (isCustomBgGradient && customBgColor2 != 0) {
                if (lastGradientHeight != height || bgPaint.shader == null) {
                    bgPaint.shader = LinearGradient(
                        0f, topInset.toFloat(), 0f, height.toFloat(),
                        customBgColor1, customBgColor2,
                        Shader.TileMode.CLAMP
                    )
                    lastGradientHeight = height
                }
            } else {
                bgPaint.shader = null
                bgPaint.color = customBgColor1
            }
            canvas.drawRect(0f, topInset.toFloat(), width.toFloat(), height.toFloat(), bgPaint)
        } else {
            bgPaint.shader = null
            bgPaint.color = colorBg
            canvas.drawRect(0f, topInset.toFloat(), width.toFloat(), height.toFloat(), bgPaint)
        }

        if (cornerRadius > 0f) {
            canvas.restore()
        }

        if (hasCustomBg) {
            val lum = (0.299 * Color.red(colorText) +
                0.587 * Color.green(colorText) +
                0.114 * Color.blue(colorText)).toInt()
            val shadowColor = if (lum >= 128) Color.argb(180, 0, 0, 0) else Color.argb(170, 255, 255, 255)
            textPaint.setShadowLayer(2.5f * density, 0f, 1f * density, shadowColor)
            subTextPaint.setShadowLayer(2f * density, 0f, 1f * density, shadowColor)
        } else {
            textPaint.clearShadowLayer()
            subTextPaint.clearShadowLayer()
        }
        subTextPaint.color = colorSubText

        val customKeyRadius = prefs.keyBorderRadius * density

        for (r in rows.indices) {
            val row = rows[r]
            val isBottomRow = r == rows.size - 1

            for (k in row) {
                val isPressed = k === pressedKey

                if (k.styleType == 4) {
                    val padX = 2.0f * density
                    val padY = 2.0f * density
                    val keyRect = RectF(
                        k.bounds.left + padX,
                        k.bounds.top + padY,
                        k.bounds.right - padX,
                        k.bounds.bottom - padY
                    )
                    val maxKeyRadius = min(keyRect.width(), keyRect.height()) / 2f
                    val keyRadius = if (isKieboardBorder || isEnjoyBorder) {
                        min(customKeyRadius, maxKeyRadius)
                    } else {
                        min(6f * density, maxKeyRadius)
                    }
                    val modActive = isExtraModifierKey(k.code) && isExtraModifierActive(k.code)

                    when {
                        isEnjoyBorder -> {
                            drawEnjoyKeyRect(
                                canvas = canvas,
                                rect = keyRect,
                                radius = keyRadius,
                                isPressed = isPressed,
                                density = density,
                                isFuncKey = true,
                                isAccentHighlighted = modActive
                            )
                        }
                        isKieboardBorder -> {
                            if (hasCustomBg) {
                                keyBgPaint.color = Color.argb(
                                    if (isPressed) 68 else if (modActive) 45 else 24,
                                    Color.red(colorAccent), Color.green(colorAccent), Color.blue(colorAccent)
                                )
                                canvas.drawRoundRect(keyRect, keyRadius, keyRadius, keyBgPaint)
                                spaceOutlinePaint.strokeWidth = 1.0f * density
                                canvas.drawRoundRect(keyRect, keyRadius, keyRadius, spaceOutlinePaint)
                            } else {
                                keyBgPaint.color = if (isPressed) colorFuncKeyPressed else colorFuncKeyBg
                                canvas.drawRoundRect(keyRect, keyRadius, keyRadius, keyBgPaint)
                            }
                        }
                        isPressed -> {
                            keyBgPaint.color = colorKeyPressed
                            canvas.drawRoundRect(keyRect, keyRadius, keyRadius, keyBgPaint)
                        }
                    }

                    val extTextSize = if (k.label.length == 1) 13.5f * density else 12.0f * density
                    textPaint.textSize = extTextSize
                    textPaint.color = if (modActive && !hasCustomFont) colorAccent else colorText

                    val fm = textPaint.fontMetrics
                    val textY = keyRect.centerY() - ((fm.ascent + fm.descent) / 2f)
                    canvas.drawText(k.label, keyRect.centerX(), textY, textPaint)

                    if (isExtraModifierKey(k.code)) {
                        val ledRadius = 2.1f * density
                        val ledCx = keyRect.right - (5.2f * density)
                        val ledCy = keyRect.top + (5.2f * density)

                        if (modActive) {
                            ledPaint.color = Color.parseColor("#00E676")
                            ledPaint.setShadowLayer(4f * density, 0f, 0f, Color.parseColor("#00E676"))
                            canvas.drawCircle(ledCx, ledCy, ledRadius * 1.15f, ledPaint)
                            ledPaint.clearShadowLayer()
                        } else {
                            ledPaint.clearShadowLayer()
                            ledPaint.color = Color.argb(
                                65,
                                Color.red(colorText), Color.green(colorText), Color.blue(colorText)
                            )
                            canvas.drawCircle(ledCx, ledCy, ledRadius, ledPaint)
                        }
                    }
                    continue
                }

                when (k.styleType) {
                    1 -> {
                        val cx = k.bounds.centerX()
                        val cy = k.bounds.centerY()
                        val targetDiameter = k.bounds.height() - (12f * density)
                        val radius = min(k.bounds.width() - (6f * density), targetDiameter) / 2f

                        when {
                            isEnjoyBorder -> drawEnjoyKeyCircle(
                                canvas = canvas,
                                cx = cx,
                                cy = cy,
                                radius = radius,
                                isPressed = isPressed,
                                density = density,
                                isFuncKey = true,
                                isAccentHighlighted = false
                            )
                            hasCustomBg -> {
                                keyBgPaint.color = Color.argb(
                                    if (isPressed) 62 else 26,
                                    Color.red(colorAccent), Color.green(colorAccent), Color.blue(colorAccent)
                                )
                                canvas.drawCircle(cx, cy, radius, keyBgPaint)
                                spaceOutlinePaint.strokeWidth = 1.3f * density
                                canvas.drawCircle(cx, cy, radius, spaceOutlinePaint)
                            }
                            else -> {
                                keyBgPaint.color = if (isPressed) colorFuncKeyPressed else colorFuncKeyBg
                                canvas.drawCircle(cx, cy, radius, keyBgPaint)
                            }
                        }
                    }

                    2 -> {
                        val cx = k.bounds.centerX()
                        val cy = k.bounds.centerY()
                        val targetDiameter = k.bounds.height() - (12f * density)
                        val radius = min(k.bounds.width() - (6f * density), targetDiameter) / 2f

                        when {
                            isEnjoyBorder -> drawEnjoyKeyCircle(
                                canvas = canvas,
                                cx = cx,
                                cy = cy,
                                radius = radius,
                                isPressed = isPressed,
                                density = density,
                                isFuncKey = true,
                                isAccentHighlighted = true
                            )
                            hasCustomBg -> {
                                keyBgPaint.color = Color.argb(
                                    if (isPressed) 115 else 72,
                                    Color.red(colorAccent), Color.green(colorAccent), Color.blue(colorAccent)
                                )
                                canvas.drawCircle(cx, cy, radius, keyBgPaint)
                                spaceOutlinePaint.strokeWidth = 1.3f * density
                                canvas.drawCircle(cx, cy, radius, spaceOutlinePaint)
                            }
                            hasCustomBgColor -> {
                                keyBgPaint.color = if (isPressed) colorFuncKeyPressed else colorFuncKeyBg
                                canvas.drawCircle(cx, cy, radius, keyBgPaint)
                            }
                            else -> {
                                keyBgPaint.color = if (isPressed) colorAccentPressed else colorAccent
                                canvas.drawCircle(cx, cy, radius, keyBgPaint)
                            }
                        }
                    }

                    3 -> {
                        val padX = 3.5f * density
                        val padY = 6f * density
                        val pillRect = RectF(
                            k.bounds.left + padX,
                            k.bounds.top + padY,
                            k.bounds.right - padX,
                            k.bounds.bottom - padY
                        )
                        val maxRadius = pillRect.height() / 2f
                        val radius = if ((isKieboardBorder || isEnjoyBorder) && !hasCustomBg) {
                            min(customKeyRadius, maxRadius)
                        } else {
                            maxRadius
                        }

                        when {
                            isEnjoyBorder -> drawEnjoyKeyRect(
                                canvas = canvas,
                                rect = pillRect,
                                radius = radius,
                                isPressed = isPressed,
                                density = density,
                                isFuncKey = false,
                                isAccentHighlighted = false
                            )
                            hasCustomBg -> {
                                if (isPressed) {
                                    keyBgPaint.color = Color.argb(
                                        45,
                                        Color.red(colorText), Color.green(colorText), Color.blue(colorText)
                                    )
                                    canvas.drawRoundRect(pillRect, radius, radius, keyBgPaint)
                                }
                                spaceOutlinePaint.strokeWidth = 1.3f * density
                                canvas.drawRoundRect(pillRect, radius, radius, spaceOutlinePaint)
                            }
                            else -> {
                                val spBg = if (isKieboardBorder) {
                                    if (isPressed) colorCharKeyPressed else colorCharKeyBg
                                } else {
                                    if (isPressed) colorFuncKeyPressed else colorFuncKeyBg
                                }
                                keyBgPaint.color = spBg
                                canvas.drawRoundRect(pillRect, radius, radius, keyBgPaint)
                            }
                        }
                    }

                    else -> {
                        val padX = 2.5f * density
                        val padY = if (isBottomRow) 6f * density else 4f * density
                        val keyRect = RectF(
                            k.bounds.left + padX,
                            k.bounds.top + padY,
                            k.bounds.right - padX,
                            k.bounds.bottom - padY
                        )
                        val maxKeyRadius = min(keyRect.width(), keyRect.height()) / 2f
                        val keyRadius = min(customKeyRadius, maxKeyRadius)
                        val isFuncGroup = !k.isCharKey || k.code == ','.code || k.code == '.'.code
                        val isShiftActive = k.code == CODE_SHIFT && shiftState > 0

                        when {
                            isEnjoyBorder -> {
                                drawEnjoyKeyRect(
                                    canvas = canvas,
                                    rect = keyRect,
                                    radius = keyRadius,
                                    isPressed = isPressed,
                                    density = density,
                                    isFuncKey = isFuncGroup,
                                    isAccentHighlighted = isShiftActive
                                )
                            }
                            isKieboardBorder -> {
                                if (hasCustomBg) {
                                    if (isPressed || isFuncGroup) {
                                        keyBgPaint.color = Color.argb(
                                            if (isPressed) 58 else if (isShiftActive) 48 else 22,
                                            Color.red(colorAccent), Color.green(colorAccent), Color.blue(colorAccent)
                                        )
                                        canvas.drawRoundRect(keyRect, keyRadius, keyRadius, keyBgPaint)
                                    }
                                    spaceOutlinePaint.strokeWidth = 1.05f * density
                                    canvas.drawRoundRect(keyRect, keyRadius, keyRadius, spaceOutlinePaint)
                                } else {
                                    keyBgPaint.color = if (isFuncGroup) {
                                        if (isPressed) colorFuncKeyPressed else colorFuncKeyBg
                                    } else {
                                        if (isPressed) colorCharKeyPressed else colorCharKeyBg
                                    }
                                    canvas.drawRoundRect(keyRect, keyRadius, keyRadius, keyBgPaint)
                                }
                            }
                            isPressed -> {
                                keyBgPaint.color = colorKeyPressed
                                canvas.drawRoundRect(keyRect, keyRadius, keyRadius, keyBgPaint)
                            }
                        }
                    }
                }

                when {
                    k.code == CODE_ENTER -> {
                        val enterIconColor = when {
                            isEnjoyBorder && !hasCustomFont -> colorAccent
                            hasCustomBg || hasCustomBgColor || isEnjoyBorder -> colorText
                            else -> colorAccentText
                        }
                        drawEnterIcon(canvas, k.bounds.centerX(), k.bounds.centerY(), density, enterIconColor)
                    }

                    k.code == CODE_DELETE -> {
                        val delColor = if ((isEnjoyBorder || hasCustomBg) && !hasCustomFont) {
                            blendColors(colorText, colorAccent, 0.35f)
                        } else {
                            colorText
                        }
                        drawBackspaceIcon(canvas, k.bounds.centerX(), k.bounds.centerY(), density, delColor)
                    }

                    k.code == CODE_SHIFT -> {
                        val shiftColor = when {
                            hasCustomFont -> colorText
                            shiftState > 0 -> colorAccent
                            isEnjoyBorder || hasCustomBg -> blendColors(colorText, colorAccent, 0.35f)
                            else -> colorText
                        }
                        drawShiftIcon(canvas, k.bounds.centerX(), k.bounds.centerY(), density, shiftColor, shiftState)
                        if (isExtShiftActive) {
                            val padX = 2.5f * density
                            val padY = 4f * density
                            val ledRadius = 2.1f * density
                            val ledCx = (k.bounds.right - padX) - (5.2f * density)
                            val ledCy = (k.bounds.top + padY) + (5.2f * density)

                            ledPaint.color = Color.parseColor("#00E676")
                            ledPaint.setShadowLayer(4f * density, 0f, 0f, Color.parseColor("#00E676"))
                            canvas.drawCircle(ledCx, ledCy, ledRadius * 1.15f, ledPaint)
                            ledPaint.clearShadowLayer()
                        }
                    }

                    k.code == CODE_SPACE -> {
                        if (prefs.isSpaceTextEnabled) {
                            val spText = prefs.spaceText
                            if (spText.isNotEmpty()) {
                                val spTextSize = 13.5f * density
                                textPaint.textSize = spTextSize

                                val maxW = k.bounds.width() - (18f * density)
                                val measuredW = textPaint.measureText(spText)
                                if (measuredW > maxW && measuredW > 0f) {
                                    textPaint.textSize = spTextSize * (maxW / measuredW)
                                }

                                val spAlpha = max(140, (Color.alpha(colorText) * 0.78f).toInt())
                                textPaint.color = Color.argb(
                                    spAlpha,
                                    Color.red(colorText), Color.green(colorText), Color.blue(colorText)
                                )

                                val fm = textPaint.fontMetrics
                                val textY = k.bounds.centerY() - ((fm.ascent + fm.descent) / 2f)
                                canvas.drawText(spText, k.bounds.centerX(), textY, textPaint)
                            }
                        }
                    }

                    k.label.isNotEmpty() -> {
                        if (k.code == CODE_MODE_SYMBOLS ||
                            k.code == CODE_MODE_MORE_SYMBOLS ||
                            k.code == CODE_MODE_QWERTY
                        ) {
                            textPaint.textSize = 14f * density
                            textPaint.color = if ((isEnjoyBorder || hasCustomBg) && !hasCustomFont) {
                                blendColors(colorText, colorAccent, 0.35f)
                            } else {
                                colorText
                            }
                        } else {
                            val baseSize = when {
                                k.label.length == 2 -> 15.5f * density
                                k.label.length >= 3 -> 12.5f * density
                                else -> 21f * density
                            }
                            textPaint.textSize = baseSize
                            textPaint.color = colorText
                        }

                        val fm = textPaint.fontMetrics
                        val textY = k.bounds.centerY() - ((fm.ascent + fm.descent) / 2f)
                        canvas.drawText(k.label, k.bounds.centerX(), textY, textPaint)
                    }
                }

                if (showHints && k.subLabel != null) {
                    subTextPaint.textSize = 10.5f * density
                    val subX = k.bounds.right - (9f * density)
                    val subY = k.bounds.top + (15f * density)
                    canvas.drawText(k.subLabel, subX, subY, subTextPaint)
                }
            }
        }

        val currentPressed = pressedKey
        if (showKeyPopup && currentPressed != null && currentPressed.isCharKey && currentPressed.styleType != 4 &&
            !isDotPopupActive && !isCommaSettingsActive && !isSymbolPopupActive && !longPressHandled
        ) {
            textPaint.clearShadowLayer()

            val popTextSize = when {
                currentPressed.label.length == 2 -> 20f * density
                currentPressed.label.length >= 3 -> 15f * density
                else -> 26f * density
            }
            textPaint.textSize = popTextSize
            textPaint.color = colorText

            val measuredTextW = textPaint.measureText(currentPressed.label) + (16f * density)
            val popW = max(max(currentPressed.bounds.width() * 1.15f, 38f * density), measuredTextW)
            val popH = 52f * density
            var left = currentPressed.bounds.centerX() - (popW / 2f)
            if (left < 4f * density) left = 4f * density
            if (left + popW > width - (4f * density)) left = width - (4f * density) - popW
            val bottom = currentPressed.bounds.top - (2f * density)
            val top = bottom - popH

            val shadow = RectF(left, top + (2f * density), left + popW, bottom + (3f * density))
            canvas.drawRoundRect(shadow, 12f * density, 12f * density, popupShadowPaint)

            val box = RectF(left, top, left + popW, bottom)
            keyBgPaint.color = colorPopupBg
            canvas.drawRoundRect(box, 12f * density, 12f * density, keyBgPaint)

            val fm = textPaint.fontMetrics
            val textY = box.centerY() - ((fm.ascent + fm.descent) / 2f)
            canvas.drawText(currentPressed.label, box.centerX(), textY, textPaint)
        }

        val symChars = activeSymbolPopupChars
        if (isSymbolPopupActive && symChars != null) {
            textPaint.clearShadowLayer()
            val shadowRect = RectF(
                symbolPopupBounds.left,
                symbolPopupBounds.top + (3f * density),
                symbolPopupBounds.right,
                symbolPopupBounds.bottom + (4f * density)
            )
            canvas.drawRoundRect(shadowRect, 14f * density, 14f * density, popupShadowPaint)

            keyBgPaint.color = colorPopupBg
            canvas.drawRoundRect(symbolPopupBounds, 14f * density, 14f * density, keyBgPaint)

            textPaint.textSize = 20f * density
            val fm = textPaint.fontMetrics

            for (i in symbolPopupCellBounds.indices) {
                val cell = symbolPopupCellBounds[i]
                if (i == selectedSymbolPopupIndex) {
                    val selRect = RectF(
                        cell.left + (2f * density),
                        cell.top + (2f * density),
                        cell.right - (2f * density),
                        cell.bottom - (2f * density)
                    )
                    keyBgPaint.color = colorAccent
                    canvas.drawRoundRect(selRect, 10f * density, 10f * density, keyBgPaint)
                    textPaint.color = colorAccentText
                } else {
                    textPaint.color = colorText
                }
                val textY = cell.centerY() - ((fm.ascent + fm.descent) / 2f)
                canvas.drawText(symChars[i], cell.centerX(), textY, textPaint)
            }
        }

        if (isCommaSettingsActive) {
            val shadow = RectF(
                commaPopupBounds.left,
                commaPopupBounds.top + (3f * density),
                commaPopupBounds.right,
                commaPopupBounds.bottom + (4f * density)
            )
            canvas.drawRoundRect(shadow, 14f * density, 14f * density, popupShadowPaint)

            keyBgPaint.color = colorAccent
            canvas.drawRoundRect(commaPopupBounds, 14f * density, 14f * density, keyBgPaint)

            drawGearIcon(canvas, commaPopupBounds.centerX(), commaPopupBounds.centerY(), 11f * density)
        }

        if (isDotPopupActive) {
            textPaint.clearShadowLayer()
            val shadowRect = RectF(
                popupBounds.left,
                popupBounds.top + (3f * density),
                popupBounds.right,
                popupBounds.bottom + (4f * density)
            )
            canvas.drawRoundRect(shadowRect, 14f * density, 14f * density, popupShadowPaint)

            keyBgPaint.color = colorPopupBg
            canvas.drawRoundRect(popupBounds, 14f * density, 14f * density, keyBgPaint)

            textPaint.textSize = 20f * density
            val fm = textPaint.fontMetrics

            for (r in 0 until 2) {
                for (c in 0 until 8) {
                    val cell = popupCellBounds[r][c]
                    val isSelected = r == selectedPopupRow && c == selectedPopupCol

                    if (isSelected) {
                        val selRect = RectF(
                            cell.left + (2f * density),
                            cell.top + (2f * density),
                            cell.right - (2f * density),
                            cell.bottom - (2f * density)
                        )
                        keyBgPaint.color = colorAccent
                        canvas.drawRoundRect(selRect, 10f * density, 10f * density, keyBgPaint)
                        textPaint.color = colorAccentText
                    } else {
                        textPaint.color = colorText
                    }

                    val textY = cell.centerY() - ((fm.ascent + fm.descent) / 2f)
                    canvas.drawText(DOT_POPUP_CHARS[r][c], cell.centerX(), textY, textPaint)
                }
            }
        }
    }

    private fun drawEnterIcon(canvas: Canvas, cx: Float, cy: Float, density: Float, iconColor: Int) {
        enterIconPaint.style = Paint.Style.STROKE
        enterIconPaint.color = iconColor
        enterIconPaint.strokeWidth = 2.1f * density

        val halfW = 7.5f * density
        val halfH = 4.5f * density
        val arrowSize = 3.8f * density

        enterIconPath.reset()
        enterIconPath.moveTo(cx + halfW, cy - halfH)
        enterIconPath.lineTo(cx + halfW, cy + (halfH * 0.45f))
        enterIconPath.lineTo(cx - halfW, cy + (halfH * 0.45f))
        enterIconPath.moveTo(cx - halfW + arrowSize, cy + (halfH * 0.45f) - arrowSize)
        enterIconPath.lineTo(cx - halfW, cy + (halfH * 0.45f))
        enterIconPath.lineTo(cx - halfW + arrowSize, cy + (halfH * 0.45f) + arrowSize)

        canvas.drawPath(enterIconPath, enterIconPaint)
    }

    private fun drawBackspaceIcon(canvas: Canvas, cx: Float, cy: Float, density: Float, iconColor: Int) {
        val halfW = 9.2f * density
        val halfH = 6.2f * density
        val tipOffset = 5.2f * density

        enterIconPaint.style = Paint.Style.FILL_AND_STROKE
        enterIconPaint.color = iconColor
        enterIconPaint.strokeWidth = 1.5f * density

        enterIconPath.reset()
        enterIconPath.moveTo(cx - halfW, cy)
        enterIconPath.lineTo(cx - halfW + tipOffset, cy - halfH)
        enterIconPath.lineTo(cx + halfW, cy - halfH)
        enterIconPath.lineTo(cx + halfW, cy + halfH)
        enterIconPath.lineTo(cx - halfW + tipOffset, cy + halfH)
        enterIconPath.close()
        canvas.drawPath(enterIconPath, enterIconPaint)

        val xColor = if (Color.luminance(iconColor) > 0.5f) Color.parseColor("#13181B") else Color.WHITE
        enterIconPaint.style = Paint.Style.STROKE
        enterIconPaint.color = xColor
        enterIconPaint.strokeWidth = 2.0f * density

        val xCenter = cx + (1.8f * density)
        val xRadius = 2.6f * density
        canvas.drawLine(xCenter - xRadius, cy - xRadius, xCenter + xRadius, cy + xRadius, enterIconPaint)
        canvas.drawLine(xCenter + xRadius, cy - xRadius, xCenter - xRadius, cy + xRadius, enterIconPaint)
    }

    private fun drawShiftIcon(canvas: Canvas, cx: Float, cy: Float, density: Float, iconColor: Int, state: Int) {
        enterIconPaint.color = iconColor
        enterIconPaint.strokeWidth = 1.9f * density
        enterIconPaint.style = if (state > 0) Paint.Style.FILL_AND_STROKE else Paint.Style.STROKE

        val topY = cy - (7.8f * density)
        val shoulderY = cy - (0.4f * density)
        val baseY = if (state == 2) cy + (5.2f * density) else cy + (7.2f * density)
        val wingHalfW = 7.6f * density
        val stemHalfW = 3.5f * density

        enterIconPath.reset()
        enterIconPath.moveTo(cx, topY)
        enterIconPath.lineTo(cx + wingHalfW, shoulderY)
        enterIconPath.lineTo(cx + stemHalfW, shoulderY)
        enterIconPath.lineTo(cx + stemHalfW, baseY)
        enterIconPath.lineTo(cx - stemHalfW, baseY)
        enterIconPath.lineTo(cx - stemHalfW, shoulderY)
        enterIconPath.lineTo(cx - wingHalfW, shoulderY)
        enterIconPath.close()

        canvas.drawPath(enterIconPath, enterIconPaint)

        if (state == 2) {
            enterIconPaint.style = Paint.Style.STROKE
            val barY = cy + (8.2f * density)
            canvas.drawLine(cx - stemHalfW, barY, cx + stemHalfW, barY, enterIconPaint)
        }
        enterIconPaint.style = Paint.Style.STROKE
    }

    private fun drawGearIcon(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        val density = resources.displayMetrics.density
        gearStrokePaint.style = Paint.Style.STROKE
        gearStrokePaint.strokeWidth = 2.1f * density

        val outerR = radius * 0.96f
        enterIconPath.reset()
        for (i in 0 until 6) {
            val angle = Math.toRadians((i * 60.0) - 30.0)
            val px = cx + (cos(angle) * outerR).toFloat()
            val py = cy + (sin(angle) * outerR).toFloat()
            if (i == 0) {
                enterIconPath.moveTo(px, py)
            } else {
                enterIconPath.lineTo(px, py)
            }
        }
        enterIconPath.close()
        canvas.drawPath(enterIconPath, gearStrokePaint)
        canvas.drawCircle(cx, cy, radius * 0.38f, gearStrokePaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        val x = event.x
        val y = event.y
        val density = resources.displayMetrics.density

        when (action) {
            MotionEvent.ACTION_DOWN -> {
                isDotPopupActive = false
                isCommaSettingsActive = false
                isSymbolPopupActive = false
                isSpaceTrackpadSliding = false
                val hit = findKeyAt(x, y)
                pressedKey = hit
                longPressHandled = false
                if (hit != null) {
                    lastTrackpadX = x
                    triggerKeyFeedback(false)
                    if (isRepeatableKey(hit.code)) {
                        handler.postDelayed(repeatKeyRunnable, 360L)
                    } else if (hit.styleType != 4 && (
                            hit.code == CODE_ENTER ||
                            hit.code == CODE_MODE_SYMBOLS ||
                            hit.code == CODE_SHIFT ||
                                hit.code == '.'.code ||
                                hit.code == ','.code ||
                                hit.popupChars != null ||
                                hit.subLabel != null
                            )
                    ) {
                        handler.postDelayed(longPressCharRunnable, 320L)
                    }
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (isDotPopupActive) {
                    updatePopupSelection(x, y)
                    return true
                }
                if (isSymbolPopupActive) {
                    updateSymbolPopupSelection(x)
                    return true
                }
                if (isCommaSettingsActive) {
                    return true
                }

                val activeKey = pressedKey
                if (activeKey != null && activeKey.code == CODE_SPACE && prefs.isSpaceTrackpadEnabled) {
                    val dx = x - lastTrackpadX
                    val stepThreshold = 14f * density
                    if (abs(dx) >= stepThreshold) {
                        isSpaceTrackpadSliding = true
                        val steps = (dx / stepThreshold).toInt()
                        lastTrackpadX += steps * stepThreshold
                        listener?.onCursorMove(steps)
                        if (prefs.isVibrateEnabled) {
                            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    }
                    return true
                }

                val current = findKeyAt(x, y)
                if (current !== pressedKey) {
                    handler.removeCallbacks(repeatKeyRunnable)
                    handler.removeCallbacks(longPressCharRunnable)
                    pressedKey = current
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(repeatKeyRunnable)
                handler.removeCallbacks(longPressCharRunnable)

                if (isCommaSettingsActive) {
                    isCommaSettingsActive = false
                    pressedKey = null
                    invalidate()
                    listener?.onOpenSettings()
                    return true
                }

                val symChars = activeSymbolPopupChars
                if (isSymbolPopupActive && symChars != null) {
                    val chosen = symChars[selectedSymbolPopupIndex]
                    isSymbolPopupActive = false
                    activeSymbolPopupChars = null
                    pressedKey = null
                    invalidate()
                    listener?.onKeyPress(chosen[0].code, chosen)
                    return true
                }

                if (isDotPopupActive) {
                    val chosen = DOT_POPUP_CHARS[selectedPopupRow][selectedPopupCol]
                    isDotPopupActive = false
                    pressedKey = null
                    invalidate()
                    listener?.onKeyPress(chosen[0].code, chosen)
                    return true
                }

                if (isSpaceTrackpadSliding) {
                    isSpaceTrackpadSliding = false
                    pressedKey = null
                    invalidate()
                    return true
                }

                val released = pressedKey
                if (released != null && !longPressHandled) {
                    listener?.onKeyPress(released.code, released.label)
                }
                pressedKey = null
                invalidate()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(repeatKeyRunnable)
                handler.removeCallbacks(longPressCharRunnable)
                isDotPopupActive = false
                isCommaSettingsActive = false
                isSymbolPopupActive = false
                activeSymbolPopupChars = null
                isSpaceTrackpadSliding = false
                pressedKey = null
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun findKeyAt(x: Float, y: Float): Key? {
        for (row in rows) {
            for (k in row) {
                if (k.bounds.contains(x, y)) {
                    return k
                }
            }
        }
        return null
    }

    companion object {
        const val CODE_SHIFT = -1
        const val CODE_MODE_SYMBOLS = -2
        const val CODE_DELETE = -3
        const val CODE_ENTER = -4
        const val CODE_MODE_MORE_SYMBOLS = -5
        const val CODE_MODE_QWERTY = -6
        const val CODE_CUSTOM_TEXT = -7
        const val CODE_SPACE = 32

        const val CODE_EXT_ESC = -101
        const val CODE_EXT_ALT = -102
        const val CODE_EXT_DEL = -103
        const val CODE_EXT_HOME = -104
        const val CODE_EXT_UP = -105
        const val CODE_EXT_END = -106
        const val CODE_EXT_PGUP = -107
        const val CODE_EXT_CTRL = -108
        const val CODE_EXT_SHIFT = -109
        const val CODE_EXT_TAB = -110
        const val CODE_EXT_LEFT = -111
        const val CODE_EXT_DOWN = -112
        const val CODE_EXT_RIGHT = -113
        const val CODE_EXT_PGDN = -114

        const val MODE_QWERTY = 0
        const val MODE_SYMBOLS_1 = 1
        const val MODE_SYMBOLS_2 = 2

        private const val EXTRA_ROW_HEIGHT_DP = 34f
        private const val EXTRA_ROW_COUNT = 2

        private val COLOR_GEMINI_PURPLE = Color.parseColor("#9B72CB")
        private val COLOR_GEMINI_PINK = Color.parseColor("#D96570")

        private val DOT_POPUP_CHARS = arrayOf(
            arrayOf("&", "%", "+", "\"", "-", ":", "'", "@"),
            arrayOf(";", "/", "(", ")", "#", "!", ",", "?")
        )

        private val COLOR_THRE_MINT = Color.parseColor("#4CE0B3")
        private val COLOR_THRE_BLUE = Color.parseColor("#8CC5E3")
    }
}
