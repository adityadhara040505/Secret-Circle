package com.example.secretcircle.ui.login

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.secretcircle.data.api.RetrofitClient
import com.example.secretcircle.data.model.RegisterRequest
import com.example.secretcircle.data.model.User
import com.example.secretcircle.utils.UserPreferences
import kotlinx.coroutines.launch

class LoginViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferences(application)
    private val api = RetrofitClient.apiService

    private val _loginState = MutableLiveData<LoginState>()
    val loginState: LiveData<LoginState> = _loginState

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    sealed class LoginState {
        data class Success(val user: User) : LoginState()
        data class Error(val message: String) : LoginState()
    }

    fun register(username: String, avatar: String) {
        if (username.trim().length < 2) {
            _loginState.value = LoginState.Error("Username must be at least 2 characters")
            return
        }
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val response = api.registerUser(RegisterRequest(username.trim(), avatar))
                if (response.isSuccessful && response.body()?.success == true) {
                    val user = response.body()!!.user!!
                    prefs.saveUser(user.id, user.username, user.avatar)
                    _loginState.value = LoginState.Success(user)
                } else {
                    _loginState.value = LoginState.Error("Failed to register. Try again.")
                }
            } catch (e: Exception) {
                _loginState.value = LoginState.Error("Connection error: ${e.localizedMessage}")
            } finally {
                _isLoading.value = false
            }
        }
    }
}
