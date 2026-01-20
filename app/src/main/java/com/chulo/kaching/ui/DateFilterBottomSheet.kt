package com.chulo.kaching.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.chulo.kaching.R
import com.chulo.kaching.databinding.BottomSheetDateFilterBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class DateFilterBottomSheet(
    private val currentMode: PeriodMode,
    private val onFilterSelected: (PeriodMode) -> Unit
) : BottomSheetDialogFragment() {

    private var _binding: BottomSheetDateFilterBinding? = null
    private val binding get() = _binding!!

    enum class PeriodMode {
        DAY, WEEK, MONTH, YEAR, CUSTOM
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetDateFilterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Set initial selection
        when (currentMode) {
            PeriodMode.DAY -> binding.chipDay.isChecked = true
            PeriodMode.WEEK -> binding.chipWeek.isChecked = true
            PeriodMode.MONTH -> binding.chipMonth.isChecked = true
            PeriodMode.YEAR -> binding.chipYear.isChecked = true
            PeriodMode.CUSTOM -> binding.chipCustom.isChecked = true
        }

        binding.btnClose.setOnClickListener {
            dismiss()
        }

        binding.btnApply.setOnClickListener {
            val selectedMode = when (binding.chipGroupMode.checkedChipId) {
                R.id.chip_day -> PeriodMode.DAY
                R.id.chip_week -> PeriodMode.WEEK
                R.id.chip_month -> PeriodMode.MONTH
                R.id.chip_year -> PeriodMode.YEAR
                R.id.chip_custom -> PeriodMode.CUSTOM
                else -> PeriodMode.MONTH // Default
            }
            onFilterSelected(selectedMode)
            dismiss()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "DateFilterBottomSheet"
    }
}
