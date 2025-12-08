package com.glinet.configurator.data.datasource.remote.http

import com.glinet.configurator.domain.model.RouterModel
import timber.log.Timber
import javax.inject.Inject

/**
 * Data transfer object for router information.
 */
data class RouterInfoDto(
    val model: RouterModel = RouterModel.UNKNOWN,
    val firmwareVersion: String = "",
    val uptime: Long = 0,
    val macAddress: String = "",
    val hostname: String = "router",
    val ipAddress: String = "192.168.8.1"
)

/**
 * Data source for HTTP communication with GL-iNet routers.
 */
class RouterHttpDataSource @Inject constructor() {

    suspend fun getRouterInfo(): RouterInfoDto {
        Timber.d("Getting router info")
        return RouterInfoDto()
    }

    suspend fun rebootRouter() {
        Timber.d("Rebooting router")
    }

    suspend fun factoryReset() {
        Timber.d("Factory resetting router")
    }
}
