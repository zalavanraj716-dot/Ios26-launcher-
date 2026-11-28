package com.vanraj.ios26

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.text.SimpleDateFormat
import java.util.*

data class AppFolderEntry(
    val id: String,
    val name: String,
    val apps: List<HomeAppItem>
)

@Composable
fun HomeScreenView(
    apps: List<HomeAppItem>,
    lockState: LockCustomState,
    onUpdateLockState: (LockCustomState) -> Unit,
    onOpenLockScreen: () -> Unit,
    onOpenControlCenter: () -> Unit = {},
    onBackdropBlurRequested: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var showStudio by remember { mutableStateOf(false) }
    var widgetModalOpen by remember { mutableStateOf(false) }
    var activeFolder by remember { mutableStateOf<AppFolderEntry?>(null) }
    var batteryPct by remember { mutableIntStateOf(readBatteryLevel(context)) }
    val timeStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dateStr = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date()) }

    LaunchedEffect(Unit) {
        batteryPct = readBatteryLevel(context)
    }

    val dockApps = remember(apps) { apps.take(4) }
    val remainingApps = remember(apps) { apps.drop(4) }

    val folders = remember(remainingApps) {
        if (remainingApps.size >= 4) {
            listOf(
                AppFolderEntry("f_essentials", "Essentials", remainingApps.take(4)),
                AppFolderEntry("f_more", "More Apps", remainingApps.drop(4).take(4))
            ).filter { it.apps.isNotEmpty() }
        } else {
            emptyList()
        }
    }

    val gridPool = remember(remainingApps) { remainingApps.drop(4) }
    val homePages = remember(gridPool) {
        if (gridPool.isEmpty()) listOf(emptyList()) else gridPool.chunked(20)
    }

    // 0: Today View, 1..N: Home Pages, N+1: App Library
    val totalPages = 1 + homePages.size + 1
    val pagerState = rememberPagerState(initialPage = 1.coerceAtMost(totalPages - 1), pageCount = { totalPages })

    LaunchedEffect(pagerState.currentPage, showSearch, showStudio, activeFolder, widgetModalOpen) {
        onBackdropBlurRequested(
            pagerState.currentPage == 0 || showSearch || showStudio || activeFolder != null || widgetModalOpen || widgetModalOpen
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .blur(if (showSearch || showStudio || activeFolder != null || widgetModalOpen) lockState.backdropBlurDp.coerceIn(0f, 40f).dp else 0.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Status & Quick Action Bar (No Dynamic Island)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(timeStr, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                LiquidGlassSurface(
                    cornerRadius = 14.dp,
                    glassAlpha = lockState.glassAlpha,
                    blurRadius = lockState.blurRadius,
                    borderAlpha = lockState.borderAlpha,
                    onClick = { showStudio = true }
                ) {
                    Text(
                        "Glass",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                LiquidGlassSurface(
                    cornerRadius = 14.dp,
                    glassAlpha = lockState.glassAlpha,
                    blurRadius = lockState.blurRadius,
                    borderAlpha = lockState.borderAlpha,
                    onClick = onOpenControlCenter
                ) {
                    Text(
                        "Control",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text("$batteryPct%", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(8.dp))

        // Horizontal Pager: Today View -> Home Pages -> App Library
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { page ->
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
                        modifier = Modifier.fillMaxSize().padding(top = 4.dp)
                    ) {
                        if (page == 1 && folders.isNotEmpty()) {
                            items(folders, key = { it.id }) { folder ->
                                FolderGlassTile(
                                    folder = folder,
                                    lockState = lockState,
                                    onClick = { activeFolder = folder }
                                )
                            }
                        }
                        items(pageApps, key = { it.pkg }) { app ->
                            AppTileItem(app = app, showLabel = true) {
                                launchPackage(context, app.pkg)
                            }
                        }
                    }
                }
                else -> {
                    AppLibraryGlassPage(
                        apps = apps,
                        lockState = lockState,
                        onOpenSearch = { showSearch = true },
                        onOpenFolder = { activeFolder = it },
                        context = context
                    )
                }
            }
        }

        // Page Dots + Search Pill
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(horizontalArrangement = Arrangement.Center) {
                repeat(totalPages) { i ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (pagerState.currentPage == i) 7.dp else 5.dp)
                            .clip(CircleShape)
                            .background(if (pagerState.currentPage == i) Color.White else Color.White.copy(0.4f))
                    )
                }
            }

            LiquidGlassSurface(
                cornerRadius = 16.dp,
                glassAlpha = lockState.glassAlpha,
                blurRadius = lockState.blurRadius,
                borderAlpha = lockState.borderAlpha,
                onClick = { showSearch = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Text("Search", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Floating Liquid Glass Dock (4 Apps)
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth().height(82.dp),
            cornerRadius = 28.dp,
            glassAlpha = lockState.glassAlpha,
            blurRadius = lockState.blurRadius,
            borderAlpha = lockState.borderAlpha
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                dockApps.forEach { app ->
                    AppTileItem(app = app, showLabel = false) {
                        launchPackage(context, app.pkg)
                    }
                }
            }
        }
    }

    // Folder Popup Dialog
    activeFolder?.let { folder ->
        Dialog(onDismissRequest = { activeFolder = null }) {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 30.dp,
                glassAlpha = (lockState.glassAlpha + 0.08f).coerceAtMost(0.55f),
                blurRadius = lockState.blurRadius,
                borderAlpha = lockState.borderAlpha
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(folder.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.heightIn(max = 260.dp)
                    ) {
                        items(folder.apps, key = { it.pkg }) { app ->
                            AppTileItem(app = app, showLabel = true) {
                                activeFolder = null
                                launchPackage(context, app.pkg)
                            }
                        }
                    }
                    Text(
                        "Close",
                        color = Color.White.copy(0.85f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { activeFolder = null }
                    )
                }
            }
        }
    }

    // App Search Dialog
    if (showSearch) {
        val filtered = remember(apps, searchQuery) {
            if (searchQuery.isBlank()) apps.take(12)
            else apps.filter { it.name.contains(searchQuery, ignoreCase = true) }
        }
        Dialog(onDismissRequest = { showSearch = false }) {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 28.dp,
                glassAlpha = (lockState.glassAlpha + 0.08f).coerceAtMost(0.55f),
                blurRadius = lockState.blurRadius,
                borderAlpha = lockState.borderAlpha
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search installed apps...", color = Color.White.copy(0.65f)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White.copy(0.7f),
                            unfocusedBorderColor = Color.White.copy(0.35f)
                        )
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.heightIn(max = 280.dp)
                    ) {
                        items(filtered, key = { it.pkg }) { app ->
                            AppTileItem(app = app, showLabel = true) {
                                showSearch = false
                                searchQuery = ""
                                launchPackage(context, app.pkg)
                            }
                        }
                    }
                }
            }
        }
    }

    // Glass Studio Quick Dialog
    if (showStudio) {
        Dialog(onDismissRequest = { showStudio = false }) {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 28.dp,
                glassAlpha = (lockState.glassAlpha + 0.08f).coerceAtMost(0.55f),
                blurRadius = lockState.blurRadius,
                borderAlpha = lockState.borderAlpha
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Liquid Glass Presets", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassPresetPill("Crystal", Modifier.weight(1f)) {
                            onUpdateLockState(lockState.copy(glassAlpha = 0.14f, blurRadius = 14f, borderAlpha = 0.72f))
                            showStudio = false
                        }
                        GlassPresetPill("Frosted", Modifier.weight(1f)) {
                            onUpdateLockState(lockState.copy(glassAlpha = 0.25f, blurRadius = 28f, borderAlpha = 0.55f))
                            showStudio = false
                        }
                        GlassPresetPill("Water Drop", Modifier.weight(1f)) {
                            onUpdateLockState(lockState.copy(glassAlpha = 0.10f, blurRadius = 8f, borderAlpha = 0.85f))
                            showStudio = false
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayGlassPage(
    timeStr: String,
    dateStr: String,
    batteryPct: Int,
    suggestions: List<HomeAppItem>,
    lockState: LockCustomState,
    context: Context,
    onOpenLockScreen: () -> Unit = {},
    onOpenControlCenter: () -> Unit = {},
    onOpenSearch: () -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(126.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LiquidGlassSurface(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                cornerRadius = 26.dp,
                glassAlpha = lockState.glassAlpha,
                blurRadius = lockState.blurRadius,
                borderAlpha = lockState.borderAlpha,
                onClick = onOpenControlCenter
            ) {
                Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Text("BATTERY", color = Color.White.copy(0.75f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("$batteryPct%", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Text("System Ready", color = Color.White.copy(0.8f), fontSize = 11.sp)
                }
            }
            LiquidGlassSurface(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                cornerRadius = 26.dp,
                glassAlpha = lockState.glassAlpha,
                blurRadius = lockState.blurRadius,
                borderAlpha = lockState.borderAlpha,
                onClick = onOpenLockScreen
            ) {
                Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Text("GUJARAT • IST", color = Color.White.copy(0.75f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(timeStr, color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Text(dateStr, color = Color.White.copy(0.85f), fontSize = 11.sp)
                }
            }
        }

        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth().height(104.dp),
            cornerRadius = 26.dp,
            glassAlpha = lockState.glassAlpha,
            blurRadius = lockState.blurRadius,
            borderAlpha = lockState.borderAlpha,
            onClick = onOpenSearch
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Mehsana", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("22°", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Clear Sky", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("H:30°  L:17°", color = Color.White.copy(0.8f), fontSize = 11.sp)
                }
            }
        }

        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            cornerRadius = 26.dp,
            glassAlpha = lockState.glassAlpha,
            blurRadius = lockState.blurRadius,
            borderAlpha = lockState.borderAlpha
        ) {
            Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SUGGESTIONS", color = Color.White.copy(0.75f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(suggestions, key = { "s_${it.pkg}" }) { app ->
                        AppTileItem(app = app, showLabel = false) {
                            launchPackage(context, app.pkg)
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
    lockState: LockCustomState,
    onOpenSearch: () -> Unit,
    onOpenFolder: (AppFolderEntry) -> Unit,
    context: Context
) {
    val categories = remember(apps) {
        if (apps.isEmpty()) emptyList()
        else apps.chunked(4).take(6).mapIndexed { index, list ->
            AppFolderEntry("cat_$index", "Category ${index + 1}", list)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth().height(42.dp),
            cornerRadius = 21.dp,
            glassAlpha = lockState.glassAlpha,
            blurRadius = lockState.blurRadius,
            borderAlpha = lockState.borderAlpha,
            onClick = onOpenSearch
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("App Library", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(categories, key = { it.id }) { cat ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FolderGlassTile(
                        folder = cat,
                        lockState = lockState,
                        onClick = {
                            if (cat.apps.size == 1) launchPackage(context, cat.apps.first().pkg)
                            else onOpenFolder(cat)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderGlassTile(
    folder: AppFolderEntry,
    lockState: LockCustomState,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        LiquidGlassSurface(
            modifier = Modifier.size(64.dp),
            cornerRadius = 18.dp,
            glassAlpha = lockState.glassAlpha,
            blurRadius = lockState.blurRadius,
            borderAlpha = lockState.borderAlpha,
            onClick = onClick
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                folder.apps.chunked(2).take(2).forEach { rowApps ->
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        rowApps.forEach { mini ->
                            Image(
                                bitmap = mini.icon,
                                contentDescription = mini.name,
                                modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(6.dp))
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = folder.name,
            color = Color.White,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AppTileItem(app: HomeAppItem, showLabel: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = app.name,
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, Color.White.copy(0.45f), RoundedCornerShape(16.dp))
        )
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = app.name,
                color = Color.White,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GlassPresetPill(label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(0.18f))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

private fun launchPackage(context: Context, pkg: String) {
    runCatching {
        context.packageManager.getLaunchIntentForPackage(pkg)?.let {
            context.startActivity(it)
        }
    }
}
