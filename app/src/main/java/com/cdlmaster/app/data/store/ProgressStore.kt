package com.cdlmaster.app.data.store

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cdlmaster.app.data.model.UserProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException

interface ProgressStorage {
    val progressFlow: Flow<UserProgress>
    suspend fun read(): UserProgress
    suspend fun update(transform: (UserProgress) -> UserProgress): UserProgress
}

private val Context.cdlProgressDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cdl_user_progress"
)

class DataStoreProgressStorage(
    private val context: Context,
    private val json: Json = defaultJson
) : ProgressStorage {

    private val dataStore: DataStore<Preferences>
        get() = context.applicationContext.cdlProgressDataStore

    override val progressFlow: Flow<UserProgress> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            decodeProgress(preferences[KEY_USER_PROGRESS_JSON])
        }

    override suspend fun read(): UserProgress = progressFlow.first()

    override suspend fun update(transform: (UserProgress) -> UserProgress): UserProgress {
        var updated = UserProgress()
        dataStore.edit { preferences ->
            val current = decodeProgress(preferences[KEY_USER_PROGRESS_JSON])
            updated = transform(current)
            preferences[KEY_USER_PROGRESS_JSON] = json.encodeToString(
                UserProgress.serializer(),
                updated
            )
        }
        return updated
    }

    private fun decodeProgress(raw: String?): UserProgress {
        if (raw.isNullOrBlank()) return UserProgress()
        return try {
            json.decodeFromString(UserProgress.serializer(), raw)
        } catch (_: SerializationException) {
            UserProgress()
        } catch (_: IllegalArgumentException) {
            UserProgress()
        }
    }

    companion object {
        private val KEY_USER_PROGRESS_JSON = stringPreferencesKey("user_progress_json")
        private val defaultJson: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}

class InMemoryProgressStorage(
    initial: UserProgress = UserProgress()
) : ProgressStorage {
    private val mutex = Mutex()
    private val state = MutableStateFlow(initial)

    override val progressFlow: Flow<UserProgress> = state.asStateFlow()

    override suspend fun read(): UserProgress = mutex.withLock { state.value }

    override suspend fun update(transform: (UserProgress) -> UserProgress): UserProgress {
        return mutex.withLock {
            val next = transform(state.value)
            state.value = next
            next
        }
    }
}
