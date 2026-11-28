package com.example.contactsv4.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.contactsv4.R
import com.example.contactsv4.data.Contact
import com.example.contactsv4.prefs.PreferencesManager
import com.example.contactsv4.util.ImageStorageHelper
import com.example.contactsv4.viewmodel.ContactViewModel
import com.example.contactsv4.viewmodel.OperationResult
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch
import java.io.File

class DetailContactFragment : Fragment(R.layout.fragment_detail_contact) {

    private val viewModel: ContactViewModel by activityViewModels()
    private lateinit var preferencesManager: PreferencesManager

    private var contactId: Long = 0L
    private var currentPhotoPath: String? = null
    private var pendingCameraFilePath: String? = null
    private var isFormPopulated: Boolean = false

    private lateinit var ivPhoto: ShapeableImageView
    private lateinit var tvInitials: TextView
    private lateinit var tilNom: TextInputLayout
    private lateinit var tilPrenom: TextInputLayout
    private lateinit var tilTelephone: TextInputLayout
    private lateinit var tilEmail: TextInputLayout
    private lateinit var tilLatitude: TextInputLayout
    private lateinit var tilLongitude: TextInputLayout
    private lateinit var etNom: TextInputEditText
    private lateinit var etPrenom: TextInputEditText
    private lateinit var etTelephone: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etLatitude: TextInputEditText
    private lateinit var etLongitude: TextInputEditText

