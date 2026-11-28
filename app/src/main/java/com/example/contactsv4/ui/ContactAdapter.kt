package com.example.contactsv4.ui

import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.contactsv4.R
import com.example.contactsv4.data.Contact
import com.example.contactsv4.prefs.ContactDisplayPrefs
import com.example.contactsv4.util.ImageStorageHelper
import com.google.android.material.button.MaterialButton
import com.google.android.material.imageview.ShapeableImageView
import java.io.File

class ContactAdapter(
    private var prefs: ContactDisplayPrefs,
    private val onContactClick: (Contact) -> Unit,
    private val onCallClick: (Contact) -> Unit
) : ListAdapter<Contact, ContactAdapter.ContactViewHolder>(DiffCallback) {

    fun updatePrefs(newPrefs: ContactDisplayPrefs) {
        if (prefs != newPrefs) {
            prefs = newPrefs
            notifyDataSetChanged()
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContactViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_contact, parent, false)
        return ContactViewHolder(view)
    }

    override fun onBindViewHolder(holder: ContactViewHolder, position: Int) {
        holder.bind(getItem(position), prefs, onContactClick, onCallClick)
    }

    class ContactViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvInitials: TextView = itemView.findViewById(R.id.tvInitials)
        private val ivAvatar: ShapeableImageView = itemView.findViewById(R.id.ivAvatar)
        private val tvNomPrenom: TextView = itemView.findViewById(R.id.tvNomPrenom)
        private val tvTelephone: TextView = itemView.findViewById(R.id.tvTelephone)
        private val btnAppeler: MaterialButton = itemView.findViewById(R.id.btnAppelerListe)

        fun bind(
            contact: Contact,
            prefs: ContactDisplayPrefs,
            onContactClick: (Contact) -> Unit,
            onCallClick: (Contact) -> Unit
        ) {
            tvNomPrenom.text = "${contact.nom} ${contact.prenom}".trim()
            tvTelephone.text = contact.telephone

            // Application dynamique des préférences utilisateur
            tvNomPrenom.setTextSize(TypedValue.COMPLEX_UNIT_SP, prefs.textSizeSp)
            tvTelephone.setTextSize(TypedValue.COMPLEX_UNIT_SP, prefs.textSizeSp)
            tvNomPrenom.setTextColor(prefs.textColorInt)

            btnAppeler.visibility = if (prefs.callFromListEnabled) View.VISIBLE else View.GONE
            btnAppeler.setOnClickListener { onCallClick(contact) }

            // Chargement de la photo interne si disponible avec échantillonnage optimisé
            val photoPath = contact.photoUri
            val photoFile = if (!photoPath.isNullOrBlank()) File(photoPath) else null
            if (photoFile != null && photoFile.exists()) {
                val bitmap = ImageStorageHelper.decodeSampledBitmapFromFile(photoFile.absolutePath, 120, 120)
                if (bitmap != null) {
                    ivAvatar.setImageBitmap(bitmap)
                    ivAvatar.visibility = View.VISIBLE
                    tvInitials.visibility = View.GONE
                } else {
                    showInitials(contact)
                }
            } else {
                showInitials(contact)
            }

            itemView.setOnClickListener { onContactClick(contact) }
        }

        private fun showInitials(contact: Contact) {
            ivAvatar.visibility = View.GONE
            tvInitials.visibility = View.VISIBLE
            tvInitials.text = contact.initiales
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<Contact>() {
        override fun areItemsTheSame(oldItem: Contact, newItem: Contact): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Contact, newItem: Contact): Boolean {
            return oldItem == newItem
        }
    }
}
