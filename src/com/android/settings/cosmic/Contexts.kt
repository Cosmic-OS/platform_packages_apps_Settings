/*
 * SPDX-FileCopyrightText: Cosmic-OS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.cosmic

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import app.cosmic.pages.CosmicPages
import app.cosmic.pages.Dresser

/** What dresses the page this is the context of, or null if that has a look of its own. */
internal fun Context.dresser(): Dresser? {
    var at: Context? = this
    while (at is ContextWrapper && at !is Activity) at = at.baseContext
    return (at as? Activity)?.let(CosmicPages::of)
}
