package com.example.ui.lists

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.PopupMenu
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.R
import com.example.data.local.entity.ShoppingListWithStats
import com.example.databinding.ItemShoppingListBinding
import com.example.ui.common.Formatters

class ListsAdapter(
  private val onListClick: (ShoppingListWithStats) -> Unit,
  private val onEditClick: (ShoppingListWithStats) -> Unit,
  private val onDuplicateClick: (ShoppingListWithStats) -> Unit,
  private val onSaveAsTemplateClick: (ShoppingListWithStats) -> Unit,
  private val onDeleteClick: (ShoppingListWithStats) -> Unit
) : ListAdapter<ShoppingListWithStats, ListsAdapter.ListViewHolder>(DiffCallback) {

  override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ListViewHolder {
    val binding = ItemShoppingListBinding.inflate(
      LayoutInflater.from(parent.context),
      parent,
      false
    )
    return ListViewHolder(binding)
  }

  override fun onBindViewHolder(holder: ListViewHolder, position: Int) {
    holder.bind(getItem(position))
  }

  inner class ListViewHolder(
    private val binding: ItemShoppingListBinding
  ) : RecyclerView.ViewHolder(binding.root) {

    fun bind(item: ShoppingListWithStats) {
      val context = binding.root.context
      val list = item.list
      val accentColor = Formatters.parseColorSafe(list.colorTag)

      binding.viewColorStrip.setBackgroundColor(accentColor)
      binding.tvListName.text = list.name
      binding.tvStoreBadge.text = list.storeOrOccasion.ifBlank {
        context.getString(R.string.category_other)
      }

      if (item.totalCount == 0) {
        binding.tvProgressLabel.text = context.getString(R.string.list_empty_items)
        binding.progressList.max = 1
        binding.progressList.progress = 0
        binding.tvDoneBadge.visibility = View.GONE
      } else {
        binding.tvProgressLabel.text = context.getString(
          R.string.list_progress_format,
          item.checkedCount,
          item.totalCount
        )
        binding.progressList.max = item.totalCount
        binding.progressList.progress = item.checkedCount
        binding.tvDoneBadge.visibility =
          if (item.checkedCount == item.totalCount) View.VISIBLE else View.GONE
      }
      binding.progressList.setIndicatorColor(accentColor)

      binding.cardList.setOnClickListener { onListClick(item) }
      binding.btnListMore.setOnClickListener { anchor ->
        PopupMenu(context, anchor).apply {
          menuInflater.inflate(R.menu.menu_list_card, menu)
          setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
              R.id.action_open_list -> {
                onListClick(item)
                true
              }
              R.id.action_edit_list -> {
                onEditClick(item)
                true
              }
              R.id.action_duplicate_list -> {
                onDuplicateClick(item)
                true
              }
              R.id.action_save_template -> {
                onSaveAsTemplateClick(item)
                true
              }
              R.id.action_delete_list -> {
                onDeleteClick(item)
                true
              }
              else -> false
            }
          }
          show()
        }
      }
    }
  }

  private object DiffCallback : DiffUtil.ItemCallback<ShoppingListWithStats>() {
    override fun areItemsTheSame(
      oldItem: ShoppingListWithStats,
      newItem: ShoppingListWithStats
    ): Boolean = oldItem.list.id == newItem.list.id

    override fun areContentsTheSame(
      oldItem: ShoppingListWithStats,
      newItem: ShoppingListWithStats
    ): Boolean = oldItem == newItem
  }
}
