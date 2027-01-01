/*
 * SPDX-FileCopyrightText: Cosmic-OS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.cosmic

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.VectorDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.core.view.children
import androidx.core.view.insets.ProtectionLayout
import androidx.recyclerview.widget.RecyclerView
import app.cosmic.glass.GlassKind
import app.cosmic.pages.Dresser
import app.cosmic.pages.PageLook
import app.cosmic.pages.R as Marks
import com.android.internal.widget.LockPatternView
import com.android.settings.password.PasswordRequirementAdapter
import com.google.android.material.button.MaterialButton
import com.google.android.material.color.MaterialColors
import com.google.android.material.textfield.TextInputLayout
import com.google.android.setupcompat.template.FooterBarMixin
import com.google.android.setupdesign.GlifLayout
import com.google.android.setupdesign.R as Parts

/** Dresses the pages that go step by step, such as those of the setup, or for choosing a PIN. */
internal class Glif private constructor(private val page: GlifLayout, private val dresser: Dresser) {
    private val density = page.resources.displayMetrics.density
    private val ink get() = dresser.theme.ink.toArgb()
    private val muted get() = dresser.theme.muted.toArgb()
    private val accent get() = dresser.theme.accent.toArgb()

    /** What says that something is wrong, in the page's own red. That is made for a pale page. */
    private val wrong = MaterialColors.getColor(page, androidx.appcompat.R.attr.colorError, WRONG)

    private fun dress() {
        page.setBackgroundBaseColor(ColorStateList.valueOf(Color.TRANSPARENT))
        page.background = null
        // A band in the colour of an ordinary page, below the clock of the status bar.
        page.findViewById<View>(Parts.id.sud_layout_protection)?.let { (it as? ProtectionLayout)?.setProtections(emptyList()) }
        // The planet is beside the title, and not in its way. The sign above stays in the middle.
        page.findManagedViewById<View>(Parts.id.sud_layout_header)?.let { header ->
            header.setTag(Marks.id.cosmic_pane, true)
        }
        dresser.wear(page) {
            page.headerTextView?.typeface = if (dresser.sky.isStep) PageLook.body(page.context) else PageLook.typeface(page.context, dresser.theme)
            follow()
        }
        // Buttons get other colours when they are turned on, and pages add to themselves later.
        dresser.beforeFrames(page) {
            follow()
            true
        }
    }

    private fun follow() {
        for (id in SCROLLS) page.findViewById<View>(id)?.let(::end)
        page.findManagedViewById<View>(Parts.id.sud_layout_header)?.let { header ->
            sky(header)
            alone(header)
            for (text in listOfNotNull(page.headerTextView, page.descriptionTextView)) aside(text)
        }
        page.findManagedViewById<ImageView>(Parts.id.sud_layout_icon)?.let { tint(it, accent) }
        page.findViewById<Button>(Parts.id.sud_floating_back_button)?.let(::back)
        val footer = page.getMixin(FooterBarMixin::class.java)?.buttonContainer
        if (footer?.background != null) footer.background = null
        page.children.forEach(::sky)
    }

    /** What scrolls goes on far behind the buttons below, which have no band of colour here. It ends above them instead, and fades. */
    private fun end(scroll: View) {
        val room = scroll.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        if (room.topMargin >= 0 && room.bottomMargin >= 0) return
        val above = minOf(room.topMargin, 0)
        val below = minOf(room.bottomMargin, 0)
        scroll.setPaddingRelative(scroll.paddingStart, maxOf(scroll.paddingTop + above, 0), scroll.paddingEnd, maxOf(scroll.paddingBottom + below, 0))
        room.topMargin -= above
        room.bottomMargin -= below
        scroll.layoutParams = room
        scroll.isVerticalFadingEdgeEnabled = true
        scroll.setFadingEdgeLength((FADE * density).toInt())
    }

    /** In a list the header is a row, or in one, and lists make room for the planet too. Here the texts do that themselves. */
    private fun alone(header: View) {
        val row = generateSequence(header) { it.parent as? View }.takeWhile { it !is RecyclerView && it !== page }.last()
        if (row.parent !is RecyclerView) return
        row.setTag(Marks.id.cosmic_pane, true)
        val own = row.getTag(Marks.id.cosmic_aside) as? Int ?: return
        row.setTag(Marks.id.cosmic_aside, null)
        row.setPaddingRelative(row.paddingStart, row.paddingTop, own, row.paddingBottom)
    }

