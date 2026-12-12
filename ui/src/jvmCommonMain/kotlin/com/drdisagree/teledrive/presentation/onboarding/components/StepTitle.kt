package com.drdisagree.teledrive.presentation.onboarding.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.platform.LocalPlatformCapabilities

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun StepTitle(title: String, description: String) {
    Column(
        modifier = Modifier
            .semantics(mergeDescendants = true) { heading() }
            .focusable(enabled = !LocalPlatformCapabilities.current.usesRemoteControl)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
