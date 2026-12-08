package com.example.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.data.model.ItemCategory

@Entity(tableName = "shopping_lists")
data class ShoppingListEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val storeOrOccasion: String,
  val colorTag: String = "#1B6B46",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "shopping_items",
  foreignKeys = [
    ForeignKey(
      entity = ShoppingListEntity::class,
      parentColumns = ["id"],
      childColumns = ["listId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index(value = ["listId"])]
)
data class ShoppingItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val listId: Long,
  val name: String,
  val quantity: Double = 1.0,
  val unit: String = "db",
  val category: ItemCategory = ItemCategory.OTHER,
  val note: String = "",
  val isChecked: Boolean = false,
  val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "shopping_templates")
data class ShoppingTemplateEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val description: String = "",
  val isBuiltIn: Boolean = false,
  val createdAt: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "template_items",
  foreignKeys = [
    ForeignKey(
      entity = ShoppingTemplateEntity::class,
      parentColumns = ["id"],
      childColumns = ["templateId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index(value = ["templateId"])]
)
data class TemplateItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val templateId: Long,
  val name: String,
  val quantity: Double = 1.0,
  val unit: String = "db",
  val category: ItemCategory = ItemCategory.OTHER,
  val note: String = ""
)

@Entity(
  tableName = "frequent_items",
  indices = [Index(value = ["normalizedName"], unique = true)]
)
data class FrequentItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val normalizedName: String,
  val defaultQuantity: Double = 1.0,
  val defaultUnit: String = "db",
  val category: ItemCategory = ItemCategory.OTHER,
  val usageCount: Int = 1,
  val lastUsedAt: Long = System.currentTimeMillis()
)

data class ShoppingListWithStats(
  @Embedded val list: ShoppingListEntity,
  val totalCount: Int,
  val checkedCount: Int
)

data class TemplateWithItems(
  @Embedded val template: ShoppingTemplateEntity,
  @Relation(
    parentColumn = "id",
    entityColumn = "templateId"
  )
  val items: List<TemplateItemEntity>
)
