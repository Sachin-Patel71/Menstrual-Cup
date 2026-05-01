package com.menstrualcup.app.ui.query

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.menstrualcup.app.R
import com.menstrualcup.app.data.api.RetrofitClient
import com.menstrualcup.app.data.model.VideoClip
import com.menstrualcup.app.databinding.ActivityQueryBinding
import kotlinx.coroutines.launch

class QueryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQueryBinding
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var currentLang = "en-US" 
    private val YOUTUBE_API_KEY = "AIzaSyCdQZ027K6F5AMGsn91xnMTLOdCUoZNSBc"
    private val REQUEST_RECORD_AUDIO = 101

    private val clipList = mutableListOf<VideoClip>()
    private lateinit var clipAdapter: ClipAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQueryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupClickListeners()
        setupSpeechRecognizer()
    }

    private fun setupRecyclerView() {
        clipAdapter = ClipAdapter(clipList) { clip ->
            val intent = Intent(this, PlayerActivity::class.java).apply {
                putExtra(PlayerActivity.EXTRA_VIDEO_ID, clip.videoId)
                putExtra(PlayerActivity.EXTRA_START_SECONDS, clip.startSeconds)
                putExtra(PlayerActivity.EXTRA_END_SECONDS, clip.endSeconds)
                putExtra(PlayerActivity.EXTRA_VIDEO_TITLE, clip.videoTitle)
            }
            startActivity(intent)
        }
        binding.rvVideos.layoutManager = LinearLayoutManager(this)
        binding.rvVideos.adapter = clipAdapter
    }

    private fun setupClickListeners() {
        binding.btnMic.setOnClickListener {
            toggleVoiceInput()
        }

        binding.btnLangToggle.setOnClickListener {
            toggleLanguage()
        }

        binding.btnSearch.setOnClickListener {
            val query = binding.etSearch.text.toString().trim()
            if (query.isNotEmpty()) {
                searchYouTube(query)
            }
        }

        binding.btnClear.setOnClickListener {
            binding.etSearch.text?.clear()
            binding.btnClear.visibility = View.GONE
            binding.btnSearch.visibility = View.GONE
        }

        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val query = binding.etSearch.text.toString().trim()
                if (query.isNotEmpty()) searchYouTube(query)
                true
            } else false
        }

        binding.etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val hasText = !s.isNullOrEmpty()
                binding.btnClear.visibility = if (hasText && !isListening) View.VISIBLE else View.GONE
                binding.btnSearch.visibility = if (hasText && !isListening) View.VISIBLE else View.GONE
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        binding.btnBack.setOnClickListener { finish() }
    }

    private fun setupSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Speech recognition not available on this device", Toast.LENGTH_LONG).show()
            return
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                runOnUiThread {
                    isListening = true
                    binding.etSearch.setText("")
                    binding.etSearch.hint = "Listening... Speak now!"
                    binding.btnMic.setBackgroundResource(R.drawable.bg_mic_active)
                    binding.listeningIndicator.visibility = View.VISIBLE
                    binding.tvError.visibility = View.GONE
                }
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                runOnUiThread {
                    isListening = false
                    binding.etSearch.hint = "Type or tap to speak..."
                    binding.btnMic.setBackgroundResource(R.drawable.bg_mic_inactive)
                    binding.listeningIndicator.visibility = View.GONE
                }
            }

            override fun onError(error: Int) {
                runOnUiThread {
                    isListening = false
                    binding.btnMic.setBackgroundResource(R.drawable.bg_mic_inactive)
                    binding.listeningIndicator.visibility = View.GONE
                    binding.etSearch.hint = "Type or tap to speak..."

                    val errorMessage = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                        SpeechRecognizer.ERROR_CLIENT -> "Client error"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission denied"
                        SpeechRecognizer.ERROR_NETWORK -> "Network error"
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                        SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Try again."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy"
                        SpeechRecognizer.ERROR_SERVER -> "Server error"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Try again."
                        else -> "Voice recognition error"
                    }
                    showError(errorMessage)
                }
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val transcript = matches[0]
                    runOnUiThread {
                        binding.etSearch.setText(transcript)
                        searchYouTube(transcript)
                    }
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partialMatches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!partialMatches.isNullOrEmpty()) {
                    runOnUiThread {
                        binding.etSearch.setText(partialMatches[0])
                    }
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun toggleVoiceInput() {
        if (isListening) {
            speechRecognizer?.stopListening()
            isListening = false
            binding.btnMic.setBackgroundResource(R.drawable.bg_mic_inactive)
            binding.listeningIndicator.visibility = View.GONE
            return
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                REQUEST_RECORD_AUDIO
            )
            return
        }

        startListening()
    }

    private fun toggleLanguage() {
        if (currentLang == "en-US") {
            currentLang = "hi-IN"
            binding.btnLangToggle.text = "🇮🇳 HI"
            Toast.makeText(this, "Language switched to Hindi", Toast.LENGTH_SHORT).show()
        } else {
            currentLang = "en-US"
            binding.btnLangToggle.text = "🇺🇸 EN"
            Toast.makeText(this, "Language switched to English", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLang)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, currentLang)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, currentLang)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        speechRecognizer?.startListening(intent)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_RECORD_AUDIO) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startListening()
            } else {
                showError("Microphone permission is required for voice search")
            }
        }
    }

    private fun searchYouTube(query: String) {
        binding.progressBar.visibility = View.VISIBLE
        binding.tvError.visibility = View.GONE
        binding.emptyState.visibility = View.GONE
        clipList.clear()
        clipAdapter.notifyDataSetChanged()

        lifecycleScope.launch {
            try {
                
                val finalQuery = if (currentLang == "hi-IN" && !query.contains("hindi", ignoreCase = true))
                    "$query menstrual health in hindi" else query

                val response = RetrofitClient.apiService.searchYouTube(
                    query = finalQuery,
                    apiKey = YOUTUBE_API_KEY
                )

                if (response.isSuccessful && response.body() != null) {
                    val items = response.body()!!.items ?: emptyList()
                    if (items.isEmpty()) {
                        showError("No videos found for \"$finalQuery\"")
                        return@launch
                    }

                    val keywords = query.lowercase().split(" ").filter { it.length > 2 }
                    val newClips = mutableListOf<VideoClip>()
                    val fallbackVideos = mutableListOf<VideoClip>()

                    for (item in items) {
                        val videoId = item.id.videoId ?: continue
                        val title = decodeHtmlEntities(item.snippet.title)
                        val thumb = item.snippet.thumbnails?.high?.url
                            ?: item.snippet.thumbnails?.medium?.url
                            ?: item.snippet.thumbnails?.default?.url.orEmpty()
                        val channel = item.snippet.channelTitle
                        val description = decodeHtmlEntities(item.snippet.description)

                        fallbackVideos.add(
                            VideoClip(
                                videoId = videoId,
                                videoTitle = title,
                                thumbnail = thumb,
                                channelTitle = channel,
                                startSeconds = 0,
                                endSeconds = 30,
                                clipText = if (description.isBlank()) {
                                    "Transcript not available for this video."
                                } else {
                                    description
                                },
                                relevanceScore = 0
                            )
                        )

                        try {
                            val transcriptResponse = RetrofitClient.apiService.getTranscript(videoId)
                            if (transcriptResponse.isSuccessful) {
                                val transcript = transcriptResponse.body()?.transcript ?: emptyList()

                                var currentClipStart = -1
                                var currentClipEnd = -1
                                var currentText = ""
                                var matchCount = 0
                                val highlightsList = mutableListOf<String>()

                                for (line in transcript) {
                                    val textMatches = keywords.any { line.text.lowercase().contains(it) }
                                    if (textMatches) {
                                        if (currentClipStart == -1) currentClipStart = line.start.toInt()
                                        currentClipEnd = (line.start + line.duration).toInt() + 5
                                        currentText += " " + line.text
                                        matchCount++

                                        
                                        if (highlightsList.size < 3 && matchCount % 5 == 1) {
                                            val minutes = line.start.toInt() / 60
                                            val seconds = line.start.toInt() % 60
                                            val timeStamp = "${minutes}:${seconds.toString().padStart(2, '0')}"
                                            val shortText = if (line.text.length > 25) line.text.substring(0, 22) + "..." else line.text
                                            highlightsList.add("$timeStamp $shortText")
                                        }
                                    } else if (currentClipStart != -1) {
                                        newClips.add(
                                            VideoClip(
                                                videoId = videoId,
                                                videoTitle = title,
                                                thumbnail = thumb,
                                                channelTitle = channel,
                                                startSeconds = maxOf(0, currentClipStart - 2),
                                                endSeconds = currentClipEnd,
                                                clipText = currentText.trim(),
                                                relevanceScore = matchCount,
                                                highlights = highlightsList.toList()
                                            )
                                        )
                                        currentClipStart = -1
                                        currentText = ""
                                        matchCount = 0
                                        highlightsList.clear()
                                    }
                                }

                                if (currentClipStart != -1) {
                                    newClips.add(
                                        VideoClip(
                                            videoId = videoId,
                                            videoTitle = title,
                                            thumbnail = thumb,
                                            channelTitle = channel,
                                            startSeconds = maxOf(0, currentClipStart - 2),
                                            endSeconds = currentClipEnd,
                                            clipText = currentText.trim(),
                                            relevanceScore = matchCount
                                        )
                                    )
                                }
                            }
                        } catch (_: Exception) { }
                    }

                    newClips.sortByDescending { it.relevanceScore }
                    val finalClips = if (newClips.isNotEmpty()) newClips else fallbackVideos

                    clipList.addAll(finalClips)
                    clipAdapter.notifyDataSetChanged()

                    if (clipList.isEmpty()) {
                        showError("No playable videos found for \"$query\"")
                    } else {
                        val resultLabel = if (newClips.isNotEmpty()) "Clips" else "Videos"
                        binding.tvResultsCount.text = "Found ${clipList.size} $resultLabel"
                        binding.tvResultsQuery.text = "for \"$query\""
                        binding.resultsHeader.visibility = View.VISIBLE

                        binding.cardGenerateSummary.visibility = View.VISIBLE
                        binding.btnGenerateVideo.setOnClickListener {
                            startProfessionalCompose(finalQuery)
                        }
                    }
                } else {
                    showError("YouTube search failed (${response.code()})")
                }
            } catch (e: Exception) {
                showError("Network error: ${e.message}")
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private fun startProfessionalCompose(query: String) {
        binding.btnGenerateVideo.isEnabled = false
        binding.tvSummaryStatus.text = "Initializing high-quality pipeline..."
        binding.pbSummary.visibility = View.VISIBLE
        binding.pbSummary.progress = 10

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.startComposeJob(
                    com.menstrualcup.app.data.model.ComposeRequest(query, currentLang)
                )
                if (response.isSuccessful && response.body() != null) {
                    val jobId = response.body()!!.jobId
                    pollJobStatus(jobId)
                } else {
                    resetSummaryUI("Failed to start pipeline.")
                }
            } catch (e: Exception) {
                resetSummaryUI("Network error: ${e.message}")
            }
        }
    }

    private fun pollJobStatus(jobId: String) {
        lifecycleScope.launch {
            while (true) {
                try {
                    val response = RetrofitClient.apiService.getJobStatus(jobId)
                    if (response.isSuccessful && response.body() != null) {
                        val status = response.body()!!
                        binding.pbSummary.progress = status.progress
                        binding.tvSummaryStatus.text = "Generating custom AI video... Please wait (${status.progress}%)"

                        if (status.status == "completed") {
                            binding.tvSummaryStatus.text = "✨ Video Ready! Click to watch."
                            binding.btnGenerateVideo.isEnabled = true
                            binding.btnGenerateVideo.text = "▶️ Watch Professional Summary"
                            binding.btnGenerateVideo.setOnClickListener {
                                val videoUrl = "${RetrofitClient.BASE_URL}media/jobs/$jobId/final.mp4"
                                openSystemPlayer(videoUrl)
                            }
                            break
                        } else if (status.status == "failed") {
                            resetSummaryUI("Pipeline error: ${status.error}")
                            break
                        }
                    }
                } catch (e: Exception) { }
                kotlinx.coroutines.delay(3000)
            }
        }
    }

    private fun resetSummaryUI(message: String) {
        binding.btnGenerateVideo.isEnabled = true
        binding.pbSummary.visibility = View.GONE
        binding.tvSummaryStatus.text = message
    }

    private fun openSystemPlayer(url: String) {
        val intent = Intent(this, PlayerActivity::class.java).apply {
            putExtra(PlayerActivity.EXTRA_VIDEO_URL, url)
            putExtra(PlayerActivity.EXTRA_VIDEO_TITLE, "AI Summary Video")
        }
        startActivity(intent)
    }

    private fun showError(message: String) {
        binding.tvError.text = "Warning: $message"
        binding.tvError.visibility = View.VISIBLE
    }

    private fun decodeHtmlEntities(text: String): String {
        return text
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
    }

    override fun onDestroy() {
        super.onDestroy()
        speechRecognizer?.destroy()
    }
}
