package com.glinet.configurator.data.datasource.remote.http

import com.glinet.configurator.domain.exception.ConnectionException
import com.glinet.configurator.domain.exception.NetworkException
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import timber.log.Timber

/**
 * API service for communicating with GL-iNet router HTTP endpoints.
 *
 * Handles authentication, device information retrieval, and general
 * HTTP operations with the router's web interface.
 *
 * @property httpClient The HTTP client instance
 */
class RouterApiService(
    private val httpClient: RouterHttpClient
) {
    private val client: OkHttpClient = httpClient.getClient()
    private val baseUrl: String = httpClient.baseUrl

    companion object {
        private const val TAG = "RouterApiService"
        private const val ENDPOINT_LOGIN = "/cgi-bin/luci"
        private const val ENDPOINT_STATUS = "/api/status"
        private const val ENDPOINT_DEVICE_INFO = "/api/device"
        private const val PARAM_USERNAME = "username"
        private const val PARAM_PASSWORD = "password"
        private const val PARAM_OPERATION = "operation"
    }

    /**
     * Authenticates with the router using username and password.
     *
     * @param username The username for authentication
     * @param password The password for authentication
     * @return true if authentication successful, false otherwise
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun authenticate(username: String, password: String): Boolean {
        return try {
            Timber.tag(TAG).d("Authenticating with router")

            val body = FormBody.Builder()
                .add(PARAM_USERNAME, username)
                .add(PARAM_PASSWORD, password)
                .build()

            val request = Request.Builder()
                .url("$baseUrl$ENDPOINT_LOGIN")
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                val success = response.isSuccessful
                Timber.tag(TAG).d("Authentication response: ${response.code}")
                success
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Authentication failed")
            throw NetworkException("Authentication failed: ${e.message}", e)
        }
    }

    /**
     * Gets device status information.
     *
     * @return Device status as JSON string
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun getDeviceStatus(): String {
        return try {
            Timber.tag(TAG).d("Fetching device status")

            val request = Request.Builder()
                .url("$baseUrl$ENDPOINT_STATUS")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    response.body?.string() ?: "{}"
                } else {
                    Timber.tag(TAG).e("Failed to get device status: ${response.code}")
                    throw NetworkException("Failed to get device status: ${response.code}")
                }
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error fetching device status")
            throw NetworkException("Error fetching device status: ${e.message}", e)
        }
    }

    /**
     * Gets device information.
     *
     * @return Device information as JSON string
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun getDeviceInfo(): String {
        return try {
            Timber.tag(TAG).d("Fetching device info")

            val request = Request.Builder()
                .url("$baseUrl$ENDPOINT_DEVICE_INFO")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    response.body?.string() ?: "{}"
                } else {
                    Timber.tag(TAG).e("Failed to get device info: ${response.code}")
                    throw NetworkException("Failed to get device info: ${response.code}")
                }
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error fetching device info")
            throw NetworkException("Error fetching device info: ${e.message}", e)
        }
    }

    /**
     * Performs a generic GET request to the router API.
     *
     * @param endpoint The API endpoint (relative to base URL)
     * @param headers Optional headers map
     * @return Response body as string
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun get(endpoint: String, headers: Map<String, String>? = null): String {
        return try {
            val url = if (endpoint.startsWith("/")) "$baseUrl$endpoint" else "$baseUrl/$endpoint"

            val requestBuilder = Request.Builder().url(url).get()

            headers?.forEach { (key, value) ->
                requestBuilder.addHeader(key, value)
            }

            val request = requestBuilder.build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    response.body?.string() ?: "{}"
                } else {
                    Timber.tag(TAG).e("GET request failed: ${response.code} - $url")
                    throw NetworkException("GET request failed: ${response.code}")
                }
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error performing GET request")
            throw NetworkException("GET request error: ${e.message}", e)
        }
    }

    /**
     * Performs a generic POST request to the router API.
     *
     * @param endpoint The API endpoint (relative to base URL)
     * @param params Request parameters as map
     * @param headers Optional headers map
     * @return Response body as string
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun post(
        endpoint: String,
        params: Map<String, String> = emptyMap(),
        headers: Map<String, String>? = null
    ): String {
        return try {
            val url = if (endpoint.startsWith("/")) "$baseUrl$endpoint" else "$baseUrl/$endpoint"

            val bodyBuilder = FormBody.Builder()
            params.forEach { (key, value) ->
                bodyBuilder.add(key, value)
            }

            val requestBuilder = Request.Builder()
                .url(url)
                .post(bodyBuilder.build())

            headers?.forEach { (key, value) ->
                requestBuilder.addHeader(key, value)
            }

            val request = requestBuilder.build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    response.body?.string() ?: "{}"
                } else {
                    Timber.tag(TAG).e("POST request failed: ${response.code} - $url")
                    throw NetworkException("POST request failed: ${response.code}")
                }
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error performing POST request")
            throw NetworkException("POST request error: ${e.message}", e)
        }
    }

    /**
     * Resets the router to factory settings.
     *
     * @return Response message
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun resetFactory(): String {
        return try {
            Timber.tag(TAG).d("Resetting router to factory settings")

            val params = mapOf(PARAM_OPERATION to "reset")
            post("/api/system/reset", params)
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Factory reset failed")
            throw NetworkException("Factory reset failed: ${e.message}", e)
        }
    }

    /**
     * Reboots the router.
     *
     * @return Response message
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun reboot(): String {
        return try {
            Timber.tag(TAG).d("Rebooting router")

            val params = mapOf(PARAM_OPERATION to "reboot")
            post("/api/system/reboot", params)
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Reboot failed")
            throw NetworkException("Reboot failed: ${e.message}", e)
        }
    }

    /**
     * Closes HTTP connections.
     */
    fun close() {
        try {
            httpClient.closeClient()
            Timber.tag(TAG).d("API service closed")
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error closing API service")
        }
    }
}
