package com.idderatask

import android.app.Application
import com.idderatask.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class IdderaApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        startKoin {
            androidContext(this@IdderaApplication)
            modules(appModule)
        }
    }
}
