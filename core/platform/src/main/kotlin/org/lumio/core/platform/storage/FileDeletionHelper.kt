package org.lumio.core.platform.storage

import android.app.RecoverableSecurityException
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.activity.result.IntentSenderRequest
import java.io.File

sealed interface DeletionResult {
    data object Success : DeletionResult
    data class RequiresConsent(val intentSenderRequest: IntentSenderRequest) : DeletionResult
    data class Error(val message: String) : DeletionResult
}

object FileDeletionHelper {

    fun deleteFile(
        context: Context,
        uriString: String,
        path: String? = null,
    ): DeletionResult {
        val resolver: ContentResolver = context.contentResolver
        var uri = if (uriString.isNotBlank()) Uri.parse(uriString) else null

        // If URI is file scheme or missing, or not a content URI, try finding MediaStore content URI
        val effectivePath = path?.removePrefix("file://") ?: if (uri?.scheme == "file") uri?.path else null

        if (uri == null || uri.scheme != ContentResolver.SCHEME_CONTENT) {
            if (!effectivePath.isNullOrBlank()) {
                val mediaStoreUri = findMediaStoreUri(context, effectivePath)
                if (mediaStoreUri != null) {
                    uri = mediaStoreUri
                }
            }
        }

        // Case 1: SAF Document URI (e.g. content://...documents...)
        if (uri != null && DocumentsContract.isDocumentUri(context, uri)) {
            return try {
                val deleted = DocumentsContract.deleteDocument(resolver, uri)
                if (deleted) DeletionResult.Success else DeletionResult.Error("Could not delete SAF document")
            } catch (e: Exception) {
                DeletionResult.Error(e.message ?: "Failed to delete SAF document")
            }
        }

        // Case 2: MediaStore Content URI (content://media/external/video/media/123)
        if (uri != null && uri.scheme == ContentResolver.SCHEME_CONTENT) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    val pendingIntent = MediaStore.createDeleteRequest(resolver, listOf(uri))
                    val request = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                    return DeletionResult.RequiresConsent(request)
                } catch (e: Exception) {
                    return DeletionResult.Error(e.message ?: "Failed to create delete request")
                }
            } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
                try {
                    val rows = resolver.delete(uri, null, null)
                    return if (rows > 0) DeletionResult.Success else DeletionResult.Error("File not found in MediaStore")
                } catch (securityEx: RecoverableSecurityException) {
                    val intentSender = securityEx.userAction.actionIntent.intentSender
                    val request = IntentSenderRequest.Builder(intentSender).build()
                    return DeletionResult.RequiresConsent(request)
                } catch (e: Exception) {
                    return DeletionResult.Error(e.message ?: "Failed to delete MediaStore item")
                }
            } else {
                return try {
                    val rows = resolver.delete(uri, null, null)
                    if (rows > 0) DeletionResult.Success else DeletionResult.Error("File not found in MediaStore")
                } catch (e: Exception) {
                    DeletionResult.Error(e.message ?: "Failed to delete item")
                }
            }
        }

        // Case 3: Raw filesystem path fallback
        if (!effectivePath.isNullOrBlank()) {
            val file = File(effectivePath)
            return try {
                if (file.exists() && file.delete()) {
                    DeletionResult.Success
                } else {
                    DeletionResult.Error("Could not delete file from filesystem")
                }
            } catch (e: Exception) {
                DeletionResult.Error(e.message ?: "Filesystem delete failed")
            }
        }

        return DeletionResult.Error("Invalid URI or path")
    }

    fun deleteMultipleFiles(
        context: Context,
        uris: List<Uri>,
    ): DeletionResult {
        if (uris.isEmpty()) return DeletionResult.Success
        val resolver = context.contentResolver

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val contentUris = uris.filter { it.scheme == ContentResolver.SCHEME_CONTENT }
            if (contentUris.isNotEmpty()) {
                try {
                    val pendingIntent = MediaStore.createDeleteRequest(resolver, contentUris)
                    val request = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                    return DeletionResult.RequiresConsent(request)
                } catch (e: Exception) {
                    return DeletionResult.Error(e.message ?: "Failed to create bulk delete request")
                }
            }
        }

        // Fallback for pre-Android 11 or non-content URIs
        var failureCount = 0
        for (u in uris) {
            val res = deleteFile(context, u.toString())
            if (res !is DeletionResult.Success) {
                failureCount++
            }
        }
        return if (failureCount == 0) DeletionResult.Success else DeletionResult.Error("Failed to delete $failureCount items")
    }

    fun deleteMultipleMediaItems(
        context: Context,
        items: List<Pair<String, String?>>,
    ): DeletionResult {
        if (items.isEmpty()) return DeletionResult.Success
        val resolvedUris = mutableListOf<Uri>()
        for ((uriStr, path) in items) {
            var uri = if (uriStr.isNotBlank()) Uri.parse(uriStr) else null
            val effectivePath = path?.removePrefix("file://") ?: if (uri?.scheme == "file") uri?.path else null
            if (uri == null || uri.scheme != ContentResolver.SCHEME_CONTENT) {
                if (!effectivePath.isNullOrBlank()) {
                    val mediaStoreUri = findMediaStoreUri(context, effectivePath)
                    if (mediaStoreUri != null) {
                        uri = mediaStoreUri
                    }
                }
            }
            if (uri != null) {
                resolvedUris.add(uri)
            } else if (!effectivePath.isNullOrBlank()) {
                try {
                    val f = File(effectivePath)
                    if (f.exists()) f.delete()
                } catch (_: Exception) {}
            }
        }
        return deleteMultipleFiles(context, resolvedUris)
    }

    fun findMediaStoreUri(context: Context, filePath: String): Uri? {
        val resolver = context.contentResolver
        val tables = listOf(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            MediaStore.Files.getContentUri("external"),
        )
        for (tableUri in tables) {
            try {
                resolver.query(
                    tableUri,
                    arrayOf(MediaStore.MediaColumns._ID),
                    "${MediaStore.MediaColumns.DATA} = ?",
                    arrayOf(filePath),
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                        val id = cursor.getLong(idIndex)
                        return ContentUris.withAppendedId(tableUri, id)
                    }
                }
            } catch (_: Exception) {
            }
        }
        return null
    }
}
