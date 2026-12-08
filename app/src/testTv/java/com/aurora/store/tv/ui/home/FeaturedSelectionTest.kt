/*
 * Modified for Aurora Store TV on 2026-12-08.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv.ui.home
import org.junit.Assert.assertEquals
import org.junit.Test
class FeaturedSelectionTest {
    @Test fun rotatesAcrossAllSectionsBeforeReturningToTheTopRow() {
        assertEquals(
            listOf("a", "x", "z", "b", "y", "c"),
            featuredSuggestions(listOf(listOf("a", "c", "b"), listOf("x", "y"), listOf("z"))) {
                it
            }
        )
    }

    @Test fun duplicateAppsAndEmptySectionsDoNotCreateRepeatedSlides() {
        assertEquals(
            listOf("a", "c", "b"),
            featuredSuggestions(listOf(emptyList(), listOf("a", "b"), listOf("a", "c"))) { it }
        )
    }

    @Test fun emptyCatalogHasNoSlides() {
        assertEquals(emptyList<String>(), featuredSuggestions(emptyList<List<String>>()) { it })
    }
}
