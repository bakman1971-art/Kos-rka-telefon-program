package com.example.ui.lists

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
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.KosarkaApplication
import com.example.MainActivity
import com.example.R
import com.example.data.local.entity.ShoppingListWithStats
import com.example.databinding.FragmentListsBinding
import com.example.ui.common.SimpleViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class ListsFragment : Fragment() {

  private var _binding: FragmentListsBinding? = null
  private val binding get() = _binding!!

  private val viewModel: ListsViewModel by viewModels {
    val app = requireActivity().application as KosarkaApplication
    SimpleViewModelFactory { ListsViewModel(app.shoppingRepository) }
  }

  private lateinit var adapter: ListsAdapter

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View {
    _binding = FragmentListsBinding.inflate(inflater, container, false)
    return binding.root
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)

    adapter = ListsAdapter(
      onListClick = { stats ->
        (activity as? MainActivity)?.openListDetail(stats.list.id, stats.list.name)
      },
      onEditClick = { stats -> openEditSheet(stats) },
      onDuplicateClick = { stats ->
        viewModel.duplicateList(stats.list.id, getString(R.string.duplicate_suffix))
      },
      onSaveAsTemplateClick = { stats ->
        viewModel.saveListAsTemplate(
          listId = stats.list.id,
          templateName = stats.list.name,
          description = stats.list.storeOrOccasion
        )
        Snackbar.make(binding.root, R.string.msg_template_saved, Snackbar.LENGTH_SHORT).show()
      },
      onDeleteClick = { stats -> confirmDeleteList(stats) }
    )

    binding.rvLists.layoutManager = LinearLayoutManager(requireContext())
    binding.rvLists.adapter = adapter

    binding.etSearchLists.doAfterTextChanged { editable ->
      viewModel.setSearchQuery(editable?.toString().orEmpty())
    }

    binding.fabNewList.setOnClickListener {
      ListEditorBottomSheet.newInstance().apply {
        onSave = { name, store, color ->
          viewModel.createList(name, store, color)
        }
      }.show(childFragmentManager, "new_list")
    }

    viewLifecycleOwner.lifecycleScope.launch {
      viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.lists.collect { lists ->
          adapter.submitList(lists)
          val isEmpty = lists.isEmpty()
          binding.emptyStateLists.visibility = if (isEmpty) View.VISIBLE else View.GONE
          binding.rvLists.visibility = if (isEmpty) View.GONE else View.VISIBLE
        }
      }
    }
  }

  private fun openEditSheet(stats: ShoppingListWithStats) {
    val list = stats.list
    ListEditorBottomSheet.newInstance(
      name = list.name,
      storeOrOccasion = list.storeOrOccasion,
      colorTag = list.colorTag,
      isEditing = true
    ).apply {
      onSave = { name, store, color ->
        viewModel.updateList(
          list.copy(name = name, storeOrOccasion = store, colorTag = color)
        )
      }
    }.show(childFragmentManager, "edit_list")
  }

  private fun confirmDeleteList(stats: ShoppingListWithStats) {
    MaterialAlertDialogBuilder(requireContext())
      .setTitle(R.string.confirm_delete_list_title)
      .setMessage(getString(R.string.confirm_delete_list_msg, stats.list.name))
      .setNegativeButton(R.string.btn_cancel, null)
      .setPositiveButton(R.string.btn_delete) { _, _ ->
        viewModel.deleteList(stats.list.id)
      }
      .show()
  }

  override fun onDestroyView() {
    super.onDestroyView()
    _binding = null
  }
}
