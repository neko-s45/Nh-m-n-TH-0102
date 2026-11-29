package com.nhom.ngonnow.ui.orders

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.nhom.ngonnow.data.local.EatenRestaurant
import com.nhom.ngonnow.databinding.ItemEatenBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Danh sách quán đã ăn (gộp từ lịch sử đơn trong Room). */
class EatenAdapter : ListAdapter<EatenRestaurant, EatenAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemEatenBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(getItem(position))
    }

    class Holder(private val b: ItemEatenBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: EatenRestaurant) = with(b) {
            tvRestaurant.text = item.restaurant
            tvInfo.text = "Đã đặt ${item.orderCount} lần · ${item.dishCount} món"
            tvLast.text = "Gần nhất: " + SimpleDateFormat("dd/MM/yyyy", Locale("vi", "VN")).format(Date(item.lastAt))
            image.load(item.imageUrl)
        }
    }

    private object Diff : DiffUtil.ItemCallback<EatenRestaurant>() {
        override fun areItemsTheSame(old: EatenRestaurant, new: EatenRestaurant) = old.restaurant == new.restaurant
        override fun areContentsTheSame(old: EatenRestaurant, new: EatenRestaurant) = old == new
    }
}
