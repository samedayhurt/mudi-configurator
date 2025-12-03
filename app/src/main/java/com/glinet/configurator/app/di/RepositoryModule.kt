package com.glinet.configurator.app.di

import com.glinet.configurator.data.datasource.remote.http.RouterHttpDataSource
import com.glinet.configurator.data.repository.RouterRepositoryImpl
import com.glinet.configurator.domain.repository.RouterRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import timber.log.Timber
import javax.inject.Singleton

/**
 * Repository-level dependency injection module.
 *
 * This module provides bindings for repository interfaces to their implementations.
 * Repositories serve as the bridge between the domain layer (use cases) and the
 * data layer (data sources).
 *
 * Annotated with:
 * - @Module: Marks this class as a Dagger module
 * - @InstallIn(SingletonComponent::class): Installs this module in the SingletonComponent
 */
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    /**
     * Provides an implementation of [RouterRepository].
     *
     * This binds the [RouterRepository] interface to its implementation [RouterRepositoryImpl].
     * When any component requests a [RouterRepository], Hilt will inject an instance of
     * [RouterRepositoryImpl].
     *
     * @param httpDataSource The HTTP data source for router operations
     * @return An instance of RouterRepository
     */
    @Provides
    @Singleton
    fun provideRouterRepository(
        httpDataSource: RouterHttpDataSource
    ): RouterRepository {
        Timber.d("Creating RouterRepository instance")
        return RouterRepositoryImpl(httpDataSource)
    }

    /**
     * Provides an implementation of [RouterHttpDataSource].
     *
     * This data source handles all HTTP communication with the router API.
     * It uses Retrofit to make HTTP requests and should be injected into
     * repository implementations.
     *
     * For now, this is a placeholder that demonstrates how to provide data sources.
     * Implement the actual data source based on your API requirements.
     *
     * @return An instance of RouterHttpDataSource
     */
    @Provides
    @Singleton
    fun provideRouterHttpDataSource(): RouterHttpDataSource {
        Timber.d("Creating RouterHttpDataSource instance")
        // This will be implemented in the data layer
        // For now, returning a default implementation
        // You may want to create the actual implementation in the data/datasource module
        return RouterHttpDataSource()
    }
}
