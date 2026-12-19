package com.example.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.FrequentItemEntity
import com.example.data.local.entity.ShoppingItemEntity
import com.example.data.local.entity.ShoppingListEntity
import com.example.data.model.ItemCategory
import com.example.data.repository.ShoppingRepository
import com.example.data.repository.TemplateRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ListDetailRow {
  data class SectionHeader(val isCheckedSection: Boolean, val count: Int) : ListDetailRow
  data class ItemRow(val item: ShoppingItemEntity) : ListDetailRow
}

data class ListDetailUiState(
  val list: ShoppingListEntity? = null,
  val totalCount: Int = 0,
  val checkedCount: Int = 0,
  val rows: List<ListDetailRow> = emptyList(),
  val allItems: List<ShoppingItemEntity> = emptyList(),
  val selectedCategory: ItemCategory? = null
)

class ListDetailViewModel(
  private val listId: Long,
  private val shoppingRepository: ShoppingRepository,
  templateRepository: TemplateRepository
) : ViewModel() {

  private val searchQuery = MutableStateFlow("")
  private val selectedCategory = MutableStateFlow<ItemCategory?>(null)

  val frequentSuggestions: StateFlow<List<FrequentItemEntity>> =
    templateRepository.frequentItems.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptyList()
    )

  val uiState: StateFlow<ListDetailUiState> = combine(
    shoppingRepository.observeList(listId),
    shoppingRepository.observeItems(listId),
    searchQuery,
    selectedCategory
  ) { list, allItems, query, categoryFilter ->
    val trimmed = query.trim().lowercase()
    val filtered = allItems.filter { item ->
      val matchesQuery = trimmed.isEmpty() ||
        item.name.lowercase().contains(trimmed) ||
        item.note.lowercase().contains(trimmed)
      val matchesCategory = categoryFilter == null || item.category == categoryFilter
      matchesQuery && matchesCategory
    }

    val toBuy = filtered
      .filter { !it.isChecked }
      .sortedWith(compareBy<ShoppingItemEntity> { it.category.sortIndex }.thenByDescending { it.createdAt })
    val inBasket = filtered
      .filter { it.isChecked }
      .sortedByDescending { it.createdAt }

    val rows = buildList {
      if (toBuy.isNotEmpty()) {
        add(ListDetailRow.SectionHeader(isCheckedSection = false, count = toBuy.size))
        toBuy.forEach { add(ListDetailRow.ItemRow(it)) }
      }
      if (inBasket.isNotEmpty()) {
        add(ListDetailRow.SectionHeader(isCheckedSection = true, count = inBasket.size))
        inBasket.forEach { add(ListDetailRow.ItemRow(it)) }
      }
    }

    ListDetailUiState(
      list = list,
      totalCount = allItems.size,
      checkedCount = allItems.count { it.isChecked },
      rows = rows,
      allItems = allItems,
      selectedCategory = categoryFilter
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = ListDetailUiState()
  )

  fun setSearchQuery(query: String) {
    searchQuery.value = query
  }

  fun setCategoryFilter(category: ItemCategory?) {
    selectedCategory.value = category
  }

  fun toggleChecked(item: ShoppingItemEntity, checked: Boolean) {
    viewModelScope.launch {
      shoppingRepository.setItemChecked(item.id, item.listId, checked)
    }
  }

  fun addItem(
    name: String,
    quantity: Double,
    unit: String,
    category: ItemCategory,
    note: String
  ) {
    viewModelScope.launch {
      shoppingRepository.addItem(listId, name, quantity, unit, category, note)
    }
  }

  fun updateItem(item: ShoppingItemEntity) {
    viewModelScope.launch {
      shoppingRepository.updateItem(item)
    }
  }

  fun deleteItem(item: ShoppingItemEntity) {
    viewModelScope.launch {
      shoppingRepository.deleteItem(item.id, item.listId)
    }
  }

  fun restoreItem(item: ShoppingItemEntity) {
    viewModelScope.launch {
      shoppingRepository.restoreItem(item)
    }
  }

  fun clearCheckedItems() {
    viewModelScope.launch {
      shoppingRepository.clearCheckedItems(listId)
    }
  }

  fun uncheckAllItems() {
    viewModelScope.launch {
      shoppingRepository.uncheckAllItems(listId)
    }
  }

  fun saveAsTemplate(templateName: String, description: String) {
    viewModelScope.launch {
      shoppingRepository.saveListAsTemplate(listId, templateName, description)
    }
  }
}
