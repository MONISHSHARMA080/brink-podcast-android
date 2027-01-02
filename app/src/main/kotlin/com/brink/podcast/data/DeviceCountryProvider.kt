package com.brink.podcast.data

import android.app.Application
import android.icu.util.TimeZone as IcuTimeZone
import android.telephony.TelephonyManager
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.resolveCountryCodeFromSignals
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.util.Locale
import java.util.TimeZone

interface DeviceCountryProvider {
    fun countryCode(): String
}

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class AndroidDeviceCountryProvider(
    private val application: Application,
) : DeviceCountryProvider {
    override fun countryCode(): String {
        val telephony = runCatching {
            application.getSystemService(TelephonyManager::class.java)
        }.getOrNull()
        val networkIso = runCatching { telephony?.networkCountryIso }.getOrNull()
        val simIso = runCatching { telephony?.simCountryIso }.getOrNull()
        val timeZoneRegion = runCatching {
            IcuTimeZone.getRegion(TimeZone.getDefault().id)
        }.getOrNull()
        return resolveCountryCodeFromSignals(
            networkCountryIso = networkIso,
            simCountryIso = simIso,
            timeZoneRegion = timeZoneRegion,
            localeCountry = Locale.getDefault().country,
        )
    }
}
