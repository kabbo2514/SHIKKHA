package com.nctb.learn.admin.core

import com.nctb.learn.admin.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

/**
 * Same project, same publishable key as the main app — never the service_role key.
 * The console still talks to Postgres; the SQL in supabase/open_admin.sql decides
 * that any signed-in account may use the admin_* functions.
 */
val supabase: SupabaseClient = createSupabaseClient(
    supabaseUrl = BuildConfig.SUPABASE_URL,
    supabaseKey = BuildConfig.SUPABASE_KEY
) {
    install(Auth)
    install(Postgrest)
}
