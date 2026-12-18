package org.oxygenrr.launcher

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.BatteryManager
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.Locale

data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val user: UserHandle,
    val icon: ImageBitmap?,
    val monochromeIcon: ImageBitmap? = null,
    val foregroundIcon: ImageBitmap? = null,
) {
    val key: String get() = "$packageName/$activityName"
    val sortKey: String get() = label.lowercase(Locale.getDefault())
    val sectionChar: Char
        get() {
            val c = label.trim().firstOrNull()?.uppercaseChar() ?: '#'
            return if (c in 'A'..'Z') c else '#'
        }
}

data class SystemTelemetry(
    val usedRamGb: Float,
    val totalRamGb: Float,
    val batteryPct: Int,
    val batteryTempC: Float,
    val isCharging: Boolean,
) {
    val ramRatio: Float get() = if (totalRamGb > 0f) (usedRamGb / totalRamGb).coerceIn(0f, 1f) else 0f
    val batteryRatio: Float get() = (batteryPct / 100f).coerceIn(0f, 1f)
}

data class LauncherConfig(
    val gridColumns: Int = 4,
    val obsidianIcons: Boolean = true,
    val showLabels: Boolean = true,
    val showHomeClock: Boolean = true,
    val showShelfTelemetry: Boolean = true,
    val instantAnimations: Boolean = true,
    val autoDummyOnPowerSave: Boolean = true,
    val manualDummyMode: Boolean = false,
    val homePackages: List<String> = emptyList(),
    val dockPackages: List<String> = emptyList(),
    val dummyPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
)

class LauncherStore(context: Context) {
    private val prefs = context.getSharedPreferences("oxygenrr_launcher_prefs", Context.MODE_PRIVATE)

    fun load(): LauncherConfig {
        val homeRaw = prefs.getString("home_pkgs", null)
        val dockRaw = prefs.getString("dock_pkgs", null)
        val dummyRaw = prefs.getString("dummy_pkgs", null)
        val hiddenSet = prefs.getStringSet("hidden_pkgs", emptySet()) ?: emptySet()
        return LauncherConfig(
            gridColumns = prefs.getInt("grid_cols", 4).coerceIn(4, 5),
            obsidianIcons = prefs.getBoolean("obsidian_icons", true),
            showLabels = prefs.getBoolean("show_labels", true),
            showHomeClock = prefs.getBoolean("show_home_clock", true),
            showShelfTelemetry = prefs.getBoolean("show_shelf_telemetry", true),
            instantAnimations = prefs.getBoolean("instant_anim", true),
            autoDummyOnPowerSave = prefs.getBoolean("auto_dummy_power_save", true),
            manualDummyMode = prefs.getBoolean("manual_dummy_mode", false),
            homePackages = homeRaw?.split("|")?.filter { it.isNotBlank() } ?: emptyList(),
            dockPackages = dockRaw?.split("|")?.filter { it.isNotBlank() } ?: emptyList(),
            dummyPackages = dummyRaw?.split("|")?.filter { it.isNotBlank() } ?: emptyList(),
            hiddenPackages = hiddenSet.toSet(),
        )
    }

    fun save(cfg: LauncherConfig) {
        prefs.edit()
            .putInt("grid_cols", cfg.gridColumns)
            .putBoolean("obsidian_icons", cfg.obsidianIcons)
            .putBoolean("show_labels", cfg.showLabels)
            .putBoolean("show_home_clock", cfg.showHomeClock)
            .putBoolean("show_shelf_telemetry", cfg.showShelfTelemetry)
            .putBoolean("instant_anim", cfg.instantAnimations)
            .putBoolean("auto_dummy_power_save", cfg.autoDummyOnPowerSave)
            .putBoolean("manual_dummy_mode", cfg.manualDummyMode)
            .putString("home_pkgs", cfg.homePackages.joinToString("|"))
            .putString("dock_pkgs", cfg.dockPackages.joinToString("|"))
            .putString("dummy_pkgs", cfg.dummyPackages.joinToString("|"))
            .putStringSet("hidden_pkgs", cfg.hiddenPackages)
            .apply()
    }
}

