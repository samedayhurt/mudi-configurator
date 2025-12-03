package com.glinet.configurator.data.datasource.remote.http

import okhttp3.Interceptor
import okhttp3.Response
import timber.log.Timber

/**
 * Interceptor for handling HTTP errors and logging.
 */
class ErrorHandlingInterceptor : Interceptor {
    companion object {
        private const val TAG = "ErrorHandlingInterceptor"
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()

        return try {
            val response = chain.proceed(request)

            when {
                response.code == 401 -> {
                    Timber.tag(TAG).w("Unauthorized (401) - ${request.url}")
                }
                response.code == 403 -> {
                    Timber.tag(TAG).w("Forbidden (403) - ${request.url}")
                }
                response.code == 404 -> {
                    Timber.tag(TAG).w("Not Found (404) - ${request.url}")
                }
                response.code in 500..599 -> {
                    Timber.tag(TAG).e("Server Error (${response.code}) - ${request.url}")
                }
            }

            response
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Network error - ${request.url}")
            throw e
        }
    }
}
