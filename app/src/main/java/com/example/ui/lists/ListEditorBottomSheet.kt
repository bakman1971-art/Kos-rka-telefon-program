package com.example.ui.lists

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.FrameLayout
import com.example.R
import com.example.data.model.ShoppingDefaults
import com.example.databinding.BottomSheetListEditorBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class ListEditorBottomSheet : BottomSheetDialogFragment() {

  private var _binding: BottomSheetListEditorBinding? = null
  private val binding get() = _binding!!

  private var selectedColor: String = ShoppingDefaults.listColors.first()
  private val swatchViews = mutableListOf<Pair<String, View>>()

  var onSave: ((name: String, storeOrOccasion: String, colorTag: String) -> Unit)? = null

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View {
    _binding = BottomSheetListEditorBinding.inflate(inflater, container, false)
    return binding.root
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)

    val initialName = arguments?.getString(ARG_NAME).orEmpty()
    val initialStore = arguments?.getString(ARG_STORE).orEmpty()
    val initialColor = arguments?.getString(ARG_COLOR) ?: ShoppingDefaults.listColors.first()
    val isEditing = arguments?.getBoolean(ARG_IS_EDIT, false) == true

    selectedColor = initialColor
    binding.tvSheetTitle.setText(
      if (isEditing) R.string.editor_edit_list_title else R.string.editor_new_list_title
    )
    binding.etListName.setText(initialName)

    val storeAdapter = ArrayAdapter(
      requireContext(),
      android.R.layout.simple_dropdown_item_1line,
      ShoppingDefaults.storePresets
    )
    binding.actvStoreOccasion.setAdapter(storeAdapter)
    binding.actvStoreOccasion.setText(
      initialStore.ifBlank { ShoppingDefaults.storePresets.first() },
      false
    )

    buildColorSwatches()

    binding.btnCancelList.setOnClickListener { dismiss() }
    binding.btnSaveList.setOnClickListener {
      val name = binding.etListName.text?.toString()?.trim().orEmpty()
      if (name.isEmpty()) {
        binding.tilListName.error = getString(R.string.error_list_name_required)
        return@setOnClickListener
      }
      binding.tilListName.error = null
      val store = binding.actvStoreOccasion.text?.toString()?.trim().orEmpty()
        .ifBlank { ShoppingDefaults.storePresets.first() }
      onSave?.invoke(name, store, selectedColor)
      dismiss()
    }
  }

  private fun buildColorSwatches() {
    val density = resources.displayMetrics.density
    val touchSize = (48 * density).toInt()
    val dotSize = (32 * density).toInt()
    val margin = (4 * density).toInt()

    binding.colorSwatchRow.removeAllViews()
    swatchViews.clear()

    ShoppingDefaults.listColors.forEach { hex ->
      val wrapper = FrameLayout(requireContext()).apply {
        layoutParams = ViewGroup.MarginLayoutParams(touchSize, touchSize).apply {
          marginEnd = margin
        }
        isClickable = true
        isFocusable = true
        contentDescription = "${getString(R.string.label_color_tag)} $hex"
      }
      val dot = View(requireContext()).apply {
        layoutParams = FrameLayout.LayoutParams(dotSize, dotSize).apply {
          gravity = android.view.Gravity.CENTER
        }
      }
      wrapper.addView(dot)
      wrapper.setOnClickListener {
        selectedColor = hex
        refreshSwatchSelection()
      }
      binding.colorSwatchRow.addView(wrapper)
      swatchViews.add(hex to dot)
    }
    refreshSwatchSelection()
  }

  private fun refreshSwatchSelection() {
    val density = resources.displayMetrics.density
    val selectedStroke = (3 * density).toInt()
    val unselectedStroke = (1 * density).toInt()
    swatchViews.forEach { (hex, dot) ->
      val isSelected = hex == selectedColor
      val drawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(Color.parseColor(hex))
        setStroke(
          if (isSelected) selectedStroke else unselectedStroke,
          if (isSelected) requireContext().getColor(R.color.md_theme_onSurface)
          else requireContext().getColor(R.color.md_theme_outlineVariant)
        )
      }
      dot.background = drawable
      dot.scaleX = if (isSelected) 1.12f else 1.0f
      dot.scaleY = if (isSelected) 1.12f else 1.0f
    }
  }

  override fun onDestroyView() {
    super.onDestroyView()
    _binding = null
  }

  companion object {
    private const val ARG_NAME = "arg_name"
    private const val ARG_STORE = "arg_store"
    private const val ARG_COLOR = "arg_color"
    private const val ARG_IS_EDIT = "arg_is_edit"

    fun newInstance(
      name: String = "",
      storeOrOccasion: String = "",
      colorTag: String = ShoppingDefaults.listColors.first(),
      isEditing: Boolean = false
    ): ListEditorBottomSheet = ListEditorBottomSheet().apply {
      arguments = Bundle().apply {
        putString(ARG_NAME, name)
        putString(ARG_STORE, storeOrOccasion)
        putString(ARG_COLOR, colorTag)
        putBoolean(ARG_IS_EDIT, isEditing)
      }
    }
  }
}
