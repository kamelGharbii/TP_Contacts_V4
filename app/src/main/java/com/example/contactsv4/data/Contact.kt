package com.example.contactsv4.data

/**
 * Modèle métier représentant un contact persistant en base SQLite.
 * [id] vaut 0L tant que le contact n'est pas enregistré en base,
 * puis prend la valeur `_id` attribuée par SQLite.
 */
data class Contact(
    val id: Long = 0L,
    val nom: String,
    val prenom: String,
    val telephone: String,
    val email: String? = null,
    val photoUri: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
) {
    val nomComplet: String
        get() = "$prenom $nom".trim()

    val initiales: String
        get() {
            val p = prenom.trim().firstOrNull()?.uppercaseChar() ?: ""
            val n = nom.trim().firstOrNull()?.uppercaseChar() ?: ""
            return "$p$n".ifEmpty { "?" }
        }

    val hasValidCoordinates: Boolean
        get() = latitude != null &&
            longitude != null &&
            latitude in -90.0..90.0 &&
            longitude in -180.0..180.0
}
