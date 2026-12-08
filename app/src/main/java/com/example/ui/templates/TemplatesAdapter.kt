package com.example.ui.templates

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.R
import com.example.data.local.entity.TemplateWithItems
import com.example.databinding.ItemTemplateCardBinding

class TemplatesAdapter(
  private val onUseTemplate: (TemplateWithItems) -> Unit,
  private val onDeleteTemplate: (TemplateWithItems) -> Unit
) : ListAdapter<TemplateWithItems, TemplatesAdapter.TemplateViewHolder>(DiffCallback) {

  override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TemplateViewHolder {
    val binding = ItemTemplateCardBinding.inflate(
      LayoutInflater.from(parent.context),
      parent,
      false
    )
    return TemplateViewHolder(binding)
  }

  override fun onBindViewHolder(holder: TemplateViewHolder, position: Int) {
    holder.bind(getItem(position))
  }

  inner class TemplateViewHolder(
    private val binding: ItemTemplateCardBinding
  ) : RecyclerView.ViewHolder(binding.root) {

    fun bind(entry: TemplateWithItems) {
      val context = binding.root.context
      val template = entry.template

      binding.tvTemplateBadge.setText(
        if (template.isBuiltIn) R.string.badge_built_in else R.string.badge_custom
      )
      binding.tvTemplateCount.text = context.getString(
        R.string.template_items_count,
        entry.items.size
      )
      binding.tvTemplateName.text = template.name

      if (template.description.isBlank()) {
        binding.tvTemplateDesc.visibility = View.GONE
      } else {
        binding.tvTemplateDesc.visibility = View.VISIBLE
        binding.tvTemplateDesc.text = template.description
      }

      binding.tvTemplatePreview.text = entry.items.joinToString(" • ") { it.name }

      binding.btnDeleteTemplate.visibility = if (template.isBuiltIn) View.GONE else View.VISIBLE
      binding.btnDeleteTemplate.setOnClickListener { onDeleteTemplate(entry) }
      binding.btnUseTemplate.setOnClickListener { onUseTemplate(entry) }
    }
  }

  private object DiffCallback : DiffUtil.ItemCallback<TemplateWithItems>() {
    override fun areItemsTheSame(oldItem: TemplateWithItems, newItem: TemplateWithItems): Boolean =
      oldItem.template.id == newItem.template.id

    override fun areContentsTheSame(oldItem: TemplateWithItems, newItem: TemplateWithItems): Boolean =
      oldItem == newItem
  }
}
