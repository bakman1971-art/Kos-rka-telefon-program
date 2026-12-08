package com.example.ui.templates

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.R
import com.example.data.local.entity.FrequentItemEntity
import com.example.databinding.ItemFrequentItemBinding
import com.example.ui.common.Formatters

class FrequentItemsAdapter(
  private val onQuickAdd: (FrequentItemEntity) -> Unit,
  private val onDelete: (FrequentItemEntity) -> Unit
) : ListAdapter<FrequentItemEntity, FrequentItemsAdapter.FrequentViewHolder>(DiffCallback) {

  override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FrequentViewHolder {
    val binding = ItemFrequentItemBinding.inflate(
      LayoutInflater.from(parent.context),
      parent,
      false
    )
    return FrequentViewHolder(binding)
  }

  override fun onBindViewHolder(holder: FrequentViewHolder, position: Int) {
    holder.bind(getItem(position))
  }

  inner class FrequentViewHolder(
    private val binding: ItemFrequentItemBinding
  ) : RecyclerView.ViewHolder(binding.root) {

    fun bind(item: FrequentItemEntity) {
      val context = binding.root.context
      binding.tvFrequentName.text = item.name
      binding.tvFrequentQty.text = Formatters.formatQuantityWithUnit(
        item.defaultQuantity,
        item.defaultUnit
      )
      binding.tvFrequentUsage.text = context.getString(
        R.string.frequent_usage_format,
        item.usageCount
      )

      binding.tvFrequentCategory.text = context.getString(item.category.labelRes)
      val badgeBg = ContextCompat.getColor(context, item.category.badgeBgRes)
      val badgeFg = ContextCompat.getColor(context, item.category.badgeTextRes)
      val pillDrawable = (binding.tvFrequentCategory.background?.mutate() as? GradientDrawable)
        ?: GradientDrawable().apply {
          shape = GradientDrawable.RECTANGLE
          cornerRadius = 100f
        }
      pillDrawable.setColor(badgeBg)
      binding.tvFrequentCategory.background = pillDrawable
      binding.tvFrequentCategory.setTextColor(badgeFg)

      binding.btnQuickAddFrequent.setOnClickListener { onQuickAdd(item) }
      binding.btnDeleteFrequent.setOnClickListener { onDelete(item) }
    }
  }

  private object DiffCallback : DiffUtil.ItemCallback<FrequentItemEntity>() {
    override fun areItemsTheSame(
      oldItem: FrequentItemEntity,
      newItem: FrequentItemEntity
    ): Boolean = oldItem.id == newItem.id

    override fun areContentsTheSame(
      oldItem: FrequentItemEntity,
      newItem: FrequentItemEntity
    ): Boolean = oldItem == newItem
  }
}
