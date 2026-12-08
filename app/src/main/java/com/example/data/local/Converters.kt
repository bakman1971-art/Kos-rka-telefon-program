package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.ItemCategory

class Converters {
  @TypeConverter
  fun fromCategory(category: ItemCategory): String = category.name

  @TypeConverter
  fun toCategory(value: String): ItemCategory =
    ItemCategory.entries.firstOrNull { it.name == value } ?: ItemCategory.OTHER
}
