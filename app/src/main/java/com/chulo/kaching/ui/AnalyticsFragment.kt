package com.chulo.kaching.ui

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.core.content.ContextCompat
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.R
import com.chulo.kaching.adapters.CategoryBreakdownAdapter
import com.chulo.kaching.databinding.FragmentAnalyticsBinding
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

/**
 * Analytics Fragment - Shows spending breakdown with pie chart and category list.
 */
class AnalyticsFragment : Fragment() {
    
    private var _binding: FragmentAnalyticsBinding? = null
    private val binding get() = _binding!!
    
    private val viewModel: AnalyticsViewModel by viewModels {
        AnalyticsViewModelFactory((requireActivity().application as KachingApplication).repository)
    }
    
    private lateinit var categoryAdapter: CategoryBreakdownAdapter
    
    // Candy chart colors from React design
    // Kawaii chart colors (Pink, Blue, Yellow, Purple)
    private val chartColors by lazy {
        listOf(
            ContextCompat.getColor(requireContext(), R.color.chart_pink),
            ContextCompat.getColor(requireContext(), R.color.chart_blue),
            ContextCompat.getColor(requireContext(), R.color.chart_yellow),
            ContextCompat.getColor(requireContext(), R.color.lavender)
        )
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAnalyticsBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupPieChart()
        setupRecyclerView()
        setupPeriodToggle()
        observeData()
    }

    private val calendar = java.util.Calendar.getInstance()
    private var customStartDate: Long? = null
    private var customEndDate: Long? = null
    // Use the PeriodMode from the BottomSheet
    private var currentMode = DateFilterBottomSheet.PeriodMode.MONTH 

    private fun setupPeriodToggle() {
        updateDateDisplay() // Initial display

        // Open Bottom Sheet when clicking the date navigator
        binding.layoutDateNavigator.setOnClickListener {
            val bottomSheet = DateFilterBottomSheet(currentMode) { newMode ->
                if (currentMode != newMode) {
                    calendar.time = java.util.Date() // Reset to today on mode change
                }
                currentMode = newMode
                
                if (currentMode == DateFilterBottomSheet.PeriodMode.CUSTOM) {
                     // If entering custom mode, show range picker
                     // Small delay to let bottom sheet close smoothly
                     binding.root.postDelayed({ showDatePicker() }, 300)
                }
                
                updateDateDisplay()
            }
            bottomSheet.show(parentFragmentManager, DateFilterBottomSheet.TAG)
        }
        
        // Navigation buttons (Keep logic similar but use new enum type)
        binding.btnPrevDate.setOnClickListener { 
            if (currentMode == DateFilterBottomSheet.PeriodMode.CUSTOM) return@setOnClickListener 
            
            when (currentMode) {
                DateFilterBottomSheet.PeriodMode.DAY -> calendar.add(java.util.Calendar.DAY_OF_YEAR, -1)
                DateFilterBottomSheet.PeriodMode.WEEK -> calendar.add(java.util.Calendar.WEEK_OF_YEAR, -1)
                DateFilterBottomSheet.PeriodMode.MONTH -> calendar.add(java.util.Calendar.MONTH, -1)
                DateFilterBottomSheet.PeriodMode.YEAR -> calendar.add(java.util.Calendar.YEAR, -1)
                else -> {}
            }
            updateDateDisplay()
        }

        binding.btnNextDate.setOnClickListener { 
            if (currentMode == DateFilterBottomSheet.PeriodMode.CUSTOM) return@setOnClickListener
            
            when (currentMode) {
                DateFilterBottomSheet.PeriodMode.DAY -> calendar.add(java.util.Calendar.DAY_OF_YEAR, 1)
                DateFilterBottomSheet.PeriodMode.WEEK -> calendar.add(java.util.Calendar.WEEK_OF_YEAR, 1)
                DateFilterBottomSheet.PeriodMode.MONTH -> calendar.add(java.util.Calendar.MONTH, 1)
                DateFilterBottomSheet.PeriodMode.YEAR -> calendar.add(java.util.Calendar.YEAR, 1)
                else -> {}
            }
            updateDateDisplay()
        }
    }
    
