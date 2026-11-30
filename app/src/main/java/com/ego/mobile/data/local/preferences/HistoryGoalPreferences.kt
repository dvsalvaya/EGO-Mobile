package com.ego.mobile.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Local persistence contract for the daily history goal, expressed as a percentage. */
interface HistoryGoalPreferences {
    val goalPercentage: Flow<Int>

    suspend fun setGoalPercentage(percentage: Int)
}

/** Preferences DataStore implementation. Keep one instance per app process. */
class DataStoreHistoryGoalPreferences(
    private val dataStore: DataStore<Preferences>,
) : HistoryGoalPreferences {
    override val goalPercentage: Flow<Int> = dataStore.data.map { preferences ->
        preferences[GOAL_PERCENTAGE_KEY] ?: DEFAULT_GOAL_PERCENTAGE
    }

    override suspend fun setGoalPercentage(percentage: Int) {
        require(percentage in 0..100) { "Goal percentage must be between 0 and 100." }
        dataStore.edit { preferences ->
            preferences[GOAL_PERCENTAGE_KEY] = percentage
        }
    }

    companion object {
        const val DEFAULT_GOAL_PERCENTAGE = 80
        private val GOAL_PERCENTAGE_KEY = intPreferencesKey("history_goal_percentage")

        @Volatile private var instance: DataStoreHistoryGoalPreferences? = null

        fun create(context: Context): DataStoreHistoryGoalPreferences = instance ?: synchronized(this) {
            instance ?: createInstance(context).also { instance = it }
        }

        private fun createInstance(context: Context): DataStoreHistoryGoalPreferences {
            val appContext = context.applicationContext
            val dataStore = PreferenceDataStoreFactory.create(
                scope = kotlinx.coroutines.CoroutineScope(SupervisorJob() + Dispatchers.IO),
            ) {
                appContext.preferencesDataStoreFile("history_preferences")
            }
            return DataStoreHistoryGoalPreferences(dataStore)
        }
    }
}
