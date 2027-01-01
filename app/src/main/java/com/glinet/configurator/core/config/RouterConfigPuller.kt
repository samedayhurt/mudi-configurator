package com.glinet.configurator.core.config

import com.glinet.configurator.core.router.RouterScript
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads the router's current settings over SSH, for pre-filling the form and
 * for the before/after comparison.
 */
@Singleton
class RouterConfigPuller @Inject constructor(
    private val routerScript: RouterScript
) {
    /** Blocks; call from Dispatchers.IO. */
    fun pullCurrentConfiguration(): RouterConfiguration = routerScript.readCurrentConfiguration()
}
