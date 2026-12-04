package id.thre.limitless

import android.content.Context
import android.os.Build
import androidx.core.content.edit
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object LimitlessIdentityEngine {
    private const val PARAM_DIR = "/sys/module/limitless/parameters"
    private const val SERVICE_D_DIR = "/data/adb/service.d"
    private const val BOOT_SCRIPT_PATH = "/data/adb/service.d/limitless_identity.sh"

    private const val PREF_NAME = "limitless_addon_prefs"
    private const val KEY_ID_APPLY_BOOT = "identity_apply_on_boot"
    private const val KEY_ID_KERNEL = "identity_kernel_name"
    private const val KEY_ID_USER = "identity_user_name"
    private const val KEY_ID_HOST = "identity_host_name"
    private const val KEY_ID_COMPILER = "identity_compiler"
    private const val KEY_ID_BUILD_DATE = "identity_build_date"

    data class IdentityState(
        val moduleAvailable: Boolean,
        val kernelName: String,
        val userName: String,
        val hostName: String,
        val compiler: String,
        val buildDate: String,
        val applyOnBoot: Boolean = false
    )

    private fun getPrefs(context: Context) =
        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            context.applicationContext.createDeviceProtectedStorageContext()
        } else {
            context.applicationContext
        }).getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isApplyOnBootEnabled(context: Context): Boolean =
        getPrefs(context).getBoolean(KEY_ID_APPLY_BOOT, false)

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
        val output = proc.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val exitCode = proc.waitFor()
        if (exitCode != 0) {
            error(output.trim().ifBlank { "Root command failed (exit=$exitCode)" })
        }
        output.trim()
    }

    private fun readParam(name: String): String {
        val path = "$PARAM_DIR/$name"
        val direct = runCatching {
            val f = File(path)
            if (f.exists() && f.canRead()) f.readText(Charsets.UTF_8).trim() else null
        }.getOrNull()
        if (direct != null) return direct

        return execRootScript("cat ${shellQuote(path)} 2>/dev/null")
            .getOrDefault("")
    }

    suspend fun loadIdentity(context: Context): IdentityState = withContext(Dispatchers.IO) {
        val moduleExists = File(PARAM_DIR).exists() ||
            execRootScript("[ -d ${shellQuote(PARAM_DIR)} ] && echo ok").getOrDefault("") == "ok"

        IdentityState(
            moduleAvailable = moduleExists,
            kernelName = readParam("thre_kernel_name"),
            userName = readParam("thre_user_name"),
            hostName = readParam("thre_host_name"),
            compiler = readParam("thre_compiler"),
            buildDate = readParam("thre_build_date"),
            applyOnBoot = isApplyOnBootEnabled(context)
        )
    }

    suspend fun applyIdentity(
        context: Context,
        kernelName: String,
        userName: String,
        hostName: String,
        compiler: String,
        buildDate: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val pairs = listOf(
            "thre_kernel_name" to kernelName,
            "thre_user_name" to userName,
            "thre_host_name" to hostName,
            "thre_compiler" to compiler,
            "thre_build_date" to buildDate
        ).filter { it.second.isNotEmpty() }

        if (pairs.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("No identity fields provided"))
        }

        val script = buildString {
            for ((param, value) in pairs) {
                val target = shellQuote("$PARAM_DIR/$param")
                val safeVal = shellQuote(value)
                appendLine("printf %s $safeVal > $target")
            }
        }

        execRootScript(script).map { Unit }.onSuccess {
            val sp = getPrefs(context)
            sp.edit {
                putString(KEY_ID_KERNEL, kernelName)
                putString(KEY_ID_USER, userName)
                putString(KEY_ID_HOST, hostName)
                putString(KEY_ID_COMPILER, compiler)
                putString(KEY_ID_BUILD_DATE, buildDate)
            }
            if (sp.getBoolean(KEY_ID_APPLY_BOOT, false)) {
                syncBootScript(
                    enabled = true,
                    kernelName = kernelName,
                    userName = userName,
                    hostName = hostName,
                    compiler = compiler,
                    buildDate = buildDate
                )
            }
        }
    }

    suspend fun resetToBaseline(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        val params = listOf(
            "thre_kernel_name" to "default_kernel_name",
            "thre_user_name" to "default_user_name",
            "thre_host_name" to "default_host_name",
            "thre_compiler" to "default_compiler",
            "thre_build_date" to "default_build_date"
        )
        val script = buildString {
            for ((targetParam, defaultParam) in params) {
                val target = shellQuote("$PARAM_DIR/$targetParam")
                val src = shellQuote("$PARAM_DIR/$defaultParam")
                appendLine("if [ -r $src ]; then printf %s \"\$(cat $src)\" > $target; fi")
            }
        }
        execRootScript(script).map { Unit }.onSuccess {
            getPrefs(context).edit {
                putBoolean(KEY_ID_APPLY_BOOT, false)
                remove(KEY_ID_KERNEL)
                remove(KEY_ID_USER)
                remove(KEY_ID_HOST)
                remove(KEY_ID_COMPILER)
                remove(KEY_ID_BUILD_DATE)
            }
            syncBootScript(enabled = false)
        }
    }

    suspend fun applyGkiPreset(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        val script = buildString {
            appendLine("printf %s ${shellQuote("4.19.325-Limitless+")} > ${shellQuote("$PARAM_DIR/thre_kernel_name")}")
            appendLine("if [ -r ${shellQuote("$PARAM_DIR/default_user_name")} ]; then printf %s \"\$(cat ${shellQuote("$PARAM_DIR/default_user_name")})\" > ${shellQuote("$PARAM_DIR/thre_user_name")}; fi")
            appendLine("if [ -r ${shellQuote("$PARAM_DIR/default_host_name")} ]; then printf %s \"\$(cat ${shellQuote("$PARAM_DIR/default_host_name")})\" > ${shellQuote("$PARAM_DIR/thre_host_name")}; fi")
            appendLine("if [ -r ${shellQuote("$PARAM_DIR/default_compiler")} ]; then printf %s \"\$(cat ${shellQuote("$PARAM_DIR/default_compiler")})\" > ${shellQuote("$PARAM_DIR/thre_compiler")}; fi")
            appendLine("printf '%s' \"#1 SMP PREEMPT \$(date)\" > ${shellQuote("$PARAM_DIR/thre_build_date")}")
        }
        execRootScript(script).map { Unit }.onSuccess {
            val curKernel = readParam("thre_kernel_name")
            val curUser = readParam("thre_user_name")
            val curHost = readParam("thre_host_name")
            val curComp = readParam("thre_compiler")
            val curDate = readParam("thre_build_date")

            val sp = getPrefs(context)
            sp.edit {
                putString(KEY_ID_KERNEL, curKernel)
                putString(KEY_ID_USER, curUser)
                putString(KEY_ID_HOST, curHost)
                putString(KEY_ID_COMPILER, curComp)
                putString(KEY_ID_BUILD_DATE, curDate)
            }
            if (sp.getBoolean(KEY_ID_APPLY_BOOT, false)) {
                syncBootScript(
                    enabled = true,
                    kernelName = curKernel,
                    userName = curUser,
                    hostName = curHost,
                    compiler = curComp,
                    buildDate = curDate
                )
            }
        }
    }

    suspend fun setApplyOnBoot(
        context: Context,
        enabled: Boolean,
        kernelName: String,
        userName: String,
        hostName: String,
        compiler: String,
        buildDate: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        syncBootScript(
            enabled = enabled,
            kernelName = kernelName,
            userName = userName,
            hostName = hostName,
            compiler = compiler,
            buildDate = buildDate
        ).onSuccess {
            getPrefs(context).edit {
                putBoolean(KEY_ID_APPLY_BOOT, enabled)
                if (enabled) {
                    putString(KEY_ID_KERNEL, kernelName)
                    putString(KEY_ID_USER, userName)
                    putString(KEY_ID_HOST, hostName)
                    putString(KEY_ID_COMPILER, compiler)
                    putString(KEY_ID_BUILD_DATE, buildDate)
                }
            }
        }
    }

    private fun syncBootScript(
        enabled: Boolean,
        kernelName: String = "",
        userName: String = "",
        hostName: String = "",
        compiler: String = "",
        buildDate: String = ""
    ): Result<Unit> {
        if (!enabled) {
            return execRootScript("rm -f ${shellQuote(BOOT_SCRIPT_PATH)}").map { Unit }
        }

        val scriptContent = buildString {
            appendLine("#!/system/bin/sh")
            appendLine("# Auto-generated by NextTerm - Limitless Identity")
            appendLine("while [ \"\$(getprop sys.boot_completed)\" != \"1\" ]; do")
            appendLine("  sleep 1")
            appendLine("done")
            appendLine("if [ -d ${shellQuote(PARAM_DIR)} ]; then")
            if (kernelName.isNotEmpty()) {
                appendLine("  printf %s ${shellQuote(kernelName)} > ${shellQuote("$PARAM_DIR/thre_kernel_name")}")
            }
            if (userName.isNotEmpty()) {
                appendLine("  printf %s ${shellQuote(userName)} > ${shellQuote("$PARAM_DIR/thre_user_name")}")
            }
            if (hostName.isNotEmpty()) {
                appendLine("  printf %s ${shellQuote(hostName)} > ${shellQuote("$PARAM_DIR/thre_host_name")}")
            }
            if (compiler.isNotEmpty()) {
                appendLine("  printf %s ${shellQuote(compiler)} > ${shellQuote("$PARAM_DIR/thre_compiler")}")
            }
            if (buildDate.isNotEmpty()) {
                appendLine("  printf %s ${shellQuote(buildDate)} > ${shellQuote("$PARAM_DIR/thre_build_date")}")
            }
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
