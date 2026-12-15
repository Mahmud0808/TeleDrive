package com.drdisagree.teledrive.presentation.preview.pdf

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText

internal fun ComposeContentTestRule.onAllNodesWithTextExists(text: String): Boolean =
    onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

internal fun ComposeContentTestRule.onAllNodesWithContentDescriptionExists(label: String): Boolean =
    onAllNodesWithContentDescription(label).fetchSemanticsNodes().isNotEmpty()

internal fun ComposeContentTestRule.onAllNodesWithTextMatchesExists(pattern: Regex): Boolean =
    onAllNodes(
        SemanticsMatcher("text matches $pattern") { node ->
            node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.any { pattern.matches(it.text) }
        }
    ).fetchSemanticsNodes().isNotEmpty()

internal fun ComposeContentTestRule.onAllNodesWithContentDescriptionMatchesExists(pattern: Regex): Boolean =
    onAllNodes(
        SemanticsMatcher("description matches $pattern") { node ->
            node.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }.any { pattern.matches(it) }
        }
    ).fetchSemanticsNodes().isNotEmpty()
