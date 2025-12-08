package com.glinet.configurator.data.datasource.remote.http

import com.glinet.configurator.domain.exception.ConnectionException
import com.glinet.configurator.domain.exception.NetworkException
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import timber.log.Timber
import java.util.concurrent.TimeUnit

/**
 * HTTP client for GL-iNet router web interface communication.
 *
 * Configured with proper timeouts, logging, and error handling
 * for communicating with the router's HTTP endpoints.
 *
 * @property baseUrl The base URL of the router (e.g., "http://192.168.8.1")
 * @property connectTimeoutMs Connection timeout in milliseconds (default: 10000)
 * @property readTimeoutMs Read timeout in milliseconds (default: 30000)
 * @property writeTimeoutMs Write timeout in milliseconds (default: 30000)
 */
class RouterHttpClient(
    val baseUrl: String,
    private val connectTimeoutMs: Long = DEFAULT_CONNECT_TIMEOUT,
    private val readTimeoutMs: Long = DEFAULT_READ_TIMEOUT,
    private val writeTimeoutMs: Long = DEFAULT_WRITE_TIMEOUT
) {
    private var okHttpClient: OkHttpClient? = null

    companion object {
        private const val DEFAULT_CONNECT_TIMEOUT = 10000L
        private const val DEFAULT_READ_TIMEOUT = 30000L
        private const val DEFAULT_WRITE_TIMEOUT = 30000L
        private const val TAG = "RouterHttpClient"
    }

    /**
     * Initializes and returns the OkHttpClient instance.
     *
     * @param enableLogging Whether to enable HTTP request/response logging (default: true)
     * @return Configured OkHttpClient instance
     * @throws NetworkException if client creation fails
     */
    @Throws(NetworkException::class)
    fun getClient(enableLogging: Boolean = true): OkHttpClient {
        return okHttpClient ?: createHttpClient(enableLogging).also { okHttpClient = it }
    }

    /**
     * Creates a new OkHttpClient with configured timeouts and interceptors.
     *
     * @param enableLogging Whether to enable HTTP logging
     * @return Configured OkHttpClient
     * @throws NetworkException if client creation fails
     */
    @Throws(NetworkException::class)
    private fun createHttpClient(enableLogging: Boolean): OkHttpClient {
        return try {
            val builder = OkHttpClient.Builder()
                .connectTimeout(connectTimeoutMs, TimeUnit.MILLISECONDS)
                .readTimeout(readTimeoutMs, TimeUnit.MILLISECONDS)
                .writeTimeout(writeTimeoutMs, TimeUnit.MILLISECONDS)
                .retryOnConnectionFailure(true)

            // Add logging interceptor
            if (enableLogging) {
                val loggingInterceptor = HttpLoggingInterceptor { message ->
                    Timber.tag(TAG).d(message)
                }
                loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BASIC)
                builder.addInterceptor(loggingInterceptor)
            }

            // Add error handling interceptor
            builder.addInterceptor(ErrorHandlingInterceptor())

            builder.build()
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to create HTTP client")
            throw NetworkException("Failed to create HTTP client: ${e.message}", e)
        }
    }

    /**
     * Closes the HTTP client and releases resources.
     */
    fun closeClient() {
        try {
            okHttpClient?.dispatcher?.executorService?.shutdown()
            okHttpClient?.connectionPool?.evictAll()
            okHttpClient = null
            Timber.tag(TAG).d("HTTP client closed")
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error closing HTTP client")
        }
    }

    /**
     * Tests connectivity to the router.
     *
     * @return true if router is reachable, false otherwise
     */
    fun isConnected(): Boolean {
        return try {
            val testUrl = "$baseUrl/cgi-bin/luci"
            val request = okhttp3.Request.Builder()
                .url(testUrl)
                .head()
                .build()

            getClient().newCall(request).execute().use { response ->
                Timber.tag(TAG).d("Connectivity test response code: ${response.code}")
                response.isSuccessful || response.code == 404 // 404 is OK for our purposes
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Connectivity test failed")
            false
        }
    }

    /**
     * Validates the base URL format.
     *
     * @return true if URL format is valid
     */
    fun validateUrl(): Boolean {
        return try {
            baseUrl.toHttpUrlOrNull() != null
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Invalid URL format: $baseUrl")
            false
        }
    }

    /**
     * Gets the router's IPv4 address from the base URL.
     *
     * @return The IPv4 address or hostname
     */
    fun getRouterAddress(): String {
        return try {
            val url = baseUrl.toHttpUrlOrNull()
            url?.host ?: baseUrl
        } catch (e: Exception) {
            baseUrl
        }
    }

    /**
     * Gets the router's port from the base URL.
     *
     * @return The port number or -1 if default
     */
    fun getRouterPort(): Int {
        return try {
            val url = baseUrl.toHttpUrlOrNull()
            url?.port ?: -1
        } catch (e: Exception) {
            -1
        }
    }
}
