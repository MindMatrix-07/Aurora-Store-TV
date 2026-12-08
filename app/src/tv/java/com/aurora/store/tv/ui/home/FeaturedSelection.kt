/*
 * Modified for Aurora Store TV on 2026-12-08.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv.ui.home

/** Each loaded section gets a turn before taking another suggestion from the same row. */
internal fun <T, K> featuredSuggestions(sections: List<List<T>>, key: (T) -> K): List<T> {
    val seen = hashSetOf<K>()
    return buildList {
        for (index in 0 until (sections.maxOfOrNull { it.size } ?: 0)) {
            sections.forEach { section ->
                section.getOrNull(index)?.let { if (seen.add(key(it))) add(it) }
            }
        }
    }
}
