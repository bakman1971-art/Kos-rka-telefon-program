package com.example.data.repository

import com.example.data.local.dao.FrequentItemDao
import com.example.data.local.dao.ShoppingItemDao
import com.example.data.local.dao.ShoppingListDao
import com.example.data.local.dao.TemplateDao
import com.example.data.local.entity.FrequentItemEntity
import com.example.data.local.entity.ShoppingItemEntity
import com.example.data.local.entity.ShoppingListEntity
import com.example.data.local.entity.ShoppingListWithStats
import com.example.data.local.entity.ShoppingTemplateEntity
import com.example.data.local.entity.TemplateItemEntity
import com.example.data.model.ItemCategory
import kotlinx.coroutines.flow.Flow

class ShoppingRepository(
  private val listDao: ShoppingListDao,
  private val itemDao: ShoppingItemDao,
  private val frequentItemDao: FrequentItemDao,
  private val templateDao: TemplateDao
) {
  val listsWithStats: Flow<List<ShoppingListWithStats>> = listDao.observeListsWithStats()

  fun observeList(listId: Long): Flow<ShoppingListEntity?> = listDao.observeListById(listId)

  fun observeItems(listId: Long): Flow<List<ShoppingItemEntity>> = itemDao.observeItemsForList(listId)

  suspend fun getAllListsOnce(): List<ShoppingListEntity> = listDao.getAllListsOnce()

  suspend fun createList(name: String, storeOrOccasion: String, colorTag: String): Long {
    val now = System.currentTimeMillis()
    return listDao.insertList(
      ShoppingListEntity(
        name = name.trim(),
        storeOrOccasion = storeOrOccasion.trim(),
        colorTag = colorTag,
        createdAt = now,
        updatedAt = now
      )
    )
  }

  suspend fun updateList(list: ShoppingListEntity) {
    listDao.updateList(list.copy(updatedAt = System.currentTimeMillis()))
  }

  suspend fun deleteList(listId: Long) {
    listDao.deleteListById(listId)
  }

  suspend fun duplicateList(listId: Long, suffix: String): Long {
    val source = listDao.getListByIdOnce(listId) ?: return -1L
    val sourceItems = itemDao.getItemsForListOnce(listId)
    val now = System.currentTimeMillis()
    val newListId = listDao.insertList(
      ShoppingListEntity(
        name = "${source.name} $suffix",
        storeOrOccasion = source.storeOrOccasion,
        colorTag = source.colorTag,
        createdAt = now,
        updatedAt = now
      )
    )
    if (sourceItems.isNotEmpty()) {
      itemDao.insertItems(
        sourceItems.map { item ->
          item.copy(id = 0, listId = newListId, isChecked = false, createdAt = now)
        }
      )
    }
    return newListId
  }

  suspend fun saveListAsTemplate(listId: Long, templateName: String, description: String): Long {
    val items = itemDao.getItemsForListOnce(listId)
    val templateId = templateDao.insertTemplate(
      ShoppingTemplateEntity(
        name = templateName.trim(),
        description = description.trim(),
        isBuiltIn = false,
        createdAt = System.currentTimeMillis()
      )
    )
    if (items.isNotEmpty()) {
      templateDao.insertTemplateItems(
        items.map { item ->
          TemplateItemEntity(
            templateId = templateId,
            name = item.name,
            quantity = item.quantity,
            unit = item.unit,
            category = item.category,
            note = item.note
          )
        }
      )
    }
    return templateId
  }

  suspend fun addItem(
    listId: Long,
    name: String,
    quantity: Double,
    unit: String,
    category: ItemCategory,
    note: String
  ): Long {
    val trimmedName = name.trim()
    val now = System.currentTimeMillis()
    val newId = itemDao.insertItem(
      ShoppingItemEntity(
        listId = listId,
        name = trimmedName,
        quantity = quantity.coerceAtLeast(0.1),
        unit = unit,
        category = category,
        note = note.trim(),
        isChecked = false,
        createdAt = now
      )
    )
    listDao.touchList(listId, now)
    recordFrequentItem(trimmedName, quantity, unit, category)
    return newId
  }

  suspend fun restoreItem(item: ShoppingItemEntity) {
    itemDao.insertItem(item.copy(id = 0))
    listDao.touchList(item.listId)
  }

  suspend fun updateItem(item: ShoppingItemEntity) {
    itemDao.updateItem(item.copy(name = item.name.trim(), note = item.note.trim()))
    listDao.touchList(item.listId)
  }

  suspend fun setItemChecked(itemId: Long, listId: Long, isChecked: Boolean) {
    itemDao.setChecked(itemId, isChecked)
    listDao.touchList(listId)
  }

  suspend fun deleteItem(itemId: Long, listId: Long) {
    itemDao.deleteItemById(itemId)
    listDao.touchList(listId)
  }

  suspend fun clearCheckedItems(listId: Long) {
    itemDao.deleteCheckedItems(listId)
    listDao.touchList(listId)
  }

  suspend fun uncheckAllItems(listId: Long) {
    itemDao.uncheckAllItems(listId)
    listDao.touchList(listId)
  }

  private suspend fun recordFrequentItem(
    name: String,
    quantity: Double,
    unit: String,
    category: ItemCategory
  ) {
    val normalized = name.lowercase().trim()
    if (normalized.isEmpty()) return
    val existing = frequentItemDao.findByNormalizedName(normalized)
    val now = System.currentTimeMillis()
    if (existing != null) {
      frequentItemDao.updateFrequentItem(
        existing.copy(
          defaultQuantity = quantity,
          defaultUnit = unit,
          category = category,
          usageCount = existing.usageCount + 1,
          lastUsedAt = now
        )
      )
    } else {
      frequentItemDao.insertFrequentItem(
        FrequentItemEntity(
          name = name,
          normalizedName = normalized,
          defaultQuantity = quantity,
          defaultUnit = unit,
          category = category,
          usageCount = 1,
          lastUsedAt = now
        )
      )
    }
  }
}
