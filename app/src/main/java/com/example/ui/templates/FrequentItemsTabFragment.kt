package com.example.ui.templates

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
import com.example.R
import com.example.data.local.entity.FrequentItemEntity
import com.example.databinding.FragmentFrequentItemsTabBinding
import com.example.ui.common.SimpleViewModelFactory
import com.example.ui.detail.ItemEditorBottomSheet
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class FrequentItemsTabFragment : Fragment() {

  private var _binding: FragmentFrequentItemsTabBinding? = null
  private val binding get() = _binding!!

  private val viewModel: TemplatesViewModel by viewModels(
    ownerProducer = { requireParentFragment() }
  ) {
    val app = requireActivity().application as KosarkaApplication
    SimpleViewModelFactory { TemplatesViewModel(app.templateRepository, app.shoppingRepository) }
  }

  private lateinit var adapter: FrequentItemsAdapter

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View {
    _binding = FragmentFrequentItemsTabBinding.inflate(inflater, container, false)
    return binding.root
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)

    adapter = FrequentItemsAdapter(
      onQuickAdd = { item -> showTargetListDialog(item) },
      onDelete = { item -> viewModel.deleteFrequentItem(item.id) }
    )

    binding.rvFrequentItems.layoutManager = LinearLayoutManager(requireContext())
    binding.rvFrequentItems.adapter = adapter

    binding.etSearchFrequent.doAfterTextChanged { editable ->
      viewModel.setFrequentSearchQuery(editable?.toString().orEmpty())
    }

    binding.fabNewFrequent.setOnClickListener {
      ItemEditorBottomSheet.newInstance(isFrequentOnly = true).apply {
        onSave = { name, qty, unit, category, _ ->
          viewModel.addOrUpdateFrequentItem(name, qty, unit, category)
        }
      }.show(childFragmentManager, "new_frequent_item")
    }

    viewLifecycleOwner.lifecycleScope.launch {
      viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.frequentItems.collect { items ->
          adapter.submitList(items)
        }
      }
    }
  }

  private fun showTargetListDialog(item: FrequentItemEntity) {
    val lists = viewModel.availableLists.value
    if (lists.isEmpty()) {
      Snackbar.make(binding.root, R.string.no_lists_yet_msg, Snackbar.LENGTH_SHORT).show()
      return
    }
    if (lists.size == 1) {
      val singleList = lists.first().list
      viewModel.addFrequentItemToList(item, singleList.id) {
        Snackbar.make(
          binding.root,
          getString(R.string.msg_added_to_list, singleList.name),
          Snackbar.LENGTH_SHORT
        ).show()
      }
      return
    }

    val listNames = lists.map { "${it.list.name} (${it.list.storeOrOccasion})" }.toTypedArray()
    MaterialAlertDialogBuilder(requireContext())
      .setTitle(R.string.choose_list_for_item_title)
      .setItems(listNames) { _, which ->
        val target = lists[which].list
        viewModel.addFrequentItemToList(item, target.id) {
          Snackbar.make(
            binding.root,
            getString(R.string.msg_added_to_list, target.name),
            Snackbar.LENGTH_SHORT
          ).show()
        }
      }
      .setNegativeButton(R.string.btn_cancel, null)
      .show()
  }

  override fun onDestroyView() {
    super.onDestroyView()
    _binding = null
  }
}
