package com.drdisagree.teledrive.presentation.preview.pdf

import android.graphics.Color
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.graphics.createBitmap
import com.drdisagree.teledrive.presentation.preview.PdfLink
import com.drdisagree.teledrive.presentation.preview.RenderedPage
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.preview_page_number
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PdfPage(
    renderer: PdfRenderer,
    renderMutex: Mutex,
    pageIndex: Int,
    onJumpToPage: (Int) -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val rendered by produceState<RenderedPage?>(initialValue = null, renderer, pageIndex) {
        value = withContext(Dispatchers.IO) {
            renderMutex.withLock {
                runCatching {
                    renderer.openPage(pageIndex).use { page ->
                        val scale = TARGET_WIDTH.toFloat() / page.width
                        val bitmap = createBitmap(
                            TARGET_WIDTH,
                            (page.height * scale).toInt().coerceAtLeast(1)
                        )
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        RenderedPage(bitmap, linksOf(page))
                    }
                }.getOrNull()
            }
        }
    }

    val page = rendered
    if (page == null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(PLACEHOLDER_RATIO)
        )
        return
    }

    val ratio = page.bitmap.width.toFloat() / page.bitmap.height
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
    ) {
        Image(
            bitmap = page.bitmap.asImageBitmap(),
            contentDescription = stringResource(Res.string.preview_page_number, pageIndex + 1),
            modifier = Modifier.fillMaxSize()
        )
        page.links.forEach { link ->
            val linkLabel = link.uri
                ?: link.targetPage?.let { stringResource(Res.string.preview_page_number, it + 1) }
            Box(
                modifier = Modifier
                    .offset(x = maxWidth * link.left, y = maxHeight * link.top)
                    .size(
                        width = maxWidth * (link.right - link.left),
                        height = maxHeight * (link.bottom - link.top)
                    )
                    .clickable(role = Role.Button) {
                        link.uri?.let { uri ->
                            if (uri.substringBefore(':').lowercase() in setOf("http", "https")) {
                                runCatching { uriHandler.openUri(uri) }
                            }
                        }
                            ?: link.targetPage?.let(onJumpToPage)
                    }
                    .semantics { linkLabel?.let { contentDescription = it } }
            )
        }
    }
}

/**
 * The platform only exposes link rectangles from Android 15; older releases render without them
 * rather than ship a parser.
 */
private fun linksOf(page: PdfRenderer.Page): List<PdfLink> {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return emptyList()
    val width = page.width.toFloat()
    val height = page.height.toFloat()
    if (width <= 0f || height <= 0f) return emptyList()

    return runCatching {
        val external = page.linkContents.flatMap { content ->
            content.bounds.map { bounds -> bounds to content.uri.toString() }
        }.map { (bounds, uri) -> bounds.toLink(width, height, uri = uri) }

        val internal = page.gotoLinks.flatMap { content ->
            content.bounds.map { bounds -> bounds to content.destination.pageNumber }
        }.map { (bounds, target) -> bounds.toLink(width, height, targetPage = target) }

        external + internal
    }.getOrDefault(emptyList())
}

private fun RectF.toLink(
    pageWidth: Float,
    pageHeight: Float,
    uri: String? = null,
    targetPage: Int? = null
): PdfLink = PdfLink(
    left = (left / pageWidth).coerceIn(0f, 1f),
    top = (top / pageHeight).coerceIn(0f, 1f),
    right = (right / pageWidth).coerceIn(0f, 1f),
    bottom = (bottom / pageHeight).coerceIn(0f, 1f),
    uri = uri,
    targetPage = targetPage
)

private const val TARGET_WIDTH = 1080
private const val PLACEHOLDER_RATIO = 0.7f
