package com.sonali.aipersonalassistant.ui.adapter

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.text.Spanned
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.children
import androidx.recyclerview.widget.RecyclerView
import com.sonali.aipersonalassistant.R
import com.sonali.aipersonalassistant.data.model.ChatMessage
import io.noties.markwon.Markwon
import io.noties.markwon.SoftBreakAddsNewLinePlugin

class ChatAdapter(
    context: Context,
    private val messages: MutableList<ChatMessage>,
    private val onLongClick: (text: String) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    // When true, an extra "typing" row is shown after the last message.
    private var isTyping = false

    private var chatId: String? = null

    private val markwon = Markwon.builder(context)
        .usePlugin(SoftBreakAddsNewLinePlugin.create())
        .build()

    // Kept so that scrolling does not format the same reply again.
    private val formattedReplies = mutableMapOf<String, Spanned>()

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
            val message = messages[position]

            if (message.isUser) {
                holder.tvMessage.text = message.message
            } else {
                markwon.setParsedMarkdown(holder.tvMessage, format(message.message))
            }

            // Copies what is shown, without the formatting symbols.
            holder.tvMessage.setOnLongClickListener {
                onLongClick(holder.tvMessage.text.toString())
                true
            }
        }
    }

    private fun format(reply: String): Spanned =
        formattedReplies.getOrPut(reply) { markwon.toMarkdown(tablesToLists(reply)) }

    override fun onViewAttachedToWindow(holder: RecyclerView.ViewHolder) {
        (holder as? TypingViewHolder)?.start()
    }

    override fun onViewDetachedFromWindow(holder: RecyclerView.ViewHolder) {
        (holder as? TypingViewHolder)?.stop()
    }

    override fun getItemCount(): Int = messages.size + if (isTyping) 1 else 0

    fun show(newChatId: String, newMessages: List<ChatMessage>, typing: Boolean) {

        if (newChatId != chatId) {
            // A different chat is swapped in at once, without animating each message.
            chatId = newChatId
            formattedReplies.clear()
            messages.clear()
            messages.addAll(newMessages)
            isTyping = typing
            notifyDataSetChanged()
            return
        }

        if (!typing) setTyping(false)
        addNewMessages(newMessages)
        if (typing) setTyping(true)
    }

    private fun addNewMessages(newMessages: List<ChatMessage>) {
        val oldSize = messages.size
        if (newMessages.size <= oldSize) return

        messages.addAll(newMessages.drop(oldSize))
        notifyItemRangeInserted(oldSize, newMessages.size - oldSize)
    }

    private fun setTyping(typing: Boolean) {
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
