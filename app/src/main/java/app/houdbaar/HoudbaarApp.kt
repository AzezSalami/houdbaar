package app.houdbaar

import android.app.Application
import app.houdbaar.data.AppDatabase
import app.houdbaar.data.Repository
import app.houdbaar.data.SettingsStore
import app.houdbaar.reminders.Notifications
import app.houdbaar.reminders.ReminderScheduler

class HoudbaarApp : Application() {
    lateinit var repository: Repository
        private set
    lateinit var settings: SettingsStore
        private set

    override fun onCreate() {
        super.onCreate()
        settings = SettingsStore(this)
        repository = Repository(AppDatabase.get(this))
        Notifications.createChannel(this)
        ReminderScheduler.schedule(this, settings.current)
    }
}
