package com.glinet.configurator.core.router

/** A physical eSIM card in the router's SIM slot. */
data class EsimCard(
    val eid: String,
    val freeBytes: Long,
    val profiles: List<EsimProfile>,
    /** Messages to operators that could not be sent yet. */
    val pendingMessages: Int
) {
    companion object {
        /** Reads what the script's "esim list" prints. */
        fun parse(report: String): EsimCard {
            val values = report.lines().filter { '=' in it }
                .map { it.substringBefore('=') to it.substringAfter('=').removeSuffix("\r") }
            fun text(name: String) = values.firstOrNull { it.first == name }?.second.orEmpty()
            return EsimCard(
                eid = text("eid"),
                freeBytes = text("free").toLongOrNull() ?: 0,
                profiles = values.filter { it.first == "profile" }.map { (_, line) ->
                    val fields = line.split('\t')
                    EsimProfile(
                        iccid = fields[0],
                        enabled = fields.getOrNull(1) == "on",
                        operator = fields.getOrElse(2) { "" },
                        name = fields.getOrElse(3) { "" },
                        nickname = fields.getOrElse(4) { "" }
                    )
                },
                pendingMessages = text("pending").toIntOrNull() ?: 0
            )
        }
    }
}

data class EsimProfile(
    val iccid: String,
    val enabled: Boolean,
    val operator: String,
    val name: String,
    val nickname: String
) {
    /** What to call it: the user's own name for it, or the operator's. */
    val title: String
        get() = nickname.ifEmpty { listOf(operator, name).filter { it.isNotEmpty() }.distinct().joinToString(", ") }
            .ifEmpty { iccid }
}

/** What to do with the card. [settings] are the script's ESIM_ variables. */
sealed class EsimAction(val name: String, val settings: Map<String, String> = emptyMap()) {
    class Add(code: String, confirmation: String, acceptUnverifiedServer: Boolean) : EsimAction(
        "add",
        mapOf(
            "ESIM_CODE" to code.trim(),
            "ESIM_CONFIRMATION" to confirmation.trim(),
            "ESIM_UNVERIFIED" to if (acceptUnverifiedServer) "1" else ""
        )
    )
    class Enable(iccid: String) : EsimAction("enable", mapOf("ESIM_ICCID" to iccid))
    class Disable(iccid: String) : EsimAction("disable", mapOf("ESIM_ICCID" to iccid))
    class Delete(iccid: String) : EsimAction("delete", mapOf("ESIM_ICCID" to iccid))
    class Rename(iccid: String, name: String) :
        EsimAction("rename", mapOf("ESIM_ICCID" to iccid, "ESIM_NAME" to name.trim()))
    class Sync(acceptUnverifiedServer: Boolean) :
        EsimAction("sync", mapOf("ESIM_UNVERIFIED" to if (acceptUnverifiedServer) "1" else ""))
}
