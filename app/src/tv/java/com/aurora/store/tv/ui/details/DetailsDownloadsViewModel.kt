/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.details

import androidx.lifecycle.ViewModel
import com.aurora.store.data.helper.DownloadHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Download state not exposed by the shared details viewmodel (failures and pending installs). */
@HiltViewModel
class DetailsDownloadsViewModel @Inject constructor(downloadHelper: DownloadHelper) : ViewModel() {
    val downloads = downloadHelper.downloadsList
}
