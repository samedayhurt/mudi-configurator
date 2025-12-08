package com.glinet.configurator.domain.repository

import com.glinet.configurator.core.result.Result
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for package management operations.
 */
interface PackagesRepository {
    fun removePackage(packageName: String): Flow<Result<Unit>>
    fun installPackage(packageName: String): Flow<Result<Unit>>
    fun listInstalledPackages(): Flow<Result<List<String>>>
    fun isPackageInstalled(packageName: String): Flow<Result<Boolean>>
    fun updatePackageLists(): Flow<Result<Unit>>
}
