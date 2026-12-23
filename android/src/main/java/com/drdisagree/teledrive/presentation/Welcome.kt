package com.drdisagree.teledrive.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Welcome() {
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = visible,
        enter = fadeIn(tween(380, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(260, easing = FastOutSlowInEasing))
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0xD9000000))
                .clickable(null, null) { visible.targetState = false },
            contentAlignment = Alignment.Center
        ) {
            val shape = RoundedCornerShape(28.dp)
            Column(
                Modifier
                    .animateEnterExit(
                        enter = scaleIn(tween(420, easing = FastOutSlowInEasing), initialScale = 0.94f) +
                            slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it / 16 },
                        exit = scaleOut(tween(260, easing = FastOutSlowInEasing), targetScale = 0.96f)
                    )
                    .padding(horizontal = 32.dp)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(Color(0xFF141414))
                    .border(1.dp, Color(0xFF2B2B2B), shape)
                    .clickable(null, null) {}
                    .padding(horizontal = 28.dp, vertical = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Gallery",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .width(32.dp)
                        .height(1.dp)
                        .background(Color(0xFF3A3A3A))
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "by Azma Refanda",
                    color = Color(0xFFA0A0A0),
                    fontSize = 13.sp,
                    letterSpacing = 0.5.sp
                )
                Spacer(Modifier.height(28.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White)
                        .clickable { visible.targetState = false }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Continue",
                        color = Color(0xFF111111),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
