package org.oxygenrr.launcher

import android.content.pm.ShortcutInfo
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OxygenLauncherRoot(
    apps: List<AppEntry>,
    config: LauncherConfig,
    telemetry: SystemTelemetry,
    nowMillis: Long,
    drawerOpen: Boolean,
    autoFocusSearch: Boolean,
    isPowerSaveMode: Boolean,
    onSetDrawerOpen: (Boolean, Boolean) -> Unit,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onExpandNotifications: () -> Unit,
) {
    val context = LocalContext.current
    var selectedApp by remember { mutableStateOf<AppEntry?>(null) }
    var selectedShortcuts by remember { mutableStateOf<List<ShortcutInfo>>(emptyList()) }
    var showSettings by remember { mutableStateOf(false) }

    val appsByPkg = remember(apps) { apps.associateBy { it.packageName } }
    val dockApps = remember(appsByPkg, config.dockPackages) {
        config.dockPackages.mapNotNull { appsByPkg[it] }
    }
    val homeApps = remember(appsByPkg, config.homePackages) {
        config.homePackages.mapNotNull { appsByPkg[it] }
    }
    val dummyApps = remember(appsByPkg, config.dummyPackages) {
        config.dummyPackages.mapNotNull { appsByPkg[it] }
    }

    val dummyActive = (isPowerSaveMode && config.autoDummyOnPowerSave) || config.manualDummyMode
    val animDuration = if (config.instantAnimations) 85 else 170

    Box(modifier = Modifier.fillMaxSize()) {
        if (dummyActive) {
            DummyPhoneModeScreen(
                dummyApps = dummyApps,
                allApps = apps,
                config = config,
                telemetry = telemetry,
                nowMillis = nowMillis,
                isPowerSaveMode = isPowerSaveMode,
                allAppsOpen = drawerOpen,
                onSetAllAppsOpen = { open -> onSetDrawerOpen(open, open) },
                onLaunchApp = { app ->
                    onSetDrawerOpen(false, false)
                    onLaunchApp(app)
                },
                onLongPressApp = { app ->
                    selectedShortcuts = SystemBridge.getAppShortcuts(context, app)
                    selectedApp = app
                },
                onExpandNotifications = onExpandNotifications,
                onOpenSettings = { showSettings = true },
                onOpenBatterySaver = { SystemBridge.openBatterySaverSettings(context) },
                onExitManualDummy = { onUpdateConfig(config.copy(manualDummyMode = false)) },
            )
        } else {
        // HOME SCREEN LAYER (transparent over live AMOLED wallpaper)
        var dragAccum by remember { mutableFloatStateOf(0f) }
        var gestureHandled by remember { mutableStateOf(false) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .combinedClickable(
                    indication = null,
                    interactionSource = null,
                    onClick = {},
                    onLongClick = { showSettings = true },
                )
                .pointerInput(drawerOpen) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            dragAccum = 0f
                            gestureHandled = false
                        },
                        onVerticalDrag = { _, dragAmount ->
                            if (gestureHandled) return@detectVerticalDragGestures
                            dragAccum += dragAmount
                            if (dragAccum < -72f) {
                                gestureHandled = true
                                onSetDrawerOpen(true, false)
                            } else if (dragAccum > 72f) {
                                gestureHandled = true
                                onExpandNotifications()
                            }
                        },
                    )
                }
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            if (config.showHomeClock) {
                Spacer(Modifier.height(22.dp))
                OxygenRedClockHeader(
                    nowMillis = nowMillis,
                    telemetry = telemetry,
                    onLongPress = { showSettings = true },
                )
            }

            Spacer(Modifier.weight(1f))

            // Home Pinned App Grid
            if (homeApps.isNotEmpty()) {
                val cols = config.gridColumns
                val rows = homeApps.chunked(cols)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    rows.forEach { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            for (i in 0 until cols) {
                                val app = rowApps.getOrNull(i)
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (app != null) {
                                        AppTileItem(
                                            app = app,
                                            obsidianIcons = config.obsidianIcons,
                                            showLabel = config.showLabels,
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = {
                                                selectedShortcuts = SystemBridge.getAppShortcuts(context, app)
                                                selectedApp = app
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // Minimalist Search Pill (opens Drawer + keyboard instantly)
            Row(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(10.dp))
                    .background(OxygenPalette.TileObsidian.copy(alpha = 0.88f))
                    .border(1.dp, OxygenPalette.TileBorder, RoundedCornerShape(10.dp))
                    .clickable { onSetDrawerOpen(true, true) }
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(OxygenPalette.OnePlusRed),
                )
                Text(
                    text = "Uygulama ara...",
                    color = OxygenPalette.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            Spacer(Modifier.height(18.dp))

            // Bottom Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                dockApps.forEach { app ->
                    AppTileItem(
                        app = app,
                        obsidianIcons = config.obsidianIcons,
                        showLabel = false,
                        onClick = { onLaunchApp(app) },
                        onLongClick = {
                            selectedShortcuts = SystemBridge.getAppShortcuts(context, app)
                            selectedApp = app
                        },
                    )
                }
            }
        }

        // SHELF & APP DRAWER OVERLAY
        AnimatedVisibility(
            visible = drawerOpen,
            enter = fadeIn(tween(animDuration)) + slideInVertically(tween(animDuration)) { it / 6 },
            exit = fadeOut(tween(animDuration)) + slideOutVertically(tween(animDuration)) { it / 6 },
        ) {
            ShelfAppDrawer(
                apps = apps,
                config = config,
                telemetry = telemetry,
                autoFocusSearch = autoFocusSearch,
                onDismiss = { onSetDrawerOpen(false, false) },
                onOpenSettings = { showSettings = true },
                onLaunchApp = {
                    onSetDrawerOpen(false, false)
                    onLaunchApp(it)
                },
                onLongPressApp = { app ->
                    selectedShortcuts = SystemBridge.getAppShortcuts(context, app)
                    selectedApp = app
                },
            )
        }
        }
    }

    // APP CONTEXT MENU (Shortcuts + Pin + Dock + Dummy + Hide + Info + Uninstall)
    val activeApp = selectedApp
    if (activeApp != null) {
        AppContextDialog(
            app = activeApp,
            shortcuts = selectedShortcuts,
            config = config,
            onDismiss = { selectedApp = null },
            onLaunchShortcut = { sc ->
                selectedApp = null
                onSetDrawerOpen(false, false)
                SystemBridge.launchShortcut(context, sc)
            },
            onToggleHomePin = {
                val cur = config.homePackages.toMutableList()
                if (activeApp.packageName in cur) cur.remove(activeApp.packageName)
                else cur.add(activeApp.packageName)
                onUpdateConfig(config.copy(homePackages = cur))
                selectedApp = null
            },
            onToggleDockPin = {
                val cur = config.dockPackages.toMutableList()
                if (activeApp.packageName in cur) cur.remove(activeApp.packageName)
                else {
                    if (cur.size >= 4) cur.removeAt(cur.lastIndex)
                    cur.add(activeApp.packageName)
                }
                onUpdateConfig(config.copy(dockPackages = cur))
                selectedApp = null
            },
            onToggleDummyPin = {
                val cur = config.dummyPackages.toMutableList()
                if (activeApp.packageName in cur) cur.remove(activeApp.packageName)
                else {
                    if (cur.size >= 7) cur.removeAt(cur.lastIndex)
                    cur.add(activeApp.packageName)
                }
                onUpdateConfig(config.copy(dummyPackages = cur))
                selectedApp = null
            },
            onToggleHide = {
                val hidden = config.hiddenPackages.toMutableSet()
                if (activeApp.packageName in hidden) hidden.remove(activeApp.packageName)
                else hidden.add(activeApp.packageName)
                onUpdateConfig(config.copy(hiddenPackages = hidden))
                selectedApp = null
            },
            onAppInfo = {
                selectedApp = null
                SystemBridge.openAppInfo(context, activeApp)
            },
            onUninstall = {
                selectedApp = null
                SystemBridge.requestUninstall(context, activeApp.packageName)
            },
        )
    }

    // LAUNCHER SETTINGS DIALOG
    if (showSettings) {
        LauncherSettingsDialog(
            config = config,
            allApps = apps,
            onUpdate = onUpdateConfig,
            onOpenWallpaper = {
                showSettings = false
                SystemBridge.openWallpaperPicker(context)
            },
            onDismiss = { showSettings = false },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OxygenRedClockHeader(
    nowMillis: Long,
    telemetry: SystemTelemetry,
    onLongPress: () -> Unit,
) {
    val timeStr = remember(nowMillis / 1000L) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateStr = remember(nowMillis / 60000L) {
        SimpleDateFormat("d MMM EEE", Locale.getDefault()).format(Date(nowMillis))
    }

    val styledTime = remember(timeStr) {
        buildAnnotatedString {
            for (ch in timeStr) {
                if (ch == '1') {
                    withStyle(SpanStyle(color = OxygenPalette.OnePlusRed)) { append(ch) }
                } else {
                    withStyle(SpanStyle(color = OxygenPalette.TextPrimary)) { append(ch) }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                indication = null,
                interactionSource = null,
                onClick = {},
                onLongClick = onLongPress,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = styledTime,
            fontSize = 64.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = (-1.5).sp,
        )
        val chargeTag = if (telemetry.isCharging) " ⚡" else ""
        Text(
            text = "$dateStr  •  %${telemetry.batteryPct}$chargeTag  •  ${"%.0f".format(telemetry.batteryTempC)}°C",
            color = Color(0xFFD0D0D0),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.4.sp,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppTileItem(
    app: AppEntry,
    obsidianIcons: Boolean,
    showLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        OxygenAppIcon(app = app, obsidianMode = obsidianIcons, size = 56.dp)
        if (showLabel) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = app.label,
                color = OxygenPalette.TextPrimary.copy(alpha = 0.90f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(70.dp),
            )
        }
    }
}

@Composable
private fun ShelfAppDrawer(
    apps: List<AppEntry>,
    config: LauncherConfig,
    telemetry: SystemTelemetry,
    autoFocusSearch: Boolean,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var showHidden by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(autoFocusSearch) {
        if (autoFocusSearch) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val filtered = remember(apps, query, showHidden, config.hiddenPackages) {
        val base = if (showHidden) {
            apps.filter { it.packageName in config.hiddenPackages }
        } else {
            apps.filter { it.packageName !in config.hiddenPackages }
        }
        if (query.isBlank()) base
        else {
            val q = query.trim().lowercase(Locale.getDefault())
            base.filter { it.sortKey.contains(q) || it.packageName.lowercase().contains(q) }
        }
    }

    val alphabet = remember { ('A'..'Z').toList() }
    val indexByLetter = remember(filtered) {
        val map = mutableMapOf<Char, Int>()
        filtered.forEachIndexed { idx, app ->
            val ch = app.sectionChar
            if (!map.containsKey(ch)) map[ch] = idx
        }
        map
    }

    var overscrollDown by remember { mutableFloatStateOf(0f) }
    var dismissedBySwipe by remember { mutableStateOf(false) }
    val dismissNestedScroll = remember(onDismiss, gridState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f) overscrollDown = 0f
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!dismissedBySwipe && source == NestedScrollSource.UserInput && available.y > 0f) {
                    overscrollDown += available.y
                    if (overscrollDown > 75f) {
                        dismissedBySwipe = true
                        overscrollDown = 0f
                        onDismiss()
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!dismissedBySwipe && available.y > 800f &&
                    gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                ) {
                    dismissedBySwipe = true
                    onDismiss()
                }
                overscrollDown = 0f
                return Velocity.Zero
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OxygenPalette.PitchBlack)
            .nestedScroll(dismissNestedScroll)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        // Header region: swiping down anywhere on handle, telemetry card, or search bar dismisses drawer
        var headerDrag by remember { mutableFloatStateOf(0f) }
        var headerDismissed by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(onDismiss) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            headerDrag = 0f
                            headerDismissed = false
                        },
                        onVerticalDrag = { _, dragAmount ->
                            if (headerDismissed) return@detectVerticalDragGestures
                            headerDrag += dragAmount
                            if (headerDrag > 55f) {
                                headerDismissed = true
                                onDismiss()
                            }
                        },
                    )
                },
        ) {
        // Drag handle / close strip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onDismiss() }
                .padding(vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF333333)),
            )
        }

        // OXYGENRR LIVE SHELF TELEMETRY CARD (RAM & BATTERY)
        if (config.showShelfTelemetry && query.isBlank()) {
            Spacer(Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(OxygenPalette.CardDark)
                    .border(1.dp, OxygenPalette.TileBorder, RoundedCornerShape(10.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TelemetryBarRow(
                    title = "RAM",
                    valueText = "${"%.1f".format(telemetry.usedRamGb)} GB / ${"%.1f".format(telemetry.totalRamGb)} GB",
                    progress = telemetry.ramRatio,
                )
                TelemetryBarRow(
                    title = if (telemetry.isCharging) "PİL ⚡" else "PİL",
                    valueText = "%${telemetry.batteryPct}  •  ${"%.1f".format(telemetry.batteryTempC)}°C",
                    progress = telemetry.batteryRatio,
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        // SEARCH BAR + HIDDEN SPACE + SETTINGS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(OxygenPalette.CardDark)
                .border(1.dp, OxygenPalette.TileBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (showHidden) OxygenPalette.OnePlusRed else OxygenPalette.TextSecondary),
            )
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = if (showHidden) "Gizli uygulamalar..." else "Uygulama ara...",
                        color = OxygenPalette.TextSecondary,
                        fontSize = 14.sp,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    cursorBrush = SolidColor(OxygenPalette.OnePlusRed),
                    textStyle = TextStyle(color = OxygenPalette.TextPrimary, fontSize = 14.sp),
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                )
            }
            if (query.isNotEmpty()) {
                Text(
                    text = "✕",
                    color = OxygenPalette.TextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable { query = "" }.padding(horizontal = 4.dp),
                )
            }
            if (config.hiddenPackages.isNotEmpty() || showHidden) {
                Text(
                    text = if (showHidden) "TÜMÜ" else "GİZLİ",
                    color = if (showHidden) OxygenPalette.OnePlusRed else OxygenPalette.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, OxygenPalette.TileBorder, RoundedCornerShape(6.dp))
                        .clickable { showHidden = !showHidden }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Text(
                text = "AYAR",
                color = OxygenPalette.OnePlusRed,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, OxygenPalette.TileBorder, RoundedCornerShape(6.dp))
                    .clickable { onOpenSettings() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        }

        Spacer(Modifier.height(12.dp))

        // APP GRID + A-Z FAST RAIL
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(config.gridColumns),
                state = gridState,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(filtered, key = { it.key }) { app ->
                    AppTileItem(
                        app = app,
                        obsidianIcons = config.obsidianIcons,
                        showLabel = config.showLabels,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onLongPressApp(app) },
                    )
                }
            }

            // Right A-Z quick index rail
            if (query.isBlank() && !showHidden) {
                Column(
                    modifier = Modifier
                        .width(20.dp)
                        .fillMaxHeight()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    alphabet.forEach { letter ->
                        val hasLetter = indexByLetter.containsKey(letter)
                        Text(
                            text = letter.toString(),
                            color = if (hasLetter) OxygenPalette.TextSecondary else Color(0xFF333333),
                            fontSize = 9.sp,
                            fontWeight = if (hasLetter) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.clickable(enabled = hasLetter) {
                                val target = indexByLetter[letter] ?: return@clickable
                                scope.launch { gridState.scrollToItem(target) }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryBarRow(
    title: String,
    valueText: String,
    progress: Float,
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = title, color = OxygenPalette.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(text = valueText, color = OxygenPalette.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF242424)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0.02f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(OxygenPalette.OnePlusRed),
            )
        }
    }
}

@Composable
private fun AppContextDialog(
    app: AppEntry,
    shortcuts: List<ShortcutInfo>,
    config: LauncherConfig,
    onDismiss: () -> Unit,
    onLaunchShortcut: (ShortcutInfo) -> Unit,
    onToggleHomePin: () -> Unit,
    onToggleDockPin: () -> Unit,
    onToggleDummyPin: () -> Unit,
    onToggleHide: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    val isPinnedHome = app.packageName in config.homePackages
    val isPinnedDock = app.packageName in config.dockPackages
    val isPinnedDummy = app.packageName in config.dummyPackages
    val isHidden = app.packageName in config.hiddenPackages

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(OxygenPalette.CardDark)
                .border(1.dp, OxygenPalette.TileBorder, RoundedCornerShape(10.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OxygenAppIcon(app = app, obsidianMode = config.obsidianIcons, size = 40.dp)
                Column {
                    Text(app.label, color = OxygenPalette.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(app.packageName, color = OxygenPalette.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (shortcuts.isNotEmpty()) {
                HorizontalDivider(color = OxygenPalette.Divider)
                shortcuts.forEach { sc ->
                    val label = sc.shortLabel?.toString() ?: sc.longLabel?.toString() ?: return@forEach
                    ContextMenuRow(label = "↳  $label", accent = true, onClick = { onLaunchShortcut(sc) })
                }
            }

            HorizontalDivider(color = OxygenPalette.Divider)
            ContextMenuRow(
                label = if (isPinnedHome) "Ana ekrandan kaldır" else "Ana ekrana sabitle",
                onClick = onToggleHomePin,
            )
            ContextMenuRow(
                label = if (isPinnedDock) "Dock'tan kaldır" else "Alt Dock'a sabitle",
                onClick = onToggleDockPin,
            )
            ContextMenuRow(
                label = if (isPinnedDummy) "Dummy Modu'ndan çıkar" else "Dummy Modu'na ekle",
                onClick = onToggleDummyPin,
            )
            ContextMenuRow(
                label = if (isHidden) "Gizli alandan çıkar" else "Gizli alana taşı",
                onClick = onToggleHide,
            )
            ContextMenuRow(label = "Uygulama bilgisi", onClick = onAppInfo)
            ContextMenuRow(label = "Kaldır", accent = true, onClick = onUninstall)
        }
    }
}

@Composable
private fun ContextMenuRow(label: String, accent: Boolean = false, onClick: () -> Unit) {
    Text(
        text = label,
        color = if (accent) OxygenPalette.OnePlusRed else OxygenPalette.TextPrimary,
        fontSize = 14.sp,
        fontWeight = if (accent) FontWeight.SemiBold else FontWeight.Normal,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    )
}

@Composable
private fun LauncherSettingsDialog(
    config: LauncherConfig,
    allApps: List<AppEntry>,
    onUpdate: (LauncherConfig) -> Unit,
    onOpenWallpaper: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(OxygenPalette.CardDark)
                .border(1.dp, OxygenPalette.TileBorder, RoundedCornerShape(10.dp))
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "OxygenRR Launcher",
                    color = OxygenPalette.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(OxygenPalette.OnePlusRed),
                )
            }

            HorizontalDivider(color = OxygenPalette.Divider)

            SettingSwitchRow(
                title = "Obsidyen × OnePlus Red İkonlar",
                checked = config.obsidianIcons,
                onChange = { onUpdate(config.copy(obsidianIcons = it)) },
            )
            SettingSwitchRow(
                title = "Uygulama İsimlerini Göster",
                checked = config.showLabels,
                onChange = { onUpdate(config.copy(showLabels = it)) },
            )
            SettingSwitchRow(
                title = "Kırmızı 1 Ana Ekran Saati",
                checked = config.showHomeClock,
                onChange = { onUpdate(config.copy(showHomeClock = it)) },
            )
            SettingSwitchRow(
                title = "Shelf RAM & Pil Göstergesi",
                checked = config.showShelfTelemetry,
                onChange = { onUpdate(config.copy(showShelfTelemetry = it)) },
            )
            SettingSwitchRow(
                title = "Anlık Tepki (0.25x Hız)",
                checked = config.instantAnimations,
                onChange = { onUpdate(config.copy(instantAnimations = it)) },
            )
            SettingSwitchRow(
                title = "Pil Tasarrufunda Dummy Modu",
                checked = config.autoDummyOnPowerSave,
                onChange = { onUpdate(config.copy(autoDummyOnPowerSave = it)) },
            )
            SettingSwitchRow(
                title = "Manuel Odak / Dummy Modu",
                checked = config.manualDummyMode,
                onChange = { onUpdate(config.copy(manualDummyMode = it)) },
            )

            // Grid Columns toggle (4 vs 5)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Izgara Sütun Sayısı", color = OxygenPalette.TextPrimary, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 5).forEach { cols ->
                        val active = config.gridColumns == cols
                        Text(
                            text = "$cols",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) OxygenPalette.OnePlusRed else Color(0xFF1F1F1F))
                                .clickable { onUpdate(config.copy(gridColumns = cols)) }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            HorizontalDivider(color = OxygenPalette.Divider)

            ContextMenuRow(label = "Duvar Kağıdını Değiştir", accent = true, onClick = onOpenWallpaper)
            ContextMenuRow(
                label = "Varsayılan Ana Ekran Düzenini Sıfırla",
                onClick = {
                    val dock = SystemBridge.buildDefaultDock(allApps)
                    val home = SystemBridge.buildDefaultHome(allApps, dock)
                    val dummy = SystemBridge.buildDefaultDummyApps(allApps)
                    onUpdate(config.copy(homePackages = home, dockPackages = dock, dummyPackages = dummy, hiddenPackages = emptySet()))
                },
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = OxygenPalette.TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = OxygenPalette.OnePlusRed,
                uncheckedThumbColor = Color(0xFFB0B0B0),
                uncheckedTrackColor = Color(0xFF262626),
                uncheckedBorderColor = Color(0xFF3A3A3A),
            ),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DummyPhoneModeScreen(
    dummyApps: List<AppEntry>,
    allApps: List<AppEntry>,
    config: LauncherConfig,
    telemetry: SystemTelemetry,
    nowMillis: Long,
    isPowerSaveMode: Boolean,
    allAppsOpen: Boolean,
    onSetAllAppsOpen: (Boolean) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onExpandNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBatterySaver: () -> Unit,
    onExitManualDummy: () -> Unit,
) {
    val timeStr = remember(nowMillis / 1000L) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateStr = remember(nowMillis / 60000L) {
        SimpleDateFormat("d MMM EEE", Locale.getDefault()).format(Date(nowMillis))
    }
    val styledTime = remember(timeStr) {
        buildAnnotatedString {
            for (ch in timeStr) {
                if (ch == '1') {
                    withStyle(SpanStyle(color = OxygenPalette.OnePlusRed)) { append(ch) }
                } else {
                    withStyle(SpanStyle(color = Color(0xFFF2F2F2))) { append(ch) }
                }
            }
        }
    }

    var dragAccum by remember { mutableFloatStateOf(0f) }
    var gestureHandled by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        if (allAppsOpen) {
            // Text-only pitch-black escape app picker (zero colorful icons, zero distraction)
            var query by remember { mutableStateOf("") }
            val focusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                runCatching { focusRequester.requestFocus() }
            }
            val visibleApps = remember(allApps, query, config.hiddenPackages) {
                val base = allApps.filter { it.packageName !in config.hiddenPackages }
                if (query.isBlank()) base
                else {
                    val q = query.trim().lowercase(Locale.getDefault())
                    base.filter { it.sortKey.contains(q) || it.packageName.lowercase().contains(q) }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "TÜM UYGULAMALAR",
                        color = OxygenPalette.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp,
                    )
                    Text(
                        text = "KAPAT",
                        color = OxygenPalette.OnePlusRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { onSetAllAppsOpen(false) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }

                Spacer(Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFF222222), RoundedCornerShape(6.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Ara...",
                            color = Color(0xFF666666),
                            fontSize = 15.sp,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        cursorBrush = SolidColor(OxygenPalette.OnePlusRed),
                        textStyle = TextStyle(color = Color(0xFFF0F0F0), fontSize = 15.sp),
                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    )
                }

                Spacer(Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    lazyItems(visibleApps, key = { it.key }) { app ->
                        Text(
                            text = app.label,
                            color = Color(0xFFDADADA),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Light,
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { onLongPressApp(app) },
                                )
                                .padding(vertical = 12.dp),
                        )
                        HorizontalDivider(color = Color(0xFF141414))
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .combinedClickable(
                        indication = null,
                        interactionSource = null,
                        onClick = {},
                        onLongClick = onOpenSettings,
                    )
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                dragAccum = 0f
                                gestureHandled = false
                            },
                            onVerticalDrag = { _, dragAmount ->
                                if (gestureHandled) return@detectVerticalDragGestures
                                dragAccum += dragAmount
                                if (dragAccum > 72f) {
                                    gestureHandled = true
                                    onExpandNotifications()
                                } else if (dragAccum < -90f) {
                                    gestureHandled = true
                                    onSetAllAppsOpen(true)
                                }
                            },
                        )
                    }
                    .padding(horizontal = 28.dp, vertical = 22.dp),
            ) {
                // Status badge: ULTRA PİL MODU / ODAK MODU
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(OxygenPalette.OnePlusRed),
                        )
                        Text(
                            text = if (isPowerSaveMode) "ULTRA PİL MODU" else "ODAK • DUMMY MODU",
                            color = Color(0xFF8C8C8C),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp,
                        )
                    }
                    val chargeTag = if (telemetry.isCharging) " ⚡" else ""
                    Text(
                        text = "%${telemetry.batteryPct}$chargeTag",
                        color = if (telemetry.batteryPct <= 20) OxygenPalette.OnePlusRed else Color(0xFFB5B5B5),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Spacer(Modifier.height(26.dp))

                // Minimalist Red-1 Clock
                Text(
                    text = styledTime,
                    fontSize = 58.sp,
                    fontWeight = FontWeight.Thin,
                    letterSpacing = (-1.5).sp,
                )
                Text(
                    text = dateStr.uppercase(Locale.getDefault()),
                    color = Color(0xFF6E6E6E),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.6.sp,
                )

                Spacer(Modifier.weight(1f))

                // Pure Text Essential Apps Menu (zero icons, zero AMOLED waste)
                Column(modifier = Modifier.fillMaxWidth()) {
                    dummyApps.forEachIndexed { index, app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { onLongPressApp(app) },
                                )
                                .padding(vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Text(
                                text = "0${index + 1}",
                                color = if (index == 0) OxygenPalette.OnePlusRed else Color(0xFF454545),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp,
                            )
                            Text(
                                text = app.label,
                                color = Color(0xFFE8E8E8),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Light,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (index < dummyApps.lastIndex) {
                            HorizontalDivider(color = Color(0xFF161616))
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                // Bottom quiet controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Tüm uygulamalar",
                        color = Color(0xFF6A6A6A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clickable { onSetAllAppsOpen(true) }
                            .padding(vertical = 8.dp),
                    )
                    if (isPowerSaveMode) {
                        Text(
                            text = "Pil Tasarrufu Açık",
                            color = OxygenPalette.OnePlusRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable { onOpenBatterySaver() }
                                .padding(vertical = 8.dp),
                        )
                    } else {
                        Text(
                            text = "Normal Moda Dön",
                            color = OxygenPalette.OnePlusRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable { onExitManualDummy() }
                                .padding(vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}
