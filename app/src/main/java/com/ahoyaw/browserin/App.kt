package com.ahoyaw.browserin

import android.app.Application
import android.os.Looper

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            if (e is java.io.IOException && t !== Looper.getMainLooper().thread) {
                return@setDefaultUncaughtExceptionHandler
            }
            try {
                CrashReport.save(this, t, e)
            } catch (x: Throwable) {
            }
            prev?.uncaughtException(t, e)
        }
        Prefs.init(this)
        Store.init(this)
        AdBlocker.init(this)
        Dl.init(this)
        Stats.init()
        try {
            CrashReport.checkExit(this)
        } catch (x: Throwable) {
        }
    }
}
