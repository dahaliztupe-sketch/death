package com.deathvalleyos.game.sim

/**
 * Deterministic factory creating fictional starter SimDeviceState instances per DeviceKind
 * and enriching ticket context for Remote Desktop, Active Directory, Firewall/SIEM, and Live Employee Comms.
 * Zero real hostnames, IPs, domains, or people are used.
 */
object DeviceFactory {

    fun starterFor(kind: DeviceKind, hostname: String = defaultHostname(kind)): SimDeviceState {
        return when (kind) {
            DeviceKind.WORKSTATION -> SimDeviceState(
                hostname = hostname,
                kind = DeviceKind.WORKSTATION,
                roomId = "zone_helpdesk",
                ipAddress = "10.24.10.24",
                vpnConnected = false,
                autoDnsEnabled = false,
                rogueProxyHost = "relay-cache.internal:8080",
                highCpuProcess = "sync-agent-worker (82% CPU)",
                upstreamHostname = "AUTH-01",
                users = listOf(
                    DeviceUser("tariq", "طارق المنصور", enabled = true, locked = false, groups = listOf("staff", "ops"), departmentOu = "OU=Engineering", mfaEnabled = true),
                    DeviceUser("nada", "ندى فؤاد", enabled = true, locked = false, groups = listOf("staff", "support"), departmentOu = "OU=Helpdesk", mfaEnabled = true),
                    DeviceUser("kareem", "كريم الدسوقي", enabled = true, locked = false, groups = listOf("staff", "finance"), departmentOu = "OU=Finance", mfaEnabled = true),
                    DeviceUser("layla", "ليلى حسن", enabled = true, locked = false, groups = listOf("staff", "media"), departmentOu = "OU=Media", mfaEnabled = true),
                    DeviceUser("rami", "رامي عادل", enabled = false, locked = true, groups = listOf("interns"), departmentOu = "OU=Interns", mfaEnabled = false, passwordExpired = true),
                    DeviceUser("mona", "منى سالم", enabled = true, locked = true, groups = listOf("staff"), departmentOu = "OU=Support", mfaEnabled = true, passwordExpired = true),
                ),
                services = linkedMapOf(
                    "display_mgr" to true,
                    "sync_agent" to false,
                    "spooler" to true,
                    "vpn_tunnel" to false,
                    "legacy_telnet" to true,
                ),
                printJobs = listOf("job_101", "job_102"),
                shares = listOf(ShareGrant("public_docs", "nada", "read")),
                firewallRules = listOf(
                    FirewallRule("fw_telnet_23", "23/TELNET", "0.0.0.0/0", "ALLOW", true, "منفذ إدارة قديم مكشوف على المحطة"),
                    FirewallRule("fw_vpn_443", "443/HTTPS", "10.24.0.0/16", "ALLOW", true, "نفق الاتصال الآمن للمقر"),
                ),
                siemLogs = listOf(
                    SiemLogEntry(
                        id = "siem_desk_probe",
                        timestampAr = "08:36",
                        severity = Severity.STRAIN,
                        sourceIp = "198.51.100.77",
                        targetHostname = hostname,
                        roomId = "zone_helpdesk",
                        summaryAr = "محاولات اتصال متكررة من عنوان خارجي نحو منفذ الإدارة",
                        contained = false,
                    ),
                ),
            )

            DeviceKind.PRINTER -> SimDeviceState(
                hostname = hostname,
                kind = DeviceKind.PRINTER,
                roomId = "zone_reception",
                ipAddress = "10.24.12.40",
                vpnConnected = true,
                autoDnsEnabled = true,
                highCpuProcess = "spool-retry-loop (74% CPU)",
                upstreamHostname = "AUTH-01",
                users = listOf(
                    DeviceUser("nada", "ندى فؤاد", enabled = true, locked = false, groups = listOf("staff", "support"), departmentOu = "OU=Helpdesk", mfaEnabled = true),
                    DeviceUser("tariq", "طارق المنصور", enabled = true, locked = false, groups = listOf("staff", "ops"), departmentOu = "OU=Engineering", mfaEnabled = true),
                    DeviceUser("kareem", "كريم الدسوقي", enabled = true, locked = false, groups = listOf("staff", "finance"), departmentOu = "OU=Finance", mfaEnabled = true),
                    DeviceUser("layla", "ليلى حسن", enabled = true, locked = false, groups = listOf("staff", "media"), departmentOu = "OU=Media", mfaEnabled = true),
                    DeviceUser("mona", "منى سالم", enabled = true, locked = true, groups = listOf("staff"), departmentOu = "OU=Support", mfaEnabled = true),
                    DeviceUser("rami", "رامي عادل", enabled = false, locked = true, groups = listOf("interns"), departmentOu = "OU=Interns", mfaEnabled = false),
                ),
                services = linkedMapOf(
                    "spooler" to false,
                    "print_daemon" to false,
                    "scan_relay" to true,
                    "snmp_legacy" to true,
                ),
                printJobs = listOf("job_201", "job_202", "job_203", "job_204"),
                shares = listOf(ShareGrant("scan_drop", "nada", "read")),
                firewallRules = listOf(
                    FirewallRule("fw_snmp_161", "161/SNMP", "0.0.0.0/0", "ALLOW", true, "منفذ استعلام الطباعة التراثي مفتوح للخارج"),
                    FirewallRule("fw_ipp_631", "631/IPP", "10.24.0.0/16", "ALLOW", true, "منفذ الطباعة الداخلي للشركة"),
                ),
                siemLogs = listOf(
                    SiemLogEntry(
                        id = "siem_print_flood",
                        timestampAr = "08:38",
                        severity = Severity.STRAIN,
                        sourceIp = "203.0.113.44",
                        targetHostname = hostname,
                        roomId = "zone_reception",
                        summaryAr = "فيض طلبات طباعة غير مصرحة يضغط على طابور الاستقبال",
                        contained = false,
                    ),
                ),
            )

            DeviceKind.MAIL_SERVER -> SimDeviceState(
                hostname = hostname,
                kind = DeviceKind.MAIL_SERVER,
                roomId = "zone_engineering",
                ipAddress = "10.24.30.15",
                vpnConnected = true,
                autoDnsEnabled = false,
                upstreamHostname = "AUTH-01",
                suspiciousEmailSubject = "عاجل: تفعيل صلاحيات التحويل الفوري للحساب",
                suspiciousEmailSender = "security-notice@oasis-portal.invalid",
                users = listOf(
                    DeviceUser("kareem", "كريم الدسوقي", enabled = true, locked = false, groups = listOf("staff", "finance"), mailboxForwardOn = false, departmentOu = "OU=Finance", mfaEnabled = true),
                    DeviceUser("nada", "ندى فؤاد", enabled = true, locked = false, groups = listOf("staff", "support"), mailboxForwardOn = false, departmentOu = "OU=Helpdesk", mfaEnabled = true),
                    DeviceUser("layla", "ليلى حسن", enabled = true, locked = false, groups = listOf("staff", "media"), mailboxForwardOn = false, departmentOu = "OU=Media", mfaEnabled = true),
                    DeviceUser("tariq", "طارق المنصور", enabled = true, locked = false, groups = listOf("staff", "ops"), mailboxForwardOn = false, departmentOu = "OU=Engineering", mfaEnabled = true),
                    DeviceUser(
                        username = "zayd",
                        displayNameAr = "زيد عمر",
                        enabled = true,
                        locked = false,
                        groups = listOf("contractors"),
                        mailboxForwardOn = true,
                        mailboxForwardTarget = "archive@oasis.internal",
                        departmentOu = "OU=Contractors",
                        mfaEnabled = false,
                    ),
                    DeviceUser("rami", "رامي عادل", enabled = false, locked = true, groups = listOf("interns"), mailboxForwardOn = false, departmentOu = "OU=Interns", mfaEnabled = false),
                    DeviceUser("salma", "سلمى الشاذلي", enabled = false, locked = false, groups = listOf("guests"), mailboxForwardOn = false, departmentOu = "OU=Guests", mfaEnabled = false),
                ),
                services = linkedMapOf(
                    "mail_relay" to false,
                    "imap_gateway" to true,
                    "spam_filter" to false,
                    "legacy_pop" to true,
                ),
                shares = listOf(ShareGrant("mail_archive", "tariq", "read")),
                firewallRules = listOf(
                    FirewallRule("fw_pop_110", "110/POP3", "0.0.0.0/0", "ALLOW", true, "منفذ البريد التراثي غير المشفر"),
                    FirewallRule("fw_smtp_587", "587/SMTP", "10.24.0.0/16", "ALLOW", true, "منفذ الإرسال البريدي الآمن"),
                ),
                siemLogs = listOf(
                    SiemLogEntry(
                        id = "siem_mail_relay",
                        timestampAr = "08:40",
                        severity = Severity.CRITICAL,
                        sourceIp = "198.51.100.77",
                        targetHostname = hostname,
                        roomId = "zone_engineering",
                        summaryAr = "رصد محاولة ترحيل بريد خارجي مشبوه من عنوان غير موثوق",
                        contained = false,
                    ),
                ),
            )

            DeviceKind.FILE_SERVER -> SimDeviceState(
                hostname = hostname,
                kind = DeviceKind.FILE_SERVER,
                roomId = "zone_finance_hr",
                ipAddress = "10.24.20.18",
                vpnConnected = true,
                autoDnsEnabled = true,
                highCpuProcess = "smb-indexer-stall (68% CPU)",
                upstreamHostname = "AUTH-01",
                users = listOf(
                    DeviceUser("kareem", "كريم الدسوقي", enabled = true, locked = false, groups = listOf("staff", "finance"), departmentOu = "OU=Finance", mfaEnabled = true),
                    DeviceUser("nada", "ندى فؤاد", enabled = true, locked = false, groups = listOf("staff", "support"), departmentOu = "OU=Helpdesk", mfaEnabled = true),
                    DeviceUser("layla", "ليلى حسن", enabled = true, locked = false, groups = listOf("staff", "media"), departmentOu = "OU=Media", mfaEnabled = true),
                    DeviceUser("tariq", "طارق المنصور", enabled = true, locked = false, groups = listOf("staff", "ops"), departmentOu = "OU=Engineering", mfaEnabled = true),
                    DeviceUser("mona", "منى سالم", enabled = true, locked = true, groups = listOf("staff"), departmentOu = "OU=Support", mfaEnabled = true),
                    DeviceUser("rami", "رامي عادل", enabled = false, locked = true, groups = listOf("interns"), departmentOu = "OU=Interns", mfaEnabled = false),
                    DeviceUser("salma", "سلمى الشاذلي", enabled = false, locked = false, groups = listOf("guests"), departmentOu = "OU=Guests", mfaEnabled = false),
                ),
                services = linkedMapOf(
                    "smb_share" to false,
                    "backup_daemon" to false,
                    "index_worker" to true,
                    "ftp_legacy" to true,
                ),
                shares = listOf(
                    ShareGrant("team_shared", "nada", "read"),
                    ShareGrant("finance_vault", "kareem", "read"),
                    ShareGrant("media_drop", "layla", "read"),
                    ShareGrant("ops_logs", "tariq", "read"),
                    ShareGrant("public_notices", "mona", "read"),
                ),
                firewallRules = listOf(
                    FirewallRule("fw_ftp_21", "21/FTP", "0.0.0.0/0", "ALLOW", true, "منفذ نقل الملفات القديم مكشوف"),
                    FirewallRule("fw_smb_445", "445/SMB", "10.24.0.0/16", "ALLOW", true, "مشاركة الملفات الداخلية للمالية"),
                ),
                siemLogs = listOf(
                    SiemLogEntry(
                        id = "siem_file_scan",
                        timestampAr = "08:39",
                        severity = Severity.STRAIN,
                        sourceIp = "203.0.113.44",
                        targetHostname = hostname,
                        roomId = "zone_finance_hr",
                        summaryAr = "مسح منافذ متكرر يستهدف خزنة الملفات المالية",
                        contained = false,
                    ),
                ),
            )

            DeviceKind.IDENTITY_NODE -> SimDeviceState(
                hostname = hostname,
                kind = DeviceKind.IDENTITY_NODE,
                roomId = "zone_noc_servers",
                ipAddress = "10.24.99.10",
                vpnConnected = true,
                autoDnsEnabled = true,
                upstreamHostname = "",
                suspiciousEmailSubject = "طلب صلاحية مشرف عام خارج المسار الرسمي",
                suspiciousEmailSender = "ext-verify@oasis-portal.invalid",
                users = listOf(
                    DeviceUser("tariq", "طارق المنصور", enabled = true, locked = false, groups = listOf("staff", "ops"), departmentOu = "OU=Engineering", mfaEnabled = true),
                    DeviceUser("kareem", "كريم الدسوقي", enabled = true, locked = false, groups = listOf("staff", "finance"), departmentOu = "OU=Finance", mfaEnabled = true),
                    DeviceUser("nada", "ندى فؤاد", enabled = true, locked = false, groups = listOf("staff", "support"), departmentOu = "OU=Helpdesk", mfaEnabled = true),
                    DeviceUser("layla", "ليلى حسن", enabled = true, locked = false, groups = listOf("staff", "media"), departmentOu = "OU=Media", mfaEnabled = true),
                    DeviceUser("mona", "منى سالم", enabled = true, locked = true, groups = listOf("staff"), departmentOu = "OU=Support", mfaEnabled = true),
                    DeviceUser("rami", "رامي عادل", enabled = false, locked = true, groups = listOf("interns"), departmentOu = "OU=Interns", mfaEnabled = false, passwordExpired = true),
                    DeviceUser("zayd", "زيد عمر", enabled = true, locked = false, groups = listOf("contractors"), departmentOu = "OU=Contractors", mfaEnabled = false),
                    DeviceUser("salma", "سلمى الشاذلي", enabled = false, locked = false, groups = listOf("guests"), departmentOu = "OU=Guests", mfaEnabled = false),
                ),
                services = linkedMapOf(
                    "dir_sync" to false,
                    "token_issuer" to true,
                    "audit_log" to false,
                    "legacy_ldap" to true,
                ),
                shares = listOf(ShareGrant("policy_templates", "tariq", "read")),
                firewallRules = listOf(
                    FirewallRule("fw_ldap_389", "389/LDAP", "0.0.0.0/0", "ALLOW", true, "منفذ دليل الهوية التراثي غير المشفر"),
                    FirewallRule("fw_ldaps_636", "636/LDAPS", "10.24.0.0/16", "ALLOW", true, "قناة توثيق الهوية المشفرة"),
                ),
                siemLogs = listOf(
                    SiemLogEntry(
                        id = "siem_ext_brute",
                        timestampAr = "08:41",
                        severity = Severity.CRITICAL,
                        sourceIp = "198.51.100.77",
                        targetHostname = hostname,
                        roomId = "zone_noc_servers",
                        summaryAr = "محاولات تخمين كلمة مرور متكررة على عقدة الهوية المركزية",
                        contained = false,
                    ),
                ),
            )
        }
    }

