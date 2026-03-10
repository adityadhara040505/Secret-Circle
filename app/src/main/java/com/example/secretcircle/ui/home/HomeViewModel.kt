package com.example.secretcircle.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.secretcircle.data.model.User
import com.example.secretcircle.socket.SocketManager
import com.example.secretcircle.utils.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferences(application)

    private val _currentUser = MutableLiveData<User>()
    val currentUser: LiveData<User> = _currentUser

    private val _roomCreated = MutableLiveData<Pair<String, String>>() // roomCode, roomId
    val roomCreated: LiveData<Pair<String, String>> = _roomCreated

    private val _joinSuccess = MutableLiveData<Pair<String, String>>()
    val joinSuccess: LiveData<Pair<String, String>> = _joinSuccess

    private val _error = MutableLiveData<String>()
    val error: LiveData<String> = _error

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    fun loadCurrentUser() {
        viewModelScope.launch {
            val id = prefs.userId.first() ?: ""
            val name = prefs.username.first() ?: "Player"
            val avatar = prefs.avatar.first() ?: "avatar_1"
            _currentUser.value = User(id = id, username = name, avatar = avatar)
        }
    }

    fun connectSocket() {
        SocketManager.connect()
    }

    fun createRoom(maxPlayers: Int = 8) {
        _isLoading.value = true
        val user = _currentUser.value ?: return
        val socket = SocketManager.getSocket() ?: run {
            SocketManager.connect()
            SocketManager.getSocket()
        } ?: return

        // Listen for creation response
        socket.once("room_created") { args ->
            _isLoading.postValue(false)
            val data = args[0] as? JSONObject ?: return@once
            val code = data.optString("roomCode", "")
            val id = data.optString("roomId", "")
            if (code.isNotEmpty()) {
                _roomCreated.postValue(Pair(code, id))
            } else {
                _error.postValue("Failed to create room")
            }
        }
        socket.once("error") { args ->
            _isLoading.postValue(false)
            val msg = (args[0] as? JSONObject)?.optString("message", "Error") ?: "Error"
            _error.postValue(msg)
        }

        SocketManager.createRoom(user.id, user.username, user.avatar, maxPlayers)
    }

    fun joinRoom(roomCode: String) {
        if (roomCode.trim().length != 6) {
            _error.value = "Enter a valid 6-character room code"
            return
        }
        _isLoading.value = true
        val user = _currentUser.value ?: return
        val socket = SocketManager.getSocket() ?: run {
            SocketManager.connect()
            SocketManager.getSocket()
        } ?: return

        socket.once("join_success") { args ->
            _isLoading.postValue(false)
            val data = args[0] as? JSONObject ?: return@once
            val room = data.optJSONObject("room") ?: return@once
            val id = room.optString("_id", "")
            val code = room.optString("roomCode", roomCode)
            _joinSuccess.postValue(Pair(code, id))
        }
        socket.once("join_error") { args ->
            _isLoading.postValue(false)
            val msg = (args[0] as? JSONObject)?.optString("message", "Join failed") ?: "Join failed"
            _error.postValue(msg)
        }

        SocketManager.joinRoom(roomCode.uppercase().trim(), user.id, user.username, user.avatar)
    }
}
