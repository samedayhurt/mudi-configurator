package com.glinet.configurator.domain.repository

import com.glinet.configurator.core.result.Result
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for orchestrating full configuration operations.
 */
interface OrchestrationRepository {
    fun executeFullConfiguration(
        configureSsid: Boolean,
        configureDns: Boolean,
        disableIpv6: Boolean,
        removeCloudPackages: Boolean,
        randomizeMac: Boolean
    ): Flow<Result<Unit>>

    fun getConfigurationProgress(): Flow<Int>
}
