package com.menstrualcup.app.ui.home

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.switchmaterial.SwitchMaterial
import com.menstrualcup.app.R
import com.menstrualcup.app.data.api.RetrofitClient
import com.menstrualcup.app.data.model.ForumPost
import com.menstrualcup.app.data.model.ForumPostRequest
import com.menstrualcup.app.data.model.ForumReplyRequest
import com.menstrualcup.app.data.prefs.SessionManager
import com.menstrualcup.app.databinding.ActivityPeerSupportBinding
import kotlinx.coroutines.launch

class PeerSupportActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPeerSupportBinding
    private lateinit var sessionManager: SessionManager
    private lateinit var feedAdapter: ForumAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPeerSupportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        sessionManager = SessionManager(this)

        setupRecyclerView()
        
        binding.fabAskQuestion.setOnClickListener {
            showAskQuestionDialog()
        }

        fetchPosts()
    }

    private fun setupRecyclerView() {
        feedAdapter = ForumAdapter(
            posts = emptyList(),
            currentUserId = sessionManager.getUserId(),
            onPostClicked = { post ->
                showThreadDialog(post)
            }
        )
        binding.rvForumFeed.layoutManager = LinearLayoutManager(this)
        binding.rvForumFeed.adapter = feedAdapter
    }

    private fun showDeleteConfirmation(post: ForumPost) {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.Theme_MenstrualCupApp)
            .setTitle("Delete Question?")
            .setMessage("Are you sure you want to remove this anonymous question? This action cannot be undone.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                deletePost(post._id)
            }
            .show()
    }

    private fun deletePost(postId: String) {
        val token = "Bearer ${sessionManager.getToken()}"
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.deleteForumPost(token, postId)
                if (response.isSuccessful) {
                    Toast.makeText(this@PeerSupportActivity, "Question removed.", Toast.LENGTH_SHORT).show()
                    fetchPosts()
                } else {
                    Toast.makeText(this@PeerSupportActivity, "Delete failed.", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@PeerSupportActivity, "Network error", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun fetchPosts() {
        val token = "Bearer ${sessionManager.getToken()}"
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.getForumPosts(token)
                if (response.isSuccessful && response.body() != null) {
                    val posts = response.body()!!.posts
                    feedAdapter.updateData(posts)
                    binding.emptyState.visibility = if (posts.isEmpty()) View.VISIBLE else View.GONE
                } else {
                    Toast.makeText(this@PeerSupportActivity, "Failed to load community.", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@PeerSupportActivity, "Network error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showAskQuestionDialog() {
        val dialog = BottomSheetDialog(this, R.style.Theme_MenstrualCupApp)
        val view = layoutInflater.inflate(R.layout.dialog_ask_question, null)
        dialog.setContentView(view)

        val etQuestion = view.findViewById<EditText>(R.id.etQuestion)
        val spinnerCategory = view.findViewById<Spinner>(R.id.spinnerCategory)
        val switchAnonymous = view.findViewById<SwitchMaterial>(R.id.switchAnonymous)
        val btnSubmit = view.findViewById<View>(R.id.btnSubmitQuestion)

        btnSubmit.setOnClickListener {
            val qText = etQuestion.text.toString().trim()
            if (qText.isEmpty()) {
                Toast.makeText(this, "Please type a question", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            val cat = spinnerCategory.selectedItem.toString()
            val isAnon = switchAnonymous.isChecked

            postQuestion(qText, cat, isAnon, dialog)
        }

        dialog.show()
    }

    private fun postQuestion(question: String, category: String, isAnonymous: Boolean, dialog: BottomSheetDialog) {
        val token = "Bearer ${sessionManager.getToken()}"
        val request = ForumPostRequest(question, category, isAnonymous)
        
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.createForumPost(token, request)
                if (response.isSuccessful) {
                    Toast.makeText(this@PeerSupportActivity, "Question posted!", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                    fetchPosts() // Refresh feed
                } else {
                    Toast.makeText(this@PeerSupportActivity, "Failed to post", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@PeerSupportActivity, "Network error", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showThreadDialog(post: ForumPost) {
        val dialog = BottomSheetDialog(this, R.style.Theme_MenstrualCupApp)
        val view = layoutInflater.inflate(R.layout.dialog_forum_replies, null)
        dialog.setContentView(view)

        val tvOriginal = view.findViewById<TextView>(R.id.tvOriginalQuestion)
        val rvReplies = view.findViewById<RecyclerView>(R.id.rvReplies)
        val etReply = view.findViewById<EditText>(R.id.etReply)
        val btnSend = view.findViewById<View>(R.id.btnSendReply)

        tvOriginal.text = "${post.anonymousName} asks:\n\n${post.question}"

        val repliesAdapter = ForumRepliesAdapter(post.replies)
        rvReplies.layoutManager = LinearLayoutManager(this)
        rvReplies.adapter = repliesAdapter

        btnSend.setOnClickListener {
            val text = etReply.text.toString().trim()
            if (text.isNotEmpty()) {
                postReply(post._id, text, dialog, etReply)
            }
        }

        dialog.show()
    }

    private fun postReply(postId: String, text: String, dialog: BottomSheetDialog, etReply: EditText) {
        val token = "Bearer ${sessionManager.getToken()}"
        // For simplicity, we make all replies strictly anonymous to protect privacy and encourage answers.
        val request = ForumReplyRequest(text, true) 
        
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.addForumReply(token, postId, request)
                if (response.isSuccessful) {
                    etReply.text.clear()
                    Toast.makeText(this@PeerSupportActivity, "Reply added!", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                    fetchPosts() // Refresh feed to show new reply count
                } else {
                    Toast.makeText(this@PeerSupportActivity, "Failed to reply", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@PeerSupportActivity, "Network error", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
