package com.chulo.kaching.data

import android.content.Context
import com.chulo.kaching.BuildConfig
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.gotrue.FlowType
import io.github.jan.supabase.gotrue.SessionManager
import io.github.jan.supabase.gotrue.SettingsSessionManager
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.serialization.json.Json

object SupabaseModule {
    // Load from BuildConfig (set in local.properties)
    private val SUPABASE_URL = BuildConfig.SUPABASE_URL.ifEmpty { "https://your-project-id.supabase.co" }
    private val SUPABASE_KEY = BuildConfig.SUPABASE_KEY.ifEmpty { "your-anon-key" }

    // Session manager for persistent auth - initialized later with context
    private var sessionManager: SessionManager? = null

    /**
     * Initialize session manager with application context.
     * Must be called in Application.onCreate() before using the client.
     */
    fun initSessionManager(context: Context) {
        val prefs = context.getSharedPreferences("supabase_auth", Context.MODE_PRIVATE)
        val settings: Settings = SharedPreferencesSettings(prefs)
        sessionManager = SettingsSessionManager(settings)
    }

    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = SUPABASE_URL,
            supabaseKey = SUPABASE_KEY
        ) {
            install(Auth) {
                flowType = FlowType.PKCE
                scheme = "kaching"
                host = "login-callback"
                // Use persistent session manager if initialized
                sessionManager?.let { this.sessionManager = it }
            }
            install(Postgrest)
            defaultSerializer = KotlinXSerializer(Json {
                ignoreUnknownKeys = true
                coerceInputValues = true // Coerce null to default values
                isLenient = true // Be lenient with malformed JSON
            })
        }
    }
}
