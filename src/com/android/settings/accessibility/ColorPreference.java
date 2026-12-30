/*
 * Copyright (C) 2013 The Android Open Source Project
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

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageView;
import android.widget.ScrollView;

import androidx.appcompat.app.AlertDialog;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;

import app.cosmic.hue.BallDrawable;
import app.cosmic.hue.ColourGrid;

/**
 * Grid preference that allows the user to pick a color from a predefined set of
 * colors. Optionally shows a preview in the preference item.
 */
public class ColorPreference extends ListDialogPreference {
    private boolean mPreviewEnabled;

    public ColorPreference(Context context, AttributeSet attrs) {
        super(context, attrs);

        setPreviewEnabled(true);
    }

    /**
     * @param enabled whether to show a preview in the preference item
     */
    public void setPreviewEnabled(boolean enabled) {
        if (mPreviewEnabled != enabled) {
            mPreviewEnabled = enabled;

            if (enabled) {
                setWidgetLayoutResource(R.layout.preference_color);
            } else {
                setWidgetLayoutResource(0);
            }
        }
    }

    @Override
    public boolean shouldDisableDependents() {
        return Color.alpha(getValue()) == 0 || super.shouldDisableDependents();
    }

    @Override
    protected CharSequence getTitleAt(int index) {
        final CharSequence title = super.getTitleAt(index);
        if (title != null) {
            return title;
        }

        // If no title was supplied, format title using RGB values.
        final int value = getValueAt(index);
        final int r = Color.red(value);
        final int g = Color.green(value);
        final int b = Color.blue(value);
        return getContext().getString(R.string.color_custom, r, g, b);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder view) {
        super.onBindViewHolder(view);

        if (mPreviewEnabled) {
            final ImageView previewImage = (ImageView) view.findViewById(R.id.color_preview);
            previewImage.setImageDrawable(new BallDrawable(getValue(),
                    getContext().getResources().getDisplayMetrics().density));

            final CharSequence summary = getSummary();
            if (!TextUtils.isEmpty(summary)) {
                previewImage.setContentDescription(summary);
            } else {
                previewImage.setContentDescription(null);
            }

            previewImage.setAlpha(isEnabled() ? 1f : 0.2f);
        }
    }

    /** The colors as small planets, with their names where there are few enough. */
    @Override
    protected void onPrepareDialogBuilder(AlertDialog.Builder builder,
            DialogInterface.OnClickListener listener) {
        final CharSequence[] titles = new CharSequence[getValueCount()];
        final int[] values = new int[titles.length];
        for (int i = 0; i < titles.length; i++) {
            values[i] = getValueAt(i);
            titles[i] = getTitleAt(i);
        }
        final ColourGrid grid = new ColourGrid(getContext());
        grid.show(values, titles);
        grid.setChosen(getValue());
        grid.setOnPick(color -> {
            if (callChangeListener(color)) {
                setValue(color);
            }
            final Dialog dialog = getDialog();
            if (dialog != null) {
                dialog.dismiss();
            }
        });
        final float density = getContext().getResources().getDisplayMetrics().density;
        final int side = Math.round(20 * density);
        grid.setPadding(side, Math.round(12 * density), side, Math.round(4 * density));
        final ScrollView scroll = new ScrollView(getContext());
        scroll.addView(grid);
        builder.setView(scroll);
        builder.setPositiveButton(null, null);
    }

    @Override
    protected void onBindListItem(View view, int index) {
        // There is no list, as the colors are in a grid of their own.
    }
}
