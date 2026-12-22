package com.drdisagree.teledrive.presentation.preview.pdf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.presentation.components.LoadingState
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.player_exit_full_screen
import com.drdisagree.teledrive.resources.player_full_screen
import com.drdisagree.teledrive.resources.preview_pdf_copy
import com.drdisagree.teledrive.resources.preview_pdf_match_count
import com.drdisagree.teledrive.resources.preview_pdf_no_matches
import com.drdisagree.teledrive.resources.preview_pdf_search
import io.github.yuroyami.kitepdf.PdfDocument
import io.github.yuroyami.kitepdf.compose.KiteDocLayout
import io.github.yuroyami.kitepdf.compose.KiteDocView
import io.github.yuroyami.kitepdf.compose.KiteDocViewColors
import io.github.yuroyami.kitepdf.compose.KiteHighlight
import io.github.yuroyami.kitepdf.compose.KitePageFit
import io.github.yuroyami.kitepdf.compose.KiteRenderSpec
import io.github.yuroyami.kitepdf.compose.KiteSelectionMenu
import io.github.yuroyami.kitepdf.compose.KiteSelectionMenuItem
import io.github.yuroyami.kitepdf.compose.rememberKiteDocViewState
import io.github.yuroyami.kitepdf.core.KiteDocument
import io.github.yuroyami.kitepdf.core.KiteSearchHit
import io.github.yuroyami.kitepdf.core.KiteSearchOptions
import io.github.yuroyami.kitepdf.text.search
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

@Composable
fun PdfViewer(
    path: String,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    controlsVisible: Boolean = true,
    onTap: (() -> Unit)? = null,
    fullscreen: Boolean? = null,
    onToggleFullscreen: () -> Unit = {},
    failure: @Composable () -> Unit
) {
    val opened by produceState<Result<OpenedPdf>?>(null, path) {
        val result = withContext(Dispatchers.IO) { runCatching { OpenedPdf.open(File(path)) } }
        value = result
        awaitDispose { result.getOrNull()?.close() }
    }

    val current = opened
    when {
        current == null -> LoadingState(modifier)
        current.isFailure -> failure()
        else -> PdfDocumentView(
            document = current.getOrThrow().document,
            modifier = modifier,
            contentPadding = contentPadding,
            controlsVisible = controlsVisible,
            onTap = onTap,
            fullscreen = fullscreen,
            onToggleFullscreen = onToggleFullscreen
        )
    }
}

