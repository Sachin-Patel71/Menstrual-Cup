package com.menstrualcup.app.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.menstrualcup.app.data.api.RetrofitClient
import com.menstrualcup.app.data.model.CupFeedbackRecord
import com.menstrualcup.app.data.prefs.SessionManager
import com.menstrualcup.app.databinding.ActivityCupHistoryBinding
import com.menstrualcup.app.databinding.ItemCupHistoryBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

class CupHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCupHistoryBinding
    private lateinit var sessionManager: SessionManager
    private val records = mutableListOf<CupFeedbackRecord>()
    private lateinit var adapter: CupHistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCupHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        adapter = CupHistoryAdapter(records)
        binding.rvCupHistory.layoutManager = LinearLayoutManager(this)
        binding.rvCupHistory.adapter = adapter

        fetchCupHistory()
    }

    private fun fetchCupHistory() {
        val token = "Bearer ${sessionManager.getToken()}"
        binding.progressBar.visibility = View.VISIBLE
        binding.rvCupHistory.visibility = View.GONE
        binding.tvEmpty.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.getCupFeedbackHistory(token)
                binding.progressBar.visibility = View.GONE
                if (response.isSuccessful && response.body() != null) {
                    records.clear()
                    records.addAll(response.body()!!.history.filter { it.usedCup })
                    if (records.isEmpty()) {
                        binding.tvEmpty.visibility = View.VISIBLE
                    } else {
                        binding.rvCupHistory.visibility = View.VISIBLE
                        adapter.notifyDataSetChanged()
                    }
                } else {
                    Toast.makeText(this@CupHistoryActivity, "Failed to load cup history", Toast.LENGTH_SHORT).show()
                    binding.tvEmpty.visibility = View.VISIBLE
                }
            } catch (e: Exception) {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this@CupHistoryActivity, "Network error", Toast.LENGTH_SHORT).show()
                binding.tvEmpty.visibility = View.VISIBLE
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

    inner class CupHistoryAdapter(private val items: List<CupFeedbackRecord>) :
        RecyclerView.Adapter<CupHistoryAdapter.ViewHolder>() {

        inner class ViewHolder(val binding: ItemCupHistoryBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemCupHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return ViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val record = items[position]

            
            val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
            val outputFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            val dateStr = try {
                val date = inputFormat.parse(record.createdAt)
                outputFormat.format(date!!)
            } catch (e: Exception) {
                record.createdAt
            }
            holder.binding.tvDate.text = dateStr

            holder.binding.tvInsertion.text = mapRatingToEmojiText(record.insertionEase, false)
            holder.binding.tvRemoval.text = mapRatingToEmojiText(record.removalEase, false)
            holder.binding.tvComfort.text = mapRatingToEmojiText(record.comfortLevel, true)

            if (!record.otherIssues.isNullOrEmpty()) {
                holder.binding.tvIssues.visibility = View.VISIBLE
                holder.binding.tvIssues.text = "Issues: ${record.otherIssues}"
            } else {
                holder.binding.tvIssues.visibility = View.GONE
            }
        }

        override fun getItemCount(): Int = items.size

        private fun mapRatingToEmojiText(rating: Int, isComfort: Boolean): String {
            if (isComfort) {
                return when (rating) {
                    1 -> "Very Uncomfortable 😡"
                    2 -> "Uncomfortable 😟"
                    3 -> "Neutral 😐"
                    4 -> "Comfortable 🙂"
                    5 -> "Very Comfortable 😍"
                    else -> "Unknown"
                }
            } else {
                return when (rating) {
                    1 -> "Very Difficult 😡"
                    2 -> "Difficult 😟"
                    3 -> "Neutral 😐"
                    4 -> "Easy 🙂"
                    5 -> "Very Easy 😍"
                    else -> "Unknown"
                }
            }
        }
    }
}
