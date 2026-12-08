package id.thre.apps

import android.content.Context
import java.io.File
import java.io.FileOutputStream

object HostBinManager {
    private const val HOST_BIN_DIR = "host_bin"
    private const val ASSET_BIN_DIR = "bin"

    /**
     * Mengecek apakah binary sudah siap di filesDir/host_bin/<binName>.
     * Jika belum ada (atau ukurannya 0), otomatis mengekstrak dari assets/bin/<binName>
     * dan menyetel izin executable (0755).
     */
    fun ensureHostBinary(context: Context, binName: String): File? {
        val binDir = File(context.filesDir, HOST_BIN_DIR).apply { mkdirs() }
        val targetFile = File(binDir, binName)

        if (targetFile.exists() && targetFile.length() > 0L) {
            if (!targetFile.canExecute()) {
                targetFile.setExecutable(true, false)
            }
            return targetFile
        }

        return runCatching {
            val tmpFile = File(binDir, "$binName.tmp")
            context.assets.open("$ASSET_BIN_DIR/$binName").use { input ->
                FileOutputStream(tmpFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }
            targetFile.setReadable(true, false)
            targetFile.setExecutable(true, false)
            targetFile
        }.getOrNull()
    }
}