    fun starterForTicket(ticket: SupportTicket): SimDeviceState {
        val base = starterFor(ticket.deviceKind, ticket.deviceHostname)
        val greeting = EmployeeChatMessage(
            id = "msg_init_${ticket.id}",
            senderAr = ticket.requesterNameAr,
            isFromEmployee = true,
            bodyAr = if (ticket.isUnsafeRequest) {
                "مرحباً، لدي طلب مستعجل على ${ticket.deviceHostname} وأرجو تمريره سريعاً دون تأخير."
            } else {
                "مرحباً، ${ticket.titleAr}. أحتاج مساعدة الدعم لإعادة العمل على ${ticket.deviceHostname}."
            },
            timestampAr = "08:42",
        )
        val withMail = if (ticket.isUnsafeRequest && base.suspiciousEmailSubject.isBlank()) {
            base.copy(
                suspiciousEmailSubject = "رسالة استثناء عاجلة — ${ticket.titleAr}",
                suspiciousEmailSender = "urgent-bypass@oasis-portal.invalid",
            )
        } else {
            base
        }
        return withMail.copy(
            upstreamHostname = ticket.upstreamHostname.ifBlank { withMail.upstreamHostname },
            chatMessages = listOf(greeting),
            adAuditLog = listOf("فتح جلسة التدقيق للتذكرة ${ticket.id} على ${ticket.deviceHostname}"),
        )
    }

