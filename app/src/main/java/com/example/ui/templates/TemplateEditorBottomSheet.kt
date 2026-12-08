package com.example.ui.templates

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.example.R
import com.example.data.model.ItemCategory
import com.example.data.model.ShoppingDefaults
import com.example.data.repository.TemplateItemDraft
import com.example.databinding.BottomSheetTemplateEditorBinding
import com.example.databinding.ItemDraftTemplateItemBinding
import com.example.ui.common.Formatters
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.chip.Chip

class TemplateEditorBottomSheet : BottomSheetDialogFragment() {

  private var _binding: BottomSheetTemplateEditorBinding? = null
  private val binding get() = _binding!!

  private val draftItems = mutableListOf<TemplateItemDraft>()
  private var selectedUnit: String = "db"
  private var selectedCategory: ItemCategory = ItemCategory.OTHER

  var onSaveTemplate: ((name: String, description: String, items: List<TemplateItemDraft>) -> Unit)? = null

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View {
    _binding = BottomSheetTemplateEditorBinding.inflate(inflater, container, false)
    return binding.root
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)

    setupUnitChips()
    setupCategoryChips()

    binding.btnAddDraftItem.setOnClickListener {
      val itemName = binding.etDraftItemName.text?.toString()?.trim().orEmpty()
      if (itemName.isEmpty()) {
        binding.tilDraftItemName.error = getString(R.string.error_item_name_required)
        return@setOnClickListener
      }
      binding.tilDraftItemName.error = null
      val qty = Formatters.parseQuantityInput(binding.etDraftQty.text?.toString().orEmpty()) ?: 1.0

      draftItems.add(
        TemplateItemDraft(
          name = itemName,
          quantity = qty,
          unit = selectedUnit,
          category = selectedCategory
        )
      )
      binding.etDraftItemName.setText("")
      binding.etDraftQty.setText("1")
      binding.tvTemplateItemsError.visibility = View.GONE
      renderDraftItems()
    }

    binding.btnCancelTemplate.setOnClickListener { dismiss() }
    binding.btnSaveTemplate.setOnClickListener {
      val name = binding.etTemplateName.text?.toString()?.trim().orEmpty()
      if (name.isEmpty()) {
        binding.tilTemplateName.error = getString(R.string.error_template_name_required)
        return@setOnClickListener
      }
      binding.tilTemplateName.error = null

      if (draftItems.isEmpty()) {
        binding.tvTemplateItemsError.visibility = View.VISIBLE
        return@setOnClickListener
      }

      val desc = binding.etTemplateDesc.text?.toString()?.trim().orEmpty()
      onSaveTemplate?.invoke(name, desc, draftItems.toList())
      dismiss()
    }
  }

  private fun setupUnitChips() {
    binding.chipGroupDraftUnits.removeAllViews()
    ShoppingDefaults.units.forEach { unit ->
      val chip = Chip(requireContext()).apply {
        id = View.generateViewId()
        text = unit
        isCheckable = true
        isChecked = unit == selectedUnit
        setOnClickListener { selectedUnit = unit }
      }
      binding.chipGroupDraftUnits.addView(chip)
    }
  }

  private fun setupCategoryChips() {
    binding.chipGroupDraftCategories.removeAllViews()
    ItemCategory.entries.forEach { category ->
      val chip = Chip(requireContext()).apply {
        id = View.generateViewId()
        text = getString(category.labelRes)
        isCheckable = true
        isChecked = category == selectedCategory
        setOnClickListener { selectedCategory = category }
      }
      binding.chipGroupDraftCategories.addView(chip)
    }
  }

  private fun renderDraftItems() {
    binding.containerDraftItems.removeAllViews()
    val inflater = LayoutInflater.from(requireContext())
    draftItems.forEachIndexed { index, draft ->
      val rowBinding = ItemDraftTemplateItemBinding.inflate(
        inflater,
        binding.containerDraftItems,
        false
      )
      val qtyText = Formatters.formatQuantityWithUnit(draft.quantity, draft.unit)
      val catText = getString(draft.category.labelRes)
      rowBinding.tvDraftItemLabel.text = "• ${draft.name} ($qtyText) – $catText"
      rowBinding.btnRemoveDraftItem.setOnClickListener {
        draftItems.removeAt(index)
        renderDraftItems()
      }
      binding.containerDraftItems.addView(rowBinding.root)
    }
  }

  override fun onDestroyView() {
    super.onDestroyView()
    _binding = null
  }
}
