package com.glinet.configurator.data.datasource.remote.http

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Body
import retrofit2.http.Query

/**
 * Retrofit service interface for GL-iNet router HTTP API operations.
 *
 * This service provides HTTP endpoints for:
 * - Router status and information
 * - Configuration operations
 * - Firmware management
 */
interface RouterHttpService {

    /**
     * Gets the current router status.
     */
    @GET("cgi-bin/api/router/status")
    suspend fun getRouterStatus(): Response<Map<String, Any>>

    /**
     * Gets router system information.
     */
    @GET("cgi-bin/api/router/info")
    suspend fun getRouterInfo(): Response<Map<String, Any>>

    /**
     * Gets current network configuration.
     */
    @GET("cgi-bin/api/network/status")
    suspend fun getNetworkStatus(): Response<Map<String, Any>>

    /**
     * Gets VPN status.
     */
    @GET("cgi-bin/api/vpn/status")
    suspend fun getVpnStatus(): Response<Map<String, Any>>

    /**
     * Gets firewall rules.
     */
    @GET("cgi-bin/api/firewall/rules")
    suspend fun getFirewallRules(): Response<Map<String, Any>>

    /**
     * Applies configuration changes.
     */
    @POST("cgi-bin/api/router/apply")
    suspend fun applyConfiguration(@Body config: Map<String, Any>): Response<Map<String, Any>>
}
