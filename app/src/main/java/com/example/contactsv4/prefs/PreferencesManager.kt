package com.example.contactsv4.prefs

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import androidx.preference.PreferenceManager

data class ContactDisplayPrefs(
    val textSizeSp: Float,
    val textColorInt: Int,
    val callFromListEnabled: Boolean
)

/**
 * Centralise la lecture et la conversion des préférences utilisateur
 * stockées dans [android.content.SharedPreferences].
 */
class PreferencesManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = PreferenceManager.getDefaultSharedPreferences(appContext)

    fun getTextSizeSp(): Float {
        val raw = prefs.getString(KEY_TAILLE_POLICE, DEFAULT_TAILLE_POLICE) ?: DEFAULT_TAILLE_POLICE
        return raw.toFloatOrNull() ?: DEFAULT_TAILLE_POLICE.toFloat()
    }

    fun getTextColorHex(): String {
        return prefs.getString(KEY_COULEUR_PREFEREE, DEFAULT_COULEUR) ?: DEFAULT_COULEUR
    }

    fun getTextColorInt(): Int {
        val hex = getTextColorHex()
        val isNight = (appContext.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        // Garantir une lisibilité optimale même en thème sombre
        if (isNight) {
            return when (hex.uppercase()) {
                "#111827", "#000000" -> Color.parseColor("#F1F5F9")
                "#1D4ED8" -> Color.parseColor("#60A5FA")
                "#15803D" -> Color.parseColor("#4ADE80")
                "#B91C1C" -> Color.parseColor("#F87171")
                "#6D28D9" -> Color.parseColor("#A78BFA")
                else -> Color.parseColor("#F1F5F9")
            }
        }

        return try {
            Color.parseColor(hex)
        } catch (_: IllegalArgumentException) {
            Color.parseColor(DEFAULT_COULEUR)
        }
    }

    fun isCallFromListEnabled(): Boolean {
        return prefs.getBoolean(KEY_APPEL_DEPUIS_LISTE, false)
    }

    fun getDisplayPrefs(): ContactDisplayPrefs {
        return ContactDisplayPrefs(
            textSizeSp = getTextSizeSp(),
            textColorInt = getTextColorInt(),
            callFromListEnabled = isCallFromListEnabled()
        )
    }

    companion object {
        const val KEY_TAILLE_POLICE = "taille_police"
        const val KEY_COULEUR_PREFEREE = "couleur_preferee"
        const val KEY_APPEL_DEPUIS_LISTE = "appel_depuis_liste"

        const val DEFAULT_TAILLE_POLICE = "16"
        const val DEFAULT_COULEUR = "#111827"
    }
}
