package com.example.contactsv4.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Helper SQLite gérant la création, l'initialisation (données de démonstration)
 * et les migrations de la base locale `contacts.db`.
 *
 * Singleton construit avec `applicationContext` pour éviter toute fuite mémoire.
 */
class ContactDbHelper private constructor(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    ContactContract.DATABASE_NAME,
    null,
    ContactContract.DATABASE_VERSION
) {

    override fun onCreate(db: SQLiteDatabase) {
        val createTableSql = """
            CREATE TABLE ${ContactContract.TABLE_NAME} (
                ${ContactContract.COLUMN_ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${ContactContract.COLUMN_NOM} TEXT NOT NULL,
                ${ContactContract.COLUMN_PRENOM} TEXT NOT NULL,
                ${ContactContract.COLUMN_TELEPHONE} TEXT NOT NULL,
                ${ContactContract.COLUMN_EMAIL} TEXT,
                ${ContactContract.COLUMN_PHOTO_URI} TEXT,
                ${ContactContract.COLUMN_LATITUDE} REAL,
                ${ContactContract.COLUMN_LONGITUDE} REAL
            );
        """.trimIndent()
        db.execSQL(createTableSql)
        insertDemoContacts(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Pour ce TP, en cas de montée de version ultérieure, on peut gérer les migrations
        // incrémentales (ex. ALTER TABLE) ou recréer la table proprement.
        db.execSQL("DROP TABLE IF EXISTS ${ContactContract.TABLE_NAME}")
        onCreate(db)
    }

    private fun insertDemoContacts(db: SQLiteDatabase) {
        val demoContacts = listOf(
            Contact(
                nom = "Dupont",
                prenom = "Claire",
                telephone = "06 12 34 56 78",
                email = "claire.dupont@example.com",
                latitude = 36.8065,
                longitude = 10.1815
            ),
            Contact(
                nom = "Martin",
                prenom = "Thomas",
                telephone = "07 23 45 67 89",
                email = "thomas.martin@example.com",
                latitude = 48.8566,
                longitude = 2.3522
            ),
            Contact(
                nom = "Bernard",
                prenom = "Sophie",
                telephone = "+216 98 765 432",
                email = "sophie.bernard@example.com",
                latitude = 35.8256,
                longitude = 10.6084
            ),
            Contact(
                nom = "Petit",
                prenom = "Lucas",
                telephone = "07 11 22 33 44",
                email = "lucas.petit@example.com",
                latitude = null,
                longitude = null
            ),
            Contact(
                nom = "Ben Ali",
                prenom = "Amira",
                telephone = "+216 55 443 322",
                email = "amira.benali@example.com",
                latitude = 36.8665,
                longitude = 10.1647
            ),
            Contact(
                nom = "Moreau",
                prenom = "Julien",
                telephone = "06 55 44 33 22",
                email = "julien.moreau@example.com",
                latitude = null,
                longitude = null
            )
        )

        db.beginTransaction()
        try {
            for (contact in demoContacts) {
                val values = ContentValues().apply {
                    put(ContactContract.COLUMN_NOM, contact.nom)
                    put(ContactContract.COLUMN_PRENOM, contact.prenom)
                    put(ContactContract.COLUMN_TELEPHONE, contact.telephone)
                    put(ContactContract.COLUMN_EMAIL, contact.email)
                    put(ContactContract.COLUMN_PHOTO_URI, contact.photoUri)
                    if (contact.latitude != null) {
                        put(ContactContract.COLUMN_LATITUDE, contact.latitude)
                    } else {
                        putNull(ContactContract.COLUMN_LATITUDE)
                    }
                    if (contact.longitude != null) {
                        put(ContactContract.COLUMN_LONGITUDE, contact.longitude)
                    } else {
                        putNull(ContactContract.COLUMN_LONGITUDE)
                    }
                }
                db.insert(ContactContract.TABLE_NAME, null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    companion object {
        @Volatile
        private var instance: ContactDbHelper? = null

        fun getInstance(context: Context): ContactDbHelper {
            return instance ?: synchronized(this) {
                instance ?: ContactDbHelper(context.applicationContext).also { instance = it }
            }
        }

        internal fun resetInstanceForTests() {
            synchronized(this) {
                instance?.close()
                instance = null
            }
        }
    }
}
