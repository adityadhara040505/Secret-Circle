package com.example.secretcircle.ui.guessing

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.secretcircle.socket.SocketManager
import com.example.secretcircle.utils.UserPreferences
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject

class GuessingViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferences(application)

    private val _guessResult = MutableLiveData<GuessResult?>()
    val guessResult: LiveData<GuessResult?> = _guessResult

    private val _revealed = MutableLiveData<RevealData?>()
    val revealed: LiveData<RevealData?> = _revealed

    private val _truthOrDare = MutableLiveData<TruthDareData?>()
    val truthOrDare: LiveData<TruthDareData?> = _truthOrDare

    private val _reaction = MutableLiveData<Pair<String, String>>() // emoji, username
    val reaction: LiveData<Pair<String, String>> = _reaction

    private val _timeLeft = MutableLiveData(30)
    val timeLeft: LiveData<Int> = _timeLeft

    private val _error = MutableLiveData<String>()
    val error: LiveData<String> = _error

    private var timerJob: Job? = null

    data class GuessResult(
        val isCorrect: Boolean,
        val pointsEarned: Int,
        val message: String
    )

    data class RevealData(
        val actualUserId: String,
        val actualUsername: String,
        val content: String?,
        val mediaUrl: String?
    )

    data class TruthDareData(
        val truth: String,
        val dare: String,
        val message: String
    )

    fun setupListeners() {
        val socket = SocketManager.getSocket() ?: return

        socket.on("guess_result") { args ->
            val data = args[0] as? JSONObject ?: return@on
            _guessResult.postValue(
                GuessResult(
                    isCorrect = data.optBoolean("isCorrect", false),
                    pointsEarned = data.optInt("pointsEarned", 0),
                    message = data.optString("message", "")
                )
            )
        }

        socket.on("secret_revealed") { args ->
            val data = args[0] as? JSONObject ?: return@on
            stopTimer()
            _revealed.postValue(
                RevealData(
                    actualUserId = data.optString("actualUserId", ""),
                    actualUsername = data.optString("actualUsername", ""),
                    content = data.optString("content").takeIf { it.isNotBlank() },
                    mediaUrl = data.optString("mediaUrl").takeIf { it.isNotBlank() }
                )
            )
        }

        socket.on("truth_or_dare_triggered") { args ->
            val data = args[0] as? JSONObject ?: return@on
            _truthOrDare.postValue(
                TruthDareData(
                    truth = data.optString("truth", ""),
                    dare = data.optString("dare", ""),
                    message = data.optString("message", "Wrong guess!")
                )
            )
        }

        socket.on("reaction_received") { args ->
            val data = args[0] as? JSONObject ?: return@on
            _reaction.postValue(
                Pair(
                    data.optString("emoji", ""),
                    data.optString("username", "")
                )
            )
        }

        socket.on("error") { args ->
            val msg = (args[0] as? JSONObject)?.optString("message", "Error") ?: "Error"
            _error.postValue(msg)
        }
    }

    fun removeListeners() {
        stopTimer()
        SocketManager.getSocket()?.apply {
            off("guess_result")
            off("secret_revealed")
            off("truth_or_dare_triggered")
            off("reaction_received")
        }
    }

    fun startCountdown(seconds: Int) {
        stopTimer()
        _timeLeft.value = seconds
        timerJob = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0) {
                delay(1000)
                remaining--
                _timeLeft.postValue(remaining)
            }
        }
    }

    fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    fun submitGuess(roomId: String, secretId: String, guessedUserId: String) {
        viewModelScope.launch {
            val userId = prefs.userId.first() ?: return@launch
            SocketManager.submitGuess(roomId, secretId, guessedUserId, userId)
        }
    }

    fun sendReaction(roomCode: String, emoji: String) {
        viewModelScope.launch {
            val username = prefs.username.first() ?: "Player"
            SocketManager.sendReaction(roomCode, emoji, username)
        }
    }

    override fun onCleared() {
        super.onCleared()
        removeListeners()
    }
}
