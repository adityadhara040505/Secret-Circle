package com.example.secretcircle.ui.truthdare

import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.secretcircle.R
import com.example.secretcircle.databinding.FragmentTruthDareBinding
import com.example.secretcircle.socket.SocketManager
import com.example.secretcircle.utils.UserPreferences
import com.example.secretcircle.utils.showToast
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class TruthDareFragment : Fragment() {

    private var _binding: FragmentTruthDareBinding? = null
    private val binding get() = _binding!!

    private var roomId = ""
    private var roomCode = ""
    private var truth = ""
    private var dare = ""
    private var countdown: CountDownTimer? = null
    private var userId = ""
    private var username = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTruthDareBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        roomId = arguments?.getString("roomId") ?: ""
        roomCode = arguments?.getString("roomCode") ?: ""
        truth = arguments?.getString("truth") ?: ""
        dare = arguments?.getString("dare") ?: ""

        binding.tvTruthQuestion.text = truth
        binding.tvDareChallenge.text = dare

        lifecycleScope.launch {
            val prefs = UserPreferences(requireContext())
            userId = prefs.userId.first() ?: ""
            username = prefs.username.first() ?: "Player"
        }

        binding.btnChooseTruth.setOnClickListener {
            chooseFate("truth")
        }

        binding.btnChooseDare.setOnClickListener {
            chooseFate("dare")
        }

        binding.btnDone.setOnClickListener {
            countdown?.cancel()
            completeAndContinue()
        }
    }

    private fun chooseFate(choice: String) {
        // Hide selection cards, show countdown
        binding.cardTruth.alpha = if (choice == "truth") 1.0f else 0.4f
        binding.cardDare.alpha = if (choice == "dare") 1.0f else 0.4f
        binding.btnChooseTruth.isEnabled = false
        binding.btnChooseDare.isEnabled = false
        binding.donePanel.visibility = View.VISIBLE

        val label = if (choice == "truth") "🫦 Truth selected!" else "🔥 Dare selected!"
        binding.tvChoiceLabel.text = label

        var remaining = 30
        countdown = object : CountDownTimer(30000, 1000) {
            override fun onTick(ms: Long) {
                remaining = (ms / 1000).toInt()
                binding.tvCountdown.text = "$remaining"
            }
            override fun onFinish() {
                completeAndContinue()
            }
        }.start()
    }

    private fun completeAndContinue() {
        // Notify server
        SocketManager.truthDareCompleted(roomId, userId, username, "done")

        // Navigate back to guessing (which will trigger next_secret internally)
        val bundle = Bundle().apply {
            putString("roomId", roomId)
            putString("roomCode", roomCode)
        }
        // Instead of navigating, pop back to guessing
        try {
            findNavController().navigate(R.id.action_truth_dare_to_guessing, bundle)
        } catch (e: Exception) {
            findNavController().popBackStack()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        countdown?.cancel()
        _binding = null
    }
}
