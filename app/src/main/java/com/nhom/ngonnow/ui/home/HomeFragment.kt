package com.nhom.ngonnow.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.nhom.ngonnow.R
import com.nhom.ngonnow.core.UiState
import com.nhom.ngonnow.databinding.FragmentHomeBinding

/**
 * NGƯỜI 2: trang chủ. Tìm kiếm/lọc/sắp xếp chạy trên dữ liệu đã lưu (dùng được offline).
 * "Làm mới" cần mạng; offline thì báo và giữ nguyên menu đã lưu.
 */
class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by viewModels()
    private var categoryNames: List<String> = emptyList()

    private val sortOptions = listOf(
        "Tên A-Z" to FoodSort.NAME,
        "Giá thấp đến cao" to FoodSort.PRICE_LOW_HIGH,
        "Giá cao đến thấp" to FoodSort.PRICE_HIGH_LOW,
        "Đánh giá cao" to FoodSort.RATING,
        "Gần nhất" to FoodSort.DISTANCE,
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = FoodAdapter { food ->
            findNavController().navigate(R.id.action_home_to_detail, bundleOf("foodId" to food.id))
        }
        binding.foodList.layoutManager = LinearLayoutManager(requireContext())
        binding.foodList.adapter = adapter

        binding.searchInput.doAfterTextChanged { viewModel.setQuery(it?.toString().orEmpty()) }
        binding.btnRefresh.setOnClickListener { viewModel.refresh() }

        binding.sortSpinner.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item, sortOptions.map { it.first },
        )
        binding.sortSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, position: Int, id: Long) {
                viewModel.setSort(sortOptions[position].second)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        binding.categorySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, position: Int, id: Long) {
                categoryNames.getOrNull(position)?.let { viewModel.setCategory(it) }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        viewModel.categories.observe(viewLifecycleOwner) { categories ->
            categoryNames = categories.map { it.name }
            binding.categorySpinner.adapter = ArrayAdapter(
                requireContext(), android.R.layout.simple_spinner_dropdown_item,
                categories.map { "${it.icon} ${it.name}".trim() },
            )
            val index = categoryNames.indexOf(viewModel.selectedCategory)
            binding.categorySpinner.setSelection(if (index >= 0) index else 0)
        }
        viewModel.foods.observe(viewLifecycleOwner) { foods ->
            adapter.submitList(foods)
            binding.tvEmpty.visibility = if (foods.isEmpty()) View.VISIBLE else View.GONE
        }
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.progress.visibility = if (state is UiState.Loading) View.VISIBLE else View.GONE
            when (state) {
                is UiState.Error -> {
                    binding.tvStatus.text = state.message
                    binding.tvStatus.visibility = View.VISIBLE
                }
                else -> binding.tvStatus.visibility = View.GONE
            }
        }
    }

    override fun onDestroyView() {
        binding.foodList.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
