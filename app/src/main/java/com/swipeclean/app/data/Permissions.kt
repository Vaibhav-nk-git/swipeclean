package com.swipeclean.app.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.net.toUri

data class PermissionState(
    val hasAllFilesAccess: Boolean,
    val hasPartialVisualAccess: Boolean,
)

object Permissions {
    fun check(context: Context): PermissionState {
        return PermissionState(
            hasAllFilesAccess = Environment.isExternalStorageManager(),
            hasPartialVisualAccess = isPartialVisualAccess(context),
        )
    }

    /**
     * Detects Android 14+ "Select photos and videos" partial access:
     * READ_MEDIA_VISUAL_USER_SELECTED is granted while full image/video read permissions are denied.
     */
    fun isPartialVisualAccess(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return false
        val selectedGranted = isGranted(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        val imagesGranted = isGranted(context, Manifest.permission.READ_MEDIA_IMAGES)
        val videosGranted = isGranted(context, Manifest.permission.READ_MEDIA_VIDEO)
        return selectedGranted && (!imagesGranted || !videosGranted)
    }

    fun runtimeMediaPermissions(): Array<String> {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
            )
            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    fun allFilesSettingsIntent(context: Context): Intent {
        val packageIntent = Intent(
            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
            "package:${context.packageName}".toUri(),
        )
        return if (packageIntent.resolveActivity(context.packageManager) != null) {
            packageIntent
        } else {
            Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
        }
    }

    fun appDetailsSettingsIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            "package:${context.packageName}".toUri(),
        )
    }

    private fun isGranted(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
    }
}
