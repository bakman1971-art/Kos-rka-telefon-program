package com.example.ui.templates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.FrequentItemEntity
import com.example.data.local.entity.ShoppingListWithStats
import com.example.data.local.entity.TemplateWithItems
import com.example.data.model.ItemCategory
import com.example.data.model.ShoppingDefaults
import com.example.data.repository.ShoppingRepository
import com.example.data.repository.TemplateItemDraft
import com.example.data.repository.TemplateRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TemplatesViewModel(
  private val templateRepository: TemplateRepository,
  shoppingRepository: ShoppingRepository
) : ViewModel() {

  private val frequentSearchQuery = MutableStateFlow("")

  val templates: StateFlow<List<TemplateWithItems>> =
    templateRepository.templatesWithItems.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptyList()
    )

  val frequentItems: StateFlow<List<FrequentItemEntity>> = combine(
    templateRepository.frequentItems,
    frequentSearchQuery
  ) { items, query ->
    val trimmed = query.trim().lowercase()
    if (trimmed.isEmpty()) {
      items
    } else {
      items.filter { it.name.lowercase().contains(trimmed) }
    }
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = emptyList()
  )

  val availableLists: StateFlow<List<ShoppingListWithStats>> =
    shoppingRepository.listsWithStats.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptyList()
    )

  fun setFrequentSearchQuery(query: String) {
    frequentSearchQuery.value = query
  }

  fun applyTemplateToNewList(
    template: TemplateWithItems,
    onCreated: (listId: Long, listName: String) -> Unit
  ) {
    viewModelScope.launch {
      val listName = template.template.name
      val listId = templateRepository.applyTemplateToNewList(
        templateId = template.template.id,
        listName = listName,
        storeOrOccasion = ShoppingDefaults.storePresets.first(),
        colorTag = ShoppingDefaults.listColors.first()
      )
      onCreated(listId, listName)
    }
  }

  fun applyTemplateToExistingList(templateId: Long, listId: Long, onDone: () -> Unit) {
    viewModelScope.launch {
      templateRepository.applyTemplateToExistingList(templateId, listId)
      onDone()
    }
  }

  fun createCustomTemplate(name: String, description: String, items: List<TemplateItemDraft>) {
    viewModelScope.launch {
      templateRepository.createCustomTemplate(name, description, items)
    }
  }

  fun deleteTemplate(templateId: Long) {
    viewModelScope.launch {
      templateRepository.deleteTemplate(templateId)
    }
  }

  fun addFrequentItemToList(item: FrequentItemEntity, listId: Long, onDone: () -> Unit) {
    viewModelScope.launch {
      templateRepository.addFrequentItemToList(item, listId)
      onDone()
    }
  }

  fun addOrUpdateFrequentItem(
    name: String,
    quantity: Double,
    unit: String,
    category: ItemCategory
  ) {
    viewModelScope.launch {
      templateRepository.addOrUpdateFrequentItem(name, quantity, unit, category)
    }
  }

  fun deleteFrequentItem(id: Long) {
    viewModelScope.launch {
      templateRepository.deleteFrequentItem(id)
    }
  }
}
