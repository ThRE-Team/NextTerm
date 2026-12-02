/*
 * Kieboard - Lightweight AOSP-style Keyboard for ThRE Ecosystem
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.kieboard

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.SystemClock
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import kotlin.math.abs

class KieboardService : InputMethodService(), KieboardView.OnKeyboardActionListener {

    private var keyboardView: KieboardView? = null
    private var lastShiftClickTime: Long = 0L

    override fun onCreateInputView(): View {
        val view = KieboardView(this).apply {
            setOnKeyboardActionListener(this@KieboardService)
        }
        keyboardView = view
        updateNavigationBarColor()
        return view
    }

    override fun onWindowShown() {
        super.onWindowShown()
        keyboardView?.let {
            it.reloadSettingsAndColors()
            updateNavigationBarColor()
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        keyboardView?.let {
            it.reloadSettingsAndColors()
            updateNavigationBarColor()
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val view = keyboardView ?: return

        view.reloadSettingsAndColors()
        updateNavigationBarColor()
        view.resetAllExtraModifiers()
        view.updateKeyboardMode(KieboardView.MODE_QWERTY)
        updateAutoCapitalization(info)
    }

    private fun updateNavigationBarColor() {
        val view = keyboardView ?: return
        val window = window?.window ?: return

        val hasCustomBg = view.hasCustomBackground()
        val bgColor = if (hasCustomBg) Color.TRANSPARENT else view.getBackgroundColorValue()

        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        @Suppress("DEPRECATION")
        window.navigationBarColor = bgColor

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        val decorView = window.decorView
        @Suppress("DEPRECATION")
        var flags = decorView.systemUiVisibility
        @Suppress("DEPRECATION")
        flags = if (hasCustomBg) {
            flags or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        } else {
            flags and View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION.inv()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            val isDark = nightMode == Configuration.UI_MODE_NIGHT_YES
            @Suppress("DEPRECATION")
            flags = if (isDark) {
                flags and View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR.inv()
            } else {
                flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            }
        }
        @Suppress("DEPRECATION")
        decorView.systemUiVisibility = flags
    }

    private fun updateAutoCapitalization(info: EditorInfo?) {
        val view = keyboardView ?: return
        if (view.shiftState == 2) return

        val ic = currentInputConnection
        if (ic != null && info != null && info.inputType != InputType.TYPE_NULL) {
            val caps = ic.getCursorCapsMode(info.inputType)
            view.updateShiftState(if (caps != 0) 1 else 0)
        }
    }

    override fun onCursorMove(steps: Int) {
        val ic = currentInputConnection ?: return
        if (steps == 0) return

        val keyCode = if (steps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        val meta = buildActiveMetaState()
        val count = abs(steps)
        for (i in 0 until count) {
            sendRawKeyEvent(ic, keyCode, meta)
        }
    }

    override fun onOpenSettings() {
        val intent = Intent(this, Kieboard::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val view = keyboardView ?: return
        val topOffset = view.getTopPopupInset()
        outInsets.contentTopInsets = topOffset
        outInsets.visibleTopInsets = topOffset
        outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_CONTENT
    }

    private fun buildActiveMetaState(): Int {
        val view = keyboardView ?: return 0
        var meta = 0
        if (view.isCtrlActive) {
            meta = meta or KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        }
        if (view.isAltActive) {
            meta = meta or KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON
        }
        if (view.isExtShiftActive) {
            meta = meta or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        }
        return meta
    }

    private fun sendRawKeyEvent(ic: InputConnection, keyCode: Int, metaState: Int) {
        val now = SystemClock.uptimeMillis()
        val hasCtrl = (metaState and KeyEvent.META_CTRL_ON) != 0
        val hasAlt = (metaState and KeyEvent.META_ALT_ON) != 0
        val hasShift = (metaState and KeyEvent.META_SHIFT_ON) != 0

        var currentMeta = 0
        if (hasCtrl) {
            currentMeta = currentMeta or KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_CTRL_LEFT, 0, currentMeta))
        }
        if (hasAlt) {
            currentMeta = currentMeta or KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ALT_LEFT, 0, currentMeta))
        }
        if (hasShift) {
            currentMeta = currentMeta or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SHIFT_LEFT, 0, currentMeta))
        }

        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, metaState))

        if (hasShift) {
            currentMeta = currentMeta and (KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON).inv()
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SHIFT_LEFT, 0, currentMeta))
        }
        if (hasAlt) {
            currentMeta = currentMeta and (KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON).inv()
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ALT_LEFT, 0, currentMeta))
        }
        if (hasCtrl) {
            currentMeta = currentMeta and (KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON).inv()
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_CTRL_LEFT, 0, currentMeta))
        }
    }

    private fun charToAndroidKeyCode(ch: Char): Int {
        val lower = ch.lowercaseChar()
        if (lower in 'a'..'z') {
            return KeyEvent.KEYCODE_A + (lower - 'a')
        }
        if (lower in '0'..'9') {
            return KeyEvent.KEYCODE_0 + (lower - '0')
        }
        return when (ch) {
            ' ' -> KeyEvent.KEYCODE_SPACE
            '-', '_' -> KeyEvent.KEYCODE_MINUS
            '=', '+' -> KeyEvent.KEYCODE_EQUALS
            '[', '{' -> KeyEvent.KEYCODE_LEFT_BRACKET
            ']', '}' -> KeyEvent.KEYCODE_RIGHT_BRACKET
            '\\', '|' -> KeyEvent.KEYCODE_BACKSLASH
            ';', ':' -> KeyEvent.KEYCODE_SEMICOLON
            '\'', '"' -> KeyEvent.KEYCODE_APOSTROPHE
            ',', '<' -> KeyEvent.KEYCODE_COMMA
            '.', '>' -> KeyEvent.KEYCODE_PERIOD
            '/', '?' -> KeyEvent.KEYCODE_SLASH
            '`', '~' -> KeyEvent.KEYCODE_GRAVE
            '@' -> KeyEvent.KEYCODE_AT
            '#' -> KeyEvent.KEYCODE_POUND
            '*' -> KeyEvent.KEYCODE_STAR
            '(' -> KeyEvent.KEYCODE_NUMPAD_LEFT_PAREN
            ')' -> KeyEvent.KEYCODE_NUMPAD_RIGHT_PAREN
            else -> KeyEvent.KEYCODE_UNKNOWN
        }
    }

    private fun isShiftedSymbol(ch: Char): Boolean {
        return "~!@#$%^&*()_+{}|:\"<>?".indexOf(ch) >= 0
    }

    override fun onKeyPress(primaryCode: Int, label: String?) {
        val view = keyboardView ?: return
        val ic = currentInputConnection ?: return

        val activeMeta = buildActiveMetaState()
        val hasCtrlOrAlt = view.isCtrlActive || view.isAltActive
        val hasExtShift = view.isExtShiftActive

        when (primaryCode) {
            // --- Extra Keys Modifiers (2-State Toggle On/Off) ---
            KieboardView.CODE_EXT_CTRL -> {
                view.toggleCtrl()
                return
            }

            KieboardView.CODE_EXT_ALT -> {
                view.toggleAlt()
                return
            }

            KieboardView.CODE_EXT_SHIFT -> {
                view.toggleExtShift()
                return
            }

            // --- Extra Navigation & Control Keys ---
            KieboardView.CODE_EXT_ESC -> {
                sendRawKeyEvent(ic, KeyEvent.KEYCODE_ESCAPE, activeMeta)
                return
            }

            KieboardView.CODE_EXT_TAB -> {
                sendRawKeyEvent(ic, KeyEvent.KEYCODE_TAB, activeMeta)
                return
            }

            KieboardView.CODE_EXT_DEL -> {
                sendRawKeyEvent(ic, KeyEvent.KEYCODE_FORWARD_DEL, activeMeta)
                return
            }

            KieboardView.CODE_EXT_HOME -> {
                sendRawKeyEvent(ic, KeyEvent.KEYCODE_MOVE_HOME, activeMeta)
                return
            }

            KieboardView.CODE_EXT_END -> {
                sendRawKeyEvent(ic, KeyEvent.KEYCODE_MOVE_END, activeMeta)
                return
            }

            KieboardView.CODE_EXT_PGUP -> {
                sendRawKeyEvent(ic, KeyEvent.KEYCODE_PAGE_UP, activeMeta)
                return
            }

            KieboardView.CODE_EXT_PGDN -> {
                sendRawKeyEvent(ic, KeyEvent.KEYCODE_PAGE_DOWN, activeMeta)
                return
            }

            KieboardView.CODE_EXT_UP -> {
                sendRawKeyEvent(ic, KeyEvent.KEYCODE_DPAD_UP, activeMeta)
                return
            }

            KieboardView.CODE_EXT_DOWN -> {
                sendRawKeyEvent(ic, KeyEvent.KEYCODE_DPAD_DOWN, activeMeta)
                return
            }

            KieboardView.CODE_EXT_LEFT -> {
                sendRawKeyEvent(ic, KeyEvent.KEYCODE_DPAD_LEFT, activeMeta)
                return
            }

            KieboardView.CODE_EXT_RIGHT -> {
                sendRawKeyEvent(ic, KeyEvent.KEYCODE_DPAD_RIGHT, activeMeta)
                return
            }

            // --- Main Keyboard Keys ---
            KieboardView.CODE_DELETE -> {
                if (activeMeta != 0) {
                    sendRawKeyEvent(ic, KeyEvent.KEYCODE_DEL, activeMeta)
                } else {
                    val selected = ic.getSelectedText(0)
                    if (!selected.isNullOrEmpty()) {
                        ic.commitText("", 1)
                    } else {
                        ic.deleteSurroundingText(1, 0)
                    }
                    if (view.currentMode == KieboardView.MODE_QWERTY) {
                        updateAutoCapitalization(currentInputEditorInfo)
                    }
                }
            }

            KieboardView.CODE_SHIFT -> {
                val now = System.currentTimeMillis()
                val currentShift = view.shiftState
                val nextShift = when {
                    currentShift == 1 && (now - lastShiftClickTime) < 400L -> 2
                    currentShift == 0 -> 1
                    else -> 0
                }
                view.updateShiftState(nextShift)
                lastShiftClickTime = now
            }

            KieboardView.CODE_MODE_SYMBOLS -> {
                view.updateKeyboardMode(KieboardView.MODE_SYMBOLS_1)
            }

            KieboardView.CODE_MODE_MORE_SYMBOLS -> {
                view.updateKeyboardMode(KieboardView.MODE_SYMBOLS_2)
            }

            KieboardView.CODE_MODE_QWERTY -> {
                view.updateKeyboardMode(KieboardView.MODE_QWERTY)
            }

            KieboardView.CODE_ENTER -> {
                if (activeMeta != 0) {
                    sendRawKeyEvent(ic, KeyEvent.KEYCODE_ENTER, activeMeta)
                } else {
                    val ei = currentInputEditorInfo
                    val imeOptions = ei?.imeOptions ?: 0
                    val action = imeOptions and EditorInfo.IME_MASK_ACTION
                    val noEnterAction = (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0

                    if (!noEnterAction && (
                            action == EditorInfo.IME_ACTION_SEARCH ||
                                action == EditorInfo.IME_ACTION_SEND ||
                                action == EditorInfo.IME_ACTION_GO ||
                                action == EditorInfo.IME_ACTION_DONE ||
                                action == EditorInfo.IME_ACTION_NEXT
                            )
                    ) {
                        ic.performEditorAction(action)
                    } else {
                        ic.commitText("\n", 1)
                        if (view.currentMode == KieboardView.MODE_QWERTY) {
                            updateAutoCapitalization(ei)
                        }
                    }
                }
            }

            KieboardView.CODE_SPACE -> {
                if (activeMeta != 0) {
                    sendRawKeyEvent(ic, KeyEvent.KEYCODE_SPACE, activeMeta)
                } else {
                    ic.commitText(" ", 1)
                    if (view.currentMode == KieboardView.MODE_QWERTY) {
                        updateAutoCapitalization(currentInputEditorInfo)
                    }
                }
            }

            KieboardView.CODE_CUSTOM_TEXT -> {
                if (!label.isNullOrEmpty()) {
                    ic.commitText(label, 1)
                }
            }

            else -> {
                var textToCommit = label ?: primaryCode.toChar().toString()
                if (hasCtrlOrAlt && textToCommit.length == 1) {
                    val ch = textToCommit[0]
                    val keyCode = charToAndroidKeyCode(ch)
                    var finalMeta = activeMeta
                    if (ch.isUpperCase() || isShiftedSymbol(ch)) {
                        finalMeta = finalMeta or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
                    }
                    if (keyCode != KeyEvent.KEYCODE_UNKNOWN) {
                        sendRawKeyEvent(ic, keyCode, finalMeta)
                    } else {
                        ic.commitText(textToCommit, 1)
                    }
                } else {
                    if (hasExtShift && textToCommit.length == 1) {
                        textToCommit = textToCommit.uppercase()
                    }
                    ic.commitText(textToCommit, 1)
                }

                if (view.currentMode == KieboardView.MODE_QWERTY && view.shiftState == 1) {
                    view.updateShiftState(0)
                }
            }
        }
    }
}
