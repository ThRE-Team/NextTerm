/*
 * Kieboard - Lightweight AOSP-style Keyboard for ThRE Ecosystem
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.kieboard

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import java.io.File

class KieboardPrefs(context: Context) {

    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val enjoyPrefs: SharedPreferences =
        appContext.getSharedPreferences(ENJOY_PREF_NAME, Context.MODE_PRIVATE)

    // --- Layout & Rows ---
    var isNumberRowEnabled: Boolean
        get() = prefs.getBoolean(KEY_NUMBER_ROW, false)
        set(value) = prefs.edit { putBoolean(KEY_NUMBER_ROW, value) }

    var isOverrideNumberRowEnabled: Boolean
        get() = prefs.getBoolean(KEY_OVERRIDE_NUM_ROW, false)
        set(value) = prefs.edit { putBoolean(KEY_OVERRIDE_NUM_ROW, value) }

    var customNumberRowItems: String
        get() = prefs.getString(KEY_CUSTOM_NUM_ITEMS, DEFAULT_CUSTOM_NUM_ITEMS)
            ?: DEFAULT_CUSTOM_NUM_ITEMS
        set(value) = prefs.edit { putString(KEY_CUSTOM_NUM_ITEMS, value) }

    var isExtraKeysEnabled: Boolean
        get() = prefs.getBoolean(KEY_EXTRA_KEYS_ROW, false)
        set(value) = prefs.edit { putBoolean(KEY_EXTRA_KEYS_ROW, value) }

    var isShowHintsEnabled: Boolean
        get() = prefs.getBoolean(KEY_SHOW_HINTS, true)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_HINTS, value) }

    var heightScale: Int
        get() = prefs.getInt(KEY_HEIGHT_SCALE, 100).coerceIn(70, 130)
        set(value) = prefs.edit { putInt(KEY_HEIGHT_SCALE, value.coerceIn(70, 130)) }

    // --- Spacebar & Typing Response ---
    var isSpaceTrackpadEnabled: Boolean
        get() = prefs.getBoolean(KEY_SPACE_TRACKPAD, true)
        set(value) = prefs.edit { putBoolean(KEY_SPACE_TRACKPAD, value) }

    var isSpaceTextEnabled: Boolean
        get() = prefs.getBoolean(KEY_SPACE_TEXT_ENABLED, true)
        set(value) = prefs.edit { putBoolean(KEY_SPACE_TEXT_ENABLED, value) }

    var spaceText: String
        get() = prefs.getString(KEY_SPACE_TEXT, DEFAULT_SPACE_TEXT) ?: DEFAULT_SPACE_TEXT
        set(value) = prefs.edit { putString(KEY_SPACE_TEXT, value) }

    var isVibrateEnabled: Boolean
        get() = prefs.getBoolean(KEY_VIBRATE, true)
        set(value) = prefs.edit { putBoolean(KEY_VIBRATE, value) }

    var isPopupEnabled: Boolean
        get() = prefs.getBoolean(KEY_POPUP, true)
        set(value) = prefs.edit { putBoolean(KEY_POPUP, value) }

    // --- Appearance & Background ---
    var backgroundMode: String
        get() = prefs.getString(KEY_BG_MODE, BG_DEFAULT) ?: BG_DEFAULT
        set(value) = prefs.edit { putString(KEY_BG_MODE, value) }

    fun getBackgroundImageFile(): File {
        return File(appContext.filesDir, "keyboard_bg.jpg")
    }

    // 0 = Default (mengikuti tema terang/gelap sistem)
    var customFontColor: Int
        get() = prefs.getInt(KEY_FONT_COLOR, 0)
        set(value) = prefs.edit { putInt(KEY_FONT_COLOR, value) }

    // 0 = Default (mengikuti tema sistem)
    var customBgColor1: Int
        get() = prefs.getInt(KEY_BG_COLOR_1, 0)
        set(value) = prefs.edit { putInt(KEY_BG_COLOR_1, value) }

    var customBgColor2: Int
        get() = prefs.getInt(KEY_BG_COLOR_2, 0)
        set(value) = prefs.edit { putInt(KEY_BG_COLOR_2, value) }

    var isBgGradientEnabled: Boolean
        get() = prefs.getBoolean(KEY_BG_GRADIENT, false)
        set(value) = prefs.edit { putBoolean(KEY_BG_GRADIENT, value) }

    var topCornerRadius: Int
        get() = prefs.getInt(KEY_TOP_CORNER_RADIUS, 0).coerceIn(0, 36)
        set(value) = prefs.edit { putInt(KEY_TOP_CORNER_RADIUS, value.coerceIn(0, 36)) }

    // --- Key Borders (Disable / Kieboard Border / Enjoy Border + Opacity) ---
    var keyBorderMode: String
        get() {
            val saved = prefs.getString(KEY_BORDER_MODE, null)
            if (saved != null) return saved
            // Migrasi otomatis dari pref boolean versi lama jika ada
            return if (prefs.getBoolean(LEGACY_KEY_BORDERS, false)) {
                BORDER_KIEBOARD
            } else {
                BORDER_DISABLE
            }
        }
        set(value) = prefs.edit { putString(KEY_BORDER_MODE, value) }

    var keyBorderRadius: Int
        get() = prefs.getInt(KEY_BORDER_RADIUS, 8).coerceIn(0, 24)
        set(value) = prefs.edit { putInt(KEY_BORDER_RADIUS, value.coerceIn(0, 24)) }

    // Opasitas isi dalam keycap khusus mode Enjoy Border (0.0f - 1.0f, default 0.75f)
    var enjoyKeyOpacity: Float
        get() = prefs.getFloat(KEY_ENJOY_KEY_OPACITY, 0.75f).coerceIn(0f, 1f)
        set(value) = prefs.edit { putFloat(KEY_ENJOY_KEY_OPACITY, value.coerceIn(0f, 1f)) }

    // --- Bridge ke konfigurasi global EnjoyTheme ("settings") ---
    fun getEnjoyBorderStyle(): String {
        val homeStyle = enjoyPrefs.getString("home_style", "next_manager") ?: "next_manager"
        if (homeStyle != "next_manager") return "disable"
        return enjoyPrefs.getString("border_style", "default") ?: "default"
    }

    fun isEnjoyAmoledEnabled(): Boolean {
        return enjoyPrefs.getBoolean("enable_amoled", false)
    }

    fun getEnjoyThemeMode(): String {
        return enjoyPrefs.getString("theme_mode", "system") ?: "system"
    }

    companion object {
        private const val PREF_NAME = "thre_keyboard_prefs"
        private const val ENJOY_PREF_NAME = "settings"

        const val KEY_NUMBER_ROW = "number_row"
        const val KEY_OVERRIDE_NUM_ROW = "override_num_row"
        const val KEY_CUSTOM_NUM_ITEMS = "custom_num_items"
        const val KEY_EXTRA_KEYS_ROW = "extra_keys_row"
        const val KEY_SHOW_HINTS = "show_hints"
        const val KEY_HEIGHT_SCALE = "height_scale"

        const val KEY_SPACE_TRACKPAD = "space_trackpad"
        const val KEY_SPACE_TEXT_ENABLED = "space_text_enabled"
        const val KEY_SPACE_TEXT = "space_text"
        const val KEY_VIBRATE = "vibrate_keypress"
        const val KEY_POPUP = "popup_keypress"

        const val KEY_BG_MODE = "bg_mode"
        const val KEY_FONT_COLOR = "font_color"
        const val KEY_BG_COLOR_1 = "bg_color_1"
        const val KEY_BG_COLOR_2 = "bg_color_2"
        const val KEY_BG_GRADIENT = "bg_gradient"
        const val KEY_TOP_CORNER_RADIUS = "top_corner_radius"

        const val KEY_BORDER_MODE = "key_border_mode"
        private const val LEGACY_KEY_BORDERS = "key_borders"
        const val KEY_BORDER_RADIUS = "key_border_radius"
        const val KEY_ENJOY_KEY_OPACITY = "enjoy_key_opacity"

        const val BG_DEFAULT = "default"
        const val BG_WALLPAPER = "wallpaper"
        const val BG_CUSTOM = "custom"

        const val BORDER_NONE = "none"
        const val BORDER_DISABLE = "disable"
        const val BORDER_KIEBOARD = "kieboard"
        const val BORDER_ENJOY = "enjoy"

        const val DEFAULT_CUSTOM_NUM_ITEMS = "(, ), {, }, [, ], ;, =, /, \\"
        const val DEFAULT_SPACE_TEXT = "linex Project"
    }
}
