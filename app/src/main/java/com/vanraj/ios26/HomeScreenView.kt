package com.vanraj.ios26

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs
import kotlin.math.roundToInt

data class AppFolderEntry(val id: String, val name: String, val apps: List<HomeAppItem>)

private val iosCategoryOrder = listOf(
    "Social", "AI & Productivity", "Entertainment", "Browsers & News",
    "Shopping & Finance", "Utilities", "Games", "Other"
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreenView(
    apps: List<HomeAppItem>,
    lockState: LockCustomState,
    onUpdateLockState: (LockCustomState) -> Unit,
    onOpenLockScreen: () -> Unit,
    onOpenControlCenter: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onBackdropBlurRequested: (Boolean) -> Unit = {},
    searchTrigger: Int = 0
) {
    val context = LocalContext.current
    val pxDensity = LocalDensity.current.density
    val iosMediumFont = rememberIosTextFont(semiBold = false)
    val iosSemiFont = rememberIosTextFont(semiBold = true)

    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var widgetModalOpen by remember { mutableStateOf(false) }
    var activeFolder by remember { mutableStateOf<AppFolderEntry?>(null) }
    var editMode by remember { mutableStateOf(false) }
    var selectedMovePkg by remember { mutableStateOf<String?>(null) }
    var dockBounds by remember { mutableStateOf(Rect.Zero) }
    var batteryPct by remember { mutableIntStateOf(readBatteryLevel(context)) }
    val timeStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dateStr = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date()) }

    LaunchedEffect(searchTrigger) { if (searchTrigger > 0) showSearch = true }
    LaunchedEffect(Unit) { batteryPct = readBatteryLevel(context) }

    val orderedApps = remember(apps, lockState.appOrderCsv) {
        if (lockState.appOrderCsv.isBlank()) apps
        else {
            val savedPkgs = lockState.appOrderCsv.split(",").filter { it.isNotBlank() }
            val byPkg = apps.associateBy { it.pkg }
            val result = mutableListOf<HomeAppItem>()
            savedPkgs.forEach { p -> byPkg[p]?.let { result.add(it) } }
            val seen = result.map { it.pkg }.toHashSet()
            apps.forEach { if (it.pkg !in seen) result.add(it) }
            result
        }
    }

    val pkgIndexMap = remember(orderedApps) {
        orderedApps.withIndex().associate { it.value.pkg to it.index }
    }

    val dockApps = remember(orderedApps) { orderedApps.take(4) }
    val remainingApps = remember(orderedApps) { orderedApps.drop(4) }
    val folders = remember(remainingApps) {
        if (remainingApps.size >= 4) {
            listOf(
                AppFolderEntry("f_essentials", "Essentials", remainingApps.take(6)),
                AppFolderEntry("f_more", "More Apps", remainingApps.drop(6).take(6))
            ).filter { it.apps.isNotEmpty() }
        } else emptyList()
    }
    val gridStartGlobalIdx = if (folders.isNotEmpty()) 10 else 4
    val gridPool = remember(remainingApps) { remainingApps.drop(6) }
    val homePages = remember(gridPool) { if (gridPool.isEmpty()) listOf(emptyList()) else gridPool.chunked(20) }

    fun moveAppWithinRange(fromPkg: String, targetIdx: Int, minIdx: Int, maxIdx: Int) {
        val list = orderedApps.toMutableList()
        val fromIdx = list.indexOfFirst { it.pkg == fromPkg }
        if (fromIdx < 0 || list.isEmpty()) return
        val clamped = targetIdx.coerceIn(minIdx.coerceIn(0, list.lastIndex), maxIdx.coerceIn(0, list.lastIndex))
        if (fromIdx == clamped) return
        val item = list.removeAt(fromIdx)
        list.add(clamped, item)
        onUpdateLockState(lockState.copy(appOrderCsv = list.joinToString(",") { it.pkg }))
    }

    fun swapAppsInOrder(pkgA: String, pkgB: String) {
        val list = orderedApps.toMutableList()
        val a = list.indexOfFirst { it.pkg == pkgA }
        val b = list.indexOfFirst { it.pkg == pkgB }
        if (a < 0 || b < 0 || a == b) return
        val tmp = list[a]
        list[a] = list[b]
        list[b] = tmp
        onUpdateLockState(lockState.copy(appOrderCsv = list.joinToString(",") { it.pkg }))
    }

    val totalPages = 1 + homePages.size + 1
    val pagerState = rememberPagerState(initialPage = 1.coerceAtMost(totalPages - 1), pageCount = { totalPages })

    val overlayActive = showSearch || activeFolder != null || widgetModalOpen
    LaunchedEffect(pagerState.currentPage, overlayActive) {
        onBackdropBlurRequested(pagerState.currentPage == 0 || overlayActive)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val safeIconMax = ((maxWidth - 78.dp) / 4f).coerceIn(42.dp, 60.dp)
        val iconSize = lockState.iconSizeDp.coerceIn(42f, 76f).dp.coerceAtMost(safeIconMax)
        val dockIconSize = iconSize.coerceAtMost(58.dp)
        val appLibIconSize = lockState.appLibraryIconSizeDp.coerceIn(34f, 62f).dp.coerceAtMost(((maxWidth - 88.dp) / 4f).coerceIn(34.dp, 50.dp))
        val cellWidthPx = ((maxWidth.value - 36f) / 4f) * pxDensity
        val cellHeightPx = (iconSize.value + 34f) * pxDensity

        Column(
            modifier = Modifier.fillMaxSize().padding(vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (editMode) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedMovePkg != null) "Tap any Home or Dock icon to swap" else "Drag Home <-> Dock icons freely",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontFamily = iosSemiFont,
                        fontWeight = FontWeight.SemiBold
                    )
                    LiquidGlassSurface(cornerRadius = 16.dp, glassAlpha = 0.28f, borderAlpha = 0.72f, onClick = {
                        editMode = false
                        selectedMovePkg = null
                    }) {
                        Text("Done", color = Color.White, fontSize = 12.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                    }
                }
            } else {
                Spacer(Modifier.height(4.dp))
            }

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !editMode,
                contentPadding = PaddingValues(0.dp),
                pageSpacing = 0.dp,
                modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds()
            ) { page ->
                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp).clipToBounds()) {
                    when {
                        page == 0 -> {
                            IosTodayWidgetPage(
                                timeStr = timeStr,
                                dateStr = dateStr,
                                batteryPct = batteryPct,
                                suggestions = orderedApps.take(8),
                                lockState = lockState,
                                onUpdateLockState = onUpdateLockState,
                                onOpenLockScreen = onOpenLockScreen,
                                onOpenControlCenter = onOpenControlCenter,
                                onOpenSearch = { showSearch = true },
                                onWidgetModalChanged = { widgetModalOpen = it }
                            )
                        }
                        page in 1..homePages.size -> {
                            val pageApps = homePages[page - 1]
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(4),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (page == 1) {
                                    item(key = "glass_launcher_settings") {
                                        GlassSettingsAppTile(iconSize, lockState.showAppLabels, iosMediumFont, onOpenSettings)
                                    }
                                    if (folders.isNotEmpty()) {
                                        items(folders, key = { it.id }) { folder ->
                                            FolderGlassTile(folder, iconSize, lockState, iosMediumFont) { activeFolder = folder }
                                        }
                                    }
                                }
                                items(pageApps, key = { it.pkg }) { app ->
                                    val globalIdx = pkgIndexMap[app.pkg] ?: gridStartGlobalIdx
                                    MovableAppTileItem(
                                        app = app,
                                        iconSize = iconSize,
                                        showLabel = lockState.showAppLabels,
                                        useIphoneIcons = lockState.useIphoneIcons,
                                        editMode = editMode,
                                        selectedForSwap = selectedMovePkg == app.pkg,
                                        cellWidthPx = cellWidthPx,
                                        cellHeightPx = cellHeightPx,
                                        dockBounds = dockBounds,
                                        pxDensity = pxDensity,
                                        fontFamily = iosMediumFont,
                                        onEnterEditMode = { editMode = true; selectedMovePkg = app.pkg },
                                        onTap = {
                                            if (editMode) {
                                                if (selectedMovePkg == null) selectedMovePkg = app.pkg
                                                else if (selectedMovePkg == app.pkg) selectedMovePkg = null
                                                else {
                                                    swapAppsInOrder(selectedMovePkg!!, app.pkg)
                                                    selectedMovePkg = null
                                                }
                                            } else {
                                                launchPackage(context, app.pkg)
                                            }
                                        },
                                        onDropToDockSlot = { dockSlot ->
                                            val targetDock = dockApps.getOrNull(dockSlot)
                                            if (targetDock != null) swapAppsInOrder(app.pkg, targetDock.pkg)
                                        },
                                        onDragDropDelta = { dCol, dRow ->
                                            val deltaSlots = dRow * 4 + dCol
                                            if (deltaSlots != 0) {
                                                moveAppWithinRange(app.pkg, globalIdx + deltaSlots, gridStartGlobalIdx, orderedApps.lastIndex)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                        else -> {
                            AppLibraryGlassPage(
                                apps = orderedApps,
                                appLibIconSize = appLibIconSize,
                                lockState = lockState,
                                fontFamily = iosSemiFont,
                                onOpenSearch = { showSearch = true },
                                onOpenFolder = { activeFolder = it },
                                onLaunchApp = { launchPackage(context, it) }
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.Center) {
                    repeat(totalPages) { i ->
                        Box(
                            modifier = Modifier.padding(horizontal = 3.dp).size(if (pagerState.currentPage == i) 7.dp else 5.dp)
                                .clip(CircleShape).background(if (pagerState.currentPage == i) Color.White else Color.White.copy(0.40f))
                        )
                    }
                }
                LiquidGlassSurface(cornerRadius = 18.dp, glassAlpha = lockState.glassAlpha, borderAlpha = lockState.borderAlpha, onClick = { showSearch = true }) {
                    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Search, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text("Search", color = Color.White, fontSize = 12.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .zIndex(if (editMode) 15f else 1f)
                    .onGloballyPositioned { dockBounds = it.boundsInRoot() }
            ) {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth().height((dockIconSize + 24.dp).coerceAtLeast(76.dp)),
                    cornerRadius = 30.dp, glassAlpha = lockState.glassAlpha, borderAlpha = lockState.borderAlpha
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dockApps.forEachIndexed { slotIdx, app ->
                            MovableDockTileItem(
                                app = app,
                                slotIdx = slotIdx,
                                iconSize = dockIconSize,
                                useIphoneIcons = lockState.useIphoneIcons,
                                editMode = editMode,
                                selectedForSwap = selectedMovePkg == app.pkg,
                                slotWidthPx = (dockBounds.width / 4f).coerceAtLeast(60f * pxDensity),
                                pxDensity = pxDensity,
                                onEnterEditMode = { editMode = true; selectedMovePkg = app.pkg },
                                onTap = {
                                    if (editMode) {
                                        if (selectedMovePkg != null && selectedMovePkg != app.pkg) {
                                            swapAppsInOrder(selectedMovePkg!!, app.pkg)
                                            selectedMovePkg = null
                                        } else if (selectedMovePkg == app.pkg) {
                                            selectedMovePkg = null
                                        } else {
                                            selectedMovePkg = app.pkg
                                        }
                                    } else {
                                        launchPackage(context, app.pkg)
                                    }
                                },
                                onDragHorizontalSlot = { dSlot ->
                                    val nextSlot = (slotIdx + dSlot).coerceIn(0, (dockApps.size - 1).coerceAtLeast(0))
                                    if (nextSlot != slotIdx) {
                                        moveAppWithinRange(app.pkg, nextSlot, 0, (dockApps.size - 1).coerceAtLeast(0))
                                    }
                                },
                                onDragUpToHome = {
                                    val curPageIdx = (pagerState.currentPage - 1).coerceIn(0, (homePages.size - 1).coerceAtLeast(0))
                                    val targetHomeApp = homePages.getOrNull(curPageIdx)?.lastOrNull() ?: gridPool.firstOrNull()
                                    if (targetHomeApp != null) {
                                        swapAppsInOrder(app.pkg, targetHomeApp.pkg)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        activeFolder?.let { folder ->
            Dialog(onDismissRequest = { activeFolder = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                val folderScale = remember(folder.id) { Animatable(0.72f) }
                val folderAlpha = remember(folder.id) { Animatable(0f) }
                LaunchedEffect(folder.id) { folderScale.animateTo(1f, spring(0.74f, Spring.StiffnessMediumLow * lockState.animationSpeed)) }
                LaunchedEffect(folder.id) { folderAlpha.animateTo(1f, spring(0.90f, Spring.StiffnessMedium * lockState.animationSpeed)) }

                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f * folderAlpha.value)).clickable { activeFolder = null }.padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.graphicsLayer { scaleX = folderScale.value; scaleY = folderScale.value; alpha = folderAlpha.value }
                    ) {
                        Text(folder.name, color = Color.White, fontSize = 26.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.Bold)
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 280.dp, max = 420.dp).clickable(enabled = false) {},
                            cornerRadius = 38.dp,
                            glassAlpha = (lockState.glassAlpha + 0.04f).coerceAtMost(0.45f),
                            borderAlpha = (lockState.borderAlpha + 0.15f).coerceAtMost(0.95f)
                        ) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                contentPadding = PaddingValues(18.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(folder.apps, key = { it.pkg }) { app ->
                                    AppTileItem(app, iconSize, lockState.showAppLabels, lockState.useIphoneIcons, iosMediumFont) {
                                        activeFolder = null; launchPackage(context, app.pkg)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showSearch) {
            Dialog(onDismissRequest = { showSearch = false; searchQuery = "" }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                val filtered = remember(orderedApps, searchQuery) {
                    if (searchQuery.isBlank()) orderedApps.take(12) else orderedApps.filter { it.name.contains(searchQuery, ignoreCase = true) }
                }
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.34f)).clickable { showSearch = false; searchQuery = "" }.statusBarsPadding().padding(18.dp)
                ) {
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = false) {},
                        cornerRadius = 28.dp, glassAlpha = (lockState.glassAlpha + 0.10f).coerceAtMost(0.48f), borderAlpha = lockState.borderAlpha
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            OutlinedTextField(
                                value = searchQuery, onValueChange = { searchQuery = it },
                                placeholder = { Text("Search apps...", color = Color.White.copy(0.65f)) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color.White.copy(0.75f), unfocusedBorderColor = Color.White.copy(0.35f)),
                                shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()
                            )
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(4), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 360.dp)
                            ) {
                                items(filtered, key = { it.pkg }) { app ->
                                    AppTileItem(app, iconSize, true, lockState.useIphoneIcons, iosMediumFont) {
                                        showSearch = false; searchQuery = ""; launchPackage(context, app.pkg)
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MovableDockTileItem(
    app: HomeAppItem,
    slotIdx: Int,
    iconSize: Dp,
    useIphoneIcons: Boolean,
    editMode: Boolean,
    selectedForSwap: Boolean,
    slotWidthPx: Float,
    pxDensity: Float,
    onEnterEditMode: () -> Unit,
    onTap: () -> Unit,
    onDragHorizontalSlot: (Int) -> Unit,
    onDragUpToHome: () -> Unit
) {
    val jiggleState = if (editMode) {
        val j = rememberInfiniteTransition(label = "dockJiggle")
        j.animateFloat(-2.0f, 2.0f, infiniteRepeatable(tween(135, easing = LinearEasing), RepeatMode.Reverse), label = "dockJiggleDeg")
    } else null

    var dragX by remember(app.pkg, editMode) { mutableFloatStateOf(0f) }
    var dragY by remember(app.pkg, editMode) { mutableFloatStateOf(0f) }
    var dragging by remember(app.pkg, editMode) { mutableStateOf(false) }

    val editMod = if (editMode) {
        Modifier
            .zIndex(if (dragging) 20f else 1f)
            .graphicsLayer {
                translationX = dragX
                translationY = dragY
                val sc = if (dragging) 1.15f else if (selectedForSwap) 1.07f else 1f
                scaleX = sc; scaleY = sc
                rotationZ = if (!dragging) (jiggleState?.value ?: 0f) else 0f
            }
            .pointerInput(app.pkg, slotWidthPx) {
                detectDragGestures(
                    onDragStart = { dragging = true; dragX = 0f; dragY = 0f },
                    onDragCancel = { dragging = false; dragX = 0f; dragY = 0f },
                    onDragEnd = {
                        val upThreshold = -52f * pxDensity
                        val finalX = dragX
                        val finalY = dragY
                        dragging = false; dragX = 0f; dragY = 0f
                        if (finalY < upThreshold) {
                            onDragUpToHome()
                        } else if (abs(finalX) > slotWidthPx * 0.45f) {
                            onDragHorizontalSlot((finalX / slotWidthPx).roundToInt())
                        }
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        dragX += amount.x
                        dragY += amount.y
                    }
                )
            }
    } else Modifier

    Box(
        modifier = Modifier
            .then(editMod)
            .then(
                if (selectedForSwap && editMode) Modifier.border(2.dp, Color(0xFF64D2FF), RoundedCornerShape((iconSize.value * 0.24f).dp))
                else Modifier
            )
            .combinedClickable(onClick = onTap, onLongClick = onEnterEditMode)
    ) {
        IosAppIconView(app = app, size = iconSize, useIphoneIcons = useIphoneIcons)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MovableAppTileItem(
    app: HomeAppItem,
    iconSize: Dp,
    showLabel: Boolean,
    useIphoneIcons: Boolean,
    editMode: Boolean,
    selectedForSwap: Boolean,
    cellWidthPx: Float,
    cellHeightPx: Float,
    dockBounds: Rect,
    pxDensity: Float,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    onEnterEditMode: () -> Unit,
    onTap: () -> Unit,
    onDropToDockSlot: (Int) -> Unit,
    onDragDropDelta: (dCol: Int, dRow: Int) -> Unit
) {
    val jiggleState = if (editMode) {
        val jiggleAnim = rememberInfiniteTransition(label = "jiggle")
        jiggleAnim.animateFloat(-2.0f, 2.0f, infiniteRepeatable(tween(135, easing = LinearEasing), RepeatMode.Reverse), label = "jiggleDeg")
    } else null

    var tilePos by remember { mutableStateOf(Offset.Zero) }
    var dragX by remember(app.pkg, editMode) { mutableFloatStateOf(0f) }
    var dragY by remember(app.pkg, editMode) { mutableFloatStateOf(0f) }
    var dragging by remember(app.pkg, editMode) { mutableStateOf(false) }

    val editModifier = if (editMode) {
        Modifier
            .zIndex(if (dragging) 15f else 0f)
            .onGloballyPositioned { tilePos = it.positionInRoot() }
            .graphicsLayer {
                translationX = dragX
                translationY = dragY
                val sc = if (dragging) 1.14f else if (selectedForSwap) 1.06f else 1f
                scaleX = sc; scaleY = sc
                rotationZ = if (!dragging) (jiggleState?.value ?: 0f) else 0f
            }
            .pointerInput(app.pkg, cellWidthPx, cellHeightPx, dockBounds) {
                detectDragGestures(
                    onDragStart = { dragging = true; dragX = 0f; dragY = 0f },
                    onDragCancel = { dragging = false; dragX = 0f; dragY = 0f },
                    onDragEnd = {
                        val dropX = tilePos.x + dragX + cellWidthPx * 0.5f
                        val dropY = tilePos.y + dragY + cellHeightPx * 0.5f
                        val dCol = (dragX / cellWidthPx.coerceAtLeast(1f)).roundToInt()
                        val dRow = (dragY / cellHeightPx.coerceAtLeast(1f)).roundToInt()
                        dragging = false; dragX = 0f; dragY = 0f

                        if (dockBounds != Rect.Zero && dropY >= dockBounds.top - 28f * pxDensity) {
                            val slot = (((dropX - dockBounds.left) / dockBounds.width.coerceAtLeast(1f)) * 4f).toInt().coerceIn(0, 3)
                            onDropToDockSlot(slot)
                        } else if (dCol != 0 || dRow != 0) {
                            onDragDropDelta(dCol, dRow)
                        }
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        dragX += amount.x
                        dragY += amount.y
                    }
                )
            }
    } else Modifier

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(editModifier)
            .combinedClickable(onClick = onTap, onLongClick = onEnterEditMode)
    ) {
        Box(
            modifier = Modifier.then(
                if (selectedForSwap && editMode) Modifier.border(2.dp, Color(0xFF64D2FF), RoundedCornerShape((iconSize.value * 0.24f).dp))
                else Modifier
            )
        ) {
            IosAppIconView(app = app, size = iconSize, useIphoneIcons = useIphoneIcons)
        }
        if (showLabel) {
            Text(
                text = app.name, color = Color.White, fontSize = 11.sp, fontFamily = fontFamily,
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun GlassSettingsAppTile(iconSize: Dp, showLabel: Boolean, fontFamily: androidx.compose.ui.text.font.FontFamily, onClick: () -> Unit) {
    val context = LocalContext.current
    val customGlassIcon = remember { ExtractedIosIconCache.loadGlassAppIcon(context) }
    val corner = (iconSize.value * 0.24f).dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Box(
            modifier = Modifier.size(iconSize).clip(RoundedCornerShape(corner))
                .background(Brush.linearGradient(listOf(Color(0xFF42121D), Color(0xFF9E2A1E), Color(0xFF181B24)))),
            contentAlignment = Alignment.Center
        ) {
            if (customGlassIcon != null) {
                Image(bitmap = customGlassIcon, contentDescription = "Glass", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Text("Glass", color = Color.White, fontSize = 14.sp, fontFamily = fontFamily, fontWeight = FontWeight.Bold)
            }
        }
        if (showLabel) {
            Text("Glass", color = Color.White, fontSize = 11.sp, fontFamily = fontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun AppLibraryGlassPage(
    apps: List<HomeAppItem>,
    appLibIconSize: Dp,
    lockState: LockCustomState,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    onOpenSearch: () -> Unit,
    onOpenFolder: (AppFolderEntry) -> Unit,
    onLaunchApp: (String) -> Unit
) {
    val categories = remember(apps) {
        val grouped = apps.groupBy { it.category }
        val ordered = mutableListOf<AppFolderEntry>()
        iosCategoryOrder.forEach { catName ->
            val list = grouped[catName]
            if (!list.isNullOrEmpty()) ordered.add(AppFolderEntry("cat_$catName", catName, list))
        }
        grouped.forEach { (catName, list) ->
            if (catName !in iosCategoryOrder && list.isNotEmpty()) ordered.add(AppFolderEntry("cat_$catName", catName, list))
        }
        ordered
    }
    val miniCellSize = (appLibIconSize.value * 0.44f).dp

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, glassAlpha = lockState.glassAlpha, borderAlpha = lockState.borderAlpha, onClick = onOpenSearch) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Search, null, tint = Color.White.copy(0.85f), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("App Library", color = Color.White, fontSize = 14.sp, fontFamily = fontFamily, fontWeight = FontWeight.SemiBold)
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(categories, key = { it.id }) { cat ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LiquidGlassSurface(modifier = Modifier.fillMaxWidth().aspectRatio(1f), cornerRadius = 28.dp, glassAlpha = lockState.glassAlpha, borderAlpha = lockState.borderAlpha, onClick = { onOpenFolder(cat) }) {
                        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                cat.apps.getOrNull(0)?.let { app -> Box(Modifier.clickable { onLaunchApp(app.pkg) }) { IosAppIconView(app, appLibIconSize, lockState.useIphoneIcons) } } ?: Spacer(Modifier.size(appLibIconSize))
                                cat.apps.getOrNull(1)?.let { app -> Box(Modifier.clickable { onLaunchApp(app.pkg) }) { IosAppIconView(app, appLibIconSize, lockState.useIphoneIcons) } } ?: Spacer(Modifier.size(appLibIconSize))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                cat.apps.getOrNull(2)?.let { app -> Box(Modifier.clickable { onLaunchApp(app.pkg) }) { IosAppIconView(app, appLibIconSize, lockState.useIphoneIcons) } } ?: Spacer(Modifier.size(appLibIconSize))
                                if (cat.apps.size > 4) {
                                    val subApps = cat.apps.drop(3).take(4)
                                    Column(modifier = Modifier.size(appLibIconSize).clickable { onOpenFolder(cat) }, verticalArrangement = Arrangement.SpaceBetween) {
                                        for (r in 0..1) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                for (c in 0..1) {
                                                    val sApp = subApps.getOrNull(r * 2 + c)
                                                    if (sApp != null) IosAppIconView(sApp, miniCellSize, lockState.useIphoneIcons)
                                                    else Spacer(Modifier.size(miniCellSize))
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    cat.apps.getOrNull(3)?.let { app -> Box(Modifier.clickable { onLaunchApp(app.pkg) }) { IosAppIconView(app, appLibIconSize, lockState.useIphoneIcons) } } ?: Spacer(Modifier.size(appLibIconSize))
                                }
                            }
                        }
                    }
                    Text(cat.name, color = Color.White, fontSize = 12.sp, fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun FolderGlassTile(folder: AppFolderEntry, iconSize: Dp, lockState: LockCustomState, fontFamily: androidx.compose.ui.text.font.FontFamily, onClick: () -> Unit) {
    val corner = (iconSize.value * 0.24f).dp
    val miniSize = (iconSize.value * 0.36f).dp
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
        LiquidGlassSurface(modifier = Modifier.size(iconSize), cornerRadius = corner, glassAlpha = lockState.glassAlpha + 0.04f, borderAlpha = lockState.borderAlpha, onClick = onClick) {
            Column(modifier = Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.SpaceBetween) {
                folder.apps.take(4).chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        pair.forEach { app -> IosAppIconView(app, miniSize, lockState.useIphoneIcons) }
                        if (pair.size == 1) Spacer(Modifier.size(miniSize))
                    }
                }
            }
        }
        if (lockState.showAppLabels) {
            Text(folder.name, color = Color.White, fontSize = 11.sp, fontFamily = fontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun AppTileItem(app: HomeAppItem, iconSize: Dp, showLabel: Boolean, useIphoneIcons: Boolean, fontFamily: androidx.compose.ui.text.font.FontFamily, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        IosAppIconView(app = app, size = iconSize, useIphoneIcons = useIphoneIcons)
        if (showLabel) {
            Text(text = app.name, color = Color.White, fontSize = 11.sp, fontFamily = fontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

private fun launchPackage(context: Context, pkg: String) {
    runCatching { context.packageManager.getLaunchIntentForPackage(pkg)?.let { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(it) } }
}
