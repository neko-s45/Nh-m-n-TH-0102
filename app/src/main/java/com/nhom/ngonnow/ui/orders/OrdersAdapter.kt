package com.nhom.ngonnow.ui.orders

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.nhom.ngonnow.data.local.OrderEntity
import com.nhom.ngonnow.databinding.ItemOrderBinding
import com.nhom.ngonnow.ui.cart.money
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class OrdersAdapter(private val onReorder: (OrderEntity) -> Unit) :
    ListAdapter<OrderEntity, OrdersAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        ItemOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false), onReorder,
    )

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    class Holder(private val b: ItemOrderBinding, private val onReorder: (OrderEntity) -> Unit) :
        RecyclerView.ViewHolder(b.root) {
        fun bind(order: OrderEntity) = with(b) {
            tvCode.text = "Đơn #${order.orderId.take(8).uppercase(Locale.ROOT)}"
            tvStatus.text = when (order.syncStatus) {
                "PENDING_SYNC" -> "Chờ đồng bộ"
                "REJECTED" -> "Máy chủ từ chối"
                else -> if (order.status == "CONFIRMED") "Đã xác nhận" else order.status
            }
            tvSummary.text = order.summary
            tvAddress.text = order.address
            tvTotal.text = money(order.totalAmount)
            tvDate.text = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("vi", "VN")).format(Date(order.createdAt))
            btnReorder.setOnClickListener { onReorder(order) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<OrderEntity>() {
        override fun areItemsTheSame(old: OrderEntity, new: OrderEntity) = old.orderId == new.orderId
        override fun areContentsTheSame(old: OrderEntity, new: OrderEntity) = old == new
    }
}
