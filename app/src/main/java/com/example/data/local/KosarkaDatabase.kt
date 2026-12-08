package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.FrequentItemDao
import com.example.data.local.dao.ShoppingItemDao
import com.example.data.local.dao.ShoppingListDao
import com.example.data.local.dao.TemplateDao
import com.example.data.local.entity.FrequentItemEntity
import com.example.data.local.entity.ShoppingItemEntity
import com.example.data.local.entity.ShoppingListEntity
import com.example.data.local.entity.ShoppingTemplateEntity
import com.example.data.local.entity.TemplateItemEntity
import com.example.data.model.ItemCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
  entities = [
    ShoppingListEntity::class,
    ShoppingItemEntity::class,
    ShoppingTemplateEntity::class,
    TemplateItemEntity::class,
    FrequentItemEntity::class
  ],
  version = 1,
  exportSchema = false
)
@TypeConverters(Converters::class)
abstract class KosarkaDatabase : RoomDatabase() {
  abstract fun shoppingListDao(): ShoppingListDao
  abstract fun shoppingItemDao(): ShoppingItemDao
  abstract fun templateDao(): TemplateDao
  abstract fun frequentItemDao(): FrequentItemDao

  companion object {
    @Volatile
    private var INSTANCE: KosarkaDatabase? = null

    fun getInstance(context: Context): KosarkaDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
      }
    }

    private fun buildDatabase(context: Context): KosarkaDatabase {
      return Room.databaseBuilder(
        context,
        KosarkaDatabase::class.java,
        "kosarka_db"
      )
        .addCallback(SeedCallback(context))
        .build()
    }
  }

  private class SeedCallback(private val context: Context) : Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
      super.onCreate(db)
      CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        seedInitialData(getInstance(context))
      }
    }
  }
}

