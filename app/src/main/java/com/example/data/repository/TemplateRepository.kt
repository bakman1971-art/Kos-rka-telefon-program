package com.example.data.repository

import com.example.data.local.dao.FrequentItemDao
import com.example.data.local.dao.ShoppingItemDao
import com.example.data.local.dao.ShoppingListDao
import com.example.data.local.dao.TemplateDao
import com.example.data.local.entity.FrequentItemEntity
import com.example.data.local.entity.ShoppingItemEntity
import com.example.data.local.entity.ShoppingListEntity
import com.example.data.local.entity.ShoppingTemplateEntity
import com.example.data.local.entity.TemplateItemEntity
import com.example.data.local.entity.TemplateWithItems
import com.example.data.model.ItemCategory
import kotlinx.coroutines.flow.Flow

class TemplateRepository(
  private val templateDao: TemplateDao,
  private val frequentItemDao: FrequentItemDao,
  private val listDao: ShoppingListDao,
  private val itemDao: ShoppingItemDao
) {
  val templatesWithItems: Flow<List<TemplateWithItems>> = templateDao.observeTemplatesWithItems()
  val frequentItems: Flow<List<FrequentItemEntity>> = frequentItemDao.observeFrequentItems()

  fun searchFrequentItems(query: String): Flow<List<FrequentItemEntity>> =
    frequentItemDao.searchFrequentItems(query.trim())

  suspend fun applyTemplateToNewList(
    templateId: Long,
    listName: String,
    storeOrOccasion: String,
    colorTag: String
  ): Long {
    val items = templateDao.getTemplateItemsOnce(templateId)
    val now = System.currentTimeMillis()
    val listId = listDao.insertList(
      ShoppingListEntity(
        name = listName.trim(),
        storeOrOccasion = storeOrOccasion.trim(),
        colorTag = colorTag,
        createdAt = now,
        updatedAt = now
      )
    )
    if (items.isNotEmpty()) {
      itemDao.insertItems(
        items.mapIndexed { index, item ->
          ShoppingItemEntity(
            listId = listId,
            name = item.name,
            quantity = item.quantity,
            unit = item.unit,
            category = item.category,
            note = item.note,
            isChecked = false,
            createdAt = now + index
          )
        }
      )
    }
    return listId
  }

  suspend fun applyTemplateToExistingList(templateId: Long, listId: Long) {
    val items = templateDao.getTemplateItemsOnce(templateId)
    val now = System.currentTimeMillis()
    if (items.isNotEmpty()) {
      itemDao.insertItems(
        items.mapIndexed { index, item ->
          ShoppingItemEntity(
            listId = listId,
            name = item.name,
            quantity = item.quantity,
            unit = item.unit,
            category = item.category,
            note = item.note,
            isChecked = false,
            createdAt = now + index
          )
        }
      )
      listDao.touchList(listId, now)
    }
  }

  suspend fun createCustomTemplate(
    name: String,
    description: String,
    items: List<TemplateItemDraft>
  ): Long {
    val templateId = templateDao.insertTemplate(
      ShoppingTemplateEntity(
        name = name.trim(),
        description = description.trim(),
        isBuiltIn = false,
        createdAt = System.currentTimeMillis()
      )
    )
    if (items.isNotEmpty()) {
      templateDao.insertTemplateItems(
        items.map { draft ->
          TemplateItemEntity(
            templateId = templateId,
            name = draft.name.trim(),
            quantity = draft.quantity,
            unit = draft.unit,
            category = draft.category,
            note = draft.note.trim()
          )
        }
      )
    }
    return templateId
  }

  suspend fun deleteTemplate(templateId: Long) {
    templateDao.deleteTemplateById(templateId)
  }

  suspend fun addFrequentItemToList(frequentItem: FrequentItemEntity, listId: Long) {
    val now = System.currentTimeMillis()
    itemDao.insertItem(
      ShoppingItemEntity(
        listId = listId,
        name = frequentItem.name,
        quantity = frequentItem.defaultQuantity,
        unit = frequentItem.defaultUnit,
        category = frequentItem.category,
        note = "",
        isChecked = false,
        createdAt = now
      )
    )
    listDao.touchList(listId, now)
    frequentItemDao.updateFrequentItem(
      frequentItem.copy(usageCount = frequentItem.usageCount + 1, lastUsedAt = now)
    )
  }

  suspend fun addOrUpdateFrequentItem(
    name: String,
    quantity: Double,
    unit: String,
    category: ItemCategory
  ) {
    val trimmed = name.trim()
    val normalized = trimmed.lowercase()
    if (normalized.isEmpty()) return
    val existing = frequentItemDao.findByNormalizedName(normalized)
    val now = System.currentTimeMillis()
    if (existing != null) {
      frequentItemDao.updateFrequentItem(
        existing.copy(
          name = trimmed,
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
          name = trimmed,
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

  suspend fun deleteFrequentItem(id: Long) {
    frequentItemDao.deleteFrequentItemById(id)
  }
}

data class TemplateItemDraft(
  val name: String,
  val quantity: Double,
  val unit: String,
  val category: ItemCategory,
  val note: String = ""
)
