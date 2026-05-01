package com.menstrualcup.app.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.menstrualcup.app.R
import com.menstrualcup.app.data.model.ForumPost

class ForumAdapter(
    private var posts: List<ForumPost>,
    private val currentUserId: String?,
    private val onPostClicked: (ForumPost) -> Unit
) : RecyclerView.Adapter<ForumAdapter.ForumViewHolder>() {

    fun updateData(newPosts: List<ForumPost>) {
        posts = newPosts
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ForumViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_forum_post, parent, false)
        return ForumViewHolder(view)
    }

    override fun onBindViewHolder(holder: ForumViewHolder, position: Int) {
        val post = posts[position]
        holder.bind(post)
    }

    override fun getItemCount() = posts.size

    inner class ForumViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvAuthor: TextView = itemView.findViewById(R.id.tvAuthor)
        private val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        private val tvQuestion: TextView = itemView.findViewById(R.id.tvQuestion)
        private val chipCategory: com.google.android.material.chip.Chip = itemView.findViewById(R.id.chipCategory)
        private val tvReplyCount: TextView = itemView.findViewById(R.id.tvReplyCount)

        fun bind(post: ForumPost) {
            tvAuthor.text = post.anonymousName
            tvQuestion.text = post.question
            chipCategory.text = post.category
            
            val shortDate = post.createdAt.split("T").firstOrNull() ?: post.createdAt
            tvDate.text = shortDate
            
            val replyCount = post.replies.size
            tvReplyCount.text = if (replyCount == 1) "1 reply" else "$replyCount replies"

            itemView.setOnClickListener {
                onPostClicked(post)
            }
        }
    }
}
