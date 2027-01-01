/*
 * SPDX-FileCopyrightText: Cosmic-OS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.cosmic

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.icu.text.NumberFormat
import android.os.BatteryManager
import android.os.Build
import android.os.SystemClock
import android.os.SystemProperties
import android.provider.Settings
import android.text.format.DateUtils
import android.util.AttributeSet
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import app.cosmic.pages.AstronautView
import app.cosmic.pages.CosmicPages
import app.cosmic.pages.Dresser
import app.cosmic.pages.PageLook
import app.cosmic.pages.SkyView
import com.android.settings.R

/** What stands above About phone: the astronaut with the comet, the name of the system and of the phone, and four facts. */
class AboutHeader @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    /** A fact and what it is about, on a card. */
    private class Fact(context: Context, name: Int) : LinearLayout(context) {
        val value = TextView(context)
        val name = TextView(context)

        init {
            orientation = VERTICAL
            val density = resources.displayMetrics.density
            val side = (16 * density).toInt()
            setPadding(side, (13 * density).toInt(), side, (13 * density).toInt())
            value.maxLines = 1
            value.setAutoSizeTextTypeUniformWithConfiguration(10, 20, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
            this.name.setText(name)
            this.name.textSize = 13.5f
            this.name.maxLines = 1
            addView(value, LayoutParams(LayoutParams.MATCH_PARENT, (28 * density).toInt()))
            addView(this.name)
            isScreenReaderFocusable = true
        }
    }

    private val density = resources.displayMetrics.density
    private val astronaut = AstronautView(context)
    private val system = TextView(context)
    private val version = TextView(context)
    private val phone = TextView(context)
    private val launched = Fact(context, R.string.cosmic_about_launch)
    private val android = Fact(context, R.string.cosmic_about_android)
    private val patch = Fact(context, R.string.cosmic_about_patch)
    private val battery = Fact(context, R.string.cosmic_about_battery)

    private val tick = object : Runnable {
        override fun run() {
            launched.value.text = DateUtils.formatElapsedTime(SystemClock.elapsedRealtime() / 1000)
            postDelayed(this, 1000 - SystemClock.elapsedRealtime() % 1000)
        }
    }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        clipChildren = false
        CosmicPages.keepInk(this)
        astronaut.contentDescription = context.getString(R.string.cosmic_about_astronaut)
        addView(astronaut, LayoutParams(LayoutParams.MATCH_PARENT, dp(350)))
        system.text = "Cosmic-OS"
        system.isAccessibilityHeading = true
        for (line in listOf(system, version, phone)) {
            line.gravity = Gravity.CENTER
            addView(line, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
        // <number>-<name>-<device>-<type>-<date>
        val parts = SystemProperties.get("ro.lineage.display.version").split("-")
        version.text = if (parts.size > 1) "${parts[1]} ${parts[0]}" else parts[0]
        version.textSize = 19f
        phone.textSize = 15f
        for (pair in listOf(listOf(launched, android), listOf(patch, battery))) {
            val row = LinearLayout(context)
            pair.forEachIndexed { i, fact -> row.addView(fact, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = if (i == 0) 0 else dp(10) }) }
            addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = if (pair[0] === launched) dp(22) else dp(10) })
        }
        android.value.text = Build.VERSION.RELEASE_OR_CODENAME
        patch.value.text = Readings.patchDay(context)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        phone.text = Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME) ?: Build.MODEL
        battery.value.text = health()
        post(tick)
        val dresser = context.dresser() ?: return
        dresser.sky.hero = SkyView.RISING
        if (tag != null) return
        tag = dresser
        dresser.wear(this) { follow(dresser) }
        listOf(launched, android, patch, battery).forEach { dresser.glass(it, 22f) }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        removeCallbacks(tick)
    }

    /** They are glad about something. */
    fun cheer() = astronaut.cheer()

    private fun follow(dresser: Dresser) {
        val theme = dresser.theme
        val card = PageLook.cardInk(context)
        astronaut.accent = theme.accent
        astronaut.still = theme.motion.pace == 0f
        system.typeface = PageLook.typeface(context, theme)
        system.textSize = PageLook.fit(theme, 40f)
        system.setTextColor(theme.ink.toArgb())
        version.typeface = PageLook.body(context)
        version.setTextColor(theme.accent.toArgb())
        phone.typeface = PageLook.body(context)
        phone.setTextColor(theme.muted.toArgb())
        for (fact in listOf(launched, android, patch, battery)) {
            fact.value.typeface = PageLook.body(context)
            fact.value.setTextColor(card)
            fact.name.setTextColor(card and 0xFFFFFF or (0xB3 shl 24))
        }
    }

    private fun health(): String {
        val manager = context.getSystemService(BatteryManager::class.java)
        val share = runCatching { manager!!.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATE_OF_HEALTH) }.getOrDefault(0)
        if (share in 1..100) return NumberFormat.getPercentInstance().format(share / 100.0)
        val state = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)
        return context.getString(
            when (state) {
                BatteryManager.BATTERY_HEALTH_GOOD -> R.string.cosmic_about_battery_good
                BatteryManager.BATTERY_HEALTH_COLD -> R.string.cosmic_about_battery_cold
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> R.string.cosmic_about_battery_hot
                BatteryManager.BATTERY_HEALTH_DEAD, BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE, BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE ->
                    R.string.cosmic_about_battery_bad
                else -> R.string.cosmic_about_battery_unknown
            },
        )
    }

    private fun dp(size: Int) = (size * density).toInt()
}
