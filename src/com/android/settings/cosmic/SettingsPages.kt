/*
 * SPDX-FileCopyrightText: Cosmic-OS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.cosmic

import android.app.Activity
import android.content.Context
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.view.descendants
import androidx.fragment.app.Fragment
import app.cosmic.glass.Backdrop
import app.cosmic.glass.GlassKind
import app.cosmic.glass.LocalBackdrop
import app.cosmic.glass.glass
import app.cosmic.pages.CosmicPages
import app.cosmic.pages.Dresser
import app.cosmic.pages.Page
import app.cosmic.pages.PageBook
import app.cosmic.pages.PageHero
import app.cosmic.pages.PageLook
import app.cosmic.pages.Reading
import app.cosmic.world.PhoneTheme
import com.android.settings.DisplaySettings
import com.android.settings.SettingsApplication
import com.android.settings.accessibility.AccessibilitySettings
import com.android.settings.accounts.AccountDashboardFragment
import com.android.settings.applications.AppDashboardFragment
import com.android.settings.connecteddevice.ConnectedDeviceDashboardFragment
import com.android.settings.deviceinfo.StorageDashboardFragment
import com.android.settings.emergency.EmergencyDashboardFragment
import com.android.settings.fuelgauge.batteryusage.PowerUsageSummary
import com.android.settings.location.LocationSettings
import com.android.settings.network.NetworkDashboardFragment
import com.android.settings.notification.ConfigureNotificationSettings
import com.android.settings.notification.SoundSettings
import com.android.settings.notification.modes.ZenModesListFragment
import com.android.settings.privacy.PrivacyDashboardFragment
import com.android.settings.security.SecuritySettings
import com.android.settings.system.SystemDashboardFragment
import com.android.settingslib.spa.framework.theme.SpaLook
import com.google.android.setupcompat.util.WizardManagerHelper
import com.google.android.setupdesign.GlifLayout

/** Puts the pages of Settings under the theme of the phone, and gives the main ones a planet. */
object SettingsPages : PageBook {
    private val planets: Map<Class<out Fragment>, Page> = mapOf(
        NetworkDashboardFragment::class.java to page(0xFF6FC3FF, 0, Readings::network),
        ConnectedDeviceDashboardFragment::class.java to page(0xFF7FD6C2, 1, Readings::devices),
        DisplaySettings::class.java to page(0xFFFFC27A, 2, Readings::display),
        SoundSettings::class.java to page(0xFFF58FB8, 4, Readings::sound),
        AppDashboardFragment::class.java to page(0xFF8FB4FF, 6, Readings::apps),
        ConfigureNotificationSettings::class.java to page(0xFFFF8F9F, 7, Readings::notifications),
        ZenModesListFragment::class.java to page(0xFFB9A4FF, 8, Readings::modes),
        PowerUsageSummary::class.java to Page(PageHero.eclipse(Color(0xFF8FE08A)), Readings::battery),
        StorageDashboardFragment::class.java to page(0xFFFFD266, 10, Readings::storage),
        SystemDashboardFragment::class.java to page(0xFFC4CAD8, 11, Readings::system),
        SecuritySettings::class.java to page(0xFF6FD3E8, 12, Readings::security),
        PrivacyDashboardFragment::class.java to page(0xFF6FD3E8, 19, Readings::privacy),
        LocationSettings::class.java to page(0xFF7FD6C2, 13, Readings::location),
        AccountDashboardFragment::class.java to page(0xFF8FB4FF, 14, Readings::accounts),
        EmergencyDashboardFragment::class.java to page(0xFFFF8F85, 15, Readings::emergency),
        AccessibilitySettings::class.java to page(0xFFA9C2FF, 17, Readings::accessibility),
    )

    private fun page(colour: Long, index: Int, read: (Context) -> Reading) = Page(PageHero.planet(Color(colour), index), read)

    @JvmStatic fun install(app: SettingsApplication) = CosmicPages.install(app, this)

    override fun pageOf(activity: Activity, fragment: Fragment): Page? = planets[fragment.javaClass]

    /** While the phone is being set up, pages look like those of the setup wizard. */
    override fun isPlain(activity: Activity): Boolean = WizardManagerHelper.isAnySetupWizard(activity.intent)

    /** Pages with steps, such as choosing a PIN, have a layout of their own. */
    override fun dress(activity: Activity, fragment: Fragment?, view: View, dresser: Dresser): Boolean {
        val page = view as? GlifLayout ?: (view as? ViewGroup)?.descendants?.firstOrNull { it is GlifLayout } as? GlifLayout ?: return false
        Glif.dress(page, dresser)
        return true
    }
}

/** How pages written in Compose wear the theme. */
private class PageOfGlass(private val theme: PhoneTheme, private val tint: Color, private val backdrop: Backdrop, override val titleFont: FontFamily) : SpaLook {
    override val ink = theme.ink
    override val muted = theme.muted

    @Composable
    override fun Surround(content: @Composable () -> Unit) = CompositionLocalProvider(LocalBackdrop provides backdrop, content = content)

    @Composable
    override fun card(above: Boolean, below: Boolean): Modifier =
        Modifier.glass(PageLook.CORNER, tint, thickness = theme.glass, plain = tint, above = if (above) BEYOND else 0.dp, below = if (below) BEYOND else 0.dp)

    @Composable
    override fun button(): Modifier = Modifier.glass(24.dp, tint, GlassKind.CHIP, theme.glass, plain = tint)

    private companion object {
        /** Far enough for the corners of a pane to be out of sight. */
        val BEYOND = 60.dp
    }
}

/** The look of the page this is part of, or null if that has a look of its own. */
@Composable
fun spaLook(): SpaLook? {
    val context = LocalContext.current
    val dresser = context.dresser() ?: return null
    val theme = dresser.theme
    return PageOfGlass(theme, PageLook.tint(context, theme), dresser.sky.backdrop, theme.face.family)
}
