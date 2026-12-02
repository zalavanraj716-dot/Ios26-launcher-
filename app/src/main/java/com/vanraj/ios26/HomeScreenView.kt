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
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerDefaults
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
import kotlinx.coroutines.launch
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
    onTodaySwipeBlurProgress: (Float) -> Unit = {},
    searchTrigger: Int = 0,
    homePressTrigger: Int = 0
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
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

    var editMode by remember { mutableStateOf(false) }
    var selectedMovePkg by remember { mutableStateOf<String?>(null) }
    var hoveredFolderId by remember { mutableStateOf<String?>(null) }
    var dockBounds by remember { mutableStateOf(Rect.Zero) }
    val folderBoundsMap = remember { mutableStateMapOf<String, Rect>() }

    var batteryPct by remember { mutableIntStateOf(readBatteryLevel(context)) }
    val timeStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dateStr = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date()) }

    LaunchedEffect(searchTrigger) { if (searchTrigger > 0) showSearch = true }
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

    // Dock is always first 4 non-folder apps; Home Grid is all remaining non-folder apps
    val nonFolderApps = remember(orderedApps, folderPkgSet) {
        orderedApps.filter { it.pkg !in folderPkgSet }
    }
    val dockApps = remember(nonFolderApps) { nonFolderApps.take(4) }
    val gridApps = remember(nonFolderApps) { nonFolderApps.drop(4) }
    val gridIndexMap = remember(gridApps) { gridApps.withIndex().associate { it.value.pkg to it.index } }

    val gridCols = lockState.homeGridCols.coerceIn(3, 6)
    val gridRows = lockState.homeGridRows.coerceIn(4, 8)
    val pageCapacity = (gridCols * gridRows).coerceAtLeast(12)
    val p1PrefixCount = 1 + folders.size // Glass tile + Folders on Page 1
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
            if (pagerState.currentPage != 1 && totalPages > 1) {
                pagerState.animateScrollToPage(1)
            }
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
        // Keep 4 icons in Dock if a Dock icon was moved into a folder
        if (newDock.size < 4 && newGrid.isNotEmpty()) {
            newDock.add(newGrid.removeAt(0))
        }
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
    LaunchedEffect(overlayActive) {
        onBackdropBlurRequested(overlayActive)
    }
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
    ) {
        val screenWidthPx = maxWidth.value * pxDensity
        val colSpacing = if (gridCols >= 5) 4.dp else 6.dp
        val rowSpacing = when {
            gridRows >= 7 -> 5.dp
            gridRows == 6 -> 8.dp
            else -> 12.dp
        }
        val labelReserve = if (lockState.showAppLabels) 17.dp else 4.dp
        val safeMaxIconW = ((maxWidth - 28.dp - colSpacing * (gridCols - 1)) / gridCols.toFloat()).coerceIn(28.dp, 84.dp)
        val safeMaxIconH = (((maxHeight - 168.dp) / gridRows.toFloat()) - labelReserve - rowSpacing).coerceIn(28.dp, 84.dp)
        val safeMaxIcon = minOf(safeMaxIconW, safeMaxIconH)
        val iconSize = lockState.iconSizeDp.coerceIn(28f, 84f).dp.coerceAtMost(safeMaxIcon)
        val dockIconSize = lockState.iconSizeDp.coerceIn(34f, 68f).dp.coerceAtMost(((maxWidth - 68.dp) / 4f).coerceIn(34.dp, 68.dp))
        val folderInsideIconSize = lockState.folderIconSizeDp.coerceIn(32f, 82f).dp
        val appLibIconSize = lockState.appLibraryIconSizeDp.coerceIn(28f, 68f).dp.coerceAtMost(((maxWidth - 82.dp) / 4f).coerceIn(28.dp, 58.dp))
        val cellWidthPx = ((maxWidth.value - 28f) / gridCols.toFloat()) * pxDensity
        val cellHeightPx = (iconSize.value + labelReserve.value + rowSpacing.value) * pxDensity

        Column(
            modifier = Modifier.fillMaxSize().padding(vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (editMode) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        val selPkg = selectedMovePkg
                        if (selPkg != null && homePages.size > 1) {
                            LiquidGlassSurface(cornerRadius = 14.dp, glassAlpha = 0.26f, borderAlpha = 0.65f, onClick = { moveGridAppAcrossPage(selPkg, -1) }) {
                                Text("< Page", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                            LiquidGlassSurface(cornerRadius = 14.dp, glassAlpha = 0.26f, borderAlpha = 0.65f, onClick = { moveGridAppAcrossPage(selPkg, 1) }) {
                                Text("Page >", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                        if (selPkg != null && selPkg !in folderPkgSet) {
                            LiquidGlassSurface(cornerRadius = 14.dp, glassAlpha = 0.26f, borderAlpha = 0.65f, onClick = { createNewFolderWithApp(selPkg) }) {
                                Text("+ Folder", color = Color(0xFF64D2FF), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        } else if (selPkg == null) {
                            Text("Drag to edge, Dock, or Folder", color = Color.White, fontSize = 11.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    LiquidGlassSurface(cornerRadius = 16.dp, glassAlpha = 0.30f, borderAlpha = 0.74f, onClick = {
                        editMode = false
                        selectedMovePkg = null
                        hoveredFolderId = null
                    }) {
                        Text("Done", color = Color.White, fontSize = 12.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                    }
                }
            } else {
                Spacer(Modifier.height(4.dp))
            }

            val swipeSens = lockState.swipeSensitivity.coerceIn(0.5f, 2.5f)
            val crispFling = PagerDefaults.flingBehavior(
                state = pagerState,
                pagerSnapDistance = PagerSnapDistance.atMost(1),
                snapPositionalThreshold = (0.42f / swipeSens).coerceIn(0.10f, 0.50f),
                snapAnimationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = (760f * swipeSens).coerceIn(550f, 1450f)
                )
            )
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                userScrollEnabled = !editMode,
                flingBehavior = crispFling,
                contentPadding = PaddingValues(0.dp),
                pageSpacing = 0.dp,
                modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds()
            ) { page ->
                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp).clipToBounds()) {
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
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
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
                                                modifier = if (editMode) Modifier.onGloballyPositioned { coords ->
                                                    folderBoundsMap[folder.id] = coords.boundsInRoot()
                                                } else Modifier,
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
                                    val gridIdx = gridIndexMap[app.pkg] ?: 0
                                    MovableAppTileItem(
                                        app = app,
                                        iconSize = iconSize,
                                        showLabel = lockState.showAppLabels,
                                        useIphoneIcons = lockState.useIphoneIcons,
                                        editMode = editMode,
                                        selectedForSwap = selectedMovePkg == app.pkg,
                                        cellWidthPx = cellWidthPx,
                                        cellHeightPx = cellHeightPx,
                                        screenWidthPx = screenWidthPx,
                                        dockBounds = dockBounds,
                                        folderBounds = if (editMode) folderBoundsMap else emptyMap(),
                                        pxDensity = pxDensity,
                                        fontFamily = iosMediumFont,
                                        onEnterEditMode = { editMode = true; selectedMovePkg = app.pkg },
                                        onHoverFolderChanged = { hoveredFolderId = it },
                                        onTap = {
                                            if (editMode) {
                                                if (selectedMovePkg == null) selectedMovePkg = app.pkg
                                                else if (selectedMovePkg == app.pkg) selectedMovePkg = null
                                                else {
                                                    swapAnyTwoApps(selectedMovePkg!!, app.pkg)
                                                    selectedMovePkg = null
                                                }
                                            } else {
                                                launchPackage(context, app.pkg)
                                            }
                                        },
                                        onDropToFolder = { fid ->
                                            hoveredFolderId = null
                                            addAppToFolder(app.pkg, fid)
                                            selectedMovePkg = null
                                        },
                                        onDropToDockSlot = { dockSlot ->
                                            hoveredFolderId = null
                                            val targetDock = dockApps.getOrNull(dockSlot)
                                            if (targetDock != null) swapAnyTwoApps(app.pkg, targetDock.pkg)
                                        },
                                        onDragEdgePageFlip = { dir ->
                                            hoveredFolderId = null
                                            moveGridAppAcrossPage(app.pkg, dir)
                                        },
                                        onDragDropDelta = { dCol, dRow ->
                                            hoveredFolderId = null
                                            val deltaSlots = dRow * gridCols + dCol
                                            if (deltaSlots != 0) moveGridAppToIndex(app.pkg, gridIdx + deltaSlots)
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

            // DRAGGABLE DOCK
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .zIndex(if (editMode) 15f else 1f)
                    .then(if (editMode) Modifier.onGloballyPositioned { dockBounds = it.boundsInRoot() } else Modifier)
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
                                selectedForSwap = selectedMovePkg == app.pkg,
                                slotWidthPx = (dockBounds.width / 4f).coerceAtLeast(60f * pxDensity),
                                pxDensity = pxDensity,
                                onEnterEditMode = { editMode = true; selectedMovePkg = app.pkg },
                                onTap = {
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
                                        launchPackage(context, app.pkg)
                                    }
                                },
                                onDragHorizontalSlot = { dSlot ->
                                    val nextSlot = (slotIdx + dSlot).coerceIn(0, (dockApps.size - 1).coerceAtLeast(0))
                                    if (nextSlot != slotIdx) {
                                        val list = dockApps.toMutableList()
                                        val item = list.removeAt(slotIdx)
                                        list.add(nextSlot, item)
                                        saveLayout(list, gridApps, folders)
                                    }
                                },
                                onDragUpToHome = {
                                    val curPageIdx = (pagerState.currentPage - 1).coerceIn(0, (homePages.size - 1).coerceAtLeast(0))
                                    val targetHomeApp = homePages.getOrNull(curPageIdx)?.lastOrNull() ?: gridApps.firstOrNull()
                                    if (targetHomeApp != null) swapAnyTwoApps(app.pkg, targetHomeApp.pkg)
                                }
                            )
                        }
                    }
                }
            }
        }

        // INTERACTIVE HOME FOLDER DIALOG (Drag app OUT, tap Out badge, or tap + Add to pull outside apps IN!)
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
                                            AppTileItem(outApp, folderInsideIconSize, lockState.showAppLabels, lockState.useIphoneIcons, iosMediumFont) {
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
                                                onLaunch = {
                                                    activeFolderId = null
                                                    folderEditMode = false
                                                    launchPackage(context, fApp.pkg)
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
                                    AppTileItem(app, folderInsideIconSize, lockState.showAppLabels, lockState.useIphoneIcons, iosMediumFont) {
                                        activeLibraryFolder = null; launchPackage(context, app.pkg)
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
                                    AppTileItem(app, iconSize.coerceAtMost(58.dp), true, lockState.useIphoneIcons, iosMediumFont) {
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
    onLaunch: () -> Unit
) {
    var tilePos by remember { mutableStateOf(Offset.Zero) }
    var dragX by remember(app.pkg, folderEditMode) { mutableFloatStateOf(0f) }
    var dragY by remember(app.pkg, folderEditMode) { mutableFloatStateOf(0f) }
    var dragging by remember(app.pkg, folderEditMode) { mutableStateOf(false) }
    val curBounds by rememberUpdatedState(cardBounds)

    val dragMod = if (folderEditMode) {
        Modifier
            .zIndex(if (dragging) 20f else 1f)
            .onGloballyPositioned { tilePos = it.positionInRoot() }
            .graphicsLayer {
                translationX = dragX
                translationY = dragY
                val sc = if (dragging) 1.12f else 1f
                scaleX = sc; scaleY = sc
            }
            .pointerInput(app.pkg) {
                detectDragGestures(
                    onDragStart = { dragging = true; dragX = 0f; dragY = 0f },
                    onDragCancel = { dragging = false; dragX = 0f; dragY = 0f },
                    onDragEnd = {
                        val dropY = tilePos.y + dragY + 40f
                        dragging = false; dragX = 0f; dragY = 0f
                        if (curBounds != Rect.Zero && (dropY < curBounds.top - 10f || dropY > curBounds.bottom + 10f)) {
                            onRemoveOut()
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
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(dragMod)
            .combinedClickable(
                onClick = { if (folderEditMode) onRemoveOut() else onLaunch() },
                onLongClick = onLongPress
            )
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            IosAppIconView(app = app, size = iconSize, useIphoneIcons = useIphoneIcons)
            if (folderEditMode) {
                Box(
                    modifier = Modifier
                        .offset(x = 5.dp, y = (-5).dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF453A))
                        .clickable { onRemoveOut() }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Out", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (showLabel) {
            Text(text = app.name, color = Color.White, fontSize = if (iconSize < 44.dp) 9.5.sp else 11.sp, fontFamily = fontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MovableDockTileItem(
    app: HomeAppItem,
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
    screenWidthPx: Float,
    dockBounds: Rect,
    folderBounds: Map<String, Rect>,
    pxDensity: Float,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    onEnterEditMode: () -> Unit,
    onHoverFolderChanged: (String?) -> Unit,
    onTap: () -> Unit,
    onDropToFolder: (String) -> Unit,
    onDropToDockSlot: (Int) -> Unit,
    onDragEdgePageFlip: (Int) -> Unit,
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

    val curDock by rememberUpdatedState(dockBounds)
    val curFolders by rememberUpdatedState(folderBounds)

    fun hitFolder(x: Float, y: Float): String? {
        curFolders.forEach { (fid, rect) ->
            if (x >= rect.left - 12f && x <= rect.right + 12f && y >= rect.top - 12f && y <= rect.bottom + 12f) {
                return fid
            }
        }
        return null
    }

    val editModifier = if (editMode) {
        Modifier
            .zIndex(if (dragging) 18f else 0f)
            .onGloballyPositioned { tilePos = it.positionInRoot() }
            .graphicsLayer {
                translationX = dragX
                translationY = dragY
                val sc = if (dragging) 1.14f else if (selectedForSwap) 1.06f else 1f
                scaleX = sc; scaleY = sc
                rotationZ = if (!dragging) (jiggleState?.value ?: 0f) else 0f
            }
            .pointerInput(app.pkg, cellWidthPx, cellHeightPx, screenWidthPx) {
                detectDragGestures(
                    onDragStart = { dragging = true; dragX = 0f; dragY = 0f },
                    onDragCancel = { dragging = false; dragX = 0f; dragY = 0f; onHoverFolderChanged(null) },
                    onDragEnd = {
                        val dropX = tilePos.x + dragX + cellWidthPx * 0.5f
                        val dropY = tilePos.y + dragY + cellHeightPx * 0.5f
                        val dCol = (dragX / cellWidthPx.coerceAtLeast(1f)).roundToInt()
                        val dRow = (dragY / cellHeightPx.coerceAtLeast(1f)).roundToInt()
                        val edgeMargin = 38f * pxDensity
                        val hitF = hitFolder(dropX, dropY)
                        dragging = false; dragX = 0f; dragY = 0f
                        onHoverFolderChanged(null)

                        when {
                            hitF != null -> onDropToFolder(hitF)
                            curDock != Rect.Zero && dropY >= curDock.top - 26f * pxDensity -> {
                                val slot = (((dropX - curDock.left) / curDock.width.coerceAtLeast(1f)) * 4f).toInt().coerceIn(0, 3)
                                onDropToDockSlot(slot)
                            }
                            dropX < edgeMargin -> onDragEdgePageFlip(-1)
                            dropX > screenWidthPx - edgeMargin -> onDragEdgePageFlip(1)
                            dCol != 0 || dRow != 0 -> onDragDropDelta(dCol, dRow)
                        }
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        dragX += amount.x
                        dragY += amount.y
                        val cx = tilePos.x + dragX + cellWidthPx * 0.5f
                        val cy = tilePos.y + dragY + cellHeightPx * 0.5f
                        onHoverFolderChanged(hitFolder(cx, cy))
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
                text = app.name, color = Color.White, fontSize = if (iconSize < 44.dp) 9.5.sp else 11.sp, fontFamily = fontFamily,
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
            Text("Glass", color = Color.White, fontSize = if (iconSize < 44.dp) 9.5.sp else 11.sp, fontFamily = fontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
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
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp), modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier.then(
                if (highlighted) Modifier.border(2.5.dp, Color(0xFF64D2FF), RoundedCornerShape(corner)) else Modifier
            )
        ) {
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
            Text(folder.name, color = Color.White, fontSize = if (iconSize < 44.dp) 9.5.sp else 11.sp, fontFamily = fontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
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
            Text(text = app.name, color = Color.White, fontSize = if (iconSize < 44.dp) 9.5.sp else 11.sp, fontFamily = fontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

private fun launchPackage(context: Context, pkg: String) {
    runCatching { context.packageManager.getLaunchIntentForPackage(pkg)?.let { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(it) } }
}
