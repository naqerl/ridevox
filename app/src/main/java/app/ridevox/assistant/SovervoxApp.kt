package app.ridevox.assistant

import android.app.Application
import app.ridevox.assistant.assistant.AssistantController

class RidevoxApp : Application() {
    lateinit var controller: AssistantController
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        controller = AssistantController(applicationContext)
        if (app.ridevox.assistant.config.ConfigStore.load(applicationContext).keepChatHistory) {
            runCatching { app.ridevox.assistant.system.ChatHistoryStore.prune(applicationContext) }
        }
    }

    companion object {
        @Volatile
        lateinit var instance: RidevoxApp
            private set
    }
}
