package com.example.secretcircle.data.model

import com.google.gson.annotations.SerializedName

data class User(
    @SerializedName("id", alternate = ["_id"])
    val id: String = "",
    val username: String = "",
    val avatar: String = "avatar_1",
    val score: Int = 0,
    val gamesPlayed: Int = 0,
    val correctGuesses: Int = 0
)

data class Player(
    @SerializedName("userId")
    val userId: String = "",
    val username: String = "",
    val avatar: String = "avatar_1",
    val score: Int = 0,
    val isHost: Boolean = false,
    val hasSubmitted: Boolean = false,
    val socketId: String? = null
)

data class Room(
    @SerializedName("_id")
    val id: String = "",
    val roomCode: String = "",
    val hostId: String = "",
    val players: List<Player> = emptyList(),
    val maxPlayers: Int = 8,
    val gameStatus: String = "waiting",
    val currentRound: Int = 0,
    val totalRounds: Int = 0,
    val currentSecretIndex: Int = 0,
    val currentPhase: String = "submission",
    val submissionDeadline: String? = null,
    val guessingDeadline: String? = null
)

data class Secret(
    @SerializedName("_id")
    val id: String = "",
    val roomId: String = "",
    val userId: String = "",
    val username: String = "",
    val type: String = "text", // text | voice | video
    val content: String? = null,
    val mediaUrl: String? = null,
    val isAI: Boolean = false,
    val roundNumber: Int = 1
)

data class GuessOption(
    val userId: String,
    val username: String,
    val avatar: String
)

data class TruthOrDare(
    val truth: String,
    val dare: String,
    val message: String? = null
)

// API response wrappers
data class UserResponse(val success: Boolean, val user: User? = null)
data class MediaUploadResponse(val success: Boolean, val url: String = "", val filename: String = "")
data class RegisterRequest(val username: String, val avatar: String = "avatar_1")
