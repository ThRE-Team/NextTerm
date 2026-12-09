package id.thre.shell

import android.os.Bundle
import androidx.annotation.Keep
import kotlin.system.exitProcess

@Keep
class ShizukuShellService : IShellService.Stub() {

    override fun exec(cmd: String): Bundle {
        val result = Bundle()
        var proc: Process? = null
        return try {
            proc = ProcessBuilder("sh", "-c", cmd)
                .redirectErrorStream(true)
                .start()
            val output = proc.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val code = proc.waitFor()
            result.putInt("code", code)
            result.putString("out", output)
            result
        } catch (e: Exception) {
            result.putInt("code", -1)
            result.putString("out", e.message ?: "Shizuku exec error")
            result
        } finally {
            proc?.destroy()
        }
    }

    override fun destroy() {
        exitProcess(0)
    }
}
