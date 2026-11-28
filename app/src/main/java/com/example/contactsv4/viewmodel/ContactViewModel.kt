package com.example.contactsv4.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.contactsv4.data.Contact
import com.example.contactsv4.data.ContactDao
import com.example.contactsv4.data.ContactDbHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Wrapper d'événement consommable une seule fois (évite la ré-émission après rotation).
 */
class Event<out T>(private val content: T) {
    private var hasBeenHandled = false

    fun getContentIfNotHandled(): T? {
        return if (hasBeenHandled) {
            null
        } else {
            hasBeenHandled = true
            content
        }
    }
}

sealed class OperationResult {
    data class Saved(val isNew: Boolean, val contactId: Long) : OperationResult()
    data object Deleted : OperationResult()
    data class Error(val message: String) : OperationResult()
}

/**
 * ViewModel partagé entre les fragments.
 * Exécute toutes les opérations SQLite hors du thread principal via `Dispatchers.IO`.
 */
class ContactViewModel(application: Application) : AndroidViewModel(application) {

    private val dao: ContactDao = ContactDao(ContactDbHelper.getInstance(application))

    private val _contacts = MutableLiveData<List<Contact>>(emptyList())
    val contacts: LiveData<List<Contact>> = _contacts

    private val _selectedContact = MutableLiveData<Contact?>()
    val selectedContact: LiveData<Contact?> = _selectedContact

    private val _operationEvent = MutableLiveData<Event<OperationResult>>()
    val operationEvent: LiveData<Event<OperationResult>> = _operationEvent

    var currentQuery: String = ""
        private set

    init {
        loadContacts()
    }

    fun loadContacts() {
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) {
                if (currentQuery.isBlank()) dao.getAll() else dao.search(currentQuery)
            }
            _contacts.value = list
        }
    }

    fun searchContacts(query: String) {
        currentQuery = query
        loadContacts()
    }

    fun loadContactById(id: Long) {
        _selectedContact.value = null
        if (id <= 0L) return

        viewModelScope.launch {
            val contact = withContext(Dispatchers.IO) {
                dao.getById(id)
            }
            _selectedContact.value = contact
        }
    }

    fun saveContact(contact: Contact) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    if (contact.id == 0L) {
                        val newId = dao.insert(contact)
                        if (newId > 0L) {
                            OperationResult.Saved(isNew = true, contactId = newId)
                        } else {
                            OperationResult.Error("L'insertion du contact en base a échoué.")
                        }
                    } else {
                        val rows = dao.update(contact)
                        if (rows > 0) {
                            OperationResult.Saved(isNew = false, contactId = contact.id)
                        } else {
                            OperationResult.Error("Contact introuvable lors de la mise à jour.")
                        }
                    }
                }.getOrElse { e ->
                    OperationResult.Error(e.message ?: "Erreur SQLite lors de l'enregistrement.")
                }
            }
            loadContacts()
            _operationEvent.value = Event(result)
        }
    }

    fun deleteContact(id: Long) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val rows = dao.delete(id)
                    if (rows > 0) {
                        OperationResult.Deleted
                    } else {
                        OperationResult.Error("Impossible de supprimer : contact introuvable.")
                    }
                }.getOrElse { e ->
                    OperationResult.Error(e.message ?: "Erreur SQLite lors de la suppression.")
                }
            }
            loadContacts()
            _operationEvent.value = Event(result)
        }
    }
}
