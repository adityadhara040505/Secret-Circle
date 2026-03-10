package com.example.secretcircle.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.secretcircle.R
import com.example.secretcircle.databinding.FragmentHomeBinding
import com.example.secretcircle.utils.showToast

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by viewModels()

    private val avatarEmojiMap = mapOf(
        "avatar_1" to "🐺", "avatar_2" to "🦊", "avatar_3" to "🐱",
        "avatar_4" to "🦁", "avatar_5" to "🐸", "avatar_6" to "🐼",
        "avatar_7" to "🐯", "avatar_8" to "🦋"
    )

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.loadCurrentUser()
        viewModel.connectSocket()
        setupObservers()
        setupListeners()
    }

    private fun setupListeners() {
        binding.btnCreateRoom.setOnClickListener {
            viewModel.createRoom()
        }

        binding.btnJoinRoom.setOnClickListener {
            val code = binding.etRoomCode.text.toString()
            viewModel.joinRoom(code)
        }

        binding.etRoomCode.setOnEditorActionListener { _, _, _ ->
            binding.btnJoinRoom.performClick()
            true
        }
    }

    private fun setupObservers() {
        viewModel.currentUser.observe(viewLifecycleOwner) { user ->
            binding.tvUsername.text = user.username
            binding.tvScore.text = "${user.score} pts"
            binding.tvAvatarEmoji.text = avatarEmojiMap[user.avatar] ?: "🐺"
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            binding.tvStatus.visibility = View.GONE
        }

        viewModel.roomCreated.observe(viewLifecycleOwner) { (code, id) ->
            navigateToLobby(code, id, isHost = true)
        }

        viewModel.joinSuccess.observe(viewLifecycleOwner) { (code, id) ->
            navigateToLobby(code, id, isHost = false)
        }

        viewModel.error.observe(viewLifecycleOwner) { msg ->
            binding.tvStatus.visibility = View.VISIBLE
            binding.tvStatus.setTextColor(resources.getColor(R.color.wrong_red, null))
            binding.tvStatus.text = msg
        }
    }

    private fun navigateToLobby(roomCode: String, roomId: String, isHost: Boolean) {
        val bundle = Bundle().apply {
            putString("roomCode", roomCode)
            putString("roomId", roomId)
            putBoolean("isHost", isHost)
        }
        findNavController().navigate(R.id.action_home_to_lobby, bundle)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
