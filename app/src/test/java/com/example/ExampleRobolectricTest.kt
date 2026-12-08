package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.KosarkaDatabase
import com.example.data.model.ItemCategory
import com.example.data.repository.ShoppingRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  private lateinit var db: KosarkaDatabase
  private lateinit var repository: ShoppingRepository

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, KosarkaDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repository = ShoppingRepository(
      listDao = db.shoppingListDao(),
      itemDao = db.shoppingItemDao(),
      frequentItemDao = db.frequentItemDao(),
      templateDao = db.templateDao()
    )
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Kosárka", appName)
  }

  @Test
  fun `create list and add item updates stats and frequent items`() = runTest {
    val listId = repository.createList("Piac", "Termelői piac", "#1B6B46")
    val itemId = repository.addItem(
      listId = listId,
      name = "Friss eper",
      quantity = 1.5,
      unit = "kg",
      category = ItemCategory.PRODUCE,
      note = "Édes"
    )

    val items = repository.observeItems(listId).first()
    assertEquals(1, items.size)
    assertEquals("Friss eper", items.first().name)
    assertEquals(1.5, items.first().quantity, 0.001)
    assertEquals("kg", items.first().unit)
    assertEquals(ItemCategory.PRODUCE, items.first().category)
    assertEquals("Édes", items.first().note)

    repository.setItemChecked(itemId, listId, true)
    val stats = repository.listsWithStats.first().first { it.list.id == listId }
    assertEquals(1, stats.totalCount)
    assertEquals(1, stats.checkedCount)

    val frequents = db.frequentItemDao().observeFrequentItems().first()
    assertTrue(frequents.any { it.name == "Friss eper" })
  }
}
