package com.example.secretcircle.ui.lobby

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.secretcircle.R
import com.example.secretcircle.databinding.FragmentLobbyBinding
import com.example.secretcircle.socket.SocketManager
import com.example.secretcircle.utils.UserPreferences
import com.example.secretcircle.utils.showToast
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class LobbyFragment : Fragment() {

    private var _binding: FragmentLobbyBinding? = null
    private val binding get() = _binding!!
    private val viewModel: LobbyViewModel by viewModels()
    private lateinit var playerAdapter: PlayerAdapter

    private var roomCode = ""
    private var roomId = ""
    private var isHost = false
    private var currentUserId = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLobbyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        roomCode = arguments?.getString("roomCode") ?: ""
        roomId = arguments?.getString("roomId") ?: ""
        isHost = arguments?.getBoolean("isHost", false) ?: false

        lifecycleScope.launch {
            currentUserId = UserPreferences(requireContext()).userId.first() ?: ""
        }

        setupRecyclerView()
        setupObservers()

        binding.tvRoomCode.text = roomCode
        binding.btnStartGame.visibility = if (isHost) View.VISIBLE else View.GONE

        // Start socket listeners after joining
        viewModel.setupSocketListeners(emptyList())

        binding.btnStartGame.setOnClickListener {
            viewModel.startGame(roomId, currentUserId)
        }
    }

    private fun setupRecyclerView() {
        playerAdapter = PlayerAdapter()
        binding.rvPlayers.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = playerAdapter
        }
    }

    private fun setupObservers() {
        viewModel.players.observe(viewLifecycleOwner) { players ->
            playerAdapter.submitList(players)
            binding.tvPlayerCount.text = "${players.size}/8"

            // Enable start button only for host with  2+ players
            if (isHost) {
                val canStart = players.size >= 2
                binding.btnStartGame.isEnabled = canStart
                binding.btnStartGame.alpha = if (canStart) 1.0f else 0.5f
                binding.tvStatus.text = if (canStart)
                    "Ready to start! 🚀"
                else
                    "Waiting for players... (need at least 2)"
            }
        }

        viewModel.message.observe(viewLifecycleOwner) { msg ->
            if (msg.isNotEmpty()) showToast(msg)
        }

        viewModel.error.observe(viewLifecycleOwner) { err ->
            showToast(err)
        }

        viewModel.gameStarted.observe(viewLifecycleOwner) { started ->
            if (started) {
                val deadline = viewModel.submissionDeadline.value ?: ""
                val bundle = Bundle().apply {
                    putString("roomId", roomId)
                    putString("roomCode", roomCode)
                    putString("deadline", deadline)
                }
                findNavController().navigate(R.id.action_lobby_to_submission, bundle)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        viewModel.removeSocketListeners()
        _binding = null
    }
}
