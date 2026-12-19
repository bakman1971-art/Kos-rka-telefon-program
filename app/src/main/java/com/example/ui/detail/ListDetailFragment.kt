package com.example.ui.detail

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.KosarkaApplication
import com.example.MainActivity
import com.example.R
import com.example.data.local.entity.ShoppingItemEntity
import com.example.data.model.ItemCategory
import com.example.databinding.FragmentListDetailBinding
import com.example.ui.common.Formatters
import com.example.ui.common.SimpleViewModelFactory
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class ListDetailFragment : Fragment() {

  private var _binding: FragmentListDetailBinding? = null
  private val binding get() = _binding!!

  private val listId: Long by lazy {
    requireArguments().getLong(ARG_LIST_ID)
  }

  private val viewModel: ListDetailViewModel by viewModels {
    val app = requireActivity().application as KosarkaApplication
    SimpleViewModelFactory {
      ListDetailViewModel(listId, app.shoppingRepository, app.templateRepository)
    }
  }

  private lateinit var adapter: ShoppingItemAdapter

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View {
    _binding = FragmentListDetailBinding.inflate(inflater, container, false)
    return binding.root
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)

    adapter = ShoppingItemAdapter(
      onToggleChecked = { item, checked -> viewModel.toggleChecked(item, checked) },
      onEditItem = { item -> openEditItemSheet(item) }
    )

    binding.rvItems.layoutManager = LinearLayoutManager(requireContext())
    binding.rvItems.adapter = adapter
    attachSwipeToDelete()

    setupCategoryFilterChips()

    binding.etSearchItems.doAfterTextChanged { editable ->
      viewModel.setSearchQuery(editable?.toString().orEmpty())
    }

    binding.fabAddItem.setOnClickListener {
      ItemEditorBottomSheet.newInstance().apply {
        setFrequentItems(viewModel.frequentSuggestions.value)
        onSave = { name, qty, unit, category, note ->
          viewModel.addItem(name, qty, unit, category, note)
        }
      }.show(childFragmentManager, "add_item")
    }

    viewLifecycleOwner.lifecycleScope.launch {
      viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.uiState.collect { state ->
          state.list?.let { list ->
            (activity as? MainActivity)?.updateDetailTitle(list.name)
            binding.tvDetailStore.text = list.storeOrOccasion
            binding.progressDetail.setIndicatorColor(Formatters.parseColorSafe(list.colorTag))
          }

          if (state.totalCount == 0) {
            binding.tvDetailProgress.text = getString(R.string.list_empty_items)
            binding.progressDetail.max = 1
            binding.progressDetail.progress = 0
          } else {
            binding.tvDetailProgress.text = getString(
              R.string.list_progress_format,
              state.checkedCount,
              state.totalCount
            )
            binding.progressDetail.max = state.totalCount
            binding.progressDetail.progress = state.checkedCount
          }

          adapter.submitList(state.rows)
          val isEmpty = state.rows.isEmpty()
          binding.emptyStateItems.visibility = if (isEmpty) View.VISIBLE else View.GONE
          binding.rvItems.visibility = if (isEmpty) View.GONE else View.VISIBLE
        }
      }
    }
  }

  private fun setupCategoryFilterChips() {
    binding.chipGroupCategories.removeAllViews()
    val allChip = Chip(requireContext()).apply {
      id = View.generateViewId()
      text = getString(R.string.filter_all)
      isCheckable = true
      isChecked = true
      setOnClickListener { viewModel.setCategoryFilter(null) }
    }
    binding.chipGroupCategories.addView(allChip)

    ItemCategory.entries.forEach { category ->
      val chip = Chip(requireContext()).apply {
        id = View.generateViewId()
        text = getString(category.labelRes)
        isCheckable = true
        setOnClickListener { viewModel.setCategoryFilter(category) }
      }
      binding.chipGroupCategories.addView(chip)
    }
  }

  private fun attachSwipeToDelete() {
    val callback = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
      override fun getSwipeDirs(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder
      ): Int {
        return if (viewHolder is ShoppingItemAdapter.ItemViewHolder) {
          super.getSwipeDirs(recyclerView, viewHolder)
        } else {
          0
        }
      }

      override fun onMove(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder
      ): Boolean = false

      override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
        val item = adapter.getItemAtOrNull(viewHolder.bindingAdapterPosition) ?: return
        viewModel.deleteItem(item)
        Snackbar.make(
          binding.root,
          getString(R.string.snackbar_item_deleted, item.name),
          Snackbar.LENGTH_LONG
        ).setAction(R.string.snackbar_undo) {
          viewModel.restoreItem(item)
        }.show()
      }
    }
    ItemTouchHelper(callback).attachToRecyclerView(binding.rvItems)
  }

  private fun openEditItemSheet(item: ShoppingItemEntity) {
    ItemEditorBottomSheet.newInstance(
      isEditing = true,
      name = item.name,
      quantity = item.quantity,
      unit = item.unit,
      category = item.category,
      note = item.note
    ).apply {
      setFrequentItems(viewModel.frequentSuggestions.value)
      onSave = { name, qty, unit, category, note ->
        viewModel.updateItem(
          item.copy(
            name = name,
            quantity = qty,
            unit = unit,
            category = category,
            note = note
          )
        )
      }
      onDelete = {
        viewModel.deleteItem(item)
        Snackbar.make(
          binding.root,
          getString(R.string.snackbar_item_deleted, item.name),
          Snackbar.LENGTH_LONG
        ).setAction(R.string.snackbar_undo) {
          viewModel.restoreItem(item)
        }.show()
      }
    }.show(childFragmentManager, "edit_item")
  }

  fun onToolbarMenuAction(itemId: Int): Boolean {
    return when (itemId) {
      R.id.action_share_list -> {
        shareList()
        true
      }
      R.id.action_clear_checked -> {
        viewModel.clearCheckedItems()
        Snackbar.make(binding.root, R.string.msg_checked_cleared, Snackbar.LENGTH_SHORT).show()
        true
      }
      R.id.action_uncheck_all -> {
        viewModel.uncheckAllItems()
        true
      }
      R.id.action_save_as_template -> {
        val currentList = viewModel.uiState.value.list
        viewModel.saveAsTemplate(
          templateName = currentList?.name ?: getString(R.string.app_name),
          description = currentList?.storeOrOccasion.orEmpty()
        )
        Snackbar.make(binding.root, R.string.msg_template_saved, Snackbar.LENGTH_SHORT).show()
        true
      }
      else -> false
    }
  }

  private fun shareList() {
    val state = viewModel.uiState.value
    val items = state.allItems.filter { !it.isChecked }
    if (items.isEmpty()) {
      Snackbar.make(binding.root, R.string.msg_list_empty_share, Snackbar.LENGTH_SHORT).show()
      return
    }
    val listName = state.list?.name ?: getString(R.string.app_name)
    val text = buildString {
      appendLine(listName)
      state.list?.storeOrOccasion?.takeIf { it.isNotBlank() }?.let { appendLine(it) }
      appendLine()
      items.forEach { item ->
        append("- ")
        append(item.name)
        append(" (")
        append(Formatters.formatQuantityWithUnit(item.quantity, item.unit))
        append(")")
        if (item.note.isNotBlank()) append(" – ").append(item.note)
        appendLine()
      }
    }.trim()
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, listName)
      putExtra(Intent.EXTRA_TEXT, text)
    }
    startActivity(Intent.createChooser(intent, getString(R.string.share_list_chooser)))
  }

  override fun onDestroyView() {
    super.onDestroyView()
    _binding = null
  }

  companion object {
    private const val ARG_LIST_ID = "arg_list_id"

    fun newInstance(listId: Long): ListDetailFragment = ListDetailFragment().apply {
      arguments = Bundle().apply {
        putLong(ARG_LIST_ID, listId)
      }
    }
  }
}
