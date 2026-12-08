package com.example.ui.common

import android.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object Formatters {
  private val quantityFormat = DecimalFormat("#.##", DecimalFormatSymbols(Locale("hu", "HU")))

  fun formatQuantity(value: Double): String = quantityFormat.format(value)

  fun formatQuantityWithUnit(quantity: Double, unit: String): String =
    "${formatQuantity(quantity)} $unit".trim()

  fun parseQuantityInput(raw: String): Double? {
    val normalized = raw.trim().replace(',', '.')
    return normalized.toDoubleOrNull()?.takeIf { it > 0.0 }
  }

  fun parseColorSafe(hex: String, fallback: Int = Color.parseColor("#1B6B46")): Int =
    try {
      Color.parseColor(hex)
    } catch (_: IllegalArgumentException) {
      fallback
    }
}

class SimpleViewModelFactory<T : ViewModel>(
  private val creator: () -> T
) : ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = creator() as VM
}
