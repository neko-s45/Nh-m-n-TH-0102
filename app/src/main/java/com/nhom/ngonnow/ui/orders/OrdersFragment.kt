package com.nhom.ngonnow.ui.orders

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.nhom.ngonnow.R
import com.nhom.ngonnow.core.UiState
import com.nhom.ngonnow.databinding.FragmentOrdersBinding
import com.nhom.ngonnow.worker.OrderSyncScheduler

/**
 * NGƯỜI 3: 2 tab trong cùng màn hình.
 *  - Đơn của tôi: xem được offline (Room); "Làm mới" cần mạng.
 *  - Quán đã ăn: gộp từ lịch sử đơn, hoàn toàn offline.
 */
class OrdersFragment : Fragment() {
    private var _binding: FragmentOrdersBinding? = null
    private val binding get() = _binding!!
    private val viewModel: OrdersViewModel by viewModels()

    private val ordersAdapter = OrdersAdapter { viewModel.reorder(it.orderId) }
    private val eatenAdapter = EatenAdapter()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentOrdersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.ordersList.layoutManager = LinearLayoutManager(requireContext())

        binding.toggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) viewModel.showEaten.value = checkedId == R.id.btnTabEaten
        }
        binding.btnRefresh.setOnClickListener {
            viewModel.refresh()
            OrderSyncScheduler.enqueue(requireContext())
        }

        viewModel.showEaten.observe(viewLifecycleOwner) { render() }
        viewModel.orders.observe(viewLifecycleOwner) {
            ordersAdapter.submitList(it)
            render()
        }
        viewModel.eaten.observe(viewLifecycleOwner) {
            eatenAdapter.submitList(it)
            render()
        }
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.progress.visibility = if (state is UiState.Loading) View.VISIBLE else View.GONE
            if (state is UiState.Error) binding.tvHint.text = state.message
        }
        viewModel.message.observe(viewLifecycleOwner) { event ->
            event.getIfNotHandled()?.let { Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show() }
        }
    }

    /** Cập nhật danh sách, thông báo và trạng thái rỗng theo tab đang chọn. */
    private fun render() {
        val eaten = viewModel.showEaten.value == true
        if (binding.ordersList.adapter !== (if (eaten) eatenAdapter else ordersAdapter)) {
            binding.ordersList.adapter = if (eaten) eatenAdapter else ordersAdapter
        }
        binding.toggleGroup.check(if (eaten) R.id.btnTabEaten else R.id.btnTabOrders)
        binding.btnRefresh.visibility = if (eaten) View.GONE else View.VISIBLE
        binding.tvHint.text = if (eaten) {
            "Chạy hoàn toàn offline: tổng hợp từ các đơn đã lưu trên máy."
        } else {
            "Xem được khi offline. Bấm Làm mới (cần mạng) để lấy đơn từ máy chủ."
        }
        val empty = if (eaten) eatenAdapter.itemCount == 0 else ordersAdapter.itemCount == 0
        binding.tvEmpty.visibility = if (empty) View.VISIBLE else View.GONE
        binding.tvEmpty.text = if (eaten) "Chưa có quán nào. Hãy đặt món đầu tiên!" else "Chưa có đơn hàng nào."
    }

    override fun onDestroyView() {
        binding.ordersList.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
