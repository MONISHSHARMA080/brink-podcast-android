package com.brink.podcast.data

import android.app.Application
import android.telephony.TelephonyManager
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Locale
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [32])
class AndroidDeviceCountryProviderTest {

    private lateinit var originalLocale: Locale
    private lateinit var originalTimeZone: TimeZone
    private lateinit var application: Application
    private lateinit var provider: AndroidDeviceCountryProvider

    @Before
    fun setUp() {
        originalLocale = Locale.getDefault()
        originalTimeZone = TimeZone.getDefault()
        application = ApplicationProvider.getApplicationContext()
        provider = AndroidDeviceCountryProvider(application)
    }

    @After
    fun tearDown() {
        Locale.setDefault(originalLocale)
        TimeZone.setDefault(originalTimeZone)
    }

    @Test
    fun countryCode_prefersNetworkIsoOverUsLocale() {
        Locale.setDefault(Locale.US)
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        val telephony = application.getSystemService(TelephonyManager::class.java)
        shadowOf(telephony).setNetworkCountryIso("in")
        shadowOf(telephony).setSimCountryIso("gb")

        assertEquals("in", provider.countryCode())
    }

    @Test
    fun countryCode_usesSimIsoWhenNetworkIsoBlank() {
        Locale.setDefault(Locale.US)
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        val telephony = application.getSystemService(TelephonyManager::class.java)
        shadowOf(telephony).setNetworkCountryIso("")
        shadowOf(telephony).setSimCountryIso("in")

        assertEquals("in", provider.countryCode())
    }

    @Test
    fun countryCode_usesTimeZoneRegionWhenTelephonyUnavailable() {
        Locale.setDefault(Locale.US)
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"))
        val telephony = application.getSystemService(TelephonyManager::class.java)
        shadowOf(telephony).setNetworkCountryIso("")
        shadowOf(telephony).setSimCountryIso("")

        assertEquals("in", provider.countryCode())
    }

    @Test
    fun countryCode_fallsBackToLocaleWhenTimeZoneIsUtcAndTelephonyBlank() {
        Locale.setDefault(Locale.UK)
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        val telephony = application.getSystemService(TelephonyManager::class.java)
        shadowOf(telephony).setNetworkCountryIso("")
        shadowOf(telephony).setSimCountryIso("")

        assertEquals("gb", provider.countryCode())
    }
}
