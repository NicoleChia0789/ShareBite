package com.sharebite.app

import android.app.Application
import com.sharebite.app.data.remote.BackendProvider

class ShareBiteApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        BackendProvider.initialize(this)
    }
}
