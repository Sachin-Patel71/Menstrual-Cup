package com.menstrualcup.app.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.menstrualcup.app.R
import com.menstrualcup.app.data.model.ForumReply

class ForumRepliesAdapter(
    private var replies: List<ForumReply>
) : RecyclerView.Adapter<ForumRepliesAdapter.ReplyViewHolder>() {

    fun updateData(newReplies: List<ForumReply>) {
        replies = newReplies
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReplyViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_forum_reply, parent, false)
        return ReplyViewHolder(view)
    }

    override fun onBindViewHolder(holder: ReplyViewHolder, position: Int) {
        val reply = replies[position]
        holder.bind(reply)
    }

    override fun getItemCount() = replies.size

    inner class ReplyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvAuthor: TextView = itemView.findViewById(R.id.tvReplyAuthor)
        private val tvText: TextView = itemView.findViewById(R.id.tvReplyText)

        fun bind(reply: ForumReply) {
            tvAuthor.text = reply.anonymousName
            tvText.text = reply.text
        }
    }
}
