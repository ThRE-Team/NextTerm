/*
 * Kieboard - Lightweight AOSP-style Keyboard for ThRE Ecosystem
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.kieboard

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.UserManager
import androidx.core.content.edit
import java.io.File

class KieboardPrefs(context: Context) {

    private val appContext: Context = context.applicationContext
    private val deviceContext: Context = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        appContext.createDeviceProtectedStorageContext()
    } else {
        appContext
    }

    private val prefs: SharedPreferences
    private val enjoyCachePrefs: SharedPreferences

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isUserUnlocked()) {
            // Pindahkan preferensi khusus Kieboard dari CE ke DE (sekali saja)
            deviceContext.moveSharedPreferencesFrom(appContext, PREF_NAME)
            migrateBackgroundFileIfNeeded()
        }

        prefs = deviceContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        enjoyCachePrefs = deviceContext.getSharedPreferences(ENJOY_DE_CACHE_NAME, Context.MODE_PRIVATE)

        // Sinkronkan pembacaan EnjoyTheme ("settings") ke DE cache saat perangkat sudah unlocked
        syncEnjoySettingsToDeCache()
    }

    private fun isUserUnlocked(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return true
        val um = appContext.getSystemService(UserManager::class.java)
        return um?.isUserUnlocked ?: true
    }

    private fun migrateBackgroundFileIfNeeded() {
        runCatching {
            val legacyFile = File(appContext.filesDir, BG_FILE_NAME)
            val deFile = File(deviceContext.filesDir, BG_FILE_NAME)
            if (legacyFile.exists()) {
                if (!deFile.exists() || legacyFile.lastModified() > deFile.lastModified()) {
                    legacyFile.copyTo(deFile, overwrite = true)
                }
                legacyFile.delete()
            }
        }
    }

    private fun getActiveEnjoyPrefs(): SharedPreferences {
        if (isUserUnlocked()) {
            syncEnjoySettingsToDeCache()
            return appContext.getSharedPreferences(ENJOY_PREF_NAME, Context.MODE_PRIVATE)
        }
        return enjoyCachePrefs
    }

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

    var bottomOffsetDp: Int
        get() = prefs.getInt(KEY_BOTTOM_OFFSET_DP, 0).coerceIn(0, 48)
        set(value) = prefs.edit { putInt(KEY_BOTTOM_OFFSET_DP, value.coerceIn(0, 48)) }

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

    var backgroundMode: String
        get() = prefs.getString(KEY_BG_MODE, BG_DEFAULT) ?: BG_DEFAULT
        set(value) = prefs.edit { putString(KEY_BG_MODE, value) }

    fun getBackgroundImageFile(): File {
        return File(deviceContext.filesDir, BG_FILE_NAME)
    }

    var customFontColor: Int
        get() = prefs.getInt(KEY_FONT_COLOR, 0)
        set(value) = prefs.edit { putInt(KEY_FONT_COLOR, value) }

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

    var keyBorderMode: String
        get() {
            val saved = prefs.getString(KEY_BORDER_MODE, null)
            if (saved != null) return saved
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

    var enjoyKeyOpacity: Float
        get() = prefs.getFloat(KEY_ENJOY_KEY_OPACITY, 0.75f).coerceIn(0f, 1f)
        set(value) = prefs.edit { putFloat(KEY_ENJOY_KEY_OPACITY, value.coerceIn(0f, 1f)) }

    fun getEnjoyBorderStyle(): String {
        val sp = getActiveEnjoyPrefs()
        val homeStyle = sp.getString("home_style", "next_manager") ?: "next_manager"
        if (homeStyle != "next_manager") return "disable"
        return sp.getString("border_style", "default") ?: "default"
    }

    fun getEnjoyWallpaperOpacity(): Float {
        return getActiveEnjoyPrefs().getFloat("wallpaper_opacity", 0.60f).coerceIn(0f, 1f)
    }

    fun isEnjoyAmoledEnabled(): Boolean {
        return getActiveEnjoyPrefs().getBoolean("enable_amoled", false)
    }

    fun getEnjoyThemeMode(): String {
        return getActiveEnjoyPrefs().getString("theme_mode", "system") ?: "system"
    }

    companion object {
        private const val PREF_NAME = "thre_keyboard_prefs"
        private const val ENJOY_PREF_NAME = "settings"
        private const val ENJOY_DE_CACHE_NAME = "thre_enjoy_de_cache"
        private const val BG_FILE_NAME = "keyboard_bg.jpg"

        const val KEY_NUMBER_ROW = "number_row"
        const val KEY_OVERRIDE_NUM_ROW = "override_num_row"
        const val KEY_CUSTOM_NUM_ITEMS = "custom_num_items"
        const val KEY_EXTRA_KEYS_ROW = "extra_keys_row"
        const val KEY_SHOW_HINTS = "show_hints"
        const val KEY_HEIGHT_SCALE = "height_scale"
        const val KEY_BOTTOM_OFFSET_DP = "bottom_offset_dp"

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
        const val BG_FE = "fe"

        const val BORDER_NONE = "none"
        const val BORDER_DISABLE = "disable"
        const val BORDER_KIEBOARD = "kieboard"
        const val BORDER_ENJOY = "enjoy"

        const val DEFAULT_CUSTOM_NUM_ITEMS = "(, ), {, }, [, ], ;, =, /, \\"
        const val DEFAULT_SPACE_TEXT = "linex Project"
    }
    
    data class EnjoyBorderConfig(
        val style: String,
        val widthDp: Float,
        val colorSolid: Int,
        val isGradient: Boolean,
        val gradTop: Boolean,
        val gradBottom: Boolean,
        val gradLeft: Boolean,
        val gradRight: Boolean,
        val colorTop: Int,
        val colorBottom: Int,
        val colorLeft: Int,
        val colorRight: Int,
        val hasCustomBg: Boolean
    )

    private fun syncEnjoySettingsToDeCache() {
        if (!isUserUnlocked()) return
        runCatching {
            val ceEnjoy = appContext.getSharedPreferences(ENJOY_PREF_NAME, Context.MODE_PRIVATE)
            enjoyCachePrefs.edit {
                putString("home_style", ceEnjoy.getString("home_style", "next_manager"))
                putString("background_mode", ceEnjoy.getString("background_mode", "default"))
                putString("border_style", ceEnjoy.getString("border_style", "default"))
                putFloat("border_width", ceEnjoy.getFloat("border_width", 1.0f).coerceIn(0.5f, 3.0f))
                putInt("border_color_solid", ceEnjoy.getInt("border_color_solid", 0))
                putBoolean("border_gradient", ceEnjoy.getBoolean("border_gradient", false))
                putBoolean("border_grad_top", ceEnjoy.getBoolean("border_grad_top", true))
                putBoolean("border_grad_bottom", ceEnjoy.getBoolean("border_grad_bottom", true))
                putBoolean("border_grad_left", ceEnjoy.getBoolean("border_grad_left", false))
                putBoolean("border_grad_right", ceEnjoy.getBoolean("border_grad_right", false))
                putInt("border_color_top", ceEnjoy.getInt("border_color_top", 0))
                putInt("border_color_bottom", ceEnjoy.getInt("border_color_bottom", 0))
                putInt("border_color_left", ceEnjoy.getInt("border_color_left", 0))
                putInt("border_color_right", ceEnjoy.getInt("border_color_right", 0))
                putFloat("wallpaper_opacity", ceEnjoy.getFloat("wallpaper_opacity", 0.60f))
                putBoolean("enable_amoled", ceEnjoy.getBoolean("enable_amoled", false))
                putString("theme_mode", ceEnjoy.getString("theme_mode", "system"))
            }
        }
    }

    fun getEnjoyBorderConfig(): EnjoyBorderConfig {
        val sp = getActiveEnjoyPrefs()
        val homeStyle = sp.getString("home_style", "next_manager") ?: "next_manager"
        val style = if (homeStyle != "next_manager") {
            "disable"
        } else {
            sp.getString("border_style", "default") ?: "default"
        }
        val bgMode = sp.getString("background_mode", "default") ?: "default"

        return EnjoyBorderConfig(
            style = style,
            widthDp = sp.getFloat("border_width", 1.0f).coerceIn(0.5f, 3.0f),
            colorSolid = sp.getInt("border_color_solid", 0),
            isGradient = sp.getBoolean("border_gradient", false),
            gradTop = sp.getBoolean("border_grad_top", true),
            gradBottom = sp.getBoolean("border_grad_bottom", true),
            gradLeft = sp.getBoolean("border_grad_left", false),
            gradRight = sp.getBoolean("border_grad_right", false),
            colorTop = sp.getInt("border_color_top", 0),
            colorBottom = sp.getInt("border_color_bottom", 0),
            colorLeft = sp.getInt("border_color_left", 0),
            colorRight = sp.getInt("border_color_right", 0),
            hasCustomBg = homeStyle == "next_manager" && bgMode != "default"
        )
    }
}
