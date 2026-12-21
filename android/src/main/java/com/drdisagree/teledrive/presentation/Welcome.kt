package com.drdisagree.teledrive.presentation

import androidx.compose.animation.*
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Watermark card shown when the app is opened; tap outside or Close to dismiss. */
@Composable
@OptIn(ExperimentalAnimationApi::class)
fun Welcome() {
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(visible, enter = fadeIn(tween(350)), exit = fadeOut(tween(220))) {
        Box(
            Modifier.fillMaxSize().background(Color(0xB3000000))
                .clickable(null, null) { visible.targetState = false },
            contentAlignment = Alignment.Center
        ) {
            val shape = RoundedCornerShape(28.dp)
            Column(
                Modifier.animateEnterExit(scaleIn(tween(350), 0.9f), scaleOut(tween(220), 0.95f))
                    .padding(40.dp).fillMaxWidth()
                    .background(Color(0xF21C1C24), shape).border(1.dp, Color(0x33FFFFFF), shape)
                    .clickable(null, null) {}.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Gallery", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Light)
                Text("by Azma Refanda", color = Color(0xFFB0B4C0), modifier = Modifier.padding(top = 6.dp))
                TextButton(onClick = { visible.targetState = false }, Modifier.padding(top = 16.dp)) {
                    Text("Close")
                }
            }
        }
    }
}
