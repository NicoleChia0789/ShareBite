package com.sharebite.app.data.remote

object SupabaseClient {
    val url: String get() = BackendProvider.url
    val publishableKey: String get() = BackendProvider.publishableKey
    val client by lazy { BackendProvider.createClient() }
}
