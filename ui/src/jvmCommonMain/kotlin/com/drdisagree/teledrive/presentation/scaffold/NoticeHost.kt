package com.drdisagree.teledrive.presentation.scaffold

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.drdisagree.teledrive.presentation.components.glass.GlassBackdrop
import com.drdisagree.teledrive.presentation.components.glass.GlassSnackbarHost
import com.drdisagree.teledrive.presentation.common.CollectSnackbarMessages
import com.drdisagree.teledrive.presentation.common.UserNotices
import org.koin.compose.koinInject
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.SnackbarHostState

@Composable
internal fun NoticeHost(
    bottomInset: Dp,
    backdrop: GlassBackdrop?,
    modifier: Modifier = Modifier
) {
    val notices = koinInject<UserNotices>()
    val hostState = remember { SnackbarHostState() }

    CollectSnackbarMessages(notices.messages, hostState)

    val inset by animateDpAsState(targetValue = bottomInset, label = "noticeInset")

    GlassSnackbarHost(
        hostState = hostState,
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(bottom = inset),
        backdrop = backdrop
    )
}
