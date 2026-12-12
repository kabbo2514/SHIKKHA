package com.nctb.learn

import android.app.Application
import com.nctb.learn.core.permissions.AppPermissions
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point.
 *
 * Hilt needs one Application class marked with @HiltAndroidApp; it builds the
 * dependency graph used by every @HiltViewModel and @AndroidEntryPoint.
 */
@HiltAndroidApp
class ShikkhaApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // Channels exist before the first notification, so Settings shows
        // clear names for messages, exams and announcements.
        AppPermissions.ensureChannels(this)
    }
}
