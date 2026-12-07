/*
 * FE Desktop Launcher - Models & Root App Helpers
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.luncher

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class DesktopModuleId {
    TERMINAL,
    BACKUP,
    KIEBOARD,
    EDITOR,
    FILE_MANAGER,
    FE_BINARY,
    CPU,
    ZRAM,
    GPU,
    IO_NET,
    BATTERY,
    THERMAL_KCAL,
    SYSTEM_PROPS,
    DEV_OPTIONS,
    IDENTITY,
    SOC,
    WEAVE
}

data class DesktopModuleSpec(
    val id: DesktopModuleId,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val requiresLimitless: Boolean = false
)

val DESKTOP_FE_MODULES: List<DesktopModuleSpec> = listOf(
    DesktopModuleSpec(DesktopModuleId.TERMINAL, "N-Term", "Root shell & split FM", Icons.Filled.Terminal),
    DesktopModuleSpec(DesktopModuleId.BACKUP, "Back-UP", "App & data backup", Icons.Filled.Archive),
    DesktopModuleSpec(DesktopModuleId.KIEBOARD, "Kieboard", "IME with extra keys", Icons.Filled.Keyboard),
    DesktopModuleSpec(DesktopModuleId.EDITOR, "Note", "Root text editor", Icons.Filled.EditNote),
    DesktopModuleSpec(DesktopModuleId.FILE_MANAGER, "File Manager", "Dual-pane storage", Icons.Filled.FolderOpen),
    DesktopModuleSpec(DesktopModuleId.FE_BINARY, "FE Binary", "CLI tools & scripts", Icons.Filled.Memory),
    DesktopModuleSpec(DesktopModuleId.CPU, "CPU", "Governor & freq tuner", Icons.Filled.DeveloperBoard),
    DesktopModuleSpec(DesktopModuleId.ZRAM, "zRAM", "Swap size & compression", Icons.Filled.SdStorage),
    DesktopModuleSpec(DesktopModuleId.GPU, "GPU", "Clock & power level", Icons.Filled.GraphicEq),
    DesktopModuleSpec(DesktopModuleId.IO_NET, "I/O & TCP", "Scheduler & network", Icons.Filled.Storage),
    DesktopModuleSpec(DesktopModuleId.BATTERY, "Battery", "Power & charging", Icons.Filled.BatteryChargingFull),
    DesktopModuleSpec(DesktopModuleId.THERMAL_KCAL, "Thermal & KCAL", "SoC & display color", Icons.Filled.Thermostat),
    DesktopModuleSpec(DesktopModuleId.SYSTEM_PROPS, "System Props", "getprop & resetprop", Icons.Filled.Tune),
    DesktopModuleSpec(DesktopModuleId.DEV_OPTIONS, "Dev Options", "Stealth system debug", Icons.Filled.DeveloperMode),
    DesktopModuleSpec(DesktopModuleId.IDENTITY, "Identity", "Kernel uname spoofer", Icons.Filled.Badge, requiresLimitless = true),
    DesktopModuleSpec(DesktopModuleId.SOC, "S-OC", "Kernel power level", Icons.Filled.Speed, requiresLimitless = true),
    DesktopModuleSpec(DesktopModuleId.WEAVE, "Weave", "About linex Project", Icons.Filled.Info)
)

enum class WindowDisplayMode {
    FLOATING,
    MAXIMIZED,
    MINIMIZED
}

data class FloatingWindowState(
    val spec: DesktopModuleSpec,
    val mode: WindowDisplayMode = WindowDisplayMode.FLOATING,
    val offsetX: Float = 24f,
    val offsetY: Float = 88f,
    val widthDp: Float = 340f,
    val heightDp: Float = 500f,
    val zOrder: Long = System.nanoTime()
)

data class InstalledAppEntry(
    val label: String,
    val packageName: String,
    val activityName: String?,
    val icon: Drawable,
    val isSystemApp: Boolean,
    val isEnabled: Boolean
)

object RootLauncherHelper {
    fun isLimitlessKernelSupported(): Boolean {
        return File("/sys/module/limitless/parameters").exists()
    }

    suspend fun loadInstalledApps(context: Context): List<InstalledAppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val flags = PackageManager.MATCH_DISABLED_COMPONENTS or PackageManager.MATCH_ALL
        val resolveInfos = runCatching { pm.queryIntentActivities(launcherIntent, flags) }.getOrDefault(emptyList())

        val seenPackages = HashSet<String>()
        val result = ArrayList<InstalledAppEntry>(resolveInfos.size)

        for (ri in resolveInfos) {
            val ai = ri.activityInfo?.applicationInfo ?: continue
            val pkg = ai.packageName ?: continue
            if (pkg == context.packageName) continue
            if (!seenPackages.add(pkg)) continue

            val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
            val icon = runCatching { ri.loadIcon(pm) }.getOrElse { pm.defaultActivityIcon }
            val isSys = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val enabled = ai.enabled && runCatching {
                val state = pm.getApplicationEnabledSetting(pkg)
                state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT ||
                    state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            }.getOrDefault(true)

            result.add(
                InstalledAppEntry(
                    label = label,
                    packageName = pkg,
                    activityName = ri.activityInfo?.name,
                    icon = icon,
                    isSystemApp = isSys,
                    isEnabled = enabled
                )
            )
        }
        result.sortedBy { it.label.lowercase() }
    }

    fun launchApp(context: Context, app: InstalledAppEntry): Boolean {
        return runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                ?: Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    setPackage(app.packageName)
                    if (!app.activityName.isNullOrBlank()) {
                        setClassName(app.packageName, app.activityName)
                    }
                }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(context: Context, packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    suspend fun runRootCommand(cmd: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val process = ProcessBuilder("su", "-c", cmd)
                .redirectErrorStream(true)
                .start()
            process.waitFor() == 0
        }.getOrDefault(false)
    }

    suspend fun toggleFreezeApp(packageName: String, currentlyEnabled: Boolean): Boolean {
        val action = if (currentlyEnabled) "pm disable-user --user 0 $packageName" else "pm enable $packageName"
        return runRootCommand(action)
    }

    suspend fun forceStopApp(packageName: String): Boolean {
        return runRootCommand("am force-stop $packageName")
    }

    suspend fun clearAppCache(packageName: String): Boolean {
        return runRootCommand("rm -rf /data/data/$packageName/cache/* /sdcard/Android/data/$packageName/cache/*")
    }
}
