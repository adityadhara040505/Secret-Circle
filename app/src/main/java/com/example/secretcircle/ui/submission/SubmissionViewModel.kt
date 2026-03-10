package com.example.secretcircle.ui.submission

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.secretcircle.data.api.RetrofitClient
import com.example.secretcircle.socket.SocketManager
import com.example.secretcircle.utils.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File

class SubmissionViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferences(application)
    private val api = RetrofitClient.apiService

    private val _submitted = MutableLiveData(false)
    val submitted: LiveData<Boolean> = _submitted

    private val _error = MutableLiveData<String>()
    val error: LiveData<String> = _error

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _submissionCount = MutableLiveData<Pair<Int, Int>>()
    val submissionCount: LiveData<Pair<Int, Int>> = _submissionCount

    private val _guessingStarted = MutableLiveData(false)
    val guessingStarted: LiveData<Boolean> = _guessingStarted

    // Stores the secret currently being revealed for guessing
    private val _secretReveal = MutableLiveData<SecretRevealData?>()
    val secretReveal: LiveData<SecretRevealData?> = _secretReveal

    data class SecretRevealData(
        val secretId: String,
        val type: String,
        val content: String?,
        val mediaUrl: String?,
        val isAI: Boolean,
        val options: List<GuessOptionData>,
        val deadline: String,
        val secretIndex: Int,
        val totalSecrets: Int
    )

    data class GuessOptionData(
        val userId: String,
        val username: String,
        val avatar: String
    )

    fun setupListeners() {
        val socket = SocketManager.getSocket() ?: return

        socket.on("secret_submitted") { _ ->
            _submitted.postValue(true)
        }

        socket.on("submission_update") { args ->
            val data = args[0] as? JSONObject ?: return@on
            val submitted = data.optInt("submittedCount", 0)
            val total = data.optInt("totalPlayers", 0)
            _submissionCount.postValue(Pair(submitted, total))
        }

        socket.on("new_secret_reveal") { args ->
            val data = args[0] as? JSONObject ?: return@on
            val secret = data.optJSONObject("secret") ?: return@on
            val optionsArr = data.optJSONArray("options")
            val optionsList = mutableListOf<GuessOptionData>()
            if (optionsArr != null) {
                for (i in 0 until optionsArr.length()) {
                    val o = optionsArr.getJSONObject(i)
                    optionsList.add(
                        GuessOptionData(
                            o.optString("userId", ""),
                            o.optString("username", ""),
                            o.optString("avatar", "avatar_1")
                        )
                    )
                }
            }
            _secretReveal.postValue(
                SecretRevealData(
                    secretId = secret.optString("id", ""),
                    type = secret.optString("type", "text"),
                    content = secret.optString("content").takeIf { it.isNotBlank() },
                    mediaUrl = secret.optString("mediaUrl").takeIf { it.isNotBlank() },
                    isAI = secret.optBoolean("isAI", false),
                    options = optionsList,
                    deadline = data.optString("deadline", ""),
                    secretIndex = data.optInt("secretIndex", 0),
                    totalSecrets = data.optInt("totalSecrets", 0)
                )
            )
            _guessingStarted.postValue(true)
        }

        socket.on("error") { args ->
            _isLoading.postValue(false)
            val msg = (args[0] as? JSONObject)?.optString("message", "Error") ?: "Error"
            _error.postValue(msg)
        }
    }

    fun removeListeners() {
        SocketManager.getSocket()?.apply {
            off("secret_submitted")
            off("submission_update")
            off("new_secret_reveal")
        }
    }

    fun submitTextSecret(roomId: String, content: String) {
        if (content.trim().isEmpty()) {
            _error.value = "Please write your secret!"
            return
        }
        viewModelScope.launch {
            val userId = prefs.userId.first() ?: return@launch
            SocketManager.submitTextSecret(roomId, userId, content.trim())
        }
    }

    fun uploadAndSubmitVoice(roomId: String, audioFile: File) {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val userId = prefs.userId.first() ?: return@launch
                val requestBody = audioFile.asRequestBody("audio/m4a".toMediaTypeOrNull())
                val part = MultipartBody.Part.createFormData("audio", audioFile.name, requestBody)
                val response = api.uploadVoice(part)
                if (response.isSuccessful && response.body()?.success == true) {
                    val url = response.body()!!.url
                    SocketManager.submitMediaSecret(roomId, userId, "voice", url)
                } else {
                    _error.postValue("Voice upload failed")
                    _isLoading.postValue(false)
                }
            } catch (e: Exception) {
                _error.postValue("Upload error: ${e.localizedMessage}")
                _isLoading.postValue(false)
            }
        }
    }

    fun uploadAndSubmitVideo(roomId: String, videoFile: File) {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val userId = prefs.userId.first() ?: return@launch
                val requestBody = videoFile.asRequestBody("video/mp4".toMediaTypeOrNull())
                val part = MultipartBody.Part.createFormData("video", videoFile.name, requestBody)
                val response = api.uploadVideo(part)
                if (response.isSuccessful && response.body()?.success == true) {
                    val url = response.body()!!.url
                    SocketManager.submitMediaSecret(roomId, userId, "video", url)
                } else {
                    _error.postValue("Video upload failed")
                    _isLoading.postValue(false)
                }
            } catch (e: Exception) {
                _error.postValue("Upload error: ${e.localizedMessage}")
                _isLoading.postValue(false)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        removeListeners()
    }
}
