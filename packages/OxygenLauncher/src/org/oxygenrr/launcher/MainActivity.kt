package org.oxygenrr.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.os.Bundle
import android.os.PowerManager
import android.os.UserHandle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var store: LauncherStore
    private var launcherApps: LauncherApps? = null

    private var apps by mutableStateOf<List<AppEntry>>(emptyList())
    private var config by mutableStateOf(LauncherConfig())
    private var telemetry by mutableStateOf(SystemTelemetry(0f, 8f, 100, 30f, false))
    private var nowMillis by mutableLongStateOf(System.currentTimeMillis())
    private var drawerOpen by mutableStateOf(false)
    private var autoFocusSearch by mutableStateOf(false)
    private var isPowerSaveMode by mutableStateOf(false)

    private val powerSaveReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val pm = getSystemService(PowerManager::class.java)
            isPowerSaveMode = pm?.isPowerSaveMode == true
            telemetry = SystemBridge.readTelemetry(this@MainActivity)
            nowMillis = System.currentTimeMillis()
            if (isPowerSaveMode && config.autoDummyOnPowerSave) {
                drawerOpen = false
                autoFocusSearch = false
            }
        }
    }

    private val appsCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) = reloadAppsAsync()
        override fun onPackageAdded(packageName: String?, user: UserHandle?) = reloadAppsAsync()
        override fun onPackageChanged(packageName: String?, user: UserHandle?) = reloadAppsAsync()
        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = reloadAppsAsync()
        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = reloadAppsAsync()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        store = LauncherStore(this)
        config = store.load()
        telemetry = SystemBridge.readTelemetry(this)
        isPowerSaveMode = getSystemService(PowerManager::class.java)?.isPowerSaveMode == true

        launcherApps = getSystemService(LauncherApps::class.java)
        launcherApps?.registerCallback(appsCallback)
        registerReceiver(
            powerSaveReceiver,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            Context.RECEIVER_NOT_EXPORTED,
        )

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (drawerOpen) {
                        drawerOpen = false
                        autoFocusSearch = false
                    }
                }
            },
        )

        val scheme = darkColorScheme(
            primary = OxygenPalette.OnePlusRed,
            onPrimary = Color.White,
            background = Color.Transparent,
            surface = OxygenPalette.PitchBlack,
            onSurface = Color.White,
        )

        setContent {
            MaterialTheme(colorScheme = scheme) {
                LaunchedEffect(Unit) {
                    val loaded = withContext(Dispatchers.IO) { SystemBridge.loadApps(this@MainActivity) }
                    apps = loaded
                    if (config.dockPackages.isEmpty() || config.homePackages.isEmpty() || config.dummyPackages.isEmpty()) {
                        val dock = if (config.dockPackages.isEmpty()) SystemBridge.buildDefaultDock(loaded) else config.dockPackages
                        val home = if (config.homePackages.isEmpty()) SystemBridge.buildDefaultHome(loaded, dock) else config.homePackages
                        val dummy = if (config.dummyPackages.isEmpty()) SystemBridge.buildDefaultDummyApps(loaded) else config.dummyPackages
                        val updated = config.copy(dockPackages = dock, homePackages = home, dummyPackages = dummy)
                        config = updated
                        store.save(updated)
                    }
                }

                val dummyActive = (isPowerSaveMode && config.autoDummyOnPowerSave) || config.manualDummyMode

                // Update clock & telemetry cleanly while foregrounded (slower cadence in Dummy Mode)
                LaunchedEffect(dummyActive) {
                    while (true) {
                        nowMillis = System.currentTimeMillis()
                        telemetry = SystemBridge.readTelemetry(this@MainActivity)
                        delay(if (dummyActive) 60_000L else 15_000L)
                    }
                }

                OxygenLauncherRoot(
                    apps = apps,
                    config = config,
                    telemetry = telemetry,
                    nowMillis = nowMillis,
                    drawerOpen = drawerOpen,
                    autoFocusSearch = autoFocusSearch,
                    isPowerSaveMode = isPowerSaveMode,
                    onSetDrawerOpen = { open, focus ->
                        if (open) {
                            telemetry = SystemBridge.readTelemetry(this@MainActivity)
                        }
                        drawerOpen = open
                        autoFocusSearch = focus
                    },
                    onUpdateConfig = { updated ->
                        config = updated
                        store.save(updated)
                    },
                    onLaunchApp = { app -> SystemBridge.launchApp(this@MainActivity, app) },
                    onExpandNotifications = { SystemBridge.expandNotificationShade(this@MainActivity) },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        nowMillis = System.currentTimeMillis()
        telemetry = SystemBridge.readTelemetry(this)
        isPowerSaveMode = getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pressing Home returns cleanly to home screen
        drawerOpen = false
        autoFocusSearch = false
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(powerSaveReceiver) }
        runCatching { launcherApps?.unregisterCallback(appsCallback) }
        super.onDestroy()
    }

    private fun reloadAppsAsync() {
        Thread {
            val loaded = SystemBridge.loadApps(this)
            runOnUiThread { apps = loaded }
        }.start()
    }
}