object SystemBridge {
    fun loadApps(context: Context): List<AppEntry> {
        val la = context.getSystemService(LauncherApps::class.java) ?: return emptyList()
        val user = Process.myUserHandle()
        val list: List<LauncherActivityInfo> = la.getActivityList(null, user)
        val selfPkg = context.packageName
        return list
            .filter { it.componentName.packageName != selfPkg }
            .map { info ->
                val pkg = info.componentName.packageName
                val hasVector = hasCustomVectorGlyph(pkg)
                // Skip heavy multi-layer bitmap allocations for bespoke vector apps; use lean 80px for others
                val raw = if (!hasVector) runCatching { info.getIcon(0) }.getOrNull() else null
                val badged = runCatching { info.getBadgedIcon(0) }.getOrNull() ?: raw
                val adaptive = raw as? AdaptiveIconDrawable ?: badged as? AdaptiveIconDrawable
                val mono = if (!hasVector) adaptive?.monochrome?.toAdaptiveLayerBitmap(80) else null
                val fg = if (!hasVector && mono == null) adaptive?.foreground?.toAdaptiveLayerBitmap(80) else null
                val fallbackIcon = if (!hasVector && mono == null && fg == null) badged?.toImageBitmap(80) else badged?.toImageBitmap(64)
                AppEntry(
                    packageName = pkg,
                    activityName = info.componentName.className,
                    label = info.label?.toString() ?: pkg,
                    user = info.user,
                    icon = fallbackIcon,
                    monochromeIcon = mono,
                    foregroundIcon = fg,
                )
            }
            .sortedBy { it.sortKey }
    }

    fun buildDefaultDock(apps: List<AppEntry>): List<String> {
        val candidates = listOf(
            listOf("com.android.dialer", "com.google.android.dialer"),
            listOf("com.android.messaging", "com.google.android.apps.messaging", "com.whatsapp"),
            listOf("org.lineageos.aperture", "com.android.camera2", "com.samsung.android.scan3d"),
            listOf("org.lineageos.jelly", "com.android.chrome", "org.mozilla.firefox"),
        )
        val byPkg = apps.associateBy { it.packageName }
        val chosen = mutableListOf<String>()
        for (group in candidates) {
            val found = group.firstOrNull { byPkg.containsKey(it) }
            if (found != null) chosen.add(found)
        }
        for (app in apps) {
            if (chosen.size >= 4) break
            if (app.packageName !in chosen) chosen.add(app.packageName)
        }
        return chosen.take(4)
    }

    fun buildDefaultHome(apps: List<AppEntry>, dock: List<String>): List<String> {
        val preferred = listOf(
            "com.android.settings",
            "com.whatsapp",
            "com.android.vending",
            "com.android.deskclock",
            "org.lineageos.glimpse",
            "com.google.android.apps.photos",
            "com.android.documentsui",
            "org.lineageos.twelve",
            "com.android.calculator2",
            "org.lineageos.etar",
            "org.lineageos.recorder",
            "com.android.contacts",
        )
        val byPkg = apps.associateBy { it.packageName }
        val chosen = mutableListOf<String>()
        for (p in preferred) {
            if (byPkg.containsKey(p) && p !in dock && p !in chosen) {
                chosen.add(p)
            }
            if (chosen.size >= 8) break
        }
        for (app in apps) {
            if (chosen.size >= 8) break
            if (app.packageName !in dock && app.packageName !in chosen) {
                chosen.add(app.packageName)
            }
        }
        return chosen
    }

    fun buildDefaultDummyApps(apps: List<AppEntry>): List<String> {
        val candidates = listOf(
            listOf("com.android.dialer", "com.google.android.dialer"),
            listOf("com.android.messaging", "com.google.android.apps.messaging"),
            listOf("com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger"),
            listOf("org.lineageos.aperture", "com.android.camera2", "com.samsung.android.scan3d"),
            listOf("org.lineageos.jelly", "com.android.chrome", "org.mozilla.firefox"),
            listOf("com.android.settings"),
        )
        val byPkg = apps.associateBy { it.packageName }
        val chosen = mutableListOf<String>()
        for (group in candidates) {
            val found = group.firstOrNull { byPkg.containsKey(it) }
            if (found != null && found !in chosen) chosen.add(found)
        }
        val extra = listOf("com.android.deskclock", "com.android.contacts", "com.android.calculator2")
        for (p in extra) {
            if (chosen.size >= 6) break
            if (byPkg.containsKey(p) && p !in chosen) chosen.add(p)
        }
        for (app in apps) {
            if (chosen.size >= 6) break
            if (app.packageName !in chosen) chosen.add(app.packageName)
        }
        return chosen.take(6)
    }

