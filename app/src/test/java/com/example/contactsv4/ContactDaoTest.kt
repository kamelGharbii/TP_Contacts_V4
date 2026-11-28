package com.example.contactsv4

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.contactsv4.data.Contact
import com.example.contactsv4.data.ContactDao
import com.example.contactsv4.data.ContactDbHelper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ContactDaoTest {

    private lateinit var context: Context
    private lateinit var dbHelper: ContactDbHelper
    private lateinit var dao: ContactDao

    @Before
    fun setUp() {
        ContactDbHelper.resetInstanceForTests()
        context = ApplicationProvider.getApplicationContext()
        dbHelper = ContactDbHelper.getInstance(context)
        dao = ContactDao(dbHelper)
    }

    @After
    fun tearDown() {
        ContactDbHelper.resetInstanceForTests()
    }

    @Test
    fun demoContactsAreInsertedOnceWithAtLeastTwoWithoutGps() {
        val all = dao.getAll()
        assertTrue("Au moins 5 contacts de démo attendus", all.size >= 5)
        val withoutGps = all.count { it.latitude == null && it.longitude == null }
        assertTrue("Au moins 2 contacts sans GPS attendus", withoutGps >= 2)
    }

    @Test
    fun insertUpdateDeleteAndGetByIdWorkCorrectly() {
        val newContact = Contact(
            nom = "O'Neil",
            prenom = "Jack",
            telephone = "+216 20 123 456",
            email = "jack@oneil.tn",
            latitude = 36.8,
            longitude = 10.1
        )
        val id = dao.insert(newContact)
        assertTrue(id > 0L)

        val fetched = dao.getById(id)
        assertNotNull(fetched)
        assertEquals("O'Neil", fetched?.nom)
        assertEquals("+216 20 123 456", fetched?.telephone)

        val updated = fetched!!.copy(telephone = "06 99 88 77 66", latitude = null, longitude = null)
        val updatedRows = dao.update(updated)
        assertEquals(1, updatedRows)

        val fetchedAfterUpdate = dao.getById(id)
        assertEquals("06 99 88 77 66", fetchedAfterUpdate?.telephone)
        assertNull(fetchedAfterUpdate?.latitude)

        val deletedRows = dao.delete(id)
        assertEquals(1, deletedRows)
        assertNull(dao.getById(id))
    }

    @Test
    fun searchHandlesApostrophesAndCaseInsensitivitySafely() {
        dao.insert(Contact(nom = "O'Neil", prenom = "L'Ariana", telephone = "06 00 11 22 33"))

        val byApostrophe = dao.search("'")
        assertTrue(byApostrophe.any { it.nom == "O'Neil" })

        val byCase = dao.search("o'neil")
        assertEquals(1, byCase.size)

        val byPhone = dao.search("00 11")
        assertEquals(1, byPhone.size)
    }

    @Test
    fun getAllSortsByNomThenPrenomCaseInsensitive() {
        dbHelper.writableDatabase.delete("contacts", null, null)
        dao.insert(Contact(nom = "zola", prenom = "Émile", telephone = "01"))
        dao.insert(Contact(nom = "Albert", prenom = "Zoé", telephone = "02"))
        dao.insert(Contact(nom = "albert", prenom = "Alice", telephone = "03"))

        val sorted = dao.getAll()
        assertEquals(listOf("Alice", "Zoé", "Émile"), sorted.map { it.prenom })
    }
}
