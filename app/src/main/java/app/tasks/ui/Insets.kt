package app.tasks.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.tasks.domain.AppLayout

@Composable
fun bottomSystemInset(): Dp {
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val gestures = WindowInsets.systemGestures.asPaddingValues().calculateBottomPadding()
    return maxOf(nav, gestures)
}

@Composable
fun bottomSafePadding(): Dp =
    AppLayout.extraBottomPaddingDp(bottomSystemInset().value, AppLayout.CORNER_SAFE_DP).dp
