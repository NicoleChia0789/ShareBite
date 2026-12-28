package com.sharebite.app.data.remote

import android.content.Context
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

object BackendProvider {
    const val url = "https://hhmdaejxdnjdtjmicvpx.supabase.co"
    const val publishableKey = "sb_publishable_nvP6EyqHfZ71GSOVnFSYjg_AQyG_0Jc"
    fun initialize(context: Context) = Unit
    suspend fun resetDemoData(): Unit = error("Reset is only available in the offline demo")
    fun createClient() = createSupabaseClient(url, publishableKey) {
        install(Postgrest)
        install(Storage)
    }
}
