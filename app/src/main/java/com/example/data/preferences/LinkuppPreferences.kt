package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ChatFontSize
import com.example.ui.theme.LinkuppPaletteId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "linkupp_prefs")

data class UserSessionPrefs(
    val paletteId: LinkuppPaletteId = LinkuppPaletteId.SIGNATURE,
    val chatFontSize: ChatFontSize = ChatFontSize.MEDIUM,
    val isLoggedIn: Boolean = false,
    val rememberMe: Boolean = false,
    val userEmail: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val isMeshEnabled: Boolean = true,
    val isSosBeaconActive: Boolean = false,
    val sosNote: String = "",
    val notificationsEnabled: Boolean = true,
    val readReceiptsEnabled: Boolean = true,
    val disappearingTimer: String = "24h"
)

class LinkuppPreferences(private val context: Context) {
    private object Keys {
        val PALETTE_ID = stringPreferencesKey("palette_id")
        val CHAT_FONT_SIZE = stringPreferencesKey("chat_font_size")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val REMEMBER_ME = booleanPreferencesKey("remember_me")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val BIO = stringPreferencesKey("bio")
        val MESH_ENABLED = booleanPreferencesKey("mesh_enabled")
        val SOS_ACTIVE = booleanPreferencesKey("sos_active")
        val SOS_NOTE = stringPreferencesKey("sos_note")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val READ_RECEIPTS = booleanPreferencesKey("read_receipts")
        val DISAPPEARING_TIMER = stringPreferencesKey("disappearing_timer")
    }

    val prefsFlow: Flow<UserSessionPrefs> = context.dataStore.data.map { prefs ->
        UserSessionPrefs(
            paletteId = LinkuppPaletteId.fromName(prefs[Keys.PALETTE_ID]),
            chatFontSize = ChatFontSize.fromName(prefs[Keys.CHAT_FONT_SIZE]),
            isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false,
            rememberMe = prefs[Keys.REMEMBER_ME] ?: false,
            userEmail = prefs[Keys.USER_EMAIL] ?: "",
            displayName = prefs[Keys.DISPLAY_NAME] ?: "",
            handle = if (prefs[Keys.USER_EMAIL]?.isNotBlank() == true) "@${prefs[Keys.USER_EMAIL]?.substringBefore("@")}" else "",
            bio = prefs[Keys.BIO] ?: "",
            isMeshEnabled = prefs[Keys.MESH_ENABLED] ?: true,
            isSosBeaconActive = prefs[Keys.SOS_ACTIVE] ?: false,
            sosNote = prefs[Keys.SOS_NOTE] ?: "",
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            readReceiptsEnabled = prefs[Keys.READ_RECEIPTS] ?: true,
            disappearingTimer = prefs[Keys.DISAPPEARING_TIMER] ?: "24h"
        )
    }

    suspend fun setPalette(paletteId: LinkuppPaletteId) {
        context.dataStore.edit { it[Keys.PALETTE_ID] = paletteId.name }
    }

    suspend fun setChatFontSize(fontSize: ChatFontSize) {
        context.dataStore.edit { it[Keys.CHAT_FONT_SIZE] = fontSize.name }
    }

    suspend fun setSession(loggedIn: Boolean, email: String, rememberMe: Boolean) {
        context.dataStore.edit {
            it[Keys.IS_LOGGED_IN] = loggedIn
            it[Keys.USER_EMAIL] = email
            it[Keys.REMEMBER_ME] = rememberMe
        }
    }

    suspend fun logout() {
        context.dataStore.edit {
            it[Keys.IS_LOGGED_IN] = false
        }
    }

    suspend fun setMeshEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MESH_ENABLED] = enabled }
    }

    suspend fun setSosBeacon(active: Boolean, note: String) {
        context.dataStore.edit {
            it[Keys.SOS_ACTIVE] = active
            it[Keys.SOS_NOTE] = note
        }
    }

    suspend fun updateProfile(displayName: String, bio: String) {
        context.dataStore.edit {
            it[Keys.DISPLAY_NAME] = displayName
            it[Keys.BIO] = bio
        }
    }

    suspend fun ensureDisplayName(defaultName: String) {
        if (defaultName.isBlank()) return
        context.dataStore.edit {
            if (it[Keys.DISPLAY_NAME].isNullOrBlank()) {
                it[Keys.DISPLAY_NAME] = defaultName
            }
        }
    }

    suspend fun updatePrivacyAndNotifications(
        notificationsEnabled: Boolean,
        readReceiptsEnabled: Boolean,
        disappearingTimer: String
    ) {
        context.dataStore.edit {
            it[Keys.NOTIFICATIONS_ENABLED] = notificationsEnabled
            it[Keys.READ_RECEIPTS] = readReceiptsEnabled
            it[Keys.DISAPPEARING_TIMER] = disappearingTimer
        }
    }
}
