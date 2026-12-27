package com.cartavia.app.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.cartavia.app.BuildConfig
import com.cartavia.app.core.database.CartaviaDatabase
import com.cartavia.app.core.database.JournalDao
import com.cartavia.app.core.database.LegalConsentDao
import com.cartavia.app.data.local.slm.LocalSlmRuntime
import com.cartavia.app.data.local.slm.SlmRuntimeGateway
import com.cartavia.app.data.local.v3.KnowledgeBaseV3Loader
import com.cartavia.app.data.remote.CartaviaAiBackendClient
import com.cartavia.app.data.remote.CartaviaBackendGateway
import com.cartavia.app.data.remote.DefaultNetworkConnectivityChecker
import com.cartavia.app.data.remote.GeminiApiClient
import com.cartavia.app.data.remote.GeminiGateway
import com.cartavia.app.data.remote.NetworkConnectivityChecker
import com.cartavia.app.data.repository.OfflineJournalRepository
import com.cartavia.app.data.repository.OfflineLegalConsentRepository
import com.cartavia.app.data.repository.OfflineTarotRepository
import com.cartavia.app.domain.engine.AiProviderRouter
import com.cartavia.app.domain.engine.DefaultShuffleEngine
import com.cartavia.app.domain.engine.DefaultSpreadEngine
import com.cartavia.app.domain.engine.ReadingInterpreter
import com.cartavia.app.domain.engine.ShuffleEngine
import com.cartavia.app.domain.engine.SpreadEngine
import com.cartavia.app.domain.repository.JournalRepository
import com.cartavia.app.domain.repository.LegalConsentRepository
import com.cartavia.app.domain.repository.TarotRepository
import com.cartavia.app.domain.safety.CrisisInterceptionEngine
import com.cartavia.app.domain.safety.DefaultCrisisInterceptionEngine
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CartaviaBindingsModule {

    @Binds
    @Singleton
    abstract fun bindTarotRepository(impl: OfflineTarotRepository): TarotRepository

    @Binds
    @Singleton
    abstract fun bindLegalConsentRepository(
        impl: OfflineLegalConsentRepository
    ): LegalConsentRepository

    @Binds
    @Singleton
    abstract fun bindJournalRepository(
        impl: OfflineJournalRepository
    ): JournalRepository

    @Binds
    @Singleton
    abstract fun bindSpreadEngine(impl: DefaultSpreadEngine): SpreadEngine

    @Binds
    @Singleton
    abstract fun bindReadingInterpreter(
        impl: AiProviderRouter
    ): ReadingInterpreter

    @Binds
    @Singleton
    abstract fun bindCartaviaBackendGateway(
        impl: CartaviaAiBackendClient
    ): CartaviaBackendGateway

    @Binds
    @Singleton
    abstract fun bindNetworkConnectivityChecker(
        impl: DefaultNetworkConnectivityChecker
    ): NetworkConnectivityChecker

    @Binds
    @Singleton
    abstract fun bindGeminiGateway(
        impl: GeminiApiClient
    ): GeminiGateway

    @Binds
    @Singleton
    abstract fun bindSlmRuntimeGateway(
        impl: LocalSlmRuntime
    ): SlmRuntimeGateway

    @Binds
    @Singleton
    abstract fun bindCrisisInterceptionEngine(
        impl: DefaultCrisisInterceptionEngine
    ): CrisisInterceptionEngine
}

@Module
@InstallIn(SingletonComponent::class)
object CartaviaProvidersModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    @Provides
    @Singleton
    fun provideKnowledgeBaseV3Loader(json: Json): KnowledgeBaseV3Loader =
        KnowledgeBaseV3Loader(json)

    @Provides
    @Singleton
    fun provideSecureRandom(): SecureRandom = SecureRandom()

    @Provides
    @Singleton
    fun provideShuffleEngine(secureRandom: SecureRandom): ShuffleEngine =
        DefaultShuffleEngine(secureRandom)

    @Provides
    @Singleton
    fun provideCartaviaDatabase(
        @ApplicationContext context: Context
    ): CartaviaDatabase = Room.databaseBuilder(
        context,
        CartaviaDatabase::class.java,
        "cartavia_offline.db"
    ).build()

    @Provides
    fun provideJournalDao(database: CartaviaDatabase): JournalDao =
        database.journalDao()

    @Provides
    fun provideLegalConsentDao(database: CartaviaDatabase): LegalConsentDao =
        database.legalConsentDao()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .callTimeout(12, TimeUnit.SECONDS)
        .build()

    @Provides
    @Named("defaultGeminiApiKey")
    fun provideDefaultGeminiApiKey(): String =
        if (BuildConfig.DEBUG) BuildConfig.GEMINI_API_KEY else ""

    @Provides
    @Named("backendBaseUrl")
    fun provideBackendBaseUrl(): String = BuildConfig.CARTAVIA_BACKEND_URL

    @Provides
    @Singleton
    fun provideLegalConsentDataStore(
        @ApplicationContext context: Context
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        produceFile = { context.preferencesDataStoreFile("cartavia_legal_consent") }
    )
}
