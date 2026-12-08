package com.example.ui.detail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import com.example.R
import com.example.data.local.entity.FrequentItemEntity
import com.example.data.model.ItemCategory
import com.example.data.model.ShoppingDefaults
import com.example.databinding.BottomSheetItemEditorBinding
import com.example.ui.common.Formatters
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.chip.Chip
import kotlin.math.max

class ItemEditorBottomSheet : BottomSheetDialogFragment() {

  private var _binding: BottomSheetItemEditorBinding? = null
  private val binding get() = _binding!!

  private var selectedUnit: String = "db"
  private var selectedCategory: ItemCategory = ItemCategory.OTHER
  private var frequentItems: List<FrequentItemEntity> = emptyList()

  var onSave: ((name: String, quantity: Double, unit: String, category: ItemCategory, note: String) -> Unit)? = null
  var onDelete: (() -> Unit)? = null

  fun setFrequentItems(items: List<FrequentItemEntity>) {
    frequentItems = items
    if (_binding != null) {
      updateSuggestions(binding.etItemName.text?.toString().orEmpty())
    }
  }

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View {
    _binding = BottomSheetItemEditorBinding.inflate(inflater, container, false)
    return binding.root
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)

    val isEditing = arguments?.getBoolean(ARG_IS_EDIT, false) == true
    val isFrequentOnly = arguments?.getBoolean(ARG_FREQUENT_ONLY, false) == true
    val initialName = arguments?.getString(ARG_NAME).orEmpty()
    val initialQty = arguments?.getDouble(ARG_QTY, 1.0) ?: 1.0
    selectedUnit = arguments?.getString(ARG_UNIT)?.takeIf { it in ShoppingDefaults.units } ?: "db"
    selectedCategory = arguments?.getString(ARG_CATEGORY)?.let { catName ->
      ItemCategory.entries.firstOrNull { it.name == catName }
    } ?: ItemCategory.OTHER
    val initialNote = arguments?.getString(ARG_NOTE).orEmpty()

    binding.tvItemSheetTitle.setText(
      when {
        isFrequentOnly -> R.string.editor_new_frequent_title
        isEditing -> R.string.editor_edit_item_title
        else -> R.string.editor_new_item_title
      }
    )

    binding.etItemName.setText(initialName)
    binding.etQuantity.setText(Formatters.formatQuantity(initialQty))
    binding.etItemNote.setText(initialNote)
    binding.tilItemNote.visibility = if (isFrequentOnly) View.GONE else View.VISIBLE

    binding.btnDeleteItem.visibility = if (isEditing && onDelete != null) View.VISIBLE else View.GONE
    binding.btnDeleteItem.setOnClickListener {
      onDelete?.invoke()
      dismiss()
    }

    setupUnitChips()
    setupCategoryChips()
    setupQuantityStepper()

    if (!isFrequentOnly) {
      updateSuggestions(initialName)
      binding.etItemName.doAfterTextChanged { editable ->
        updateSuggestions(editable?.toString().orEmpty())
      }
    }

