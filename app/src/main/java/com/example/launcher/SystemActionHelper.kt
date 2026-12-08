package com.example.launcher

import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.app.admin.DevicePolicyManager
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.example.domain.model.AppShortcutItem
import com.example.domain.model.SearchProvider
import java.io.File
import java.net.URLEncoder

object SystemActionHelper {

    fun isDefaultLauncher(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfo = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolveInfo?.activityInfo?.packageName == context.packageName
    }

    fun createDefaultLauncherIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun launchApp(context: Context, packageName: String, activityName: String): Boolean {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        val component = ComponentName(packageName, activityName)
        if (launcherApps != null) {
            val launched = runCatching {
                launcherApps.startMainActivity(component, Process.myUserHandle(), null, null)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                this.component = component
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(context: Context, packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun requestUninstall(context: Context, packageName: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openSystemSettings(context: Context, action: String = Settings.ACTION_SETTINGS): Boolean {
        return runCatching {
            val intent = Intent(action).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
        }
    }

    fun openLiveWallpaperPicker(context: Context): Boolean {
        val liveIntent = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(liveIntent); true }.getOrDefault(false)) {
            return true
        }
        return runCatching {
            val fallback = Intent(Intent.ACTION_SET_WALLPAPER).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(fallback, "Choose Wallpaper").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    fun openWebSearch(context: Context, provider: SearchProvider, query: String): Boolean {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val url = String.format(provider.searchUrlTemplate, encoded)
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun dialPhoneNumber(context: Context, phoneNumber: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phoneNumber)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun messagePhoneNumber(context: Context, phoneNumber: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phoneNumber)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openClockApp(context: Context) {
        val launched = runCatching {
            val intent = Intent("android.intent.action.SHOW_ALARMS").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!launched) {
            openSystemSettings(context, Settings.ACTION_DATE_SETTINGS)
        }
    }

    fun openCalendarApp(context: Context) {
        val launched = runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_CALENDAR)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!launched) {
            openSystemSettings(context, Settings.ACTION_DATE_SETTINGS)
        }
    }

    fun openWeatherApp(context: Context, searchProvider: SearchProvider = SearchProvider.GOOGLE) {
        val weatherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory("android.intent.category.APP_WEATHER")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching { context.startActivity(weatherIntent); true }.getOrDefault(false)
        if (!opened) {
            openWebSearch(context, searchProvider, "weather forecast")
        }
    }

    @SuppressLint("WrongConstant")
    fun expandNotificationsShade(context: Context): Boolean {
        return runCatching {
            val sbService = context.getSystemService("statusbar") ?: return false
            val statusBarManager = Class.forName("android.app.StatusBarManager")
            val method = statusBarManager.getMethod("expandNotificationsPanel")
            method.invoke(sbService)
            true
        }.getOrDefault(false)
    }

    fun isDeviceAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return false
        val admin = ComponentName(context, NovaDeviceAdminReceiver::class.java)
        return dpm.isAdminActive(admin)
    }

    fun createEnableDeviceAdminIntent(context: Context): Intent {
        val admin = ComponentName(context, NovaDeviceAdminReceiver::class.java)
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Optional: Enables Indradhanush Launcher to lock your screen when you double-tap an empty area on the home screen."
            )
        }
    }

    fun disableDeviceAdmin(context: Context) {
        runCatching {
            val dpm = context.getSystemService(DevicePolicyManager::class.java)
            val admin = ComponentName(context, NovaDeviceAdminReceiver::class.java)
            if (dpm?.isAdminActive(admin) == true) {
                dpm.removeActiveAdmin(admin)
            }
        }
    }

    fun lockScreenIfAdminEnabled(context: Context): Boolean {
        val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return false
        val admin = ComponentName(context, NovaDeviceAdminReceiver::class.java)
        if (!dpm.isAdminActive(admin)) return false
        return runCatching {
            dpm.lockNow()
            true
        }.getOrDefault(false)
    }

    fun queryAppShortcuts(context: Context, packageName: String): List<AppShortcutItem> {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return emptyList()
        if (!launcherApps.hasShortcutHostPermission()) return emptyList()
        return runCatching {
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            launcherApps.getShortcuts(query, Process.myUserHandle())
                .orEmpty()
                .take(4)
                .map { shortcut ->
                    AppShortcutItem(
                        id = shortcut.id,
                        packageName = shortcut.`package`,
                        shortLabel = (shortcut.shortLabel ?: shortcut.longLabel ?: shortcut.id).toString()
                    )
                }
        }.getOrDefault(emptyList())
    }

    fun launchAppShortcut(context: Context, shortcut: AppShortcutItem): Boolean {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return false
        if (!launcherApps.hasShortcutHostPermission()) return false
        return runCatching {
            launcherApps.startShortcut(shortcut.packageName, shortcut.id, null, null, Process.myUserHandle())
            true
        }.getOrDefault(false)
    }

    fun copyUriToInternalWallpaper(context: Context, uri: Uri): String? {
        return runCatching {
            val targetFile = File(context.filesDir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
            // Remove older custom wallpaper files
            context.filesDir.listFiles { f -> f.name.startsWith("custom_wallpaper_") }?.forEach { it.delete() }
            context.contentResolver.openInputStream(uri)?.use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            targetFile.absolutePath
        }.getOrNull()
    }

    fun applyDrawableToSystemWallpaper(context: Context, drawableResId: Int): Boolean {
        return runCatching {
            val wm = WallpaperManager.getInstance(context)
            val bitmap = BitmapFactory.decodeResource(context.resources, drawableResId) ?: return false
            wm.setBitmap(bitmap)
            true
        }.getOrDefault(false)
    }
}
