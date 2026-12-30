/*
 * SPDX-FileCopyrightText: Cosmic-OS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.cosmic

import android.app.settings.SettingsEnums
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.AttributeSet
import android.util.Log
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import app.cosmic.core.Globe
import app.cosmic.pages.CosmicPages
import app.cosmic.pages.Dial
import app.cosmic.pages.Dresser
import app.cosmic.pages.GalaxyPlanets
import app.cosmic.pages.GlobeView
import app.cosmic.pages.PageLook
import com.android.settings.R
import com.android.settings.core.SubSettingLauncher
import com.android.settings.deviceinfo.StorageDashboardFragment
import com.android.settings.fuelgauge.batteryusage.PowerUsageSummary
import com.android.settings.system.SystemDashboardFragment
import com.google.android.material.card.MaterialCardView

/** What stands above the settings on the home page: its title, how the phone is doing at a glance, and the way to Galaxy. */
class HomeHeader @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val density = resources.displayMetrics.density
    private val title = TextView(context)
    private val dials = LinearLayout(context)
    private val galaxy = FrameLayout(context)
    private val name = TextView(context)
    private val line = TextView(context)
    private val battery = dial(R.drawable.ic_settings_battery_expressive, R.string.power_usage_summary_title) { open(PowerUsageSummary::class.java, R.string.power_usage_summary_title) }
    private val storage = dial(R.drawable.ic_storage_expressive, R.string.storage_settings) { open(StorageDashboardFragment::class.java, R.string.storage_settings) }
    private val security = dial(R.drawable.ic_settings_security_expressive, R.string.security_settings_title) { start(Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS)) }
    private val system = dial(R.drawable.ic_settings_system_dashboard_expressive, R.string.header_category_system) { open(SystemDashboardFragment::class.java, R.string.header_category_system) }

    init {
        orientation = VERTICAL
        clipChildren = false
        clipToPadding = false
        val side = dp(16)
        setPadding(side, dp(20), side, dp(4))
        title.setText(R.string.settings_label)
        title.isAccessibilityHeading = true
        title.maxLines = 1
        addView(title, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { setMargins(dp(6), dp(14), dp(6), dp(34)) })
        listOf(battery, storage, security, system).forEachIndexed { i, dial ->
            dials.addView(dial, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = if (i == 0) 0 else dp(9) })
        }
        dials.clipChildren = false
        addView(dials, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        galaxy()
        addView(galaxy, LayoutParams(LayoutParams.MATCH_PARENT, dp(138)).apply { topMargin = dp(12) })
    }

    private fun galaxy() {
        // Where each planet is from the right and the top, and how wide.
        fun planet(globe: Globe, right: Int, top: Int, size: Int) {
            val view = GlobeView(context)
            view.globe = globe
            view.radius = size / 2f * if (globe.ring != null) 0.62f else 0.92f
            // Its glow needs room.
            val room = size
            galaxy.addView(view, FrameLayout.LayoutParams(dp(size + 2 * room), dp(size + 2 * room), Gravity.TOP or Gravity.END).apply {
                topMargin = dp(top - room)
                marginEnd = dp(right - room)
            })
        }
        galaxy.clipToOutline = true
        planet(GalaxyPlanets.ORBIT, 26, 22, 84)
        planet(GalaxyPlanets.ATMOSPHERE, 128, 20, 34)
        planet(GalaxyPlanets.HORIZON, 8, 94, 26)
        val words = LinearLayout(context).apply { orientation = VERTICAL }
        name.setText(R.string.cosmic_galaxy)
        line.setText(R.string.cosmic_galaxy_line)
        line.textSize = 14.5f
        words.addView(name)
        words.addView(line)
        galaxy.addView(words, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.START).apply { setMargins(dp(20), 0, dp(20), dp(17)) })
        galaxy.isFocusable = true
        galaxy.setOnClickListener { start(Intent("com.cosmic.galaxy.GALAXY_SETTINGS").setPackage("com.cosmic.galaxy")) }
        if (context.packageManager.resolveActivity(Intent("com.cosmic.galaxy.GALAXY_SETTINGS").setPackage("com.cosmic.galaxy"), 0) == null) galaxy.visibility = GONE
    }

    /** Wears the theme, and so does the search bar of the page. */
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        val dresser = context.dresser() ?: return
        dresser.wear(this) { follow(dresser) }
        listOf(battery, storage, security, system).forEach { dresser.glass(it, 22f) }
        dresser.glass(galaxy)
        val search = rootView.findViewById<View>(R.id.search_action_bar) ?: return
        (search.parent as? MaterialCardView)?.apply {
            setCardBackgroundColor(android.graphics.Color.TRANSPARENT)
            strokeWidth = 0
            cardElevation = 0f
        }
        search.minimumHeight = dp(56)
        dresser.glass(search, 28f)
    }

    private fun follow(dresser: Dresser) {
        val theme = dresser.theme
        val card = PageLook.cardInk(context)
        title.typeface = PageLook.typeface(context, theme)
        title.textSize = PageLook.fit(theme, 44f)
        title.setTextColor(theme.ink.toArgb())
        name.typeface = PageLook.typeface(context, theme)
        name.textSize = PageLook.fit(theme, 27f)
        name.setTextColor(card)
        line.typeface = PageLook.body(context)
        line.setTextColor(card and 0xFFFFFF or (0xBD shl 24))
        listOf(battery, storage, security, system).forEach { it.follow(theme) }
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) read()
    }

    private fun read() {
        val context = context
        CosmicPages.read {
            val charge = runCatching { Readings.battery(context) }.getOrNull()
            val used = runCatching { Readings.storageShare(context) }.getOrNull()
            val locked = Readings.isLocked(context)
            val current = Readings.isCurrent()
            post {
                charge?.let { battery.say(it.share ?: 0f, it.value.toString()) }
                used?.let { storage.say(it, android.icu.text.NumberFormat.getPercentInstance().format(it.toDouble())) }
                security.say(if (locked) 1f else 0f, context.getString(if (locked) R.string.cosmic_security_safe else R.string.cosmic_security_open))
                system.say(if (current) 1f else 0.5f, context.getString(if (current) R.string.cosmic_system_current else R.string.cosmic_system_old))
            }
        }
    }

    private fun dial(icon: Int, name: Int, open: () -> Unit) = Dial(context, context.getDrawable(icon)?.mutate(), context.getString(name)).apply { setOnClickListener { open() } }

    private fun open(page: Class<*>, title: Int) =
        SubSettingLauncher(context).setDestination(page.name).setArguments(Bundle()).setTitleRes(title).setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE).launch()

    private fun start(intent: Intent) {
        runCatching { context.startActivity(intent) }.onFailure { Log.w("CosmicHomeHeader", "There is nothing to open", it) }
    }

    private fun dp(size: Int) = (size * density).toInt()
}
