package com.drdisagree.teledrive.presentation.proxy.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.proxy.ProxyReachability
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.proxy_reachable
import com.drdisagree.teledrive.resources.proxy_server_reachable
import com.drdisagree.teledrive.resources.proxy_testing
import com.drdisagree.teledrive.resources.proxy_unreachable
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ReachabilityLine(reachability: ProxyReachability) {
    val tint: Color = when (reachability) {
        ProxyReachability.TESTING -> MaterialTheme.colorScheme.onSurfaceVariant
        ProxyReachability.ANSWERED -> MaterialTheme.colorScheme.primary
        ProxyReachability.REACHABLE -> MaterialTheme.colorScheme.tertiary
        ProxyReachability.UNREACHABLE -> MaterialTheme.colorScheme.error
    }

    Row(
        modifier = Modifier.padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (reachability) {
            ProxyReachability.TESTING -> LoadingIndicator(modifier = Modifier.size(16.dp))

            ProxyReachability.ANSWERED -> Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )

            ProxyReachability.REACHABLE -> Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )

            ProxyReachability.UNREACHABLE -> Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(
                when (reachability) {
                    ProxyReachability.TESTING -> Res.string.proxy_testing
                    ProxyReachability.ANSWERED -> Res.string.proxy_reachable
                    ProxyReachability.REACHABLE -> Res.string.proxy_server_reachable
                    ProxyReachability.UNREACHABLE -> Res.string.proxy_unreachable
                }
            ),
            style = MaterialTheme.typography.labelMedium,
            color = tint
        )
    }
}
