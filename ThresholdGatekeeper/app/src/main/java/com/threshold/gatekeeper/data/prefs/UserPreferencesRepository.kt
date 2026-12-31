package com.threshold.gatekeeper.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.threshold.gatekeeper.domain.Personality
import com.threshold.gatekeeper.domain.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.thresholdDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "threshold_settings"
)

class UserPreferencesRepository(private val context: Context) {

    object Keys {
        val GATEKEEPER_NAME = stringPreferencesKey("gatekeeper_name")
        val PERSONALITY = stringPreferencesKey("personality")
        val STRICTNESS = intPreferencesKey("strictness")
        val CUSTOM_INSTRUCTIONS = stringPreferencesKey("custom_instructions")
        val ALLOW_SWEARING = booleanPreferencesKey("allow_swearing")
        val ANTI_BYPASS_COOLDOWN_MINUTES = intPreferencesKey("anti_bypass_cooldown_minutes")
        val SETTINGS_SHIELD_ENABLED = booleanPreferencesKey("settings_shield_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val settingsFlow: Flow<UserSettings> = context.thresholdDataStore.data.map { prefs ->
        UserSettings(
            gatekeeperName = prefs[Keys.GATEKEEPER_NAME]?.takeIf { it.isNotBlank() } ?: "May",
            personality = prefs[Keys.PERSONALITY]?.let { raw ->
                runCatching { Personality.valueOf(raw) }.getOrDefault(Personality.REFLECTIVE)
            } ?: Personality.REFLECTIVE,
            strictness = (prefs[Keys.STRICTNESS] ?: 3).coerceIn(1, 5),
            customInstructions = prefs[Keys.CUSTOM_INSTRUCTIONS] ?: "",
            allowSwearing = prefs[Keys.ALLOW_SWEARING] ?: false,
            antiBypassCooldownMinutes = (prefs[Keys.ANTI_BYPASS_COOLDOWN_MINUTES] ?: 15).coerceIn(5, 1440),
            settingsShieldEnabled = prefs[Keys.SETTINGS_SHIELD_ENABLED] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
        )
    }

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()

    suspend fun setGatekeeperName(name: String) {
        val cleaned = name.trim().take(24).ifBlank { "May" }
        context.thresholdDataStore.edit { it[Keys.GATEKEEPER_NAME] = cleaned }
    }

    suspend fun setPersonality(personality: Personality) {
        context.thresholdDataStore.edit { it[Keys.PERSONALITY] = personality.name }
    }

    suspend fun setStrictness(level: Int) {
        context.thresholdDataStore.edit { it[Keys.STRICTNESS] = level.coerceIn(1, 5) }
    }

    suspend fun setCustomInstructions(instructions: String) {
        context.thresholdDataStore.edit { it[Keys.CUSTOM_INSTRUCTIONS] = instructions.trim().take(400) }
    }

    suspend fun setAllowSwearing(allow: Boolean) {
        context.thresholdDataStore.edit { it[Keys.ALLOW_SWEARING] = allow }
    }

    suspend fun setAntiBypassCooldownMinutes(minutes: Int) {
        context.thresholdDataStore.edit { it[Keys.ANTI_BYPASS_COOLDOWN_MINUTES] = minutes.coerceIn(5, 1440) }
    }

    suspend fun setSettingsShieldEnabled(enabled: Boolean) {
        context.thresholdDataStore.edit { it[Keys.SETTINGS_SHIELD_ENABLED] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.thresholdDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }
}
