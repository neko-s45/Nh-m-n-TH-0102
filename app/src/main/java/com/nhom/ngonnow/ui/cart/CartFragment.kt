package com.nhom.ngonnow.ui.cart

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.nhom.ngonnow.R
import com.nhom.ngonnow.databinding.FragmentCartBinding

/** NGƯỜI 3: giỏ hàng. Dùng được khi offline. */
class CartFragment : Fragment() {
    private var _binding: FragmentCartBinding? = null
    private val binding get() = _binding!!
    private val viewModel: CartViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCartBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = CartAdapter(
            onQuantity = { item, quantity -> viewModel.changeQuantity(item.foodId, quantity) },
            onRemove = { item -> viewModel.remove(item.foodId) },
        )
        binding.cartList.layoutManager = LinearLayoutManager(requireContext())
        binding.cartList.adapter = adapter

        viewModel.cart.observe(viewLifecycleOwner) { state ->
            adapter.submitList(state.items)
            binding.tvTotal.text = money(state.total)
            binding.tvEmpty.visibility = if (state.isEmpty) View.VISIBLE else View.GONE
            binding.btnCheckout.isEnabled = !state.isEmpty
        }
        binding.btnCheckout.setOnClickListener {
            findNavController().navigate(R.id.action_cart_to_checkout)
        }
    }

    override fun onDestroyView() {
        binding.cartList.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
