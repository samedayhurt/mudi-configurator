package com.glinet.configurator.app.di

import com.glinet.configurator.BuildConfig
import com.glinet.configurator.data.datasource.remote.http.RouterHttpService
import com.glinet.configurator.data.datasource.remote.ssh.SshClientFactory
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.jcraft.jsch.JSch
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import timber.log.Timber
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * Network-related dependency injection module.
 *
 * This module provides singleton instances of:
 * - OkHttp client with logging interceptor
 * - Retrofit instance for HTTP operations
 * - SSH client factory for SSH connections
 * - Gson for JSON serialization/deserialization
 *
 * Annotated with:
 * - @Module: Marks this class as a Dagger module
 * - @InstallIn(SingletonComponent::class): Installs this module in the SingletonComponent
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val BASE_URL = "http://192.168.8.1/"
    private const val CONNECT_TIMEOUT_SECONDS = 30L
    private const val READ_TIMEOUT_SECONDS = 30L
    private const val WRITE_TIMEOUT_SECONDS = 30L

    /**
     * Provides a configured HTTP logging interceptor for OkHttp.
     *
     * In debug builds, this logs detailed request and response information.
     * In release builds, no logging is performed.
     *
     * @return A configured HttpLoggingInterceptor instance
     */
    @Provides
    @Singleton
    fun provideHttpLoggingInterceptor(): HttpLoggingInterceptor {
        val loggingInterceptor = HttpLoggingInterceptor { message ->
            Timber.tag("OkHttp").d(message)
        }
        loggingInterceptor.level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BASIC
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
        return loggingInterceptor
    }

    /**
     * Provides a configured OkHttpClient with:
     * - HTTP logging interceptor
     * - Connection, read, and write timeouts
     * - Proper connection pool management
     *
     * @param loggingInterceptor The logging interceptor for debugging
     * @return A configured OkHttpClient instance
     */
    @Provides
    @Singleton
    fun provideOkHttpClient(
        loggingInterceptor: HttpLoggingInterceptor
    ): OkHttpClient {
        Timber.d("Creating OkHttpClient with timeouts: $CONNECT_TIMEOUT_SECONDS seconds")
        return OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Provides a configured Gson instance for JSON serialization/deserialization.
     *
     * The Gson instance is configured with:
     * - Pretty printing disabled for efficiency
     * - Lenient parsing for robustness
     *
     * @return A configured Gson instance
     */
    @Provides
    @Singleton
    fun provideGson(): Gson {
        Timber.d("Creating Gson instance")
        return GsonBuilder()
            .setLenient()
            .create()
    }

    /**
     * Provides a configured Retrofit instance for HTTP operations.
     *
     * Retrofit is configured with:
     * - OkHttp client for HTTP transport
     * - Gson converter for JSON serialization/deserialization
     * - Base URL pointing to the router's API endpoint
     *
     * @param okHttpClient The OkHttp client to use for HTTP requests
     * @param gson The Gson instance for JSON conversion
     * @return A configured Retrofit instance
     */
    @Provides
    @Singleton
    fun provideRetrofit(
        okHttpClient: OkHttpClient,
        gson: Gson
    ): Retrofit {
        Timber.d("Creating Retrofit instance with base URL: $BASE_URL")
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    /**
     * Provides the Retrofit HTTP service for router operations.
     *
     * This service is used to make HTTP API calls to the router.
     *
     * @param retrofit The Retrofit instance
     * @return An implementation of RouterHttpService
     */
    @Provides
    @Singleton
    fun provideRouterHttpService(retrofit: Retrofit): RouterHttpService {
        Timber.d("Creating RouterHttpService")
        return retrofit.create(RouterHttpService::class.java)
    }

    /**
     * Provides a JSch instance for SSH operations.
     *
     * JSch (Java Secure Channel) is a pure Java implementation of SSH2
     * and is used for SSH connections to the router.
     *
     * @return A configured JSch instance
     */
    @Provides
    @Singleton
    fun provideJSch(): JSch {
        Timber.d("Creating JSch instance for SSH operations")
        return JSch()
    }

    /**
     * Provides an SSH client factory for creating SSH connections.
     *
     * The factory wraps JSch and provides a convenient interface for
     * creating SSH connections with proper configuration.
     *
     * @param jsch The JSch instance
     * @return An SshClientFactory instance
     */
    @Provides
    @Singleton
    fun provideSshClientFactory(jsch: JSch): SshClientFactory {
        Timber.d("Creating SshClientFactory")
        return SshClientFactory(jsch)
    }
}
