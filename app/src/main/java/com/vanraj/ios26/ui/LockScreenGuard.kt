package com.vanraj.ios26.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex

@Composable
fun LauncherRootWithLockGuard(
    isLocked: Boolean,
    homeContent: @Composable () -> Unit,
    lockContent: @Composable () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Home Screen layer
        Box(modifier = Modifier.fillMaxSize()) {
            homeContent()
        }

        // Lock Screen layer (jyare isLocked = true hoy tyare upar aave chhe)
        if (isLocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(50f)
            ) {
                // Aa full-screen blocker badha khali touch/swipe ne consume kari le chhe,
                // jethi niche na Home Screen icons par click pass thatu nathi
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                )

                // Lock screen na potana buttons (Tap to Unlock, Flashlight, Camera)
                lockContent()
            }
        }
    }
}
