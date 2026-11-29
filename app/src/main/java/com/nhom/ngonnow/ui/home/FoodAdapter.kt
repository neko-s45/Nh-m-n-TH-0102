package com.nhom.ngonnow.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.nhom.ngonnow.data.local.FoodEntity
import com.nhom.ngonnow.databinding.ItemFoodBinding

class FoodAdapter(private val onClick: (FoodEntity) -> Unit) :
    ListAdapter<FoodEntity, FoodAdapter.FoodViewHolder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        FoodViewHolder(ItemFoodBinding.inflate(LayoutInflater.from(parent.context), parent, false), onClick)

    override fun onBindViewHolder(holder: FoodViewHolder, position: Int) = holder.bind(getItem(position))

    class FoodViewHolder(private val b: ItemFoodBinding, private val onClick: (FoodEntity) -> Unit) :
        RecyclerView.ViewHolder(b.root) {
        fun bind(food: FoodEntity) = with(b) {
            tvDish.text = food.dish
            tvRestaurant.text = food.restaurant
            tvMeta.text = "★ ${food.rating} · ${food.timeText} · ${food.distanceText}"
            tvPrice.text = formatPrice(food.price)
            val hasDiscount = food.discount.isNotBlank() && food.originalPrice > food.price
            tvOriginal.visibility = if (hasDiscount) View.VISIBLE else View.GONE
            tvDiscount.visibility = if (hasDiscount) View.VISIBLE else View.GONE
            tvOriginal.text = formatPrice(food.originalPrice)
            tvOriginal.paintFlags = tvOriginal.paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
            tvDiscount.text = food.discount
            image.load(food.imageUrl)
            root.setOnClickListener { onClick(food) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<FoodEntity>() {
        override fun areItemsTheSame(old: FoodEntity, new: FoodEntity) = old.id == new.id
        override fun areContentsTheSame(old: FoodEntity, new: FoodEntity) = old == new
    }
}
