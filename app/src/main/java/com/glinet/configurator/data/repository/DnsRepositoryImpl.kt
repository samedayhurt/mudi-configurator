package com.glinet.configurator.data.repository

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.data.datasource.remote.http.DnsHttpDataSource
import com.glinet.configurator.domain.model.DnsRecord
import com.glinet.configurator.domain.repository.DnsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Implementation of [DnsRepository] that manages DNS configuration.
 *
 * This repository handles DNS settings, custom DNS records, and DNS query operations,
 * providing a unified interface for all DNS-related operations.
 *
 * @param httpDataSource The remote HTTP data source for DNS operations
 */
class DnsRepositoryImpl(
    private val httpDataSource: DnsHttpDataSource
) : DnsRepository {

    /**
     * Retrieves current DNS configuration.
     *
     * @return Flow of Result containing DNS configuration information
     */
    override fun getDnsConfiguration(): Flow<Result<String>> = flow {
        try {
            emit(Result.Loading)
            val config = httpDataSource.getDnsConfiguration()
            emit(Result.Success(config))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Sets DNS servers for the router.
     *
     * @param primaryDns The primary DNS server address
     * @param secondaryDns The secondary DNS server address
     * @return Flow of Result indicating operation success or failure
     */
    override fun setDnsServers(primaryDns: String, secondaryDns: String): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            httpDataSource.setDnsServers(primaryDns, secondaryDns)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Retrieves list of custom DNS records.
     *
     * @return Flow of Result containing list of DNS records
     */
    override fun getDnsRecords(): Flow<Result<List<DnsRecord>>> = flow {
        try {
            emit(Result.Loading)
            val recordsDto = httpDataSource.getDnsRecords()
            val records = recordsDto.map { dto ->
                DnsRecord(
                    id = dto.id,
                    hostname = dto.hostname,
                    ipAddress = dto.ipAddress,
                    recordType = dto.recordType
                )
            }
            emit(Result.Success(records))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Adds a custom DNS record.
     *
     * @param record The DNS record to add
     * @return Flow of Result indicating add success or failure
     */
    override fun addDnsRecord(record: DnsRecord): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            httpDataSource.addDnsRecord(record)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Updates an existing DNS record.
     *
     * @param record The DNS record to update
     * @return Flow of Result indicating update success or failure
     */
    override fun updateDnsRecord(record: DnsRecord): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            httpDataSource.updateDnsRecord(record)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Deletes a DNS record.
     *
     * @param recordId The ID of the record to delete
     * @return Flow of Result indicating delete success or failure
     */
    override fun deleteDnsRecord(recordId: String): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            httpDataSource.deleteDnsRecord(recordId)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Enables or disables DNS service.
     *
     * @param enabled True to enable, false to disable
     * @return Flow of Result indicating operation success or failure
     */
    override fun setDnsEnabled(enabled: Boolean): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            httpDataSource.setDnsEnabled(enabled)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Performs a DNS query to resolve a hostname.
     *
     * @param hostname The hostname to resolve
     * @return Flow of Result containing resolved IP address
     */
    override fun queryDns(hostname: String): Flow<Result<String>> = flow {
        try {
            emit(Result.Loading)
            val result = httpDataSource.queryDns(hostname)
            emit(Result.Success(result))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }
}
