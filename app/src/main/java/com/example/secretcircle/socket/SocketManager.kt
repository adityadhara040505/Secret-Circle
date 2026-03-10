package com.example.secretcircle.socket

import android.util.Log
import com.example.secretcircle.BuildConfig
import io.socket.client.IO
import io.socket.client.Socket
import org.json.JSONObject
import java.net.URI

object SocketManager {
    private const val TAG = "SocketManager"
    private var socket: Socket? = null

    fun connect(): Socket {
        if (socket == null || !socket!!.connected()) {
            val options = IO.Options.builder()
                .setTransports(arrayOf("websocket"))
                .setReconnection(true)
                .setReconnectionAttempts(5)
                .setReconnectionDelay(1000)
                .setTimeout(10000)
                .build()
            socket = IO.socket(URI.create(BuildConfig.SOCKET_URL), options)
        }
        if (!socket!!.connected()) {
            socket!!.connect()
            Log.d(TAG, "Connecting to ${BuildConfig.SOCKET_URL}")
        }
        return socket!!
    }

    fun disconnect() {
        socket?.disconnect()
        socket = null
        Log.d(TAG, "Socket disconnected")
    }

    fun getSocket(): Socket? = socket

    fun isConnected(): Boolean = socket?.connected() == true

    // ─── Emit helpers ──────────────────────────────────────────────────────────

    fun createRoom(userId: String, username: String, avatar: String, maxPlayers: Int = 8) {
        val data = JSONObject().apply {
            put("userId", userId)
            put("username", username)
            put("avatar", avatar)
            put("maxPlayers", maxPlayers)
        }
        socket?.emit("create_room", data)
    }

    fun joinRoom(roomCode: String, userId: String, username: String, avatar: String) {
        val data = JSONObject().apply {
            put("roomCode", roomCode)
            put("userId", userId)
            put("username", username)
            put("avatar", avatar)
        }
        socket?.emit("join_room", data)
    }

    fun startGame(roomId: String, userId: String) {
        val data = JSONObject().apply {
            put("roomId", roomId)
            put("userId", userId)
        }
        socket?.emit("start_game", data)
    }

    fun submitTextSecret(roomId: String, userId: String, content: String) {
        val data = JSONObject().apply {
            put("roomId", roomId)
            put("userId", userId)
            put("type", "text")
            put("content", content)
        }
        socket?.emit("submit_secret", data)
    }

    fun submitMediaSecret(roomId: String, userId: String, type: String, mediaUrl: String) {
        val data = JSONObject().apply {
            put("roomId", roomId)
            put("userId", userId)
            put("type", type)
            put("mediaUrl", mediaUrl)
        }
        socket?.emit("submit_secret", data)
    }

    fun submitGuess(roomId: String, secretId: String, guessedUserId: String, guessingUserId: String) {
        val data = JSONObject().apply {
            put("roomId", roomId)
            put("secretId", secretId)
            put("guessedUserId", guessedUserId)
            put("guessingUserId", guessingUserId)
        }
        socket?.emit("submit_guess", data)
    }

    fun sendReaction(roomCode: String, emoji: String, username: String) {
        val data = JSONObject().apply {
            put("roomCode", roomCode)
            put("emoji", emoji)
            put("username", username)
        }
        socket?.emit("send_reaction", data)
    }

    fun truthDareCompleted(roomId: String, userId: String, username: String, choice: String) {
        val data = JSONObject().apply {
            put("roomId", roomId)
            put("userId", userId)
            put("username", username)
            put("choice", choice)
        }
        socket?.emit("truth_dare_completed", data)
    }

    fun leaveRoom(roomId: String, userId: String, username: String, roomCode: String) {
        val data = JSONObject().apply {
            put("roomId", roomId)
            put("userId", userId)
            put("username", username)
            put("roomCode", roomCode)
        }
        socket?.emit("leave_room", data)
    }

    fun getLeaderboard(roomId: String) {
        val data = JSONObject().apply { put("roomId", roomId) }
        socket?.emit("get_leaderboard", data)
    }

    fun nextSecret(roomId: String) {
        val data = JSONObject().apply { put("roomId", roomId) }
        socket?.emit("next_secret", data)
    }
}
