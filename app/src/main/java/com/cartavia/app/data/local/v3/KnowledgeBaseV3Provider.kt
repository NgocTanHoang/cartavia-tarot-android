package com.cartavia.app.data.local.v3

import android.content.Context
import com.cartavia.app.domain.model.v3.KnowledgeBaseV3
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lazy, thread-safe provider for KnowledgeBaseV3 assets.
 * Never crashes production if V3 assets cannot load; returns null so AiProviderRouter
 * falls back cleanly to the verified V2.3 offline engine.
 */
@Singleton
class KnowledgeBaseV3Provider @Inject constructor(
    @ApplicationContext private val context: Context,
    private val loader: KnowledgeBaseV3Loader
) {
    private val cached = AtomicReference<KnowledgeBaseV3?>(null)
    @Volatile private var loadAttempted = false
    @Volatile var lastLoadTimeMs: Long = 0L
        private set
    @Volatile var lastLoadError: String? = null
        private set

    fun getOrLoad(): KnowledgeBaseV3? {
        cached.get()?.let { return it }
        if (loadAttempted) return cached.get()
        synchronized(this) {
            cached.get()?.let { return it }
            if (loadAttempted) return cached.get()
            loadAttempted = true
            val t0 = System.nanoTime()
            return try {
                val loaded = loader.loadFromAssets(context.assets, "tarot/v3")
                lastLoadTimeMs = (System.nanoTime() - t0) / 1_000_000L
                cached.set(loaded)
                loaded
            } catch (t: Throwable) {
                lastLoadTimeMs = (System.nanoTime() - t0) / 1_000_000L
                lastLoadError = t.javaClass.simpleName
                null
            }
        }
    }
}
