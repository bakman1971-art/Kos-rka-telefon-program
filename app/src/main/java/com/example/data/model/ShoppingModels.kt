package com.example.data.model

import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import com.example.R

enum class ItemCategory(
  @StringRes val labelRes: Int,
  @ColorRes val badgeBgRes: Int,
  @ColorRes val badgeTextRes: Int,
  val sortIndex: Int
) {
  PRODUCE(
    labelRes = R.string.category_produce,
    badgeBgRes = R.color.cat_produce_bg,
    badgeTextRes = R.color.cat_produce_fg,
    sortIndex = 0
  ),
  BAKERY(
    labelRes = R.string.category_bakery,
    badgeBgRes = R.color.cat_bakery_bg,
    badgeTextRes = R.color.cat_bakery_fg,
    sortIndex = 1
  ),
  DAIRY(
    labelRes = R.string.category_dairy,
    badgeBgRes = R.color.cat_dairy_bg,
    badgeTextRes = R.color.cat_dairy_fg,
    sortIndex = 2
  ),
  MEAT(
    labelRes = R.string.category_meat,
    badgeBgRes = R.color.cat_meat_bg,
    badgeTextRes = R.color.cat_meat_fg,
    sortIndex = 3
  ),
  PANTRY(
    labelRes = R.string.category_pantry,
    badgeBgRes = R.color.cat_pantry_bg,
    badgeTextRes = R.color.cat_pantry_fg,
    sortIndex = 4
  ),
  DRINKS(
    labelRes = R.string.category_drinks,
    badgeBgRes = R.color.cat_drinks_bg,
    badgeTextRes = R.color.cat_drinks_fg,
    sortIndex = 5
  ),
  HOUSEHOLD(
    labelRes = R.string.category_household,
    badgeBgRes = R.color.cat_household_bg,
    badgeTextRes = R.color.cat_household_fg,
    sortIndex = 6
  ),
  OTHER(
    labelRes = R.string.category_other,
    badgeBgRes = R.color.cat_other_bg,
    badgeTextRes = R.color.cat_other_fg,
    sortIndex = 7
  )
}

enum class ThemeMode(val key: String) {
  SYSTEM("system"),
  LIGHT("light"),
  DARK("dark");

  companion object {
    fun fromKey(key: String?): ThemeMode =
      entries.firstOrNull { it.key == key } ?: SYSTEM
  }
}

object ShoppingDefaults {
  val units = listOf("db", "kg", "dkg", "g", "l", "ml", "csomag", "üveg", "doboz")

  val listColors = listOf(
    "#1B6B46",
    "#C85A32",
    "#2A628F",
    "#8E5B3E",
    "#6B4E9B",
    "#B67B1D"
  )

  val storePresets = listOf(
    "Szupermarket",
    "Piac",
    "Pékség",
    "Gyógyszertár",
    "Drogéria",
    "Hétvégi alkalom",
    "Egyéb"
  )
}
