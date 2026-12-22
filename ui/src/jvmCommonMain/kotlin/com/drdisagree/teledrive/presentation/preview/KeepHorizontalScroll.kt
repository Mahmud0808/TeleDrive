package com.drdisagree.teledrive.presentation.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity

@Composable
fun Modifier.keepHorizontalScroll(): Modifier {
    val connection = remember {
        object : NestedScrollConnection {
            var scrolled = false

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed.x != 0f) scrolled = true
                return if (scrolled) Offset(available.x, 0f) else Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val kept = if (scrolled) Velocity(available.x, 0f) else Velocity.Zero
                scrolled = false
                return kept
            }
        }
    }

    return nestedScroll(connection)
}
