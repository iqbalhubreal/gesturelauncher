package com.example.gesturelauncher

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast

enum class Screen { Home, Drawer, Settings }

data class AppInfo(val label: String, val pkg: String)

enum class GestureType(val label: String, val defaultAction: String) {
    SWIPE_UP("Swipe up", "drawer"),
    SWIPE_DOWN("Swipe down", "notifications"),
    SWIPE_LEFT("Swipe left", "none"),
    SWIPE_RIGHT("Swipe right", "none"),
    DOUBLE_TAP("Double tap", "flashlight"),
    LONG_PRESS("Long press", "settings"),
}

/** Action ids: none, drawer, settings, notifications, flashlight, or "app:<package>" */
val ACTION_OPTIONS = listOf(
    "none" to "Do nothing",
    "drawer" to "App drawer",
    "notifications" to "Notification shade",
    "flashlight" to "Toggle flashlight",
    "settings" to "Launcher settings",
)

fun describe(action: String, apps: List<AppInfo>): String = when {
    action.startsWith("app:") -> {
        val pkg = action.removePrefix("app:")
        "Open " + (apps.firstOrNull { it.pkg == pkg }?.label ?: pkg)
    }
    else -> ACTION_OPTIONS.firstOrNull { it.first == action }?.second ?: "Do nothing"
}

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("gestures", Context.MODE_PRIVATE)
    fun get(g: GestureType): String = sp.getString(g.name, g.defaultAction) ?: g.defaultAction
    fun set(g: GestureType, value: String) = sp.edit().putString(g.name, value).apply()
}

fun loadApps(context: Context): List<AppInfo> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .filter { it.activityInfo.packageName != context.packageName }
        .map { AppInfo(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
        .distinctBy { it.pkg }
        .sortedBy { it.label.lowercase() }
}

class ActionRunner(
    private val context: Context,
    private val openDrawer: () -> Unit,
    private val openSettings: () -> Unit,
) {
    fun run(action: String) {
        when {
            action == "drawer" -> openDrawer()
            action == "settings" -> openSettings()
            action == "flashlight" -> toggleFlashlight()
            action == "notifications" -> expandNotifications()
            action.startsWith("app:") -> launchApp(action.removePrefix("app:"))
        }
    }

    fun launchApp(pkg: String) {
        val intent = context.packageManager.getLaunchIntentForPackage(pkg)
        if (intent == null) {
            toast("App not found")
            return
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openAppInfo(pkg: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    private fun toggleFlashlight() {
        try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = cm.cameraIdList.firstOrNull {
                cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (id == null) {
                toast("No flashlight found")
                return
            }
            torchOn = !torchOn
            cm.setTorchMode(id, torchOn)
        } catch (e: Exception) {
            toast("Flashlight unavailable")
        }
    }

    @Suppress("PrivateApi")
    private fun expandNotifications() {
        try {
            val service = context.getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager")
                .getMethod("expandNotificationsPanel")
                .invoke(service)
        } catch (e: Exception) {
            toast("Notification shade not supported on this device")
        }
    }

    private fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    companion object {
        private var torchOn = false
    }
}
