package com.vanraj.ios26

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private enum class CcPopupType { DISPLAY, VOLUME, CONNECTIVITY }

@Composable
fun ControlCenterView(
    lockState: LockCustomState,
    onUpdateLockState: (LockCustomState) -> Unit = {},
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    progress: Float = 1f,
    overscrollPx: Float = 0f,
    onSwipeProgressDrag: (Float) -> Unit = {},
    onSwipeProgressEnd: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val iosSemiFont = rememberIosTextFont(semiBold = true)
    val ccLockState = lockState

    val liveSys = rememberLiveSystemStates(activePolling = true)
    var brightness by remember { mutableFloatStateOf(liveSys.brightness) }
    var volume by remember { mutableFloatStateOf(liveSys.volume) }
    var autoBrightnessOn by remember { mutableStateOf(liveSys.autoBrightnessOn) }
    var lastManualBrightMs by remember { mutableLongStateOf(0L) }
    var lastManualVolMs by remember { mutableLongStateOf(0L) }
    var torchOn by remember { mutableStateOf(false) }
    var askedWritePerm by remember { mutableStateOf(false) }
    var activePopup by remember { mutableStateOf<CcPopupType?>(null) }

    var tiles by remember { mutableStateOf(CcLayoutPrefs.load(context)) }
    var editMode by remember { mutableStateOf(false) }
    var selectedSwapId by remember { mutableStateOf<String?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var addSearchQuery by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf<List<CcInstallableApp>>(emptyList()) }

    LaunchedEffect(showAddSheet) {
        if (showAddSheet && installedApps.isEmpty()) {
            installedApps = withContext(Dispatchers.IO) { loadCcLaunchableApps(context) }
        }
    }

    ObserveSystemTorch { torchOn = it }
    LaunchedEffect(liveSys.brightness) { if (System.currentTimeMillis() - lastManualBrightMs > 900L) brightness = liveSys.brightness }
    LaunchedEffect(liveSys.volume) { if (System.currentTimeMillis() - lastManualVolMs > 900L) volume = liveSys.volume }
    LaunchedEffect(liveSys.autoBrightnessOn) { autoBrightnessOn = liveSys.autoBrightnessOn }

    fun updateTiles(next: List<CcTileSpec>) { tiles = next; CcLayoutPrefs.save(context, next) }
    fun cycleTileSize(tileId: String) {
        updateTiles(tiles.map { t ->
            if (t.id != tileId) t else {
                val sizes = t.kind.allowedSizes
                val idx = sizes.indexOfFirst { it.first == t.colSpan && it.second == t.rowSpan }.coerceAtLeast(0)
                val ns = sizes[(idx + 1) % sizes.size]
                t.copy(colSpan = ns.first, rowSpan = ns.second)
            }
        })
    }
    fun removeTile(tileId: String) {
        if (tiles.size <= 1) return
        if (selectedSwapId == tileId) selectedSwapId = null
        updateTiles(tiles.filterNot { it.id == tileId })
    }
    fun swapTiles(idA: String, idB: String) {
        if (idA == idB) return
        val list = tiles.toMutableList()
        val iA = list.indexOfFirst { it.id == idA }; val iB = list.indexOfFirst { it.id == idB }
        if (iA >= 0 && iB >= 0) { val tmp = list[iA]; list[iA] = list[iB]; list[iB] = tmp; updateTiles(list) }
    }
    fun addControlTile(kind: CcTileKind, appPkg: String = "", appLabel: String = "") {
        val id = "t_${kind.name.lowercase()}_${System.currentTimeMillis() % 100000}"
        updateTiles(tiles + CcTileSpec(id, kind, kind.defaultCols, kind.defaultRows, appPkg, appLabel))
        showAddSheet = false
    }

    val jiggleAnim = if (editMode) {
        val tr = rememberInfiniteTransition(label = "ccJiggle")
        tr.animateFloat(-1.4f, 1.4f, infiniteRepeatable(tween(145, easing = LinearEasing), RepeatMode.Reverse), label = "ccJiggleDeg")
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.24f))
            .clickable { if (editMode) { editMode = false; selectedSwapId = null } else { onDismiss() } }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    LiquidGlassSurface(
                        modifier = Modifier.size(38.dp), cornerRadius = 19.dp, glassAlpha = 0.30f, borderAlpha = 0.78f,
                        onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); editMode = true; showAddSheet = true }
                    ) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, "Add Control", tint = Color.White, modifier = Modifier.size(22.dp)) } }
                    if (editMode) {
                        LiquidGlassSurface(cornerRadius = 18.dp, glassAlpha = 0.26f, borderAlpha = 0.70f, onClick = { tiles = CcLayoutPrefs.reset(context); selectedSwapId = null }) {
                            Text("Reset", color = Color(0xFFFFD60A), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (editMode) {
                        LiquidGlassSurface(cornerRadius = 18.dp, glassAlpha = 0.34f, borderAlpha = 0.80f, onClick = { editMode = false; selectedSwapId = null }) {
                            Text("Done", color = Color.White, fontSize = 13.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                        }
                    } else {
                        LiquidGlassSurface(modifier = Modifier.size(38.dp), cornerRadius = 19.dp, glassAlpha = 0.26f, borderAlpha = 0.72f, onClick = { onDismiss(); onOpenSettings() }) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Tune, "Customize", tint = Color.White, modifier = Modifier.size(19.dp)) }
                        }
                        LiquidGlassSurface(modifier = Modifier.size(38.dp), cornerRadius = 19.dp, glassAlpha = 0.26f, borderAlpha = 0.72f, onClick = { onDismiss(); LockScreenBus.showLock() }) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.PowerSettingsNew, "Lock", tint = Color.White, modifier = Modifier.size(19.dp)) }
                        }
                    }
                }
            }

            if (editMode) {
                Text(
                    text = if (selectedSwapId != null) "Tap another tile to swap positions" else "Tap + to add controls • Tap tile to swap • Tap corner to resize",
                    color = Color.White.copy(alpha = 0.88f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val gap = 12.dp
                val cellSize = ((maxWidth - gap * 3) / 4f).coerceIn(58.dp, 98.dp)
                val (placedTiles, rowCount) = remember(tiles) { packCcTiles(tiles, 4) }
                val gridHeight = cellSize * rowCount + gap * (rowCount - 1).coerceAtLeast(0)

                Box(modifier = Modifier.fillMaxWidth().height(gridHeight)) {
                    placedTiles.forEach { placed ->
                        val t = placed.tile
                        val tileW = cellSize * t.colSpan + gap * (t.colSpan - 1)
                        val tileH = cellSize * t.rowSpan + gap * (t.rowSpan - 1)
                        val isSel = selectedSwapId == t.id

                        Box(
                            modifier = Modifier
                                .offset(x = (cellSize + gap) * placed.col, y = (cellSize + gap) * placed.row)
                                .size(tileW, tileH)
                                .graphicsLayer {
                                    rotationZ = if (editMode) (jiggleAnim?.value ?: 0f) else 0f
                                    val sc = if (isSel && editMode) 1.04f else 1f
                                    scaleX = sc; scaleY = sc
                                }
                                .then(if (isSel && editMode) Modifier.border(2.5.dp, Color(0xFF64D2FF), RoundedCornerShape(26.dp)) else Modifier)
                        ) {
                            CcTileContent(
                                tile = t, lockState = ccLockState, liveSys = liveSys,
                                brightness = brightness, volume = volume, autoBrightnessOn = autoBrightnessOn, torchOn = torchOn, editMode = editMode,
                                onBrightnessDrag = { v ->
                                    brightness = v; lastManualBrightMs = System.currentTimeMillis(); autoBrightnessOn = false
                                    if (!SystemToggleController.setBrightness(context, v) && !askedWritePerm) {
                                        askedWritePerm = true; SystemToggleController.openWriteSettingsPermission(context)
                                    }
                                },
                                onVolumeDrag = { v -> volume = v; lastManualVolMs = System.currentTimeMillis(); SystemToggleController.setVolume(context, v) },
                                onLongPressPopup = { popup -> haptic.performHapticFeedback(HapticFeedbackType.LongPress); activePopup = popup },
                                onToggleTorch = { torchOn = toggleCcTorch(context, !torchOn) },
                                onToggleAutoBright = { autoBrightnessOn = SystemToggleController.toggleAutoBrightness(context) },
                                onOpenGlassSettings = { onDismiss(); onOpenSettings() },
                                onOpenLock = { onDismiss(); LockScreenBus.showLock() },
                                onDismissCc = { onDismiss() }
                            )
                            if (editMode) {
                                Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(26.dp)).clickable {
                                    if (selectedSwapId == null) selectedSwapId = t.id
                                    else if (selectedSwapId == t.id) selectedSwapId = null
                                    else { swapTiles(selectedSwapId!!, t.id); selectedSwapId = null }
                                })
                                Box(
                                    modifier = Modifier.align(Alignment.TopStart).offset(x = (-4).dp, y = (-4).dp).size(24.dp).clip(CircleShape)
                                        .background(Color(0xFFFF453A)).border(1.2.dp, Color.White, CircleShape).clickable { removeTile(t.id) },
                                    contentAlignment = Alignment.Center
                                ) { Icon(Icons.Rounded.Remove, "Remove", tint = Color.White, modifier = Modifier.size(15.dp)) }
                                if (t.kind.allowedSizes.size > 1) {
                                    Box(
                                        modifier = Modifier.align(Alignment.BottomEnd).offset(x = 3.dp, y = 3.dp).size(24.dp).clip(CircleShape)
                                            .background(Color(0xFF0A84FF)).border(1.2.dp, Color.White, CircleShape).clickable { cycleTileSize(t.id) },
                                        contentAlignment = Alignment.Center
                                    ) { Icon(Icons.Rounded.OpenInFull, "Resize", tint = Color.White, modifier = Modifier.size(13.dp)) }
                                }
                            }
                        }
                    }
                }
            }

            if (editMode) {
                LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glassAlpha = 0.30f, borderAlpha = 0.76f, onClick = { showAddSheet = true }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AddCircle, null, tint = Color(0xFF64D2FF), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add a Control", color = Color.White, fontSize = 15.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        activePopup?.let { popup ->
            Dialog(onDismissRequest = { activePopup = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.42f)).clickable { activePopup = null }.padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = false) {},
                        cornerRadius = 32.dp, glassAlpha = 0.34f, borderAlpha = 0.80f
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            when (popup) {
                                CcPopupType.DISPLAY -> {
                                    Text("Display & Brightness", color = Color.White, fontSize = 18.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.Bold)
                                    Text("${(brightness * 100).toInt()}%", color = Color(0xFFFFD60A), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Slider(
                                        value = brightness,
                                        onValueChange = { v ->
                                            brightness = v; lastManualBrightMs = System.currentTimeMillis(); autoBrightnessOn = false
                                            if (!SystemToggleController.setBrightness(context, v)) SystemToggleController.openWriteSettingsPermission(context)
                                        },
                                        valueRange = 0.01f..1f
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                                            .background(if (autoBrightnessOn) Color(0xFF0A84FF).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.14f))
                                            .clickable { autoBrightnessOn = SystemToggleController.toggleAutoBrightness(context) }
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("Auto Brightness", color = Color.White, fontSize = 15.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.Bold)
                                            Text(if (autoBrightnessOn) "Adaptive Brightness On" else "Manual Control", color = Color.White.copy(0.82f), fontSize = 11.sp)
                                        }
                                        Box(modifier = Modifier.clip(CircleShape).background(if (autoBrightnessOn) Color.White else Color.White.copy(0.22f)).padding(horizontal = 12.dp, vertical = 5.dp)) {
                                            Text(if (autoBrightnessOn) "ON" else "OFF", color = if (autoBrightnessOn) Color(0xFF0A84FF) else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (!Settings.System.canWrite(context)) {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFFF9500))
                                                .clickable { SystemToggleController.openWriteSettingsPermission(context) }.padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) { Text("Allow Modify System Settings (Required)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                                    }
                                }
                                CcPopupType.VOLUME -> {
                                    Text("Media Volume", color = Color.White, fontSize = 18.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.Bold)
                                    Text("${(volume * 100).toInt()}%", color = Color(0xFF64D2FF), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Slider(value = volume, onValueChange = { v -> volume = v; lastManualVolMs = System.currentTimeMillis(); SystemToggleController.setVolume(context, v) }, valueRange = 0f..1f)
                                }
                                CcPopupType.CONNECTIVITY -> {
                                    Text("Connectivity", color = Color.White, fontSize = 18.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.Bold)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                        CcCircleButton(Icons.Rounded.AirplanemodeActive, "Airplane", liveSys.airplaneOn, Color(0xFFFF9F0A)) { SystemToggleController.toggleAirplane(context) }
                                        CcCircleButton(Icons.Rounded.CellTower, "Data", liveSys.mobileDataOn, Color(0xFF30D158)) { SystemToggleController.toggleMobileData(context) }
                                        CcCircleButton(Icons.Rounded.Wifi, "Wi-Fi", liveSys.wifiOn, Color(0xFF0A84FF)) { SystemToggleController.toggleWifi(context) }
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                        CcCircleButton(Icons.Rounded.Bluetooth, "Bluetooth", liveSys.bluetoothOn, Color(0xFF0A84FF)) { SystemToggleController.toggleBluetooth(context) }
                                        CcCircleButton(Icons.Rounded.WifiTethering, "Hotspot", liveSys.hotspotOn, Color(0xFF30D158)) { SystemToggleController.toggleHotspot(context) }
                                        CcCircleButton(Icons.Rounded.Settings, "Settings", false, Color(0xFF636366)) { openCcActivity(context, Intent(Settings.ACTION_SETTINGS)); activePopup = null }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAddSheet) {
            Dialog(onDismissRequest = { showAddSheet = false; addSearchQuery = "" }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                val filteredControls = remember(addSearchQuery) {
                    val list = CcTileKind.values().filter { it != CcTileKind.APP_SHORTCUT }
                    if (addSearchQuery.isBlank()) list else list.filter { it.title.contains(addSearchQuery, ignoreCase = true) || it.category.contains(addSearchQuery, ignoreCase = true) }
                }
                val filteredApps = remember(installedApps, addSearchQuery) {
                    if (addSearchQuery.isBlank()) installedApps.take(18) else installedApps.filter { it.name.contains(addSearchQuery, ignoreCase = true) }
                }

                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.48f))
                        .clickable { showAddSheet = false; addSearchQuery = "" }.statusBarsPadding().navigationBarsPadding().padding(14.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    LiquidGlassSurface(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.82f).clickable(enabled = false) {}, cornerRadius = 32.dp, glassAlpha = 0.38f, borderAlpha = 0.82f) {
                        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Add a Control", color = Color.White, fontSize = 20.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.Bold)
                                Box(modifier = Modifier.clip(CircleShape).background(Color.White.copy(0.20f)).clickable { showAddSheet = false; addSearchQuery = "" }.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                    Text("Close", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedTextField(
                                value = addSearchQuery, onValueChange = { addSearchQuery = it },
                                placeholder = { Text("Search controls or apps...", color = Color.White.copy(0.65f)) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color.White.copy(0.75f), unfocusedBorderColor = Color.White.copy(0.35f)),
                                shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()
                            )
                            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                item { Text("System & Quick Controls", color = Color(0xFF64D2FF), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp)) }
                                items(filteredControls, key = { it.name }) { kind ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.14f))
                                            .clickable { addControlTile(kind) }.padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(ccKindIcon(kind), null, tint = Color.White, modifier = Modifier.size(22.dp))
                                            Column {
                                                Text(kind.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                                Text("${kind.category} • ${kind.defaultCols}x${kind.defaultRows}", color = Color.White.copy(0.68f), fontSize = 11.sp)
                                            }
                                        }
                                        Icon(Icons.Rounded.AddCircle, "Add", tint = Color(0xFF30D158), modifier = Modifier.size(22.dp))
                                    }
                                }
                                item { Text("Add App Shortcut to Quick Center", color = Color(0xFFFFD60A), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp)) }
                                items(filteredApps, key = { "app_" + it.pkg }) { app ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.12f))
                                            .clickable { addControlTile(CcTileKind.APP_SHORTCUT, app.pkg, app.name) }.padding(horizontal = 14.dp, vertical = 11.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Apps, null, tint = Color(0xFFFFD60A), modifier = Modifier.size(20.dp))
                                            Text(app.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Icon(Icons.Rounded.AddCircle, "Add App", tint = Color(0xFF64D2FF), modifier = Modifier.size(22.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CcTileContent(
    tile: CcTileSpec,
    lockState: LockCustomState,
    liveSys: LiveSystemStates,
    brightness: Float,
    volume: Float,
    autoBrightnessOn: Boolean,
    torchOn: Boolean,
    editMode: Boolean,
    onBrightnessDrag: (Float) -> Unit,
    onVolumeDrag: (Float) -> Unit,
    onLongPressPopup: (CcPopupType) -> Unit,
    onToggleTorch: () -> Unit,
    onToggleAutoBright: () -> Unit,
    onOpenGlassSettings: () -> Unit,
    onOpenLock: () -> Unit,
    onDismissCc: () -> Unit
) {
    val context = LocalContext.current
    val corner = if (tile.colSpan == 1 && tile.rowSpan == 1) 36.dp else 26.dp

    when (tile.kind) {
        CcTileKind.CONNECTIVITY -> {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxSize().pointerInput(editMode) {
                    if (!editMode) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val early = withTimeoutOrNull(420L) {
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == down.id }
                                    if (ch == null || !ch.pressed) return@withTimeoutOrNull "UP"
                                }
                            }
                            if (early == null) onLongPressPopup(CcPopupType.CONNECTIVITY)
                        }
                    }
                },
                cornerRadius = 28.dp, glassAlpha = lockState.glassAlpha, borderAlpha = lockState.borderAlpha
            ) {
                Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceEvenly) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        CcMiniCircle(Icons.Rounded.AirplanemodeActive, liveSys.airplaneOn, Color(0xFFFF9F0A)) { SystemToggleController.toggleAirplane(context) }
                        CcMiniCircle(Icons.Rounded.CellTower, liveSys.mobileDataOn, Color(0xFF30D158)) { SystemToggleController.toggleMobileData(context) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        CcMiniCircle(Icons.Rounded.Wifi, liveSys.wifiOn, Color(0xFF0A84FF)) { SystemToggleController.toggleWifi(context) }
                        CcMiniCircle(Icons.Rounded.Bluetooth, liveSys.bluetoothOn, Color(0xFF0A84FF)) { SystemToggleController.toggleBluetooth(context) }
                    }
                }
            }
        }
        CcTileKind.MEDIA -> {
            LiquidGlassSurface(modifier = Modifier.fillMaxSize(), cornerRadius = 28.dp, glassAlpha = lockState.glassAlpha, borderAlpha = lockState.borderAlpha) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MusicNote, null, tint = Color(0xFFFF375F), modifier = Modifier.size(20.dp))
                        Text("Now Playing", color = Color.White.copy(0.85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SkipPrevious, "Prev", tint = Color.White, modifier = Modifier.size(26.dp).clickable { sendCcMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS) })
                        Icon(Icons.Rounded.PlayArrow, "Play", tint = Color.White, modifier = Modifier.size(34.dp).clickable { sendCcMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) })
                        Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(26.dp).clickable { sendCcMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT) })
                    }
                }
            }
        }
        CcTileKind.BRIGHTNESS -> CcVerticalSliderTile(brightness, if (autoBrightnessOn) Icons.Rounded.BrightnessAuto else Icons.Rounded.WbSunny, lockState, editMode, onBrightnessDrag) { onLongPressPopup(CcPopupType.DISPLAY) }
        CcTileKind.VOLUME -> CcVerticalSliderTile(volume, if (volume <= 0.02f) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, lockState, editMode, onVolumeDrag) { onLongPressPopup(CcPopupType.VOLUME) }
        else -> {
            val isOn = when (tile.kind) {
                CcTileKind.ROTATION -> !liveSys.autoRotateOn
                CcTileKind.SILENT -> liveSys.silentOn
                CcTileKind.FOCUS -> liveSys.dndOn
                CcTileKind.TORCH -> torchOn
                CcTileKind.AUTO_BRIGHT -> autoBrightnessOn
                CcTileKind.WIFI -> liveSys.wifiOn
                CcTileKind.MOBILE_DATA -> liveSys.mobileDataOn
                CcTileKind.BLUETOOTH -> liveSys.bluetoothOn
                CcTileKind.AIRPLANE -> liveSys.airplaneOn
                CcTileKind.HOTSPOT -> liveSys.hotspotOn
                else -> false
            }
            val activeTint = when (tile.kind) {
                CcTileKind.TORCH -> Color(0xFFFFD60A)
                CcTileKind.FOCUS -> Color(0xFF5E5CE6)
                CcTileKind.SILENT -> Color(0xFFFF453A)
                CcTileKind.ROTATION -> Color(0xFFFF375F)
                CcTileKind.MOBILE_DATA, CcTileKind.HOTSPOT -> Color(0xFF30D158)
                CcTileKind.AIRPLANE -> Color(0xFFFF9F0A)
                else -> Color(0xFF0A84FF)
            }
            val labelText = if (tile.kind == CcTileKind.APP_SHORTCUT && tile.appLabel.isNotBlank()) tile.appLabel else tile.kind.title

            LiquidGlassSurface(
                modifier = Modifier.fillMaxSize(), cornerRadius = corner,
                glassAlpha = if (isOn) 0.42f else lockState.glassAlpha, borderAlpha = lockState.borderAlpha,
                onClick = if (editMode) null else {
                    when (tile.kind) {
                        CcTileKind.ROTATION -> SystemToggleController.toggleAutoRotate(context)
                        CcTileKind.SILENT -> SystemToggleController.toggleSilent(context)
                        CcTileKind.FOCUS -> SystemToggleController.toggleDnd(context)
                        CcTileKind.TORCH -> onToggleTorch()
                        CcTileKind.AUTO_BRIGHT -> onToggleAutoBright()
                        CcTileKind.WIFI -> SystemToggleController.toggleWifi(context)
                        CcTileKind.MOBILE_DATA -> SystemToggleController.toggleMobileData(context)
                        CcTileKind.BLUETOOTH -> SystemToggleController.toggleBluetooth(context)
                        CcTileKind.AIRPLANE -> SystemToggleController.toggleAirplane(context)
                        CcTileKind.HOTSPOT -> SystemToggleController.toggleHotspot(context)
                        CcTileKind.CALCULATOR -> { openCcAppByHint(context, listOf("calculator")); onDismissCc() }
                        CcTileKind.CAMERA -> { openCcActivity(context, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)); onDismissCc() }
                        CcTileKind.CLOCK -> { openCcActivity(context, Intent(AlarmClock.ACTION_SHOW_ALARMS)); onDismissCc() }
                        CcTileKind.BATTERY -> { openCcActivity(context, Intent(Intent.ACTION_POWER_USAGE_SUMMARY)); onDismissCc() }
                        CcTileKind.SETTINGS -> { openCcActivity(context, Intent(Settings.ACTION_SETTINGS)); onDismissCc() }
                        CcTileKind.GLASS_SETTINGS -> onOpenGlassSettings()
                        CcTileKind.LOCK_SCREEN -> onOpenLock()
                        CcTileKind.APP_SHORTCUT -> if (tile.appPkg.isNotBlank()) {
                            runCatching { context.packageManager.getLaunchIntentForPackage(tile.appPkg)?.let { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(it) } }
                            onDismissCc()
                        }
                        else -> Unit
                    }
                }
            ) {
                Box(modifier = Modifier.fillMaxSize().background(if (isOn) activeTint.copy(alpha = 0.85f) else Color.Transparent), contentAlignment = Alignment.Center) {
                    if (tile.colSpan >= 2) {
                        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(ccKindIcon(tile.kind), labelText, tint = Color.White, modifier = Modifier.size(22.dp))
                            Text(labelText, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(ccKindIcon(tile.kind), labelText, tint = Color.White, modifier = Modifier.size(25.dp))
                            if (tile.kind == CcTileKind.APP_SHORTCUT && tile.appLabel.isNotBlank()) {
                                Text(tile.appLabel, color = Color.White.copy(0.92f), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CcVerticalSliderTile(
    value: Float, icon: ImageVector, lockState: LockCustomState, editMode: Boolean,
    onValueChange: (Float) -> Unit, onLongPress: () -> Unit
) {
    val curVal by rememberUpdatedState(value)
    val curOnChange by rememberUpdatedState(onValueChange)
    val curOnLong by rememberUpdatedState(onLongPress)

    LiquidGlassSurface(
        modifier = Modifier.fillMaxSize().pointerInput(editMode) {
            if (!editMode) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startY = down.position.y
                    val slop = viewConfiguration.touchSlop
                    val early = withTimeoutOrNull(420L) {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id }
                            if (ch == null || !ch.pressed) return@withTimeoutOrNull "UP"
                            if (kotlin.math.abs(ch.position.y - startY) > slop) return@withTimeoutOrNull "DRAG"
                        }
                    }
                    if (early == null) { curOnLong(); return@awaitEachGesture }
                    if (early == "UP") return@awaitEachGesture
                    var v = curVal
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id }
                        if (ch == null || !ch.pressed) break
                        val dy = ch.position.y - ch.previousPosition.y
                        if (dy != 0f) {
                            ch.consume()
                            v = (v - dy / size.height.coerceAtLeast(1).toFloat()).coerceIn(0.01f, 1f)
                            curOnChange(v)
                        }
                    }
                }
            }
        },
        cornerRadius = 26.dp, glassAlpha = lockState.glassAlpha, borderAlpha = lockState.borderAlpha
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(value.coerceIn(0.04f, 1f)).background(Brush.verticalGradient(listOf(Color.White.copy(0.95f), Color.White.copy(0.84f)))))
            Icon(icon, null, tint = if (value > 0.28f) Color(0xFF1C1C1E) else Color.White, modifier = Modifier.padding(bottom = 14.dp).size(24.dp))
        }
    }
}

