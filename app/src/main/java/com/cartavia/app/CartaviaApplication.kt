package com.cartavia.app

import android.app.Application
import com.cartavia.app.data.local.slm.SlmRuntimeGateway
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class CartaviaApplication : Application() {

    @Inject
    lateinit var slmRuntimeGateway: SlmRuntimeGateway

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (::slmRuntimeGateway.isInitialized) {
            slmRuntimeGateway.onMemoryTrim(level)
        }
    }
}
