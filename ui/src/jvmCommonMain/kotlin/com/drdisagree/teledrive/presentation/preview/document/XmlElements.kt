package com.drdisagree.teledrive.presentation.preview.document

import org.w3c.dom.Element
import org.w3c.dom.Node

internal val Element.tag: String
    get() = localName ?: nodeName.substringAfter(':')

internal fun Element.children(): List<Element> {
    val nodes = childNodes
    return (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }
}

internal fun Element.children(tag: String): List<Element> = children().filter { it.tag == tag }

internal fun Element.child(tag: String): Element? = children().firstOrNull { it.tag == tag }

internal fun Element.descendants(tag: String): List<Element> {
    val found = mutableListOf<Element>()
    fun walk(node: Element) {
        node.children().forEach { child ->
            if (child.tag == tag) found += child
            walk(child)
        }
    }
    walk(this)
    return found
}

internal fun Element.attr(name: String): String? {
    val attributes = attributes
    for (index in 0 until attributes.length) {
        val attribute = attributes.item(index)
        val local = attribute.localName ?: attribute.nodeName.substringAfter(':')
        if (local == name) return attribute.nodeValue
    }
    return null
}

internal fun Element.attr(namespace: String, name: String): String? =
    getAttributeNodeNS(namespace, name)?.value

internal fun Node.isText(): Boolean =
    nodeType == Node.TEXT_NODE || nodeType == Node.CDATA_SECTION_NODE
