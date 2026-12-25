package com.kaiqiu.app

import android.app.Application
import android.content.Context
import com.kaiqiu.app.data.ApiClient
import com.kaiqiu.app.data.KaiqiuRepository
import com.kaiqiu.app.data.SessionStore

class AppContainer(context: Context) {
    val session: SessionStore = SessionStore(context)
    val api: ApiClient = ApiClient(tokenProvider = { session.token.value })
    val repository: KaiqiuRepository = KaiqiuRepository(api)
}

class KaiqiuApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
