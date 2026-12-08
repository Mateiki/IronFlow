package com.example.ironflow

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class IronFlowApplication : Application() {
  @Inject lateinit var appInitializer: AppInitializer

  override fun onCreate() {
    super.onCreate()
    appInitializer.start()
  }
}
