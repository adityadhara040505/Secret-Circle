package com.example.secretcircle.ui.leaderboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.secretcircle.R
import com.example.secretcircle.data.model.Player
import com.example.secretcircle.databinding.FragmentLeaderboardBinding
import com.example.secretcircle.socket.SocketManager
import com.example.secretcircle.ui.lobby.PlayerAdapter
import org.json.JSONObject

class LeaderboardFragment : Fragment() {

    private var _binding: FragmentLeaderboardBinding? = null
    private val binding get() = _binding!!
    private lateinit var playerAdapter: PlayerAdapter

    private var roomId = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLeaderboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        roomId = arguments?.getString("roomId") ?: ""

        playerAdapter = PlayerAdapter()
        binding.rvLeaderboard.layoutManager = LinearLayoutManager(requireContext())
        binding.rvLeaderboard.adapter = playerAdapter

        // Fetch leaderboard
        SocketManager.getLeaderboard(roomId)
        SocketManager.getSocket()?.once("leaderboard_data") { args ->
            val data = args[0] as? JSONObject ?: return@once
            val arr = data.optJSONArray("players") ?: return@once
            val players = mutableListOf<Player>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                players.add(
                    Player(
                        userId = obj.optString("userId", ""),
                        username = obj.optString("username", ""),
                        avatar = obj.optString("avatar", "avatar_1"),
                        score = obj.optInt("score", 0),
                        isHost = obj.optBoolean("isHost", false)
                    )
                )
            }
            activity?.runOnUiThread {
                playerAdapter.submitList(players)
            }
        }

        binding.btnPlayAgain.setOnClickListener {
            findNavController().navigate(R.id.action_leaderboard_to_home)
        }

        binding.btnExit.setOnClickListener {
            requireActivity().finish()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
