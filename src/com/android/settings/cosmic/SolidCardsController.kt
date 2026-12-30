/*
 * SPDX-FileCopyrightText: Cosmic-OS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.cosmic

import android.content.Context
import app.cosmic.world.PhoneTheme
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/** Whether cards are plain rather than glass, in the whole phone. */
class SolidCardsController(context: Context, key: String) : TogglePreferenceController(context, key) {
    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun isChecked(): Boolean = PhoneTheme.read(mContext.contentResolver).solid

    override fun setChecked(isChecked: Boolean): Boolean {
        PhoneTheme.askLook(mContext.contentResolver, solid = isChecked)
        return true
    }

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_accessibility
}
