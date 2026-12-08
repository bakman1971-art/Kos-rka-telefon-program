package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.FrequentItemEntity
import com.example.data.local.entity.ShoppingItemEntity
import com.example.data.local.entity.ShoppingListEntity
import com.example.data.local.entity.ShoppingListWithStats
import com.example.data.local.entity.ShoppingTemplateEntity
import com.example.data.local.entity.TemplateItemEntity
import com.example.data.local.entity.TemplateWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingListDao {
  @Query(
    """
    SELECT shopping_lists.*,
           COUNT(shopping_items.id) AS totalCount,
           COALESCE(SUM(CASE WHEN shopping_items.isChecked = 1 THEN 1 ELSE 0 END), 0) AS checkedCount
    FROM shopping_lists
    LEFT JOIN shopping_items ON shopping_lists.id = shopping_items.listId
    GROUP BY shopping_lists.id
    ORDER BY shopping_lists.updatedAt DESC
    """
  )
  fun observeListsWithStats(): Flow<List<ShoppingListWithStats>>

  @Query("SELECT * FROM shopping_lists WHERE id = :listId LIMIT 1")
  fun observeListById(listId: Long): Flow<ShoppingListEntity?>

  @Query("SELECT * FROM shopping_lists WHERE id = :listId LIMIT 1")
  suspend fun getListByIdOnce(listId: Long): ShoppingListEntity?

  @Query("SELECT * FROM shopping_lists ORDER BY updatedAt DESC")
  suspend fun getAllListsOnce(): List<ShoppingListEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertList(list: ShoppingListEntity): Long

  @Update
  suspend fun updateList(list: ShoppingListEntity)

  @Query("UPDATE shopping_lists SET updatedAt = :timestamp WHERE id = :listId")
  suspend fun touchList(listId: Long, timestamp: Long = System.currentTimeMillis())

  @Query("DELETE FROM shopping_lists WHERE id = :listId")
  suspend fun deleteListById(listId: Long)
}

@Dao
interface ShoppingItemDao {
  @Query("SELECT * FROM shopping_items WHERE listId = :listId ORDER BY isChecked ASC, createdAt DESC")
  fun observeItemsForList(listId: Long): Flow<List<ShoppingItemEntity>>

  @Query("SELECT * FROM shopping_items WHERE listId = :listId ORDER BY isChecked ASC, createdAt DESC")
  suspend fun getItemsForListOnce(listId: Long): List<ShoppingItemEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertItem(item: ShoppingItemEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertItems(items: List<ShoppingItemEntity>)

  @Update
  suspend fun updateItem(item: ShoppingItemEntity)

  @Query("UPDATE shopping_items SET isChecked = :checked WHERE id = :itemId")
  suspend fun setChecked(itemId: Long, checked: Boolean)

  @Query("DELETE FROM shopping_items WHERE id = :itemId")
  suspend fun deleteItemById(itemId: Long)

  @Query("DELETE FROM shopping_items WHERE listId = :listId AND isChecked = 1")
  suspend fun deleteCheckedItems(listId: Long)

  @Query("UPDATE shopping_items SET isChecked = 0 WHERE listId = :listId")
  suspend fun uncheckAllItems(listId: Long)
}

@Dao
interface TemplateDao {
  @Transaction
  @Query("SELECT * FROM shopping_templates ORDER BY isBuiltIn ASC, createdAt DESC")
  fun observeTemplatesWithItems(): Flow<List<TemplateWithItems>>

  @Query("SELECT * FROM template_items WHERE templateId = :templateId")
  suspend fun getTemplateItemsOnce(templateId: Long): List<TemplateItemEntity>

  @Query("SELECT * FROM shopping_templates WHERE id = :templateId LIMIT 1")
  suspend fun getTemplateByIdOnce(templateId: Long): ShoppingTemplateEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTemplate(template: ShoppingTemplateEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTemplateItems(items: List<TemplateItemEntity>)

  @Query("DELETE FROM shopping_templates WHERE id = :templateId")
  suspend fun deleteTemplateById(templateId: Long)
}

@Dao
interface FrequentItemDao {
  @Query("SELECT * FROM frequent_items ORDER BY usageCount DESC, lastUsedAt DESC")
  fun observeFrequentItems(): Flow<List<FrequentItemEntity>>

  @Query(
    """
    SELECT * FROM frequent_items
    WHERE name LIKE '%' || :query || '%'
    ORDER BY usageCount DESC, lastUsedAt DESC
    LIMIT 12
    """
  )
  fun searchFrequentItems(query: String): Flow<List<FrequentItemEntity>>

  @Query("SELECT * FROM frequent_items WHERE normalizedName = :normalizedName LIMIT 1")
  suspend fun findByNormalizedName(normalizedName: String): FrequentItemEntity?

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertFrequentItems(items: List<FrequentItemEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFrequentItem(item: FrequentItemEntity): Long

  @Update
  suspend fun updateFrequentItem(item: FrequentItemEntity)

  @Query("DELETE FROM frequent_items WHERE id = :id")
  suspend fun deleteFrequentItemById(id: Long)
}