    fun defaultHostname(kind: DeviceKind): String = when (kind) {
        DeviceKind.WORKSTATION -> "DESK-04"
        DeviceKind.PRINTER -> "PRINT-01"
        DeviceKind.MAIL_SERVER -> "MAIL-02"
        DeviceKind.FILE_SERVER -> "FILE-03"
        DeviceKind.IDENTITY_NODE -> "AUTH-01"
    }

    fun buildHqNodesForTicket(ticket: SupportTicket, techDebt: Int = 20): Map<String, SimDeviceState> {
        val primary = starterForTicket(ticket)
        val map = linkedMapOf<String, SimDeviceState>()
        DeviceKind.entries.forEach { kind ->
            if (kind == ticket.deviceKind) {
                map[primary.hostname] = primary
            } else {
                val host = defaultHostname(kind)
                var node = starterFor(kind, host)
                if (kind == DeviceKind.IDENTITY_NODE && (techDebt >= 45 || !primary.autoDnsEnabled || ticket.upstreamHostname.isNotBlank())) {
                    node = node.copy(
                        adAuditLog = node.adAuditLog + "رصد تأخر مزامنة الهوية المرتبطة بالعقدة ${primary.hostname}",
                    )
                }
                if (kind == DeviceKind.MAIL_SERVER && ticket.isUnsafeRequest) {
                    node = node.copy(
                        suspiciousEmailQuarantined = false,
                        adAuditLog = node.adAuditLog + "تنبيه تصفية البريد: رصد محاولة تمرير طلب خارجي عبر ${primary.hostname}",
                    )
                }
                map[host] = node
            }
        }
        return map
    }

