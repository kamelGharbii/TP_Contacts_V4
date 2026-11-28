package com.example.contactsv4.data

import android.content.ContentValues
import android.database.Cursor

/**
 * DAO (Data Access Object) pour l'entité [Contact].
 * Seule classe contenant les requêtes SQL de lecture/écriture.
 * Toutes les requêtes paramétrées utilisent des arguments `?` (`selectionArgs`).
 */
class ContactDao(private val dbHelper: ContactDbHelper) {

    fun insert(contact: Contact): Long {
        val db = dbHelper.writableDatabase
        return db.insert(ContactContract.TABLE_NAME, null, contact.toContentValues())
    }

    fun update(contact: Contact): Int {
        val db = dbHelper.writableDatabase
        return db.update(
            ContactContract.TABLE_NAME,
            contact.toContentValues(),
            "${ContactContract.COLUMN_ID} = ?",
            arrayOf(contact.id.toString())
        )
    }

    fun delete(id: Long): Int {
        val db = dbHelper.writableDatabase
        return db.delete(
            ContactContract.TABLE_NAME,
            "${ContactContract.COLUMN_ID} = ?",
            arrayOf(id.toString())
        )
    }

    fun getAll(): List<Contact> {
        val db = dbHelper.readableDatabase
        val sql = """
            SELECT * FROM ${ContactContract.TABLE_NAME}
            ORDER BY ${ContactContract.COLUMN_NOM} COLLATE NOCASE ASC,
                     ${ContactContract.COLUMN_PRENOM} COLLATE NOCASE ASC
        """.trimIndent()

        val contacts = mutableListOf<Contact>()
        db.rawQuery(sql, null).use { cursor ->
            while (cursor.moveToNext()) {
                contacts.add(cursor.toContact())
            }
        }
        return contacts
    }

    fun getById(id: Long): Contact? {
        val db = dbHelper.readableDatabase
        val sql = """
            SELECT * FROM ${ContactContract.TABLE_NAME}
            WHERE ${ContactContract.COLUMN_ID} = ?
            LIMIT 1
        """.trimIndent()

        db.rawQuery(sql, arrayOf(id.toString())).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toContact() else null
        }
    }

    fun search(texte: String): List<Contact> {
        val trimmed = texte.trim()
        if (trimmed.isEmpty()) return getAll()

        val db = dbHelper.readableDatabase
        val pattern = "%$trimmed%"
        val sql = """
            SELECT * FROM ${ContactContract.TABLE_NAME}
            WHERE ${ContactContract.COLUMN_NOM} LIKE ? COLLATE NOCASE
               OR ${ContactContract.COLUMN_PRENOM} LIKE ? COLLATE NOCASE
               OR ${ContactContract.COLUMN_TELEPHONE} LIKE ? COLLATE NOCASE
            ORDER BY ${ContactContract.COLUMN_NOM} COLLATE NOCASE ASC,
                     ${ContactContract.COLUMN_PRENOM} COLLATE NOCASE ASC
        """.trimIndent()

        val contacts = mutableListOf<Contact>()
        db.rawQuery(sql, arrayOf(pattern, pattern, pattern)).use { cursor ->
            while (cursor.moveToNext()) {
                contacts.add(cursor.toContact())
            }
        }
        return contacts
    }

    private fun Contact.toContentValues(): ContentValues {
        return ContentValues().apply {
            put(ContactContract.COLUMN_NOM, nom.trim())
            put(ContactContract.COLUMN_PRENOM, prenom.trim())
            put(ContactContract.COLUMN_TELEPHONE, telephone.trim())
            if (email.isNullOrBlank()) {
                putNull(ContactContract.COLUMN_EMAIL)
            } else {
                put(ContactContract.COLUMN_EMAIL, email.trim())
            }
            if (photoUri.isNullOrBlank()) {
                putNull(ContactContract.COLUMN_PHOTO_URI)
            } else {
                put(ContactContract.COLUMN_PHOTO_URI, photoUri)
            }
            if (latitude != null && longitude != null) {
                put(ContactContract.COLUMN_LATITUDE, latitude)
                put(ContactContract.COLUMN_LONGITUDE, longitude)
            } else {
                putNull(ContactContract.COLUMN_LATITUDE)
                putNull(ContactContract.COLUMN_LONGITUDE)
            }
        }
    }

    private fun Cursor.toContact(): Contact {
        val idIdx = getColumnIndexOrThrow(ContactContract.COLUMN_ID)
        val nomIdx = getColumnIndexOrThrow(ContactContract.COLUMN_NOM)
        val prenomIdx = getColumnIndexOrThrow(ContactContract.COLUMN_PRENOM)
        val telIdx = getColumnIndexOrThrow(ContactContract.COLUMN_TELEPHONE)
        val emailIdx = getColumnIndexOrThrow(ContactContract.COLUMN_EMAIL)
        val photoIdx = getColumnIndexOrThrow(ContactContract.COLUMN_PHOTO_URI)
        val latIdx = getColumnIndexOrThrow(ContactContract.COLUMN_LATITUDE)
        val lonIdx = getColumnIndexOrThrow(ContactContract.COLUMN_LONGITUDE)

        return Contact(
            id = getLong(idIdx),
            nom = getString(nomIdx),
            prenom = getString(prenomIdx),
            telephone = getString(telIdx),
            email = if (isNull(emailIdx)) null else getString(emailIdx),
            photoUri = if (isNull(photoIdx)) null else getString(photoIdx),
            latitude = if (isNull(latIdx)) null else getDouble(latIdx),
            longitude = if (isNull(lonIdx)) null else getDouble(lonIdx)
        )
    }
}
