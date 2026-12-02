/*
 * Kieboard - Jetpack Compose Settings Screen
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.kieboard

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BorderStyle
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSimpleTopBar
import id.thre.ui.ThreAccentBlue
import id.thre.ui.ThreAccentMint
import id.thre.ui.ThreAccentOrange
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KieboardScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember(context) { KieboardPrefs(context) }

    val cardBorder = rememberNextBorder()
    val visualConfig = rememberNextVisualConfig()

    val contentTint = if (visualConfig.hasCustomBg) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subTint = if (visualConfig.hasCustomBg) {
        Color.White.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    // Status aktivasi IME di sistem Android
    var isImeEnabled by remember { mutableStateOf(checkKieboardEnabled(context)) }
    var isImeSelected by remember { mutableStateOf(checkKieboardSelected(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isImeEnabled = checkKieboardEnabled(context)
                isImeSelected = checkKieboardSelected(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // State Pengaturan Tampilan & Border
    var keyBorderMode by remember { mutableIntStateOf(prefs.getKeyBorderMode()) }
    var keycapOpacity by remember { mutableFloatStateOf(prefs.getKeycapOpacity()) }

    // State Background
    var bgMode by remember { mutableIntStateOf(prefs.getBgMode()) }
    var bgColorSolidHex by remember { mutableStateOf(formatColorHex(prefs.getBgSolidColor())) }
    var bgGradientStartHex by remember { mutableStateOf(formatColorHex(prefs.getBgGradientStart())) }
    var bgGradientEndHex by remember { mutableStateOf(formatColorHex(prefs.getBgGradientEnd())) }

    // State Font & Dimensi
    var fontColorHex by remember { mutableStateOf(formatColorHex(prefs.getFontColor())) }
    var fontHue by remember { mutableFloatStateOf(extractHue(prefs.getFontColor())) }
    var fontSaturation by remember { mutableFloatStateOf(extractSaturation(prefs.getFontColor())) }
    var fontValue by remember { mutableFloatStateOf(extractValue(prefs.getFontColor())) }

    var topCornerRadiusDp by remember { mutableFloatStateOf(prefs.getTopCornerRadiusDp()) }
    var keyBorderRadiusDp by remember { mutableFloatStateOf(prefs.getKeyBorderRadiusDp()) }
    var heightScale by remember { mutableFloatStateOf(prefs.getHeightScale()) }

    // State Tata Letak & Fitur Tombol
    var showNumberRow by remember { mutableStateOf(prefs.isNumberRowEnabled()) }
    var customNumberRow by remember { mutableStateOf(prefs.getCustomNumberRow()) }
    var showExtraKeysRow by remember { mutableStateOf(prefs.isExtraKeysRowEnabled()) }
    var showLongPressHints by remember { mutableStateOf(prefs.isLongPressHintsEnabled()) }
    var enableSpaceTrackpad by remember { mutableStateOf(prefs.isSpaceTrackpadEnabled()) }
    var spacebarCustomText by remember { mutableStateOf(prefs.getSpacebarText()) }

    // State Umpan Balik
    var vibrateEnabled by remember { mutableStateOf(prefs.isVibrateEnabled()) }
    var vibrateDurationMs by remember { mutableFloatStateOf(prefs.getVibrateDurationMs().toFloat()) }
    var soundEnabled by remember { mutableStateOf(prefs.isSoundEnabled()) }
    var popupEnabled by remember { mutableStateOf(prefs.isPopupEnabled()) }

    // Kolom Uji Coba Ketik Langsung
    var testInputText by remember { mutableStateOf("") }

    // Launcher Cropper & Modern Photo Picker (API 26–35)
    val cropLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            bgMode = KieboardPrefs.BG_MODE_CUSTOM_IMAGE
            prefs.setBgMode(KieboardPrefs.BG_MODE_CUSTOM_IMAGE)
            Toast.makeText(context, "Wallpaper keyboard diterapkan", Toast.LENGTH_SHORT).show()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val cropIntent = ImageCropActivity.createIntent(context, uri)
            cropLauncher.launch(cropIntent)
        }
    }

    val bottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) {
                Color.Transparent
            } else {
                MaterialTheme.colorScheme.background
            },
            topBar = {
                NextSimpleTopBar(
                    title = "Kieboard",
                    subtitle = "Custom PC-Style IME & Theme",
                    pillBorder = cardBorder,
                    onBack = onBack
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = bottomPad),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Aktivasi & Pemilihan Input Method
                item {
                    KieboardSectionCard(
                        title = "Aktivasi Keyboard",
                        icon = Icons.Filled.Keyboard,
                        iconTint = ThreAccentBlue,
                        cardBorder = cardBorder,
                        contentTint = contentTint
                    ) {
                        val statusText = when {
                            isImeEnabled && isImeSelected -> "Aktif & terpilih sebagai keyboard utama"
                            isImeEnabled -> "Sudah diaktifkan, silakan pilih Kieboard"
                            else -> "Belum diaktifkan di Pengaturan Sistem"
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isImeSelected) ThreAccentMint else subTint
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(
                                        Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("1. Enable IME", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = {
                                    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                    imm?.showInputMethodPicker()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("2. Pilih IME", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = testInputText,
                            onValueChange = { testInputText = it },
                            label = { Text("Uji ketik Kieboard di sini...") },
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 2. Mode Key Border (3 Pilihan) + Opasitas Keycap Mandiri
                item {
                    KieboardSectionCard(
                        title = "Key Border & Opasitas Keycap",
                        icon = Icons.Filled.BorderStyle,
                        iconTint = ThreAccentMint,
                        cardBorder = cardBorder,
                        contentTint = contentTint
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = keyBorderMode == KieboardPrefs.BORDER_MODE_DISABLE,
                                onClick = {
                                    keyBorderMode = KieboardPrefs.BORDER_MODE_DISABLE
                                    prefs.setKeyBorderMode(keyBorderMode)
                                },
                                label = { Text("Disable") }
                            )
                            FilterChip(
                                selected = keyBorderMode == KieboardPrefs.BORDER_MODE_KIEBOARD,
                                onClick = {
                                    keyBorderMode = KieboardPrefs.BORDER_MODE_KIEBOARD
                                    prefs.setKeyBorderMode(keyBorderMode)
                                },
                                label = { Text("Kieboard Border") }
                            )
                            FilterChip(
                                selected = keyBorderMode == KieboardPrefs.BORDER_MODE_ENJOY,
                                onClick = {
                                    keyBorderMode = KieboardPrefs.BORDER_MODE_ENJOY
                                    prefs.setKeyBorderMode(keyBorderMode)
                                },
                                label = { Text("Enjoy Border") }
                            )
                        }

                        val borderDesc = when (keyBorderMode) {
                            KieboardPrefs.BORDER_MODE_DISABLE ->
                                "Keycap polos tanpa latar kotak maupun garis tepi (hanya highlight saat ditekan)."
                            KieboardPrefs.BORDER_MODE_ENJOY ->
                                "Gaya kartu EnjoyTheme (isi memakai surfaceContainer + garis tepi dinamis)."
                            else ->
                                "Gaya bawaan Kieboard (kotak solid atau outline tipis saat memakai background gambar)."
                        }
                        Text(
                            text = borderDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = subTint
                        )

                        Spacer(Modifier.height(6.dp))
                        KieboardSliderItem(
                            label = "Opasitas Keycap Mandiri",
                            valueText = "${(keycapOpacity * 100).roundToInt()}%",
                            value = keycapOpacity,
                            valueRange = 0f..1f,
                            contentTint = contentTint,
                            subTint = subTint,
                            onValueChange = {
                                keycapOpacity = it
                                prefs.setKeycapOpacity(it)
                            }
                        )
                    }
                }

                // 3. Background Keyboard (Default / Wallpaper / Custom Crop / Solid / Gradient)
                item {
                    KieboardSectionCard(
                        title = "Background Keyboard",
                        icon = Icons.Filled.Wallpaper,
                        iconTint = ThreAccentOrange,
                        cardBorder = cardBorder,
                        contentTint = contentTint
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = bgMode == KieboardPrefs.BG_MODE_DEFAULT,
                                onClick = {
                                    bgMode = KieboardPrefs.BG_MODE_DEFAULT
                                    prefs.setBgMode(bgMode)
                                },
                                label = { Text("Default") }
                            )
                            FilterChip(
                                selected = bgMode == KieboardPrefs.BG_MODE_SYSTEM_WALLPAPER,
                                onClick = {
                                    bgMode = KieboardPrefs.BG_MODE_SYSTEM_WALLPAPER
                                    prefs.setBgMode(bgMode)
                                },
                                label = { Text("Wallpaper") }
                            )
                            FilterChip(
                                selected = bgMode == KieboardPrefs.BG_MODE_CUSTOM_IMAGE,
                                onClick = {
                                    bgMode = KieboardPrefs.BG_MODE_CUSTOM_IMAGE
                                    prefs.setBgMode(bgMode)
                                },
                                label = { Text("Custom Crop") }
                            )
                            FilterChip(
                                selected = bgMode == KieboardPrefs.BG_MODE_SOLID_COLOR,
                                onClick = {
                                    bgMode = KieboardPrefs.BG_MODE_SOLID_COLOR
                                    prefs.setBgMode(bgMode)
                                },
                                label = { Text("Solid") }
                            )
                            FilterChip(
                                selected = bgMode == KieboardPrefs.BG_MODE_GRADIENT_COLOR,
                                onClick = {
                                    bgMode = KieboardPrefs.BG_MODE_GRADIENT_COLOR
                                    prefs.setBgMode(bgMode)
                                },
                                label = { Text("Gradient") }
                            )
                        }

                        if (bgMode == KieboardPrefs.BG_MODE_CUSTOM_IMAGE) {
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Crop,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Pilih Gambar & Crop Rasio Keyboard")
                            }
                        }

                        if (bgMode == KieboardPrefs.BG_MODE_SOLID_COLOR) {
                            Spacer(Modifier.height(4.dp))
                            HexColorInputRow(
                                label = "Warna Solid (Hex)",
                                hexValue = bgColorSolidHex,
                                onHexChange = { raw ->
                                    bgColorSolidHex = raw
                                    parseHexColorOrNull(raw)?.let { prefs.setBgSolidColor(it) }
                                }
                            )
                        }

                        if (bgMode == KieboardPrefs.BG_MODE_GRADIENT_COLOR) {
                            Spacer(Modifier.height(4.dp))
                            HexColorInputRow(
                                label = "Gradient Atas (Hex)",
                                hexValue = bgGradientStartHex,
                                onHexChange = { raw ->
                                    bgGradientStartHex = raw
                                    parseHexColorOrNull(raw)?.let { prefs.setBgGradientStart(it) }
                                }
                            )
                            Spacer(Modifier.height(6.dp))
                            HexColorInputRow(
                                label = "Gradient Bawah (Hex)",
                                hexValue = bgGradientEndHex,
                                onHexChange = { raw ->
                                    bgGradientEndHex = raw
                                    parseHexColorOrNull(raw)?.let { prefs.setBgGradientEnd(it) }
                                }
                            )
                        }
                    }
                }

                // 4. Warna Font (HSV & Hex)
                item {
                    KieboardSectionCard(
                        title = "Warna Font (HSV & Hex)",
                        icon = Icons.Filled.ColorLens,
                        iconTint = ThreAccentBlue,
                        cardBorder = cardBorder,
                        contentTint = contentTint
                    ) {
                        HexColorInputRow(
                            label = "Font Color Hex",
                            hexValue = fontColorHex,
                            onHexChange = { raw ->
                                fontColorHex = raw
                                parseHexColorOrNull(raw)?.let { parsed ->
                                    prefs.setFontColor(parsed)
                                    fontHue = extractHue(parsed)
                                    fontSaturation = extractSaturation(parsed)
                                    fontValue = extractValue(parsed)
                                }
                            }
                        )

                        Spacer(Modifier.height(6.dp))
                        KieboardSliderItem(
                            label = "Hue (H)",
                            valueText = "${fontHue.roundToInt()}°",
                            value = fontHue,
                            valueRange = 0f..360f,
                            contentTint = contentTint,
                            subTint = subTint,
                            onValueChange = { h ->
                                fontHue = h
                                val colorInt = hsvToColorInt(fontHue, fontSaturation, fontValue)
                                fontColorHex = formatColorHex(colorInt)
                                prefs.setFontColor(colorInt)
                            }
                        )
                        KieboardSliderItem(
                            label = "Saturation (S)",
                            valueText = "${(fontSaturation * 100).roundToInt()}%",
                            value = fontSaturation,
                            valueRange = 0f..1f,
                            contentTint = contentTint,
                            subTint = subTint,
                            onValueChange = { s ->
                                fontSaturation = s
                                val colorInt = hsvToColorInt(fontHue, fontSaturation, fontValue)
                                fontColorHex = formatColorHex(colorInt)
                                prefs.setFontColor(colorInt)
                            }
                        )
                        KieboardSliderItem(
                            label = "Brightness / Value (V)",
                            valueText = "${(fontValue * 100).roundToInt()}%",
                            value = fontValue,
                            valueRange = 0f..1f,
                            contentTint = contentTint,
                            subTint = subTint,
                            onValueChange = { v ->
                                fontValue = v
                                val colorInt = hsvToColorInt(fontHue, fontSaturation, fontValue)
                                fontColorHex = formatColorHex(colorInt)
                                prefs.setFontColor(colorInt)
                            }
                        )
                    }
                }

                // 5. Dimensi & Radius Sudut
                item {
                    KieboardSectionCard(
                        title = "Dimensi & Radius",
                        icon = Icons.Filled.AspectRatio,
                        iconTint = ThreAccentMint,
                        cardBorder = cardBorder,
                        contentTint = contentTint
                    ) {
                        KieboardSliderItem(
                            label = "Top Corner Radius",
                            valueText = "${topCornerRadiusDp.roundToInt()} dp",
                            value = topCornerRadiusDp,
                            valueRange = 0f..32f,
                            contentTint = contentTint,
                            subTint = subTint,
                            onValueChange = {
                                topCornerRadiusDp = it
                                prefs.setTopCornerRadiusDp(it)
                            }
                        )
                        KieboardSliderItem(
                            label = "Key Border Radius",
                            valueText = "${keyBorderRadiusDp.roundToInt()} dp",
                            value = keyBorderRadiusDp,
                            valueRange = 0f..20f,
                            contentTint = contentTint,
                            subTint = subTint,
                            onValueChange = {
                                keyBorderRadiusDp = it
                                prefs.setKeyBorderRadiusDp(it)
                            }
                        )
                        KieboardSliderItem(
                            label = "Height Scale",
                            valueText = "${(heightScale * 100).roundToInt()}%",
                            value = heightScale,
                            valueRange = 0.75f..1.40f,
                            contentTint = contentTint,
                            subTint = subTint,
                            onValueChange = {
                                heightScale = it
                                prefs.setHeightScale(it)
                            }
                        )
                    }
                }

                // 6. Baris Tombol, Trackpad & Kustomisasi
                item {
                    KieboardSectionCard(
                        title = "Tata Letak & Fitur Tombol",
                        icon = Icons.Filled.Tune,
                        iconTint = ThreAccentOrange,
                        cardBorder = cardBorder,
                        contentTint = contentTint
                    ) {
                        KieboardSwitchRow(
                            title = "Extra Keys Row (Ctrl, Alt, Shift, Panah)",
                            checked = showExtraKeysRow,
                            contentTint = contentTint,
                            onCheckedChange = {
                                showExtraKeysRow = it
                                prefs.setExtraKeysRowEnabled(it)
                            }
                        )
                        KieboardSwitchRow(
                            title = "Number Row (Baris Angka)",
                            checked = showNumberRow,
                            contentTint = contentTint,
                            onCheckedChange = {
                                showNumberRow = it
                                prefs.setNumberRowEnabled(it)
                            }
                        )
                        if (showNumberRow) {
                            OutlinedTextField(
                                value = customNumberRow,
                                onValueChange = {
                                    customNumberRow = it
                                    prefs.setCustomNumberRow(it)
                                },
                                label = { Text("Custom Number Row Override (10 karakter)") },
                                placeholder = { Text("1234567890") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        KieboardSwitchRow(
                            title = "Long-press Hints pada Keycap",
                            checked = showLongPressHints,
                            contentTint = contentTint,
                            onCheckedChange = {
                                showLongPressHints = it
                                prefs.setLongPressHintsEnabled(it)
                            }
                        )
                        KieboardSwitchRow(
                            title = "Spacebar Trackpad (Geser Kursor)",
                            checked = enableSpaceTrackpad,
                            contentTint = contentTint,
                            onCheckedChange = {
                                enableSpaceTrackpad = it
                                prefs.setSpaceTrackpadEnabled(it)
                            }
                        )
                        OutlinedTextField(
                            value = spacebarCustomText,
                            onValueChange = {
                                spacebarCustomText = it
                                prefs.setSpacebarText(it)
                            },
                            label = { Text("Spacebar Custom Text") },
                            placeholder = { Text("Kieboard") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 7. Umpan Balik (Vibrate, Sound, Popup)
                item {
                    KieboardSectionCard(
                        title = "Umpan Balik Ketukan",
                        icon = Icons.Filled.Vibration,
                        iconTint = ThreAccentBlue,
                        cardBorder = cardBorder,
                        contentTint = contentTint
                    ) {
                        KieboardSwitchRow(
                            title = "Getar saat mengetik (Vibrate)",
                            checked = vibrateEnabled,
                            contentTint = contentTint,
                            onCheckedChange = {
                                vibrateEnabled = it
                                prefs.setVibrateEnabled(it)
                            }
                        )
                        if (vibrateEnabled) {
                            KieboardSliderItem(
                                label = "Durasi Getaran",
                                valueText = "${vibrateDurationMs.roundToInt()} ms",
                                value = vibrateDurationMs,
                                valueRange = 5f..60f,
                                contentTint = contentTint,
                                subTint = subTint,
                                onValueChange = {
                                    vibrateDurationMs = it
                                    prefs.setVibrateDurationMs(it.roundToLong())
                                }
                            )
                        }
                        KieboardSwitchRow(
                            title = "Suara tombol (Keypress Sound)",
                            checked = soundEnabled,
                            contentTint = contentTint,
                            onCheckedChange = {
                                soundEnabled = it
                                prefs.setSoundEnabled(it)
                            }
                        )
                        KieboardSwitchRow(
                            title = "Popup pratinjau karakter",
                            checked = popupEnabled,
                            contentTint = contentTint,
                            onCheckedChange = {
                                popupEnabled = it
                                prefs.setPopupEnabled(it)
                            }
                        )
                    }
                }

                // 8. Tentang Kieboard
                item {
                    KieboardSectionCard(
                        title = "About Kieboard",
                        icon = Icons.Filled.Info,
                        iconTint = ThreAccentMint,
                        cardBorder = cardBorder,
                        contentTint = contentTint
                    ) {
                        Text(
                            text = "Kieboard (id.thre.kieboard) adalah keyboard kustom bergaya PC dengan kombinasi multi-modifier (Ctrl, Alt, Shift 2-state), trackpad spasi, serta integrasi penuh dengan EnjoyTheme.",
                            style = MaterialTheme.typography.bodySmall,
                            color = subTint
                        )
                        Text(
                            text = "Tips: Tekan & tahan tombol koma (,) pada keyboard kapan saja untuk membuka pengaturan ini secara langsung.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ThreAccentBlue
                        )
                    }
                }
            }
        }
    }
}

// =============================================================================
// Komponen UI Pendukung
// =============================================================================

@Composable
private fun KieboardSectionCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    cardBorder: BorderStroke?,
    contentTint: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    NextCard(
        cornerRadius = 20.dp,
        border = cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 2.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
            content()
        }
    }
}

@Composable
private fun KieboardSwitchRow(
    title: String,
    checked: Boolean,
    contentTint: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = contentTint,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun KieboardSliderItem(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    contentTint: Color,
    subTint: Color,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = contentTint)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = subTint
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}

@Composable
private fun HexColorInputRow(
    label: String,
    hexValue: String,
    onHexChange: (String) -> Unit
) {
    val previewColor = remember(hexValue) {
        parseHexColorOrNull(hexValue)?.let { Color(it) } ?: Color.White
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(previewColor)
                .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
        )
        OutlinedTextField(
            value = hexValue,
            onValueChange = onHexChange,
            label = { Text(label) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
}

// =============================================================================
// Helper IME & Konversi Warna HSV / Hex
// =============================================================================

private fun checkKieboardEnabled(context: Context): Boolean {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return false
    val expectedComponent = ComponentName(context, KieboardService::class.java)
    return imm.enabledInputMethodList.any { it.component == expectedComponent }
}

private fun checkKieboardSelected(context: Context): Boolean {
    val expectedId = ComponentName(context, KieboardService::class.java).flattenToShortString()
    val currentId = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.DEFAULT_INPUT_METHOD
    )
    return currentId == expectedId
}

private fun formatColorHex(colorInt: Int): String {
    return String.format("#%06X", 0xFFFFFF and colorInt)
}

private fun parseHexColorOrNull(raw: String): Int? {
    val cleaned = raw.trim().removePrefix("#")
    if (cleaned.length != 6 && cleaned.length != 8) return null
    return runCatching {
        AndroidColor.parseColor("#$cleaned")
    }.getOrNull()
}

private fun extractHue(colorInt: Int): Float {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(colorInt, hsv)
    return hsv[0]
}

private fun extractSaturation(colorInt: Int): Float {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(colorInt, hsv)
    return hsv[1]
}

private fun extractValue(colorInt: Int): Float {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(colorInt, hsv)
    return hsv[2]
}

private fun hsvToColorInt(h: Float, s: Float, v: Float): Int {
    return AndroidColor.HSVToColor(
        floatArrayOf(
            h.coerceIn(0f, 360f),
            s.coerceIn(0f, 1f),
            v.coerceIn(0f, 1f)
        )
    )
}
