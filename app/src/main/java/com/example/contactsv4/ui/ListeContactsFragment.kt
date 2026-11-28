package com.example.contactsv4.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.contactsv4.R
import com.example.contactsv4.data.Contact
import com.example.contactsv4.prefs.PreferencesManager
import com.example.contactsv4.viewmodel.ContactViewModel
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.textfield.TextInputEditText

class ListeContactsFragment : Fragment(R.layout.fragment_liste_contacts) {

    private val viewModel: ContactViewModel by activityViewModels()
    private lateinit var adapter: ContactAdapter
    private lateinit var preferencesManager: PreferencesManager

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        (activity as? MainActivity)?.updateToolbarTitle(getString(R.string.title_liste))

        preferencesManager = PreferencesManager(requireContext())

        val etSearch = view.findViewById<TextInputEditText>(R.id.etSearch)
        val rvContacts = view.findViewById<RecyclerView>(R.id.rvContacts)
        val emptyState = view.findViewById<LinearLayout>(R.id.emptyState)
        val tvContactCount = view.findViewById<TextView>(R.id.tvContactCount)
        val fabAdd = view.findViewById<ExtendedFloatingActionButton>(R.id.fabAddContact)

        adapter = ContactAdapter(
            prefs = preferencesManager.getDisplayPrefs(),
            onContactClick = { contact ->
                (activity as? MainActivity)?.navigateTo(
                    DetailContactFragment.newInstance(contact.id),
                    "detail"
                )
            },
            onCallClick = { contact ->
                dialContact(contact)
            }
        )

        rvContacts.layoutManager = LinearLayoutManager(requireContext())
        rvContacts.adapter = adapter

        if (etSearch.text?.toString() != viewModel.currentQuery) {
            etSearch.setText(viewModel.currentQuery)
        }

        etSearch.doAfterTextChanged { editable ->
            val query = editable?.toString().orEmpty()
            if (query != viewModel.currentQuery) {
                viewModel.searchContacts(query)
            }
        }

        fabAdd.setOnClickListener {
            (activity as? MainActivity)?.navigateTo(
                DetailContactFragment.newInstance(0L),
                "detail_new"
            )
        }

        viewModel.contacts.observe(viewLifecycleOwner) { contacts ->
            adapter.submitList(contacts)
            tvContactCount.text = resources.getQuantityString(
                R.plurals.contact_count,
                contacts.size,
                contacts.size
            )
            emptyState.visibility = if (contacts.isEmpty()) View.VISIBLE else View.GONE
            rvContacts.visibility = if (contacts.isEmpty()) View.GONE else View.VISIBLE
        }
    }

    override fun onResume() {
        super.onResume()
        // Relecture immédiate des préférences au retour depuis ParametresFragment
        adapter.updatePrefs(preferencesManager.getDisplayPrefs())
        viewModel.loadContacts()
    }

    private fun dialContact(contact: Contact) {
        val phone = contact.telephone.trim()
        if (phone.isEmpty()) {
            Toast.makeText(requireContext(), R.string.err_empty_phone, Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(requireContext(), R.string.err_no_phone_app, Toast.LENGTH_SHORT).show()
        }
    }
}
