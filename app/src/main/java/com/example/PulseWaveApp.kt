package com.example

import android.app.Application
import com.example.data.local.PulseWaveDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.MusicLibraryRepository

class PulseWaveApp : Application() {
    val database: PulseWaveDatabase by lazy { PulseWaveDatabase.getInstance(this) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val musicRepository: MusicLibraryRepository by lazy {
        MusicLibraryRepository(this, database.musicDao())
    }
}
