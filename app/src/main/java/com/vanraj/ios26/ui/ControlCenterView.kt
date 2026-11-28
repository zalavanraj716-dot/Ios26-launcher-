package com.vanraj.ios26.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ControlCenterView(
    batteryPercent: Int = 100,
    fillAlpha: Float = 0.16f,
    borderAlpha: Float = 0.30f,
    onPowerClick: () -> Unit = {},
    onAddClick: () -> Unit = {},
    onFlashlightToggle: (Boolean) -> Unit = {},
    onCameraClick: () -> Unit = {},
    onCalculatorClick: () -> Unit = {},
    onTimerClick: () -> Unit = {},
    onScannerClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var airplaneOn by remember { mutableStateOf(false) }
    var airdropOn by remember { mutableStateOf(false) }
    var wifiOn by remember { mutableStateOf(true) }
    var cellularOn by remember { mutableStateOf(true) }
    var bluetoothOn by remember { mutableStateOf(true) }
    var rotationLockOn by remember { mutableStateOf(true) }
    var silentOn by remember { mutableStateOf(false) }
    var focusOn by remember { mutableStateOf(false) }
    var flashlightOn by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }

    var brightness by remember { mutableFloatStateOf(0.45f) }
    var volume by remember { mutableFloatStateOf(0.50f) }

    val glassBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = fillAlpha + 0.06f),
            Color.White.copy(alpha = fillAlpha)
        )
    )
    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = borderAlpha + 0.12f),
            Color.White.copy(alpha = borderAlpha * 0.5f)
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 26.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar: + button & Power button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(
                    size = 38.dp,
                    fillAlpha = fillAlpha,
                    borderAlpha = borderAlpha,
                    onClick = onAddClick
                ) {
                    Text("+", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                }

                GlassCircleButton(
                    size = 38.dp,
                    fillAlpha = fillAlpha,
                    borderAlpha = borderAlpha,
                    onClick = onPowerClick
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        drawPowerIcon(Color.White)
                    }
                }
            }

            // Status strip: Wi-Fi & Battery
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Canvas(modifier = Modifier.size(18.dp)) {
                    drawWifiIcon(Color.White)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$batteryPercent%",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Canvas(modifier = Modifier.size(width = 24.dp, height = 12.dp)) {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.5f),
                            size = Size(size.width - 3.dp.toPx(), size.height),
                            cornerRadius = CornerRadius(3.dp.toPx()),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                        val fillW = ((size.width - 7.dp.toPx()) * (batteryPercent.coerceIn(0, 100) / 100f))
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                            size = Size(fillW, size.height - 4.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx())
                        )
                    }
                }
            }

            // Row 1: 2x2 Connectivity Tile + 2x2 Media Player Tile
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Connectivity 2x2 Card
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(26.dp))
                        .background(glassBrush)
                        .border(1.dp, borderBrush, RoundedCornerShape(26.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ToggleCircle(
                            active = airplaneOn,
                            activeColor = Color(0xFFFF9500),
                            onClick = { airplaneOn = !airplaneOn }
                        ) {
                            Canvas(modifier = Modifier.size(22.dp)) {
                                drawAirplaneIcon(Color.White)
                            }
                        }
                        ToggleCircle(
                            active = airdropOn,
                            activeColor = Color(0xFF0A84FF),
                            onClick = { airdropOn = !airdropOn }
                        ) {
                            Canvas(modifier = Modifier.size(22.dp)) {
                                drawAntennaIcon(Color.White)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ToggleCircle(
                            active = wifiOn,
                            activeColor = Color(0xFF0A84FF),
                            onClick = { wifiOn = !wifiOn }
                        ) {
                            Canvas(modifier = Modifier.size(22.dp)) {
                                drawWifiIcon(Color.White)
                            }
                        }

                        // Mini 2x2 Cluster (Cellular, Bluetooth, Hotspot, NFC)
                        Column(
                            modifier = Modifier.size(56.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MiniToggleDot(
                                    active = cellularOn,
                                    activeColor = Color(0xFF30D158),
                                    onClick = { cellularOn = !cellularOn }
                                ) {
                                    Canvas(modifier = Modifier.size(13.dp)) {
                                        drawSignalBars(Color.White)
                                    }
                                }
                                MiniToggleDot(
                                    active = bluetoothOn,
                                    activeColor = Color(0xFF0A84FF),
                                    onClick = { bluetoothOn = !bluetoothOn }
                                ) {
                                    Text("B", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MiniToggleDot(active = false, activeColor = Color(0xFF30D158), onClick = {}) {
                                    Canvas(modifier = Modifier.size(12.dp)) {
                                        drawCircle(Color.White.copy(alpha = 0.7f), style = Stroke(1.5.dp.toPx()))
                                    }
                                }
                                MiniToggleDot(active = false, activeColor = Color(0xFF0A84FF), onClick = {}) {
                                    Canvas(modifier = Modifier.size(12.dp)) {
                                        drawAntennaIcon(Color.White.copy(alpha = 0.7f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Media Player 2x2 Card
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(26.dp))
                        .background(glassBrush)
                        .border(1.dp, borderBrush, RoundedCornerShape(26.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                        )
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(15.dp)) {
                                drawAntennaIcon(Color.White)
                            }
                        }
                    }

                    Text(
                        text = if (isPlaying) "Playing Music" else "Not Playing",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "◀◀",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 14.sp,
                            modifier = Modifier.clickable { }
                        )
                        Text(
                            text = if (isPlaying) "❚❚" else "▶",
                            color = Color.White,
                            fontSize = 20.sp,
                            modifier = Modifier.clickable { isPlaying = !isPlaying }
                        )
                        Text(
                            text = "▶▶",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 14.sp,
                            modifier = Modifier.clickable { }
                        )
                    }
                }
            }

            // Row 2: Left (Rotation, Silent, Focus Pill) + Right (Brightness & Volume Sliders)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Rotation Lock Circle
                        GlassCircleTile(
                            modifier = Modifier.weight(1f),
                            active = rotationLockOn,
                            activeTint = Color(0xFF30D158).copy(alpha = 0.45f),
                            fillAlpha = fillAlpha,
                            borderAlpha = borderAlpha,
                            onClick = { rotationLockOn = !rotationLockOn }
                        ) {
                            Canvas(modifier = Modifier.size(26.dp)) {
                                drawArc(
                                    color = Color.White,
                                    startAngle = 30f,
                                    sweepAngle = 300f,
                                    useCenter = false,
                                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawRoundRect(
                                    color = Color.White,
                                    topLeft = Offset(size.width * 0.34f, size.height * 0.42f),
                                    size = Size(size.width * 0.32f, size.height * 0.26f),
                                    cornerRadius = CornerRadius(3.dp.toPx())
                                )
                            }
                        }

                        // Silent Bell Circle
                        GlassCircleTile(
                            modifier = Modifier.weight(1f),
                            active = silentOn,
                            activeTint = Color(0xFFFF453A).copy(alpha = 0.45f),
                            fillAlpha = fillAlpha,
                            borderAlpha = borderAlpha,
                            onClick = { silentOn = !silentOn }
                        ) {
                            Canvas(modifier = Modifier.size(26.dp)) {
                                drawBellIcon(Color.White)
                            }
                        }
                    }

                    // Focus Wide Pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .clip(CircleShape)
                            .background(
                                if (focusOn) Color(0xFF5E5CE6).copy(alpha = 0.45f)
                                else Color.White.copy(alpha = fillAlpha)
                            )
                            .border(1.dp, borderBrush, CircleShape)
                            .clickable { focusOn = !focusOn }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(20.dp)) {
                                drawMoonIcon(Color.White)
                            }
                        }
                        Text(
                            text = "Focus ⌄",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                // Right Half: Brightness & Volume Vertical Pill Sliders
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    VerticalGlassSlider(
                        value = brightness,
                        onValueChange = { brightness = it },
                        fillAlpha = fillAlpha,
                        borderAlpha = borderAlpha,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Canvas(modifier = Modifier.size(24.dp)) {
                            drawSunIcon(Color(0xFFFFCC00))
                        }
                    }

                    VerticalGlassSlider(
                        value = volume,
                        onValueChange = { volume = it },
                        fillAlpha = fillAlpha,
                        borderAlpha = borderAlpha,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Canvas(modifier = Modifier.size(24.dp)) {
                            drawVolumeIcon(Color(0xFF0A84FF))
                        }
                    }
                }
            }

            // Row 3: 4 Quick Utility Circles (Flashlight, Timer, Calculator, Camera)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassCircleTile(
                    modifier = Modifier.weight(1f),
                    active = flashlightOn,
                    activeTint = Color(0xFF0A84FF).copy(alpha = 0.45f),
                    fillAlpha = fillAlpha,
                    borderAlpha = borderAlpha,
                    onClick = {
                        flashlightOn = !flashlightOn
                        onFlashlightToggle(flashlightOn)
                    }
                ) {
                    Canvas(modifier = Modifier.size(26.dp)) {
                        drawFlashlightIcon(Color.White)
                    }
                }

                GlassCircleTile(
                    modifier = Modifier.weight(1f),
                    active = false,
                    fillAlpha = fillAlpha,
                    borderAlpha = borderAlpha,
                    onClick = onTimerClick
                ) {
                    Canvas(modifier = Modifier.size(26.dp)) {
                        drawTimerIcon(Color.White)
                    }
                }

                GlassCircleTile(
                    modifier = Modifier.weight(1f),
                    active = false,
                    fillAlpha = fillAlpha,
                    borderAlpha = borderAlpha,
                    onClick = onCalculatorClick
                ) {
                    Canvas(modifier = Modifier.size(26.dp)) {
                        drawCalculatorIcon(Color.White)
                    }
                }

                GlassCircleTile(
                    modifier = Modifier.weight(1f),
                    active = false,
                    fillAlpha = fillAlpha,
                    borderAlpha = borderAlpha,
                    onClick = onCameraClick
                ) {
                    Canvas(modifier = Modifier.size(26.dp)) {
                        drawCameraIcon(Color.White)
                    }
                }
            }

            // Row 4: Screen Mirroring & QR Scanner
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassCircleTile(
                    modifier = Modifier.weight(1f),
                    active = false,
                    fillAlpha = fillAlpha,
                    borderAlpha = borderAlpha,
                    onClick = {}
                ) {
                    Canvas(modifier = Modifier.size(26.dp)) {
                        drawMirrorIcon(Color.White)
                    }
                }

                GlassCircleTile(
                    modifier = Modifier.weight(1f),
                    active = false,
                    fillAlpha = fillAlpha,
                    borderAlpha = borderAlpha,
                    onClick = onScannerClick
                ) {
                    Canvas(modifier = Modifier.size(26.dp)) {
                        drawScannerIcon(Color.White)
                    }
                }

                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.weight(1f))
            }
        }

        // Right-edge floating page indicator icons (Heart, Music, Signal)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("♥", color = Color.White, fontSize = 12.sp)
            Text("♫", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
            Canvas(modifier = Modifier.size(12.dp)) {
                drawAntennaIcon(Color.White.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun VerticalGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    fillAlpha: Float,
    borderAlpha: Float,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    var heightPx by remember { mutableIntStateOf(1) }
    val shape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.White.copy(alpha = fillAlpha))
            .border(1.dp, Color.White.copy(alpha = borderAlpha), shape)
            .onSizeChanged { heightPx = it.height.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val newVal = 1f - (offset.y / heightPx.toFloat()).coerceIn(0f, 1f)
                    onValueChange(newVal)
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val newVal = 1f - (change.position.y / heightPx.toFloat()).coerceIn(0f, 1f)
                    onValueChange(newVal)
                }
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(value.coerceIn(0.05f, 1f))
                .background(Color.White.copy(alpha = 0.92f))
        )
        Box(
            modifier = Modifier.padding(bottom = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
    }
}

@Composable
private fun GlassCircleTile(
    modifier: Modifier = Modifier,
    active: Boolean = false,
    activeTint: Color = Color(0xFF0A84FF).copy(alpha = 0.45f),
    fillAlpha: Float = 0.16f,
    borderAlpha: Float = 0.30f,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(if (active) activeTint else Color.White.copy(alpha = fillAlpha))
            .border(1.dp, Color.White.copy(alpha = borderAlpha), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun GlassCircleButton(
    size: androidx.compose.ui.unit.Dp,
    fillAlpha: Float,
    borderAlpha: Float,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = fillAlpha))
            .border(1.dp, Color.White.copy(alpha = borderAlpha), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun ToggleCircle(
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(if (active) activeColor else Color.White.copy(alpha = 0.16f))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun MiniToggleDot(
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(25.dp)
            .clip(CircleShape)
            .background(if (active) activeColor else Color.White.copy(alpha = 0.14f))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

// Lightweight vector drawings so no external icon library is required
private fun DrawScope.drawPowerIcon(color: Color) {
    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    drawArc(color, startAngle = -60f, sweepAngle = 300f, useCenter = false, style = stroke)
    drawLine(color, Offset(size.width / 2f, 1.dp.toPx()), Offset(size.width / 2f, size.height * 0.48f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
}

private fun DrawScope.drawWifiIcon(color: Color) {
    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    drawArc(color, -135f, 90f, false, topLeft = Offset(0f, size.height * 0.15f), size = Size(size.width, size.height), style = stroke)
    drawArc(color, -135f, 90f, false, topLeft = Offset(size.width * 0.22f, size.height * 0.38f), size = Size(size.width * 0.56f, size.height * 0.56f), style = stroke)
    drawCircle(color, radius = 2.dp.toPx(), center = Offset(size.width / 2f, size.height * 0.82f))
}

private fun DrawScope.drawAirplaneIcon(color: Color) {
    val path = Path().apply {
        moveTo(size.width * 0.5f, size.height * 0.1f)
        lineTo(size.width * 0.6f, size.height * 0.42f)
        lineTo(size.width * 0.9f, size.height * 0.55f)
        lineTo(size.width * 0.9f, size.height * 0.65f)
        lineTo(size.width * 0.58f, size.height * 0.58f)
        lineTo(size.width * 0.58f, size.height * 0.8f)
        lineTo(size.width * 0.72f, size.height * 0.9f)
        lineTo(size.width * 0.28f, size.height * 0.9f)
        lineTo(size.width * 0.42f, size.height * 0.8f)
        lineTo(size.width * 0.42f, size.height * 0.58f)
        lineTo(size.width * 0.1f, size.height * 0.65f)
        lineTo(size.width * 0.1f, size.height * 0.55f)
        lineTo(size.width * 0.4f, size.height * 0.42f)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawAntennaIcon(color: Color) {
    val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(color, radius = 2.dp.toPx(), center = Offset(size.width / 2f, size.height * 0.55f))
    drawArc(color, -150f, 120f, false, topLeft = Offset(size.width * 0.2f, size.height * 0.25f), size = Size(size.width * 0.6f, size.height * 0.6f), style = stroke)
    drawArc(color, -150f, 120f, false, topLeft = Offset(size.width * 0.05f, size.height * 0.1f), size = Size(size.width * 0.9f, size.height * 0.9f), style = stroke)
}

private fun DrawScope.drawSignalBars(color: Color) {
    val barW = size.width / 6f
    for (i in 0..3) {
        val h = size.height * (0.35f + i * 0.2f)
        drawRoundRect(
            color = color,
            topLeft = Offset(i * (barW * 1.4f), size.height - h),
            size = Size(barW, h),
            cornerRadius = CornerRadius(1.dp.toPx())
        )
    }
}

private fun DrawScope.drawBellIcon(color: Color) {
    val path = Path().apply {
        moveTo(size.width * 0.5f, size.height * 0.15f)
        cubicTo(size.width * 0.25f, size.height * 0.15f, size.width * 0.25f, size.height * 0.65f, size.width * 0.15f, size.height * 0.72f)
        lineTo(size.width * 0.85f, size.height * 0.72f)
        cubicTo(size.width * 0.75f, size.height * 0.65f, size.width * 0.75f, size.height * 0.15f, size.width * 0.5f, size.height * 0.15f)
        close()
    }
    drawPath(path, color)
    drawCircle(color, radius = 2.5.dp.toPx(), center = Offset(size.width * 0.5f, size.height * 0.84f))
}

private fun DrawScope.drawMoonIcon(color: Color) {
    drawCircle(color, radius = size.minDimension * 0.38f, center = Offset(size.width * 0.46f, size.height * 0.5f))
    drawCircle(Color(0xFF3A3A5A), radius = size.minDimension * 0.30f, center = Offset(size.width * 0.62f, size.height * 0.40f))
}

private fun DrawScope.drawSunIcon(color: Color) {
    val c = Offset(size.width / 2f, size.height / 2f)
    drawCircle(color, radius = size.minDimension * 0.24f, center = c)
    for (i in 0 until 8) {
        val angle = Math.toRadians((i * 45).toDouble())
        val start = Offset(c.x + (Math.cos(angle) * size.minDimension * 0.34f).toFloat(), c.y + (Math.sin(angle) * size.minDimension * 0.34f).toFloat())
        val end = Offset(c.x + (Math.cos(angle) * size.minDimension * 0.46f).toFloat(), c.y + (Math.sin(angle) * size.minDimension * 0.46f).toFloat())
        drawLine(color, start, end, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawVolumeIcon(color: Color) {
    val path = Path().apply {
        moveTo(size.width * 0.18f, size.height * 0.38f)
        lineTo(size.width * 0.36f, size.height * 0.38f)
        lineTo(size.width * 0.58f, size.height * 0.20f)
        lineTo(size.width * 0.58f, size.height * 0.80f)
        lineTo(size.width * 0.36f, size.height * 0.62f)
        lineTo(size.width * 0.18f, size.height * 0.62f)
        close()
    }
    drawPath(path, color)
    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    drawArc(color, -45f, 90f, false, topLeft = Offset(size.width * 0.52f, size.height * 0.32f), size = Size(size.width * 0.28f, size.height * 0.36f), style = stroke)
}

private fun DrawScope.drawFlashlightIcon(color: Color) {
    drawRoundRect(color, topLeft = Offset(size.width * 0.32f, size.height * 0.14f), size = Size(size.width * 0.36f, size.height * 0.18f), cornerRadius = CornerRadius(2.dp.toPx()))
    drawRoundRect(color, topLeft = Offset(size.width * 0.38f, size.height * 0.35f), size = Size(size.width * 0.24f, size.height * 0.52f), cornerRadius = CornerRadius(3.dp.toPx()))
}

private fun DrawScope.drawTimerIcon(color: Color) {
    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(color, radius = size.minDimension * 0.38f, center = Offset(size.width / 2f, size.height * 0.54f), style = stroke)
    drawLine(color, Offset(size.width / 2f, size.height * 0.54f), Offset(size.width * 0.68f, size.height * 0.38f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
}

private fun DrawScope.drawCalculatorIcon(color: Color) {
    val stroke = Stroke(width = 1.8.dp.toPx())
    drawRoundRect(color, topLeft = Offset(size.width * 0.22f, size.height * 0.14f), size = Size(size.width * 0.56f, size.height * 0.72f), cornerRadius = CornerRadius(4.dp.toPx()), style = stroke)
    drawRect(color, topLeft = Offset(size.width * 0.30f, size.height * 0.22f), size = Size(size.width * 0.40f, size.height * 0.14f))
}

private fun DrawScope.drawCameraIcon(color: Color) {
    val stroke = Stroke(width = 2.dp.toPx())
    drawRoundRect(color, topLeft = Offset(size.width * 0.14f, size.height * 0.28f), size = Size(size.width * 0.72f, size.height * 0.48f), cornerRadius = CornerRadius(5.dp.toPx()), style = stroke)
    drawCircle(color, radius = size.minDimension * 0.14f, center = Offset(size.width / 2f, size.height * 0.52f), style = stroke)
}

private fun DrawScope.drawMirrorIcon(color: Color) {
    val stroke = Stroke(width = 1.8.dp.toPx())
    drawRoundRect(color, topLeft = Offset(size.width * 0.16f, size.height * 0.22f), size = Size(size.width * 0.48f, size.height * 0.40f), cornerRadius = CornerRadius(3.dp.toPx()), style = stroke)
    drawRoundRect(color, topLeft = Offset(size.width * 0.36f, size.height * 0.38f), size = Size(size.width * 0.48f, size.height * 0.40f), cornerRadius = CornerRadius(3.dp.toPx()), style = stroke)
}

private fun DrawScope.drawScannerIcon(color: Color) {
    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    val p = size.width * 0.18f
    val l = size.width * 0.22f
    drawLine(color, Offset(p, p), Offset(p + l, p), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(p, p), Offset(p, p + l), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(size.width - p, p), Offset(size.width - p - l, p), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(size.width - p, p), Offset(size.width - p, p + l), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(p, size.height - p), Offset(p + l, size.height - p), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(p, size.height - p), Offset(p, size.height - p - l), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(size.width - p, size.height - p), Offset(size.width - p - l, size.height - p), strokeWidth = stroke.width, cap = stroke.cap)
    drawLine(color, Offset(size.width - p, size.height - p), Offset(size.width - p, size.height - p - l), strokeWidth = stroke.width, cap = stroke.cap)
}
