package com.nhom.ngonnow.ui.detail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import com.nhom.ngonnow.databinding.FragmentDetailBinding
import com.nhom.ngonnow.ui.home.formatPrice

/** NGƯỜI 2: chi tiết món. Nhận đối số "foodId" từ nav_graph (SavedStateHandle của ViewModel tự đọc). */
class DetailFragment : Fragment() {
    private var _binding: FragmentDetailBinding? = null
    private val binding get() = _binding!!
    private val viewModel: DetailViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val reviewAdapter = ReviewAdapter()
        binding.reviewList.layoutManager = LinearLayoutManager(requireContext())
        binding.reviewList.adapter = reviewAdapter

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnAddToCart.setOnClickListener { viewModel.addToCart() }
        binding.btnSubmitReview.setOnClickListener {
            viewModel.submitReview(
                rating = binding.ratingBar.rating.toInt(),
                text = binding.reviewInput.text?.toString().orEmpty(),
            )
        }

        viewModel.food.observe(viewLifecycleOwner) { food ->
            if (food == null) return@observe
            binding.tvDish.text = food.dish
            binding.tvRestaurant.text = food.restaurant
            binding.tvMeta.text = "★ ${food.rating} · ${food.timeText} · ${food.distanceText}"
            binding.tvPrice.text = formatPrice(food.price)
            val hasDiscount = food.discount.isNotBlank() && food.originalPrice > food.price
            binding.tvOriginal.visibility = if (hasDiscount) View.VISIBLE else View.GONE
            binding.tvDiscount.visibility = if (hasDiscount) View.VISIBLE else View.GONE
            binding.tvOriginal.text = formatPrice(food.originalPrice)
            binding.tvOriginal.paintFlags = binding.tvOriginal.paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
            binding.tvDiscount.text = food.discount
            binding.foodImage.load(food.imageUrl)
            binding.tvOrigin.text = food.origin
            binding.tvStory.text = food.story
            binding.tvIngredients.text = "Nguyên liệu:\n" + food.ingredients.lines().joinToString("\n") { "• $it" }
            binding.tvProcess.text = "Cách làm:\n" + food.process.lines().withIndex().joinToString("\n") { "${it.index + 1}. ${it.value}" }
        }
        viewModel.reviews.observe(viewLifecycleOwner) { reviews ->
            reviewAdapter.submitList(reviews)
            binding.tvNoReview.visibility = if (reviews.isEmpty()) View.VISIBLE else View.GONE
        }
        viewModel.message.observe(viewLifecycleOwner) { event ->
            event.getIfNotHandled()?.let { message ->
                Toast.makeText(requireContext(), message.text, Toast.LENGTH_SHORT).show()
                if (message.clearInput) binding.reviewInput.text?.clear()
            }
        }
    }

    override fun onDestroyView() {
        binding.reviewList.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
