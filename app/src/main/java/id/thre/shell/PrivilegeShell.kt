package id.thre.shell

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import rikka.shizuku.Shizuku

enum class PrivilegeMode {
    ROOT,
    SHIZUKU_ROOT,
    SHIZUKU_ADB,
    NORMAL
}

data class ShellResult(
    val exitCode: Int,
    val output: String,
    val mode: PrivilegeMode
) {
    val isSuccess: Boolean get() = exitCode == 0
}

object PrivilegeShell {

    private var appContext: Context? = null
    @Volatile private var rootCached: Boolean? = null
    @Volatile private var shizukuService: IShellService? = null
    @Volatile private var serviceLatch: CountDownLatch? = null

    private var userServiceArgs: Shizuku.UserServiceArgs? = null

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        if (hasShizukuPermission()) {
            bindShizukuServiceAsync()
        }
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shizukuService = null
    }

    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        if (grantResult == PackageManager.PERMISSION_GRANTED) {
            bindShizukuServiceAsync()
        }
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            shizukuService = IShellService.Stub.asInterface(service)
            serviceLatch?.countDown()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shizukuService = null
        }
    }

    fun init(context: Context) {
        if (appContext != null) return
        val appCtx = context.applicationContext
        appContext = appCtx
        userServiceArgs = Shizuku.UserServiceArgs(
            ComponentName(appCtx.packageName, ShizukuShellService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("shizuku_shell")
            .debuggable(false)
            .version(1)

        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionResultListener)
    }

    fun release() {
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        runCatching {
            userServiceArgs?.let { Shizuku.unbindUserService(it, serviceConnection, true) }
        }
        shizukuService = null
    }

    fun isRootAvailable(forceRecheck: Boolean = false): Boolean {
        if (!forceRecheck && rootCached != null) return rootCached == true
        val ok = runCatching {
            val p = ProcessBuilder("su", "-c", "id -u").redirectErrorStream(true).start()
            val out = p.inputStream.bufferedReader().use { it.readText().trim() }
            p.waitFor() == 0 && out == "0"
        }.getOrDefault(false)
        rootCached = ok
        return ok
    }

    fun isShizukuAlive(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun hasShizukuPermission(): Boolean {
        if (!isShizukuAlive()) return false
        return runCatching {
            !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    }

    fun requestShizukuPermission(requestCode: Int = 1001) {
        if (isShizukuAlive() && !hasShizukuPermission()) {
            runCatching { Shizuku.requestPermission(requestCode) }
        }
    }

    fun currentMode(): PrivilegeMode {
        return when {
            isRootAvailable() -> PrivilegeMode.ROOT
            hasShizukuPermission() -> {
                if (runCatching { Shizuku.getUid() == 0 }.getOrDefault(false)) {
                    PrivilegeMode.SHIZUKU_ROOT
                } else {
                    PrivilegeMode.SHIZUKU_ADB
                }
            }
            else -> PrivilegeMode.NORMAL
        }
    }

    private fun bindShizukuServiceAsync() {
        val args = userServiceArgs ?: return
        if (shizukuService != null) return
        runCatching { Shizuku.bindUserService(args, serviceConnection) }
    }

    private fun ensureShizukuService(): IShellService? {
        shizukuService?.let { return it }
        if (!hasShizukuPermission()) return null
        val args = userServiceArgs ?: return null
        val latch = CountDownLatch(1)
        serviceLatch = latch
        runCatching { Shizuku.bindUserService(args, serviceConnection) }
        latch.await(3, TimeUnit.SECONDS)
        return shizukuService
    }

    fun exec(cmd: String, allowNormalFallback: Boolean = false): ShellResult {
        // 1. Prioritas Root (su)
        if (isRootAvailable()) {
            return runLocalProcess(arrayOf("su", "-c", cmd), PrivilegeMode.ROOT)
        }

        // 2. Fallback Shizuku
        val service = ensureShizukuService()
        if (service != null) {
            val mode = currentMode()
            return runCatching {
                val bundle = service.exec(cmd)
                ShellResult(
                    exitCode = bundle.getInt("code", -1),
                    output = bundle.getString("out").orEmpty(),
                    mode = mode
                )
            }.getOrElse {
                ShellResult(-1, it.message.orEmpty(), mode)
            }
        }

        // 3. Fallback normal shell (jika diizinkan)
        return if (allowNormalFallback) {
            runLocalProcess(arrayOf("sh", "-c", cmd), PrivilegeMode.NORMAL)
        } else {
            ShellResult(-1, "Root or Shizuku access required", PrivilegeMode.NORMAL)
        }
    }

    fun execCmd(cmd: String, allowNormalFallback: Boolean = false): Boolean =
        exec(cmd, allowNormalFallback).isSuccess

    fun execOut(cmd: String, allowNormalFallback: Boolean = false): String? {
        val res = exec(cmd, allowNormalFallback)
        return if (res.isSuccess) res.output else null
    }

    private fun runLocalProcess(args: Array<String>, mode: PrivilegeMode): ShellResult {
        var p: Process? = null
        return try {
            p = ProcessBuilder(*args).redirectErrorStream(true).start()
            val out = p.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val code = p.waitFor()
            ShellResult(code, out, mode)
        } catch (e: Exception) {
            ShellResult(-1, e.message.orEmpty(), mode)
        } finally {
            p?.destroy()
        }
    }
}
