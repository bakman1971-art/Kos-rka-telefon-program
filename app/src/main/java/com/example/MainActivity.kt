package com.example

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.data.model.ThemeMode
import com.example.data.preferences.ThemePreferences
import com.example.databinding.ActivityMainBinding
import com.example.ui.detail.ListDetailFragment
import com.example.ui.lists.ListsFragment
import com.example.ui.templates.TemplatesFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

  private lateinit var binding: ActivityMainBinding

  private val themePreferences: ThemePreferences by lazy {
    (application as KosarkaApplication).themePreferences
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)
    binding = ActivityMainBinding.inflate(layoutInflater)
    setContentView(binding.root)

    applyEdgeToEdgeInsets()
    setupToolbar()
    setupBottomNavigation()

    supportFragmentManager.addOnBackStackChangedListener {
      syncChromeWithBackStack()
    }

    if (savedInstanceState == null) {
      showRootFragment(ListsFragment(), TAG_LISTS)
    } else {
      syncChromeWithBackStack()
    }
  }

  private var systemBarBottomInset: Int = 0

  private fun applyEdgeToEdgeInsets() {
    ViewCompat.setOnApplyWindowInsetsListener(binding.mainRoot) { _, insets ->
      val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
      systemBarBottomInset = systemBars.bottom
      binding.appBar.updatePadding(top = systemBars.top)
      binding.bottomNavigation.updatePadding(bottom = systemBars.bottom)
      val inDetail = supportFragmentManager.backStackEntryCount > 0
      binding.fragmentContainer.updatePadding(bottom = if (inDetail) systemBars.bottom else 0)
      insets
    }
  }

  private fun setupToolbar() {
    binding.toolbar.setNavigationOnClickListener {
      onBackPressedDispatcher.onBackPressed()
    }
    binding.toolbar.setOnMenuItemClickListener { menuItem ->
      when (menuItem.itemId) {
        R.id.action_theme -> {
          showThemePickerDialog()
          true
        }
        else -> {
          val detailFragment =
            supportFragmentManager.findFragmentById(R.id.fragment_container) as? ListDetailFragment
          detailFragment?.onToolbarMenuAction(menuItem.itemId) ?: false
        }
      }
    }
  }

  private fun setupBottomNavigation() {
    binding.bottomNavigation.setOnItemSelectedListener { item ->
      if (supportFragmentManager.backStackEntryCount > 0) {
        supportFragmentManager.popBackStack()
      }
      when (item.itemId) {
        R.id.nav_lists -> {
          showRootFragment(ListsFragment(), TAG_LISTS)
          true
        }
        R.id.nav_templates -> {
          showRootFragment(TemplatesFragment(), TAG_TEMPLATES)
          true
        }
        else -> false
      }
    }
  }

  private fun showRootFragment(fragment: Fragment, tag: String) {
    val existing = supportFragmentManager.findFragmentByTag(tag)
    val tx = supportFragmentManager.beginTransaction()
    supportFragmentManager.fragments.forEach { current ->
      if (current.isAdded && current !is ListDetailFragment) {
        tx.hide(current)
      }
    }
    if (existing != null) {
      tx.show(existing)
    } else {
      tx.add(R.id.fragment_container, fragment, tag)
    }
    tx.commit()
    syncChromeWithBackStack()
  }

  fun openListDetail(listId: Long, listName: String) {
    supportFragmentManager.beginTransaction()
      .setReorderingAllowed(true)
      .replace(R.id.fragment_container, ListDetailFragment.newInstance(listId), TAG_DETAIL)
      .addToBackStack(TAG_DETAIL)
      .commit()
    binding.toolbar.title = listName
  }

  fun updateDetailTitle(title: String) {
    if (supportFragmentManager.findFragmentById(R.id.fragment_container) is ListDetailFragment) {
      binding.toolbar.title = title
    }
  }

  private fun syncChromeWithBackStack() {
    val inDetail = supportFragmentManager.backStackEntryCount > 0
    binding.bottomNavigation.visibility = if (inDetail) View.GONE else View.VISIBLE
    binding.fragmentContainer.updatePadding(bottom = if (inDetail) systemBarBottomInset else 0)
    binding.toolbar.menu.clear()
    if (inDetail) {
      binding.toolbar.setNavigationIcon(R.drawable.ic_back_24)
      binding.toolbar.setNavigationContentDescription(R.string.cd_back)
      binding.toolbar.subtitle = null
      binding.toolbar.inflateMenu(R.menu.menu_list_detail_toolbar)
    } else {
      binding.toolbar.navigationIcon = null
      binding.toolbar.title = getString(R.string.app_name)
      binding.toolbar.subtitle = getString(R.string.developer_credit)
      binding.toolbar.inflateMenu(R.menu.menu_main_toolbar)
    }
  }

  private fun showThemePickerDialog() {
    lifecycleScope.launch {
      val currentMode = themePreferences.themeMode.first()
      val modes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
      val labels = arrayOf(
        getString(R.string.theme_system),
        getString(R.string.theme_light),
        getString(R.string.theme_dark)
      )
      val checkedIndex = modes.indexOf(currentMode).coerceAtLeast(0)

      MaterialAlertDialogBuilder(this@MainActivity)
        .setTitle(R.string.theme_dialog_title)
        .setSingleChoiceItems(labels, checkedIndex) { dialog, which ->
          val selected = modes[which]
          lifecycleScope.launch {
            themePreferences.setThemeMode(selected)
          }
          dialog.dismiss()
        }
        .setNegativeButton(R.string.btn_cancel, null)
        .show()
    }
  }

  companion object {
    private const val TAG_LISTS = "tag_lists"
    private const val TAG_TEMPLATES = "tag_templates"
    private const val TAG_DETAIL = "tag_detail"
  }
}
