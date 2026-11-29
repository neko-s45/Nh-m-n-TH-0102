package com.nhom.ngonnow.ui.cart

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.nhom.ngonnow.data.local.CartItemEntity
import com.nhom.ngonnow.databinding.ItemCartBinding

class CartAdapter(
    private val onQuantity: (CartItemEntity, Int) -> Unit,
    private val onRemove: (CartItemEntity) -> Unit,
) : ListAdapter<CartItemEntity, CartAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        ItemCartBinding.inflate(LayoutInflater.from(parent.context), parent, false), onQuantity, onRemove,
    )

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    class Holder(
        private val b: ItemCartBinding,
        private val onQuantity: (CartItemEntity, Int) -> Unit,
        private val onRemove: (CartItemEntity) -> Unit,
    ) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: CartItemEntity) = with(b) {
            tvDish.text = item.dish
            tvRestaurant.text = item.restaurant
            tvPrice.text = money(item.unitPrice)
            tvQty.text = item.quantity.toString()
            image.load(item.imageUrl)
            btnMinus.setOnClickListener { onQuantity(item, item.quantity - 1) }
            btnPlus.setOnClickListener { onQuantity(item, item.quantity + 1) }
            btnRemove.setOnClickListener { onRemove(item) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<CartItemEntity>() {
        override fun areItemsTheSame(old: CartItemEntity, new: CartItemEntity) = old.foodId == new.foodId
        override fun areContentsTheSame(old: CartItemEntity, new: CartItemEntity) = old == new
    }
}