@Composable
private fun CcMiniCircle(icon: ImageVector, active: Boolean, activeColor: Color, onClick: () -> Unit) {
    Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(if (active) activeColor else Color.White.copy(alpha = 0.16f)).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(21.dp))
    }
}

@Composable
private fun CcCircleButton(icon: ImageVector, label: String, active: Boolean, activeColor: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        CcMiniCircle(icon, active, activeColor, onClick)
        Text(label, color = Color.White.copy(0.88f), fontSize = 11.sp)
    }
}

private fun ccKindIcon(kind: CcTileKind): ImageVector = when (kind) {
    CcTileKind.CONNECTIVITY -> Icons.Rounded.Wifi
    CcTileKind.MEDIA -> Icons.Rounded.MusicNote
    CcTileKind.BRIGHTNESS -> Icons.Rounded.WbSunny
    CcTileKind.VOLUME -> Icons.Rounded.VolumeUp
    CcTileKind.ROTATION -> Icons.Rounded.ScreenLockRotation
    CcTileKind.SILENT -> Icons.Rounded.NotificationsOff
    CcTileKind.FOCUS -> Icons.Rounded.Bedtime
    CcTileKind.TORCH -> Icons.Rounded.FlashlightOn
    CcTileKind.AUTO_BRIGHT -> Icons.Rounded.BrightnessAuto
    CcTileKind.WIFI -> Icons.Rounded.Wifi
    CcTileKind.MOBILE_DATA -> Icons.Rounded.CellTower
    CcTileKind.BLUETOOTH -> Icons.Rounded.Bluetooth
    CcTileKind.AIRPLANE -> Icons.Rounded.AirplanemodeActive
    CcTileKind.HOTSPOT -> Icons.Rounded.WifiTethering
    CcTileKind.CALCULATOR -> Icons.Rounded.Calculate
    CcTileKind.CAMERA -> Icons.Rounded.CameraAlt
    CcTileKind.CLOCK -> Icons.Rounded.Timer
    CcTileKind.BATTERY -> Icons.Rounded.BatteryChargingFull
    CcTileKind.SETTINGS -> Icons.Rounded.Settings
    CcTileKind.GLASS_SETTINGS -> Icons.Rounded.Tune
    CcTileKind.LOCK_SCREEN -> Icons.Rounded.Lock
    CcTileKind.APP_SHORTCUT -> Icons.Rounded.Apps
}

private fun toggleCcTorch(context: Context, enable: Boolean): Boolean = runCatching {
    val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
    val camId = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } ?: return false
    cm.setTorchMode(camId, enable); enable
}.getOrDefault(false)

private fun sendCcMediaKey(context: Context, keyCode: Int) = runCatching {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return@runCatching
    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
}

private fun openCcActivity(context: Context, intent: Intent) = runCatching {
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(intent)
}

private fun openCcAppByHint(context: Context, hints: List<String>) = runCatching {
    val pm = context.packageManager
    val match = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .firstOrNull { ri -> hints.any { ri.activityInfo.packageName.lowercase().contains(it) } }
    match?.activityInfo?.packageName?.let { pkg ->
        pm.getLaunchIntentForPackage(pkg)?.let { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(it) }
    }
}

