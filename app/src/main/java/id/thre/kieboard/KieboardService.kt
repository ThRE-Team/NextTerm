/*
 * Kieboard - Modernized Custom IME for ThRE Apps
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.kieboard

import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.InputType
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Locale

class KieboardService : InputMethodService(), KieboardView.OnKieboardActionListener {

    private lateinit var prefs: KieboardPrefs
    private var kieboardView: KieboardView? = null

    // 2-State Sticky Modifiers (Baris Ekstra: On / Off hingga dimatikan kembali)
    private var isExtCtrlOn = false
    private var isExtAltOn = false
    private var isExtShiftOn = false

    // 3-State QWERTY Bottom Shift: 0 = Off, 1 = One-Shot Shift, 2 = Caps Lock
    private var qwertyShiftState = SHIFT_OFF
    private var lastShiftTapTime = 0L

    // Mode Layout aktif (MODE_QWERTY, MODE_SYMBOLS_1, MODE_SYMBOLS_2)
    private var currentMode = KieboardView.MODE_QWERTY

    private var vibrator: Vibrator? = null
    private var audioManager: AudioManager? = null

    override fun onCreate() {
        super.onCreate()
        prefs = KieboardPrefs(this)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    override fun onCreateInputView(): View {
        val view = KieboardView(this).apply {
            setPrefs(prefs)
            setOnKieboardActionListener(this@KieboardService)
            setKeyboardMode(currentMode)
            syncModifierStates()
        }

        // Penanganan WindowInsets modern untuk target API 35 (Android 15 Edge-to-Edge IME)
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, windowInsets ->
            val navInsets = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
            v.setPadding(
                navInsets.left,
                0,
                navInsets.right,
                navInsets.bottom
            )
            windowInsets
        }

        kieboardView = view
        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        currentMode = KieboardView.MODE_QWERTY
        qwertyShiftState = SHIFT_OFF

        // Auto-kapitalisasi awal kalimat jika bukan field password / terminal / URI
        if (info != null && shouldAutoCapitalize(info)) {
            qwertyShiftState = SHIFT_ON
        }

        kieboardView?.apply {
            reloadPreferences()
            setKeyboardMode(currentMode)
            syncModifierStates()
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        // Reset modifier saat keyboard ditutup agar tidak nyangkut di sesi berikutnya
        isExtCtrlOn = false
        isExtAltOn = false
        isExtShiftOn = false
        qwertyShiftState = SHIFT_OFF
        syncModifierStates()
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val view = kieboardView ?: return
        if (!isFullscreenMode) {
            outInsets.contentTopInsets = view.top
            outInsets.visibleTopInsets = view.top
        }
    }

    // =========================================================================
    // Listener Aksi dari KieboardView
    // =========================================================================

    override fun onKey(primaryCode: Int, keyCodes: IntArray?) {
        val ic = currentInputConnection ?: return
        performKeyFeedback(primaryCode)

        when (primaryCode) {
            // --- Baris Ekstra: 2-State Toggle Modifiers (On / Off) ---
            KieboardView.CODE_EXT_CTRL -> {
                isExtCtrlOn = !isExtCtrlOn
                syncModifierStates()
            }

            KieboardView.CODE_EXT_ALT -> {
                isExtAltOn = !isExtAltOn
                syncModifierStates()
            }

            KieboardView.CODE_EXT_SHIFT -> {
                isExtShiftOn = !isExtShiftOn
                syncModifierStates()
            }

            // --- Tombol Khusus Baris Ekstra & Navigasi ---
            KieboardView.CODE_EXT_ESC -> {
                sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_ESCAPE)
            }

            KieboardView.CODE_EXT_TAB -> {
                if (hasAnyModifierActive()) {
                    sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_TAB)
                } else {
                    // Kirim KeyEvent TAB agar didukung terminal & editor, fallback '\t'
                    sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_TAB)
                }
            }

            KieboardView.CODE_EXT_UP -> {
                sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_DPAD_UP)
            }

            KieboardView.CODE_EXT_DOWN -> {
                sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_DPAD_DOWN)
            }

            KieboardView.CODE_EXT_LEFT -> {
                sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_DPAD_LEFT)
            }

            KieboardView.CODE_EXT_RIGHT -> {
                sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_DPAD_RIGHT)
            }

            KieboardView.CODE_EXT_HOME -> {
                sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_MOVE_HOME)
            }

            KieboardView.CODE_EXT_END -> {
                sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_MOVE_END)
            }

            KieboardView.CODE_EXT_PGUP -> {
                sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_PAGE_UP)
            }

            KieboardView.CODE_EXT_PGDN -> {
                sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_PAGE_DOWN)
            }

            KieboardView.CODE_EXT_DEL -> {
                sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_FORWARD_DEL)
            }

            // --- Shift Bawah QWERTY (1x One-Shot & 2x Caps Lock) ---
            KieboardView.CODE_SHIFT -> {
                handleQwertyShiftTap()
            }

            // --- Backspace / Delete ---
            KieboardView.CODE_DELETE -> {
                handleBackspace(ic)
            }

            // --- Enter / Return ---
            KieboardView.CODE_ENTER -> {
                handleEnterKey(ic)
            }

            // --- Pergantian Mode Keyboard ---
            KieboardView.CODE_MODE_SYMBOLS -> {
                currentMode = if (currentMode == KieboardView.MODE_QWERTY) {
                    KieboardView.MODE_SYMBOLS_1
                } else {
                    KieboardView.MODE_QWERTY
                }
                kieboardView?.setKeyboardMode(currentMode)
                syncModifierStates()
            }

            KieboardView.CODE_MODE_SYMBOLS_ALT -> {
                currentMode = if (currentMode == KieboardView.MODE_SYMBOLS_1) {
                    KieboardView.MODE_SYMBOLS_2
                } else {
                    KieboardView.MODE_SYMBOLS_1
                }
                kieboardView?.setKeyboardMode(currentMode)
                syncModifierStates()
            }

            // --- Pintu Masuk Pengaturan (Long-press Koma) ---
            KieboardView.CODE_OPEN_SETTINGS -> {
                openKieboardSettings()
            }

            // --- Karakter Biasa & Kombinasi PC-Style ---
            else -> {
                if (primaryCode > 0) {
                    handleCharacterInput(ic, primaryCode)
                }
            }
        }
    }

    override fun onText(text: CharSequence) {
        val ic = currentInputConnection ?: return
        performKeyFeedback(0)
        ic.commitText(text, 1)
        consumeOneShotQwertyShift()
    }

    override fun onTrackpadMove(steps: Int) {
        val ic = currentInputConnection ?: return
        if (steps == 0) return
        val keyCode = if (steps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        val count = kotlin.math.abs(steps)
        repeat(count) {
            sendHardwareKeyEvent(ic, keyCode)
        }
    }

    override fun onLongPressComma() {
        performKeyFeedback(KieboardView.CODE_OPEN_SETTINGS)
        openKieboardSettings()
    }

    // =========================================================================
    // Logika Input Karakter & Kombinasi Multi-Modifier PC-Style
    // =========================================================================

    private fun handleCharacterInput(ic: InputConnection, codePoint: Int) {
        val rawChar = codePoint.toChar()
        val effectiveShift = isEffectiveShiftActive()

        // 1. Jika Ctrl atau Alt sedang aktif -> Mode Kombinasi Tombol PC-Style
        if (isExtCtrlOn || isExtAltOn) {
            val lowerChar = rawChar.lowercaseChar()
            val keyCode = charToAndroidKeyCode(lowerChar)

            // Shortcut clipboard & seleksi standar Android jika hanya Ctrl aktif (tanpa Alt/Shift)
            if (isExtCtrlOn && !isExtAltOn && !effectiveShift) {
                when (lowerChar) {
                    'c' -> {
                        sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_C)
                        ic.performContextMenuAction(android.R.id.copy)
                        return
                    }
                    'v' -> {
                        sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_V)
                        ic.performContextMenuAction(android.R.id.paste)
                        return
                    }
                    'x' -> {
                        sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_X)
                        ic.performContextMenuAction(android.R.id.cut)
                        return
                    }
                    'a' -> {
                        sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_A)
                        ic.performContextMenuAction(android.R.id.selectAll)
                        return
                    }
                    'z' -> {
                        sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_Z)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            ic.performContextMenuAction(android.R.id.undo)
                        }
                        return
                    }
                    'y' -> {
                        sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_Y)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            ic.performContextMenuAction(android.R.id.redo)
                        }
                        return
                    }
                }
            }

            // Kirim kombinasi umum: Ctrl+Shift+Key, Ctrl+Alt+Key, Alt+Key, Ctrl+Key
            if (keyCode != KeyEvent.KEYCODE_UNKNOWN) {
                sendHardwareKeyEvent(ic, keyCode)
            } else {
                // Fallback untuk karakter simbol yang tidak punya keycode huruf langsung
                sendCharViaKeyCharacterMap(ic, rawChar)
            }
            return
        }

        // 2. Pengetikan Karakter Normal (dengan dukungan Shift atas / Shift bawah)
        val outChar = if (effectiveShift && rawChar.isLetter()) {
            rawChar.uppercaseChar()
        } else {
            rawChar
        }

        ic.commitText(outChar.toString(), 1)
        consumeOneShotQwertyShift()
    }

    private fun handleBackspace(ic: InputConnection) {
        if (hasAnyModifierActive()) {
            sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_DEL)
            return
        }
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
    }

    private fun handleEnterKey(ic: InputConnection) {
        if (hasAnyModifierActive()) {
            sendHardwareKeyEvent(ic, KeyEvent.KEYCODE_ENTER)
            return
        }

        val info = currentInputEditorInfo
        val imeAction = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        val isMultiLine = (info?.inputType ?: 0) and InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0

        if (!isMultiLine && imeAction != EditorInfo.IME_ACTION_NONE && imeAction != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(imeAction)
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
        consumeOneShotQwertyShift()
    }

    // =========================================================================
    // Pengiriman KeyEvent & MetaState (PC-Style)
    // =========================================================================

    private fun buildCurrentMetaState(): Int {
        var meta = 0
        if (isExtCtrlOn) {
            meta = meta or KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        }
        if (isExtAltOn) {
            meta = meta or KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON
        }
        if (isEffectiveShiftActive()) {
            meta = meta or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        }
        if (qwertyShiftState == SHIFT_CAPS_LOCK) {
            meta = meta or KeyEvent.META_CAPS_LOCK_ON
        }
        return meta
    }

    private fun sendHardwareKeyEvent(ic: InputConnection, keyCode: Int) {
        val now = SystemClock.uptimeMillis()
        val metaState = buildCurrentMetaState()

        val downEvent = KeyEvent(
            now,
            now,
            KeyEvent.ACTION_DOWN,
            keyCode,
            0,
            metaState,
            KeyCharacterMap.VIRTUAL_KEYBOARD,
            0,
            KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
        )
        val upEvent = KeyEvent(
            now,
            now,
            KeyEvent.ACTION_UP,
            keyCode,
            0,
            metaState,
            KeyCharacterMap.VIRTUAL_KEYBOARD,
            0,
            KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
        )

        ic.sendKeyEvent(downEvent)
        ic.sendKeyEvent(upEvent)

        // Hanya reset Shift bawah jika mode 1x one-shot; modifier baris ekstra tetap On
        consumeOneShotQwertyShift()
    }

    private fun sendCharViaKeyCharacterMap(ic: InputConnection, ch: Char) {
        val kcm = KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD)
        val events = kcm.getEvents(charArrayOf(ch))
        val metaState = buildCurrentMetaState()
        if (events != null) {
            for (ev in events) {
                val modified = KeyEvent(
                    ev.downTime,
                    ev.eventTime,
                    ev.action,
                    ev.keyCode,
                    ev.repeatCount,
                    ev.metaState or metaState,
                    ev.deviceId,
                    ev.scanCode,
                    ev.flags or KeyEvent.FLAG_SOFT_KEYBOARD
                )
                ic.sendKeyEvent(modified)
            }
        } else {
            ic.commitText(ch.toString(), 1)
        }
        consumeOneShotQwertyShift()
    }

    private fun charToAndroidKeyCode(ch: Char): Int {
        return when (ch.lowercaseChar()) {
            in 'a'..'z' -> KeyEvent.KEYCODE_A + (ch.lowercaseChar() - 'a')
            in '0'..'9' -> KeyEvent.KEYCODE_0 + (ch - '0')
            ' ' -> KeyEvent.KEYCODE_SPACE
            '-' -> KeyEvent.KEYCODE_MINUS
            '=' -> KeyEvent.KEYCODE_EQUALS
            '[' -> KeyEvent.KEYCODE_LEFT_BRACKET
            ']' -> KeyEvent.KEYCODE_RIGHT_BRACKET
            '\\' -> KeyEvent.KEYCODE_BACKSLASH
            ';' -> KeyEvent.KEYCODE_SEMICOLON
            '\'' -> KeyEvent.KEYCODE_APOSTROPHE
            ',' -> KeyEvent.KEYCODE_COMMA
            '.' -> KeyEvent.KEYCODE_PERIOD
            '/' -> KeyEvent.KEYCODE_SLASH
            '`' -> KeyEvent.KEYCODE_GRAVE
            else -> KeyEvent.KEYCODE_UNKNOWN
        }
    }

    // =========================================================================
    // Manajemen State Shift, LED Modifier & Umpan Balik
    // =========================================================================

    private fun handleQwertyShiftTap() {
        val now = SystemClock.uptimeMillis()
        qwertyShiftState = when (qwertyShiftState) {
            SHIFT_OFF -> SHIFT_ON
            SHIFT_ON -> {
                if (now - lastShiftTapTime <= DOUBLE_TAP_CAPS_TIMEOUT_MS) {
                    SHIFT_CAPS_LOCK
                } else {
                    SHIFT_OFF
                }
            }
            SHIFT_CAPS_LOCK -> SHIFT_OFF
            else -> SHIFT_OFF
        }
        lastShiftTapTime = now
        syncModifierStates()
    }

    private fun consumeOneShotQwertyShift() {
        if (qwertyShiftState == SHIFT_ON) {
            qwertyShiftState = SHIFT_OFF
            syncModifierStates()
        }
    }

    private fun isEffectiveShiftActive(): Boolean {
        return isExtShiftOn || qwertyShiftState != SHIFT_OFF
    }

    private fun hasAnyModifierActive(): Boolean {
        return isExtCtrlOn || isExtAltOn || isEffectiveShiftActive()
    }

    private fun syncModifierStates() {
        kieboardView?.updateModifierIndicators(
            extCtrlOn = isExtCtrlOn,
            extAltOn = isExtAltOn,
            extShiftOn = isExtShiftOn,
            qwertyShiftState = qwertyShiftState
        )
    }

    private fun shouldAutoCapitalize(info: EditorInfo): Boolean {
        val inputType = info.inputType
        val typeClass = inputType and InputType.TYPE_MASK_CLASS
        if (typeClass != InputType.TYPE_CLASS_TEXT) return false

        val variation = inputType and InputType.TYPE_MASK_VARIATION
        if (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_URI ||
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        ) {
            return false
        }

        val capsMode = currentInputConnection?.getCursorCapsMode(inputType) ?: 0
        return capsMode != 0
    }

    private fun performKeyFeedback(primaryCode: Int) {
        if (prefs.isVibrateEnabled()) {
            val durationMs = prefs.getVibrateDurationMs().coerceIn(5L, 80L)
            vibrator?.let { vib ->
                if (vib.hasVibrator()) {
                    vib.vibrate(
                        VibrationEffect.createOneShot(
                            durationMs,
                            VibrationEffect.DEFAULT_AMPLITUDE
                        )
                    )
                }
            }
        }

        if (prefs.isSoundEnabled()) {
            val effect = when (primaryCode) {
                KieboardView.CODE_DELETE -> AudioManager.FX_KEYPRESS_DELETE
                KieboardView.CODE_ENTER -> AudioManager.FX_KEYPRESS_RETURN
                ' '.code -> AudioManager.FX_KEYPRESS_SPACEBAR
                else -> AudioManager.FX_KEYPRESS_STANDARD
            }
            audioManager?.playSoundEffect(effect, -1f)
        }
    }

    private fun openKieboardSettings() {
        val intent = Intent(this, KieboardActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    companion object {
        const val SHIFT_OFF = 0
        const val SHIFT_ON = 1
        const val SHIFT_CAPS_LOCK = 2

        private const val DOUBLE_TAP_CAPS_TIMEOUT_MS = 380L
    }
}
