/*
 * NextTerm - Weave Guide, About & Documentation Screen
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.apps

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.thre.ui.EnjoyTheme
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSimpleTopBar
import id.thre.ui.ThreAccentBlue
import id.thre.ui.ThreAccentMint
import id.thre.ui.ThreAccentOrange
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig

private enum class WeaveGuideTab(val label: String) {
    OVERVIEW("Tentang & Info"),
    NTERM("Panduan N-Term"),
    BACKUP("Panduan Back-UP")
}

private data class WeaveInstructionStep(
    val stepNumber: Int,
    val title: String,
    val description: String,
    val commandHint: String? = null
)

/**
 * Standalone Activity untuk membuka Weave secara langsung bila dipanggil via Intent/Manifest.
 */
class WeaveActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)
        setContent {
            EnjoyTheme {
                WeaveScreen(
                    onBack = { finish() }
                )
            }
        }
    }
}

/**
 * Composable utama Weave yang mengikuti pola layar NextTerm (`EnjoyTheme` + `NextBackgroundBox` + `NextCard`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeaveScreen(
    onBack: (() -> Unit)? = null,
    onOpenTerminal: (() -> Unit)? = null,
    onOpenBackup: (() -> Unit)? = null
) {
    val context = LocalContext.current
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

    val versionLabel = remember(context) { resolveWeaveVersionLabel(context) }
    val packageInfoSummary = remember(context) { resolveWeavePackageSummary(context) }
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp

    var selectedTab by remember { mutableStateOf(WeaveGuideTab.OVERVIEW) }

    val nTermFeatures = remember {
        listOf(
            "Multi-Session Shell: Hingga 3 tab sesi terminal (su / sh) dengan riwayat perintah (hstr) yang bisa disimpan dan dimuat ulang.",
            "Integrated Split File Manager: Mode Term Only, Dual Panel (Kiri-Kanan / Atas-Bawah), dan FM Fullscreen (create, rename, delete, chmod, hide/show).",
            "Universal APK / Split / OBB Installer (apk): Instalasi .apk, .apks, .apkm, .xapk, batch folder, dan penempatan otomatis OBB.",
            "Direct Partition Image Flasher & Root Text Editor: Flash file .img ke partisi boot/recovery (dengan deteksi slot A/B & backup) serta edit file via root."
        )
    }

    val nTermSteps = remember {
        listOf(
            WeaveInstructionStep(
                stepNumber = 1,
                title = "Buka Sesi Terminal & Akses Root",
                description = "Masuk ke menu N-Term, buat tab baru jika dibutuhkan (maksimal 3 tab), lalu jalankan shell root (su) bila ingin mengakses direktori sistem atau utilitas root.",
                commandHint = "su"
            ),
            WeaveInstructionStep(
                stepNumber = 2,
                title = "Gunakan Split File Manager",
                description = "Aktifkan mode Split atau Fullscreen File Manager untuk menavigasi folder, mengatur permission (chmod), mengekstrak arsip .zip, atau membuka berkas teks ke editor root."
            ),
            WeaveInstructionStep(
                stepNumber = 3,
                title = "Instalasi APK / Split / OBB via CLI",
                description = "Gunakan perintah apk di terminal untuk menginstal paket tunggal, bundle split/XAPK/APKM, atau batch satu direktori beserta OBB.",
                commandHint = "apk --help"
            ),
            WeaveInstructionStep(
                stepNumber = 4,
                title = "Kelola Riwayat Perintah (hstr)",
                description = "Akses riwayat perintah yang tersimpan dan muat ulang skrip/perintah yang sering dipakai agar alur kerja lebih cepat."
            )
        )
    }

    val backupSteps = remember {
        listOf(
            WeaveInstructionStep(
                stepNumber = 1,
                title = "Buka Modul BackUP & Berikan Izin Root",
                description = "Buka layar BackUP dari beranda NextTerm. Pastikan perangkat memiliki akses root (su) dan penyimpanan internal dapat diakses.",
                commandHint = "/sdcard/NextTerm/Back-UP/"
            ),
            WeaveInstructionStep(
                stepNumber = 2,
                title = "Pilih Aplikasi Target & Lakukan Backup",
                description = "Cari aplikasi pada daftar aplikasi terpasang, buka menu opsi pada item aplikasi, lalu pilih komponen yang ingin dicadangkan (APK, data, media, atau OBB)."
            ),
            WeaveInstructionStep(
                stepNumber = 3,
                title = "Restore atau Kelola Arsip Cadangan",
                description = "Beralih ke tab/daftar arsip cadangan untuk memeriksa riwayat timestamp & versi, melakukan restore aplikasi, atau menghapus arsip lama."
            ),
            WeaveInstructionStep(
                stepNumber = 4,
                title = "Pantau Status Freeze / Arsip",
                description = "Perhatikan status aplikasi pada daftar (termasuk aplikasi yang ditandai freeze/arsip) sebelum melakukan pemulihan agar tidak terjadi konflik versi."
            )
        )
    }

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) {
                Color.Transparent
            } else {
                MaterialTheme.colorScheme.background
            },
            topBar = {
                NextSimpleTopBar(
                    title = "Weave",
                    subtitle = "About, Developer & Usage Guide",
                    pillBorder = cardBorder,
                    onBack = onBack ?: {
                        context.findWeaveActivity()?.finish()
                        Unit
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = navBarPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    WeaveHeroCard(
                        versionLabel = versionLabel,
                        packageInfoSummary = packageInfoSummary,
                        cardBorder = cardBorder,
                        contentTint = contentTint,
                        subTint = subTint
                    )
                }

                item {
                    WeaveTabSelectorRow(
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        contentTint = contentTint
                    )
                }

                when (selectedTab) {
                    WeaveGuideTab.OVERVIEW -> {
                        item {
                            WeaveSectionCard(
                                title = "Tentang Aplikasi",
                                icon = Icons.Filled.Info,
                                iconTint = ThreAccentBlue,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                Text(
                                    text = "Weave adalah pusat informasi, dokumentasi, dan panduan penggunaan di dalam ekosistem NextTerm. Dirancang agar pengguna dapat memahami fitur utama, alur kerja terminal root, serta manajemen backup/restore tanpa harus keluar dari antarmuka tema Enjoy.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = subTint
                                )
                                Spacer(Modifier.height(10.dp))
                                WeaveInfoRow(
                                    label = "Nama Aplikasi",
                                    value = "NextTerm — Weave",
                                    contentTint = contentTint,
                                    subTint = subTint
                                )
                                WeaveInfoRow(
                                    label = "Versi App",
                                    value = versionLabel,
                                    contentTint = contentTint,
                                    subTint = subTint
                                )
                                WeaveInfoRow(
                                    label = "Build / Package",
                                    value = packageInfoSummary,
                                    contentTint = contentTint,
                                    subTint = subTint
                                )
                            }
                        }

                        item {
                            WeaveSectionCard(
                                title = "Pengembang & Lisensi",
                                icon = Icons.Filled.Groups,
                                iconTint = ThreAccentMint,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                Text(
                                    text = "Dikembangkan oleh ThRE Team sebagai bagian dari proyek utilitas sistem Android NextTerm.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = contentTint,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Copyright © 2026 ThRE Team. Seluruh komponen antarmuka pada layar ini mengikuti konfigurasi visual EnjoyTheme (mendukung mode gelap, AMOLED, border dinamis, dan latar belakang kustom).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )
                            }
                        }

                        item {
                            WeaveQuickActionsCard(
                                cardBorder = cardBorder,
                                contentTint = contentTint,
                                subTint = subTint,
                                onOpenTerminal = onOpenTerminal,
                                onOpenBackup = onOpenBackup,
                                onJumpToNTermGuide = { selectedTab = WeaveGuideTab.NTERM },
                                onJumpToBackupGuide = { selectedTab = WeaveGuideTab.BACKUP }
                            )
                        }
                    }

                    WeaveGuideTab.NTERM -> {
                        item {
                            WeaveSectionCard(
                                title = "Detail Fitur N-Term",
                                icon = Icons.Filled.Terminal,
                                iconTint = ThreAccentBlue,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    nTermFeatures.forEach { feature ->
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Verified,
                                                contentDescription = null,
                                                tint = ThreAccentMint,
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(16.dp)
                                            )
                                            Text(
                                                text = feature,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = subTint
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            WeaveGuideStepsCard(
                                title = "Cara Menggunakan N-Term",
                                subtitle = "Langkah praktis menjalankan shell, split file manager, dan utilitas CLI",
                                icon = Icons.Filled.MenuBook,
                                iconTint = ThreAccentBlue,
                                steps = nTermSteps,
                                cardBorder = cardBorder,
                                contentTint = contentTint,
                                subTint = subTint,
                                actionLabel = if (onOpenTerminal != null) "Buka N-Term" else null,
                                onActionClick = onOpenTerminal
                            )
                        }
                    }

                    WeaveGuideTab.BACKUP -> {
                        item {
                            WeaveSectionCard(
                                title = "Detail Modul BackUP",
                                icon = Icons.Filled.Archive,
                                iconTint = ThreAccentOrange,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                Text(
                                    text = "BackUP (NextBackup) membantu mencadangkan dan memulihkan aplikasi beserta komponen pendukungnya ke direktori /sdcard/NextTerm/Back-UP/.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = subTint
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Pastikan hak akses root (su) diberikan saat melakukan pencadangan maupun pemulihan data aplikasi agar proses berjalan tanpa hambatan perizinan sistem.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = contentTint
                                )
                            }
                        }

                        item {
                            WeaveGuideStepsCard(
                                title = "Cara Menggunakan BackUP",
                                subtitle = "Alur pencadangan, pemulihan, dan pengelolaan arsip aplikasi",
                                icon = Icons.Filled.MenuBook,
                                iconTint = ThreAccentOrange,
                                steps = backupSteps,
                                cardBorder = cardBorder,
                                contentTint = contentTint,
                                subTint = subTint,
                                actionLabel = if (onOpenBackup != null) "Buka BackUP" else null,
                                onActionClick = onOpenBackup
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaveHeroCard(
    versionLabel: String,
    packageInfoSummary: String,
    cardBorder: BorderStroke?,
    contentTint: Color,
    subTint: Color
) {
    NextCard(
        cornerRadius = 20.dp,
        border = cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Weave",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = contentTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "NextTerm Documentation & Guide Hub",
                        style = MaterialTheme.typography.bodySmall,
                        color = subTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = versionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Code,
                    contentDescription = null,
                    tint = ThreAccentMint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Dev: ThRE Team • $packageInfoSummary",
                    style = MaterialTheme.typography.labelSmall,
                    color = subTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WeaveTabSelectorRow(
    selectedTab: WeaveGuideTab,
    onSelectTab: (WeaveGuideTab) -> Unit,
    contentTint: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WeaveGuideTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            FilterChip(
                selected = selected,
                onClick = { onSelectTab(tab) },
                label = {
                    Text(
                        text = tab.label,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    labelColor = contentTint
                )
            )
        }
    }
}

@Composable
private fun WeaveSectionCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    cardBorder: BorderStroke?,
    contentTint: Color,
    content: @Composable () -> Unit
) {
    NextCard(
        cornerRadius = 20.dp,
        border = cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentTint
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
            content()
        }
    }
}

@Composable
private fun WeaveGuideStepsCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    steps: List<WeaveInstructionStep>,
    cardBorder: BorderStroke?,
    contentTint: Color,
    subTint: Color,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    var expandedStep by remember(steps) { mutableIntStateOf(steps.firstOrNull()?.stepNumber ?: 1) }

    NextCard(
        cornerRadius = 20.dp,
        border = cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = contentTint
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = subTint
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            steps.forEach { step ->
                val isExpanded = expandedStep == step.stepNumber
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            expandedStep = if (isExpanded) -1 else step.stepNumber
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${step.stepNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = contentTint,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = subTint
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = step.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )
                                step.commandHint?.let { hint ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest
                                    ) {
                                        Text(
                                            text = hint,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.sp
                                            ),
                                            color = ThreAccentMint,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (actionLabel != null && onActionClick != null) {
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onActionClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(text = actionLabel, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun WeaveQuickActionsCard(
    cardBorder: BorderStroke?,
    contentTint: Color,
    subTint: Color,
    onOpenTerminal: (() -> Unit)?,
    onOpenBackup: (() -> Unit)?,
    onJumpToNTermGuide: () -> Unit,
    onJumpToBackupGuide: () -> Unit
) {
    NextCard(
        cornerRadius = 20.dp,
        border = cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Instruksi Modul Utama",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = contentTint
            )
            Text(
                text = "Buka panduan langkah demi langkah atau langsung masuk ke modul N-Term dan BackUP.",
                style = MaterialTheme.typography.bodySmall,
                color = subTint
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onJumpToNTermGuide,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Terminal,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Cara N-Term", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = onJumpToBackupGuide,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Archive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Cara BackUP", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (onOpenTerminal != null || onOpenBackup != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onOpenTerminal != null) {
                        Button(
                            onClick = onOpenTerminal,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Buka N-Term", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (onOpenBackup != null) {
                        Button(
                            onClick = onOpenBackup,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Buka BackUP", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaveInfoRow(
    label: String,
    value: String,
    contentTint: Color,
    subTint: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = subTint
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = contentTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private tailrec fun Context.findWeaveActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findWeaveActivity()
    else -> null
}

private fun resolveWeaveVersionLabel(context: Context): String {
    val resId = context.resources.getIdentifier("thre_version_label", "string", context.packageName)
    if (resId != 0) {
        val fromRes = runCatching { context.getString(resId) }.getOrNull()
        if (!fromRes.isNullOrBlank()) return fromRes
    }
    val buildConfigTag = runCatching {
        val clazz = Class.forName("${context.packageName}.BuildConfig")
        clazz.getField("GIT_TAG_COMMIT").get(null) as? String
    }.getOrNull()
    if (!buildConfigTag.isNullOrBlank()) return buildConfigTag

    val pkgInfo = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                android.content.pm.PackageManager.PackageInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
    }.getOrNull()
    return pkgInfo?.versionName?.takeIf { it.isNotBlank() } ?: "v1.0.0"
}

private fun resolveWeavePackageSummary(context: Context): String {
    val pkgInfo = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                android.content.pm.PackageManager.PackageInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
    }.getOrNull()
    val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        pkgInfo?.longVersionCode?.toString()
    } else {
        @Suppress("DEPRECATION")
        pkgInfo?.versionCode?.toString()
    } ?: "1"
    return "${context.packageName} (#$code)"
}
