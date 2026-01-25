package com.chulo.kaching.ui

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.R
import com.chulo.kaching.databinding.FragmentSettingsBinding
import com.chulo.kaching.util.LocaleHelper
import com.chulo.kaching.util.NotificationPermissionHelper
import kotlinx.coroutines.launch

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
        setupAIStatus()
        updateNotificationStatus()
        setupClickListeners()
    }
    
    override fun onResume() {
        super.onResume()
        // Refresh notification status when returning from settings
        updateNotificationStatus()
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
    
    private fun updateNotificationStatus() {
        val isEnabled = NotificationPermissionHelper.isNotificationListenerEnabled(requireContext())
        binding.tvNotificationStatus?.text = if (isEnabled) {
            "✅ Đang lắng nghe thông báo ngân hàng"
        } else {
            "⚠️ Chưa cấp quyền - Nhấn để bật"
        }
    }

    private fun setupAIStatus() {
        val app = requireActivity().application as KachingApplication
        val classifier = app.categoryClassifier

        lifecycleScope.launch {
            val trainingStatus = classifier.getTrainingStatus()
            val isGeminiConfigured = classifier.isGeminiConfigured()
            val isTFLiteReady = classifier.isTFLiteModelReady()

            binding.tvAiStatus.text = when {
                isTFLiteReady -> "🚀 On-device model ready"
                isGeminiConfigured -> "☁️ Gemini configured • ${trainingStatus.statusMessage}"
                else -> "⚠️ API key not configured"
            }
        }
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
            showNotificationPermissionDialog()
        }
        
        binding.cardLanguage.setOnClickListener {
            showLanguageDialog()
        }
        
        binding.cardAiSettings.setOnClickListener {
            showAISettingsDialog()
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

    private fun showAISettingsDialog() {
        val app = requireActivity().application as KachingApplication
        val classifier = app.categoryClassifier

        lifecycleScope.launch {
            val trainingStatus = classifier.getTrainingStatus()

            val message = buildString {
                appendLine("🤖 AI Category Classification")
                appendLine()
                appendLine("📊 Training Data Status:")
                appendLine("   • Confirmed labels: ${trainingStatus.confirmedLabels}/${trainingStatus.requiredSamples}")
                appendLine("   • Categories with data: ${trainingStatus.categoriesWithEnoughData}/3")
                appendLine()
                if (trainingStatus.isReadyForTraining) {
                    appendLine("✅ Ready for on-device training!")
                } else {
                    appendLine("📝 Keep using the app to collect more data")
                }
            }

            AlertDialog.Builder(requireContext())
                .setTitle("🤖 AI Settings")
                .setMessage(message)
                .setPositiveButton("Configure API Key") { _, _ ->
                    showApiKeyDialog()
                }
                .setNeutralButton("Export Data") { _, _ ->
                    exportTrainingData()
                }
                .setNegativeButton(getString(R.string.cancel), null)
                .show()
        }
    }

    private fun showApiKeyDialog() {
        val app = requireActivity().application as KachingApplication
        val classifier = app.categoryClassifier

        val editText = EditText(requireContext()).apply {
            hint = "Enter Gemini API Key"
            setPadding(48, 32, 48, 32)
        }

        AlertDialog.Builder(requireContext())
            .setTitle("🔑 Gemini API Key")
            .setMessage("Enter your Gemini API key for AI classification.\nGet your key at: aistudio.google.com")
            .setView(editText)
            .setPositiveButton("Save") { _, _ ->
                val apiKey = editText.text.toString().trim()
                if (apiKey.isNotEmpty()) {
                    classifier.saveGeminiApiKey(apiKey)
                    Toast.makeText(requireContext(), "✅ API key saved!", Toast.LENGTH_SHORT).show()
                    setupAIStatus()
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun exportTrainingData() {
        val app = requireActivity().application as KachingApplication

        lifecycleScope.launch {
            try {
                val jsonData = app.labelCollector.exportTrainingDataJson()

                // Copy to clipboard for simplicity
                val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                val clip = android.content.ClipData.newPlainText("Training Data", jsonData)
                clipboard.setPrimaryClip(clip)

                Toast.makeText(requireContext(), "📋 Training data copied to clipboard!", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "❌ Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showNotificationPermissionDialog() {
        val isEnabled = NotificationPermissionHelper.isNotificationListenerEnabled(requireContext())

        if (isEnabled) {
            // Already enabled - show status
            AlertDialog.Builder(requireContext())
                .setTitle("🔔 Notification Listener")
                .setMessage("""
                    ✅ Quyền đã được cấp!
                    
                    Kaching đang lắng nghe thông báo từ các app ngân hàng:
                    • VietinBank (iPay)
                    • Vietcombank
                    • Techcombank
                    • MB Bank
                    • Momo
                    • Và các ngân hàng khác...
                    
                    Khi bạn nhận được thông báo giao dịch, Kaching sẽ tự động:
                    1. Trích xuất số tiền
                    2. Phân loại category bằng AI
                    3. Lưu vào lịch sử giao dịch
                """.trimIndent())
                .setPositiveButton("OK", null)
                .setNeutralButton("Tắt quyền") { _, _ ->
                    NotificationPermissionHelper.openNotificationListenerSettings(requireContext())
                }
                .show()
        } else {
            // Not enabled - ask user to enable
            AlertDialog.Builder(requireContext())
                .setTitle("🔔 Cấp quyền Notification")
                .setMessage("""
                    Để tự động theo dõi chi tiêu từ thông báo ngân hàng, Kaching cần quyền đọc thông báo.
                    
                    Kaching sẽ:
                    ✅ Tự động ghi nhận giao dịch từ VietinBank, VCB, Momo...
                    ✅ Phân loại chi tiêu bằng AI
                    ✅ Lưu vào lịch sử để bạn theo dõi
                    
                    ⚠️ Kaching chỉ đọc thông báo từ app ngân hàng, không đọc tin nhắn cá nhân.
                    
                    Nhấn "Cấp quyền" để mở cài đặt, sau đó bật Kaching trong danh sách.
                """.trimIndent())
                .setPositiveButton("Cấp quyền") { _, _ ->
                    NotificationPermissionHelper.openNotificationListenerSettings(requireContext())
                    Toast.makeText(
                        requireContext(),
                        "Tìm và bật 'Kaching' trong danh sách",
                        Toast.LENGTH_LONG
                    ).show()
                }
                .setNegativeButton(getString(R.string.cancel), null)
                .show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
