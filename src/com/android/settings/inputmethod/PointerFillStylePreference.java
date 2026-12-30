/*
 * Copyright 2024 The Android Open Source Project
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
package com.android.settings.inputmethod;

import static android.view.PointerIcon.POINTER_ICON_VECTOR_STYLE_FILL_BLACK;
import static android.view.PointerIcon.POINTER_ICON_VECTOR_STYLE_FILL_BLUE;
import static android.view.PointerIcon.POINTER_ICON_VECTOR_STYLE_FILL_GREEN;
import static android.view.PointerIcon.POINTER_ICON_VECTOR_STYLE_FILL_PINK;
import static android.view.PointerIcon.POINTER_ICON_VECTOR_STYLE_FILL_PURPLE;
import static android.view.PointerIcon.POINTER_ICON_VECTOR_STYLE_FILL_RED;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.provider.Settings;
import android.util.AttributeSet;
import android.view.PointerIcon;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;

import app.cosmic.hue.ColourGrid;


public class PointerFillStylePreference extends Preference {
    private static final int[] STYLES = {
            POINTER_ICON_VECTOR_STYLE_FILL_BLACK,
            POINTER_ICON_VECTOR_STYLE_FILL_GREEN,
            POINTER_ICON_VECTOR_STYLE_FILL_RED,
            POINTER_ICON_VECTOR_STYLE_FILL_PINK,
            POINTER_ICON_VECTOR_STYLE_FILL_BLUE,
            POINTER_ICON_VECTOR_STYLE_FILL_PURPLE,
    };
    private static final int[] NAMES = {
            R.string.pointer_fill_style_black_button,
            R.string.pointer_fill_style_green_button,
            R.string.pointer_fill_style_red_button,
            R.string.pointer_fill_style_pink_button,
            R.string.pointer_fill_style_blue_button,
            R.string.pointer_fill_style_purple_button,
    };

    public PointerFillStylePreference(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setLayoutResource(R.layout.pointer_icon_fill_style_layout);
        setSelectable(false);
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);

        final ColourGrid grid = (ColourGrid) holder.findViewById(R.id.button_holder);
        if (grid == null) {
            return;
        }
        // Intercept hover events so container does not highlight when hovering colors.
        grid.setOnHoverListener((v, e) -> true);

        final int currentStyle = getPreferenceDataStore().getInt(Settings.System.POINTER_FILL_STYLE,
                POINTER_ICON_VECTOR_STYLE_FILL_BLACK);
        final int[] colors = new int[STYLES.length];
        final CharSequence[] names = new CharSequence[STYLES.length];
        Integer current = null;
        for (int i = 0; i < STYLES.length; i++) {
            colors[i] = getColorOfStyle(STYLES[i]);
            names[i] = getContext().getString(NAMES[i]);
            if (STYLES[i] == currentStyle) {
                current = colors[i];
            }
        }
        grid.show(colors, names);
        grid.setChosen(current);
        grid.setOnPick(color -> {
            for (int i = 0; i < colors.length; i++) {
                if (colors[i] == color) {
                    getPreferenceDataStore().putInt(Settings.System.POINTER_FILL_STYLE, STYLES[i]);
                }
            }
        });
    }

    private int getColorOfStyle(int style) {
        final int[] attrs = {com.android.internal.R.attr.pointerIconVectorFill};
        try (TypedArray ta = getContext().obtainStyledAttributes(
                PointerIcon.vectorFillStyleToResource(style), attrs)) {
            // Index 0, as there is only one attribute returned here.
            return ta.getColor(/* index= */ 0, Color.BLACK);
        }
    }
}
