package com.sonali.aipersonalassistant.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.sonali.aipersonalassistant.databinding.ItemHistoryBinding

data class HistoryItem(
    val chatId: String,
    val title: String,
    val isOpen: Boolean
)

class HistoryAdapter(
    private val onClick: (chatId: String) -> Unit,
    private val onDelete: (chat: HistoryItem) -> Unit
) : ListAdapter<HistoryItem, HistoryAdapter.HistoryViewHolder>(DiffCallback) {

    class HistoryViewHolder(val binding: ItemHistoryBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {

        val inflater = LayoutInflater.from(parent.context)

        return HistoryViewHolder(ItemHistoryBinding.inflate(inflater, parent, false))
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        val item = getItem(position)
        holder.binding.tvChatTitle.text = item.title
        holder.itemView.isSelected = item.isOpen
        holder.itemView.setOnClickListener { onClick(item.chatId) }
        holder.binding.btnDeleteChat.setOnClickListener { onDelete(item) }
    }

    private object DiffCallback : DiffUtil.ItemCallback<HistoryItem>() {

        override fun areItemsTheSame(oldItem: HistoryItem, newItem: HistoryItem) =
            oldItem.chatId == newItem.chatId

        override fun areContentsTheSame(oldItem: HistoryItem, newItem: HistoryItem) =
            oldItem == newItem
    }
}
