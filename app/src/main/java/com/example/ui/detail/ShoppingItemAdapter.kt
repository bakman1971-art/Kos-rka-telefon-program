package com.example.ui.detail

import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.R
import com.example.data.local.entity.ShoppingItemEntity
import com.example.databinding.ItemSectionHeaderBinding
import com.example.databinding.ItemShoppingItemBinding
import com.example.ui.common.Formatters

class ShoppingItemAdapter(
  private val onToggleChecked: (ShoppingItemEntity, Boolean) -> Unit,
  private val onEditItem: (ShoppingItemEntity) -> Unit
) : ListAdapter<ListDetailRow, RecyclerView.ViewHolder>(DiffCallback) {

  override fun getItemViewType(position: Int): Int = when (getItem(position)) {
    is ListDetailRow.SectionHeader -> TYPE_HEADER
    is ListDetailRow.ItemRow -> TYPE_ITEM
  }

  override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
    val inflater = LayoutInflater.from(parent.context)
    return when (viewType) {
      TYPE_HEADER -> HeaderViewHolder(
        ItemSectionHeaderBinding.inflate(inflater, parent, false)
      )
      else -> ItemViewHolder(
        ItemShoppingItemBinding.inflate(inflater, parent, false)
      )
    }
  }

  override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
    when (val row = getItem(position)) {
      is ListDetailRow.SectionHeader -> (holder as HeaderViewHolder).bind(row)
      is ListDetailRow.ItemRow -> (holder as ItemViewHolder).bind(row.item)
    }
  }

  fun getItemAtOrNull(position: Int): ShoppingItemEntity? {
    if (position !in 0 until itemCount) return null
    return (getItem(position) as? ListDetailRow.ItemRow)?.item
  }

  inner class HeaderViewHolder(
    private val binding: ItemSectionHeaderBinding
  ) : RecyclerView.ViewHolder(binding.root) {
    fun bind(header: ListDetailRow.SectionHeader) {
      val resId = if (header.isCheckedSection) {
        R.string.section_in_basket
      } else {
        R.string.section_to_buy
      }
      binding.tvSectionTitle.text = binding.root.context.getString(resId, header.count)
    }
  }

  inner class ItemViewHolder(
    private val binding: ItemShoppingItemBinding
  ) : RecyclerView.ViewHolder(binding.root) {

    fun bind(item: ShoppingItemEntity) {
      val context = binding.root.context

      binding.checkboxItem.setOnCheckedChangeListener(null)
      binding.checkboxItem.isChecked = item.isChecked
      binding.checkboxItem.setOnCheckedChangeListener { _, isChecked ->
        onToggleChecked(item, isChecked)
      }

      binding.tvItemName.text = item.name
      if (item.isChecked) {
        binding.tvItemName.paintFlags =
          binding.tvItemName.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        binding.cardItem.alpha = 0.65f
      } else {
        binding.tvItemName.paintFlags =
          binding.tvItemName.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
        binding.cardItem.alpha = 1.0f
      }

      binding.tvItemQuantity.text = Formatters.formatQuantityWithUnit(item.quantity, item.unit)

      binding.tvItemCategory.text = context.getString(item.category.labelRes)
      val badgeBg = ContextCompat.getColor(context, item.category.badgeBgRes)
      val badgeFg = ContextCompat.getColor(context, item.category.badgeTextRes)
      val pillDrawable = (binding.tvItemCategory.background?.mutate() as? GradientDrawable)
        ?: GradientDrawable().apply {
          shape = GradientDrawable.RECTANGLE
          cornerRadius = 100f
        }
      pillDrawable.setColor(badgeBg)
      binding.tvItemCategory.background = pillDrawable
      binding.tvItemCategory.setTextColor(badgeFg)

      if (item.note.isBlank()) {
        binding.tvItemNote.visibility = View.GONE
      } else {
        binding.tvItemNote.visibility = View.VISIBLE
        binding.tvItemNote.text = item.note
      }

      binding.cardItem.setOnClickListener { onEditItem(item) }
      binding.btnEditItem.setOnClickListener { onEditItem(item) }
    }
  }

  private object DiffCallback : DiffUtil.ItemCallback<ListDetailRow>() {
    override fun areItemsTheSame(oldItem: ListDetailRow, newItem: ListDetailRow): Boolean =
      when {
        oldItem is ListDetailRow.SectionHeader && newItem is ListDetailRow.SectionHeader ->
          oldItem.isCheckedSection == newItem.isCheckedSection
        oldItem is ListDetailRow.ItemRow && newItem is ListDetailRow.ItemRow ->
          oldItem.item.id == newItem.item.id
        else -> false
      }

    override fun areContentsTheSame(oldItem: ListDetailRow, newItem: ListDetailRow): Boolean =
      oldItem == newItem
  }

  companion object {
    private const val TYPE_HEADER = 0
    private const val TYPE_ITEM = 1
  }
}
