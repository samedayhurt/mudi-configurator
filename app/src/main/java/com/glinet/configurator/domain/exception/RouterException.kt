package com.glinet.configurator.domain.exception

/**
 * Base exception class for router-related operations.
 *
 * @param message The error message describing what went wrong
 * @param cause The underlying cause of this exception
 */
open class RouterException(
    message: String? = null,
    cause: Throwable? = null
) : Exception(message, cause)

/**
 * Exception thrown when a connection to the router cannot be established.
 *
 * @param message The error message describing the connection failure
 * @param cause The underlying cause of this exception
 */
class ConnectionException(
    message: String? = null,
    cause: Throwable? = null
) : RouterException(message, cause)

/**
 * Exception thrown when an SSH connection or operation fails.
 *
 * @param message The error message describing the SSH failure
 * @param cause The underlying cause of this exception
 */
class SshException(
    message: String? = null,
    cause: Throwable? = null
) : RouterException(message, cause)

/**
 * Exception thrown when a firmware operation fails.
 *
 * @param message The error message describing the firmware operation failure
 * @param cause The underlying cause of this exception
 */
class FirmwareException(
    message: String? = null,
    cause: Throwable? = null
) : RouterException(message, cause)

/**
 * Exception thrown when a configuration operation fails.
 *
 * @param message The error message describing the configuration failure
 * @param cause The underlying cause of this exception
 */
class ConfigurationException(
    message: String? = null,
    cause: Throwable? = null
) : RouterException(message, cause)

/**
 * Exception thrown when a network operation fails.
 *
 * @param message The error message describing the network failure
 * @param cause The underlying cause of this exception
 */
class NetworkException(
    message: String? = null,
    cause: Throwable? = null
) : RouterException(message, cause)

/**
 * Exception thrown when a BlueMerle operation fails.
 *
 * @param message The error message describing the BlueMerle failure
 * @param cause The underlying cause of this exception
 */
class BlueMerleException(
    message: String? = null,
    cause: Throwable? = null
) : RouterException(message, cause)

/**
 * Exception thrown when authentication fails.
 *
 * @param message The error message describing the authentication failure
 * @param cause The underlying cause of this exception
 */
class AuthenticationException(
    message: String? = null,
    cause: Throwable? = null
) : RouterException(message, cause)
