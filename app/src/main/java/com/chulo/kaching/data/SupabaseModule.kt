package com.chulo.kaching.data

import com.chulo.kaching.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.gotrue.FlowType
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.serialization.json.Json

object SupabaseModule {
    // Load from BuildConfig (set in local.properties)
    private val SUPABASE_URL = BuildConfig.SUPABASE_URL.ifEmpty { "https://your-project-id.supabase.co" }
    private val SUPABASE_KEY = BuildConfig.SUPABASE_KEY.ifEmpty { "your-anon-key" }

    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = SUPABASE_URL,
            supabaseKey = SUPABASE_KEY
        ) {
            install(Auth) {
                flowType = FlowType.PKCE
                scheme = "kaching"
                host = "login-callback"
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
