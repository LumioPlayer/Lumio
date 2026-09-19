package org.lumio.core.platform.storage

import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.lumio.core.logging.LumioLog
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID

object VaultStorageHelper {
    private const val TAG = "VaultStorageHelper"

    fun getVaultDirectory(context: Context): File {
        val baseDir = context.getExternalFilesDir(null) ?: context.filesDir
        val vaultDir = File(baseDir, ".vault")
        if (!vaultDir.exists()) {
            vaultDir.mkdirs()
        }
        val noMedia = File(vaultDir, ".nomedia")
        if (!noMedia.exists()) {
            try {
                noMedia.createNewFile()
            } catch (e: Exception) {
                LumioLog.w(TAG, "Failed to create .nomedia file in vault", e)
            }
        }
        return vaultDir
    }

    suspend fun moveToVault(
        context: Context,
        sourcePath: String,
        sourceUri: String? = null,
    ): String? = withContext(Dispatchers.IO) {
        try {
            val vaultDir = getVaultDirectory(context)
            val sourceFile = File(sourcePath)
            val fileName = if (sourceFile.name.isNotBlank()) sourceFile.name else "media_${System.currentTimeMillis()}"
            val destFile = File(vaultDir, "${UUID.randomUUID()}_$fileName")

            var moved = false
            if (sourceFile.exists()) {
                // Fast-path: Same partition atomic rename takes < 5ms with zero duplicate space
                moved = sourceFile.renameTo(destFile)
            }

            if (!moved) {
                // Fallback: NIO stream transfer
                var copied = false
                if (sourceFile.exists()) {
                    FileInputStream(sourceFile).channel.use { srcChannel ->
                        FileOutputStream(destFile).channel.use { dstChannel ->
                            srcChannel.transferTo(0, srcChannel.size(), dstChannel)
                            copied = true
                        }
                    }
                } else if (!sourceUri.isNullOrBlank()) {
                    val uri = Uri.parse(sourceUri)
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(destFile).use { output ->
                            input.copyTo(output)
                            copied = true
                        }
                    }
                }

                if (copied && destFile.exists() && destFile.length() > 0L) {
                    moved = true
                    // Delete public source file
                    FileDeletionHelper.deleteFile(context, sourceUri ?: "", sourcePath)
                } else {
                    if (destFile.exists()) destFile.delete()
                    return@withContext null
                }
            } else {
                // Remove from MediaStore if atomic rename succeeded
                if (!sourceUri.isNullOrBlank()) {
                    try {
                        context.contentResolver.delete(Uri.parse(sourceUri), null, null)
                    } catch (_: Exception) {}
                }
            }

            destFile.absolutePath
        } catch (e: Exception) {
            LumioLog.e(TAG, "Failed to move file to vault: $sourcePath", e)
            null
        }
    }

    suspend fun restoreFromVault(
        context: Context,
        vaultPath: String,
        originalPath: String? = null,
        isAudio: Boolean = false,
    ): String? = withContext(Dispatchers.IO) {
        try {
            val vaultFile = File(vaultPath)
            if (!vaultFile.exists()) {
                LumioLog.w(TAG, "Vault file does not exist: $vaultPath")
                return@withContext null
            }

            val rawName = vaultFile.name
            val cleanName = if (rawName.contains('_')) rawName.substringAfter('_') else rawName

            val targetFile: File = if (!originalPath.isNullOrBlank()) {
                val orig = File(originalPath)
                orig.parentFile?.mkdirs()
                orig
            } else {
                val publicDir = if (isAudio) {
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                } else {
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
                }
                publicDir.mkdirs()
                File(publicDir, cleanName)
            }

            var moved = vaultFile.renameTo(targetFile)
            if (!moved) {
                FileInputStream(vaultFile).channel.use { srcChannel ->
                    FileOutputStream(targetFile).channel.use { dstChannel ->
                        srcChannel.transferTo(0, srcChannel.size(), dstChannel)
                    }
                }
                if (targetFile.exists() && targetFile.length() > 0L) {
                    vaultFile.delete()
                    moved = true
                }
            }

            if (moved) {
                // Notify Android MediaStore so other apps immediately discover the restored file
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(targetFile.absolutePath),
                    null,
                    null,
                )
                targetFile.absolutePath
            } else {
                null
            }
        } catch (e: Exception) {
            LumioLog.e(TAG, "Failed to restore file from vault: $vaultPath", e)
            null
        }
    }

    suspend fun deleteFromVault(vaultPath: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val file = File(vaultPath)
            if (file.exists()) {
                file.delete()
            } else {
                true
            }
        } catch (e: Exception) {
            LumioLog.e(TAG, "Failed to delete vault file: $vaultPath", e)
            false
        }
    }
}