    private val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                persistPhotoFromUri(uri)
            }
        }

    private val takePictureLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            val tempPath = pendingCameraFilePath
            if (success && tempPath != null) {
                val file = File(tempPath)
                if (file.exists()) {
                    persistPhotoFromUri(Uri.fromFile(file))
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        contactId = arguments?.getLong(ARG_CONTACT_ID, 0L) ?: 0L
        if (savedInstanceState != null) {
            currentPhotoPath = savedInstanceState.getString(STATE_PHOTO_PATH)
            pendingCameraFilePath = savedInstanceState.getString(STATE_CAMERA_TEMP_PATH)
            isFormPopulated = savedInstanceState.getBoolean(STATE_FORM_POPULATED, false)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        preferencesManager = PreferencesManager(requireContext())

        val isEditMode = contactId > 0L
        (activity as? MainActivity)?.updateToolbarTitle(
            getString(if (isEditMode) R.string.title_detail_edit else R.string.title_detail_new)
        )

        bindViews(view)
        applyPreferences()
        setupListeners()

        val btnSupprimer = view.findViewById<MaterialButton>(R.id.btnSupprimer)
        btnSupprimer.visibility = if (isEditMode) View.VISIBLE else View.GONE

        view.findViewById<MaterialButton>(R.id.btnGalerie).setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        view.findViewById<MaterialButton>(R.id.btnCamera).setOnClickListener {
            launchCamera()
        }

        view.findViewById<MaterialButton>(R.id.btnAppeler).setOnClickListener {
            dialNumber(etTelephone.text?.toString().orEmpty())
        }

        view.findViewById<MaterialButton>(R.id.btnEmail).setOnClickListener {
            sendEmail(etEmail.text?.toString().orEmpty())
        }

        view.findViewById<MaterialButton>(R.id.btnVoirCarte).setOnClickListener {
            openMap()
        }

        view.findViewById<MaterialButton>(R.id.btnEnregistrer).setOnClickListener {
            saveContact()
        }

        view.findViewById<MaterialButton>(R.id.btnAnnuler).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        btnSupprimer.setOnClickListener {
            confirmDelete()
        }

        if (isEditMode && !isFormPopulated) {
            viewModel.loadContactById(contactId)
        } else {
            refreshPhotoPreview()
        }

        viewModel.selectedContact.observe(viewLifecycleOwner) { contact ->
            if (isEditMode && !isFormPopulated) {
                if (contact != null && contact.id == contactId) {
                    populateFields(contact)
                    isFormPopulated = true
                }
            }
        }

        viewModel.operationEvent.observe(viewLifecycleOwner) { event ->
            val result = event.getContentIfNotHandled() ?: return@observe
            when (result) {
                is OperationResult.Saved -> {
                    val msg = if (result.isNew) "Contact ajouté" else "Contact mis à jour"
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                    parentFragmentManager.popBackStack()
                }
                is OperationResult.Deleted -> {
                    Toast.makeText(requireContext(), "Contact supprimé", Toast.LENGTH_SHORT).show()
                    parentFragmentManager.popBackStack()
                }
                is OperationResult.Error -> {
                    Toast.makeText(requireContext(), result.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        applyPreferences()
        val isEditMode = contactId > 0L
        (activity as? MainActivity)?.updateToolbarTitle(
            getString(if (isEditMode) R.string.title_detail_edit else R.string.title_detail_new)
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_PHOTO_PATH, currentPhotoPath)
        outState.putString(STATE_CAMERA_TEMP_PATH, pendingCameraFilePath)
        outState.putBoolean(STATE_FORM_POPULATED, isFormPopulated)
    }

    private fun bindViews(view: View) {
        ivPhoto = view.findViewById(R.id.ivDetailPhoto)
        tvInitials = view.findViewById(R.id.tvDetailInitials)
        tilNom = view.findViewById(R.id.tilNom)
        tilPrenom = view.findViewById(R.id.tilPrenom)
        tilTelephone = view.findViewById(R.id.tilTelephone)
        tilEmail = view.findViewById(R.id.tilEmail)
        tilLatitude = view.findViewById(R.id.tilLatitude)
        tilLongitude = view.findViewById(R.id.tilLongitude)
        etNom = view.findViewById(R.id.etNom)
        etPrenom = view.findViewById(R.id.etPrenom)
        etTelephone = view.findViewById(R.id.etTelephone)
        etEmail = view.findViewById(R.id.etEmail)
        etLatitude = view.findViewById(R.id.etLatitude)
        etLongitude = view.findViewById(R.id.etLongitude)
    }

    private fun setupListeners() {
        etNom.doAfterTextChanged {
            if (currentPhotoPath.isNullOrBlank()) {
                refreshPhotoPreview()
            }
        }
        etPrenom.doAfterTextChanged {
            if (currentPhotoPath.isNullOrBlank()) {
                refreshPhotoPreview()
            }
        }
    }

    private fun applyPreferences() {
        val prefs = preferencesManager.getDisplayPrefs()
        etNom.setTextSize(TypedValue.COMPLEX_UNIT_SP, prefs.textSizeSp)
        etPrenom.setTextSize(TypedValue.COMPLEX_UNIT_SP, prefs.textSizeSp)
        etTelephone.setTextSize(TypedValue.COMPLEX_UNIT_SP, prefs.textSizeSp)

        etNom.setTextColor(prefs.textColorInt)
        etPrenom.setTextColor(prefs.textColorInt)
    }

    private fun populateFields(contact: Contact) {
        etNom.setText(contact.nom)
        etPrenom.setText(contact.prenom)
        etTelephone.setText(contact.telephone)
        etEmail.setText(contact.email.orEmpty())
        etLatitude.setText(contact.latitude?.toString().orEmpty())
        etLongitude.setText(contact.longitude?.toString().orEmpty())
        currentPhotoPath = contact.photoUri
        refreshPhotoPreview()
    }

    private fun refreshPhotoPreview() {
        if (!::ivPhoto.isInitialized || view == null) return

        val path = currentPhotoPath
        val file = if (!path.isNullOrBlank()) File(path) else null
        if (file != null && file.exists()) {
            val bitmap = ImageStorageHelper.decodeSampledBitmapFromFile(file.absolutePath, 240, 240)
            if (bitmap != null) {
                ivPhoto.setImageBitmap(bitmap)
                ivPhoto.visibility = View.VISIBLE
                tvInitials.visibility = View.GONE
                return
            }
        }
        ivPhoto.visibility = View.GONE
        tvInitials.visibility = View.VISIBLE
        val p = etPrenom.text?.toString()?.trim()?.firstOrNull()?.uppercaseChar() ?: ""
        val n = etNom.text?.toString()?.trim()?.firstOrNull()?.uppercaseChar() ?: ""
        tvInitials.text = "$p$n".ifEmpty { "?" }
    }

    private fun persistPhotoFromUri(uri: Uri) {
        val ctx = context ?: return
        val appContext = ctx.applicationContext
        lifecycleScope.launch {
            val savedPath = ImageStorageHelper.copyUriToInternalStorage(appContext, uri)
            if (savedPath != null) {
                currentPhotoPath = savedPath
                if (isAdded && view != null) {
                    refreshPhotoPreview()
                }
            } else {
                if (isAdded && context != null) {
                    Toast.makeText(
                        requireContext(),
                        "Impossible d'enregistrer la photo sélectionnée",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun launchCamera() {
        try {
            val tempFile = ImageStorageHelper.createTempCameraFile(requireContext())
            pendingCameraFilePath = tempFile.absolutePath
            val uri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                tempFile
            )
            takePictureLauncher.launch(uri)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(requireContext(), R.string.err_no_camera_app, Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(requireContext(), R.string.err_no_camera_app, Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveContact() {
        clearErrors()

        val nom = etNom.text?.toString()?.trim().orEmpty()
        val prenom = etPrenom.text?.toString()?.trim().orEmpty()
        val telephone = etTelephone.text?.toString()?.trim().orEmpty()
        val email = etEmail.text?.toString()?.trim().orEmpty()
        val latStr = etLatitude.text?.toString()?.trim().orEmpty()
        val lonStr = etLongitude.text?.toString()?.trim().orEmpty()

        var valid = true
        if (nom.isEmpty()) {
            tilNom.error = getString(R.string.err_required)
            valid = false
        }
        if (prenom.isEmpty()) {
            tilPrenom.error = getString(R.string.err_required)
            valid = false
        }
        if (telephone.isEmpty()) {
            tilTelephone.error = getString(R.string.err_required)
            valid = false
        }
        if (email.isNotEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.error = getString(R.string.err_email_invalid)
            valid = false
        }

        var lat: Double? = null
        var lon: Double? = null
        if (latStr.isNotEmpty() || lonStr.isNotEmpty()) {
            if (latStr.isEmpty() || lonStr.isEmpty()) {
                tilLatitude.error = getString(R.string.err_gps_pair)
                tilLongitude.error = getString(R.string.err_gps_pair)
                valid = false
            } else {
                val parsedLat = latStr.toDoubleOrNull()
                val parsedLon = lonStr.toDoubleOrNull()
                if (parsedLat == null || parsedLat !in -90.0..90.0) {
                    tilLatitude.error = getString(R.string.err_lat_range)
                    valid = false
                } else {
                    lat = parsedLat
                }
                if (parsedLon == null || parsedLon !in -180.0..180.0) {
                    tilLongitude.error = getString(R.string.err_lon_range)
                    valid = false
                } else {
                    lon = parsedLon
                }
            }
        }

        if (!valid) return

        val contact = Contact(
            id = contactId,
            nom = nom,
            prenom = prenom,
            telephone = telephone,
            email = email.ifEmpty { null },
            photoUri = currentPhotoPath,
            latitude = lat,
            longitude = lon
        )
        viewModel.saveContact(contact)
    }

    private fun confirmDelete() {
        val fullName = "${etPrenom.text} ${etNom.text}".trim().ifEmpty { "ce contact" }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_dialog_title)
            .setMessage(getString(R.string.delete_dialog_message, fullName))
            .setNegativeButton(R.string.btn_annuler, null)
            .setPositiveButton(R.string.delete_dialog_confirm) { _, _ ->
                viewModel.deleteContact(contactId)
            }
            .show()
    }

    private fun dialNumber(rawPhone: String) {
        val phone = rawPhone.trim()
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

    private fun sendEmail(rawEmail: String) {
        val email = rawEmail.trim()
        if (email.isEmpty()) {
            Toast.makeText(requireContext(), R.string.err_empty_email, Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email"))
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(requireContext(), R.string.err_no_email_app, Toast.LENGTH_SHORT).show()
        }
    }

    private fun openMap() {
        val lat = etLatitude.text?.toString()?.trim()?.toDoubleOrNull()
        val lon = etLongitude.text?.toString()?.trim()?.toDoubleOrNull()
        val fullName = "${etPrenom.text} ${etNom.text}".trim().ifEmpty { "Contact" }

        (activity as? MainActivity)?.navigateTo(
            CarteContactFragment.newInstance(fullName, lat, lon),
            "carte"
        )
    }

    private fun clearErrors() {
        tilNom.error = null
        tilPrenom.error = null
        tilTelephone.error = null
        tilEmail.error = null
        tilLatitude.error = null
        tilLongitude.error = null
    }

    companion object {
        private const val ARG_CONTACT_ID = "arg_contact_id"
        private const val STATE_PHOTO_PATH = "state_photo_path"
        private const val STATE_CAMERA_TEMP_PATH = "state_camera_temp_path"
        private const val STATE_FORM_POPULATED = "state_form_populated"

        fun newInstance(contactId: Long): DetailContactFragment {
            return DetailContactFragment().apply {
                arguments = bundleOf(ARG_CONTACT_ID to contactId)
            }
        }
    }
}
