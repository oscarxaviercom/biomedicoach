package com.coachbiomedico.app.core.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.coachbiomedico.app.domain.model.AiConfig
import com.coachbiomedico.app.domain.model.AiProviderType
import com.coachbiomedico.app.domain.model.AppThemePalette
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.secureSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "coach_secure_settings"
)

data class WebDavConfig(
    val fileUrl: String = "",
    val username: String = "",
    val password: String = ""
)

@Singleton
class SecureSettingsStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cryptoManager: CryptoManager
) {
    private val activeProviderKey = stringPreferencesKey("active_provider")
    private val themePaletteKey = stringPreferencesKey("theme_palette")
    private val lastCheckInDateKey = stringPreferencesKey("last_checkin_logical_date")
    private val webDavUrlKey = stringPreferencesKey("webdav_url")
    private val webDavUserKey = stringPreferencesKey("webdav_user")
    private val webDavPassKey = stringPreferencesKey("enc_webdav_pass")

    private fun apiKeyPref(provider: AiProviderType) =
        stringPreferencesKey("enc_api_key_${provider.name}")

    private fun modelPref(provider: AiProviderType) =
        stringPreferencesKey("model_${provider.name}")

    private fun baseUrlPref(provider: AiProviderType) =
        stringPreferencesKey("base_url_${provider.name}")

    fun observeActiveConfig(): Flow<AiConfig> = context.secureSettingsDataStore.data.map { prefs ->
        val providerName = prefs[activeProviderKey] ?: AiProviderType.GEMINI.name
        val provider = runCatching { AiProviderType.valueOf(providerName) }
            .getOrDefault(AiProviderType.GEMINI)
        readProviderConfig(prefs, provider)
    }

    fun observeConfigFor(provider: AiProviderType): Flow<AiConfig> =
        context.secureSettingsDataStore.data.map { prefs ->
            readProviderConfig(prefs, provider)
        }

    private fun readProviderConfig(prefs: Preferences, provider: AiProviderType): AiConfig {
        val encryptedKey = prefs[apiKeyPref(provider)].orEmpty()
        val apiKey = if (encryptedKey.isNotEmpty()) cryptoManager.decrypt(encryptedKey) else ""
        val model = prefs[modelPref(provider)].orEmpty().ifBlank { provider.defaultModel }
        val baseUrl = prefs[baseUrlPref(provider)].orEmpty().ifBlank { provider.defaultBaseUrl }
        return AiConfig(
            provider = provider,
            apiKey = apiKey,
            model = model,
            baseUrl = baseUrl
        )
    }

    suspend fun setActiveProvider(provider: AiProviderType) {
        context.secureSettingsDataStore.edit { prefs ->
            prefs[activeProviderKey] = provider.name
        }
    }

    suspend fun saveProviderConfig(config: AiConfig) {
        context.secureSettingsDataStore.edit { prefs ->
            prefs[activeProviderKey] = config.provider.name
            prefs[apiKeyPref(config.provider)] = if (config.apiKey.isNotBlank()) {
                cryptoManager.encrypt(config.apiKey.trim())
            } else {
                ""
            }
            prefs[modelPref(config.provider)] = config.model.trim().ifBlank {
                config.provider.defaultModel
            }
            prefs[baseUrlPref(config.provider)] = config.baseUrl.trim().ifBlank {
                config.provider.defaultBaseUrl
            }
        }
    }

    fun observeWebDavConfig(): Flow<WebDavConfig> = context.secureSettingsDataStore.data.map { prefs ->
        val encPass = prefs[webDavPassKey].orEmpty()
        WebDavConfig(
            fileUrl = prefs[webDavUrlKey].orEmpty(),
            username = prefs[webDavUserKey].orEmpty(),
            password = if (encPass.isNotEmpty()) cryptoManager.decrypt(encPass) else ""
        )
    }

    suspend fun saveWebDavConfig(config: WebDavConfig) {
        context.secureSettingsDataStore.edit { prefs ->
            prefs[webDavUrlKey] = config.fileUrl.trim()
            prefs[webDavUserKey] = config.username.trim()
            prefs[webDavPassKey] = if (config.password.isNotBlank()) {
                cryptoManager.encrypt(config.password)
            } else {
                ""
            }
        }
    }

    fun observeThemePalette(): Flow<AppThemePalette> = context.secureSettingsDataStore.data.map { prefs ->
        val raw = prefs[themePaletteKey] ?: AppThemePalette.OCEAN_BLUE.name
        runCatching { AppThemePalette.valueOf(raw) }.getOrDefault(AppThemePalette.OCEAN_BLUE)
    }

    suspend fun setThemePalette(palette: AppThemePalette) {
        context.secureSettingsDataStore.edit { prefs ->
            prefs[themePaletteKey] = palette.name
        }
    }

    fun observeLastCheckInDate(): Flow<String?> = context.secureSettingsDataStore.data.map { prefs ->
        prefs[lastCheckInDateKey]
    }

    suspend fun markCheckInConfirmed(logicalDate: java.time.LocalDate) {
        context.secureSettingsDataStore.edit { prefs ->
            prefs[lastCheckInDateKey] = logicalDate.toString()
        }
    }
}
