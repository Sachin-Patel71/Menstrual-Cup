package com.menstrualcup.app.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.menstrualcup.app.databinding.FragmentToolsBinding
import com.menstrualcup.app.ui.query.QueryActivity

class ToolsFragment : Fragment() {

    private var _binding: FragmentToolsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentToolsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnHistory.setOnClickListener {
            startActivity(Intent(requireContext(), HistoryActivity::class.java))
        }

        binding.btnCupHistory.setOnClickListener {
            startActivity(Intent(requireContext(), CupHistoryActivity::class.java))
        }

        binding.cardCervixGuide.setOnClickListener {
            startActivity(Intent(requireContext(), CervixGuideActivity::class.java))
        }

        binding.btnAnalysis.setOnClickListener {
            startActivity(Intent(requireContext(), CycleAnalysisActivity::class.java))
        }

        binding.btnTroubleshoot.setOnClickListener {
            startActivity(Intent(requireContext(), TroubleshootingActivity::class.java))
        }

        binding.btnHelp.setOnClickListener {
            startActivity(Intent(requireContext(), HelpActivity::class.java))
        }

        binding.cardAiQuery.setOnClickListener {
            startActivity(Intent(requireContext(), QueryActivity::class.java))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
