/*
 * Modified for Aurora Store TV on 2026-12-08.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv.ui.home

/** Each loaded section gets a turn before taking another suggestion from the same row. */
internal fun <T, K> featuredSuggestions(sections: List<List<T>>, key: (T) -> K): List<T> {
    val seen = hashSetOf<K>()
    val rows = sections.map { it.iterator() }
    return buildList {
        while (rows.any { it.hasNext() }) {
            rows.forEach { row ->
                while (row.hasNext()) {
                    val suggestion = row.next()
                    if (seen.add(key(suggestion))) {
                        add(suggestion)
                        break
                    }
                }
            }
        }
    }
}
