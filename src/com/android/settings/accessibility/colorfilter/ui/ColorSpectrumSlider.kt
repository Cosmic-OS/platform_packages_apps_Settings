/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.accessibility.colorfilter.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.util.AttributeSet
import android.view.View
import app.cosmic.hue.HueTrack
import app.cosmic.hue.Hues
import com.android.settings.R
import com.google.android.material.slider.Slider
import com.google.android.material.slider.TickVisibilityMode

/** A [Slider] whose track is full of the colors it goes through, with a moon in the picked one. */
class ColorSpectrumSlider
@JvmOverloads
constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = com.google.android.material.R.attr.sliderStyle,
) : Slider(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density
    private val track = HueTrack(density)

    var spectrumColors: IntArray = getDefaultHueColors(context)
        set(value) {
            field = value
            invalidate()
        }

    init {
        val clear = ColorStateList.valueOf(Color.TRANSPARENT)
        trackActiveTintList = clear
        trackInactiveTintList = clear
        thumbTintList = clear
        thumbStrokeColor = clear
        haloTintList = clear
        tickTintList = clear
        tickActiveTintList = clear
        tickInactiveTintList = clear
        tickVisibilityMode = TickVisibilityMode.TICK_VISIBILITY_HIDDEN
    }

    override fun onDraw(canvas: Canvas) {
        val range = valueTo - valueFrom
        val along = if (range > 0) (value - valueFrom) / range else 0f
        // Slider goes the other way in RTL, and so do the colors.
        val isRtl = layoutDirection == View.LAYOUT_DIRECTION_RTL
        val high = HIGH * density
        // The moon has to be where the touch of the slider is, so its middle goes from end to end.
        val side = trackSidePadding - high / 2
        track.draw(
            canvas,
            side,
            width - side,
            height / 2f,
            high,
            if (isRtl) spectrumColors.reversedArray() else spectrumColors,
            if (isRtl) 1 - along else along,
            colorAt(along),
        )
        super.onDraw(canvas)
    }

    private fun colorAt(along: Float): Int {
        val at = along.coerceIn(0f, 1f) * (spectrumColors.size - 1)
        val before = at.toInt()
        val after = minOf(before + 1, spectrumColors.size - 1)
        return Hues.mix(spectrumColors[before], spectrumColors[after], at - before)
    }

    companion object {
        private const val HIGH = 30
        private const val DEFAULT_HUE_STEPS = 12

        private fun getDefaultHueColors(context: Context): IntArray {
            // Ensure the controller maps slider values to color_filter_mode_keys correctly,
            // as the keys in R.array.color_filter_mode_keys might be in a different order.
            val keysCount = context.resources.getStringArray(R.array.color_filter_mode_keys).size
            val count = if (keysCount > 0) keysCount else DEFAULT_HUE_STEPS
            val step = 360f / count
            return IntArray(count + 1) { Hues.of(it * step % 360f, 0.72f, 1f) }
        }
    }
}
