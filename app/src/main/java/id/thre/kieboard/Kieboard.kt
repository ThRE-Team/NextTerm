/*
 * Kieboard - Keyboard Settings Activity for ThRE Ecosystem
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.kieboard

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import kotlin.math.max
import kotlin.math.min

class Kieboard : Activity() {

    private lateinit var prefs: KieboardPrefs
    private lateinit var tvBgSummary: TextView
    private lateinit var tvFontColorSummary: TextView
    private lateinit var viewFontColorSwatch: View
    private lateinit var tvBgColorSummary: TextView
    private lateinit var viewBgColorSwatch: View

    private var colorBg: Int = 0
    private var colorCard: Int = 0
    private var colorPill: Int = 0
    private var colorAccent: Int = 0
    private var colorAccentText: Int = 0
    private var colorText: Int = 0
    private var colorSubText: Int = 0
    private var isDarkTheme: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = KieboardPrefs(this)
        initColors()

        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        @Suppress("DEPRECATION")
        window.statusBarColor = colorBg
        @Suppress("DEPRECATION")
        window.navigationBarColor = colorBg

        val basePadH = dp(16)
        val basePadTop = dp(22)
        val basePadBottom = dp(28)

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(basePadH, basePadTop, basePadH, basePadBottom)
        }

        val scrollView = ScrollView(this).apply {
            setBackgroundColor(colorBg)
            clipToPadding = false
            setOnApplyWindowInsetsListener { _, insets ->
                val sysBars = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    insets.getInsets(WindowInsets.Type.systemBars())
                } else {
                    @Suppress("DEPRECATION")
                    android.graphics.Insets.of(
                        insets.systemWindowInsetLeft,
                        insets.systemWindowInsetTop,
                        insets.systemWindowInsetRight,
                        insets.systemWindowInsetBottom
                    )
                }
                container.setPadding(
                    basePadH + sysBars.left,
                    basePadTop + sysBars.top,
                    basePadH + sysBars.right,
                    basePadBottom + sysBars.bottom
                )
                insets
            }
        }
        scrollView.addView(container)

        // Header with Logo
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = dp(4)
            }
        }

        val logoView = ImageView(this).apply {
            setImageResource(resolveLogoResId())
            contentDescription = "Kieboard Logo"
            layoutParams = LinearLayout.LayoutParams(dp(32), dp(32)).apply {
                rightMargin = dp(12)
            }
        }
        headerRow.addView(logoView)

        val header = TextView(this).apply {
            text = "Kieboard Settings"
            setTextColor(colorText)
            textSize = 22f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        headerRow.addView(header)
        container.addView(headerRow)

        // Quick Setup Capsule Buttons
        val setupRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(16)
                bottomMargin = dp(16)
            }
        }

        val btnEnable = Button(this).apply {
            text = "Enable Keyboard"
            styleCapsuleButton(this, colorAccent, colorAccentText)
            layoutParams = LinearLayout.LayoutParams(0, dp(46), 1f).apply {
                rightMargin = dp(6)
            }
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            }
        }
        setupRow.addView(btnEnable)

        val btnSelect = Button(this).apply {
            text = "Select Input"
            styleCapsuleButton(this, colorCard, colorText)
            layoutParams = LinearLayout.LayoutParams(0, dp(46), 1f).apply {
                leftMargin = dp(6)
            }
            setOnClickListener {
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showInputMethodPicker()
            }
        }
        setupRow.addView(btnSelect)
        container.addView(setupRow)

        // --- CARD 1: TAMPILAN & TEMA ---
        val cardAppearance = createCard(container)
        addBackgroundItem(cardAppearance)
        addBgColorItem(cardAppearance)
        addFontColorItem(cardAppearance)
        addTopCornerItem(cardAppearance)
        addKeyBorderModeItem(cardAppearance)
        addKeyBorderRadiusItem(cardAppearance)

        // --- CARD 2: TATA LETAK & BARIS TOMBOL ---
        val cardLayout = createCard(container)
        addHeightScaleItem(cardLayout)
        addSwitchItem(
            cardLayout,
            "Number row",
            "Always show number row for layouts with 4 key rows",
            prefs.isNumberRowEnabled
        ) { _, isChecked ->
            prefs.isNumberRowEnabled = isChecked
        }
        addOverrideNumberRowItem(cardLayout)
        addSwitchItem(
            cardLayout,
            "Extra keys row",
            "Show PC & terminal toolbar (Esc, Ctrl, Alt, Shift, Arrows)",
            prefs.isExtraKeysEnabled
        ) { _, isChecked ->
            prefs.isExtraKeysEnabled = isChecked
        }
        addSwitchItem(
            cardLayout,
            "Show long-press key hints",
            "Shows long-press hints for supported keys",
            prefs.isShowHintsEnabled
        ) { _, isChecked ->
            prefs.isShowHintsEnabled = isChecked
        }

        // --- CARD 3: SPASI & RESPONS KETIK ---
        val cardBehavior = createCard(container)
        addSwitchItem(
            cardBehavior,
            "Space bar trackpad",
            "Swipe on the spacebar to move the cursor",
            prefs.isSpaceTrackpadEnabled
        ) { _, isChecked ->
            prefs.isSpaceTrackpadEnabled = isChecked
        }
        addSpaceTextItem(cardBehavior)
        addSwitchItem(
            cardBehavior,
            "Vibrate on keypress",
            "Haptic feedback when pressing keys",
            prefs.isVibrateEnabled
        ) { _, isChecked ->
            prefs.isVibrateEnabled = isChecked
        }
        addSwitchItem(
            cardBehavior,
            "Popup on keypress",
            "Show enlarged key preview when pressing a key",
            prefs.isPopupEnabled
        ) { _, isChecked ->
            prefs.isPopupEnabled = isChecked
        }

        // --- CARD 4: INFO APLIKASI ---
        val cardAbout = createCard(container)
        addAboutItem(cardAbout)

        setContentView(scrollView)
    }

    override fun onResume() {
        super.onResume()
        val prevBg = colorBg
        val prevCard = colorCard
        initColors()
        if (colorBg != prevBg || colorCard != prevCard) {
            recreate()
        }
    }

    private fun resolveLogoResId(): Int {
        val id = resources.getIdentifier("ic_kieboard_logo", "drawable", packageName)
        return if (id != 0) id else android.R.drawable.sym_def_app_icon
    }

    private fun resolveDialogTheme(): Int {
        return if (isDarkTheme) {
            android.R.style.Theme_DeviceDefault_Dialog_Alert
        } else {
            android.R.style.Theme_DeviceDefault_Light_Dialog_Alert
        }
    }

    private fun createCard(parent: LinearLayout): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(6), dp(18), dp(6))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(18).toFloat()
                setColor(colorCard)
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(14)
            }
        }
        parent.addView(card)
        return card
    }

    private fun applyRowRipple(row: View) {
        val rippleColor = Color.argb(28, Color.red(colorText), Color.green(colorText), Color.blue(colorText))
        val mask = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(Color.WHITE)
        }
        row.background = RippleDrawable(ColorStateList.valueOf(rippleColor), null, mask)
    }

    private fun styleCapsuleButton(btn: Button, bgColor: Int, textColor: Int) {
        btn.isAllCaps = false
        btn.setTextColor(textColor)
        btn.textSize = 14f
        btn.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        btn.gravity = Gravity.CENTER
        btn.setPadding(dp(16), 0, dp(16), 0)
        btn.stateListAnimator = null

        val shape = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(100).toFloat()
            setColor(bgColor)
        }
        val rippleColor = Color.argb(45, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
        btn.background = RippleDrawable(ColorStateList.valueOf(rippleColor), shape, null)
    }

    private fun addFontColorItem(parent: LinearLayout) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(13), 0, dp(13))
            applyRowRipple(this)
        }

        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val tvTitle = TextView(this).apply {
            text = "Font color"
            setTextColor(colorText)
            textSize = 16.5f
        }
        textCol.addView(tvTitle)

        tvFontColorSummary = TextView(this).apply {
            setTextColor(colorSubText)
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        }
        textCol.addView(tvFontColorSummary)

        viewFontColorSwatch = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(26), dp(26)).apply {
                leftMargin = dp(12)
            }
        }

        updateFontColorSummary()

        row.addView(textCol)
        row.addView(viewFontColorSwatch)
        row.setOnClickListener { showFontColorDialog() }
        parent.addView(row)
    }

    private fun updateFontColorSummary() {
        val customColor = prefs.customFontColor
        val displayColor = if (customColor != 0) customColor else colorText

        tvFontColorSummary.text = if (customColor == 0) {
            "Default (Follow system theme)"
        } else {
            formatHexColor(customColor)
        }

        viewFontColorSwatch.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(displayColor)
            setStroke(dp(1), colorSubText)
        }
    }

    private fun formatHexColor(color: Int): String {
        return if (Color.alpha(color) == 255) {
            String.format("#%06X", 0xFFFFFF and color)
        } else {
            String.format("#%08X", color)
        }
    }

    private fun showFontColorDialog() {
        val current = prefs.customFontColor
        val startColor = if (current != 0) current else colorText

        val hsv = FloatArray(3)
        Color.colorToHSV(startColor, hsv)
        var selectedColor = startColor
        var isUpdatingFromCode = false

        val dialogScroll = ScrollView(this)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(14), dp(20), dp(8))
        }
        dialogScroll.addView(box)

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val previewBg = GradientDrawable().apply {
            cornerRadius = dp(10).toFloat()
            setColor(selectedColor)
            setStroke(dp(1), Color.GRAY)
        }
        val previewBox = View(this).apply {
            background = previewBg
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply {
                rightMargin = dp(12)
            }
        }
        topRow.addView(previewBox)

        val etHex = EditText(this).apply {
            isSingleLine = true
            hint = "#RRGGBB"
            setTextColor(colorText)
            setHintTextColor(colorSubText)
            setText(formatHexColor(selectedColor))
            filters = arrayOf(InputFilter.LengthFilter(9))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        topRow.addView(etHex)
        box.addView(topRow)

        val presetRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14) }
        }

        val presets = intArrayOf(
            Color.WHITE,
            Color.parseColor("#1C2024"),
            Color.parseColor("#4FC3F7"),
            Color.parseColor("#8AB4F8"),
            Color.parseColor("#69F0AE"),
            Color.parseColor("#FFD54F"),
            Color.parseColor("#FF8A65")
        )

        val sbHue = SeekBar(this).apply { max = 360; progress = hsv[0].toInt() }
        val sbSat = SeekBar(this).apply { max = 100; progress = (hsv[1] * 100f).toInt() }
        val sbVal = SeekBar(this).apply { max = 100; progress = (hsv[2] * 100f).toInt() }

        for (pColor in presets) {
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(pColor)
                    setStroke(dp(1), Color.GRAY)
                }
                layoutParams = LinearLayout.LayoutParams(dp(28), dp(28)).apply {
                    setMargins(dp(4), 0, dp(4), 0)
                }
                setOnClickListener {
                    selectedColor = pColor
                    Color.colorToHSV(pColor, hsv)
                    isUpdatingFromCode = true
                    sbHue.progress = hsv[0].toInt()
                    sbSat.progress = (hsv[1] * 100f).toInt()
                    sbVal.progress = (hsv[2] * 100f).toInt()
                    previewBg.setColor(pColor)
                    etHex.setText(formatHexColor(pColor))
                    isUpdatingFromCode = false
                }
            }
            presetRow.addView(dot)
        }
        box.addView(presetRow)

        addSliderRow(box, "Hue", sbHue)
        addSliderRow(box, "Saturation", sbSat)
        addSliderRow(box, "Brightness", sbVal)

        val hsvListener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (isUpdatingFromCode) return
                hsv[0] = sbHue.progress.toFloat()
                hsv[1] = sbSat.progress / 100f
                hsv[2] = sbVal.progress / 100f
                selectedColor = Color.HSVToColor(hsv)
                previewBg.setColor(selectedColor)
                isUpdatingFromCode = true
                etHex.setText(formatHexColor(selectedColor))
                isUpdatingFromCode = false
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }
        sbHue.setOnSeekBarChangeListener(hsvListener)
        sbSat.setOnSeekBarChangeListener(hsvListener)
        sbVal.setOnSeekBarChangeListener(hsvListener)

        etHex.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (isUpdatingFromCode) return
                var raw = s?.toString()?.trim().orEmpty()
                if (!raw.startsWith("#")) raw = "#$raw"
                if (raw.length == 7 || raw.length == 9) {
                    try {
                        val parsed = Color.parseColor(raw)
                        selectedColor = parsed
                        previewBg.setColor(parsed)
                        Color.colorToHSV(parsed, hsv)
                        isUpdatingFromCode = true
                        sbHue.progress = hsv[0].toInt()
                        sbSat.progress = (hsv[1] * 100f).toInt()
                        sbVal.progress = (hsv[2] * 100f).toInt()
                        isUpdatingFromCode = false
                    } catch (_: IllegalArgumentException) {
                    }
                }
            }
        })

        AlertDialog.Builder(this, resolveDialogTheme())
            .setTitle("Font color")
            .setView(dialogScroll)
            .setNeutralButton("Default") { _, _ ->
                prefs.customFontColor = 0
                updateFontColorSummary()
            }
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Apply") { _, _ ->
                prefs.customFontColor = selectedColor
                updateFontColorSummary()
            }
            .show()
    }

    private fun addSliderRow(parent: LinearLayout, label: String, seekBar: SeekBar) {
        val tv = TextView(this).apply {
            text = label
            setTextColor(colorSubText)
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }
        parent.addView(tv)
        parent.addView(seekBar)
    }

    private fun addBackgroundItem(parent: LinearLayout) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(13), 0, dp(13))
            applyRowRipple(this)
        }

        val tvTitle = TextView(this).apply {
            text = "Background"
            setTextColor(colorText)
            textSize = 16.5f
        }
        row.addView(tvTitle)

        tvBgSummary = TextView(this).apply {
            text = getBackgroundLabel(prefs.backgroundMode)
            setTextColor(colorSubText)
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        }
        row.addView(tvBgSummary)

        row.setOnClickListener { showBackgroundDialog() }
        parent.addView(row)
    }

    private fun getBackgroundLabel(mode: String): String = when (mode) {
        KieboardPrefs.BG_WALLPAPER -> "Wallpaper"
        KieboardPrefs.BG_CUSTOM -> "Custom"
        else -> "Default"
    }

    private fun showBackgroundDialog() {
        val items = arrayOf("Default", "Wallpaper", "Custom")
        val checkedItem = when (prefs.backgroundMode) {
            KieboardPrefs.BG_WALLPAPER -> 1
            KieboardPrefs.BG_CUSTOM -> 2
            else -> 0
        }

        AlertDialog.Builder(this, resolveDialogTheme())
            .setTitle("Background")
            .setSingleChoiceItems(items, checkedItem) { dialog, which ->
                dialog.dismiss()
                when (which) {
                    0 -> {
                        prefs.backgroundMode = KieboardPrefs.BG_DEFAULT
                        val bgFile = prefs.getBackgroundImageFile()
                        if (bgFile.exists()) bgFile.delete()
                        tvBgSummary.text = "Default"
                    }
                    1 -> startWallpaperCropWithPermission()
                    2 -> openGalleryPicker()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun startWallpaperCropWithPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.READ_MEDIA_IMAGES), REQ_PERM_WALLPAPER)
                return
            }
        } else {
            if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), REQ_PERM_WALLPAPER)
                return
            }
        }
        launchWallpaperCrop()
    }

    private fun launchWallpaperCrop() {
        val intent = Intent(this, ImageCropActivity::class.java).apply {
            putExtra(ImageCropActivity.EXTRA_SOURCE_TYPE, KieboardPrefs.BG_WALLPAPER)
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, REQ_CROP_IMAGE)
    }

    private fun openGalleryPicker() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
        }
        @Suppress("DEPRECATION")
        startActivityForResult(Intent.createChooser(intent, "Select Image"), REQ_PICK_IMAGE)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_PERM_WALLPAPER) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                launchWallpaperCrop()
            } else {
                Toast.makeText(this, "Storage permission needed to read wallpaper", Toast.LENGTH_SHORT).show()
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return

        if (requestCode == REQ_PICK_IMAGE && data?.data != null) {
            val uri = data.data ?: return
            val cropIntent = Intent(this, ImageCropActivity::class.java).apply {
                putExtra(ImageCropActivity.EXTRA_SOURCE_TYPE, KieboardPrefs.BG_CUSTOM)
                putExtra(ImageCropActivity.EXTRA_IMAGE_URI, uri.toString())
            }
            @Suppress("DEPRECATION")
            startActivityForResult(cropIntent, REQ_CROP_IMAGE)
        } else if (requestCode == REQ_CROP_IMAGE) {
            tvBgSummary.text = getBackgroundLabel(prefs.backgroundMode)
        }
    }

    private fun addKeyBorderModeItem(parent: LinearLayout) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(13), 0, dp(13))
            applyRowRipple(this)
        }

        val tvTitle = TextView(this).apply {
            text = "Key borders"
            setTextColor(colorText)
            textSize = 16.5f
        }
        row.addView(tvTitle)

        val tvSummary = TextView(this).apply {
            text = getKeyBorderModeLabel(prefs.keyBorderMode)
            setTextColor(colorSubText)
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        }
        row.addView(tvSummary)

        row.setOnClickListener { showKeyBorderModeDialog(tvSummary) }
        parent.addView(row)
    }

    private fun getKeyBorderModeLabel(mode: String): String = when (mode) {
        KieboardPrefs.BORDER_ENJOY -> "EnjoyTheme (Card & Stroke)"
        KieboardPrefs.BORDER_KIEBOARD -> "Kieboard (Classic Keycaps)"
        else -> "Off (Borderless)"
    }

    private fun showKeyBorderModeDialog(targetSummary: TextView) {
        val items = arrayOf(
            "Off (Borderless)",
            "Kieboard (Classic Keycaps)",
            "EnjoyTheme (Card & Stroke)"
        )
        val checkedItem = when (prefs.keyBorderMode) {
            KieboardPrefs.BORDER_KIEBOARD -> 1
            KieboardPrefs.BORDER_ENJOY -> 2
            else -> 0
        }

        AlertDialog.Builder(this, resolveDialogTheme())
            .setTitle("Key borders")
            .setSingleChoiceItems(items, checkedItem) { dialog, which ->
                dialog.dismiss()
                val newMode = when (which) {
                    1 -> KieboardPrefs.BORDER_KIEBOARD
                    2 -> KieboardPrefs.BORDER_ENJOY
                    else -> KieboardPrefs.BORDER_NONE
                }
                prefs.keyBorderMode = newMode
                targetSummary.text = getKeyBorderModeLabel(newMode)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addSwitchItem(
        parent: LinearLayout,
        title: String,
        summary: String?,
        checked: Boolean,
        listener: CompoundButton.OnCheckedChangeListener
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(13), 0, dp(13))
            applyRowRipple(this)
        }

        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = dp(12)
            }
        }

        val tvTitle = TextView(this).apply {
            text = title
            setTextColor(colorText)
            textSize = 16.5f
        }
        textCol.addView(tvTitle)

        if (!summary.isNullOrEmpty()) {
            val tvSummary = TextView(this).apply {
                text = summary
                setTextColor(colorSubText)
                textSize = 13f
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(2) }
            }
            textCol.addView(tvSummary)
        }

        val sw = Switch(this).apply {
            isChecked = checked
            setOnCheckedChangeListener(listener)
        }

        row.addView(textCol)
        row.addView(sw)
        row.setOnClickListener { sw.isChecked = !sw.isChecked }
        parent.addView(row)
    }

    private fun addHeightScaleItem(parent: LinearLayout) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(13), 0, dp(13))
            applyRowRipple(this)
        }

        val tvTitle = TextView(this).apply {
            text = "Keyboard height scale"
            setTextColor(colorText)
            textSize = 16.5f
        }
        row.addView(tvTitle)

        val tvValue = TextView(this).apply {
            text = "${prefs.heightScale}%"
            setTextColor(colorSubText)
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        }
        row.addView(tvValue)

        row.setOnClickListener { showHeightDialog(tvValue) }
        parent.addView(row)
    }

    private fun showHeightDialog(targetSummary: TextView) {
        val dialogBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(16), dp(24), dp(8))
        }

        val initialScale = prefs.heightScale
        val tvPreview = TextView(this).apply {
            text = "$initialScale%"
            setTextColor(colorText)
            textSize = 18f
            gravity = Gravity.CENTER
        }
        dialogBox.addView(tvPreview)

        val seekBar = SeekBar(this).apply {
            max = 12 // 70..130
            progress = ((initialScale - 70) / 5).coerceIn(0, 12)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, prog: Int, fromUser: Boolean) {
                    tvPreview.text = "${70 + (prog * 5)}%"
                }

                override fun onStartTrackingTouch(bar: SeekBar?) {}
                override fun onStopTrackingTouch(bar: SeekBar?) {}
            })
        }
        dialogBox.addView(seekBar)

        AlertDialog.Builder(this, resolveDialogTheme())
            .setTitle("Keyboard height scale")
            .setView(dialogBox)
            .setNeutralButton("Reset (100%)") { _, _ ->
                prefs.heightScale = 100
                targetSummary.text = "100%"
            }
            .setNegativeButton("Cancel", null)
            .setPositiveButton("OK") { _, _ ->
                val value = 70 + (seekBar.progress * 5)
                prefs.heightScale = value
                targetSummary.text = "$value%"
            }
            .show()
    }

    private fun initColors() {
        val isDark = when (prefs.getEnjoyThemeMode()) {
            "dark" -> true
            "light" -> false
            else -> {
                val nightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                nightMode == Configuration.UI_MODE_NIGHT_YES
            }
        }
        isDarkTheme = isDark
        val isAmoled = isDark && prefs.isEnjoyAmoledEnabled()

        if (isDark) {
            colorBg = if (isAmoled) Color.BLACK else getSystemColor("system_neutral1_900", Color.parseColor("#13181B"))
            colorCard = if (isAmoled) Color.parseColor("#0D0F12") else getSystemColor("system_neutral1_800", Color.parseColor("#20272B"))
            colorPill = getSystemColor("system_neutral2_800", Color.parseColor("#2E383D"))
            colorAccent = getSystemColor("system_accent1_200", Color.parseColor("#8AB4F8"))
            colorAccentText = getSystemColor("system_neutral1_900", Color.parseColor("#111619"))
            colorText = getSystemColor("system_neutral1_50", Color.parseColor("#ECEFF1"))
            colorSubText = getSystemColor("system_neutral2_300", Color.parseColor("#90A4AE"))
        } else {
            colorBg = getSystemColor("system_neutral1_100", Color.parseColor("#E9EEF2"))
            colorCard = getSystemColor("system_neutral1_10", Color.WHITE)
            colorPill = getSystemColor("system_neutral2_200", Color.parseColor("#DCE2E8"))
            colorAccent = getSystemColor("system_accent1_600", Color.parseColor("#1A73E8"))
            colorAccentText = getSystemColor("system_neutral1_10", Color.WHITE)
            colorText = getSystemColor("system_neutral1_900", Color.parseColor("#1C2024"))
            colorSubText = getSystemColor("system_neutral2_600", Color.parseColor("#5F6368"))
        }
    }

    private fun getSystemColor(resName: String, fallbackColor: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val id = resources.getIdentifier(resName, "color", "android")
            if (id != 0) {
                return resources.getColor(id, theme)
            }
        }
        return fallbackColor
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun addTopCornerItem(parent: LinearLayout) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(13), 0, dp(13))
            applyRowRipple(this)
        }

        val tvTitle = TextView(this).apply {
            text = "Top corner radius"
            setTextColor(colorText)
            textSize = 16.5f
        }
        row.addView(tvTitle)

        val cur = prefs.topCornerRadius
        val tvValue = TextView(this).apply {
            text = if (cur == 0) "Default (0dp)" else "${cur}dp"
            setTextColor(colorSubText)
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        }
        row.addView(tvValue)

        row.setOnClickListener { showTopCornerDialog(tvValue) }
        parent.addView(row)
    }

    private fun showTopCornerDialog(targetSummary: TextView) {
        val dialogBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(16), dp(24), dp(8))
        }

        val initialVal = prefs.topCornerRadius
        val tvPreview = TextView(this).apply {
            text = if (initialVal == 0) "Default (0dp)" else "${initialVal}dp"
            setTextColor(colorText)
            textSize = 18f
            gravity = Gravity.CENTER
        }
        dialogBox.addView(tvPreview)

        val seekBar = SeekBar(this).apply {
            max = 36
            progress = max(0, min(36, initialVal))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, prog: Int, fromUser: Boolean) {
                    tvPreview.text = if (prog == 0) "Default (0dp)" else "${prog}dp"
                }

                override fun onStartTrackingTouch(bar: SeekBar?) {}
                override fun onStopTrackingTouch(bar: SeekBar?) {}
            })
        }
        dialogBox.addView(seekBar)

        AlertDialog.Builder(this, resolveDialogTheme())
            .setTitle("Top corner radius")
            .setView(dialogBox)
            .setNeutralButton("Default (0dp)") { _, _ ->
                prefs.topCornerRadius = 0
                targetSummary.text = "Default (0dp)"
            }
            .setNegativeButton("Cancel", null)
            .setPositiveButton("OK") { _, _ ->
                val value = seekBar.progress
                prefs.topCornerRadius = value
                targetSummary.text = if (value == 0) "Default (0dp)" else "${value}dp"
            }
            .show()
    }

    private fun addKeyBorderRadiusItem(parent: LinearLayout) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(13), 0, dp(13))
            applyRowRipple(this)
        }

        val tvTitle = TextView(this).apply {
            text = "Key border radius"
            setTextColor(colorText)
            textSize = 16.5f
        }
        row.addView(tvTitle)

        val cur = prefs.keyBorderRadius
        val tvValue = TextView(this).apply {
            text = if (cur == 8) "Default (8dp)" else "${cur}dp"
            setTextColor(colorSubText)
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        }
        row.addView(tvValue)

        row.setOnClickListener { showKeyBorderRadiusDialog(tvValue) }
        parent.addView(row)
    }

    private fun showKeyBorderRadiusDialog(targetSummary: TextView) {
        val dialogBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(16), dp(24), dp(8))
        }

        val initialVal = prefs.keyBorderRadius
        val tvPreview = TextView(this).apply {
            text = if (initialVal == 8) "Default (8dp)" else "${initialVal}dp"
            setTextColor(colorText)
            textSize = 18f
            gravity = Gravity.CENTER
        }
        dialogBox.addView(tvPreview)

        val seekBar = SeekBar(this).apply {
            max = 24
            progress = max(0, min(24, initialVal))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, prog: Int, fromUser: Boolean) {
                    tvPreview.text = if (prog == 8) "Default (8dp)" else "${prog}dp"
                }

                override fun onStartTrackingTouch(bar: SeekBar?) {}
                override fun onStopTrackingTouch(bar: SeekBar?) {}
            })
        }
        dialogBox.addView(seekBar)

        AlertDialog.Builder(this, resolveDialogTheme())
            .setTitle("Key border radius")
            .setView(dialogBox)
            .setNeutralButton("Default (8dp)") { _, _ ->
                prefs.keyBorderRadius = 8
                targetSummary.text = "Default (8dp)"
            }
            .setNegativeButton("Cancel", null)
            .setPositiveButton("OK") { _, _ ->
                val value = seekBar.progress
                prefs.keyBorderRadius = value
                targetSummary.text = if (value == 8) "Default (8dp)" else "${value}dp"
            }
            .show()
    }

    private fun addBgColorItem(parent: LinearLayout) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(13), 0, dp(13))
            applyRowRipple(this)
        }

        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val tvTitle = TextView(this).apply {
            text = "Background color"
            setTextColor(colorText)
            textSize = 16.5f
        }
        textCol.addView(tvTitle)

        tvBgColorSummary = TextView(this).apply {
            setTextColor(colorSubText)
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        }
        textCol.addView(tvBgColorSummary)

        viewBgColorSwatch = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(26), dp(26)).apply {
                leftMargin = dp(12)
            }
        }

        updateBgColorSummary()

        row.addView(textCol)
        row.addView(viewBgColorSwatch)
        row.setOnClickListener { showBgColorDialog() }
        parent.addView(row)
    }

    private fun updateBgColorSummary() {
        val c1 = prefs.customBgColor1
        val c2 = prefs.customBgColor2
        val isGrad = prefs.isBgGradientEnabled

        val circle = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setStroke(dp(1), colorSubText)
        }

        when {
            c1 == 0 -> {
                tvBgColorSummary.text = "Default (Follow system theme)"
                circle.setColor(colorBg)
            }
            isGrad && c2 != 0 -> {
                tvBgColorSummary.text = "${formatHexColor(c1)} \u2192 ${formatHexColor(c2)}"
                circle.orientation = GradientDrawable.Orientation.TOP_BOTTOM
                circle.colors = intArrayOf(c1, c2)
            }
            else -> {
                tvBgColorSummary.text = "${formatHexColor(c1)} (Solid)"
                circle.setColor(c1)
            }
        }
        viewBgColorSwatch.background = circle
    }

    private fun showBgColorDialog() {
        val saved1 = prefs.customBgColor1
        val saved2 = prefs.customBgColor2
        val colors = intArrayOf(
            if (saved1 != 0) saved1 else Color.parseColor("#0F2027"),
            if (saved2 != 0) saved2 else Color.parseColor("#2C5364")
        )
        var isGradient = prefs.isBgGradientEnabled
        var activeSlot = 0
        var isUpdatingFromCode = false

        val hsv = FloatArray(3)
        Color.colorToHSV(colors[0], hsv)

        val dialogScroll = ScrollView(this)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(14), dp(20), dp(8))
        }
        dialogScroll.addView(box)

        val bannerDrawable = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setStroke(dp(1), Color.GRAY)
            orientation = GradientDrawable.Orientation.TOP_BOTTOM
        }
        val previewBanner = View(this).apply {
            background = bannerDrawable
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
            ).apply { bottomMargin = dp(12) }
        }
        box.addView(previewBanner)

        val gradRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
        }

        val tvGradLabel = TextView(this).apply {
            text = "Gradient (2 colors)"
            setTextColor(colorText)
            textSize = 15f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        gradRow.addView(tvGradLabel)

        val swGradient = Switch(this).apply { isChecked = isGradient }
        gradRow.addView(swGradient)
        box.addView(gradRow)

        val slotRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
            visibility = if (isGradient) View.VISIBLE else View.GONE
        }

        val btnSlot1 = Button(this).apply {
            text = "Color 1 (Top)"
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply { rightMargin = dp(4) }
        }
        val btnSlot2 = Button(this).apply {
            text = "Color 2 (Bottom)"
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply { leftMargin = dp(4) }
        }
        slotRow.addView(btnSlot1)
        slotRow.addView(btnSlot2)
        box.addView(slotRow)

        val etHex = EditText(this).apply {
            isSingleLine = true
            hint = "#RRGGBB"
            setTextColor(colorText)
            setHintTextColor(colorSubText)
            setText(formatHexColor(colors[0]))
            filters = arrayOf(InputFilter.LengthFilter(9))
        }
        box.addView(etHex)

        val sbHue = SeekBar(this).apply { max = 360; progress = hsv[0].toInt() }
        val sbSat = SeekBar(this).apply { max = 100; progress = (hsv[1] * 100f).toInt() }
        val sbVal = SeekBar(this).apply { max = 100; progress = (hsv[2] * 100f).toInt() }

        fun refreshDialogUi() {
            if (isGradient) {
                bannerDrawable.colors = intArrayOf(colors[0], colors[1])
            } else {
                bannerDrawable.setColor(colors[0])
            }
            styleCapsuleButton(
                btnSlot1,
                if (activeSlot == 0) colorAccent else colorPill,
                if (activeSlot == 0) colorAccentText else colorText
            )
            styleCapsuleButton(
                btnSlot2,
                if (activeSlot == 1) colorAccent else colorPill,
                if (activeSlot == 1) colorAccentText else colorText
            )
        }
        refreshDialogUi()

        val presetRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }

        val presets = intArrayOf(
            Color.parseColor("#0F2027"),
            Color.parseColor("#2C5364"),
            Color.parseColor("#1A1A2E"),
            Color.parseColor("#16213E"),
            Color.parseColor("#0D47A1"),
            Color.parseColor("#1B5E20"),
            Color.parseColor("#311B92")
        )

        for (pColor in presets) {
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(pColor)
                    setStroke(dp(1), Color.GRAY)
                }
                layoutParams = LinearLayout.LayoutParams(dp(28), dp(28)).apply {
                    setMargins(dp(4), 0, dp(4), 0)
                }
                setOnClickListener {
                    colors[activeSlot] = pColor
                    Color.colorToHSV(pColor, hsv)
                    isUpdatingFromCode = true
                    sbHue.progress = hsv[0].toInt()
                    sbSat.progress = (hsv[1] * 100f).toInt()
                    sbVal.progress = (hsv[2] * 100f).toInt()
                    etHex.setText(formatHexColor(pColor))
                    isUpdatingFromCode = false
                    refreshDialogUi()
                }
            }
            presetRow.addView(dot)
        }
        box.addView(presetRow)

        addSliderRow(box, "Hue", sbHue)
        addSliderRow(box, "Saturation", sbSat)
        addSliderRow(box, "Brightness", sbVal)

        swGradient.setOnCheckedChangeListener { _, isChecked ->
            isGradient = isChecked
            slotRow.visibility = if (isChecked) View.VISIBLE else View.GONE
            if (!isChecked) {
                activeSlot = 0
                Color.colorToHSV(colors[0], hsv)
                isUpdatingFromCode = true
                sbHue.progress = hsv[0].toInt()
                sbSat.progress = (hsv[1] * 100f).toInt()
                sbVal.progress = (hsv[2] * 100f).toInt()
                etHex.setText(formatHexColor(colors[0]))
                isUpdatingFromCode = false
            }
            refreshDialogUi()
        }

        val slotClick = View.OnClickListener { v ->
            activeSlot = if (v === btnSlot1) 0 else 1
            val c = colors[activeSlot]
            Color.colorToHSV(c, hsv)
            isUpdatingFromCode = true
            sbHue.progress = hsv[0].toInt()
            sbSat.progress = (hsv[1] * 100f).toInt()
            sbVal.progress = (hsv[2] * 100f).toInt()
            etHex.setText(formatHexColor(c))
            isUpdatingFromCode = false
            refreshDialogUi()
        }
        btnSlot1.setOnClickListener(slotClick)
        btnSlot2.setOnClickListener(slotClick)

        val hsvListener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (isUpdatingFromCode) return
                hsv[0] = sbHue.progress.toFloat()
                hsv[1] = sbSat.progress / 100f
                hsv[2] = sbVal.progress / 100f
                colors[activeSlot] = Color.HSVToColor(hsv)
                refreshDialogUi()
                isUpdatingFromCode = true
                etHex.setText(formatHexColor(colors[activeSlot]))
                isUpdatingFromCode = false
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }
        sbHue.setOnSeekBarChangeListener(hsvListener)
        sbSat.setOnSeekBarChangeListener(hsvListener)
        sbVal.setOnSeekBarChangeListener(hsvListener)

        etHex.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (isUpdatingFromCode) return
                var raw = s?.toString()?.trim().orEmpty()
                if (!raw.startsWith("#")) raw = "#$raw"
                if (raw.length == 7 || raw.length == 9) {
                    try {
                        val parsed = Color.parseColor(raw)
                        colors[activeSlot] = parsed
                        refreshDialogUi()
                        Color.colorToHSV(parsed, hsv)
                        isUpdatingFromCode = true
                        sbHue.progress = hsv[0].toInt()
                        sbSat.progress = (hsv[1] * 100f).toInt()
                        sbVal.progress = (hsv[2] * 100f).toInt()
                        isUpdatingFromCode = false
                    } catch (_: IllegalArgumentException) {
                    }
                }
            }
        })

        AlertDialog.Builder(this, resolveDialogTheme())
            .setTitle("Background color")
            .setView(dialogScroll)
            .setNeutralButton("Default") { _, _ ->
                prefs.customBgColor1 = 0
                prefs.customBgColor2 = 0
                prefs.isBgGradientEnabled = false
                updateBgColorSummary()
            }
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Apply") { _, _ ->
                prefs.customBgColor1 = colors[0]
                prefs.customBgColor2 = colors[1]
                prefs.isBgGradientEnabled = isGradient
                updateBgColorSummary()
            }
            .show()
    }

    private fun addOverrideNumberRowItem(parent: LinearLayout) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(13), 0, dp(13))
            applyRowRipple(this)
        }

        val tvTitle = TextView(this).apply {
            text = "Override number row"
            setTextColor(colorText)
            textSize = 16.5f
        }
        row.addView(tvTitle)

        val tvSummary = TextView(this).apply {
            text = getOverrideNumberRowSummary()
            setTextColor(colorSubText)
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        }
        row.addView(tvSummary)

        row.setOnClickListener { showOverrideNumberRowDialog(tvSummary) }
        parent.addView(row)
    }

    private fun getOverrideNumberRowSummary(): String {
        return if (!prefs.isOverrideNumberRowEnabled) {
            "Default (1 - 0)"
        } else {
            "Custom: ${prefs.customNumberRowItems}"
        }
    }

    private fun showOverrideNumberRowDialog(targetSummary: TextView) {
        val options = arrayOf("Default (1 - 0)", "Custom")
        val checkedItem = if (prefs.isOverrideNumberRowEnabled) 1 else 0

        AlertDialog.Builder(this, resolveDialogTheme())
            .setTitle("Override number row")
            .setSingleChoiceItems(options, checkedItem) { dialog, which ->
                dialog.dismiss()
                if (which == 0) {
                    prefs.isOverrideNumberRowEnabled = false
                    targetSummary.text = getOverrideNumberRowSummary()
                } else {
                    showCustomNumberRowInputDialog(targetSummary)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showCustomNumberRowInputDialog(targetSummary: TextView) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(14), dp(20), dp(8))
        }

        val tvHint = TextView(this).apply {
            text = "Masukkan maksimal 10 item dipisah koma (,).\nBisa lebih dari 1 huruf per tombol."
            setTextColor(colorSubText)
            textSize = 13.5f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
        }
        box.addView(tvHint)

        val etInput = EditText(this).apply {
            isSingleLine = true
            setTextColor(colorText)
            setHintTextColor(colorSubText)
            setText(prefs.customNumberRowItems)
            hint = "(, ), {, }, [, ], ;, =, /, \\"
        }
        box.addView(etInput)

        AlertDialog.Builder(this, resolveDialogTheme())
            .setTitle("Custom number row")
            .setView(box)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Apply") { _, _ ->
                val normalizedItems = etInput.text.toString()
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .take(10)

                if (normalizedItems.isEmpty()) {
                    prefs.isOverrideNumberRowEnabled = false
                } else {
                    prefs.customNumberRowItems = normalizedItems.joinToString(", ")
                    prefs.isOverrideNumberRowEnabled = true
                    prefs.isNumberRowEnabled = true
                }
                targetSummary.text = getOverrideNumberRowSummary()
            }
            .show()
    }

    private fun addSpaceTextItem(parent: LinearLayout) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(13), 0, dp(13))
            applyRowRipple(this)
        }

        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = dp(12)
            }
        }

        val tvTitle = TextView(this).apply {
            text = "Spacebar text"
            setTextColor(colorText)
            textSize = 16.5f
        }
        textCol.addView(tvTitle)

        val tvSummary = TextView(this).apply {
            text = if (prefs.isSpaceTextEnabled) prefs.spaceText else "Off"
            setTextColor(colorSubText)
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        }
        textCol.addView(tvSummary)

        val sw = Switch(this).apply {
            isChecked = prefs.isSpaceTextEnabled
            setOnCheckedChangeListener { _, isChecked ->
                prefs.isSpaceTextEnabled = isChecked
                tvSummary.text = if (isChecked) prefs.spaceText else "Off"
            }
        }

        textCol.setOnClickListener { showSpaceTextDialog(tvSummary, sw) }

        row.addView(textCol)
        row.addView(sw)
        parent.addView(row)
    }

    private fun showSpaceTextDialog(targetSummary: TextView, targetSwitch: Switch) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(14), dp(20), dp(8))
        }

        val etInput = EditText(this).apply {
            isSingleLine = true
            setTextColor(colorText)
            setHintTextColor(colorSubText)
            setText(prefs.spaceText)
            hint = "linex Project"
        }
        box.addView(etInput)

        AlertDialog.Builder(this, resolveDialogTheme())
            .setTitle("Spacebar text")
            .setView(box)
            .setNeutralButton("Default") { _, _ ->
                prefs.spaceText = "linex Project"
                prefs.isSpaceTextEnabled = true
                targetSwitch.isChecked = true
                targetSummary.text = "linex Project"
            }
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Apply") { _, _ ->
                val value = etInput.text.toString().trim()
                if (value.isEmpty()) {
                    prefs.isSpaceTextEnabled = false
                    targetSwitch.isChecked = false
                    targetSummary.text = "Off"
                } else {
                    prefs.spaceText = value
                    prefs.isSpaceTextEnabled = true
                    targetSwitch.isChecked = true
                    targetSummary.text = value
                }
            }
            .show()
    }

    private fun addAboutItem(parent: LinearLayout) {
        val versionName = getAppVersionName()

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(13), 0, dp(13))
            applyRowRipple(this)
        }

        val tvTitle = TextView(this).apply {
            text = "About"
            setTextColor(colorText)
            textSize = 16.5f
        }
        row.addView(tvTitle)

        val tvSummary = TextView(this).apply {
            text = "Kieboard v$versionName \u2022 By ThRE Team"
            setTextColor(colorSubText)
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        }
        row.addView(tvSummary)

        row.setOnClickListener {
            AlertDialog.Builder(this, resolveDialogTheme())
                .setIcon(resolveLogoResId())
                .setTitle("About Kieboard")
                .setMessage("Version: $versionName | HydraGen\nAuthor: ThRE Team\n\nLightweight AOSP-style Keyboard.")
                .setPositiveButton("Enjoy Your Life...", null)
                .show()
        }

        parent.addView(row)
    }

    private fun getAppVersionName(): String = "2.4"

    companion object {
        private const val REQ_PICK_IMAGE = 101
        private const val REQ_CROP_IMAGE = 102
        private const val REQ_PERM_WALLPAPER = 103
    }
}
