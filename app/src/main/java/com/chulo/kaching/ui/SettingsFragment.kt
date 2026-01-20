package com.chulo.kaching.ui

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.chulo.kaching.R
import com.chulo.kaching.databinding.FragmentSettingsBinding
import com.chulo.kaching.util.LocaleHelper

/**
 * Settings Fragment - Profile and app settings.
 */
class SettingsFragment : Fragment() {
    
    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupUserInfo()
        updateLanguageDisplay()
        setupClickListeners()
    }
    
    private fun setupUserInfo() {
        // Set user info (placeholder data)
        binding.tvUserName.text = "Alex Johnson"
        binding.tvUserEmail.text = "alex.j@example.com"
        binding.tvBankAccounts.text = getString(R.string.accounts_connected, 2)
        binding.tvBudgetLimit.text = getString(R.string.monthly_limit, "4,500,000")
    }
    
    private fun updateLanguageDisplay() {
        binding.tvCurrentLanguage.text = LocaleHelper.getLanguageDisplayName(requireContext())
    }
    
    private fun setupClickListeners() {
        binding.cardBankSync.setOnClickListener {
            // Navigate to Bank Sync settings
        }
        
        binding.cardBudget.setOnClickListener {
            // Navigate to Budget Preferences
        }
        
        binding.cardSecurity.setOnClickListener {
            // Navigate to Security settings
        }
        
        binding.cardNotifications.setOnClickListener {
            // Navigate to Notification settings
        }
        
        binding.cardLanguage.setOnClickListener {
            showLanguageDialog()
        }
        
        binding.rowTerms.setOnClickListener {
            // Open Terms of Service
        }
        
        binding.rowPrivacy.setOnClickListener {
            // Open Privacy Policy
        }
        
        binding.btnLogout.setOnClickListener {
            // Handle logout
        }
        
        binding.switchSecurity.setOnCheckedChangeListener { _, isChecked ->
            // Handle security toggle
        }
    }
    
    private fun showLanguageDialog() {
        val languages = arrayOf(
            getString(R.string.language_vietnamese),
            getString(R.string.language_english)
        )
        val languageCodes = arrayOf(
            LocaleHelper.LANGUAGE_VIETNAMESE,
            LocaleHelper.LANGUAGE_ENGLISH
        )
        
        val currentLang = LocaleHelper.getSavedLanguage(requireContext())
        val checkedItem = if (currentLang == LocaleHelper.LANGUAGE_VIETNAMESE) 0 else 1
        
        AlertDialog.Builder(requireContext())
            .setTitle("🌐 ${getString(R.string.language)}")
            .setSingleChoiceItems(languages, checkedItem) { dialog, which ->
                val selectedCode = languageCodes[which]
                if (selectedCode != currentLang) {
                    LocaleHelper.setLocale(requireContext(), selectedCode)
                    // Restart activity to apply new language
                    requireActivity().recreate()
                }
                dialog.dismiss()
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