    binding.btnCancelItem.setOnClickListener { dismiss() }
    binding.btnSaveItem.setOnClickListener {
      val name = binding.etItemName.text?.toString()?.trim().orEmpty()
      if (name.isEmpty()) {
        binding.tilItemName.error = getString(R.string.error_item_name_required)
        return@setOnClickListener
      }
      binding.tilItemName.error = null

      val quantity = Formatters.parseQuantityInput(binding.etQuantity.text?.toString().orEmpty())
      if (quantity == null) {
        binding.tilQuantity.error = getString(R.string.error_invalid_quantity)
        return@setOnClickListener
      }
      binding.tilQuantity.error = null

      val note = binding.etItemNote.text?.toString()?.trim().orEmpty()
      onSave?.invoke(name, quantity, selectedUnit, selectedCategory, note)
      dismiss()
    }
  }

  private fun setupUnitChips() {
    binding.chipGroupUnits.removeAllViews()
    ShoppingDefaults.units.forEach { unit ->
      val chip = Chip(requireContext()).apply {
        id = View.generateViewId()
        text = unit
        isCheckable = true
        isChecked = unit == selectedUnit
        setOnClickListener { selectedUnit = unit }
      }
      binding.chipGroupUnits.addView(chip)
    }
  }

  private fun setupCategoryChips() {
    binding.chipGroupItemCategory.removeAllViews()
    ItemCategory.entries.forEach { category ->
      val chip = Chip(requireContext()).apply {
        id = View.generateViewId()
        text = getString(category.labelRes)
        isCheckable = true
        isChecked = category == selectedCategory
        setOnClickListener { selectedCategory = category }
      }
      binding.chipGroupItemCategory.addView(chip)
    }
  }

  private fun setupQuantityStepper() {
    binding.btnQtyMinus.setOnClickListener {
      val current = Formatters.parseQuantityInput(binding.etQuantity.text?.toString().orEmpty()) ?: 1.0
      val step = if (current <= 1.0) 0.5 else 1.0
      val next = max(0.5, current - step)
      binding.etQuantity.setText(Formatters.formatQuantity(next))
    }
    binding.btnQtyPlus.setOnClickListener {
      val current = Formatters.parseQuantityInput(binding.etQuantity.text?.toString().orEmpty()) ?: 0.0
      val step = if (current < 1.0) 0.5 else 1.0
      val next = current + step
      binding.etQuantity.setText(Formatters.formatQuantity(next))
    }
  }

  private fun updateSuggestions(query: String) {
    if (frequentItems.isEmpty()) {
      binding.tvSuggestionsLabel.visibility = View.GONE
      binding.hsvSuggestions.visibility = View.GONE
      return
    }
    val trimmed = query.trim().lowercase()
    val matches = if (trimmed.isEmpty()) {
      frequentItems.take(8)
    } else {
      frequentItems.filter { it.name.lowercase().contains(trimmed) }.take(8)
    }

    if (matches.isEmpty()) {
      binding.tvSuggestionsLabel.visibility = View.GONE
      binding.hsvSuggestions.visibility = View.GONE
      return
    }

    binding.tvSuggestionsLabel.visibility = View.VISIBLE
    binding.hsvSuggestions.visibility = View.VISIBLE
    binding.chipGroupSuggestions.removeAllViews()

    matches.forEach { suggestion ->
      val chip = Chip(requireContext()).apply {
        text = suggestion.name
        setOnClickListener {
          binding.etItemName.setText(suggestion.name)
          binding.etItemName.setSelection(suggestion.name.length)
          binding.etQuantity.setText(Formatters.formatQuantity(suggestion.defaultQuantity))
          selectedUnit = suggestion.defaultUnit
          selectedCategory = suggestion.category
          setupUnitChips()
          setupCategoryChips()
        }
      }
      binding.chipGroupSuggestions.addView(chip)
    }
  }

  override fun onDestroyView() {
    super.onDestroyView()
    _binding = null
  }

  companion object {
    private const val ARG_IS_EDIT = "arg_is_edit"
    private const val ARG_FREQUENT_ONLY = "arg_frequent_only"
    private const val ARG_NAME = "arg_name"
    private const val ARG_QTY = "arg_qty"
    private const val ARG_UNIT = "arg_unit"
    private const val ARG_CATEGORY = "arg_category"
    private const val ARG_NOTE = "arg_note"

    fun newInstance(
      isEditing: Boolean = false,
      isFrequentOnly: Boolean = false,
      name: String = "",
      quantity: Double = 1.0,
      unit: String = "db",
      category: ItemCategory = ItemCategory.OTHER,
      note: String = ""
    ): ItemEditorBottomSheet = ItemEditorBottomSheet().apply {
      arguments = Bundle().apply {
        putBoolean(ARG_IS_EDIT, isEditing)
        putBoolean(ARG_FREQUENT_ONLY, isFrequentOnly)
        putString(ARG_NAME, name)
        putDouble(ARG_QTY, quantity)
        putString(ARG_UNIT, unit)
        putString(ARG_CATEGORY, category.name)
        putString(ARG_NOTE, note)
      }
    }
  }
}