@Composable
private fun PdfDocumentView(
    document: KiteDocument,
    modifier: Modifier,
    contentPadding: PaddingValues,
    controlsVisible: Boolean,
    onTap: (() -> Unit)?,
    fullscreen: Boolean?,
    onToggleFullscreen: () -> Unit
) {
    val state = rememberKiteDocViewState(document)
    val pdf = document as? PdfDocument
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val copy: (String) -> Unit = { text ->
        scope.launch { clipboard.setClipEntry(plainTextClipEntry(text)) }
    }

    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var searchedQuery by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<KiteSearchHit>>(emptyList()) }
    var currentHit by remember { mutableIntStateOf(0) }
    val currentColor = MaterialTheme.colorScheme.primary.copy(alpha = CURRENT_HIT_ALPHA)

    var layoutPadding by remember { mutableStateOf(contentPadding) }
    LaunchedEffect(state, contentPadding) {
        snapshotFlow { state.isZoomed }.first { !it }
        layoutPadding = contentPadding
    }

    LaunchedEffect(document, query) {
        if (pdf == null || query.isBlank()) {
            hits = emptyList()
            searchedQuery = ""
            return@LaunchedEffect
        }

        delay(SEARCH_DEBOUNCE_MS)
        val found = withContext(Dispatchers.Default) {
            pdf.search(query, KiteSearchOptions())
                .onEach { ensureActive() }
                .take(MAX_HITS)
                .toList()
        }

        currentHit = 0
        hits = found
        searchedQuery = query
    }

    LaunchedEffect(hits) { state.searchHighlights = hits }
    LaunchedEffect(hits, currentHit) {
        val hit = hits.getOrNull(currentHit)
        state.highlights = hit?.let { listOf(KiteHighlight(hit = it, color = currentColor)) }.orEmpty()

        if (hit != null && hit.pageIndex !in state.visiblePages) {
            state.animateScrollToPage(hit.pageIndex)
        }
    }

    val step: (Int) -> Unit = { delta ->
        if (hits.isNotEmpty()) currentHit = (currentHit + delta).mod(hits.size)
    }
    val closeSearch = {
        searching = false
        query = ""
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                val shortcut = event.type == KeyEventType.KeyDown &&
                    (event.isCtrlPressed || event.isMetaPressed)

                when {
                    shortcut && event.key == Key.F && pdf != null -> {
                        searching = true
                        true
                    }

                    shortcut && event.key == Key.C && state.selection != null -> {
                        state.selection?.text?.let(copy)
                        true
                    }

                    fullscreen == null || searching || state.focusedField != null ||
                        event.type != KeyEventType.KeyDown || shortcut -> false

                    event.key == Key.F -> {
                        onToggleFullscreen()
                        true
                    }

                    event.key == Key.Escape && fullscreen && state.selection == null -> {
                        onToggleFullscreen()
                        true
                    }

                    else -> false
                }
            }
    ) {
        val copyLabel = stringResource(Res.string.preview_pdf_copy)
        if (pdf != null) PdfPageUnderlay(state = state, document = pdf, color = PAGE_COLOR)

        KiteDocView(
            state = state,
            modifier = Modifier.fillMaxSize(),
            layout = KiteDocLayout.Continuous(contentPadding = layoutPadding, fit = KitePageFit.PAGE),
            renderSpec = KiteRenderSpec.Rasterized(cacheBudgetBytes = CACHE_BUDGET_BYTES),
            colors = KiteDocViewColors(pageBackground = PAGE_COLOR, viewportBackground = Color.Transparent),
            selectionEnabled = true,
            onTap = { onTap?.invoke() },
            overlay = { viewState ->
                KiteSelectionMenu(
                    state = viewState,
                    items = listOf(KiteSelectionMenuItem(label = copyLabel, onClick = { copy(it.text) }))
                )
            }
        )

        PdfScrollIndicator(
            state = state,
            document = pdf,
            contentPadding = contentPadding,
            showPageNumber = !searching
        )

        if (searching) {
            PdfSearchBar(
                query = query,
                onQueryChange = { query = it },
                matchLabel = when {
                    searchedQuery.isEmpty() || searchedQuery != query -> null
                    hits.isEmpty() -> stringResource(Res.string.preview_pdf_no_matches)
                    else -> stringResource(Res.string.preview_pdf_match_count, currentHit + 1, hits.size)
                },
                hasMatches = hits.isNotEmpty(),
                onPrevious = { step(-1) },
                onNext = { step(1) },
                onClose = closeSearch,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(contentPadding)
                    .padding(12.dp)
                    .widthIn(max = SEARCH_BAR_MAX_WIDTH)
                    .fillMaxWidth()
            )
        } else if (controlsVisible) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(contentPadding)
                    .padding(16.dp)
            ) {
                fullscreen?.let { active ->
                    val fullscreenLabel = stringResource(
                        if (active) Res.string.player_exit_full_screen else Res.string.player_full_screen
                    )

                    IconTooltip(label = fullscreenLabel) {
                        SmallFloatingActionButton(onClick = onToggleFullscreen) {
                            Icon(
                                imageVector = if (active) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                contentDescription = fullscreenLabel
                            )
                        }
                    }
                }

                if (pdf != null) {
                    val searchLabel = stringResource(Res.string.preview_pdf_search)
                    IconTooltip(label = searchLabel) {
                        SmallFloatingActionButton(onClick = { searching = true }) {
                            Icon(Icons.Filled.Search, contentDescription = searchLabel)
                        }
                    }
                }
            }
        }
    }
}

private const val SEARCH_DEBOUNCE_MS = 300L
private const val MAX_HITS = 1000
private const val CURRENT_HIT_ALPHA = 0.45f
private const val CACHE_BUDGET_BYTES = 48L * 1024 * 1024
private val SEARCH_BAR_MAX_WIDTH = 560.dp
private val PAGE_COLOR = Color.White
