package com.example.ui.templates

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.R
import com.example.databinding.FragmentTemplatesBinding
import com.google.android.material.tabs.TabLayoutMediator

class TemplatesFragment : Fragment() {

  private var _binding: FragmentTemplatesBinding? = null
  private val binding get() = _binding!!

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View {
    _binding = FragmentTemplatesBinding.inflate(inflater, container, false)
    return binding.root
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)

    binding.viewPager.adapter = object : FragmentStateAdapter(this) {
      override fun getItemCount(): Int = 2
      override fun createFragment(position: Int): Fragment =
        if (position == 0) TemplatesTabFragment() else FrequentItemsTabFragment()
    }

    TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
      tab.setText(if (position == 0) R.string.tab_templates else R.string.tab_frequent)
    }.attach()
  }

  override fun onDestroyView() {
    super.onDestroyView()
    _binding = null
  }
}
