package com.example.secretcircle.utils

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

class UserPreferences(private val context: Context) {

    companion object {
        val USER_ID = stringPreferencesKey("user_id")
        val USERNAME = stringPreferencesKey("username")
        val AVATAR = stringPreferencesKey("avatar")
        val SCORE = stringPreferencesKey("score")
    }

    val userId: Flow<String?> = context.dataStore.data.map { it[USER_ID] }
    val username: Flow<String?> = context.dataStore.data.map { it[USERNAME] }
    val avatar: Flow<String?> = context.dataStore.data.map { it[AVATAR] }

    suspend fun saveUser(id: String, name: String, avatarKey: String) {
        context.dataStore.edit { prefs ->
            prefs[USER_ID] = id
            prefs[USERNAME] = name
            prefs[AVATAR] = avatarKey
        }
    }

    suspend fun clearUser() {
        context.dataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
