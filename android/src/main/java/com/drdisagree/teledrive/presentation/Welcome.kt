package com.drdisagree.teledrive.presentation

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Soft glass card shown on every launch; tap outside or Continue to dismiss. */
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun Welcome() {
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    val accent = Brush.linearGradient(listOf(Color(0xFF7C8CFF), Color(0xFF2DD4BF)))
    AnimatedVisibility(visible, enter = fadeIn(tween(450)), exit = fadeOut(tween(250))) {
        Box(
            Modifier.fillMaxSize().background(Color(0xCC000000))
                .clickable(null, null) { visible.targetState = false },
            contentAlignment = Alignment.Center
        ) {
            val shape = RoundedCornerShape(32.dp)
            Column(
                Modifier.animateEnterExit(
                    enter = scaleIn(tween(500, easing = FastOutSlowInEasing), 0.92f) +
                        slideInVertically(tween(500, easing = FastOutSlowInEasing)) { it / 10 },
                    exit = scaleOut(tween(250), 0.96f)
                ).padding(36.dp).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xF0232736), Color(0xF0141621))), shape)
                    .border(1.dp, Brush.linearGradient(listOf(Color(0x66FFFFFF), Color(0x11FFFFFF))), shape)
                    .clickable(null, null) {}.padding(horizontal = 28.dp, vertical = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("CRAFTED BY", color = Color(0xFF8A90A6), fontSize = 11.sp, letterSpacing = 3.sp)
                Text(
                    "Azma Refanda", color = Color.White, fontSize = 30.sp,
                    fontWeight = FontWeight.Light, modifier = Modifier.padding(top = 10.dp)
                )
                Box(Modifier.padding(vertical = 22.dp).width(40.dp).height(2.dp).background(accent))
                Text("Gallery", color = Color(0xFFB4B9CC), fontSize = 14.sp)
                Box(
                    Modifier.padding(top = 28.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp))
                        .background(accent).clickable { visible.targetState = false }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) { Text("Continue", color = Color(0xFF0B0F1F), fontWeight = FontWeight.Medium) }
            }
        }
    }
}
