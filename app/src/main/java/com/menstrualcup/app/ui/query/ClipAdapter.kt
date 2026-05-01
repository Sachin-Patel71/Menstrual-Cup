package com.menstrualcup.app.ui.query

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.menstrualcup.app.data.model.VideoClip
import com.menstrualcup.app.databinding.ItemClipBinding

class ClipAdapter(
    private val clips: List<VideoClip>,
    private val onClipClick: (VideoClip) -> Unit
) : RecyclerView.Adapter<ClipAdapter.ClipViewHolder>() {

    inner class ClipViewHolder(private val binding: ItemClipBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(clip: VideoClip) {
            Glide.with(binding.root.context)
                .load(clip.thumbnail)
                .into(binding.ivThumbnail)

            binding.tvVideoTitle.text = clip.videoTitle
            binding.tvTimeRange.text = clip.timeRange
            binding.tvClipText.text = "...${clip.clipText}..."

            if (clip.highlights.isNotEmpty()) {
                binding.llKeyMoments.visibility = android.view.View.VISIBLE
                binding.tvHighlights.text = clip.formattedHighlights
            } else {
                binding.llKeyMoments.visibility = android.view.View.GONE
            }

            binding.root.setOnClickListener {
                onClipClick(clip)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ClipViewHolder {
        val binding = ItemClipBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ClipViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ClipViewHolder, position: Int) {
        holder.bind(clips[position])
    }

    override fun getItemCount(): Int = clips.size
}
