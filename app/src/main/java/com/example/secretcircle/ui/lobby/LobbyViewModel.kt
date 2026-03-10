package com.example.secretcircle.ui.lobby

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.secretcircle.data.model.Player
import com.example.secretcircle.socket.SocketManager
import org.json.JSONArray
import org.json.JSONObject

class LobbyViewModel(application: Application) : AndroidViewModel(application) {

    private val _players = MutableLiveData<List<Player>>()
    val players: LiveData<List<Player>> = _players

    private val _gameStarted = MutableLiveData(false)
    val gameStarted: LiveData<Boolean> = _gameStarted

    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    private val _error = MutableLiveData<String>()
    val error: LiveData<String> = _error

    private val _submissionDeadline = MutableLiveData<String?>()
    val submissionDeadline: LiveData<String?> = _submissionDeadline

    fun setupSocketListeners(initialPlayers: List<Player>) {
        _players.value = initialPlayers
        val socket = SocketManager.getSocket() ?: return

        socket.on("player_joined") { args ->
            val data = args[0] as? JSONObject ?: return@on
            val playersArr = data.optJSONArray("players") ?: return@on
            _players.postValue(parsePlayers(playersArr))
            _message.postValue(data.optString("message", ""))
        }

        socket.on("player_left") { args ->
            val data = args[0] as? JSONObject ?: return@on
            _message.postValue(data.optString("message", ""))
        }

        socket.on("room_state") { args ->
            val room = args[0] as? JSONObject ?: return@on
            val playersArr = room.optJSONArray("players") ?: return@on
            _players.postValue(parsePlayers(playersArr))
        }

        socket.on("game_started") { args ->
            val data = args[0] as? JSONObject ?: return@on
            _submissionDeadline.postValue(data.optString("deadline"))
            _gameStarted.postValue(true)
        }

        socket.on("error") { args ->
            val msg = (args[0] as? JSONObject)?.optString("message", "Error") ?: "Error"
            _error.postValue(msg)
        }
    }

    fun removeSocketListeners() {
        SocketManager.getSocket()?.apply {
            off("player_joined")
            off("player_left")
            off("room_state")
            off("game_started")
            off("error")
        }
    }

    fun startGame(roomId: String, userId: String) {
        SocketManager.startGame(roomId, userId)
    }

    private fun parsePlayers(arr: JSONArray): List<Player> {
        val list = mutableListOf<Player>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(
                Player(
                    userId = obj.optString("userId", ""),
                    username = obj.optString("username", ""),
                    avatar = obj.optString("avatar", "avatar_1"),
                    score = obj.optInt("score", 0),
                    isHost = obj.optBoolean("isHost", false),
                    hasSubmitted = obj.optBoolean("hasSubmitted", false)
                )
            )
        }
        return list
    }

    override fun onCleared() {
        super.onCleared()
        removeSocketListeners()
    }
}
