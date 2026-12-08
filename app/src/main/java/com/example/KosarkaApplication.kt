package com.example

import android.app.Application
import com.example.data.local.KosarkaDatabase
import com.example.data.preferences.ThemePreferences
import com.example.data.repository.ShoppingRepository
import com.example.data.repository.TemplateRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class KosarkaApplication : Application() {
  val database: KosarkaDatabase by lazy { KosarkaDatabase.getInstance(this) }

  val shoppingRepository: ShoppingRepository by lazy {
    ShoppingRepository(
      listDao = database.shoppingListDao(),
      itemDao = database.shoppingItemDao(),
      frequentItemDao = database.frequentItemDao(),
      templateDao = database.templateDao()
    )
  }

  val templateRepository: TemplateRepository by lazy {
    TemplateRepository(
      templateDao = database.templateDao(),
      frequentItemDao = database.frequentItemDao(),
      listDao = database.shoppingListDao(),
      itemDao = database.shoppingItemDao()
    )
  }

  val themePreferences: ThemePreferences by lazy { ThemePreferences(this) }

  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  override fun onCreate() {
    super.onCreate()
    appScope.launch {
      val mode = themePreferences.themeMode.first()
      ThemePreferences.applyThemeMode(mode)
    }
  }
}
