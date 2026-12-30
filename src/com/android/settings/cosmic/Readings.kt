/*
 * SPDX-FileCopyrightText: Cosmic-OS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.cosmic

import android.accounts.AccountManager
import android.app.KeyguardManager
import android.app.NotificationManager
import android.app.usage.StorageStatsManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.icu.text.NumberFormat
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.storage.StorageManager
import android.telephony.TelephonyManager
import android.text.format.DateFormat
import android.text.format.DateUtils
import android.text.format.Formatter
import android.view.Display
import android.view.accessibility.AccessibilityManager
import app.cosmic.pages.Reading
import com.android.settings.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/** What the pages of Settings have to say at a glance. Everything is read as it is now, so nothing here may be called on the main thread. */
object Readings {
    private fun percent(share: Float) = NumberFormat.getPercentInstance().format(share.coerceIn(0f, 1f).toDouble())

    fun battery(context: Context): Reading {
        val battery = context.getSystemService(BatteryManager::class.java)!!
        val share = battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) / 100f
        val line = if (battery.isCharging && share < 1f) {
            val left = battery.computeChargeTimeRemaining()
            if (left > 0) context.getString(R.string.cosmic_battery_full_in, DateUtils.formatDuration(left)) else context.getString(R.string.cosmic_battery_charging)
        } else if (battery.isCharging || battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATUS) == BatteryManager.BATTERY_STATUS_FULL) {
            context.getString(com.android.settingslib.R.string.battery_info_status_full)
        } else {
            context.getSystemService(PowerManager::class.java)?.batteryDischargePrediction?.takeIf { it.toMinutes() > 0 }
                ?.let { context.getString(R.string.cosmic_battery_left, DateUtils.formatDuration(it.toMillis())) }
                ?: context.getString(R.string.cosmic_battery_in_use)
        }
        return Reading(percent(share), share, line)
    }

    /** What is used and what there is, in bytes. */
    private fun room(context: Context): Pair<Long, Long> {
        val stats = context.getSystemService(StorageStatsManager::class.java)!!
        val total = stats.getTotalBytes(StorageManager.UUID_DEFAULT)
        return total - stats.getFreeBytes(StorageManager.UUID_DEFAULT) to total
    }

    fun storageShare(context: Context): Float = room(context).let { (used, total) -> if (total > 0) used / total.toFloat() else 0f }

    fun storage(context: Context): Reading {
        val (used, total) = room(context)
        return Reading(Formatter.formatShortFileSize(context, used), storageShare(context), context.getString(R.string.cosmic_storage_of, Formatter.formatShortFileSize(context, total)))
    }

    fun isLocked(context: Context): Boolean = context.getSystemService(KeyguardManager::class.java)!!.isDeviceSecure

    fun security(context: Context): Reading {
        val locked = isLocked(context)
        return Reading(
            context.getString(if (locked) R.string.cosmic_security_safe else R.string.cosmic_security_open), if (locked) 1f else 0f,
            context.getString(if (locked) R.string.cosmic_security_safe_line else R.string.cosmic_security_open_line),
        )
    }

    /** The day of the security update, or null if this build doesn't say. */
    private fun patch(): Date? = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(Build.VERSION.SECURITY_PATCH) }.getOrNull()

    /** Whether the last security update is no older than three months. */
    fun isCurrent(): Boolean = patch()?.let { System.currentTimeMillis() - it.time < TimeUnit.DAYS.toMillis(92) } ?: false

    fun patchDay(context: Context): String = patch()?.let { DateFormat.getMediumDateFormat(context).format(it) } ?: Build.VERSION.SECURITY_PATCH

    fun system(context: Context): Reading = Reading(
        context.getString(if (isCurrent()) R.string.cosmic_system_current else R.string.cosmic_system_old), if (isCurrent()) 1f else 0.5f,
        context.getString(R.string.cosmic_system_line, patchDay(context)),
    )

    fun network(context: Context): Reading {
        val network = context.getSystemService(ConnectivityManager::class.java)!!
        val now = network.getNetworkCapabilities(network.activeNetwork) ?: return Reading(context.getString(R.string.cosmic_network_none), 0f, context.getString(R.string.cosmic_network_none_line))
        if (now.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            val wifi = context.getSystemService(WifiManager::class.java)!!
            val info = now.transportInfo as? WifiInfo ?: wifi.connectionInfo
            val name = wifi.connectionInfo?.ssid?.removeSurrounding("\"")?.takeIf { it.isNotBlank() && it != WifiManager.UNKNOWN_SSID }
            val speed = info?.linkSpeed?.takeIf { it > 0 }
            val share = info?.rssi?.let { wifi.calculateSignalLevel(it) / wifi.maxSignalLevel.toFloat() } ?: 1f
            return Reading(
                name ?: context.getString(R.string.cosmic_network_wifi), share,
                if (speed != null) context.getString(R.string.cosmic_network_speed, speed) else context.getString(R.string.cosmic_network_wifi_line),
            )
        }
        if (now.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
            val phone = context.getSystemService(TelephonyManager::class.java)
            return Reading(
                phone?.networkOperatorName?.takeIf(String::isNotBlank) ?: context.getString(R.string.cosmic_network_mobile),
                (phone?.signalStrength?.level ?: 4) / 4f, context.getString(R.string.cosmic_network_mobile_line),
            )
        }
        return Reading(context.getString(R.string.cosmic_network_other), 1f, context.getString(R.string.cosmic_network_other_line))
    }

    fun devices(context: Context): Reading {
        val bluetooth = context.getSystemService(BluetoothManager::class.java)?.adapter
        if (bluetooth == null || !bluetooth.isEnabled) return Reading(context.getString(R.string.cosmic_off), 0f, context.getString(R.string.cosmic_devices_off))
        val here = bluetooth.bondedDevices.filter { it.isConnected }
        val first = here.firstOrNull()
            ?: return Reading(context.getString(R.string.cosmic_devices_none), null, context.resources.getQuantityString(R.plurals.cosmic_devices_known, bluetooth.bondedDevices.size, bluetooth.bondedDevices.size))
        val charge = first.batteryLevel
        if (here.size > 1) return Reading(NumberFormat.getInstance().format(here.size), null, context.getString(R.string.cosmic_devices_connected))
        return if (charge >= 0) Reading(first.alias ?: first.address, charge / 100f, context.getString(R.string.cosmic_devices_charge, percent(charge / 100f)))
        else Reading(first.alias ?: first.address, 1f, context.getString(R.string.cosmic_devices_connected))
    }

    fun display(context: Context): Reading {
        val share = context.getSystemService(DisplayManager::class.java)!!.getBrightness(Display.DEFAULT_DISPLAY, DisplayManager.BRIGHTNESS_UNIT_PERCENTAGE) / 100f
        val follows = android.provider.Settings.System.getInt(context.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == 1
        return Reading(percent(share), share, context.getString(if (follows) R.string.cosmic_display_follows else R.string.cosmic_display_fixed))
    }

    fun sound(context: Context): Reading {
        val audio = context.getSystemService(AudioManager::class.java)!!
        val share = audio.getStreamVolume(AudioManager.STREAM_RING) / audio.getStreamMaxVolume(AudioManager.STREAM_RING).coerceAtLeast(1).toFloat()
        val line = when (audio.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> R.string.cosmic_sound_silent
            AudioManager.RINGER_MODE_VIBRATE -> R.string.cosmic_sound_vibrate
            else -> R.string.cosmic_sound_ring
        }
        return Reading(percent(share), share, context.getString(line))
    }

    fun apps(context: Context): Reading {
        val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val count = context.packageManager.queryIntentActivities(launch, PackageManager.MATCH_DISABLED_COMPONENTS).distinctBy { it.activityInfo.packageName }.size
        return Reading(NumberFormat.getInstance().format(count), null, context.getString(R.string.cosmic_apps_line))
    }

    fun notifications(context: Context): Reading = Reading("", null, context.getString(R.string.cosmic_notifications_line))

    fun modes(context: Context): Reading {
        val quiet = context.getSystemService(NotificationManager::class.java)!!.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        return Reading(context.getString(if (quiet) R.string.cosmic_on else R.string.cosmic_off), if (quiet) 1f else 0f, context.getString(if (quiet) R.string.cosmic_modes_on else R.string.cosmic_modes_off))
    }

    fun location(context: Context): Reading {
        val on = context.getSystemService(LocationManager::class.java)!!.isLocationEnabled
        return Reading(context.getString(if (on) R.string.cosmic_on else R.string.cosmic_off), if (on) 1f else 0f, context.getString(if (on) R.string.cosmic_location_on else R.string.cosmic_location_off))
    }

    fun accounts(context: Context): Reading =
        Reading(NumberFormat.getInstance().format(AccountManager.get(context).accounts.size), null, context.getString(R.string.cosmic_accounts_line))

    fun emergency(context: Context): Reading = Reading("", null, context.getString(R.string.cosmic_emergency_line))

    fun privacy(context: Context): Reading = Reading("", null, context.getString(R.string.cosmic_privacy_line))

    fun accessibility(context: Context): Reading {
        val on = context.getSystemService(AccessibilityManager::class.java)!!.getEnabledAccessibilityServiceList(-1).size
        return if (on == 0) Reading("", null, context.getString(R.string.cosmic_access_line))
        else Reading(NumberFormat.getInstance().format(on), null, context.resources.getQuantityString(R.plurals.cosmic_access_on, on))
    }
}
