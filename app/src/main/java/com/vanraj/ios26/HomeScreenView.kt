package com.vanraj.ios26

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class AppFolderEntry(val id: String, val name: String, val apps: List<HomeAppItem>)

private val iosCategoryOrder = listOf(
    "Social", "AI & Productivity", "Entertainment", "Browsers & News",
    "Shopping & Finance", "Utilities", "Games", "Other"
)

private fun parsePersistentFolders(
    data: String,
    allOrdered: List<HomeAppItem>,
    byPkg: Map<String, HomeAppItem>
): List<AppFolderEntry> {
    if (data == "NONE") return emptyList()
    if (data.isBlank()) {
        val rest = allOrdered.drop(4)
        return if (rest.size >= 8) {
            listOf(
                AppFolderEntry("f_essentials", "Essentials", rest.take(4)),
                AppFolderEntry("f_more", "More Apps", rest.drop(4).take(4))
            )
        } else emptyList()
    }
    return data.split(";").mapNotNull { chunk ->
        val parts = chunk.split("|")
        if (parts.size < 3) return@mapNotNull null
        val id = parts[0].trim()
        val name = parts[1].trim().ifEmpty { "Folder" }
        val fApps = parts[2].split(",").mapNotNull { byPkg[it.trim()] }
        if (id.isNotEmpty() && fApps.isNotEmpty()) AppFolderEntry(id, name, fApps) else null
    }
}

