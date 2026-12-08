package com.drdisagree.teledrive.presentation.preview.document

import org.w3c.dom.Element
import java.io.File

internal object PptxReader {

    private const val PRESENTATION = "ppt/presentation.xml"
    private const val RELATIONSHIPS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"

    private val titleTypes = setOf("title", "ctrTitle")

    private class Slide(
        val pkg: ZipPackage,
        val rels: Map<String, ZipPackage.Relationship>,
        val collector: BlockCollector
    )

    fun read(file: File): DocumentContent = ZipPackage(file).use { pkg ->
        val root = pkg.xml(PRESENTATION) ?: error("Missing $PRESENTATION")
        val rels = pkg.relationships(PRESENTATION)
        val slides = root.child("sldIdLst")?.children("sldId").orEmpty().mapNotNull { sldId ->
            val id = sldId.attr(RELATIONSHIPS, "id") ?: sldId.attr("id")
            id?.let { rels[it] }?.takeUnless { it.external }?.target
        }
        val collector = BlockCollector()
        slides.forEachIndexed { index, path ->
            if (collector.isFull) {
                collector.markTruncated()
                return@forEachIndexed
            }
            collector.add(DocBlock.SlideHeader(index + 1))
            runCatching {
                val slide = pkg.xml(path) ?: return@runCatching
                val context = Slide(pkg, pkg.relationships(path), collector)
                slide.child("cSld")?.child("spTree")?.let { shapes(it, context) }
            }
        }
        collector.build()
    }

    private fun shapes(tree: Element, slide: Slide) {
        for (shape in tree.children()) {
            runCatching {
                when (shape.tag) {
                    "sp" -> textShape(shape, slide)
                    "grpSp" -> shapes(shape, slide)
                    "graphicFrame" -> shape.descendants("tbl").firstOrNull()?.let { slide.collector.add(table(it, slide)) }
                    "pic" -> picture(shape, slide)
                    "AlternateContent" -> shape.children().firstOrNull()?.let { shapes(it, slide) }
                }
            }
        }
    }

    private fun textShape(shape: Element, slide: Slide) {
        val body = shape.child("txBody") ?: return
        val ph = shape.child("nvSpPr")?.child("nvPr")?.child("ph")
        val placeholder = ph?.attr("type")
        val title = placeholder in titleTypes
        val bulletedByLayout = ph != null && (placeholder == null || placeholder == "body" || placeholder == "obj")
        val counters = IntArray(9)
        for (p in body.children("p")) {
            val runs = runs(p, slide)
            if (title) {
                slide.collector.add(DocBlock.Heading(2, runs))
                continue
            }
            val props = p.child("pPr")
            val level = props?.attr("lvl")?.toIntOrNull()?.coerceIn(0, 8) ?: 0
            val marker = when {
                props?.child("buNone") != null -> null
                props?.child("buChar") != null -> props.child("buChar")?.attr("char") ?: "•"
                props?.child("buAutoNum") != null -> {
                    val start = props.child("buAutoNum")?.attr("startAt")?.toIntOrNull() ?: 1
                    counters[level] = if (counters[level] == 0) start else counters[level] + 1
                    for (deeper in level + 1 until counters.size) counters[deeper] = 0
                    "${counters[level]}."
                }
                bulletedByLayout -> "•"
                else -> null
            }
            if (props?.child("buAutoNum") == null) {
                for (deeper in level until counters.size) counters[deeper] = 0
            }
            if (runs.isEmpty()) continue
            slide.collector.add(
                DocBlock.Paragraph(
                    runs = runs,
                    listMarker = marker,
                    indent = if (marker != null) level else 0
                )
            )
        }
    }

    private fun runs(p: Element, slide: Slide): List<TextRun> {
        val result = mutableListOf<TextRun>()
        for (child in p.children()) {
            when (child.tag) {
                "r", "fld" -> {
                    val text = child.child("t")?.textContent.orEmpty()
                    if (text.isEmpty()) continue
                    val props = child.child("rPr")
                    val link = props?.child("hlinkClick")?.let { it.attr(RELATIONSHIPS, "id") ?: it.attr("id") }
                    result += TextRun(
                        text = text,
                        bold = props.flag("b"),
                        italic = props.flag("i"),
                        underline = props?.attr("u")?.let { it != "none" } == true,
                        strike = props?.attr("strike")?.let { it != "noStrike" } == true,
                        url = link?.let { slide.rels[it] }?.takeIf { it.external }?.target
                    )
                }
                "br" -> result += TextRun("\n")
            }
        }
        return merge(result)
    }

    private fun Element?.flag(name: String): Boolean {
        val value = this?.attr(name) ?: return false
        return value == "1" || value == "true"
    }

    private fun merge(runs: List<TextRun>): List<TextRun> {
        val merged = mutableListOf<TextRun>()
        for (run in runs) {
            val last = merged.lastOrNull()
            if (last != null && last.copy(text = "") == run.copy(text = "")) {
                merged[merged.lastIndex] = last.copy(text = last.text + run.text)
            } else {
                merged += run
            }
        }
        return merged
    }

    private fun table(tbl: Element, slide: Slide): DocBlock.Table {
        val rows = tbl.children("tr").take(DocumentLimits.MAX_ROWS).map { tr ->
            tr.children("tc").take(DocumentLimits.MAX_COLUMNS).map { tc ->
                val cell = mutableListOf<TextRun>()
                tc.child("txBody")?.children("p").orEmpty().forEach { p ->
                    val runs = runs(p, slide)
                    if (runs.isNotEmpty()) {
                        if (cell.isNotEmpty()) cell += TextRun("\n")
                        cell += runs
                    }
                }
                merge(cell)
            }
        }
        return DocBlock.Table(rows)
    }

    private fun picture(pic: Element, slide: Slide) {
        val blip = pic.descendants("blip").firstOrNull() ?: return
        val id = blip.attr(RELATIONSHIPS, "embed") ?: blip.attr("embed") ?: return
        val rel = slide.rels[id]?.takeUnless { it.external } ?: return
        slide.pkg.image(rel.target)?.let { slide.collector.add(DocBlock.Image(it)) }
    }
}
