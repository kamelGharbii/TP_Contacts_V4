package com.example.contactsv4.ui

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.contactsv4.R
import com.google.android.material.appbar.MaterialToolbar

class MainActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, ListeContactsFragment())
                .commit()
        }

        supportFragmentManager.addOnBackStackChangedListener {
            updateToolbarState()
        }
        updateToolbarState()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        val current = supportFragmentManager.findFragmentById(R.id.fragment_container)
        menu.findItem(R.id.action_settings)?.isVisible = current !is ParametresFragment
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }
            R.id.action_settings -> {
                navigateTo(ParametresFragment(), "parametres")
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        if (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStack()
            return true
        }
        return super.onSupportNavigateUp()
    }

    fun navigateTo(fragment: Fragment, backStackName: String? = null) {
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(
                android.R.anim.fade_in,
                android.R.anim.fade_out,
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )
            .replace(R.id.fragment_container, fragment)
            .addToBackStack(backStackName)
            .commit()
    }

    fun updateToolbarTitle(title: String) {
        supportActionBar?.title = title
    }

    private fun updateToolbarState() {
        val hasBackStack = supportFragmentManager.backStackEntryCount > 0
        supportActionBar?.setDisplayHomeAsUpEnabled(hasBackStack)
        val current = supportFragmentManager.findFragmentById(R.id.fragment_container)
        when (current) {
            is ListeContactsFragment -> updateToolbarTitle(getString(R.string.title_liste))
            is ParametresFragment -> updateToolbarTitle(getString(R.string.title_parametres))
            is CarteContactFragment -> {
                val name = current.arguments?.getString("arg_name").orEmpty()
                updateToolbarTitle(name.ifEmpty { getString(R.string.title_carte) })
            }
            is DetailContactFragment -> {
                val isEditMode = (current.arguments?.getLong("arg_contact_id", 0L) ?: 0L) > 0L
                updateToolbarTitle(getString(if (isEditMode) R.string.title_detail_edit else R.string.title_detail_new))
            }
        }
        invalidateOptionsMenu()
    }
}
