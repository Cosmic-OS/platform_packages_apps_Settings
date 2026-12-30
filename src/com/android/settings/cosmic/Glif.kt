/*
 * SPDX-FileCopyrightText: Cosmic-OS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.cosmic

import android.graphics.Color
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.children
import app.cosmic.pages.Dresser
import app.cosmic.pages.PageLook
import com.google.android.setupdesign.GlifLayout

/** Dresses the pages that go step by step. */
internal object Glif {
    fun dress(page: GlifLayout, dresser: Dresser) {
        page.setBackgroundBaseColor(android.content.res.ColorStateList.valueOf(Color.TRANSPARENT))
        page.background = null
        dresser.wear(page) {
            page.headerTextView?.typeface = PageLook.typeface(page.context, dresser.theme)
            ink(page, dresser)
        }
        page.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> ink(page, dresser) }
    }

    /** Text that stands on the sky. What has a background keeps its colours. */
    private fun ink(view: ViewGroup, dresser: Dresser) {
        val ink = dresser.theme.ink.toArgb()
        val muted = dresser.theme.muted.toArgb()
        view.children.forEach { child ->
            when {
                child is android.widget.Button -> Unit
                child is EditText -> if (child.currentTextColor != ink) child.setTextColor(ink)
                child is TextView && child.background == null -> {
                    val colour = if (child.id == com.google.android.setupdesign.R.id.suc_layout_title) ink else muted
                    if (child.currentTextColor != colour && child.error == null) child.setTextColor(colour)
                }
                child is ViewGroup && child.background == null -> ink(child, dresser)
            }
        }
    }
}
