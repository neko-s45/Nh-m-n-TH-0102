package com.nhom.ngonnow.ui.checkout

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.nhom.ngonnow.R
import com.nhom.ngonnow.core.UiState
import com.nhom.ngonnow.databinding.FragmentCheckoutBinding
import com.nhom.ngonnow.worker.OrderSyncScheduler

/** NGƯỜI 3: thanh toán. COD đặt được cả khi offline (tự gửi khi có mạng); thanh toán online cần mạng. */
class CheckoutFragment : Fragment() {
    private var _binding: FragmentCheckoutBinding? = null
    private val binding get() = _binding!!
    private val viewModel: CheckoutViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCheckoutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.paymentInfo.text =
            "COD: đặt được cả khi offline, đơn sẽ tự gửi khi có mạng. Thanh toán online cần kết nối mạng và cổng thanh toán của máy chủ."

        // Tự điền từ hồ sơ của Người 1 (chỉ điền khi ô còn trống để không ghi đè người dùng đang gõ)
        viewModel.profile.observe(viewLifecycleOwner) { profile ->
            if (profile == null) return@observe
            if (binding.customerName.text.isNullOrBlank()) binding.customerName.setText(profile.name)
            if (binding.phone.text.isNullOrBlank()) binding.phone.setText(profile.phone)
        }
        viewModel.addresses.observe(viewLifecycleOwner) { list ->
            val first = list.firstOrNull() ?: return@observe
            if (binding.address.text.isNullOrBlank()) binding.address.setText(first.line)
        }

        binding.placeOrderButton.setOnClickListener {
            if (binding.paymentOnline.isChecked) {
                toast("Thanh toán online chưa được cấu hình. Vui lòng chọn COD.")
                return@setOnClickListener
            }
            viewModel.placeCod(
                binding.customerName.text?.toString().orEmpty(),
                binding.phone.text?.toString().orEmpty(),
                binding.address.text?.toString().orEmpty(),
                binding.note.text?.toString().orEmpty(),
            )
        }

        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.placeOrderButton.isEnabled = state !is UiState.Loading
            when (state) {
                is UiState.Success -> {
                    OrderSyncScheduler.enqueue(requireContext())
                    toast("Đã tạo đơn ${state.data.take(8)}. Đơn sẽ đồng bộ khi có mạng.")
                    viewModel.consumed()
                    findNavController().navigate(R.id.action_checkout_to_orders)
                }
                is UiState.Error -> {
                    toast(state.message)
                    viewModel.consumed()
                }
                else -> Unit
            }
        }
    }

    private fun toast(text: String) = Toast.makeText(requireContext(), text, Toast.LENGTH_LONG).show()

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
