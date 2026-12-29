package com.sonali.aipersonalassistant.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.sonali.aipersonalassistant.R

data class HistoryItem(
    val chatId: String,
    val title: String,
    val isOpen: Boolean
)

class HistoryAdapter(
    private val onClick: (chatId: String) -> Unit,
    private val onDelete: (chat: HistoryItem) -> Unit
) : ListAdapter<HistoryItem, HistoryAdapter.HistoryViewHolder>(DiffCallback) {

    class HistoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitle: TextView = itemView.findViewById(R.id.tvChatTitle)
        val btnDelete: View = itemView.findViewById(R.id.btnDeleteChat)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_history, parent, false)

        return HistoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        val item = getItem(position)
        holder.tvTitle.text = item.title
        holder.itemView.isSelected = item.isOpen
        holder.itemView.setOnClickListener { onClick(item.chatId) }
        holder.btnDelete.setOnClickListener { onDelete(item) }
    }

    private object DiffCallback : DiffUtil.ItemCallback<HistoryItem>() {

        override fun areItemsTheSame(oldItem: HistoryItem, newItem: HistoryItem) =
            oldItem.chatId == newItem.chatId

        override fun areContentsTheSame(oldItem: HistoryItem, newItem: HistoryItem) =
            oldItem == newItem
    }
}
