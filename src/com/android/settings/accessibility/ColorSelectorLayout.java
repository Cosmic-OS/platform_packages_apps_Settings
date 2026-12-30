/*
 * Copyright (C) 2023 The Android Open Source Project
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

package com.android.settings.accessibility;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.FrameLayout;
import android.widget.ScrollView;

import androidx.annotation.ColorInt;
import androidx.annotation.Nullable;

import app.cosmic.hue.ColourGrid;

/**
 * Layout for Screen flash notification color picker. The colors are shown as they are, although the
 * screen flashes in a see-through variant of them.
 */
public class ColorSelectorLayout extends FrameLayout {
    private final ScreenFlashNotificationColor[] mColors = ScreenFlashNotificationColor.values();
    private final ColourGrid mGrid;
    // Holds the index of the checked color. The selection is empty by default
    private int mChecked = -1;

    private ColorSelectorLayout.OnCheckedChangeListener mOnCheckedChangeListener;

    public ColorSelectorLayout(Context context) {
        this(context, null);
    }

    public ColorSelectorLayout(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        final int[] shown = new int[mColors.length];
        final CharSequence[] names = new CharSequence[mColors.length];
        for (int i = 0; i < mColors.length; i++) {
            shown[i] = mColors[i].mOpaqueColorInt;
            names[i] = context.getString(mColors[i].mStringRes);
        }
        mGrid = new ColourGrid(context);
        mGrid.show(shown, names);
        mGrid.setOnPick(color -> {
            for (int i = 0; i < mColors.length; i++) {
                if (mColors[i].mOpaqueColorInt == color) {
                    setChecked(i);
                }
            }
        });
        final float density = context.getResources().getDisplayMetrics().density;
        final int side = Math.round(20 * density);
        mGrid.setPadding(side, Math.round(12 * density), side, 0);
        final ScrollView scroll = new ScrollView(context);
        scroll.addView(mGrid);
        addView(scroll);
    }

    void setOnCheckedChangeListener(ColorSelectorLayout.OnCheckedChangeListener listener) {
        mOnCheckedChangeListener = listener;
    }

    void setCheckedColor(@ColorInt int color) {
        int index = -1;
        for (int i = 0; i < mColors.length; i++) {
            if (mColors[i].mColorInt == color) {
                index = i;
            }
        }
        if (index != -1 && index == mChecked) return;

        mGrid.setChosen(index == -1 ? null : mColors[index].mOpaqueColorInt);
        setChecked(index);
    }

    int getCheckedColor(int defaultColor) {
        return mChecked == -1 ? defaultColor : mColors[mChecked].mColorInt;
    }

    private void setChecked(int index) {
        mChecked = index;
        if (mOnCheckedChangeListener != null) {
            mOnCheckedChangeListener.onCheckedChanged(this);
        }
    }

    interface OnCheckedChangeListener {
        void onCheckedChanged(ColorSelectorLayout group);
    }
}
