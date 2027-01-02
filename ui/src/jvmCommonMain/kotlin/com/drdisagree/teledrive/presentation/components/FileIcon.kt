package com.drdisagree.teledrive.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.ui.graphics.vector.ImageVector
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.files.TypeScriptNames
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.presentation.preview.document.DocumentFormat

fun iconFor(category: FileCategory): ImageVector = when (category) {
    FileCategory.IMAGE -> Icons.Outlined.Image
    FileCategory.VIDEO -> Icons.Outlined.VideoFile
    FileCategory.AUDIO -> Icons.Outlined.AudioFile
    FileCategory.DOCUMENT -> Icons.Outlined.Description
    FileCategory.BOOK -> Icons.AutoMirrored.Outlined.MenuBook
    FileCategory.ARCHIVE -> Icons.Outlined.Archive
    FileCategory.APP -> Icons.Outlined.Apps
    FileCategory.OTHER -> Icons.AutoMirrored.Outlined.InsertDriveFile
}

fun iconFor(
    fileName: String,
    mimeType: String = MimeTypes.fromFileName(fileName),
    category: FileCategory = FileCategory.fromMimeType(mimeType, fileName)
): ImageVector {
    val extension = fileName.substringAfterLast('.', "").lowercase()

    return when {
        MimeTypes.isPdf(mimeType) || extension == "pdf" -> Icons.Outlined.PictureAsPdf
        MimeTypes.isApk(mimeType, fileName) || extension in androidPackageExtensions ->
            Icons.Outlined.Android

        else -> when (DocumentFormat.of(fileName)) {
            DocumentFormat.XLSX, DocumentFormat.ODS, DocumentFormat.CSV, DocumentFormat.TSV ->
                Icons.Outlined.TableChart

            DocumentFormat.PPTX, DocumentFormat.ODP -> Icons.Outlined.Slideshow
            DocumentFormat.EPUB -> Icons.AutoMirrored.Outlined.MenuBook
            DocumentFormat.DOCX, DocumentFormat.ODT, DocumentFormat.RTF -> Icons.Outlined.Description
            null -> when {
                extension in codeExtensions ||
                        (TypeScriptNames.matches(fileName) && MimeTypes.isText(mimeType)) ->
                    Icons.Outlined.Code

                MimeTypes.isText(mimeType) || MimeTypes.isTextName(fileName) ->
                    Icons.AutoMirrored.Outlined.Article

                else -> iconFor(category)
            }
        }
    }
}

private val androidPackageExtensions = setOf("aab", "apks", "apkm", "xapk", "obb")

private val codeExtensions = setOf(
    "json", "jsonc", "xml", "yaml", "yml", "toml", "ini", "html", "htm", "css", "scss", "less",
    "js", "mjs", "cjs", "jsx", "tsx", "dart", "py", "java", "kt", "kts", "swift", "c", "h", "cpp",
    "hpp", "cc", "cs", "go", "rs", "rb", "php", "sh", "bash", "zsh", "fish", "bat", "cmd", "ps1",
    "sql", "gradle", "lua", "r", "pl", "scala", "groovy", "vue", "svelte", "proto", "graphql", "gql",
    "gl"
)
