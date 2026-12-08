package com.example.ui.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.ShoppingListEntity
import com.example.data.local.entity.ShoppingListWithStats
import com.example.data.repository.ShoppingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ListsViewModel(
  private val repository: ShoppingRepository
) : ViewModel() {

  private val searchQuery = MutableStateFlow("")

  val lists: StateFlow<List<ShoppingListWithStats>> = combine(
    repository.listsWithStats,
    searchQuery
  ) { allLists, query ->
    val trimmed = query.trim().lowercase()
    if (trimmed.isEmpty()) {
      allLists
    } else {
      allLists.filter { stats ->
        stats.list.name.lowercase().contains(trimmed) ||
          stats.list.storeOrOccasion.lowercase().contains(trimmed)
      }
    }
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = emptyList()
  )

  fun setSearchQuery(query: String) {
    searchQuery.value = query
  }

  fun createList(name: String, storeOrOccasion: String, colorTag: String) {
    viewModelScope.launch {
      repository.createList(name, storeOrOccasion, colorTag)
    }
  }

  fun updateList(list: ShoppingListEntity) {
    viewModelScope.launch {
      repository.updateList(list)
    }
  }

  fun deleteList(listId: Long) {
    viewModelScope.launch {
      repository.deleteList(listId)
    }
  }

  fun duplicateList(listId: Long, suffix: String) {
    viewModelScope.launch {
      repository.duplicateList(listId, suffix)
    }
  }

  fun saveListAsTemplate(listId: Long, templateName: String, description: String) {
    viewModelScope.launch {
      repository.saveListAsTemplate(listId, templateName, description)
    }
  }
}
