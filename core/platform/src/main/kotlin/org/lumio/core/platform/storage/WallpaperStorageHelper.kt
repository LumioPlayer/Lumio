package org.lumio.core.platform.storage

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object WallpaperStorageHelper {

    fun saveWallpaperImage(context: Context, sourceUri: Uri): String? {
        return runCatching {
            val wallpaperDir = File(context.filesDir, "wallpaper").apply { mkdirs() }
            val destFile = File(wallpaperDir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            // Clean up any older wallpaper files
            wallpaperDir.listFiles()?.forEach { file ->
                if (file.name != destFile.name) {
                    file.delete()
                }
            }
            Uri.fromFile(destFile).toString()
        }.getOrNull()
    }

    fun saveWallpaperBytes(context: Context, bytes: ByteArray): String? {
        return runCatching {
            val wallpaperDir = File(context.filesDir, "wallpaper").apply { mkdirs() }
            val destFile = File(wallpaperDir, "imported_wallpaper_${System.currentTimeMillis()}.webp")
            FileOutputStream(destFile).use { output ->
                output.write(bytes)
            }
            Uri.fromFile(destFile).toString()
        }.getOrNull()
    }

    fun saveCustomAvatar(context: Context, sourceUri: Uri): String? {
        return runCatching {
            val avatarDir = File(context.filesDir, "avatar").apply { mkdirs() }
            val destFile = File(avatarDir, "custom_avatar_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            avatarDir.listFiles()?.forEach { file ->
                if (file.name != destFile.name) {
                    file.delete()
                }
            }
            Uri.fromFile(destFile).toString()
        }.getOrNull()
    }

    fun saveCustomCover(context: Context, sourceUri: Uri): String? {
        return runCatching {
            val coverDir = File(context.filesDir, "cover").apply { mkdirs() }
            val destFile = File(coverDir, "custom_cover_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            coverDir.listFiles()?.forEach { file ->
                if (file.name != destFile.name) {
                    file.delete()
                }
            }
            Uri.fromFile(destFile).toString()
        }.getOrNull()
    }
}
