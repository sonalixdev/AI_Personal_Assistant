package com.sonali.aipersonalassistant.ui.adapter

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.children
import androidx.recyclerview.widget.RecyclerView
import com.sonali.aipersonalassistant.R
import com.sonali.aipersonalassistant.data.model.ChatMessage

class ChatAdapter(
    private val messages: MutableList<ChatMessage>
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    // When true, an extra "typing" row is shown after the last message.
    private var isTyping = false

    class ChatViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val tvMessage: TextView =
            itemView.findViewById(R.id.tvMessage)
    }

    class TypingViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        private val animators =
            itemView.findViewById<ViewGroup>(R.id.typingDots)
                .children
                .mapIndexed { index, dot ->
                    ObjectAnimator.ofFloat(dot, View.ALPHA, 0.25f, 1f).apply {
                        duration = 500
                        startDelay = index * 160L
                        repeatCount = ValueAnimator.INFINITE
                        repeatMode = ValueAnimator.REVERSE
                    }
                }
                .toList()

        fun start() = animators.forEach { it.start() }

        fun stop() = animators.forEach { it.cancel() }
    }

    override fun getItemViewType(position: Int): Int {
        return when {
            position == messages.size -> TYPE_TYPING
            messages[position].isUser -> TYPE_USER
            else -> TYPE_AI
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): RecyclerView.ViewHolder {

        val layout = when (viewType) {
            TYPE_USER -> R.layout.item_user_message
            TYPE_TYPING -> R.layout.item_typing
            else -> R.layout.item_ai_message
        }

        val view = LayoutInflater.from(parent.context)
            .inflate(layout, parent, false)

        return if (viewType == TYPE_TYPING) TypingViewHolder(view) else ChatViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int
    ) {
        if (holder is ChatViewHolder) {
            holder.tvMessage.text = messages[position].message
        }
    }

    override fun onViewAttachedToWindow(holder: RecyclerView.ViewHolder) {
        (holder as? TypingViewHolder)?.start()
    }

    override fun onViewDetachedFromWindow(holder: RecyclerView.ViewHolder) {
        (holder as? TypingViewHolder)?.stop()
    }

    override fun getItemCount(): Int = messages.size + if (isTyping) 1 else 0

    // The conversation only ever grows, so just the new tail is inserted.
    fun updateMessages(newMessages: List<ChatMessage>) {
        val oldSize = messages.size
        if (newMessages.size <= oldSize) return

        messages.addAll(newMessages.drop(oldSize))
        notifyItemRangeInserted(oldSize, newMessages.size - oldSize)
    }

    fun setTyping(typing: Boolean) {
        if (typing == isTyping) return

        isTyping = typing
        if (typing) {
            notifyItemInserted(messages.size)
        } else {
            notifyItemRemoved(messages.size)
        }
    }

    private companion object {
        const val TYPE_AI = 0
        const val TYPE_USER = 1
        const val TYPE_TYPING = 2
    }
}
