/*
 * SPDX-FileCopyrightText: Cosmic-OS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.aboutphone;

import android.content.Context;
import android.os.SystemProperties;
import android.widget.TextView;

import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settingslib.widget.LayoutPreference;

/** Shows the Cosmic-OS logo and version at the top of About phone. */
public class CosVersionHeaderController extends BasePreferenceController {

    // <number>-<codename>-<device>-<type>-<date>
    private static final String KEY_COS_VERSION_PROP = "ro.lineage.display.version";

    public CosVersionHeaderController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE_UNSEARCHABLE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        final LayoutPreference header = screen.findPreference(getPreferenceKey());
        if (header == null) {
            return;
        }

        final TextView name = header.findViewById(R.id.cos_version_name);
        final TextView build = header.findViewById(R.id.cos_version_build);
        final String version = SystemProperties.get(KEY_COS_VERSION_PROP);
        final String[] parts = version.split("-", 3);
        if (parts.length < 3) {
            name.setText(version);
            return;
        }
        name.setText(parts[1] + " " + parts[0]);
        build.setText(parts[2].replace("-", " · "));
    }
}
