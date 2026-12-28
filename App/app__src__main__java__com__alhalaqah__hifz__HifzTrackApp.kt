package com.alhalaqah.hifz

import android.app.Application
import com.alhalaqah.hifz.data.audio.OfflineAudioManager
import com.alhalaqah.hifz.data.db.AppDatabase
import com.alhalaqah.hifz.data.db.QuranStaticDatabase
import com.alhalaqah.hifz.data.repository.HifzRepository
import com.alhalaqah.hifz.data.storage.PersistentStorageManager
import com.alhalaqah.hifz.util.QcfFontLoader

class HifzTrackApp : Application() {
    lateinit var database: AppDatabase
        private set
    lateinit var quranDb: QuranStaticDatabase
        private set
    lateinit var storage: PersistentStorageManager
        private set
    lateinit var audioManager: OfflineAudioManager
        private set
    lateinit var fontLoader: QcfFontLoader
        private set
    lateinit var repository: HifzRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        quranDb = QuranStaticDatabase(this)
        storage = PersistentStorageManager(this)
        audioManager = OfflineAudioManager(this)
        fontLoader = QcfFontLoader(this)
        repository = HifzRepository(this, database, quranDb, storage)
    }

    override fun onTerminate() {
        audioManager.release()
        quranDb.close()
        super.onTerminate()
    }
}
