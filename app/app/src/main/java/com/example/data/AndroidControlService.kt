package com.example.data

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings

data class QuickAppTarget(
    val id: String,
    val label: String,
    val category: String,
    val packageName: String?,
    val fallbackUrl: String?,
    val intentAction: String?,
)

data class DeviceTelemetry(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val hasFlashlight: Boolean,
)

class AndroidControlService(private val context: Context) {
    val quickApps: List<QuickAppTarget> = listOf(
        QuickAppTarget("youtube", "YouTube", "Media", "com.google.android.youtube", "https://www.youtube.com", null),
        QuickAppTarget("chrome", "Chrome", "Browser", "com.android.chrome", "https://www.google.com", null),
        QuickAppTarget("gallery", "Photos / Gallery", "Media", "com.google.android.apps.photos", null, Intent.ACTION_VIEW),
        QuickAppTarget("maps", "Google Maps", "Navigation", "com.google.android.apps.maps", "https://maps.google.com", null),
        QuickAppTarget("gmail", "Gmail", "Communication", "com.google.android.gm", null, null),
        QuickAppTarget("calendar", "Calendar", "Productivity", "com.google.android.calendar", null, null),
        QuickAppTarget("spotify", "Spotify", "Audio", "com.spotify.music", null, null),
        QuickAppTarget("settings", "Phone Settings", "System", null, null, Settings.ACTION_SETTINGS),
        QuickAppTarget("wifi", "Wi-Fi Settings", "System", null, null, Settings.ACTION_WIFI_SETTINGS),
        QuickAppTarget("bluetooth", "Bluetooth Settings", "System", null, null, Settings.ACTION_BLUETOOTH_SETTINGS),
        QuickAppTarget("accessibility", "Accessibility Settings", "Automation", null, null, Settings.ACTION_ACCESSIBILITY_SETTINGS),
        QuickAppTarget("notifications", "Notification Settings", "System", null, null, Settings.ACTION_APP_NOTIFICATION_SETTINGS),
    )

    fun readTelemetry(): DeviceTelemetry {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val pct = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        val charging = batteryManager?.isCharging ?: false
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        val hasFlash = try {
            cameraManager?.cameraIdList?.any { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: false
        } catch (_: Exception) {
            false
        }
        return DeviceTelemetry(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            batteryPercent = pct,
            isCharging = charging,
            hasFlashlight = hasFlash,
        )
    }

    fun launchTarget(target: QuickAppTarget): Result<String> {
        return try {
            val pm = context.packageManager
            if (target.packageName != null) {
                val launchIntent = pm.getLaunchIntentForPackage(target.packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launchIntent)
                    return Result.success("Opened ${target.label}.")
                }
            }
            if (target.intentAction != null) {
                val intent = if (target.intentAction == Settings.ACTION_APP_NOTIFICATION_SETTINGS) {
                    Intent(target.intentAction).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    }
                } else {
                    Intent(target.intentAction)
                }
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (target.id == "gallery") {
                    intent.type = "image/*"
                }
                context.startActivity(intent)
                return Result.success("Launched ${target.label}.")
            }
            if (target.fallbackUrl != null) {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(target.fallbackUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
                return Result.success("${target.label} app not installed; opened in browser.")
            }
            Result.failure(IllegalStateException("${target.label} is not installed on this device."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openUrl(url: String): Result<String> {
        return try {
            val safeUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success("Opened $safeUrl")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun setFlashlight(enabled: Boolean): Result<String> {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                ?: return Result.failure(IllegalStateException("Camera service unavailable."))
            val torchCameraId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return Result.failure(IllegalStateException("No flashlight hardware detected on this device."))
            cm.setTorchMode(torchCameraId, enabled)
            Result.success(if (enabled) "Flashlight turned ON." else "Flashlight turned OFF.")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
