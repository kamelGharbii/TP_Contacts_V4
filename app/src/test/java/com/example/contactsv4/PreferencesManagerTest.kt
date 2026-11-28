package com.example.contactsv4

import android.content.Context
import android.graphics.Color
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import com.example.contactsv4.prefs.PreferencesManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PreferencesManagerTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit()
    }

    @Test
    fun defaultPreferencesMatchSpecification() {
        val manager = PreferencesManager(context)
        val prefs = manager.getDisplayPrefs()
        assertEquals(16f, prefs.textSizeSp, 0.01f)
        assertEquals(Color.parseColor("#111827"), prefs.textColorInt)
        assertFalse(prefs.callFromListEnabled)
    }

    @Test
    fun updatedPreferencesAreConvertedProperly() {
        PreferenceManager.getDefaultSharedPreferences(context).edit()
            .putString(PreferencesManager.KEY_TAILLE_POLICE, "20")
            .putString(PreferencesManager.KEY_COULEUR_PREFEREE, "#1D4ED8")
            .putBoolean(PreferencesManager.KEY_APPEL_DEPUIS_LISTE, true)
            .commit()

        val manager = PreferencesManager(context)
        val prefs = manager.getDisplayPrefs()
        assertEquals(20f, prefs.textSizeSp, 0.01f)
        assertEquals(Color.parseColor("#1D4ED8"), prefs.textColorInt)
        assertTrue(prefs.callFromListEnabled)
    }
}
