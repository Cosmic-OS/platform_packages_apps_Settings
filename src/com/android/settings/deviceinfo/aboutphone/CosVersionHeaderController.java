/*
 * SPDX-FileCopyrightText: Cosmic-OS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.aboutphone;

import android.content.Context;

import com.android.settings.core.BasePreferenceController;

/** The astronaut and the version of Cosmic-OS at the top of About phone. */
public class CosVersionHeaderController extends BasePreferenceController {

    public CosVersionHeaderController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE_UNSEARCHABLE;
    }
}
