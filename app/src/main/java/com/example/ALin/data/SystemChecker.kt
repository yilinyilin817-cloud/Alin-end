package com.example.ALin.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.StatFs
import androidx.core.content.ContextCompat

sealed class SpaceCheckResult {
    data class Sufficient(val availableBytes: Long) : SpaceCheckResult()
    data class Insufficient(val requiredBytes: Long, val availableBytes: Long) : SpaceCheckResult()
    data object NoAccess : SpaceCheckResult()
}

sealed class PermissionCheckResult {
    data object Granted : PermissionCheckResult()
    data object Denied : PermissionCheckResult()
}

class SystemChecker(private val context: Context) {

    fun checkStorageSpace(requiredBytes: Long): SpaceCheckResult {
        val path = context.getExternalFilesDir(null) ?: return SpaceCheckResult.NoAccess
        val stat = StatFs(path.path)
        val availableBytes = stat.availableBlocksLong * stat.blockSizeLong

        return if (availableBytes > requiredBytes) {
            SpaceCheckResult.Sufficient(availableBytes)
        } else {
            SpaceCheckResult.Insufficient(requiredBytes, availableBytes)
        }
    }

    fun checkNotificationPermission(): PermissionCheckResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            return if (granted) PermissionCheckResult.Granted else PermissionCheckResult.Denied
        }
        return PermissionCheckResult.Granted
    }
}
