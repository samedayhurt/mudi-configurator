package com.glinet.configurator.data.datasource.remote.http

import com.glinet.configurator.domain.exception.NetworkException
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber

/**
 * API service for LuCI (OpenWrt web interface) operations.
 *
 * Handles LuCI-specific operations including UCI configuration retrieval,
 * network management, and system administration through the web interface.
 *
 * @property httpClient The HTTP client instance
 */
class LuciApiService(
    private val httpClient: RouterHttpClient
) {
    private val client: OkHttpClient = httpClient.getClient()
    private val baseUrl: String = httpClient.baseUrl

    companion object {
        private const val TAG = "LuciApiService"
        private const val ENDPOINT_RPC = "/cgi-bin/luci/rpc"
        private const val ENDPOINT_UCI = "/cgi-bin/luci/rpc/uci"
        private const val ENDPOINT_SYSTEM = "/cgi-bin/luci/rpc/sys"
        private const val ENDPOINT_NETWORK = "/cgi-bin/luci/rpc/network"
        private const val PARAM_METHOD = "method"
    }

    /**
     * Executes a LuCI RPC method call.
     *
     * @param method The RPC method name
     * @param params Optional parameters map
     * @return Response from the RPC call as string
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun rpcCall(method: String, params: Map<String, String>? = null): String {
        return try {
            Timber.tag(TAG).d("Calling RPC method: $method")

            val bodyBuilder = FormBody.Builder()
                .add(PARAM_METHOD, method)

            params?.forEach { (key, value) ->
                bodyBuilder.add(key, value)
            }

            val request = Request.Builder()
                .url("$baseUrl$ENDPOINT_RPC")
                .post(bodyBuilder.build())
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    response.body?.string() ?: "{}"
                } else {
                    Timber.tag(TAG).e("RPC call failed: ${response.code}")
                    throw NetworkException("RPC call failed: ${response.code}")
                }
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error calling RPC method: $method")
            throw NetworkException("RPC call error: ${e.message}", e)
        }
    }

    /**
     * Gets UCI configuration.
     *
     * @param config The configuration name
     * @return UCI configuration as JSON string
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun getUciConfig(config: String): String {
        return try {
            Timber.tag(TAG).d("Getting UCI config: $config")

            val request = Request.Builder()
                .url("$baseUrl$ENDPOINT_UCI?config=$config")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    response.body?.string() ?: "{}"
                } else {
                    Timber.tag(TAG).e("Failed to get UCI config: ${response.code}")
                    throw NetworkException("Failed to get UCI config: ${response.code}")
                }
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error getting UCI config")
            throw NetworkException("Error getting UCI config: ${e.message}", e)
        }
    }

    /**
     * Sets UCI configuration value.
     *
     * @param config The configuration name
     * @param section The section name
     * @param option The option name
     * @param value The value to set
     * @return Response from the API
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun setUciValue(
        config: String,
        section: String,
        option: String,
        value: String
    ): String {
        return try {
            Timber.tag(TAG).d("Setting UCI value: $config.$section.$option = $value")

            val params = mapOf(
                "config" to config,
                "section" to section,
                "option" to option,
                "value" to value
            )

            rpcCall("uci.set", params)
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error setting UCI value")
            throw NetworkException("Error setting UCI value: ${e.message}", e)
        }
    }

    /**
     * Gets system information.
     *
     * @return System information as JSON string
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun getSystemInfo(): String {
        return try {
            Timber.tag(TAG).d("Getting system info")

            val request = Request.Builder()
                .url("$baseUrl$ENDPOINT_SYSTEM")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    response.body?.string() ?: "{}"
                } else {
                    Timber.tag(TAG).e("Failed to get system info: ${response.code}")
                    throw NetworkException("Failed to get system info: ${response.code}")
                }
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error getting system info")
            throw NetworkException("Error getting system info: ${e.message}", e)
        }
    }

    /**
     * Gets network status.
     *
     * @return Network status as JSON string
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun getNetworkStatus(): String {
        return try {
            Timber.tag(TAG).d("Getting network status")

            val request = Request.Builder()
                .url("$baseUrl$ENDPOINT_NETWORK")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    response.body?.string() ?: "{}"
                } else {
                    Timber.tag(TAG).e("Failed to get network status: ${response.code}")
                    throw NetworkException("Failed to get network status: ${response.code}")
                }
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error getting network status")
            throw NetworkException("Error getting network status: ${e.message}", e)
        }
    }

    /**
     * Restarts a service.
     *
     * @param service The service name to restart
     * @return Response from the API
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun restartService(service: String): String {
        return try {
            Timber.tag(TAG).d("Restarting service: $service")

            rpcCall("service.restart", mapOf("service" to service))
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error restarting service")
            throw NetworkException("Error restarting service: ${e.message}", e)
        }
    }

    /**
     * Stops a service.
     *
     * @param service The service name to stop
     * @return Response from the API
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun stopService(service: String): String {
        return try {
            Timber.tag(TAG).d("Stopping service: $service")

            rpcCall("service.stop", mapOf("service" to service))
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error stopping service")
            throw NetworkException("Error stopping service: ${e.message}", e)
        }
    }

    /**
     * Starts a service.
     *
     * @param service The service name to start
     * @return Response from the API
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun startService(service: String): String {
        return try {
            Timber.tag(TAG).d("Starting service: $service")

            rpcCall("service.start", mapOf("service" to service))
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error starting service")
            throw NetworkException("Error starting service: ${e.message}", e)
        }
    }

    /**
     * Gets network interface information.
     *
     * @return Interface information as JSON string
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun getNetworkInterfaces(): String {
        return try {
            Timber.tag(TAG).d("Getting network interfaces")

            rpcCall("network.get_interfaces")
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error getting network interfaces")
            throw NetworkException("Error getting network interfaces: ${e.message}", e)
        }
    }

    /**
     * Gets firewall status.
     *
     * @return Firewall status as JSON string
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun getFirewallStatus(): String {
        return try {
            Timber.tag(TAG).d("Getting firewall status")

            rpcCall("firewall.get_status")
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error getting firewall status")
            throw NetworkException("Error getting firewall status: ${e.message}", e)
        }
    }

    /**
     * Gets DHCP client status.
     *
     * @return DHCP client info as JSON string
     * @throws NetworkException if request fails
     */
    @Throws(NetworkException::class)
    fun getDhcpStatus(): String {
        return try {
            Timber.tag(TAG).d("Getting DHCP status")

            rpcCall("dhcp.get_status")
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error getting DHCP status")
            throw NetworkException("Error getting DHCP status: ${e.message}", e)
        }
    }

    /**
     * Closes the API service.
     */
    fun close() {
        try {
            httpClient.closeClient()
            Timber.tag(TAG).d("LuCI API service closed")
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error closing LuCI API service")
        }
    }
}
