package com.menstrualcup.app.ui.home

import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.menstrualcup.app.data.api.RetrofitClient
import com.menstrualcup.app.data.model.PeriodRecord
import com.menstrualcup.app.data.prefs.SessionManager
import com.menstrualcup.app.databinding.ActivityHistoryBinding
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        binding.rvHistory.layoutManager = LinearLayoutManager(this)

        binding.btnExport.setOnClickListener {
            exportHistory()
        }

        fetchHistory()
        fetchStats()
    }

    private var currentHistory: List<PeriodRecord> = emptyList()

    private fun fetchStats() {
        val token = "Bearer ${sessionManager.getToken()}"
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.getPeriodStats(token)
                if (response.isSuccessful && response.body() != null) {
                    val stats = response.body()!!
                    binding.tvTotalPeriods.text = stats.totalPeriods.toString()
                    binding.tvCupUsed.text = stats.cupUsedCount.toString()
                    binding.tvCupPercentage.text = "${stats.percentage}%"
                }
            } catch (e: Exception) { }
        }
    }

    private fun fetchHistory() {
        val token = "Bearer ${sessionManager.getToken()}"
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.getPeriodHistory(token)
                if (response.isSuccessful && response.body() != null) {
                    currentHistory = response.body()!!.history
                    setupChart(currentHistory)
                    binding.rvHistory.adapter = HistoryAdapter(currentHistory)
                } else {
                    Toast.makeText(this@HistoryActivity, "Failed to load history", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@HistoryActivity, "Network error", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun exportHistory() {
        if (currentHistory.isEmpty()) {
            Toast.makeText(this, "No history to export", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val pdfDocument = android.graphics.pdf.PdfDocument()
            val paint = android.graphics.Paint()
            val titlePaint = android.graphics.Paint()
            
            
            val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            
            titlePaint.textAlign = android.graphics.Paint.Align.CENTER
            titlePaint.textSize = 24f
            titlePaint.isFakeBoldText = true
            canvas.drawText("🌸 MENSTRUAL CYCLE REPORT 🌸", 297f, 60f, titlePaint)

            paint.textSize = 12f
            canvas.drawText("User: ${sessionManager.getUserName()}", 40f, 100f, paint)
            canvas.drawText("Date Generated: ${SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())}", 40f, 120f, paint)

            
            paint.isFakeBoldText = true
            canvas.drawText("Start Date", 40f, 160f, paint)
            canvas.drawText("Flow", 180f, 160f, paint)
            canvas.drawText("Symptoms", 300f, 160f, paint)
            paint.isFakeBoldText = false
            canvas.drawLine(40f, 170f, 550f, 170f, paint)

            
            var yPos = 190f
            currentHistory.takeLast(20).forEach {
                canvas.drawText(it.startDate, 40f, yPos, paint)
                canvas.drawText(it.flow ?: "Medium", 180f, yPos, paint)
                val symptoms = if (it.symptoms.isNullOrEmpty()) "None" else it.symptoms.joinToString(", ")
                val shortSymptoms = if (symptoms.length > 30) symptoms.substring(0, 27) + "..." else symptoms
                canvas.drawText(shortSymptoms, 300f, yPos, paint)
                yPos += 25f
            }

            
            paint.textSize = 10f
            paint.color = Color.GRAY
            canvas.drawText("Generated by Menstrual Cup Assistant App", 297f, 800f, paint)

            pdfDocument.finishPage(page)

            
            val fileName = "Cycle_Report_${System.currentTimeMillis()}.pdf"
            val file = java.io.File(getExternalFilesDir(null), fileName)
            pdfDocument.writeTo(java.io.FileOutputStream(file))
            pdfDocument.close()

            val uri = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.provider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
            startActivity(Intent.createChooser(intent, "Open Report"))

        } catch (e: Exception) {
            Toast.makeText(this, "Failed to create PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupChart(history: List<PeriodRecord>) {
        val entries = mutableListOf<BarEntry>()
        val labels = mutableListOf<String>()

        if (history.size < 2) {
            
            val cycleDur = sessionManager.getCycleDuration().toFloat()
            entries.add(BarEntry(0f, cycleDur))
            entries.add(BarEntry(1f, cycleDur))
            entries.add(BarEntry(2f, cycleDur))
            labels.add("Prev")
            labels.add("Last")
            labels.add("Current")
        } else {
            
            val sorted = history.sortedBy { it.startDate }
            val displayed = if (sorted.size > 7) sorted.takeLast(7) else sorted

            for (i in 0 until displayed.size - 1) {
                val d1 = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(displayed[i].startDate)
                val d2 = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(displayed[i+1].startDate)
                if (d1 != null && d2 != null) {
                    val diff = (d2.time - d1.time) / (1000 * 60 * 60 * 24)
                    entries.add(BarEntry(i.toFloat(), diff.toFloat()))
                    labels.add(formatMonth(displayed[i+1].startDate))
                }
            }
        }

        val dataSet = BarDataSet(entries, "Cycle Length (Days)")
        dataSet.color = Color.parseColor("#fb7185") 
        dataSet.valueTextColor = Color.WHITE
        dataSet.valueTextSize = 12f

        val barData = BarData(dataSet)
        binding.barChart.data = barData
        
        binding.barChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        binding.barChart.xAxis.textColor = Color.WHITE
        binding.barChart.xAxis.position = com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM
        binding.barChart.axisLeft.textColor = Color.WHITE
        binding.barChart.axisLeft.axisMinimum = 0f
        binding.barChart.axisRight.isEnabled = false
        binding.barChart.description.isEnabled = false
        binding.barChart.legend.textColor = Color.WHITE
        
        binding.barChart.animateY(1000)
        binding.barChart.invalidate()
    }

    private fun formatMonth(dateStr: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = sdf.parse(dateStr)
            SimpleDateFormat("MMM", Locale.getDefault()).format(date!!)
        } catch (e: Exception) { "" }
    }
}
