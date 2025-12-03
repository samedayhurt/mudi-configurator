package com.glinet.configurator.domain.model

/**
 * Represents the protocol type for firewall rules.
 */
enum class Protocol {
    /**
     * TCP (Transmission Control Protocol)
     */
    TCP,

    /**
     * UDP (User Datagram Protocol)
     */
    UDP,

    /**
     * Both TCP and UDP
     */
    BOTH,

    /**
     * ICMP (Internet Control Message Protocol)
     */
    ICMP;

    /**
     * Returns the protocol name in lowercase.
     */
    override fun toString(): String = name.lowercase()
}

/**
 * Represents the action type for a firewall rule.
 */
enum class RuleAction {
    /**
     * Accept/Allow the traffic
     */
    ACCEPT,

    /**
     * Reject/Block the traffic
     */
    REJECT,

    /**
     * Drop the traffic
     */
    DROP;

    /**
     * Returns the action name in lowercase.
     */
    override fun toString(): String = name.lowercase()
}

/**
 * Represents the direction of traffic for a firewall rule.
 */
enum class TrafficDirection {
    /**
     * Incoming traffic (ingress)
     */
    INBOUND,

    /**
     * Outgoing traffic (egress)
     */
    OUTBOUND,

    /**
     * Both incoming and outgoing traffic
     */
    BIDIRECTIONAL;

    /**
     * Returns the direction name in lowercase.
     */
    override fun toString(): String = name.lowercase()
}

/**
 * Represents a single firewall rule.
 *
 * @param id Unique identifier for the rule
 * @param name Human-readable name for the rule
 * @param description Detailed description of the rule's purpose
 * @param protocol The protocol type (TCP, UDP, etc.)
 * @param sourceAddress The source IP address or CIDR range (null for any)
 * @param sourcePort The source port or port range (null for any)
 * @param destinationAddress The destination IP address or CIDR range (null for any)
 * @param destinationPort The destination port or port range (null for any)
 * @param action The action to perform on matching traffic
 * @param direction The traffic direction this rule applies to
 * @param isEnabled Whether this rule is currently active
 * @param priority The priority of this rule (lower numbers have higher priority)
 */
data class FirewallRule(
    val id: String,
    val name: String,
    val description: String = "",
    val protocol: Protocol = Protocol.TCP,
    val sourceAddress: String? = null,
    val sourcePort: String? = null,
    val destinationAddress: String? = null,
    val destinationPort: String? = null,
    val action: RuleAction = RuleAction.ACCEPT,
    val direction: TrafficDirection = TrafficDirection.INBOUND,
    val isEnabled: Boolean = true,
    val priority: Int = 100
) {
    init {
        require(id.isNotEmpty()) { "Rule ID must not be empty" }
        require(name.isNotEmpty()) { "Rule name must not be empty" }
        require(priority >= 0) { "Priority must be non-negative" }
    }

    /**
     * Returns a human-readable description of the rule.
     */
    fun getDisplayText(): String {
        val direction = direction.name.lowercase()
        val protocol = protocol.name.lowercase()
        val action = action.name.lowercase()
        val portInfo = when {
            destinationPort != null -> "port $destinationPort"
            sourcePort != null -> "source port $sourcePort"
            else -> "any port"
        }
        return "$action $direction $protocol traffic on $portInfo"
    }

    /**
     * Checks if this rule applies to a specific port.
     *
     * @param port The port number to check
     * @return true if the rule applies to this port
     */
    fun appliesToPort(port: Int): Boolean {
        return when {
            destinationPort != null -> parsePort(destinationPort, port)
            sourcePort != null -> parsePort(sourcePort, port)
            else -> true
        }
    }

    /**
     * Checks if the given port matches the port specification.
     *
     * @param portSpec Port specification (single port, range like "80:8080", or null for any)
     * @param port The port to check
     * @return true if the port matches the specification
     */
    private fun parsePort(portSpec: String, port: Int): Boolean {
        return when {
            portSpec.contains(":") -> {
                val parts = portSpec.split(":")
                if (parts.size == 2) {
                    val start = parts[0].toIntOrNull() ?: return false
                    val end = parts[1].toIntOrNull() ?: return false
                    port in start..end
                } else {
                    false
                }
            }
            else -> portSpec.toIntOrNull() == port
        }
    }

    /**
     * Checks if this rule applies to a specific source address.
     *
     * @param address The IP address to check
     * @return true if the rule applies to this address
     */
    fun appliesToSourceAddress(address: String): Boolean {
        return sourceAddress == null || sourceAddress == address
    }

    /**
     * Checks if this rule applies to a specific destination address.
     *
     * @param address The IP address to check
     * @return true if the rule applies to this address
     */
    fun appliesToDestinationAddress(address: String): Boolean {
        return destinationAddress == null || destinationAddress == address
    }

    /**
     * Returns true if this is an inbound rule.
     */
    fun isInbound(): Boolean = direction == TrafficDirection.INBOUND || direction == TrafficDirection.BIDIRECTIONAL

    /**
     * Returns true if this is an outbound rule.
     */
    fun isOutbound(): Boolean = direction == TrafficDirection.OUTBOUND || direction == TrafficDirection.BIDIRECTIONAL

    /**
     * Returns a string representation suitable for iptables configuration.
     */
    fun toIptablesCommand(): String {
        val protocolFlag = when (protocol) {
            Protocol.TCP -> "-p tcp"
            Protocol.UDP -> "-p udp"
            Protocol.ICMP -> "-p icmp"
            else -> ""
        }
        val sourceFlag = if (sourceAddress != null) "-s $sourceAddress" else ""
        val destFlag = if (destinationAddress != null) "-d $destinationAddress" else ""
        val destPortFlag = if (destinationPort != null) "--dport $destinationPort" else ""
        val sourcePortFlag = if (sourcePort != null) "--sport $sourcePort" else ""
        val actionFlag = "-j ${action.name}"

        return listOf(protocolFlag, sourceFlag, destFlag, destPortFlag, sourcePortFlag, actionFlag)
            .filter { it.isNotEmpty() }
            .joinToString(" ")
    }
}

/**
 * Represents a collection of firewall rules.
 *
 * @param rules List of firewall rules
 * @param isFirewallEnabled Whether the firewall is globally enabled
 */
data class FirewallConfig(
    val rules: List<FirewallRule> = emptyList(),
    val isFirewallEnabled: Boolean = true
) {
    /**
     * Gets all enabled rules.
     */
    fun getEnabledRules(): List<FirewallRule> = rules.filter { it.isEnabled }

    /**
     * Gets rules for a specific direction.
     */
    fun getRulesByDirection(direction: TrafficDirection): List<FirewallRule> =
        rules.filter { it.direction == direction || it.direction == TrafficDirection.BIDIRECTIONAL }

    /**
     * Gets rules for a specific protocol.
     */
    fun getRulesByProtocol(protocol: Protocol): List<FirewallRule> =
        rules.filter { it.protocol == protocol || it.protocol == Protocol.BOTH }

    /**
     * Adds a new rule to the configuration.
     */
    fun addRule(rule: FirewallRule): FirewallConfig {
        return copy(rules = rules + rule)
    }

    /**
     * Removes a rule by ID.
     */
    fun removeRule(ruleId: String): FirewallConfig {
        return copy(rules = rules.filterNot { it.id == ruleId })
    }

    /**
     * Updates an existing rule.
     */
    fun updateRule(rule: FirewallRule): FirewallConfig {
        return copy(rules = rules.map { if (it.id == rule.id) rule else it })
    }
}