    private fun showDatePicker() {
        if (currentMode == DateFilterBottomSheet.PeriodMode.CUSTOM) {
            // Range Picker
            val dateRangePicker = com.google.android.material.datepicker.MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText("Select Date Range")
                .setTheme(R.style.ThemeOverlay_App_DatePicker)
                .setSelection(
                    androidx.core.util.Pair(
                        customStartDate ?: com.google.android.material.datepicker.MaterialDatePicker.todayInUtcMilliseconds(),
                        customEndDate ?: com.google.android.material.datepicker.MaterialDatePicker.todayInUtcMilliseconds()
                    )
                )
                .build()

            dateRangePicker.addOnPositiveButtonClickListener { selection ->
                customStartDate = selection.first
                customEndDate = selection.second
                updateDateDisplay()
            }
            dateRangePicker.show(parentFragmentManager, "RANGE_PICKER")
            
        } else {
            // Single Date Picker (for Day/Week/Month assumption logic or just Day)
            val datePicker = com.google.android.material.datepicker.MaterialDatePicker.Builder.datePicker()
                .setTitleText("Select Date")
                .setSelection(calendar.timeInMillis)
                .setTheme(R.style.ThemeOverlay_App_DatePicker)
                .build()

            datePicker.addOnPositiveButtonClickListener { selection ->
                calendar.timeInMillis = selection
                updateDateDisplay()
            }
            datePicker.show(parentFragmentManager, "DATE_PICKER")
        }
    }

    private fun updateDateDisplay() {
        val dateText = binding.tvCurrentDateRange
        val reportType = binding.tvReportType
        
        androidx.transition.TransitionManager.beginDelayedTransition(binding.root as ViewGroup)

        when (currentMode) {
            DateFilterBottomSheet.PeriodMode.DAY -> {
                val format = java.text.SimpleDateFormat("EEEE, d MMM yyyy", Locale.getDefault())
                dateText.text = format.format(calendar.time)
                reportType.text = "DAILY REPORT"
            }
            DateFilterBottomSheet.PeriodMode.WEEK -> {
                val tempCal = calendar.clone() as java.util.Calendar
                tempCal.firstDayOfWeek = java.util.Calendar.MONDAY
                tempCal.set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.MONDAY)
                
                val startFormat = java.text.SimpleDateFormat("d MMM", Locale.getDefault())
                val startDate = startFormat.format(tempCal.time)
                
                tempCal.add(java.util.Calendar.DAY_OF_WEEK, 6)
                val endFormat = java.text.SimpleDateFormat("d MMM yyyy", Locale.getDefault())
                val endDate = endFormat.format(tempCal.time)
                
                dateText.text = "$startDate - $endDate"
                reportType.text = "WEEKLY REPORT"
            }
            DateFilterBottomSheet.PeriodMode.MONTH -> {
                val format = java.text.SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                dateText.text = format.format(calendar.time)
                reportType.text = "MONTHLY REPORT"
            }
            DateFilterBottomSheet.PeriodMode.YEAR -> {
                val format = java.text.SimpleDateFormat("yyyy", Locale.getDefault())
                dateText.text = format.format(calendar.time)
                reportType.text = "YEARLY REPORT"
            }
            DateFilterBottomSheet.PeriodMode.CUSTOM -> {
                if (customStartDate != null && customEndDate != null) {
                    val format = java.text.SimpleDateFormat("d MMM yyyy", Locale.getDefault())
                    val startStr = format.format(customStartDate)
                    val endStr = format.format(customEndDate)
                    dateText.text = "$startStr - $endStr"
                    reportType.text = "CUSTOM REPORT"
                } else {
                    dateText.text = "Select Range"
                    reportType.text = "CUSTOM REPORT"
                }
            }
        }
    }
    
    private fun setupPieChart() {
        binding.pieChart.apply {
            setUsePercentValues(true)
            description.isEnabled = false
            legend.isEnabled = false
            isDrawHoleEnabled = true
            holeRadius = 70f
            transparentCircleRadius = 0f
            setHoleColor(Color.WHITE)
            setDrawEntryLabels(false)
            setTouchEnabled(true)
            animateY(1000)
        }
    }
    
    private fun setupRecyclerView() {
        categoryAdapter = CategoryBreakdownAdapter()
        binding.rvCategories.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = categoryAdapter
        }
    }
    
    private fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.monthlySpending.collectLatest { spending ->
                binding.tvTotalAmount.text = formatCurrency(spending)
            }
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.categoryTotals.collectLatest { categories ->
                // Update pie chart
                val entries = categories.mapIndexed { index, category ->
                    PieEntry(category.total.toFloat(), category.category)
                }
                
                val dataSet = PieDataSet(entries, "Spending").apply {
                    colors = chartColors
                    setDrawValues(false)
                    sliceSpace = 0f // No space for simpler look
                }
                
                binding.pieChart.data = PieData(dataSet)
                binding.pieChart.invalidate()
                
                // Update category list
                categoryAdapter.submitList(categories)
                
                // Update legend percentages
                val total = categories.sumOf { it.total }.toFloat()
                // Legend is now static or updated via adapter if complex, but simple static for now as per design
                if (total > 0) {
                     // Percentage views removed from UI to match clean design
                }
            }
        }
    }
    
    private fun formatCurrency(amount: Long): String {
        val format = java.text.DecimalFormat("#,###")
        return "${format.format(amount)}đ"
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
