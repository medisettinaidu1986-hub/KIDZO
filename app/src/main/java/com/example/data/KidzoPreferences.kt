package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kidzoDataStore: DataStore<Preferences> by preferencesDataStore(name = "kidzo_prefs")

class KidzoPreferences(private val context: Context) {
    private val onboardingDoneKey = booleanPreferencesKey("onboarding_done")
    private val lastPortalKey = stringPreferencesKey("last_portal")
    private val completedTripActionsKey = stringSetPreferencesKey("completed_trip_actions")

    val onboardingCompleted: Flow<Boolean> = context.kidzoDataStore.data.map { prefs ->
        prefs[onboardingDoneKey] ?: false
    }

    val lastPortal: Flow<String?> = context.kidzoDataStore.data.map { prefs ->
        prefs[lastPortalKey]
    }

    val completedTripActions: Flow<Set<String>> = context.kidzoDataStore.data.map { prefs ->
        prefs[completedTripActionsKey] ?: emptySet()
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.kidzoDataStore.edit { prefs ->
            prefs[onboardingDoneKey] = completed
        }
    }

    suspend fun setLastPortal(portalName: String) {
        context.kidzoDataStore.edit { prefs ->
            prefs[lastPortalKey] = portalName
        }
    }

    suspend fun recordCompletedTripAction(actionKey: String, todayDateKey: String) {
        context.kidzoDataStore.edit { prefs ->
            val current = prefs[completedTripActionsKey] ?: emptySet()
            val prefix = "$todayDateKey|"
            // Keep only today's keys so DataStore stays tiny.
            prefs[completedTripActionsKey] = current.filter { it.startsWith(prefix) }.toSet() + actionKey
        }
    }
}
