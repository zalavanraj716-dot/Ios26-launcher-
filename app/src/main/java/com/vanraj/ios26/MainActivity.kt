package com.vanraj.ios26

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

data class HomeAppItem(
    val name: String,
    val pkg: String,
    val icon: ImageBitmap
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Ios26LauncherApp()
        }
    }
}

@Composable
fun Ios26LauncherApp() {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<HomeAppItem>>(emptyList()) }
    var showLock by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    var lockState by remember { mutableStateOf(LockCustomState()) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            pm.queryIntentActivities(mainIntent, 0)
                .filter { it.activityInfo.packageName != context.packageName }
                .sortedBy { it.loadLabel(pm).toString().lowercase() }
                .map { ri ->
                    HomeAppItem(
                        name = ri.loadLabel(pm).toString(),
                        pkg = ri.activityInfo.packageName,
                        icon = ri.loadIcon(pm).toBitmap128()
                    )
                }
        }
    }

    val dockApps = apps.take(4)
    val gridApps = apps.drop(4)
    val pages = remember(gridApps) {
        if (gridApps.isEmpty()) listOf(emptyList()) else gridApps.chunked(20)
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val timeStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF1A1423), Color(0xFF2D3142), Color(0xFF0E131F))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(92.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidGlassSurface(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    cornerRadius = 26.dp,
                    glassAlpha = lockState.glassAlpha,
                    blurRadius = lockState.blurRadius,
                    borderAlpha = lockState.borderAlpha,
                    onClick = { showLock = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Lock Screen", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Tall Clock • $timeStr", color = Color.White.copy(0.75f), fontSize = 11.sp)
                        }
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { pageIndex ->
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(pages[pageIndex], key = { it.pkg }) { app ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                context.packageManager.getLaunchIntentForPackage(app.pkg)?.let {
                                    context.startActivity(it)
                                }
                            }
                        ) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.name,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.dp, Color.White.copy(0.45f), RoundedCornerShape(16.dp))
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = app.name,
                                color = Color.White,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(pages.size) { i ->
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
                modifier = Modifier.fillMaxWidth().height(80.dp),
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
                        Image(
                            bitmap = app.icon,
                            contentDescription = app.name,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .border(1.dp, Color.White.copy(0.5f), RoundedCornerShape(15.dp))
                                .clickable {
                                    context.packageManager.getLaunchIntentForPackage(app.pkg)?.let {
                                        context.startActivity(it)
                                    }
                                }
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showLock,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            TallClockLockView(
                lockState = lockState,
                onUpdateLockState = { lockState = it },
                torchOn = torchOn,
                onToggleTorch = {
                    val next = !torchOn
                    if (toggleTorchSafe(context, next)) torchOn = next
                },
                onOpenCalc = {
                    runCatching {
                        val calcIntent = Intent(Intent.ACTION_MAIN).apply {
                            addCategory(Intent.CATEGORY_APP_CALCULATOR)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(calcIntent)
                    }
                },
                onOpenTimer = {
                    runCatching {
                        val timerIntent = Intent(android.provider.AlarmClock.ACTION_SET_TIMER)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(timerIntent)
                    }
                },
                onUnlock = { showLock = false }
            )
        }
    }
}

private fun Drawable.toBitmap128(): ImageBitmap {
    val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, 128, 128)
    draw(canvas)
    return bmp.asImageBitmap()
}
