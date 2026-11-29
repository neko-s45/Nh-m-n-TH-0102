package com.nhom.ngonnow.ui.detail

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.nhom.ngonnow.data.local.ReviewEntity
import com.nhom.ngonnow.databinding.ItemReviewBinding

class ReviewAdapter : ListAdapter<ReviewEntity, ReviewAdapter.Holder>(Diff) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemReviewBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    class Holder(private val b: ItemReviewBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: ReviewEntity) = with(b) {
            tvUser.text = item.userName
            tvStars.text = "★".repeat(item.rating)
            tvText.text = item.text
            val pending = when {
                item.rejected -> "BỊ TỪ CHỐI"
                !item.synced -> "CHỜ GỬI"
                else -> ""
            }
            tvPending.text = pending
            tvPending.visibility = if (pending.isEmpty()) View.GONE else View.VISIBLE
        }
    }

    private object Diff : DiffUtil.ItemCallback<ReviewEntity>() {
        override fun areItemsTheSame(old: ReviewEntity, new: ReviewEntity) = old.id == new.id
        override fun areContentsTheSame(old: ReviewEntity, new: ReviewEntity) = old == new
    }
}
