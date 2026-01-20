package com.chulo.kaching.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.chulo.kaching.R
import com.chulo.kaching.databinding.ActivityMainBinding
import com.chulo.kaching.util.LocaleHelper

/**
 * Main activity with bottom navigation.
 * Contains 4 tabs: Dashboard, Smart Add (Voice), Analytics, Settings.
 */
class MainActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityMainBinding
    
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupNavigation()
        setupFab()
    }

    private fun setupFab() {
        binding.fabAdd.setOnClickListener {
            startActivity(Intent(this, AddExpenseActivity::class.java))
        }
    }
    
    private fun setupNavigation() {
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        
        binding.bottomNavigation.setupWithNavController(navController)
        
        // Smart Add tab opens Voice Input Activity directly
        binding.bottomNavigation.setOnItemSelectedListener { item: MenuItem ->
            when (item.itemId) {
                R.id.navigation_smart_add -> {
                    // Open Voice Input Activity instead of fragment
                    startActivity(Intent(this, VoiceInputActivity::class.java))
                    false // Don't select this tab, stay on current
                }
                else -> {
                    // Default navigation behavior
                    navController.navigate(item.itemId)
                    true
                }
            }
        }
    }
}
