package com.vanraj.ios26

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.SimpleDateFormat
import java.util.*

data class AppFolderEntry(val id: String, val name: String, val apps: List<HomeAppItem>)

@Composable
fun HomeScreenView(
    apps: List<HomeAppItem>,
    lockState: LockCustomState,
    onUpdateLockState: (LockCustomState) -> Unit,
    onOpenLockScreen: () -> Unit,
    onOpenControlCenter: () -> Unit = {},
    onBackdropBlurRequested: (Boolean) -> Unit = {},
    searchTrigger: Int = 0
) {
    val context = LocalContext.current
    val iosMediumFont = rememberIosTextFont(semiBold = false)
    val iosSemiFont = rememberIosTextFont(semiBold = true)

    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var widgetModalOpen by remember { mutableStateOf(false) }
    var activeFolder by remember { mutableStateOf<AppFolderEntry?>(null) }
    var batteryPct by remember { mutableIntStateOf(readBatteryLevel(context)) }
    val timeStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dateStr = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date()) }

    LaunchedEffect(searchTrigger) { if (searchTrigger > 0) showSearch = true }
    LaunchedEffect(Unit) { batteryPct = readBatteryLevel(context) }

    val dockApps = remember(apps) { apps.take(4) }
    val remainingApps = remember(apps) { apps.drop(4) }
    val folders = remember(remainingApps) {
        if (remainingApps.size >= 4) {
            listOf(
                AppFolderEntry("f_essentials", "Essentials", remainingApps.take(6)),
                AppFolderEntry("f_more", "More Apps", remainingApps.drop(6).take(6))
            ).filter { it.apps.isNotEmpty() }
        } else emptyList()
    }
    val gridPool = remember(remainingApps) { remainingApps.drop(6) }
    val homePages = remember(gridPool) { if (gridPool.isEmpty()) listOf(emptyList()) else gridPool.chunked(20) }

    val totalPages = 1 + homePages.size + 1
    val pagerState = rememberPagerState(initialPage = 1.coerceAtMost(totalPages - 1), pageCount = { totalPages })

    val overlayActive = showSearch || activeFolder != null || widgetModalOpen
    LaunchedEffect(pagerState.currentPage, overlayActive) {
        onBackdropBlurRequested(pagerState.currentPage == 0 || overlayActive)
    }

    val overlayBlurDp by animateFloatAsState(
        targetValue = if (overlayActive) lockState.backdropBlurDp.coerceIn(0f, 40f) else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
        label = "homeOverlayBlur"
    )

    val iconSize = lockState.iconSizeDp.coerceIn(44f, 72f).dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .blur(overlayBlurDp.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(4.dp))

        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
            when {
                page == 0 -> {
                    IosTodayWidgetPage(
                        timeStr = timeStr,
                        dateStr = dateStr,
                        batteryPct = batteryPct,
                        suggestions = apps.take(8),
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
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize().padding(top = 6.dp)
                    ) {
                        if (page == 1 && folders.isNotEmpty()) {
                            items(folders, key = { it.id }) { folder ->
                                FolderGlassTile(folder, iconSize, lockState, iosMediumFont) { activeFolder = folder }
                            }
                        }
                        items(pageApps, key = { it.pkg }) { app ->
                            AppTileItem(app, iconSize, showLabel = true, fontFamily = iosMediumFont) {
                                launchPackage(context, app.pkg)
                            }
                        }
                    }
                }
                else -> {
                    AppLibraryGlassPage(apps, iconSize, lockState, iosSemiFont, { showSearch = true }, { activeFolder = it })
                }
            }
        }

        // Page Dots + Search Pill
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.Center) {
                repeat(totalPages) { i ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (pagerState.currentPage == i) 7.dp else 5.dp)
                            .clip(CircleShape)
                            .background(if (pagerState.currentPage == i) Color.White else Color.White.copy(0.40f))
                    )
                }
            }
            LiquidGlassSurface(
                cornerRadius = 18.dp,
                glassAlpha = lockState.glassAlpha,
                borderAlpha = lockState.borderAlpha,
                onClick = { showSearch = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Search, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text("Search", color = Color.White, fontSize = 12.sp, fontFamily = iosSemiFont, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Floating Liquid Glass Dock (4 Uniform Squircle Apps)
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth().height((iconSize + 24.dp).coerceAtLeast(78.dp)),
            cornerRadius = 30.dp,
            glassAlpha = lockState.glassAlpha,
            borderAlpha = lockState.borderAlpha
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                dockApps.forEach { app ->
                    AppTileItem(app, iconSize, showLabel = false, fontFamily = iosMediumFont) {
                        launchPackage(context, app.pkg)
                    }
                }
            }
        }
    }

    // Video-Style Spring Zoom Folder Open Modal
    activeFolder?.let { folder ->
        Dialog(
            onDismissRequest = { activeFolder = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val folderScale = remember(folder.id) { Animatable(0.68f) }
            val folderAlpha = remember(folder.id) { Animatable(0f) }
            LaunchedEffect(folder.id) {
                folderScale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
            }
            LaunchedEffect(folder.id) {
                folderAlpha.animateTo(1f, spring(dampingRatio = 0.90f, stiffness = Spring.StiffnessMedium))
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.20f * folderAlpha.value))
                    .clickable { activeFolder = null }
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.graphicsLayer {
                        scaleX = folderScale.value
                        scaleY = folderScale.value
                        alpha = folderAlpha.value
                    }
                ) {
                    Text(
                        text = folder.name,
                        color = Color.White,
                        fontSize = 26.sp,
                        fontFamily = iosSemiFont,
                        fontWeight = FontWeight.Bold
                    )
                    LiquidGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clickable(enabled = false) {},
                        cornerRadius = 38.dp,
                        glassAlpha = (lockState.glassAlpha + 0.04f).coerceAtMost(0.45f),
                        borderAlpha = (lockState.borderAlpha + 0.15f).coerceAtMost(0.95f)
                    ) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(20.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(folder.apps, key = { it.pkg }) { app ->
                                AppTileItem(app, iconSize, showLabel = true, fontFamily = iosMediumFont) {
                                    activeFolder = null
                                    launchPackage(context, app.pkg)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Spotlight Search Modal
    if (showSearch) {
        Dialog(
            onDismissRequest = { showSearch = false; searchQuery = "" },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val filtered = remember(apps, searchQuery) {
                if (searchQuery.isBlank()) apps.take(12)
                else apps.filter { it.name.contains(searchQuery, ignoreCase = true) }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
                    .clickable { showSearch = false; searchQuery = "" }
                    .statusBarsPadding()
                    .padding(18.dp)
            ) {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth().clickable(enabled = false) {},
                    cornerRadius = 28.dp,
                    glassAlpha = (lockState.glassAlpha + 0.10f).coerceAtMost(0.48f),
                    borderAlpha = lockState.borderAlpha
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search apps...", color = Color.White.copy(0.65f)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color.White.copy(0.75f),
                                unfocusedBorderColor = Color.White.copy(0.35f)
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.heightIn(max = 360.dp)
                        ) {
                            items(filtered, key = { it.pkg }) { app ->
                                AppTileItem(app, iconSize, showLabel = true, fontFamily = iosMediumFont) {
                                    showSearch = false; searchQuery = ""
                                    launchPackage(context, app.pkg)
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
private fun AppLibraryGlassPage(
    apps: List<HomeAppItem>,
    iconSize: Dp,
    lockState: LockCustomState,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    onOpenSearch: () -> Unit,
    onOpenFolder: (AppFolderEntry) -> Unit
) {
    val categories = remember(apps) {
        apps.chunked(6).mapIndexed { idx, list -> AppFolderEntry("cat_$idx", "Category ${idx + 1}", list) }
    }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            glassAlpha = lockState.glassAlpha,
            borderAlpha = lockState.borderAlpha,
            onClick = onOpenSearch
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, null, tint = Color.White.copy(0.85f), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("App Library", color = Color.White, fontSize = 14.sp, fontFamily = fontFamily, fontWeight = FontWeight.SemiBold)
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(categories, key = { it.id }) { cat ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                        cornerRadius = 28.dp,
                        glassAlpha = lockState.glassAlpha,
                        borderAlpha = lockState.borderAlpha,
                        onClick = { onOpenFolder(cat) }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            cat.apps.take(4).chunked(2).forEach { pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    pair.forEach { app ->
                                        Image(
                                            bitmap = app.icon, contentDescription = app.name, contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(13.dp))
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.size(52.dp))
                                }
                            }
                        }
                    }
                    Text(cat.name, color = Color.White, fontSize = 12.sp, fontFamily = fontFamily)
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
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit
) {
    val corner = (iconSize.value * 0.24f).dp
    val miniSize = (iconSize.value * 0.36f).dp
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        LiquidGlassSurface(
            modifier = Modifier.size(iconSize),
            cornerRadius = corner,
            glassAlpha = lockState.glassAlpha + 0.04f,
            borderAlpha = lockState.borderAlpha,
            onClick = onClick
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                folder.apps.take(4).chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        pair.forEach { app ->
                            Image(
                                bitmap = app.icon, contentDescription = app.name, contentScale = ContentScale.Crop,
                                modifier = Modifier.size(miniSize).clip(RoundedCornerShape((miniSize.value * 0.25f).dp))
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.size(miniSize))
                    }
                }
            }
        }
        Text(
            text = folder.name,
            color = Color.White,
            fontSize = 11.sp,
            fontFamily = fontFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AppTileItem(
    app: HomeAppItem,
    iconSize: Dp,
    showLabel: Boolean,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit
) {
    val corner = (iconSize.value * 0.24f).dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.clickable { onClick() }
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = app.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(iconSize).clip(RoundedCornerShape(corner))
        )
        if (showLabel) {
            Text(
                text = app.name,
                color = Color.White,
                fontSize = 11.sp,
                fontFamily = fontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(iconSize + 14.dp)
            )
        }
    }
}

private fun launchPackage(context: Context, pkg: String) {
    runCatching {
        context.packageManager.getLaunchIntentForPackage(pkg)?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(it)
        }
    }
}
