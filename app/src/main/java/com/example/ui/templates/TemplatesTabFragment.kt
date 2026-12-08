package com.example.ui.templates

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.KosarkaApplication
import com.example.MainActivity
import com.example.R
import com.example.data.local.entity.TemplateWithItems
import com.example.databinding.FragmentTemplatesTabBinding
import com.example.ui.common.SimpleViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class TemplatesTabFragment : Fragment() {

  private var _binding: FragmentTemplatesTabBinding? = null
  private val binding get() = _binding!!

  private val viewModel: TemplatesViewModel by viewModels(
    ownerProducer = { requireParentFragment() }
  ) {
    val app = requireActivity().application as KosarkaApplication
    SimpleViewModelFactory { TemplatesViewModel(app.templateRepository, app.shoppingRepository) }
  }

  private lateinit var adapter: TemplatesAdapter

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View {
    _binding = FragmentTemplatesTabBinding.inflate(inflater, container, false)
    return binding.root
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)

    adapter = TemplatesAdapter(
      onUseTemplate = { template -> showApplyTemplateDialog(template) },
      onDeleteTemplate = { template -> viewModel.deleteTemplate(template.template.id) }
    )

    binding.rvTemplates.layoutManager = LinearLayoutManager(requireContext())
    binding.rvTemplates.adapter = adapter

    binding.fabNewTemplate.setOnClickListener {
      TemplateEditorBottomSheet().apply {
        onSaveTemplate = { name, desc, items ->
          viewModel.createCustomTemplate(name, desc, items)
        }
      }.show(childFragmentManager, "new_template")
    }

    viewLifecycleOwner.lifecycleScope.launch {
      viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.templates.collect { templates ->
          adapter.submitList(templates)
        }
      }
    }
  }

  private fun showApplyTemplateDialog(template: TemplateWithItems) {
    val existingLists = viewModel.availableLists.value
    val options = mutableListOf(getString(R.string.option_new_list_from_template))
    existingLists.forEach { stats ->
      options.add("${getString(R.string.option_append_to_list)} ${stats.list.name}")
    }

    MaterialAlertDialogBuilder(requireContext())
      .setTitle(R.string.choose_target_title)
      .setItems(options.toTypedArray()) { _, which ->
        if (which == 0) {
          viewModel.applyTemplateToNewList(template) { listId, listName ->
            Snackbar.make(
              binding.root,
              getString(R.string.msg_template_applied_new, listName),
              Snackbar.LENGTH_SHORT
            ).show()
            (activity as? MainActivity)?.openListDetail(listId, listName)
          }
        } else {
          val targetList = existingLists[which - 1].list
          viewModel.applyTemplateToExistingList(template.template.id, targetList.id) {
            Snackbar.make(
              binding.root,
              getString(R.string.msg_added_to_list, targetList.name),
              Snackbar.LENGTH_SHORT
            ).show()
          }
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
