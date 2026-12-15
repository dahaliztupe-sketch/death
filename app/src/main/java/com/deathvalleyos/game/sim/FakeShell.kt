package com.deathvalleyos.game.sim

/**
 * Pure simulated IT helpdesk shell with a fixed diagnostic and administration command grammar.
 * Mutates only the passed in-memory SimDeviceState and produces single-line output.
 * Unknown commands return "unknown command" with zero state mutation.
 */
object FakeShell {

    data class Result(
        val state: SimDeviceState,
        val outputLine: String,
    )

    val supportedCommands: List<String> = listOf(
        "help", "users", "groups", "whoami",
        "enable", "disable", "unlock", "reset",
        "add", "remove", "services", "start",
        "stop", "queue", "clear", "mailboxes",
        "forward", "shares", "grant",
        "ping", "nslookup", "ipconfig", "netstat", "ps", "kill", "tail",
        "nodes", "connect", "traceroute", "events",
        "fw", "siem", "deps", "restore",
    )

    fun execute(device: SimDeviceState, rawCommand: String): Result {
        val tokens = rawCommand.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) {
            return Result(device, "unknown command")
        }
        val cmd = tokens[0].lowercase()
        val args = tokens.drop(1)

        return when (cmd) {
            "help" -> Result(
                device,
                "commands: help, users, groups, whoami, enable, disable, unlock, reset, add, remove, services, start, stop, queue, clear [job], mailboxes, forward, shares, grant, ping, nslookup, ipconfig, netstat, ps, kill, tail, nodes, connect, traceroute, events, fw, siem, deps, restore",
            )
            "whoami" -> Result(device, "operator@${device.hostname} (helpdesk)")
            "ipconfig" -> {
                val dnsMode = if (device.autoDnsEnabled) "auto(10.24.99.10)" else "manual(broken)"
                val vpn = if (device.vpnConnected) "up" else "down"
                val proxy = device.rogueProxyHost.ifBlank { "none" }
                Result(device, "ip=${device.ipAddress} | subnet=${device.roomId} | dns=$dnsMode | vpn=$vpn | proxy=$proxy")
            }
            "ping" -> {
                val target = args.getOrNull(0)
                if (target.isNullOrBlank() || args.size != 1) {
                    Result(device, "unknown command")
                } else if (!device.vpnConnected && target.contains("core", ignoreCase = true)) {
                    Result(device, "ping $target: timeout (vpn tunnel down)")
                } else {
                    Result(device, "ping $target (${device.ipAddress}): 4 packets transmitted, 4 received, rtt=2ms")
                }
            }
            "nslookup" -> {
                val host = args.getOrNull(0)
                if (host.isNullOrBlank() || args.size != 1) {
                    Result(device, "unknown command")
                } else if (!device.autoDnsEnabled) {
                    Result(device, "nslookup $host: SERVFAIL (auto DNS disabled)")
                } else {
                    Result(device, "nslookup $host: resolved via 10.24.99.10 -> ${device.ipAddress}")
                }
            }
            "netstat" -> {
                val openSvcs = device.services.entries
                    .filter { it.value }
                    .joinToString(", ") { "${it.key}:listen" }
                    .ifBlank { "no open listeners" }
                Result(device, "sockets(${device.hostname}): $openSvcs")
            }
            "ps" -> {
                val high = device.highCpuProcess.ifBlank { "none" }
                Result(device, "procs(${device.hostname}): kernel=ok | agent=ok | hotspot=$high")
            }
            "kill" -> {
                val proc = args.getOrNull(0)
                if (proc.isNullOrBlank() || args.size != 1) {
                    Result(device, "unknown command")
                } else if (device.highCpuProcess.isNotBlank() &&
                    (device.highCpuProcess.contains(proc, ignoreCase = true) || proc.equals("hotspot", ignoreCase = true))
                ) {
                    Result(
                        device.copy(
                            highCpuProcess = "",
                            adAuditLog = (device.adAuditLog + "CLI kill $proc on ${device.hostname}").takeLast(20),
                        ),
                        "terminated process $proc cleanly",
                    )
                } else {
                    Result(device, "no matching runaway process '$proc'")
                }
            }
            "tail" -> {
                val lastLogs = device.adAuditLog.takeLast(3).joinToString(" | ").ifBlank { "audit log clean" }
                Result(device, "tail: $lastLogs")
            }
            "nodes" -> Result(device, "node=${device.hostname}[${device.ipAddress},${device.roomId}]")
            "connect" -> {
                val host = args.getOrNull(0)
                if (host.isNullOrBlank() || args.size != 1) {
                    Result(device, "unknown command")
                } else if (host.equals(device.hostname, ignoreCase = true)) {
                    Result(device, "already connected to ${device.hostname}")
                } else {
                    Result(device, "node $host not reachable in standalone mode")
                }
            }
            "traceroute" -> {
                val target = args.getOrNull(0)
                if (target.isNullOrBlank() || args.size != 1) {
                    Result(device, "unknown command")
                } else {
                    Result(device, "trace ${device.hostname}(${device.ipAddress}) -> 10.24.99.1(spine) -> $target (2ms)")
                }
            }
            "events" -> {
                val evs = device.adAuditLog.takeLast(4).joinToString(" | ").ifBlank { "no active room events" }
                Result(device, "events(${device.hostname}): $evs")
            }
            "fw" -> {
                val sub = args.getOrNull(0)?.lowercase()
                when {
                    sub == null || sub == "list" -> {
                        val rules = device.firewallRules.joinToString(" | ") { r ->
                            "${r.id}:${r.portOrService}[${r.action},${r.sourceIp}]"
                        }.ifBlank { "no rules" }
                        val blocked = if (device.blockedIps.isEmpty()) "none" else device.blockedIps.joinToString(",")
                        Result(device, "fw(${device.hostname}): $rules | blocked=$blocked")
                    }
                    (sub == "deny" || sub == "allow") && args.size == 2 -> {
                        val ruleId = args[1]
                        if (device.firewallRules.none { it.id == ruleId }) {
                            Result(device, "unknown firewall rule '$ruleId'")
                        } else {
                            val action = sub.uppercase()
                            val nextRules = device.firewallRules.map { r ->
                                if (r.id == ruleId) r.copy(action = action) else r
                            }
                            Result(device.copy(firewallRules = nextRules), "firewall rule $ruleId set to $action")
                        }
                    }
                    sub == "block" && args.size == 2 -> {
                        val ip = args[1]
                        val nextBlocked = (device.blockedIps + ip).distinct()
                        val nextLogs = device.siemLogs.map { entry ->
                            if (entry.sourceIp == ip) entry.copy(contained = true) else entry
                        }
                        Result(
                            device.copy(blockedIps = nextBlocked, siemLogs = nextLogs),
                            "blocked ip $ip on ${device.hostname}",
                        )
                    }
                    else -> Result(device, "unknown command")
                }
            }
            "siem" -> {
                val sub = args.getOrNull(0)?.lowercase()
                when {
                    sub == null || sub == "list" -> {
                        val logs = device.siemLogs.joinToString(" | ") { e ->
                            val st = if (e.contained) "contained" else "open"
                            "${e.id}:${e.sourceIp}->${e.targetHostname}[$st]"
                        }.ifBlank { "siem clean" }
                        Result(device, "siem(${device.hostname}): $logs")
                    }
                    sub == "contain" && args.size == 2 -> {
                        val entryId = args[1]
                        val match = device.siemLogs.firstOrNull { it.id == entryId }
                        if (match == null) {
                            Result(device, "unknown siem entry '$entryId'")
                        } else {
                            val nextLogs = device.siemLogs.map { if (it.id == entryId) it.copy(contained = true) else it }
                            val nextBlocked = if (match.sourceIp.isNotBlank()) (device.blockedIps + match.sourceIp).distinct() else device.blockedIps
                            Result(
                                device.copy(siemLogs = nextLogs, blockedIps = nextBlocked),
                                "contained siem event $entryId",
                            )
                        }
                    }
                    else -> Result(device, "unknown command")
                }
            }
            "deps" -> {
                val up = device.upstreamHostname.ifBlank { "root-core" }
                Result(device, "deps(${device.hostname}): upstream=$up | auto_dns=${device.autoDnsEnabled} | vpn=${device.vpnConnected}")
            }
            // Standalone path only: tests, and the shift shell's fallback for verbs it does not
            // handle itself. Unlike the shift path below, this restores the connected device
            // whatever hostname is passed, so do not wire it into the game without the host lookup
            // the shift path has.
            "restore" -> {
                val host = args.getOrNull(0)
                if (host.isNullOrBlank() || args.size != 1) {
                    Result(device, "unknown command")
                } else {
                    val nextServices = device.services.toMutableMap().apply {
                        if ("dir_sync" in this) put("dir_sync", true)
                        if ("audit_log" in this) put("audit_log", true)
                        if ("token_issuer" in this) put("token_issuer", true)
                        if ("vpn_tunnel" in this) put("vpn_tunnel", true)
                    }
                    Result(
                        device.copy(services = nextServices, autoDnsEnabled = true, vpnConnected = true),
                        "restored upstream services on $host",
                    )
                }
            }
            "users" -> {
                val summary = device.users.joinToString(" | ") { u ->
                    val status = if (u.enabled) "on" else "off"
                    val lock = if (u.locked) "locked" else "ok"
                    "${u.username}[$status,$lock,rst=${u.passwordResetCount}]"
                }
                Result(device, summary.ifEmpty { "no users" })
            }
            "groups" -> {
                val summary = device.users.joinToString(" | ") { u ->
                    "${u.username}:(${u.groups.joinToString(",")})"
                }
                Result(device, summary.ifEmpty { "no groups" })
            }
            "enable" -> updateUser(device, args.getOrNull(0)) { it.copy(enabled = true) }?.let {
                Result(it.first, "enabled user ${it.second}")
            } ?: Result(device, "unknown command")
            "disable" -> updateUser(device, args.getOrNull(0)) { it.copy(enabled = false) }?.let {
                Result(it.first, "disabled user ${it.second}")
            } ?: Result(device, "unknown command")
            "unlock" -> updateUser(device, args.getOrNull(0)) { it.copy(locked = false) }?.let {
                Result(it.first, "unlocked user ${it.second}")
            } ?: Result(device, "unknown command")
            "reset" -> updateUser(device, args.getOrNull(0)) {
                it.copy(passwordResetCount = it.passwordResetCount + 1, passwordExpired = false)
            }?.let {
                Result(it.first, "password reset for ${it.second}")
            } ?: Result(device, "unknown command")
            "add" -> {
                val user = args.getOrNull(0)
                val group = args.getOrNull(1)
                if (user == null || group == null || args.size != 2) {
                    Result(device, "unknown command")
                } else {
                    updateUser(device, user) { u ->
                        if (group in u.groups) u else u.copy(groups = u.groups + group)
                    }?.let {
                        Result(it.first, "added ${it.second} to $group")
                    } ?: Result(device, "unknown command")
                }
            }
            "remove" -> {
                val user = args.getOrNull(0)
                val group = args.getOrNull(1)
                if (user == null || group == null || args.size != 2) {
                    Result(device, "unknown command")
                } else {
                    updateUser(device, user) { u ->
                        u.copy(groups = u.groups.filterNot { it == group })
                    }?.let {
                        Result(it.first, "removed ${it.second} from $group")
                    } ?: Result(device, "unknown command")
                }
            }
            "services" -> {
                val summary = device.services.entries.joinToString(" | ") { (name, up) ->
                    "$name:${if (up) "running" else "stopped"}"
                }
                Result(device, summary.ifEmpty { "no services" })
            }
            "start" -> {
                val svc = args.getOrNull(0)
                if (svc == null || args.size != 1 || svc !in device.services) {
                    Result(device, "unknown command")
                } else {
                    val nextServices = device.services.toMutableMap().apply { put(svc, true) }
                    val nextVpn = if (svc == "vpn_tunnel") true else device.vpnConnected
                    Result(
                        device.copy(services = nextServices, vpnConnected = nextVpn),
                        "started service $svc",
                    )
                }
            }
            "stop" -> {
                val svc = args.getOrNull(0)
                if (svc == null || args.size != 1 || svc !in device.services) {
                    Result(device, "unknown command")
                } else {
                    val nextServices = device.services.toMutableMap().apply { put(svc, false) }
                    val nextVpn = if (svc == "vpn_tunnel") false else device.vpnConnected
                    Result(
                        device.copy(services = nextServices, vpnConnected = nextVpn),
                        "stopped service $svc",
                    )
                }
            }
            "queue" -> {
                val jobs = if (device.printJobs.isEmpty()) "empty" else device.printJobs.joinToString(", ")
                Result(device, "queue: $jobs")
            }
            "clear" -> {
                if (args.isEmpty()) {
                    Result(device.copy(consoleHistory = emptyList()), "console cleared")
                } else if (args.size == 1 && args[0] in device.printJobs) {
                    val job = args[0]
                    Result(
                        device.copy(
                            printJobs = device.printJobs.filterNot { it == job },
                            clearedPrintJobs = (device.clearedPrintJobs + job).distinct(),
                        ),
                        "cleared print job $job",
                    )
                } else {
                    Result(device, "unknown command")
                }
            }
            "mailboxes" -> {
                val summary = device.users.joinToString(" | ") { u ->
                    val fwd = if (u.mailboxForwardOn) "on(${u.mailboxForwardTarget})" else "off"
                    "${u.username}:$fwd"
                }
                Result(device, summary.ifEmpty { "no mailboxes" })
            }
            "forward" -> {
                val user = args.getOrNull(0)
                val toggle = args.getOrNull(1)?.lowercase()
                if (user == null || (toggle != "on" && toggle != "off") || args.size != 2) {
                    Result(device, "unknown command")
                } else {
                    val turnOn = toggle == "on"
                    updateUser(device, user) { u ->
                        u.copy(
                            mailboxForwardOn = turnOn,
                            mailboxForwardTarget = if (turnOn && u.mailboxForwardTarget.isBlank()) {
                                "archive@oasis.internal"
                            } else if (!turnOn) {
                                ""
                            } else {
                                u.mailboxForwardTarget
                            },
                        )
                    }?.let {
                        Result(it.first, "mail forward for ${it.second} set $toggle")
                    } ?: Result(device, "unknown command")
                }
            }
            "shares" -> {
                val summary = device.shares.joinToString(" | ") { s ->
                    "${s.shareName}:${s.username}:${s.level}"
                }
                Result(device, summary.ifEmpty { "no shares" })
            }
            "grant" -> {
                val share = args.getOrNull(0)
                val user = args.getOrNull(1)
                val level = args.getOrNull(2)?.lowercase()
                val validUser = user != null && device.users.any { it.username == user }
                val shareExists = share != null && device.shares.any { it.shareName == share }
                if (share == null || user == null || level !in setOf("read", "write", "admin") ||
                    args.size != 3 || !validUser || !shareExists
                ) {
                    Result(device, "unknown command")
                } else {
                    val updatedShares = device.shares.filterNot { it.shareName == share && it.username == user } +
                        ShareGrant(shareName = share, username = user, level = level!!)
                    Result(device.copy(shares = updatedShares), "granted $level on $share to $user")
                }
            }
            else -> Result(device, "unknown command")
        }
    }

    data class ShiftCommandResult(
        val updatedDevice: SimDeviceState,
        val nextInspectedHostname: String,
        val outputLine: String,
        val extraUpdatedNodes: Map<String, SimDeviceState> = emptyMap(),
    )

    fun executeOnShift(shift: ShiftState, rawCommand: String): ShiftCommandResult {
        val currentHost = shift.inspectedHostname.ifBlank { shift.activeDevice?.hostname.orEmpty() }
        val activeNode = shift.hqNodes[currentHost] ?: shift.activeDevice ?: SimDeviceState()
        val tokens = rawCommand.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) {
            return ShiftCommandResult(activeNode, activeNode.hostname, "unknown command")
        }
        val cmd = tokens[0].lowercase()
        val args = tokens.drop(1)
        return when (cmd) {
            "nodes" -> {
                val nodesSummary = if (shift.hqNodes.isEmpty()) {
                    "${activeNode.hostname}[${activeNode.ipAddress},${activeNode.roomId}]"
                } else {
                    shift.hqNodes.values.joinToString(" | ") { n ->
                        val mark = if (n.hostname == activeNode.hostname) "*" else ""
                        "$mark${n.hostname}[${n.ipAddress},${n.roomId}]"
                    }
                }
                ShiftCommandResult(activeNode, activeNode.hostname, "hq nodes: $nodesSummary")
            }
            "connect" -> {
                val targetHost = args.getOrNull(0)
                val match = shift.hqNodes.entries.firstOrNull { (k, _) ->
                    targetHost != null && k.equals(targetHost, ignoreCase = true)
                }?.value
                if (targetHost == null || args.size != 1) {
                    ShiftCommandResult(activeNode, activeNode.hostname, "unknown command")
                } else if (match == null) {
                    ShiftCommandResult(activeNode, activeNode.hostname, "unknown host '$targetHost'")
                } else {
                    val stamped = match.copy(
                        consoleHistory = (match.consoleHistory + "> connect ${match.hostname}" + "connected to ${match.hostname} (${match.ipAddress})").takeLast(32),
                        adAuditLog = (match.adAuditLog + "انتقال طرفي إلى العقدة ${match.hostname}").takeLast(24),
                    )
                    ShiftCommandResult(stamped, stamped.hostname, "connected to ${stamped.hostname} (${stamped.ipAddress})")
                }
            }
            "traceroute" -> {
                val targetHost = args.getOrNull(0)
                if (targetHost.isNullOrBlank() || args.size != 1) {
                    ShiftCommandResult(activeNode, activeNode.hostname, "unknown command")
                } else {
                    val targetNode = shift.hqNodes.entries.firstOrNull { (k, _) -> k.equals(targetHost, ignoreCase = true) }?.value
                    val dest = targetNode?.let { "${it.hostname}(${it.ipAddress})" } ?: targetHost
                    val line = if (!activeNode.autoDnsEnabled && targetNode == null) {
                        "trace ${activeNode.hostname} -> 10.24.99.1 -> DNS lookup stalled for $targetHost"
                    } else {
                        "hop1 ${activeNode.ipAddress} -> hop2 10.24.99.1(sw-noc-spine) -> hop3 $dest [2ms]"
                    }
                    ShiftCommandResult(activeNode, activeNode.hostname, line)
                }
            }
            "events" -> {
                val feed = shift.incidentFeed.takeLast(4).joinToString(" | ") { e ->
                    "${e.hostname}:${if (e.resolved) "ok" else "alert"}(${e.timestampAr})"
                }.ifBlank { "no correlated incidents" }
                ShiftCommandResult(activeNode, activeNode.hostname, "hq events: $feed")
            }
            "deps" -> {
                val chain = if (shift.hqNodes.isEmpty()) {
                    "${activeNode.hostname}->${activeNode.upstreamHostname.ifBlank { "root" }}"
                } else {
                    shift.hqNodes.values.joinToString(" | ") { n ->
                        val up = n.upstreamHostname.ifBlank { "root" }
                        "${n.hostname}<-$up"
                    }
                }
                ShiftCommandResult(activeNode, activeNode.hostname, "hq deps: $chain")
            }
            "restore" -> {
                val targetHost = args.getOrNull(0)
                if (targetHost.isNullOrBlank() || args.size != 1) {
                    ShiftCommandResult(activeNode, activeNode.hostname, "unknown command")
                } else {
                    val targetNode = shift.hqNodes.entries.firstOrNull { (k, _) ->
                        k.equals(targetHost, ignoreCase = true)
                    }?.value
                    if (targetNode == null) {
                        // No such node: say so. Falling through to the local restore printed
                        // "restored upstream services on <typo>" while nothing upstream changed.
                        ShiftCommandResult(activeNode, activeNode.hostname, "unknown host '$targetHost'")
                    } else {
                        val nextServices = targetNode.services.toMutableMap().apply {
                            if ("dir_sync" in this) put("dir_sync", true)
                            if ("audit_log" in this) put("audit_log", true)
                            if ("token_issuer" in this) put("token_issuer", true)
                            if ("vpn_tunnel" in this) put("vpn_tunnel", true)
                        }
                        val restored = targetNode.copy(
                            services = nextServices,
                            autoDnsEnabled = true,
                            vpnConnected = true,
                            adAuditLog = (targetNode.adAuditLog + "تعافي عقدة المنبع ${targetNode.hostname}: استعادة المزامنة").takeLast(24),
                        )
                        val extra = if (restored.hostname != activeNode.hostname) {
                            mapOf(restored.hostname to restored)
                        } else {
                            emptyMap()
                        }
                        val returnedActive = if (restored.hostname == activeNode.hostname) restored else activeNode
                        ShiftCommandResult(
                            updatedDevice = returnedActive,
                            nextInspectedHostname = activeNode.hostname,
                            outputLine = "restored upstream node ${restored.hostname} (dir_sync=up, audit_log=up)",
                            extraUpdatedNodes = extra,
                        )
                    }
                }
            }
            else -> {
                val res = execute(activeNode, rawCommand)
                ShiftCommandResult(res.state, activeNode.hostname, res.outputLine)
            }
        }
    }

    private fun updateUser(
        device: SimDeviceState,
        username: String?,
        transform: (DeviceUser) -> DeviceUser,
    ): Pair<SimDeviceState, String>? {
        if (username.isNullOrBlank()) return null
        val exists = device.users.any { it.username == username }
        if (!exists) return null
        val updatedUsers = device.users.map { u -> if (u.username == username) transform(u) else u }
        return device.copy(users = updatedUsers) to username
    }
}