private fun serializePersistentFolders(folders: List<AppFolderEntry>): String {
    val nonEmpty = folders.filter { it.apps.isNotEmpty() }
    if (nonEmpty.isEmpty()) return "NONE"
    return nonEmpty.joinToString(";") { f ->
        "${f.id}|${f.name.replace("|", "").replace(";", "")}|${f.apps.joinToString(",") { it.pkg }}"
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
fun HomeScreenView(
    apps: List<HomeAppItem>,
    lockState: LockCustomState,
    onUpdateLockState: (LockCustomState) -> Unit,
    onOpenLockScreen: () -> Unit,
    onOpenControlCenter: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onBackdropBlurRequested: (Boolean) -> Unit = {},
    onTodaySwipeBlurProgress: (Float) -> Unit = {},
    searchTrigger: Int = 0,
    homePressTrigger: Int = 0
) {
    val context = LocalContext.current
    val rootView = LocalView.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val pxDensity = LocalDensity.current.density
    val iosMediumFont = rememberIosTextFont(semiBold = false)
    val iosSemiFont = rememberIosTextFont(semiBold = true)

    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var widgetModalOpen by remember { mutableStateOf(false) }
    var activeFolderId by remember { mutableStateOf<String?>(null) }
    var activeLibraryFolder by remember { mutableStateOf<AppFolderEntry?>(null) }
    var folderEditMode by remember { mutableStateOf(false) }
    var showAddAppToFolderPicker by remember { mutableStateOf(false) }

    // iPhone 18 Pro Max Rubber-Band Home Screen App Open/Close Spring
    val homeRubberScale = remember { Animatable(1f) }
    val homeRubberAlpha = remember { Animatable(1f) }
    var launchingApp by remember { mutableStateOf<HomeAppItem?>(null) }
    var launchingRect by remember { mutableStateOf(Rect.Zero) }
    val launchGhostProgress = remember { Animatable(0f) }

    val homeReturnTick = LockScreenBus.homeReturnTrigger.intValue
    LaunchedEffect(homeReturnTick) {
        if (homeReturnTick > 0) {
            launchingApp = null
            homeRubberScale.snapTo(1.072f)
            homeRubberAlpha.snapTo(0.86f)
            launch {
                homeRubberScale.animateTo(
                    1f,
                    spring(dampingRatio = 0.62f, stiffness = (350f * lockState.animationSpeed).coerceIn(240f, 650f))
                )
            }
            launch {
                homeRubberAlpha.animateTo(1f, tween(210))
            }
        }
    }

    fun launchWithIosRubberBand(app: HomeAppItem, iconRect: Rect) {
        scope.launch {
            launchingApp = app
            launchingRect = iconRect
            launchGhostProgress.snapTo(0f)
            launch { launchGhostProgress.animateTo(1f, tween(190)) }
            launch {
                homeRubberScale.animateTo(
                    0.935f,
                    spring(dampingRatio = 0.68f, stiffness = (540f * lockState.animationSpeed).coerceIn(360f, 900f))
                )
            }
            launch { homeRubberAlpha.animateTo(0.85f, tween(120)) }
            delay(50L)
            launchPackageFromRect(context, rootView, app.pkg, iconRect)
            delay(280L)
            launchingApp = null
            homeRubberScale.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 380f))
            homeRubberAlpha.animateTo(1f, tween(160))
        }
    }

    // Proper iPhone Root-Level Floating Cross-Page Drag State
    var editMode by remember { mutableStateOf(false) }
    var selectedMovePkg by remember { mutableStateOf<String?>(null) }
    var floatingDragApp by remember { mutableStateOf<HomeAppItem?>(null) }
    var floatingDragPos by remember { mutableStateOf(Offset.Zero) }
    var dragFromDock by remember { mutableStateOf(false) }
    var hoveredFolderId by remember { mutableStateOf<String?>(null) }
    var hoveredDockSlot by remember { mutableIntStateOf(-1) }
    var rootBoxOrigin by remember { mutableStateOf(Offset.Zero) }
    var dockBounds by remember { mutableStateOf(Rect.Zero) }
    var gridBounds by remember { mutableStateOf(Rect.Zero) }
    val folderBoundsMap = remember { mutableStateMapOf<String, Rect>() }

    var batteryPct by remember { mutableIntStateOf(readBatteryLevel(context)) }
    var timeStr by remember { mutableStateOf(SimpleDateFormat("h:mm", Locale.getDefault()).format(Date())) }
    var dateStr by remember { mutableStateOf(SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = Date()
            timeStr = SimpleDateFormat("h:mm", Locale.getDefault()).format(now)
            dateStr = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now)
            val msToNextMin = 60_000L - (System.currentTimeMillis() % 60_000L)
            delay(msToNextMin.coerceAtLeast(1000L))
        }
    }

    var lastHandledSearchTrigger by remember { mutableIntStateOf(searchTrigger) }
    LaunchedEffect(searchTrigger) {
        if (searchTrigger > lastHandledSearchTrigger) {
            lastHandledSearchTrigger = searchTrigger
            showSearch = true
        } else {
            lastHandledSearchTrigger = searchTrigger
        }
    }
    LaunchedEffect(Unit) { batteryPct = readBatteryLevel(context) }

    val byPkg = remember(apps) { apps.associateBy { it.pkg } }

    val orderedApps = remember(apps, lockState.appOrderCsv) {
        if (lockState.appOrderCsv.isBlank()) apps
        else {
            val savedPkgs = lockState.appOrderCsv.split(",").filter { it.isNotBlank() }
            val result = mutableListOf<HomeAppItem>()
            savedPkgs.forEach { p -> byPkg[p]?.let { result.add(it) } }
            val seen = result.map { it.pkg }.toHashSet()
            apps.forEach { if (it.pkg !in seen) result.add(it) }
            result
        }
    }

    val folders = remember(lockState.foldersData, orderedApps, byPkg) {
        parsePersistentFolders(lockState.foldersData, orderedApps, byPkg)
    }
    val folderPkgSet = remember(folders) {
        folders.flatMap { it.apps }.map { it.pkg }.toHashSet()
    }

    val nonFolderApps = remember(orderedApps, folderPkgSet) {
        orderedApps.filter { it.pkg !in folderPkgSet }
    }
    val dockApps = remember(nonFolderApps) { nonFolderApps.take(4) }
    val gridApps = remember(nonFolderApps) { nonFolderApps.drop(4) }

    val gridCols = lockState.homeGridCols.coerceIn(3, 6)
    val gridRows = lockState.homeGridRows.coerceIn(4, 8)
    val pageCapacity = (gridCols * gridRows).coerceAtLeast(12)
    val p1PrefixCount = 1 + folders.size
    val p1Cap = (pageCapacity - p1PrefixCount).coerceAtLeast(gridCols)
    val homePages = remember(gridApps, p1Cap, pageCapacity) {
        if (gridApps.isEmpty()) listOf(emptyList())
        else {
            val first = gridApps.take(p1Cap)
            val rest = gridApps.drop(p1Cap).chunked(pageCapacity)
            listOf(first) + rest
        }
    }

    val totalPages = 1 + homePages.size + 1
    val pagerState = rememberPagerState(initialPage = 1.coerceAtMost(totalPages - 1), pageCount = { totalPages })

    LaunchedEffect(homePressTrigger) {
        if (homePressTrigger > 0) {
            showSearch = false
            activeFolderId = null
            activeLibraryFolder = null
            showAddAppToFolderPicker = false
            editMode = false
            selectedMovePkg = null
            floatingDragApp = null
            hoveredFolderId = null
            hoveredDockSlot = -1
            if (pagerState.currentPage != 1 && totalPages > 1) {
                pagerState.animateScrollToPage(1)
            }
            homeRubberScale.snapTo(1.045f)
            homeRubberScale.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 360f))
        }
    }

    fun saveLayout(newDock: List<HomeAppItem>, newGrid: List<HomeAppItem>, newFolders: List<AppFolderEntry>) {
        val folderAppsFlat = newFolders.flatMap { it.apps }
        val combined = newDock + newGrid + folderAppsFlat
        onUpdateLockState(
            lockState.copy(
                appOrderCsv = combined.joinToString(",") { it.pkg },
                foldersData = serializePersistentFolders(newFolders)
            )
        )
    }

    fun moveGridAppToIndex(pkg: String, targetGridIdx: Int) {
        val list = gridApps.toMutableList()
        val from = list.indexOfFirst { it.pkg == pkg }
        if (from < 0 || list.isEmpty()) return
        val dest = targetGridIdx.coerceIn(0, list.lastIndex)
        if (from == dest) return
        val item = list.removeAt(from)
        list.add(dest, item)
        saveLayout(dockApps, list, folders)
    }

    fun moveGridAppAcrossPage(pkg: String, pageDelta: Int) {
        val curHomePage = (pagerState.currentPage - 1).coerceIn(0, homePages.lastIndex)
        val targetHomePage = (curHomePage + pageDelta).coerceIn(0, homePages.lastIndex)
        if (targetHomePage == curHomePage) return
        val targetIdx = if (targetHomePage == 0) (p1Cap - 1).coerceAtMost(gridApps.lastIndex)
        else (p1Cap + (targetHomePage - 1) * pageCapacity).coerceIn(0, gridApps.lastIndex)
        moveGridAppToIndex(pkg, targetIdx)
        scope.launch { pagerState.animateScrollToPage(targetHomePage + 1) }
    }

    fun swapAnyTwoApps(pkgA: String, pkgB: String) {
        if (pkgA == pkgB) return
        val dList = dockApps.toMutableList()
        val gList = gridApps.toMutableList()
        val dA = dList.indexOfFirst { it.pkg == pkgA }
        val dB = dList.indexOfFirst { it.pkg == pkgB }
        val gA = gList.indexOfFirst { it.pkg == pkgA }
        val gB = gList.indexOfFirst { it.pkg == pkgB }
        when {
            dA >= 0 && dB >= 0 -> { val t = dList[dA]; dList[dA] = dList[dB]; dList[dB] = t }
            gA >= 0 && gB >= 0 -> { val t = gList[gA]; gList[gA] = gList[gB]; gList[gB] = t }
            dA >= 0 && gB >= 0 -> { val t = dList[dA]; dList[dA] = gList[gB]; gList[gB] = t }
            gA >= 0 && dB >= 0 -> { val t = gList[gA]; gList[gA] = dList[dB]; dList[dB] = t }
            else -> return
        }
        saveLayout(dList, gList, folders)
    }

    fun addAppToFolder(pkg: String, folderId: String) {
        val item = byPkg[pkg] ?: return
        if (pkg in folderPkgSet) return
        val newDock = dockApps.filter { it.pkg != pkg }.toMutableList()
        val newGrid = gridApps.filter { it.pkg != pkg }.toMutableList()
        if (newDock.size < 4 && newGrid.isNotEmpty()) newDock.add(newGrid.removeAt(0))
        val newFolders = folders.map { f ->
            if (f.id == folderId) f.copy(apps = f.apps + item) else f
        }
        saveLayout(newDock, newGrid, newFolders)
    }

    fun removeAppFromFolder(pkg: String, folderId: String) {
        val item = byPkg[pkg] ?: return
        val newFolders = folders.mapNotNull { f ->
            if (f.id != folderId) f
            else {
                val rem = f.apps.filter { it.pkg != pkg }
                if (rem.isEmpty()) null else f.copy(apps = rem)
            }
        }
        val curHomePage = (pagerState.currentPage - 1).coerceIn(0, homePages.lastIndex)
        val insertIdx = if (curHomePage == 0) 0 else (p1Cap + (curHomePage - 1) * pageCapacity).coerceIn(0, gridApps.size)
        val newGrid = gridApps.toMutableList().apply { add(insertIdx, item) }
        saveLayout(dockApps, newGrid, newFolders)
        if (newFolders.none { it.id == folderId }) {
            activeFolderId = null
            folderEditMode = false
        }
    }

    fun createNewFolderWithApp(pkg: String) {
        val item = byPkg[pkg] ?: return
        if (pkg in folderPkgSet) return
        val newDock = dockApps.filter { it.pkg != pkg }.toMutableList()
        val newGrid = gridApps.filter { it.pkg != pkg }.toMutableList()
        if (newDock.size < 4 && newGrid.isNotEmpty()) newDock.add(newGrid.removeAt(0))
        val newId = "f_${System.currentTimeMillis() % 100000}"
        val newFolders = folders + AppFolderEntry(newId, "Folder ${folders.size + 1}", listOf(item))
        saveLayout(newDock, newGrid, newFolders)
        selectedMovePkg = null
    }

    val activeHomeFolder = remember(folders, activeFolderId) { folders.firstOrNull { it.id == activeFolderId } }
    val overlayActive = showSearch || activeHomeFolder != null || activeLibraryFolder != null || widgetModalOpen
    LaunchedEffect(overlayActive) { onBackdropBlurRequested(overlayActive) }
    LaunchedEffect(pagerState) {
        snapshotFlow {
            val pos = pagerState.currentPage + pagerState.currentPageOffsetFraction
            (1f - pos).coerceIn(0f, 1f)
        }.collect { prog ->
            onTodaySwipeBlurProgress(prog)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .onGloballyPositioned { rootBoxOrigin = it.positionInRoot() }
    ) {
        val screenWidthPx = maxWidth.value * pxDensity
        val edgeZonePx = 46f * pxDensity

        // Continuous iPhone-style edge auto-flip while holding dragged icon near left/right edge
        val edgeDir = when {
            floatingDragApp == null -> 0
            floatingDragPos.x - rootBoxOrigin.x < edgeZonePx && pagerState.currentPage > 1 -> -1
            floatingDragPos.x - rootBoxOrigin.x > screenWidthPx - edgeZonePx && pagerState.currentPage < homePages.size -> 1
            else -> 0
        }
        LaunchedEffect(floatingDragApp?.pkg, edgeDir) {
            if (floatingDragApp != null && edgeDir != 0) {
                var firstFlip = true
                while (true) {
                    delay(if (firstFlip) 340L else 560L)
                    firstFlip = false
                    val nextP = (pagerState.currentPage + edgeDir).coerceIn(1, homePages.size)
                    if (nextP == pagerState.currentPage) break
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    pagerState.animateScrollToPage(nextP)
                }
            }
        }

        val colSpacing = if (gridCols >= 5) 4.dp else 6.dp
        val rowSpacing = when {
            gridRows >= 7 -> 5.dp
            gridRows == 6 -> 8.dp
            else -> 12.dp
        }
        val labelReserve = if (lockState.showAppLabels) 17.dp else 4.dp
        val safeMaxIconW = ((maxWidth - 12.dp - colSpacing * (gridCols - 1)) / gridCols.toFloat()).coerceIn(28.dp, 84.dp)
        val safeMaxIconH = (((maxHeight - 168.dp) / gridRows.toFloat()) - labelReserve - rowSpacing).coerceIn(28.dp, 84.dp)
        val safeMaxIcon = minOf(safeMaxIconW, safeMaxIconH)
        val iconSize = lockState.iconSizeDp.coerceIn(28f, 84f).dp.coerceAtMost(safeMaxIcon)
        val dockIconSize = lockState.iconSizeDp.coerceIn(34f, 68f).dp.coerceAtMost(((maxWidth - 68.dp) / 4f).coerceIn(34.dp, 68.dp))
        val folderInsideIconSize = lockState.folderIconSizeDp.coerceIn(32f, 82f).dp
        val appLibIconSize = lockState.appLibraryIconSizeDp.coerceIn(28f, 68f).dp.coerceAtMost(((maxWidth - 82.dp) / 4f).coerceIn(28.dp, 58.dp))
        val cellWidthPx = ((maxWidth.value - 12f) / gridCols.toFloat()) * pxDensity
        val cellHeightPx = (iconSize.value + labelReserve.value + rowSpacing.value) * pxDensity

        fun hitFolderAt(rootPt: Offset): String? {
            if (pagerState.currentPage != 1) return null
            folderBoundsMap.forEach { (fid, rect) ->
                if (rootPt.x >= rect.left - 14f && rootPt.x <= rect.right + 14f &&
                    rootPt.y >= rect.top - 14f && rootPt.y <= rect.bottom + 14f
                ) return fid
            }
            return null
        }

        fun hitDockSlotAt(rootPt: Offset): Int {
            if (dockBounds == Rect.Zero || rootPt.y < dockBounds.top - 22f * pxDensity) return -1
            return (((rootPt.x - dockBounds.left) / dockBounds.width.coerceAtLeast(1f)) * 4f).toInt().coerceIn(0, 3)
        }

        fun targetCellOnCurrentPage(rootPt: Offset): Pair<Int, Int>? {
            if (gridBounds == Rect.Zero || pagerState.currentPage !in 1..homePages.size) return null
            if (rootPt.y > gridBounds.bottom + 16f * pxDensity) return null
            val col = ((rootPt.x - gridBounds.left) / cellWidthPx.coerceAtLeast(1f)).toInt().coerceIn(0, gridCols - 1)
            val row = ((rootPt.y - gridBounds.top) / cellHeightPx.coerceAtLeast(1f)).toInt().coerceIn(0, gridRows - 1)
            return col to row
        }

        fun finishFloatingDrop(app: HomeAppItem, fromDock: Boolean, dropPt: Offset) {
            val hitF = hitFolderAt(dropPt)
            val hitD = hitDockSlotAt(dropPt)
            floatingDragApp = null
            hoveredFolderId = null
            hoveredDockSlot = -1
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

            when {
                hitF != null -> {
                    addAppToFolder(app.pkg, hitF)
                    selectedMovePkg = null
                }
                hitD >= 0 -> {
                    val targetDock = dockApps.getOrNull(hitD)
                    if (fromDock) {
                        val curSlot = dockApps.indexOfFirst { it.pkg == app.pkg }
                        if (curSlot >= 0 && curSlot != hitD && hitD < dockApps.size) {
                            val list = dockApps.toMutableList()
                            val moved = list.removeAt(curSlot)
                            list.add(hitD, moved)
                            saveLayout(list, gridApps, folders)
                        }
                    } else if (targetDock != null && targetDock.pkg != app.pkg) {
                        swapAnyTwoApps(app.pkg, targetDock.pkg)
                    }
                }
                else -> {
                    val landedPageIdx = (pagerState.currentPage - 1).coerceIn(0, homePages.lastIndex)
                    val cell = targetCellOnCurrentPage(dropPt) ?: (0 to 0)
                    val slotOnPage = cell.second * gridCols + cell.first
                    val targetGridIdx = if (landedPageIdx == 0) {
                        (slotOnPage - p1PrefixCount).coerceIn(0, (p1Cap - 1).coerceAtLeast(0))
                    } else {
                        p1Cap + (landedPageIdx - 1) * pageCapacity + slotOnPage
                    }
                    if (fromDock) {
                        val targetApp = gridApps.getOrNull(targetGridIdx.coerceIn(0, gridApps.lastIndex.coerceAtLeast(0)))
                        if (targetApp != null) swapAnyTwoApps(app.pkg, targetApp.pkg)
                    } else {
                        moveGridAppToIndex(app.pkg, targetGridIdx)
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 2.dp)
                .graphicsLayer {
                    scaleX = homeRubberScale.value
                    scaleY = homeRubberScale.value
                    alpha = homeRubberAlpha.value
                },
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (editMode) {
                val selApp = selectedMovePkg?.let { byPkg[it] }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (selApp != null) {
                            if (selApp.canUninstall) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFFFF453A))
                                        .clickable {
                                            val pkg = selApp.pkg
                                            editMode = false
                                            selectedMovePkg = null
                                            uninstallPackage(context, pkg)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text("Uninstall", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                LiquidGlassSurface(cornerRadius = 14.dp, glassAlpha = 0.26f, borderAlpha = 0.65f, onClick = {
                                    openAppDetails(context, selApp.pkg)
                                }) {
                                    Text("App Info", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                                }
                            }
                            if (selApp.pkg !in folderPkgSet) {
                                LiquidGlassSurface(cornerRadius = 14.dp, glassAlpha = 0.26f, borderAlpha = 0.65f, onClick = { createNewFolderWithApp(selApp.pkg) }) {
                                    Text("+ Folder", color = Color(0xFF64D2FF), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                                }
                            }
                            if (homePages.size > 1) {
                                LiquidGlassSurface(cornerRadius = 14.dp, glassAlpha = 0.26f, borderAlpha = 0.65f, onClick = { moveGridAppAcrossPage(selApp.pkg, -1) }) {
                                    Text("< Pg", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                                }
                                LiquidGlassSurface(cornerRadius = 14.dp, glassAlpha = 0.26f, borderAlpha = 0.65f, onClick = { moveGridAppAcrossPage(selApp.pkg, 1) }) {
                                    Text("Pg >", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                                }
                            }
                        } else {
                            Text("Drag icon to screen edge to switch page", color = Color.White, fontSize = 11.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    LiquidGlassSurface(cornerRadius = 16.dp, glassAlpha = 0.30f, borderAlpha = 0.74f, onClick = {
                        editMode = false
                        selectedMovePkg = null
                        floatingDragApp = null
                        hoveredFolderId = null
                        hoveredDockSlot = -1
                    }) {
                        Text("Done", color = Color.White, fontSize = 12.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            } else {
                Spacer(Modifier.height(0.dp))
            }

            val swipeSens = lockState.swipeSensitivity.coerceIn(0.5f, 2.5f)
            val crispFling = PagerDefaults.flingBehavior(
                state = pagerState,
                pagerSnapDistance = PagerSnapDistance.atMost(1),
                snapPositionalThreshold = (0.14f / swipeSens).coerceIn(0.06f, 0.16f),
                snapAnimationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = (1150f * swipeSens).coerceIn(950f, 1650f)
                )
            )
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = if (floatingDragApp != null) homePages.size.coerceIn(1, 6) else 1,
                userScrollEnabled = !editMode && floatingDragApp == null,
                flingBehavior = crispFling,
                contentPadding = PaddingValues(0.dp),
                pageSpacing = 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onGloballyPositioned { gridBounds = it.boundsInRoot() }
                    .clipToBounds()
            ) { page ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp)
                        .clipToBounds()
                ) {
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
                            val homePageIdx = page - 1
                            val pageApps = homePages[homePageIdx]
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(gridCols),
                                userScrollEnabled = false,
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(rowSpacing),
                                horizontalArrangement = Arrangement.spacedBy(colSpacing),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (homePageIdx == 0) {
                                    item(key = "glass_launcher_settings") {
                                        GlassSettingsAppTile(iconSize, lockState.showAppLabels, iosMediumFont, onOpenSettings)
                                    }
                                    if (folders.isNotEmpty()) {
                                        items(folders, key = { it.id }) { folder ->
                                            FolderGlassTile(
                                                folder = folder,
                                                iconSize = iconSize,
                                                lockState = lockState,
                                                highlighted = hoveredFolderId == folder.id,
                                                fontFamily = iosMediumFont,
                                                modifier = Modifier.onGloballyPositioned { coords ->
                                                    folderBoundsMap[folder.id] = coords.boundsInRoot()
                                                },
                                                onClick = {
                                                    val sel = selectedMovePkg
                                                    if (editMode && sel != null && sel !in folderPkgSet) {
                                                        addAppToFolder(sel, folder.id)
                                                        selectedMovePkg = null
                                                    } else {
                                                        activeFolderId = folder.id
                                                        folderEditMode = false
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                                items(pageApps, key = { it.pkg }, contentType = { "home_app" }) { app ->
                                    MovableAppTileItem(
                                        app = app,
                                        iconSize = iconSize,
                                        showLabel = lockState.showAppLabels,
                                        useIphoneIcons = lockState.useIphoneIcons,
                                        editMode = editMode,
                                        isBeingDragged = floatingDragApp?.pkg == app.pkg,
                                        selectedForSwap = selectedMovePkg == app.pkg,
                                        fontFamily = iosMediumFont,
                                        onEnterEditMode = { editMode = true; selectedMovePkg = app.pkg },
                                        onUninstallClick = {
                                            editMode = false
                                            selectedMovePkg = null
                                            uninstallPackage(context, app.pkg)
                                        },
                                        onStartFloatingDrag = { rootCenter ->
                                            floatingDragApp = app
                                            dragFromDock = false
                                            floatingDragPos = rootCenter
                                            hoveredFolderId = hitFolderAt(rootCenter)
                                            hoveredDockSlot = hitDockSlotAt(rootCenter)
                                        },
                                        onUpdateFloatingDrag = { rootCenter ->
                                            floatingDragPos = rootCenter
                                            hoveredFolderId = hitFolderAt(rootCenter)
                                            hoveredDockSlot = hitDockSlotAt(rootCenter)
                                        },
                                        onEndFloatingDrag = { rootCenter ->
                                            finishFloatingDrop(app, false, rootCenter)
                                        },
                                        onTap = { bounds ->
                                            if (editMode) {
                                                if (selectedMovePkg == null) selectedMovePkg = app.pkg
                                                else if (selectedMovePkg == app.pkg) selectedMovePkg = null
                                                else {
                                                    swapAnyTwoApps(selectedMovePkg!!, app.pkg)
                                                    selectedMovePkg = null
                                                }
                                            } else {
                                                launchWithIosRubberBand(app, bounds)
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
                                onOpenFolder = { activeLibraryFolder = it },
                                onLaunchApp = { appItem, rect -> launchWithIosRubberBand(appItem, rect) }
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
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

            // DRAGGABLE DOCK
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .zIndex(if (editMode) 15f else 1f)
                    .onGloballyPositioned { dockBounds = it.boundsInRoot() }
            ) {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth().height((dockIconSize + 22.dp).coerceAtLeast(74.dp)),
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
                                iconSize = dockIconSize,
                                useIphoneIcons = lockState.useIphoneIcons,
                                editMode = editMode,
                                isBeingDragged = floatingDragApp?.pkg == app.pkg,
                                isDropTarget = floatingDragApp != null && hoveredDockSlot == slotIdx,
                                selectedForSwap = selectedMovePkg == app.pkg,
                                onEnterEditMode = { editMode = true; selectedMovePkg = app.pkg },
                                onUninstallClick = {
                                    editMode = false
                                    selectedMovePkg = null
                                    uninstallPackage(context, app.pkg)
                                },
                                onStartFloatingDrag = { rootCenter ->
                                    floatingDragApp = app
                                    dragFromDock = true
                                    floatingDragPos = rootCenter
                                    hoveredDockSlot = hitDockSlotAt(rootCenter)
                                },
                                onUpdateFloatingDrag = { rootCenter ->
                                    floatingDragPos = rootCenter
                                    hoveredFolderId = hitFolderAt(rootCenter)
                                    hoveredDockSlot = hitDockSlotAt(rootCenter)
                                },
                                onEndFloatingDrag = { rootCenter ->
                                    finishFloatingDrop(app, true, rootCenter)
                                },
                                onTap = { bounds ->
                                    if (editMode) {
                                        if (selectedMovePkg != null && selectedMovePkg != app.pkg) {
                                            swapAnyTwoApps(selectedMovePkg!!, app.pkg)
                                            selectedMovePkg = null
                                        } else if (selectedMovePkg == app.pkg) {
                                            selectedMovePkg = null
                                        } else {
                                            selectedMovePkg = app.pkg
                                        }
                                    } else {
                                        launchWithIosRubberBand(app, bounds)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // TARGET DROP CELL HIGHLIGHT + EDGE AUTO-FLIP GLOW + FLOATING GHOST ICON
        floatingDragApp?.let { dragApp ->
            val targetCell = if (hoveredFolderId == null && hoveredDockSlot < 0) targetCellOnCurrentPage(floatingDragPos) else null
            if (targetCell != null && gridBounds != Rect.Zero) {
                val cx = (gridBounds.left - rootBoxOrigin.x) + targetCell.first * cellWidthPx + (cellWidthPx - iconSize.value * pxDensity) * 0.5f
                val cy = (gridBounds.top - rootBoxOrigin.y) + targetCell.second * cellHeightPx + 4f * pxDensity
                Box(
                    modifier = Modifier
                        .zIndex(80f)
                        .graphicsLayer { translationX = cx; translationY = cy }
                        .size(iconSize)
                        .clip(RoundedCornerShape((iconSize.value * 0.23f).dp))
                        .background(Color.White.copy(alpha = 0.22f))
                        .border(2.dp, Color(0xFF64D2FF), RoundedCornerShape((iconSize.value * 0.23f).dp))
                )
            }

            if (homePages.size > 1) {
                if (pagerState.currentPage > 1) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart).zIndex(90f).padding(start = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (edgeDir == -1) Color(0xFF0A84FF) else Color.Black.copy(alpha = 0.42f))
                            .padding(horizontal = 9.dp, vertical = 18.dp)
                    ) { Text("<", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                }
                if (pagerState.currentPage < homePages.size) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd).zIndex(90f).padding(end = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (edgeDir == 1) Color(0xFF0A84FF) else Color.Black.copy(alpha = 0.42f))
                            .padding(horizontal = 9.dp, vertical = 18.dp)
                    ) { Text(">", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                }
            }

            val halfPx = (iconSize.value * pxDensity) * 0.5f
            Box(
                modifier = Modifier
                    .zIndex(120f)
                    .graphicsLayer {
                        translationX = (floatingDragPos.x - rootBoxOrigin.x) - halfPx
                        translationY = (floatingDragPos.y - rootBoxOrigin.y) - halfPx
                        scaleX = 1.18f; scaleY = 1.18f
                        rotationZ = -2.2f; alpha = 0.96f
                    }
            ) {
                IosAppIconView(app = dragApp, size = iconSize, useIphoneIcons = lockState.useIphoneIcons)
            }
        }

        // iPhone 18 Pro Max Expanding Icon Launch Ripple Overlay
        launchingApp?.let { lApp ->
            if (launchingRect != Rect.Zero) {
                val p = launchGhostProgress.value
                val lSize = ((launchingRect.width / pxDensity).coerceIn(36f, 84f)).dp
                Box(
                    modifier = Modifier
                        .zIndex(130f)
                        .graphicsLayer {
                            translationX = launchingRect.left - rootBoxOrigin.x
                            translationY = launchingRect.top - rootBoxOrigin.y
                            val sc = 1f + p * 1.15f
                            scaleX = sc; scaleY = sc
                            alpha = (1f - p).coerceIn(0f, 1f)
                        }
                ) {
                    IosAppIconView(app = lApp, size = lSize, useIphoneIcons = lockState.useIphoneIcons)
                }
            }
        }
        // INTERACTIVE HOME FOLDER DIALOG
        activeHomeFolder?.let { folder ->
            Dialog(onDismissRequest = { activeFolderId = null; folderEditMode = false; showAddAppToFolderPicker = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                val folderScale = remember(folder.id) { Animatable(0.76f) }
                val folderAlpha = remember(folder.id) { Animatable(0f) }
                var cardBounds by remember { mutableStateOf(Rect.Zero) }
                LaunchedEffect(folder.id) { folderScale.animateTo(1f, spring(0.76f, Spring.StiffnessMediumLow * lockState.animationSpeed)) }
                LaunchedEffect(folder.id) { folderAlpha.animateTo(1f, spring(0.90f, Spring.StiffnessMedium * lockState.animationSpeed)) }

                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.34f * folderAlpha.value))
                        .clickable { activeFolderId = null; folderEditMode = false; showAddAppToFolderPicker = false }
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.graphicsLayer { scaleX = folderScale.value; scaleY = folderScale.value; alpha = folderAlpha.value }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(folder.name, color = Color.White, fontSize = 24.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LiquidGlassSurface(cornerRadius = 16.dp, glassAlpha = 0.28f, borderAlpha = 0.72f, onClick = {
                                    showAddAppToFolderPicker = !showAddAppToFolderPicker
                                }) {
                                    Text(if (showAddAppToFolderPicker) "Back" else "+ Add", color = Color(0xFF64D2FF), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                }
                                LiquidGlassSurface(cornerRadius = 16.dp, glassAlpha = 0.28f, borderAlpha = 0.72f, onClick = {
                                    folderEditMode = !folderEditMode
                                    showAddAppToFolderPicker = false
                                }) {
                                    Text(if (folderEditMode) "Done" else "Edit", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                }
                            }
                        }

                        LiquidGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 270.dp, max = 440.dp)
                                .onGloballyPositioned { cardBounds = it.boundsInRoot() }
                                .clickable(enabled = false) {},
                            cornerRadius = 36.dp,
                            glassAlpha = (lockState.glassAlpha + 0.05f).coerceAtMost(0.46f),
                            borderAlpha = (lockState.borderAlpha + 0.15f).coerceAtMost(0.95f)
                        ) {
                            if (showAddAppToFolderPicker) {
                                val outsideApps = remember(orderedApps, folderPkgSet) { orderedApps.filter { it.pkg !in folderPkgSet } }
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Tap any app to move into ${folder.name}:", color = Color.White.copy(0.88f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(3),
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp)
                                    ) {
                                        items(outsideApps, key = { it.pkg }) { outApp ->
                                            AppTileItem(outApp, folderInsideIconSize, lockState.showAppLabels, lockState.useIphoneIcons, iosMediumFont) { _ ->
                                                addAppToFolder(outApp.pkg, folder.id)
                                            }
                                        }
                                    }
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (folderEditMode) {
                                        Text("Tap 'Out' or drag icon outside box to move to Home", color = Color(0xFFFFD60A), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(3),
                                        verticalArrangement = Arrangement.spacedBy(16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)
                                    ) {
                                        items(folder.apps, key = { it.pkg }) { fApp ->
                                            FolderInsideAppTile(
                                                app = fApp,
                                                iconSize = folderInsideIconSize,
                                                showLabel = lockState.showAppLabels,
                                                useIphoneIcons = lockState.useIphoneIcons,
                                                folderEditMode = folderEditMode,
                                                cardBounds = cardBounds,
                                                fontFamily = iosMediumFont,
                                                onLongPress = { folderEditMode = true },
                                                onRemoveOut = { removeAppFromFolder(fApp.pkg, folder.id) },
                                                onLaunch = { rect ->
                                                    activeFolderId = null
                                                    folderEditMode = false
                                                    launchWithIosRubberBand(fApp, rect)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // APP LIBRARY CATEGORY FOLDER DIALOG
        activeLibraryFolder?.let { folder ->
            Dialog(onDismissRequest = { activeLibraryFolder = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)).clickable { activeLibraryFolder = null }.padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(folder.name, color = Color.White, fontSize = 24.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.Bold)
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 260.dp, max = 420.dp).clickable(enabled = false) {},
                            cornerRadius = 36.dp, glassAlpha = (lockState.glassAlpha + 0.05f).coerceAtMost(0.46f), borderAlpha = (lockState.borderAlpha + 0.15f).coerceAtMost(0.95f)
                        ) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3), contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(folder.apps, key = { it.pkg }) { app ->
                                    AppTileItem(app, folderInsideIconSize, lockState.showAppLabels, lockState.useIphoneIcons, iosMediumFont) { rect ->
                                        activeLibraryFolder = null
                                        launchWithIosRubberBand(app, rect)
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
                val focusRequester = remember { FocusRequester() }
                val keyboardController = LocalSoftwareKeyboardController.current
                val dialogView = LocalView.current
                val filtered = remember(orderedApps, searchQuery) {
                    if (searchQuery.isBlank()) orderedApps.take(12) else orderedApps.filter { it.name.contains(searchQuery, ignoreCase = true) }
                }

                LaunchedEffect(Unit) {
                    delay(120L)
                    runCatching { focusRequester.requestFocus() }
                    keyboardController?.show()
                    runCatching {
                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                        imm?.showSoftInput(dialogView, InputMethodManager.SHOW_IMPLICIT)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize().background(Color.Black.copy(alpha = 0.34f))
                        .clickable { keyboardController?.hide(); showSearch = false; searchQuery = "" }
                        .statusBarsPadding().imePadding().padding(18.dp)
                ) {
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = false) {},
                        cornerRadius = 28.dp, glassAlpha = (lockState.glassAlpha + 0.10f).coerceAtMost(0.48f), borderAlpha = lockState.borderAlpha
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search apps...", color = Color.White.copy(0.65f)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        filtered.firstOrNull()?.let { app ->
                                            keyboardController?.hide(); showSearch = false; searchQuery = ""
                                            launchWithIosRubberBand(app, Rect.Zero)
                                        }
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color.White.copy(0.75f), unfocusedBorderColor = Color.White.copy(0.35f)
                                ),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
                            )
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(4), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 320.dp)
                            ) {
                                items(filtered, key = { it.pkg }) { app ->
                                    AppTileItem(app, iconSize.coerceAtMost(58.dp), true, lockState.useIphoneIcons, iosMediumFont) { rect ->
                                        keyboardController?.hide(); showSearch = false; searchQuery = ""
                                        launchWithIosRubberBand(app, rect)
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
private fun FolderInsideAppTile(
    app: HomeAppItem,
    iconSize: Dp,
    showLabel: Boolean,
    useIphoneIcons: Boolean,
    folderEditMode: Boolean,
    cardBounds: Rect,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    onLongPress: () -> Unit,
    onRemoveOut: () -> Unit,
    onLaunch: (Rect) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var tileBounds by remember { mutableStateOf(Rect.Zero) }
    var dragX by remember(app.pkg, folderEditMode) { mutableFloatStateOf(0f) }
    var dragY by remember(app.pkg, folderEditMode) { mutableFloatStateOf(0f) }
    var dragging by remember(app.pkg, folderEditMode) { mutableStateOf(false) }
    val curBounds by rememberUpdatedState(cardBounds)
    val curFolderEdit by rememberUpdatedState(folderEditMode)
    val curOnLongPress by rememberUpdatedState(onLongPress)
    val curOnRemoveOut by rememberUpdatedState(onRemoveOut)
    val curOnLaunch by rememberUpdatedState(onLaunch)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (dragging) 20f else 1f)
            .onGloballyPositioned { tileBounds = it.boundsInRoot() }
            .graphicsLayer {
                translationX = dragX; translationY = dragY
                val sc = if (dragging) 1.12f else 1f
                scaleX = sc; scaleY = sc
            }
            .pointerInput(app.pkg) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    val slop = viewConfiguration.touchSlop
                    var activeDrag = false
                    if (!curFolderEdit) {
                        val early = withTimeoutOrNull(300L) {
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id }
                                if (ch == null || !ch.pressed) return@withTimeoutOrNull "UP"
                                val dx = ch.position.x - startPos.x; val dy = ch.position.y - startPos.y
                                if (dx * dx + dy * dy > slop * slop) return@withTimeoutOrNull "MOVED"
                            }
                        }
                        if (early == "UP") { curOnLaunch(tileBounds); return@awaitEachGesture }
                        if (early == "MOVED") return@awaitEachGesture
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        curOnLongPress()
                        activeDrag = true; dragging = true
                    }
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id }
                        if (ch == null || !ch.pressed) {
                            if (activeDrag) {
                                val dropY = tileBounds.top + dragY + 40f
                                dragging = false; dragX = 0f; dragY = 0f
                                if (curBounds != Rect.Zero && (dropY < curBounds.top - 10f || dropY > curBounds.bottom + 10f)) {
                                    curOnRemoveOut()
                                }
                            } else curOnRemoveOut()
                            break
                        }
                        val step = ch.position - ch.previousPosition
                        val tdx = ch.position.x - startPos.x; val tdy = ch.position.y - startPos.y
                        if (!activeDrag && tdx * tdx + tdy * tdy > slop * slop) { activeDrag = true; dragging = true }
                        if (activeDrag) { ch.consume(); dragX += step.x; dragY += step.y }
                    }
                }
            }
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            IosAppIconView(app = app, size = iconSize, useIphoneIcons = useIphoneIcons)
            if (folderEditMode) {
                Box(
                    modifier = Modifier
                        .offset(x = 5.dp, y = (-5).dp).clip(CircleShape)
                        .background(Color(0xFFFF453A)).clickable { onRemoveOut() }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) { Text("Out", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
            }
        }
        if (showLabel) {
            Text(text = app.name, color = Color.White, fontSize = 11.sp, fontFamily = fontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun MovableDockTileItem(
    app: HomeAppItem,
    iconSize: Dp,
    useIphoneIcons: Boolean,
    editMode: Boolean,
    isBeingDragged: Boolean,
    isDropTarget: Boolean,
    selectedForSwap: Boolean,
    onEnterEditMode: () -> Unit,
    onUninstallClick: () -> Unit,
    onStartFloatingDrag: (Offset) -> Unit,
    onUpdateFloatingDrag: (Offset) -> Unit,
    onEndFloatingDrag: (Offset) -> Unit,
    onTap: (Rect) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val jiggleState = if (editMode) {
        val j = rememberInfiniteTransition(label = "dockJiggle")
        j.animateFloat(-2.0f, 2.0f, infiniteRepeatable(tween(135, easing = LinearEasing), RepeatMode.Reverse), label = "dockJiggleDeg")
    } else null

    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var pressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.89f else if (isDropTarget) 1.09f else if (selectedForSwap && editMode) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 560f),
        label = "dockPress"
    )

    val curEdit by rememberUpdatedState(editMode)
    val curOnTap by rememberUpdatedState(onTap)
    val curOnEnterEdit by rememberUpdatedState(onEnterEditMode)
    val curOnStart by rememberUpdatedState(onStartFloatingDrag)
    val curOnUpdate by rememberUpdatedState(onUpdateFloatingDrag)
    val curOnEnd by rememberUpdatedState(onEndFloatingDrag)

    Box(
        contentAlignment = Alignment.TopStart,
        modifier = Modifier
            .onGloballyPositioned { coords = it }
            .graphicsLayer {
                scaleX = pressScale; scaleY = pressScale
                alpha = if (isBeingDragged) 0.14f else 1f
                rotationZ = if (editMode && !isBeingDragged) (jiggleState?.value ?: 0f) else 0f
            }
            .then(
                if ((selectedForSwap && editMode) || isDropTarget) Modifier.border(2.dp, Color(0xFF64D2FF), RoundedCornerShape((iconSize.value * 0.24f).dp))
                else Modifier
            )
            .pointerInput(app.pkg) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    val slop = viewConfiguration.touchSlop
                    pressed = true
                    var activeDrag = false
                    var lastRootPt = coords?.takeIf { it.isAttached }?.localToRoot(startPos) ?: Offset.Zero

                    if (!curEdit) {
                        val early = withTimeoutOrNull(290L) {
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id }
                                if (ch == null || !ch.pressed) return@withTimeoutOrNull "UP"
                                val dx = ch.position.x - startPos.x; val dy = ch.position.y - startPos.y
                                if (dx * dx + dy * dy > slop * slop) return@withTimeoutOrNull "MOVED"
                            }
                        }
                        if (early == "UP") {
                            pressed = false
                            curOnTap(coords?.takeIf { it.isAttached }?.boundsInRoot() ?: Rect.Zero)
                            return@awaitEachGesture
                        }
                        if (early == "MOVED") { pressed = false; return@awaitEachGesture }
                        pressed = false
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        curOnEnterEdit()
                        activeDrag = true
                        lastRootPt = coords?.takeIf { it.isAttached }?.localToRoot(startPos) ?: lastRootPt
                        curOnStart(lastRootPt)
                    }

                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id }
                        if (ch == null || !ch.pressed) {
                            pressed = false
                            if (activeDrag) curOnEnd(lastRootPt)
                            else curOnTap(coords?.takeIf { it.isAttached }?.boundsInRoot() ?: Rect.Zero)
                            break
                        }
                        val tdx = ch.position.x - startPos.x; val tdy = ch.position.y - startPos.y
                        if (!activeDrag && tdx * tdx + tdy * tdy > slop * slop) {
                            pressed = false; activeDrag = true; curOnEnterEdit()
                            lastRootPt = coords?.takeIf { it.isAttached }?.localToRoot(ch.position) ?: lastRootPt
                            curOnStart(lastRootPt)
                        }
                        if (activeDrag) {
                            ch.consume()
                            val pt = coords?.takeIf { it.isAttached }?.localToRoot(ch.position)
                            if (pt != null) { lastRootPt = pt; curOnUpdate(pt) }
                        }
                    }
                }
            }
    ) {
        IosAppIconView(app = app, size = iconSize, useIphoneIcons = useIphoneIcons)
        if (editMode && app.canUninstall && !isBeingDragged) {
            Box(
                modifier = Modifier
                    .offset(x = (-5).dp, y = (-5).dp).size(20.dp).clip(CircleShape)
                    .background(Color(0xFFFF453A)).border(1.dp, Color.White, CircleShape)
                    .clickable { onUninstallClick() },
                contentAlignment = Alignment.Center
            ) { Text("-", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 14.sp) }
        }
    }
}

@Composable
private fun MovableAppTileItem(
    app: HomeAppItem,
    iconSize: Dp,
    showLabel: Boolean,
    useIphoneIcons: Boolean,
    editMode: Boolean,
    isBeingDragged: Boolean,
    selectedForSwap: Boolean,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    onEnterEditMode: () -> Unit,
    onUninstallClick: () -> Unit,
    onStartFloatingDrag: (Offset) -> Unit,
    onUpdateFloatingDrag: (Offset) -> Unit,
    onEndFloatingDrag: (Offset) -> Unit,
    onTap: (Rect) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val jiggleState = if (editMode) {
        val jiggleAnim = rememberInfiniteTransition(label = "jiggle")
        jiggleAnim.animateFloat(-2.0f, 2.0f, infiniteRepeatable(tween(135, easing = LinearEasing), RepeatMode.Reverse), label = "jiggleDeg")
    } else null

    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var pressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.89f else if (selectedForSwap && editMode) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 560f),
        label = "appPress"
    )

    val curEdit by rememberUpdatedState(editMode)
    val curOnTap by rememberUpdatedState(onTap)
    val curOnEnterEdit by rememberUpdatedState(onEnterEditMode)
    val curOnStart by rememberUpdatedState(onStartFloatingDrag)
    val curOnUpdate by rememberUpdatedState(onUpdateFloatingDrag)
    val curOnEnd by rememberUpdatedState(onEndFloatingDrag)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords = it }
            .graphicsLayer {
                scaleX = pressScale; scaleY = pressScale
                alpha = if (isBeingDragged) 0.14f else 1f
                rotationZ = if (editMode && !isBeingDragged) (jiggleState?.value ?: 0f) else 0f
            }
            .pointerInput(app.pkg) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    val slop = viewConfiguration.touchSlop
                    pressed = true
                    var activeDrag = false
                    var lastRootPt = coords?.takeIf { it.isAttached }?.localToRoot(startPos) ?: Offset.Zero

                    if (!curEdit) {
                        val early = withTimeoutOrNull(290L) {
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id }
                                if (ch == null || !ch.pressed) return@withTimeoutOrNull "UP"
                                val dx = ch.position.x - startPos.x; val dy = ch.position.y - startPos.y
                                if (dx * dx + dy * dy > slop * slop) return@withTimeoutOrNull "MOVED"
                            }
                        }
                        if (early == "UP") {
                            pressed = false
                            curOnTap(coords?.takeIf { it.isAttached }?.boundsInRoot() ?: Rect.Zero)
                            return@awaitEachGesture
                        }
                        if (early == "MOVED") { pressed = false; return@awaitEachGesture }
                        pressed = false
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        curOnEnterEdit()
                        activeDrag = true
                        lastRootPt = coords?.takeIf { it.isAttached }?.localToRoot(startPos) ?: lastRootPt
                        curOnStart(lastRootPt)
                    }

                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id }
                        if (ch == null || !ch.pressed) {
                            pressed = false
                            if (activeDrag) curOnEnd(lastRootPt)
                            else curOnTap(coords?.takeIf { it.isAttached }?.boundsInRoot() ?: Rect.Zero)
                            break
                        }
                        val tdx = ch.position.x - startPos.x; val tdy = ch.position.y - startPos.y
                        if (!activeDrag && tdx * tdx + tdy * tdy > slop * slop) {
                            pressed = false; activeDrag = true; curOnEnterEdit()
                            lastRootPt = coords?.takeIf { it.isAttached }?.localToRoot(ch.position) ?: lastRootPt
                            curOnStart(lastRootPt)
                        }
                        if (activeDrag) {
                            ch.consume()
                            val pt = coords?.takeIf { it.isAttached }?.localToRoot(ch.position)
                            if (pt != null) { lastRootPt = pt; curOnUpdate(pt) }
                        }
                    }
                }
            }
    ) {
        Box(
            contentAlignment = Alignment.TopStart,
            modifier = Modifier.then(
                if (selectedForSwap && editMode) Modifier.border(2.dp, Color(0xFF64D2FF), RoundedCornerShape((iconSize.value * 0.24f).dp))
                else Modifier
            )
        ) {
            IosAppIconView(app = app, size = iconSize, useIphoneIcons = useIphoneIcons)
            if (editMode && app.canUninstall && !isBeingDragged) {
                Box(
                    modifier = Modifier
                        .offset(x = (-5).dp, y = (-5).dp).size(20.dp).clip(CircleShape)
                        .background(Color(0xFFFF453A)).border(1.dp, Color.White, CircleShape)
                        .clickable { onUninstallClick() },
                    contentAlignment = Alignment.Center
                ) { Text("-", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 14.sp) }
            }
        }
        if (showLabel) {
            Text(
                text = app.name, color = Color.White, fontSize = if (iconSize < 44.dp) 9.5.sp else 11.sp, fontFamily = fontFamily,
                style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.58f), Offset(0f, 1.5f), 4f)),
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
        verticalArrangement = Arrangement.spacedBy(3.dp),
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
            Text(
                "Glass", color = Color.White, fontSize = if (iconSize < 44.dp) 9.5.sp else 11.sp, fontFamily = fontFamily,
                style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.58f), Offset(0f, 1.5f), 4f)),
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
            )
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
    onLaunchApp: (HomeAppItem, Rect) -> Unit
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
                                cat.apps.getOrNull(0)?.let { app ->
                                    var b by remember { mutableStateOf(Rect.Zero) }
                                    Box(Modifier.onGloballyPositioned { b = it.boundsInRoot() }.clickable { onLaunchApp(app, b) }) { IosAppIconView(app, appLibIconSize, lockState.useIphoneIcons) }
                                } ?: Spacer(Modifier.size(appLibIconSize))
                                cat.apps.getOrNull(1)?.let { app ->
                                    var b by remember { mutableStateOf(Rect.Zero) }
                                    Box(Modifier.onGloballyPositioned { b = it.boundsInRoot() }.clickable { onLaunchApp(app, b) }) { IosAppIconView(app, appLibIconSize, lockState.useIphoneIcons) }
                                } ?: Spacer(Modifier.size(appLibIconSize))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                cat.apps.getOrNull(2)?.let { app ->
                                    var b by remember { mutableStateOf(Rect.Zero) }
                                    Box(Modifier.onGloballyPositioned { b = it.boundsInRoot() }.clickable { onLaunchApp(app, b) }) { IosAppIconView(app, appLibIconSize, lockState.useIphoneIcons) }
                                } ?: Spacer(Modifier.size(appLibIconSize))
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
                                    cat.apps.getOrNull(3)?.let { app ->
                                        var b by remember { mutableStateOf(Rect.Zero) }
                                        Box(Modifier.onGloballyPositioned { b = it.boundsInRoot() }.clickable { onLaunchApp(app, b) }) { IosAppIconView(app, appLibIconSize, lockState.useIphoneIcons) }
                                    } ?: Spacer(Modifier.size(appLibIconSize))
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
private fun FolderGlassTile(
    folder: AppFolderEntry,
    iconSize: Dp,
    lockState: LockCustomState,
    highlighted: Boolean = false,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val corner = (iconSize.value * 0.24f).dp
    val miniSize = (iconSize.value * 0.37f).dp
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp), modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.then(if (highlighted) Modifier.border(2.5.dp, Color(0xFF64D2FF), RoundedCornerShape(corner)) else Modifier)) {
            LiquidGlassSurface(modifier = Modifier.size(iconSize), cornerRadius = corner, glassAlpha = lockState.glassAlpha + 0.04f, borderAlpha = lockState.borderAlpha, onClick = onClick) {
                Column(modifier = Modifier.fillMaxSize().padding((iconSize.value * 0.10f).dp), verticalArrangement = Arrangement.SpaceBetween) {
                    folder.apps.take(4).chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            pair.forEach { app -> IosAppIconView(app, miniSize, lockState.useIphoneIcons) }
                            if (pair.size == 1) Spacer(Modifier.size(miniSize))
                        }
                    }
                }
            }
        }
        if (lockState.showAppLabels) {
            Text(
                folder.name, color = Color.White, fontSize = if (iconSize < 44.dp) 9.5.sp else 11.sp, fontFamily = fontFamily,
                style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.58f), Offset(0f, 1.5f), 4f)),
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AppTileItem(
    app: HomeAppItem,
    iconSize: Dp,
    showLabel: Boolean,
    useIphoneIcons: Boolean,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    onClick: (Rect) -> Unit
) {
    var bounds by remember { mutableStateOf(Rect.Zero) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.fillMaxWidth().onGloballyPositioned { bounds = it.boundsInRoot() }.clickable { onClick(bounds) }
    ) {
        IosAppIconView(app = app, size = iconSize, useIphoneIcons = useIphoneIcons)
        if (showLabel) {
            Text(text = app.name, color = Color.White, fontSize = 11.sp, fontFamily = fontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

private fun uninstallPackage(context: Context, pkg: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure { openAppDetails(context, pkg) }
}

private fun openAppDetails(context: Context, pkg: String) {
    runCatching {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

private fun launchPackageFromRect(context: Context, rootView: View, pkg: String, rect: Rect) {
    runCatching {
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (rect != Rect.Zero && rect.width > 4f && rect.height > 4f) {
            val opts = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                ActivityOptions.makeClipRevealAnimation(rootView, rect.left.roundToInt(), rect.top.roundToInt(), rect.width.roundToInt(), rect.height.roundToInt())
            } else {
                ActivityOptions.makeScaleUpAnimation(rootView, rect.left.roundToInt(), rect.top.roundToInt(), rect.width.roundToInt(), rect.height.roundToInt())
            }
            context.startActivity(intent, opts.toBundle())
        } else {
            context.startActivity(intent)
        }
    }.onFailure {
        runCatching {
            context.packageManager.getLaunchIntentForPackage(pkg)?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(it)
            }
        }
    }
}
