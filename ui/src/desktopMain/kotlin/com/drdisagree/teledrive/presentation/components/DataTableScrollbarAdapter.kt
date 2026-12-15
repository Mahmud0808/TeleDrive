package com.drdisagree.teledrive.presentation.components

import androidx.compose.foundation.v2.ScrollbarAdapter
import com.seanproctor.datatable.DataTableScrollState
import kotlin.math.roundToInt

internal class DataTableScrollbarAdapter(private val state: DataTableScrollState) : ScrollbarAdapter {
    override val scrollOffset: Double get() = state.offset.toDouble()
    override val contentSize: Double get() = state.totalSize.toDouble()
    override val viewportSize: Double get() = state.viewportSize.toDouble()

    override suspend fun scrollTo(scrollOffset: Double) {
        state.scrollTo(scrollOffset.roundToInt())
    }
}
