package id.thre.limitless

import android.content.Context
import android.os.Build
import androidx.core.content.edit
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object LimitlessSocEngine {
    const val PATH_SOC_LEVEL = "/sys/module/limitless/parameters/thre_oc_level"
    private const val SERVICE_D_DIR = "/data/adb/service.d"
    private const val BOOT_SCRIPT_PATH = "/data/adb/service.d/limitless_soc.sh"

    private const val PREF_NAME = "limitless_addon_prefs"
    private const val KEY_SOC_APPLY_BOOT = "soc_apply_on_boot"
    private const val KEY_SOC_SAVED_LEVEL = "soc_saved_level"

    data class SocProfile(
        val level: Int,
        val name: String,
        val subtitle: String,
        val isOverclock: Boolean = level > 0,
        val isUnderclock: Boolean = level < 0
    )

    data class SocState(
        val supported: Boolean,
        val currentLevel: Int?,
        val currentProfile: SocProfile?,
        val lastKernelLog: String,
        val applyOnBoot: Boolean = false,
        val savedBootLevel: Int? = null
    )

    val presets: List<SocProfile> = listOf(
        SocProfile(level = 4, name = "Prime", subtitle = "2.95 GHz"),
        SocProfile(level = 3, name = "Velocity", subtitle = "2.92 GHz"),
        SocProfile(level = 2, name = "Swift", subtitle = "2.88 GHz"),
        SocProfile(level = 1, name = "Lite", subtitle = "2.84 GHz"),
        SocProfile(level = 0, name = "Default", subtitle = "Stock Clock"),
        SocProfile(level = -1, name = "Eco", subtitle = "Balanced"),
        SocProfile(level = -2, name = "Chill", subtitle = "Power Saver"),
        SocProfile(level = -3, name = "Void", subtitle = "Force Saver")
    )

    fun resolveProfile(level: Int): SocProfile =
        presets.firstOrNull { it.level == level }
            ?: SocProfile(level = level, name = "Custom ($level)", subtitle = "Level $level")

    private fun getPrefs(context: Context) =
        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            context.applicationContext.createDeviceProtectedStorageContext()
        } else {
            context.applicationContext
        }).getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isApplyOnBootEnabled(context: Context): Boolean =
        getPrefs(context).getBoolean(KEY_SOC_APPLY_BOOT, false)

    fun getSavedBootLevel(context: Context): Int? {
        val sp = getPrefs(context)
        return if (sp.contains(KEY_SOC_SAVED_LEVEL)) sp.getInt(KEY_SOC_SAVED_LEVEL, 0) else null
    }

    private fun shellQuote(value: String): String =
        "'" + value.replace("'", "'\\''") + "'"

    private fun execRootScript(script: String): Result<String> = runCatching {
        val proc = ProcessBuilder("su", "-c", "sh")
            .redirectErrorStream(true)
            .start()
        proc.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(script)
            writer.newLine()
            writer.write("exit\n")
            writer.flush()
        }
        val out = proc.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val exitCode = proc.waitFor()
        if (exitCode != 0) {
            error(out.trim().ifBlank { "Root command failed (exit=$exitCode)" })
        }
        out.trim()
    }

    suspend fun loadSocState(context: Context): SocState = withContext(Dispatchers.IO) {
        val directFile = File(PATH_SOC_LEVEL)
        val rawValue = if (directFile.exists() && directFile.canRead()) {
            runCatching { directFile.readText(Charsets.UTF_8).trim() }.getOrNull()
        } else {
            execRootScript("[ -e ${shellQuote(PATH_SOC_LEVEL)} ] && cat ${shellQuote(PATH_SOC_LEVEL)}").getOrNull()
        }

        val level = rawValue?.toIntOrNull()
        val supported = level != null || directFile.exists() ||
            execRootScript("[ -e ${shellQuote(PATH_SOC_LEVEL)} ] && echo 1").getOrDefault("") == "1"

        val dmesgLine = if (supported) {
            execRootScript("dmesg | grep 'Limitless' | grep -v 'avc:' | tail -n 1").getOrDefault("")
        } else {
            ""
        }

        SocState(
            supported = supported,
            currentLevel = level,
            currentProfile = level?.let(::resolveProfile),
            lastKernelLog = dmesgLine,
            applyOnBoot = isApplyOnBootEnabled(context),
            savedBootLevel = getSavedBootLevel(context)
        )
    }

    suspend fun applySocLevel(context: Context, level: Int): Result<String> = withContext(Dispatchers.IO) {
        if (level !in -3..4) {
            return@withContext Result.failure(IllegalArgumentException("Unsupported S-OC level: $level"))
        }
        val cmd = buildString {
            appendLine("if [ ! -e ${shellQuote(PATH_SOC_LEVEL)} ]; then")
            appendLine("  echo \"Limitless S-OC node not found\" >&2")
            appendLine("  exit 1")
            appendLine("fi")
            appendLine("printf %s ${shellQuote(level.toString())} > ${shellQuote(PATH_SOC_LEVEL)} || exit 1")
            appendLine("dmesg | grep 'Limitless' | grep -v 'avc:' | tail -n 1")
        }

        execRootScript(cmd).onSuccess {
            val sp = getPrefs(context)
            sp.edit { putInt(KEY_SOC_SAVED_LEVEL, level) }
            if (sp.getBoolean(KEY_SOC_APPLY_BOOT, false)) {
                syncBootScript(enabled = true, level = level)
            }
        }
    }

    suspend fun setApplyOnBoot(
        context: Context,
        enabled: Boolean,
        targetLevel: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (targetLevel !in -3..4) {
            return@withContext Result.failure(IllegalArgumentException("Invalid S-OC level: $targetLevel"))
        }
        syncBootScript(enabled = enabled, level = targetLevel).onSuccess {
            getPrefs(context).edit {
                putBoolean(KEY_SOC_APPLY_BOOT, enabled)
                putInt(KEY_SOC_SAVED_LEVEL, targetLevel)
            }
        }
    }

    private fun syncBootScript(enabled: Boolean, level: Int): Result<Unit> {
        if (!enabled) {
            return execRootScript("rm -f ${shellQuote(BOOT_SCRIPT_PATH)}").map { Unit }
        }

        val scriptContent = buildString {
            appendLine("#!/system/bin/sh")
            appendLine("# Auto-generated by NextTerm - Limitless S-OC")
            appendLine("while [ \"\$(getprop sys.boot_completed)\" != \"1\" ]; do")
            appendLine("  sleep 1")
            appendLine("done")
            appendLine("if [ -e ${shellQuote(PATH_SOC_LEVEL)} ]; then")
            appendLine("  printf %s ${shellQuote(level.toString())} > ${shellQuote(PATH_SOC_LEVEL)}")
            appendLine("fi")
        }

        val cmd = buildString {
            appendLine("if [ -d ${shellQuote("/data/adb")} ]; then")
            appendLine("  mkdir -p ${shellQuote(SERVICE_D_DIR)}")
            appendLine("  printf '%s' ${shellQuote(scriptContent)} > ${shellQuote(BOOT_SCRIPT_PATH)}")
            appendLine("  chmod 0755 ${shellQuote(BOOT_SCRIPT_PATH)}")
            appendLine("  chown 0:0 ${shellQuote(BOOT_SCRIPT_PATH)}")
            appendLine("fi")
        }

        return execRootScript(cmd).map { Unit }
    }
}