    /** What stands on the sky has its colours. A card keeps its own. */
    private fun sky(part: View) {
        when (part) {
            is CompoundButton -> {
                write(part, ink)
                if (part.buttonTintList?.defaultColor != accent) part.buttonTintList = ColorStateList.valueOf(accent)
            }
            is MaterialButton -> button(part)
            is Button -> Unit
            is EditText -> write(part, ink)
            is TextView -> if (part.background == null) write(part, if (part.currentTextColor == wrong || part.currentTextColor == WRONG) WRONG else if (part.id == Parts.id.suc_layout_title) ink else muted)
            is ImageView -> if (part.id != Parts.id.sud_layout_icon && part.background == null && (part.drawable as? VectorDrawable)?.let { it.intrinsicWidth <= SIGN * density } == true) tint(part, muted)
            is LockPatternView -> if (part.getTag(Marks.id.cosmic_ink) != accent) {
                part.setTag(Marks.id.cosmic_ink, accent)
                part.setColors(accent, accent, WRONG)
                part.setDotColors(ink, accent)
            }
            // The rows of settings see to themselves. What a PIN needs is a list too, and stands on the sky.
            is RecyclerView -> if (part.adapter is PasswordRequirementAdapter) part.children.forEach(::sky)
            is TextInputLayout -> {
                field(part)
                part.children.forEach(::sky)
            }
            is ViewGroup -> if (part.background == null || part.background is ColorDrawable) part.children.forEach(::sky)
        }
    }

    private fun write(text: TextView, colour: Int) {
        if (text.currentTextColor != colour) text.setTextColor(colour)
    }

    private fun tint(image: ImageView, colour: Int) {
        // A filter that the page has put on the drawing would win.
        if (image.drawable?.colorFilter != null && image.drawable is VectorDrawable) image.drawable.mutate().clearColorFilter()
        if (image.imageTintList?.defaultColor != colour) image.imageTintList = ColorStateList.valueOf(colour)
    }

    private fun field(box: TextInputLayout) {
        if (box.getTag(Marks.id.cosmic_ink) == accent) return
        box.setTag(Marks.id.cosmic_ink, accent)
        box.setBoxStrokeColorStateList(ColorStateList(arrayOf(intArrayOf(android.R.attr.state_focused), intArrayOf()), intArrayOf(accent, muted)))
        box.defaultHintTextColor = ColorStateList.valueOf(muted)
        box.hintTextColor = ColorStateList.valueOf(accent)
    }

    /** The one that goes on is filled, and the others are a line around their word. */
    private fun button(button: MaterialButton) {
        if (button.getTag(Marks.id.cosmic_pane) != null) return
        val own = button.backgroundTintList?.defaultColor ?: Color.TRANSPARENT
        val isFilled = button.getTag(Marks.id.cosmic_ink) as? Boolean ?: (Color.alpha(own) > 0).also { button.setTag(Marks.id.cosmic_ink, it) }
        if (isFilled) {
            // Turned off it stays dark enough to be read, whatever part of the sky is behind it.
            val off = ColorUtils.setAlphaComponent(ColorUtils.blendARGB(dresser.theme.world.top.toArgb(), ink, 0.16f), 0xE6)
            if (own != accent || button.backgroundTintList?.getColorForState(intArrayOf(), own) != off) button.backgroundTintList = shades(accent, off)
        } else {
            val line = ColorUtils.setAlphaComponent(ink, 0x50)
            if (button.strokeWidth > 0 && button.strokeColor?.defaultColor != line) button.strokeColor = ColorStateList.valueOf(line)
        }
        val word = when {
            !button.isEnabled -> ColorUtils.setAlphaComponent(ink, 0x80)
            isFilled -> dresser.theme.onAccent.toArgb()
            else -> accent
        }
        write(button, word)
        if (button.icon != null && button.iconTint?.defaultColor != word) button.iconTint = ColorStateList.valueOf(word)
    }

    private fun shades(on: Int, off: Int) = ColorStateList(arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()), intArrayOf(off, on))

    /** The button to go back is a drop of glass, as on every page. */
    private fun back(button: Button) {
        if (button.getTag(Marks.id.cosmic_pane) != null) return
        button.setTag(Marks.id.cosmic_pane, true)
        button.backgroundTintList = null
        dresser.glass(button, BACK, GlassKind.CHIP)
        dresser.wear(button) { (button as? MaterialButton)?.iconTint = ColorStateList.valueOf(PageLook.cardInk(button.context)) }
    }

    private fun aside(text: TextView) {
        // In the setup the planet is further down.
        if (dresser.sky.isStep) return
        val room = (PageLook.PLANET * density).toInt()
        // On a wide screen the title is on the other side.
        val isWide = page.width > WIDE * density
        if (!isWide && text.paddingEnd < room) text.setPaddingRelative(text.paddingStart, text.paddingTop, room, text.paddingBottom)
    }

    companion object {
        /** How large a sign is at most, how round the button to go back is, how wide a page with two sides is, and how long the fade at the end of a list. In dp. */
        private const val SIGN = 48f
        private const val BACK = 23f
        private const val WIDE = 600f
        private const val FADE = 22f

        private val SCROLLS = intArrayOf(Parts.id.sud_recycler_view, Parts.id.sud_scroll_view)

        private const val WRONG = 0xFFFF8F85.toInt()

        fun dress(page: GlifLayout, dresser: Dresser) = Glif(page, dresser).dress()
    }
}
