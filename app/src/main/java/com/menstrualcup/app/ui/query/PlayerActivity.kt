package com.menstrualcup.app.ui.query

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.menstrualcup.app.databinding.ActivityPlayerBinding
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView

class PlayerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPlayerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val videoId = intent.getStringExtra(EXTRA_VIDEO_ID)
        val videoUrl = intent.getStringExtra(EXTRA_VIDEO_URL)
        val startSeconds = intent.getIntExtra(EXTRA_START_SECONDS, 0)
        val endSeconds = intent.getIntExtra(EXTRA_END_SECONDS, 0)
        val title = intent.getStringExtra(EXTRA_VIDEO_TITLE).orEmpty()

        binding.tvTitle.text = if (title.isBlank()) "Video Player" else title
        binding.btnBack.setOnClickListener { finish() }

        when {
            !videoUrl.isNullOrEmpty() -> {
                setupLocalVideoPlayer(videoUrl)
            }
            !videoId.isNullOrEmpty() -> {
                setupYouTubePlayer(videoId, startSeconds, endSeconds)
            }
            else -> {
                binding.tvError.text = "Unable to load video."
                binding.tvError.visibility = View.VISIBLE
                binding.playerLoader.visibility = View.GONE
            }
        }
    }

    private fun setupLocalVideoPlayer(url: String) {
        binding.videoView.visibility = View.VISIBLE
        binding.youtubePlayerView.visibility = View.GONE
        
        val mediaController = android.widget.MediaController(this)
        mediaController.setAnchorView(binding.videoView)
        binding.videoView.setMediaController(mediaController)
        
        binding.videoView.setVideoPath(url)
        binding.videoView.setOnPreparedListener { 
            binding.playerLoader.visibility = View.GONE
            it.start() 
        }
        binding.videoView.setOnErrorListener { _, _, _ ->
            binding.tvError.text = "Failed to load generated video. Check server connection."
            binding.tvError.visibility = View.VISIBLE
            binding.playerLoader.visibility = View.GONE
            true
        }
    }

    private fun setupYouTubePlayer(videoId: String, startSeconds: Int, endSeconds: Int) {
        binding.youtubePlayerView.visibility = View.VISIBLE
        binding.videoView.visibility = View.GONE
        binding.tvError.visibility = View.GONE

        val safeStart = maxOf(0, startSeconds).toFloat()
        val playerView: YouTubePlayerView = binding.youtubePlayerView
        lifecycle.addObserver(playerView)

        var hasPausedForEnd = false

        playerView.addYouTubePlayerListener(object : AbstractYouTubePlayerListener() {
            override fun onReady(youTubePlayer: YouTubePlayer) {
                binding.playerLoader.visibility = View.GONE
                youTubePlayer.loadVideo(videoId, safeStart)
            }

            override fun onCurrentSecond(youTubePlayer: YouTubePlayer, second: Float) {
                if (endSeconds > 0 && second >= endSeconds && !hasPausedForEnd) {
                    youTubePlayer.pause()
                    hasPausedForEnd = true 
                }
            }
        })

        playerView.addYouTubePlayerListener(object : AbstractYouTubePlayerListener() {
            override fun onError(
                youTubePlayer: YouTubePlayer,
                error: PlayerConstants.PlayerError
            ) {
                binding.tvError.text = "Unable to play inside app. Opening in YouTube..."
                binding.tvError.visibility = View.VISIBLE
                binding.playerLoader.visibility = View.GONE
                openInYouTube(videoId, safeStart.toInt())
            }
        })
    }

    private fun openInYouTube(videoId: String, startSeconds: Int) {
        val fallbackUrl = "https://www.youtube.com/watch?v=$videoId&t=${maxOf(0, startSeconds)}s"
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)))
    }

    companion object {
        const val EXTRA_VIDEO_ID = "extra_video_id"
        const val EXTRA_VIDEO_URL = "extra_video_url"
        const val EXTRA_START_SECONDS = "extra_start_seconds"
        const val EXTRA_END_SECONDS = "extra_end_seconds"
        const val EXTRA_VIDEO_TITLE = "extra_video_title"
    }
}
