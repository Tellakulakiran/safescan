package com.safescan.medicalid

import android.app.Application
import com.safescan.medicalid.data.ProfileStore

class SafeScanApplication : Application() {
    lateinit var profileStore: ProfileStore
        private set

    override fun onCreate() {
        super.onCreate()
        profileStore = ProfileStore(this)
    }
}
