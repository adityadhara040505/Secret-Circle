package com.example.secretcircle.ui.guessing

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.secretcircle.R
import com.example.secretcircle.databinding.FragmentGuessingBinding
import com.example.secretcircle.ui.submission.SubmissionViewModel
import com.example.secretcircle.utils.showToast
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.MediaItem

class GuessingFragment : Fragment() {

    private var _binding: FragmentGuessingBinding? = null
    private val binding get() = _binding!!
    private val viewModel: GuessingViewModel by viewModels()

    private var roomId = ""
    private var roomCode = ""
    private var currentSecretId = ""
    private var currentSecretReveal: SubmissionViewModel.SecretRevealData? = null

    private var exoPlayer: ExoPlayer? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGuessingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        roomId = arguments?.getString("roomId") ?: ""
        roomCode = arguments?.getString("roomCode") ?: ""

        viewModel.setupListeners()
        setupObservers()
        setupReactionButtons()

        binding.btnSubmitGuess.setOnClickListener {
            // Get selected from adapter
            val rv = binding.rvGuessOptions
            val adapter = rv.adapter as? GuessOptionAdapter
            val selected = adapter?.getSelectedOption()
            if (selected == null) {
                showToast("Select who you think said it!")
                return@setOnClickListener
            }
            viewModel.submitGuess(roomId, currentSecretId, selected.userId)
            binding.btnSubmitGuess.isEnabled = false
        }
    }

    private fun setupObservers() {
        // Listen for new secret reveal data from SubmissionViewModel via SocketManager
        // (SubmissionViewModel already listened to new_secret_reveal and cached it)
        // We use GuessingViewModel which listens to guess_result, secret_revealed, etc.

        viewModel.guessResult.observe(viewLifecycleOwner) { result ->
            result ?: return@observe
            if (result.isCorrect) {
                showToast("🎉 ${result.message}")
            } else {
                showToast("❌ ${result.message}")
            }
        }

        viewModel.revealed.observe(viewLifecycleOwner) { reveal ->
            reveal ?: return@observe
            showToast("It was: ${reveal.actualUsername}!")
        }

        viewModel.truthOrDare.observe(viewLifecycleOwner) { td ->
            td ?: return@observe
            val bundle = Bundle().apply {
                putString("roomId", roomId)
                putString("roomCode", roomCode)
                putString("truth", td.truth)
                putString("dare", td.dare)
            }
            findNavController().navigate(R.id.action_guessing_to_truth_dare, bundle)
        }

        viewModel.reaction.observe(viewLifecycleOwner) { (emoji, username) ->
            showFloatingReaction(emoji)
        }

        viewModel.timeLeft.observe(viewLifecycleOwner) { secs ->
            binding.tvTimer.text = "$secs"
            if (secs <= 5) {
                binding.tvTimer.setTextColor(resources.getColor(R.color.wrong_red, null))
            } else {
                binding.tvTimer.setTextColor(resources.getColor(R.color.white, null))
            }
        }

        viewModel.error.observe(viewLifecycleOwner) { err ->
            showToast(err)
        }
    }

    fun displaySecret(reveal: SubmissionViewModel.SecretRevealData) {
        currentSecretReveal = reveal
        currentSecretId = reveal.secretId

        binding.tvSecretIndex.text = "Secret ${reveal.secretIndex + 1} of ${reveal.totalSecrets}"

        // Show appropriate panel
        when (reveal.type) {
            "text" -> {
                binding.tvSecretTypeIcon.text = "🤫"
                binding.tvSecretText.text = "\"${reveal.content}\""
                binding.tvSecretText.visibility = View.VISIBLE
                binding.voicePlayer.visibility = View.GONE
                binding.videoPlayerContainer.visibility = View.GONE
            }
            "voice" -> {
                binding.tvSecretTypeIcon.text = "🎤"
                binding.tvSecretText.visibility = View.GONE
                binding.voicePlayer.visibility = View.VISIBLE
                binding.videoPlayerContainer.visibility = View.GONE
                setupVoicePlayer(reveal.mediaUrl ?: "")
            }
            "video" -> {
                binding.tvSecretTypeIcon.text = "🎥"
                binding.tvSecretText.visibility = View.GONE
                binding.voicePlayer.visibility = View.GONE
                binding.videoPlayerContainer.visibility = View.VISIBLE
                setupVideoPlayer(reveal.mediaUrl ?: "")
            }
        }

        // Setup guess options
        val adapter = GuessOptionAdapter(reveal.options) { selected ->
            binding.btnSubmitGuess.isEnabled = true
            binding.btnSubmitGuess.alpha = 1.0f
        }
        binding.rvGuessOptions.layoutManager = LinearLayoutManager(requireContext())
        binding.rvGuessOptions.adapter = adapter

        // Start countdown
        val deadlineMs = try {
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US)
            sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
            val d = sdf.parse(reveal.deadline)?.time ?: System.currentTimeMillis() + 30000L
            ((d - System.currentTimeMillis()) / 1000).toInt().coerceAtLeast(0)
        } catch (e: Exception) { 30 }
        viewModel.startCountdown(deadlineMs)
    }

    private fun setupVoicePlayer(url: String) {
        binding.btnPlayVoice.setOnClickListener {
            val player = ExoPlayer.Builder(requireContext()).build()
            player.setMediaItem(MediaItem.fromUri(url))
            player.prepare()
            player.play()
        }
    }

    private fun setupVideoPlayer(url: String) {
        exoPlayer?.release()
        exoPlayer = ExoPlayer.Builder(requireContext()).build().also { player ->
            binding.playerView.player = player
            player.setMediaItem(MediaItem.fromUri(url))
            player.prepare()
        }
    }

    private fun setupReactionButtons() {
        val reactions = listOf("😂", "😳", "🔥", "🤨", "💀")
        listOf(
            binding.btnReact1, binding.btnReact2,
            binding.btnReact3, binding.btnReact4, binding.btnReact5
        ).forEachIndexed { i, btn ->
            btn.setOnClickListener {
                viewModel.sendReaction(roomCode, reactions[i])
                showFloatingReaction(reactions[i])
            }
        }
    }

    private fun showFloatingReaction(emoji: String) {
        binding.tvFloatingReaction.text = emoji
        binding.tvFloatingReaction.visibility = View.VISIBLE
        binding.tvFloatingReaction.animate()
            .translationYBy(-100f)
            .alpha(0f)
            .setDuration(1500)
            .withEndAction {
                binding.tvFloatingReaction.visibility = View.INVISIBLE
                binding.tvFloatingReaction.translationY = 0f
                binding.tvFloatingReaction.alpha = 1f
            }.start()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        exoPlayer?.release()
        exoPlayer = null
        viewModel.removeListeners()
        _binding = null
    }
}
