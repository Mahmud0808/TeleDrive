package com.drdisagree.teledrive.presentation.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.StorageSlice
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.components.chartColor
import com.drdisagree.teledrive.presentation.components.iconFor
import com.drdisagree.teledrive.presentation.components.label
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.file_count
import org.jetbrains.compose.resources.pluralStringResource

@Composable
internal fun StorageLegend(
    slices: List<StorageSlice>,
    onOpenCategory: (FileCategory) -> Unit
) {
    val counts = slices.map { slice ->
        pluralStringResource(Res.plurals.file_count, slice.fileCount, slice.fileCount)
    }
    val sizes = slices.map { Formatters.bytes(it.totalBytes) }
    val style = LegendTextStyle
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val countWidth = with(density) {
        counts.maxOf { measurer.measure(it, style).size.width }.toDp()
    }
    val sizeWidth = with(density) {
        sizes.maxOf { measurer.measure(it, style).size.width }.toDp()
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        slices.forEachIndexed { index, slice ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onOpenCategory(slice.category) }
                    .semantics(mergeDescendants = true) {}
                    .padding(horizontal = 20.dp, vertical = LEGEND_ROW_GAP),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = iconFor(slice.category),
                    contentDescription = null,
                    tint = slice.category.chartColor(),
                    modifier = Modifier.size(LEGEND_ICON)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = slice.category.label(),
                    style = style,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(16.dp))
                Text(
                    text = counts[index],
                    style = style,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(countWidth)
                )
                Spacer(Modifier.width(16.dp))
                Text(
                    text = sizes[index],
                    style = style,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(sizeWidth)
                )
            }
        }
    }
}

private val LegendTextStyle: TextStyle
    @Composable get() = MaterialTheme.typography.bodyLarge

private val LEGEND_ICON = 20.dp

private val LEGEND_ROW_GAP = 12.dp
