package com.devmastercrack.finia.presentation.finia.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider

/**
 * Centered dialog that dims the screen behind it exactly like the app's bottom sheets
 * (Nueva cuenta, Nuevo movimiento): same Material scrim color/opacity
 * ([BottomSheetDefaults.ScrimColor]), fading in alongside the content. The platform window dim
 * is turned off so this scrim is the only one, and tapping it calls [onDismissRequest].
 *
 * [progress] (0..1) lets the caller drive the scrim with its own enter/exit animation so both
 * leave together; when null the scrim just fades in.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScrimDialog(
    onDismissRequest: () -> Unit,
    progress: (() -> Float)? = null,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(0f) }

        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { shown = true }
        val fade by animateFloatAsState(if (shown) 1f else 0f, tween(300), label = "scrim")
        val scrim = BottomSheetDefaults.ScrimColor

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = (progress?.invoke() ?: fade).coerceIn(0f, 1f) }
                .background(scrim)
                .pointerInput(Unit) { detectTapGestures { onDismissRequest() } },
        )
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            // Swallows taps on the card itself so only the scrim dismisses.
            Box(Modifier.pointerInput(Unit) { detectTapGestures { } }) { content() }
        }
    }
}
