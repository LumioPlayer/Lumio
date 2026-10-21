package org.lumio.core.platform.storage

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.lumio.core.model.media.MediaItem
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

sealed interface FileOperationResult {
    data class Success(val message: String? = null) : FileOperationResult
    data class RequiresConsent(val intentSenderRequest: androidx.activity.result.IntentSenderRequest) : FileOperationResult
    data class Error(val message: String) : FileOperationResult
}

object FileOperationsHelper {

    suspend fun renameMediaFile(
        context: Context,
        item: MediaItem,
        newNameWithoutExtension: String,
    ): FileOperationResult = withContext(Dispatchers.IO) {
        try {
            val path = item.path.ifBlank { item.uri.removePrefix("file://") }
            val sourceFile = if (path.isNotBlank() && path.startsWith("/")) File(path) else null
            val ext = sourceFile?.extension ?: item.title.substringAfterLast('.', "")
            val newFileName = if (ext.isNotBlank()) "$newNameWithoutExtension.$ext" else newNameWithoutExtension

            // First, locate the MediaStore content URI
            val mediaStoreUri = if (item.uri.startsWith("content://")) {
                Uri.parse(item.uri)
            } else if (path.isNotBlank()) {
                FileDeletionHelper.findMediaStoreUri(context, path)
            } else null

            // If we have a MediaStore URI, attempt rename via ContentResolver
            if (mediaStoreUri != null) {
                try {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, newFileName)
                        put(MediaStore.MediaColumns.TITLE, newNameWithoutExtension)
                    }
                    val rows = context.contentResolver.update(mediaStoreUri, values, null, null)
                    if (rows > 0) {
                        if (sourceFile?.parentFile != null) {
                            val newTarget = File(sourceFile.parentFile, newFileName)
                            MediaScannerConnection.scanFile(context, arrayOf(newTarget.absolutePath), null, null)
                        }
                        return@withContext FileOperationResult.Success("Renamed successfully")
                    }
                } catch (sec: android.app.RecoverableSecurityException) {
                    val request = androidx.activity.result.IntentSenderRequest.Builder(sec.userAction.actionIntent.intentSender).build()
                    return@withContext FileOperationResult.RequiresConsent(request)
                } catch (sec: SecurityException) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        try {
                            val pendingIntent = MediaStore.createWriteRequest(context.contentResolver, listOf(mediaStoreUri))
                            val request = androidx.activity.result.IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                            return@withContext FileOperationResult.RequiresConsent(request)
                        } catch (_: Exception) {}
                    }
                } catch (_: Exception) {}
            }

            // Fallback: Direct java.io.File rename
            if (sourceFile != null && sourceFile.exists()) {
                val parent = sourceFile.parentFile ?: return@withContext FileOperationResult.Error("Parent folder missing")
                val targetFile = File(parent, newFileName)
                if (targetFile.exists() && targetFile.absolutePath != sourceFile.absolutePath) {
                    return@withContext FileOperationResult.Error("A file with this name already exists")
                }
                val renamed = sourceFile.renameTo(targetFile)
                if (renamed) {
                    MediaScannerConnection.scanFile(context, arrayOf(targetFile.absolutePath, sourceFile.absolutePath), null, null)
                    return@withContext FileOperationResult.Success("Renamed successfully")
                }
            }

            // If Android R+ and we reached here without permission
            if (mediaStoreUri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    val pendingIntent = MediaStore.createWriteRequest(context.contentResolver, listOf(mediaStoreUri))
                    val request = androidx.activity.result.IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                    return@withContext FileOperationResult.RequiresConsent(request)
                } catch (e: Exception) {
                    return@withContext FileOperationResult.Error(e.message ?: "Permission required to rename file")
                }
            }

            FileOperationResult.Error("Could not rename file")
        } catch (e: Exception) {
            FileOperationResult.Error(e.message ?: "Rename failed")
        }
    }

    suspend fun copyMediaFiles(
        context: Context,
        items: List<MediaItem>,
        targetDirectoryPath: String,
    ): FileOperationResult = withContext(Dispatchers.IO) {
        try {
            val targetDir = File(targetDirectoryPath)
            if (!targetDir.exists()) {
                targetDir.mkdirs()
            }
            val copiedPaths = mutableListOf<String>()

            for (item in items) {
                val path = item.path.ifBlank { item.uri.removePrefix("file://") }
                val srcFile = File(path)
                val fileName = srcFile.name.ifBlank { "${item.title}.mp4" }
                var destFile = File(targetDir, fileName)

                // Avoid collision
                if (destFile.exists()) {
                    val nameWithoutExt = destFile.nameWithoutExtension
                    val ext = destFile.extension
                    var counter = 1
                    while (destFile.exists()) {
                        destFile = File(targetDir, "$nameWithoutExt ($counter).$ext")
                        counter++
                    }
                }

                if (srcFile.exists()) {
                    FileInputStream(srcFile).use { input ->
                        FileOutputStream(destFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                } else if (item.uri.startsWith("content://")) {
                    context.contentResolver.openInputStream(Uri.parse(item.uri))?.use { input ->
                        FileOutputStream(destFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                }
                copiedPaths.add(destFile.absolutePath)
            }

            if (copiedPaths.isNotEmpty()) {
                MediaScannerConnection.scanFile(context, copiedPaths.toTypedArray(), null, null)
            }
            FileOperationResult.Success("Copied ${items.size} file(s)")
        } catch (e: Exception) {
            FileOperationResult.Error(e.message ?: "Copy operation failed")
        }
    }

    suspend fun moveMediaFiles(
        context: Context,
        items: List<MediaItem>,
        targetDirectoryPath: String,
    ): FileOperationResult = withContext(Dispatchers.IO) {
        try {
            val targetDir = File(targetDirectoryPath)
            if (!targetDir.exists()) {
                targetDir.mkdirs()
            }
            val movedPaths = mutableListOf<String>()

            for (item in items) {
                val path = item.path.ifBlank { item.uri.removePrefix("file://") }
                val srcFile = File(path)
                val fileName = srcFile.name.ifBlank { "${item.title}.mp4" }
                var destFile = File(targetDir, fileName)

                if (destFile.exists() && destFile.absolutePath != srcFile.absolutePath) {
                    val nameWithoutExt = destFile.nameWithoutExtension
                    val ext = destFile.extension
                    var counter = 1
                    while (destFile.exists()) {
                        destFile = File(targetDir, "$nameWithoutExt ($counter).$ext")
                        counter++
                    }
                }

                val movedDirect = srcFile.exists() && srcFile.renameTo(destFile)
                if (!movedDirect) {
                    // Fallback to copy + delete
                    if (srcFile.exists()) {
                        FileInputStream(srcFile).use { input ->
                            FileOutputStream(destFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                        srcFile.delete()
                    }
                }
                movedPaths.add(destFile.absolutePath)
            }

            if (movedPaths.isNotEmpty()) {
                MediaScannerConnection.scanFile(context, movedPaths.toTypedArray(), null, null)
            }
            FileOperationResult.Success("Moved ${items.size} file(s)")
        } catch (e: Exception) {
            FileOperationResult.Error(e.message ?: "Move operation failed")
        }
    }

    fun openMediaWith(context: Context, item: MediaItem) {
        try {
            val path = item.path.ifBlank { item.uri.removePrefix("file://") }
            val uri = if (item.uri.startsWith("content://")) {
                Uri.parse(item.uri)
            } else if (path.isNotBlank() && path.startsWith("/")) {
                try {
                    androidx.core.content.FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        File(path),
                    )
                } catch (_: Exception) {
                    Uri.fromFile(File(path))
                }
            } else {
                Uri.parse(item.uri)
            }

            val mime = item.mimeType.ifBlank {
                if (item.isAudio) "audio/*" else "video/*"
            }

            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(android.content.Intent.createChooser(intent, "Open with...").apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (e: Exception) {
            android.widget.Toast.makeText(context, "Cannot open file with external app", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
}
