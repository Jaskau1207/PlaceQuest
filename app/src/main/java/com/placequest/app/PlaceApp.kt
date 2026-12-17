package com.placequest.app

import android.app.Application
import android.content.Context
import com.placequest.app.data.AppDatabase
import com.placequest.app.data.Repository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PlaceApp : Application() {
    lateinit var repo: Repository
        private set

    override fun onCreate() {
        super.onCreate()
        repo = Repository(AppDatabase.create(this).dao(), this)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { repo.seed() }
    }
}

fun Context.repo(): Repository = (applicationContext as PlaceApp).repo