private suspend fun seedInitialData(database: KosarkaDatabase) {
  val listDao = database.shoppingListDao()
  val itemDao = database.shoppingItemDao()
  val templateDao = database.templateDao()
  val frequentDao = database.frequentItemDao()
  val now = System.currentTimeMillis()

  // Seed starter shopping lists
  val superMarketListId = listDao.insertList(
    ShoppingListEntity(
      name = "Heti nagybevásárlás",
      storeOrOccasion = "Szupermarket",
      colorTag = "#1B6B46",
      createdAt = now,
      updatedAt = now
    )
  )
  itemDao.insertItems(
    listOf(
      ShoppingItemEntity(listId = superMarketListId, name = "ESL tej 2,8%", quantity = 2.0, unit = "l", category = ItemCategory.DAIRY, note = "Laktózmentes is jó", isChecked = false, createdAt = now - 5000),
      ShoppingItemEntity(listId = superMarketListId, name = "Kovászos kenyér", quantity = 1.0, unit = "db", category = ItemCategory.BAKERY, note = "Félkilós, szeletelt", isChecked = false, createdAt = now - 4000),
      ShoppingItemEntity(listId = superMarketListId, name = "Csirkemell filé", quantity = 1.0, unit = "kg", category = ItemCategory.MEAT, note = "", isChecked = false, createdAt = now - 3000),
      ShoppingItemEntity(listId = superMarketListId, name = "Fürtös paradicsom", quantity = 0.5, unit = "kg", category = ItemCategory.PRODUCE, note = "Érett legyen", isChecked = true, createdAt = now - 2000),
      ShoppingItemEntity(listId = superMarketListId, name = "Mosogatószer", quantity = 1.0, unit = "üveg", category = ItemCategory.HOUSEHOLD, note = "Citromos", isChecked = true, createdAt = now - 1000)
    )
  )

  val marketListId = listDao.insertList(
    ShoppingListEntity(
      name = "Szombati piacozás",
      storeOrOccasion = "Piac",
      colorTag = "#C85A32",
      createdAt = now - 60000,
      updatedAt = now - 60000
    )
  )
  itemDao.insertItems(
    listOf(
      ShoppingItemEntity(listId = marketListId, name = "Házi tojás", quantity = 10.0, unit = "db", category = ItemCategory.DAIRY, note = "M-es vagy L-es", isChecked = false, createdAt = now - 60000),
      ShoppingItemEntity(listId = marketListId, name = "Újhagyma", quantity = 2.0, unit = "csomag", category = ItemCategory.PRODUCE, note = "", isChecked = false, createdAt = now - 59000),
      ShoppingItemEntity(listId = marketListId, name = "Idared alma", quantity = 1.5, unit = "kg", category = ItemCategory.PRODUCE, note = "", isChecked = false, createdAt = now - 58000)
    )
  )

  // Seed built-in templates
  val weeklyTemplateId = templateDao.insertTemplate(
    ShoppingTemplateEntity(
      name = "Heti alapbevásárlás",
      description = "A legfontosabb napi és konyhai alapanyagok egy hétre",
      isBuiltIn = true,
      createdAt = now
    )
  )
  templateDao.insertTemplateItems(
    listOf(
      TemplateItemEntity(templateId = weeklyTemplateId, name = "Tej 2,8%", quantity = 2.0, unit = "l", category = ItemCategory.DAIRY),
      TemplateItemEntity(templateId = weeklyTemplateId, name = "Kenyér", quantity = 1.0, unit = "db", category = ItemCategory.BAKERY),
      TemplateItemEntity(templateId = weeklyTemplateId, name = "Tojás", quantity = 10.0, unit = "db", category = ItemCategory.DAIRY),
      TemplateItemEntity(templateId = weeklyTemplateId, name = "Vaj", quantity = 200.0, unit = "g", category = ItemCategory.DAIRY),
      TemplateItemEntity(templateId = weeklyTemplateId, name = "Alma", quantity = 1.0, unit = "kg", category = ItemCategory.PRODUCE),
      TemplateItemEntity(templateId = weeklyTemplateId, name = "Burgonya", quantity = 2.0, unit = "kg", category = ItemCategory.PRODUCE),
      TemplateItemEntity(templateId = weeklyTemplateId, name = "Csirkemell", quantity = 1.0, unit = "kg", category = ItemCategory.MEAT),
      TemplateItemEntity(templateId = weeklyTemplateId, name = "Jázmin rizs", quantity = 1.0, unit = "kg", category = ItemCategory.PANTRY),
      TemplateItemEntity(templateId = weeklyTemplateId, name = "Szénsavmentes ásványvíz", quantity = 6.0, unit = "üveg", category = ItemCategory.DRINKS)
    )
  )

  val breakfastTemplateId = templateDao.insertTemplate(
    ShoppingTemplateEntity(
      name = "Reggeli és pékáru csomag",
      description = "Gyors hétköznapi reggelikhez és szendvicsekhez",
      isBuiltIn = true,
      createdAt = now - 1000
    )
  )
  templateDao.insertTemplateItems(
    listOf(
      TemplateItemEntity(templateId = breakfastTemplateId, name = "Vajas kifli", quantity = 6.0, unit = "db", category = ItemCategory.BAKERY),
      TemplateItemEntity(templateId = breakfastTemplateId, name = "Pulykasonka", quantity = 150.0, unit = "g", category = ItemCategory.MEAT),
      TemplateItemEntity(templateId = breakfastTemplateId, name = "Trappista sajt", quantity = 300.0, unit = "g", category = ItemCategory.DAIRY),
      TemplateItemEntity(templateId = breakfastTemplateId, name = "Kígyóuborka", quantity = 1.0, unit = "db", category = ItemCategory.PRODUCE),
      TemplateItemEntity(templateId = breakfastTemplateId, name = "Narancslé 100%", quantity = 1.0, unit = "l", category = ItemCategory.DRINKS),
      TemplateItemEntity(templateId = breakfastTemplateId, name = "Szemes kávé", quantity = 1.0, unit = "csomag", category = ItemCategory.PANTRY)
    )
  )

  val weekendBakeTemplateId = templateDao.insertTemplate(
    ShoppingTemplateEntity(
      name = "Hétvégi sütés-főzés",
      description = "Süteményhez és családi ebédhez szükséges kellékek",
      isBuiltIn = true,
      createdAt = now - 2000
    )
  )
  templateDao.insertTemplateItems(
    listOf(
      TemplateItemEntity(templateId = weekendBakeTemplateId, name = "Finomliszt BL55", quantity = 1.0, unit = "kg", category = ItemCategory.PANTRY),
      TemplateItemEntity(templateId = weekendBakeTemplateId, name = "Kristálycukor", quantity = 1.0, unit = "kg", category = ItemCategory.PANTRY),
      TemplateItemEntity(templateId = weekendBakeTemplateId, name = "Tejszín 30%", quantity = 200.0, unit = "ml", category = ItemCategory.DAIRY),
      TemplateItemEntity(templateId = weekendBakeTemplateId, name = "Sütőpor", quantity = 2.0, unit = "csomag", category = ItemCategory.PANTRY),
      TemplateItemEntity(templateId = weekendBakeTemplateId, name = "Sütőpapír", quantity = 1.0, unit = "doboz", category = ItemCategory.HOUSEHOLD)
    )
  )

  // Seed frequent items catalog
  val starterFrequents = listOf(
    FrequentItemEntity(name = "Tej 2,8%", normalizedName = "tej 2,8%", defaultQuantity = 1.0, defaultUnit = "l", category = ItemCategory.DAIRY, usageCount = 12, lastUsedAt = now),
    FrequentItemEntity(name = "Kenyér", normalizedName = "kenyér", defaultQuantity = 1.0, defaultUnit = "db", category = ItemCategory.BAKERY, usageCount = 11, lastUsedAt = now),
    FrequentItemEntity(name = "Tojás", normalizedName = "tojás", defaultQuantity = 10.0, defaultUnit = "db", category = ItemCategory.DAIRY, usageCount = 10, lastUsedAt = now),
    FrequentItemEntity(name = "Vaj", normalizedName = "vaj", defaultQuantity = 200.0, defaultUnit = "g", category = ItemCategory.DAIRY, usageCount = 9, lastUsedAt = now),
    FrequentItemEntity(name = "Paradicsom", normalizedName = "paradicsom", defaultQuantity = 0.5, defaultUnit = "kg", category = ItemCategory.PRODUCE, usageCount = 8, lastUsedAt = now),
    FrequentItemEntity(name = "Banán", normalizedName = "banán", defaultQuantity = 1.0, defaultUnit = "kg", category = ItemCategory.PRODUCE, usageCount = 8, lastUsedAt = now),
    FrequentItemEntity(name = "Csirkemell filé", normalizedName = "csirkemell filé", defaultQuantity = 1.0, defaultUnit = "kg", category = ItemCategory.MEAT, usageCount = 7, lastUsedAt = now),
    FrequentItemEntity(name = "Trappista sajt", normalizedName = "trappista sajt", defaultQuantity = 300.0, defaultUnit = "g", category = ItemCategory.DAIRY, usageCount = 7, lastUsedAt = now),
    FrequentItemEntity(name = "Tejföl 20%", normalizedName = "tejföl 20%", defaultQuantity = 1.0, defaultUnit = "doboz", category = ItemCategory.DAIRY, usageCount = 6, lastUsedAt = now),
    FrequentItemEntity(name = "Vöröshagyma", normalizedName = "vöröshagyma", defaultQuantity = 1.0, defaultUnit = "kg", category = ItemCategory.PRODUCE, usageCount = 6, lastUsedAt = now),
    FrequentItemEntity(name = "Olívaolaj", normalizedName = "olívaolaj", defaultQuantity = 1.0, defaultUnit = "üveg", category = ItemCategory.PANTRY, usageCount = 5, lastUsedAt = now),
    FrequentItemEntity(name = "Tészta (Spagetti)", normalizedName = "tészta (spagetti)", defaultQuantity = 1.0, defaultUnit = "csomag", category = ItemCategory.PANTRY, usageCount = 5, lastUsedAt = now),
    FrequentItemEntity(name = "Ásványvíz", normalizedName = "ásványvíz", defaultQuantity = 6.0, defaultUnit = "üveg", category = ItemCategory.DRINKS, usageCount = 5, lastUsedAt = now),
    FrequentItemEntity(name = "WC papír", normalizedName = "wc papír", defaultQuantity = 1.0, defaultUnit = "csomag", category = ItemCategory.HOUSEHOLD, usageCount = 4, lastUsedAt = now),
    FrequentItemEntity(name = "Papírtörlő", normalizedName = "papírtörlő", defaultQuantity = 1.0, defaultUnit = "csomag", category = ItemCategory.HOUSEHOLD, usageCount = 4, lastUsedAt = now)
  )
  frequentDao.insertFrequentItems(starterFrequents)
}
