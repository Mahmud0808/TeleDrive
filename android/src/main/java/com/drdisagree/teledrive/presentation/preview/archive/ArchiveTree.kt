package com.drdisagree.teledrive.presentation.preview.archive

import com.drdisagree.teledrive.presentation.preview.ArchiveEntry
import com.drdisagree.teledrive.presentation.preview.ArchiveNode
import com.drdisagree.teledrive.presentation.preview.ArchiveRowState

/**
 * ZIP stores flat paths, so folders without their own entry are created from the paths below them.
 */
internal fun buildArchiveTree(entries: List<ArchiveEntry>): ArchiveNode {
    val root = ArchiveNode(path = "", name = "", isDirectory = true)

    for (entry in entries) {
        val segments = entry.name.split(SEPARATOR).filter { it.isNotEmpty() }
        if (segments.isEmpty()) continue

        var current = root
        segments.forEachIndexed { index, segment ->
            val leaf = index == segments.lastIndex && !entry.isDirectory
            val path = if (current.path.isEmpty()) segment else current.path + SEPARATOR + segment
            val child = current.children.getOrPut(segment) {
                ArchiveNode(path = path, name = segment, isDirectory = !leaf)
            }

            if (leaf) {
                child.sizeBytes = entry.sizeBytes
                child.compressedBytes = entry.compressedBytes
            }

            current = child
        }
    }

    aggregateSizes(root)
    return root
}

private fun aggregateSizes(node: ArchiveNode): Pair<Long, Long> {
    if (!node.isDirectory) return node.sizeBytes to node.compressedBytes

    var size = 0L
    var packed = 0L
    node.children.values.forEach { child ->
        val (childSize, childPacked) = aggregateSizes(child)
        size += childSize
        packed += childPacked
    }

    node.sizeBytes = size
    node.compressedBytes = packed
    return size to packed
}

internal fun countFolders(node: ArchiveNode): Int =
    node.children.values.sumOf { child ->
        if (child.isDirectory) 1 + countFolders(child) else 0
    }

internal fun flattenArchive(
    root: ArchiveNode,
    expanded: Set<String>,
    depth: Int = 0,
    out: MutableList<ArchiveRowState> = mutableListOf()
): List<ArchiveRowState> {
    val sorted = root.children.values.sortedWith(
        compareByDescending<ArchiveNode> { it.isDirectory }
            .thenBy { it.name.lowercase() }
    )

    for (child in sorted) {
        val isOpen = child.isDirectory && child.path in expanded
        out.add(ArchiveRowState(child, depth, isOpen))
        if (isOpen) flattenArchive(child, expanded, depth + 1, out)
    }

    return out
}

private const val SEPARATOR = "/"
