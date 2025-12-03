package com.glinet.configurator.data.repository

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.data.datasource.remote.http.FirewallHttpDataSource
import com.glinet.configurator.domain.model.FirewallRule
import com.glinet.configurator.domain.repository.FirewallRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Implementation of [FirewallRepository] that manages firewall configuration.
 *
 * This repository handles firewall rules, port forwarding, and security settings,
 * providing a unified interface for all firewall-related operations.
 *
 * @param httpDataSource The remote HTTP data source for firewall operations
 */
class FirewallRepositoryImpl(
    private val httpDataSource: FirewallHttpDataSource
) : FirewallRepository {

    /**
     * Retrieves all firewall rules.
     *
     * @return Flow of Result containing list of FirewallRules
     */
    override fun getFirewallRules(): Flow<Result<List<FirewallRule>>> = flow {
        try {
            emit(Result.Loading)
            val rulesDto = httpDataSource.getFirewallRules()
            val rules = rulesDto.map { dto ->
                FirewallRule(
                    id = dto.id,
                    name = dto.name,
                    protocol = dto.protocol,
                    sourcePort = dto.sourcePort,
                    destinationPort = dto.destinationPort,
                    sourceIp = dto.sourceIp,
                    action = dto.action,
                    isEnabled = dto.isEnabled
                )
            }
            emit(Result.Success(rules))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Adds a new firewall rule.
     *
     * @param rule The firewall rule to add
     * @return Flow of Result indicating add success or failure
     */
    override fun addFirewallRule(rule: FirewallRule): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            httpDataSource.addFirewallRule(rule)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Updates an existing firewall rule.
     *
     * @param rule The firewall rule to update
     * @return Flow of Result indicating update success or failure
     */
    override fun updateFirewallRule(rule: FirewallRule): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            httpDataSource.updateFirewallRule(rule)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Deletes a firewall rule.
     *
     * @param ruleId The ID of the rule to delete
     * @return Flow of Result indicating delete success or failure
     */
    override fun deleteFirewallRule(ruleId: String): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            httpDataSource.deleteFirewallRule(ruleId)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Enables or disables firewall.
     *
     * @param enabled True to enable, false to disable
     * @return Flow of Result indicating operation success or failure
     */
    override fun setFirewallEnabled(enabled: Boolean): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            httpDataSource.setFirewallEnabled(enabled)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Configures port forwarding.
     *
     * @param externalPort The external port
     * @param internalIp The internal IP address
     * @param internalPort The internal port
     * @param protocol The protocol (TCP/UDP)
     * @return Flow of Result indicating configuration success or failure
     */
    override fun configurePortForwarding(
        externalPort: Int,
        internalIp: String,
        internalPort: Int,
        protocol: String
    ): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            httpDataSource.configurePortForwarding(externalPort, internalIp, internalPort, protocol)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Retrieves firewall status.
     *
     * @return Flow of Result containing firewall status information
     */
    override fun getFirewallStatus(): Flow<Result<String>> = flow {
        try {
            emit(Result.Loading)
            val status = httpDataSource.getFirewallStatus()
            emit(Result.Success(status))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }
}