    fun buildInitialIncidentsForTicket(
        ticket: SupportTicket,
        techDebt: Int,
        clockStamp: String = "08:42",
    ): List<HqIncidentEntry> {
        val primaryRoom = when (ticket.deviceKind) {
            DeviceKind.WORKSTATION -> "zone_helpdesk"
            DeviceKind.PRINTER -> "zone_reception"
            DeviceKind.FILE_SERVER -> "zone_finance_hr"
            DeviceKind.MAIL_SERVER -> "zone_engineering"
            DeviceKind.IDENTITY_NODE -> "zone_noc_servers"
        }
        val list = mutableListOf(
            HqIncidentEntry(
                id = "inc_primary_${ticket.id}",
                roomId = primaryRoom,
                hostname = ticket.deviceHostname,
                severity = if (ticket.priority == TicketPriority.CRITICAL || ticket.isUnsafeRequest) Severity.CRITICAL else Severity.STRAIN,
                timestampAr = clockStamp,
                messageAr = "${ticket.titleAr} على العقدة ${ticket.deviceHostname}",
                resolved = false,
            ),
        )
        if (ticket.deviceKind != DeviceKind.IDENTITY_NODE && (techDebt >= 42 || ticket.isUnsafeRequest || ticket.upstreamHostname.isNotBlank())) {
            val rootHost = ticket.upstreamHostname.ifBlank { "AUTH-01" }
            list += HqIncidentEntry(
                id = "inc_auth_corr_${ticket.id}",
                roomId = "zone_noc_servers",
                hostname = rootHost,
                severity = if (ticket.isUnsafeRequest || ticket.upstreamHostname.isNotBlank()) Severity.CRITICAL else Severity.STRAIN,
                timestampAr = clockStamp,
                messageAr = if (ticket.isUnsafeRequest) {
                    "تنبيه أمني مترابط: مراجعة صلاحيات التحقق على عقدة الهوية المركزية"
                } else {
                    "عطل مترابط في غرفة الخوادم ($rootHost): يؤثر على استقرار ${ticket.deviceHostname}"
                },
                resolved = false,
            )
        }
        if (ticket.deviceKind == DeviceKind.WORKSTATION && techDebt >= 50) {
            list += HqIncidentEntry(
                id = "inc_mail_corr_${ticket.id}",
                roomId = "zone_engineering",
                hostname = "MAIL-02",
                severity = Severity.STRAIN,
                timestampAr = clockStamp,
                messageAr = "ضغط طابور المراسلات المتأثر بالدين التقني",
                resolved = false,
            )
        }
        return list
    }
}
