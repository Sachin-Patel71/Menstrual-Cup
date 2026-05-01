package com.menstrualcup.app.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.menstrualcup.app.R
import com.menstrualcup.app.data.model.PeriodRecord
import java.text.SimpleDateFormat
import java.util.*

class HistoryAdapter(private val history: List<PeriodRecord>) :
    RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvDate: TextView = view.findViewById(R.id.tvHistoryDate)
        val tvStatus: TextView = view.findViewById(R.id.tvHistoryStatus)
        val tvFlow: TextView = view.findViewById(R.id.tvHistoryFlow)
        val tvSymptoms: TextView = view.findViewById(R.id.tvHistorySymptoms)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_history, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = history[position]
        holder.tvDate.text = formatDisplayDate(item.startDate)
        holder.tvStatus.text = "Status: ${item.status}"
        holder.tvFlow.text = "Flow: ${item.flow ?: "Medium"}"
        val symptomsStr = if (item.symptoms.isNullOrEmpty()) "None" else item.symptoms.joinToString(", ")
        holder.tvSymptoms.text = "Symptoms: $symptomsStr"
    }

    override fun getItemCount() = history.size

    private fun formatDisplayDate(dateStr: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = sdf.parse(dateStr)
            SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(date!!)
        } catch (e: Exception) { dateStr }
    }
}
