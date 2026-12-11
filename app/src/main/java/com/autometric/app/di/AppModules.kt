package com.autometric.app.di

import android.content.Context
import androidx.room.Room
import com.autometric.app.BuildConfig
import com.autometric.app.data.local.AutoMetricDatabase
import com.autometric.app.data.local.CatalogCacheDao
import com.autometric.app.data.remote.NhtsaRecallsApi
import com.autometric.app.data.remote.NhtsaVpicApi
import com.autometric.app.data.repository.GarageRepositoryImpl
import com.autometric.app.data.repository.VehicleCatalogRepositoryImpl
import com.autometric.app.domain.repository.GarageRepository
import com.autometric.app.domain.repository.VehicleCatalogRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.net.Inet4Address
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class VpicRetrofit

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class RecallsRetrofit

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val VPIC_BASE_URL = "https://vpic.nhtsa.dot.gov/api/"
    private const val RECALLS_BASE_URL = "https://api.nhtsa.gov/"
    private const val CONNECT_TIMEOUT_SECONDS = 30L
    private const val READ_TIMEOUT_SECONDS = 45L
    private const val WRITE_TIMEOUT_SECONDS = 30L
    private const val CALL_TIMEOUT_SECONDS = 60L

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        val ipv4FirstDns = object : Dns {
            override fun lookup(hostname: String) =
                Dns.SYSTEM.lookup(hostname).sortedBy { it !is Inet4Address }
        }
        return OkHttpClient.Builder()
            .dns(ipv4FirstDns)
            .retryOnConnectionFailure(true)
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("User-Agent", "AutoMetric-Android/1.0")
                    .build()
                chain.proceed(request)
            }
            .addInterceptor(logging)
            .build()
    }

    @Provides
    @Singleton
    @VpicRetrofit
    fun provideVpicRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(VPIC_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides
    @Singleton
    @RecallsRetrofit
    fun provideRecallsRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(RECALLS_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides
    @Singleton
    fun provideNhtsaVpicApi(@VpicRetrofit retrofit: Retrofit): NhtsaVpicApi =
        retrofit.create(NhtsaVpicApi::class.java)

    @Provides
    @Singleton
    fun provideNhtsaRecallsApi(@RecallsRetrofit retrofit: Retrofit): NhtsaRecallsApi =
        retrofit.create(NhtsaRecallsApi::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AutoMetricDatabase =
        Room.databaseBuilder(
            context,
            AutoMetricDatabase::class.java,
            AutoMetricDatabase.DATABASE_NAME
        ).build()

    @Provides
    fun provideCatalogCacheDao(database: AutoMetricDatabase): CatalogCacheDao =
        database.catalogCacheDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindGarageRepository(impl: GarageRepositoryImpl): GarageRepository

    @Binds
    @Singleton
    abstract fun bindVehicleCatalogRepository(
        impl: VehicleCatalogRepositoryImpl
    ): VehicleCatalogRepository
}