    fun openBatterySaverSettings(context: Context) {
        val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun launchApp(context: Context, app: AppEntry) {
        val la = context.getSystemService(LauncherApps::class.java)
        val comp = ComponentName(app.packageName, app.activityName)
        runCatching {
            la?.startMainActivity(comp, app.user, null, null)
        }.onFailure {
            val fallback = context.packageManager.getLaunchIntentForPackage(app.packageName)
            if (fallback != null) {
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
            }
        }
    }

    fun getAppShortcuts(context: Context, app: AppEntry): List<ShortcutInfo> {
        val la = context.getSystemService(LauncherApps::class.java) ?: return emptyList()
        if (!la.hasShortcutHostPermission()) return emptyList()
        return runCatching {
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(app.packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
                )
            }
            la.getShortcuts(query, app.user)?.take(4) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun launchShortcut(context: Context, shortcut: ShortcutInfo) {
        val la = context.getSystemService(LauncherApps::class.java) ?: return
        runCatching { la.startShortcut(shortcut, null, null) }
    }

    fun openAppInfo(context: Context, app: AppEntry) {
        val la = context.getSystemService(LauncherApps::class.java)
        val comp = ComponentName(app.packageName, app.activityName)
        runCatching {
            la?.startAppDetailsActivity(comp, app.user, null, null)
        }.onFailure {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", app.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun requestUninstall(context: Context, packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun expandNotificationShade(context: Context) {
        runCatching {
            val sbm = context.getSystemService("statusbar") ?: return
            val cls = Class.forName("android.app.StatusBarManager")
            cls.getMethod("expandNotificationsPanel").invoke(sbm)
        }
    }

    fun openWallpaperPicker(context: Context) {
        val intent = Intent(Intent.ACTION_SET_WALLPAPER).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Duvar Kağıdı")) }
    }

    fun readTelemetry(context: Context): SystemTelemetry {
        var totalGb = 0f
        var usedGb = 0f
        runCatching {
            var memTotalKb = 0L
            var memAvailKb = 0L
            java.io.File("/proc/meminfo").forEachLine { line ->
                when {
                    line.startsWith("MemTotal:") -> memTotalKb = line.split(Regex("\\s+")).getOrNull(1)?.toLongOrNull() ?: 0L
                    line.startsWith("MemAvailable:") -> memAvailKb = line.split(Regex("\\s+")).getOrNull(1)?.toLongOrNull() ?: 0L
                }
            }
            if (memTotalKb > 0L) {
                totalGb = memTotalKb / (1024f * 1024f)
                usedGb = (memTotalKb - memAvailKb).coerceAtLeast(0L) / (1024f * 1024f)
            }
        }
        if (totalGb <= 0f) {
            val am = context.getSystemService(ActivityManager::class.java)
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            totalGb = memInfo.totalMem / (1024f * 1024f * 1024f)
            usedGb = (memInfo.totalMem - memInfo.availMem).coerceAtLeast(0L) / (1024f * 1024f * 1024f)
        }

        val batt = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batt?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batt?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 0
        val tempTenths = batt?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val status = batt?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        return SystemTelemetry(
            usedRamGb = usedGb,
            totalRamGb = totalGb,
            batteryPct = pct,
            batteryTempC = tempTenths / 10f,
            isCharging = charging,
        )
    }

    private fun Drawable.toAdaptiveLayerBitmap(sizePx: Int): ImageBitmap? {
        return runCatching {
            val copy = constantState?.newDrawable()?.mutate() ?: this
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            // Adaptive icon layers use 108dp canvas with 72dp safe zone (18dp bleed each side)
            val bleed = (sizePx * 0.22f).toInt()
            copy.setBounds(-bleed, -bleed, sizePx + bleed, sizePx + bleed)
            copy.draw(canvas)
            bmp.asImageBitmap()
        }.getOrNull()
    }

    private fun Drawable.toImageBitmap(sizePx: Int): ImageBitmap {
        if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
            return bitmap.asImageBitmap()
        }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, sizePx, sizePx)
        draw(canvas)
        return bmp.asImageBitmap()
    }
}
