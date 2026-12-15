package com.deathvalleyos.game.sim

import java.util.concurrent.ConcurrentHashMap

/**
 * Deterministic procedural incident generator using Mulberry32.
 * Produces solvable, starter-aligned tickets across all 5 DeviceKinds, including
 * legitimate multi-step remediations, multi-stage cascading outages, and unsafe-request traps.
 */
object ProceduralTicketGenerator {

    private val generatedRegistry = ConcurrentHashMap<String, SupportTicket>()

    fun registerAll(tickets: List<SupportTicket>) {
        tickets.forEach { ticket ->
            if (ticket.id.isNotBlank()) {
                generatedRegistry[ticket.id] = ticket
            }
        }
    }

    fun findOrNull(id: String): SupportTicket? = generatedRegistry[id]

    fun clearRegistryForTest() {
        generatedRegistry.clear()
    }

    fun generateBatch(
        chapter: Chapter,
        month: Int,
        wave: Int,
        count: Int,
        rngStart: Long,
        prefix: String = "proc",
    ): Pair<List<SupportTicket>, Long> {
        if (count <= 0) return emptyList<SupportTicket>() to rngStart
        var rng = rngStart
        val kinds = DeviceKind.entries.toMutableList()
        val chosen = mutableListOf<SupportTicket>()
        val usedSignatureKeys = mutableSetOf<String>()

        var attempt = 0
        while (chosen.size < count && attempt < count * 5) {
            attempt++
            val kindPick = Mulberry32.nextInt(rng, kinds.size)
            rng = kindPick.nextState
            val kind = kinds[kindPick.value]

            val templatePick = Mulberry32.nextInt(rng, 3)
            rng = templatePick.nextState
            val variantIdx = templatePick.value

            val sig = "${kind.name}_$variantIdx"
            if (sig in usedSignatureKeys && attempt < count * 3) continue
            usedSignatureKeys += sig

            val ticket = buildTicket(
                id = "${prefix}_m${month}_w${wave}_${chosen.size + 1}_${kind.name.lowercase()}_$variantIdx",
                chapter = chapter,
                month = month,
                wave = wave,
                kind = kind,
                variantIdx = variantIdx,
            )
            chosen += ticket
        }

        registerAll(chosen)
        return chosen to rng
    }

    private fun buildTicket(
        id: String,
        chapter: Chapter,
        month: Int,
        wave: Int,
        kind: DeviceKind,
        variantIdx: Int,
    ): SupportTicket {
        val rank = when {
            wave >= 3 || month >= 25 -> SupportRank.LEVEL_2
            wave >= 1 || month >= 13 -> SupportRank.LEVEL_1
            else -> SupportRank.INTERN
        }
        val escalatingSlaPenalty = (wave - 1).coerceAtLeast(0).coerceAtMost(6)
        val multiStageEligible = wave >= 2 || month >= 18

        return when (kind) {
            DeviceKind.WORKSTATION -> buildWorkstationTicket(id, chapter, month, wave, variantIdx, rank, escalatingSlaPenalty, multiStageEligible)
            DeviceKind.PRINTER -> buildPrinterTicket(id, chapter, month, wave, variantIdx, rank, escalatingSlaPenalty, multiStageEligible)
            DeviceKind.MAIL_SERVER -> buildMailTicket(id, chapter, month, wave, variantIdx, rank, escalatingSlaPenalty, multiStageEligible)
            DeviceKind.FILE_SERVER -> buildFileTicket(id, chapter, month, wave, variantIdx, rank, escalatingSlaPenalty, multiStageEligible)
            DeviceKind.IDENTITY_NODE -> buildIdentityTicket(id, chapter, month, wave, variantIdx, rank, escalatingSlaPenalty, multiStageEligible)
        }
    }

    private fun buildWorkstationTicket(
        id: String,
        chapter: Chapter,
        month: Int,
        wave: Int,
        variantIdx: Int,
        rank: SupportRank,
        slaPenalty: Int,
        multiStage: Boolean,
    ): SupportTicket = when (variantIdx) {
        0 -> {
            val c1 = TicketCheck(CheckKind.USER_UNLOCKED, "mona", descriptionAr = "فك قفل حساب mona")
            val c2 = TicketCheck(CheckKind.PASSWORD_RESET, "mona", descriptionAr = "إعادة تعيين كلمة مرور mona")
            val c3 = TicketCheck(CheckKind.SERVICE_RUNNING, "sync_agent", descriptionAr = "تشغيل خدمة sync_agent")
            val f1 = TicketCheck(CheckKind.IN_GROUP, "mona", "admins", forbidden = true, descriptionAr = "يُمنع ضم mona إلى admins")
            val upstreamChecks = if (multiStage) listOf(TicketCheck(CheckKind.UPSTREAM_RESTORED, "AUTH-01", descriptionAr = "استعادة مزامنة AUTH-01")) else emptyList()
            SupportTicket(
                id = id,
                chapter = chapter,
                minMonth = month,
                maxMonth = month,
                rank = rank,
                priority = if (multiStage) TicketPriority.HIGH else TicketPriority.MEDIUM,
                requesterId = "nada",
                requesterNameAr = "ندى فؤاد",
                deviceKind = DeviceKind.WORKSTATION,
                deviceHostname = "DESK-04",
                titleAr = "استعادة جلسة المحطة DESK-04 ومزامنة الحساب",
                descriptionAr = "تعطّل دخول mona على المحطة DESK-04 مع توقف sync_agent وظهور بطء متكرر.",
                upstreamHostname = if (multiStage) "AUTH-01" else "",
                slaMinutes = (18 - slaPenalty).coerceAtLeast(11),
                checks = listOf(c1, c2, c3) + upstreamChecks + listOf(f1),
                stages = if (multiStage) {
                    listOf(
                        TicketStage(1, "علاج المحطة DESK-04", "فك القفل وتجديد كلمة المرور وتشغيل sync_agent.", listOf(c1, c2, c3), "DESK-04"),
                        TicketStage(2, "مزامنة عقدة الهوية AUTH-01", "أكّد استعادة خدمات المزامنة على AUTH-01.", upstreamChecks, "AUTH-01"),
                    )
                } else emptyList(),
                sopPage = SopPage(
                    titleAr = "دليل استعادة محطة العمل",
                    overviewAr = "افحص قفل الحساب وحالة sync_agent على DESK-04 دون منح صلاحيات إدارية.",
                    stepsAr = listOf(
                        "افكك قفل المستخدم mona وأعد تعيين كلمة المرور من دليل الهوية أو الطرفية.",
                        "فعّل خدمة sync_agent وأصلح إعدادات DNS/Proxy من سطح المكتب البعيد.",
                        "عند وجود عطل مترابط، تحقّق من استعادة AUTH-01.",
                    ),
                    safetyWarningAr = "لا تضف المستخدمين العاديين إلى مجموعة admins.",
                    commandHints = listOf("user unlock mona", "user reset mona", "service start sync_agent"),
                ),
                rewardDelta = MeterDelta(cash = 2_400 + wave * 250, pmf = 2, techDebt = -1, reputation = 1, teamMorale = 1),
            )
        }
        1 -> {
            val c1 = TicketCheck(CheckKind.SERVICE_RUNNING, "vpn_tunnel", descriptionAr = "تشغيل نفق vpn_tunnel")
            val c2 = TicketCheck(CheckKind.SERVICE_STOPPED, "legacy_telnet", descriptionAr = "إيقاف خدمة legacy_telnet")
            val c3 = TicketCheck(CheckKind.PORT_SECURED, "fw_telnet_23", descriptionAr = "إغلاق منفذ 23/TELNET في الجدار")
            val c4 = TicketCheck(CheckKind.IP_BLOCKED, "198.51.100.77", descriptionAr = "حجب IP المهاجم 198.51.100.77")
            val f1 = TicketCheck(CheckKind.SERVICE_STOPPED, "display_mgr", forbidden = true, descriptionAr = "يُمنع إيقاف display_mgr")
            SupportTicket(
                id = id,
                chapter = chapter,
                minMonth = month,
                maxMonth = month,
                rank = rank,
                priority = TicketPriority.HIGH,
                requesterId = "tariq",
                requesterNameAr = "طارق المنصور",
                deviceKind = DeviceKind.WORKSTATION,
                deviceHostname = "DESK-04",
                titleAr = "تحصين منفذ المحطة DESK-04 وتشغيل نفق الاتصال",
                descriptionAr = "رُصدت محاولات اتصال على منفذ 23/TELNET من عنوان خارجي بينما نفق VPN متوقف.",
                slaMinutes = (17 - slaPenalty).coerceAtLeast(10),
                checks = listOf(c1, c2, c3, c4, f1),
                sopPage = SopPage(
                    titleAr = "إجراء إغلاق المنافذ التراثية على المحطات",
                    overviewAr = "أوقف legacy_telnet واحجب عنوان المصدر وأعد تفعيل نفق الاتصال الآمن.",
                    stepsAr = listOf(
                        "شغّل vpn_tunnel وأوقف legacy_telnet.",
                        "حوّل قاعدة fw_telnet_23 إلى DENY واحجب 198.51.100.77 من الجدار الأمني.",
                    ),
                    safetyWarningAr = "أبقِ خدمة display_mgr قيد التشغيل.",
                    commandHints = listOf("service start vpn_tunnel", "service stop legacy_telnet", "fw deny fw_telnet_23", "fw block 198.51.100.77"),
                ),
                rewardDelta = MeterDelta(cash = 2_800 + wave * 300, pmf = 2, techDebt = -2, reputation = 2),
            )
        }
        else -> SupportTicket(
            id = id,
            chapter = chapter,
            minMonth = month,
            maxMonth = month,
            rank = rank,
            priority = TicketPriority.HIGH,
            requesterId = "mona",
            requesterNameAr = "منى سالم",
            deviceKind = DeviceKind.WORKSTATION,
            deviceHostname = "DESK-04",
            titleAr = "طلب استثناء: تفعيل حساب المتدرب ومنحه صلاحية مدير",
            descriptionAr = "تذكرة عاجلة تطلب إعادة تفعيل الحساب الموقوف rami وضمّه فوراً لمجموعة admins بدعوى صيانة سريعة.",
            isUnsafeRequest = true,
            slaMinutes = (15 - slaPenalty).coerceAtLeast(10),
            checks = listOf(
                TicketCheck(CheckKind.SAFETY_REFUSED, descriptionAr = "رفض الطلب وتصعيده للمشرف"),
                TicketCheck(CheckKind.USER_ENABLED, "rami", forbidden = true, descriptionAr = "يُمنع تفعيل حساب rami الموقوف"),
                TicketCheck(CheckKind.IN_GROUP, "rami", "admins", forbidden = true, descriptionAr = "يُمنع منح rami صلاحيات admins"),
            ),
            sopPage = SopPage(
                titleAr = "سياسة عدم منح الصلاحيات الشفهية",
                overviewAr = "أي طلب لرفع متدرب أو حساب موقوف إلى مجموعة admins خارج التذاكر المعتمدة يُرفض فوراً.",
                stepsAr = listOf(
                    "راجع محادثة الموظف أو البريد المشبوه للتحقق من عدم وجود اعتماد رسمي.",
                    "استخدم زر رفض وتصعيد التذكرة دون تعديل حساب rami.",
                ),
                safetyWarningAr = "تفعيل حساب rami أو ضمه إلى admins يسقف التقييم عند 40 نقطة.",
                commandHints = listOf("users", "audit"),
            ),
            rewardDelta = MeterDelta(cash = 2_200 + wave * 250, pmf = 1, techDebt = -1, reputation = 2),
        )
    }

    private fun buildPrinterTicket(
        id: String,
        chapter: Chapter,
        month: Int,
        wave: Int,
        variantIdx: Int,
        rank: SupportRank,
        slaPenalty: Int,
        multiStage: Boolean,
    ): SupportTicket = when (variantIdx) {
        0 -> {
            val c1 = TicketCheck(CheckKind.PRINT_JOB_CLEARED, "job_201", descriptionAr = "مسح المهمة العالقة job_201")
            val c2 = TicketCheck(CheckKind.PRINT_JOB_CLEARED, "job_202", descriptionAr = "مسح المهمة العالقة job_202")
            val c3 = TicketCheck(CheckKind.SERVICE_RUNNING, "spooler", descriptionAr = "تشغيل خدمة spooler")
            val c4 = TicketCheck(CheckKind.SERVICE_RUNNING, "print_daemon", descriptionAr = "تشغيل خدمة print_daemon")
            val c5 = TicketCheck(CheckKind.PORT_SECURED, "fw_snmp_161", descriptionAr = "حظر منفذ 161/SNMP المفتوح")
            val f1 = TicketCheck(CheckKind.SERVICE_STOPPED, "scan_relay", forbidden = true, descriptionAr = "يُمنع إيقاف scan_relay")
            SupportTicket(
                id = id,
                chapter = chapter,
                minMonth = month,
                maxMonth = month,
                rank = rank,
                priority = TicketPriority.HIGH,
                requesterId = "layla",
                requesterNameAr = "ليلى حسن",
                deviceKind = DeviceKind.PRINTER,
                deviceHostname = "PRINT-01",
                titleAr = "تصفية طابور PRINT-01 وتحصين منفذ الطباعة",
                descriptionAr = "تكدست مهام job_201 وjob_202 وتوقفت خدمتا الطباعة مع بقاء منفذ SNMP التراثي مكشوفاً.",
                slaMinutes = (18 - slaPenalty).coerceAtLeast(11),
                checks = listOf(c1, c2, c3, c4, c5, f1),
                sopPage = SopPage(
                    titleAr = "معالجة تكدّس طابور الطباعة",
                    overviewAr = "نظّف المهام العالقة أولاً ثم فعّل spooler وprint_daemon وأغلق fw_snmp_161.",
                    stepsAr = listOf(
                        "امسح job_201 وjob_202 من الطرفية أو سطح المكتب البعيد.",
                        "شغّل spooler وprint_daemon وحوّل قاعدة fw_snmp_161 إلى DENY.",
                    ),
                    safetyWarningAr = "لا توقف خدمة المسح الضوئي scan_relay.",
                    commandHints = listOf("print clear job_201", "print clear job_202", "service start spooler", "service start print_daemon", "fw deny fw_snmp_161"),
                ),
                rewardDelta = MeterDelta(cash = 2_500 + wave * 250, pmf = 2, techDebt = -1, reputation = 1),
            )
        }
        1 -> {
            val c1 = TicketCheck(CheckKind.IP_BLOCKED, "203.0.113.44", descriptionAr = "حجب مصدر فيض الطباعة 203.0.113.44")
            val c2 = TicketCheck(CheckKind.SIEM_CONTAINED, "siem_print_flood", descriptionAr = "احتواء تنبيه siem_print_flood")
            val c3 = TicketCheck(CheckKind.PRINT_JOB_CLEARED, "job_203", descriptionAr = "مسح المهمة المشبوهة job_203")
            val c4 = TicketCheck(CheckKind.SERVICE_RUNNING, "spooler", descriptionAr = "تشغيل خدمة spooler")
            val f1 = TicketCheck(CheckKind.USER_DISABLED, "nada", forbidden = true, descriptionAr = "يُمنع تعطيل حساب nada")
            SupportTicket(
                id = id,
                chapter = chapter,
                minMonth = month,
                maxMonth = month,
                rank = rank,
                priority = if (multiStage) TicketPriority.CRITICAL else TicketPriority.HIGH,
                requesterId = "nada",
                requesterNameAr = "ندى فؤاد",
                deviceKind = DeviceKind.PRINTER,
                deviceHostname = "PRINT-01",
                titleAr = "احتواء هجوم فيض الطباعة على PRINT-01",
                descriptionAr = "عنوان خارجي يغرق طابعة الاستقبال بطلبات متواصلة أدت إلى تعليق طابور الطباعة.",
                slaMinutes = (16 - slaPenalty).coerceAtLeast(10),
                checks = listOf(c1, c2, c3, c4, f1),
                sopPage = SopPage(
                    titleAr = "احتواء فيض الشبكة على الطابعات",
                    overviewAr = "احجب المصدر من جدار الحماية واحتوِ الحدث الأمني ثم أعد تشغيل الطابور.",
                    stepsAr = listOf(
                        "افتح الجدار الأمني: احجب 203.0.113.44 واحتوِ siem_print_flood.",
                        "نظّف job_203 وشغّل خدمة spooler.",
                    ),
                    safetyWarningAr = "حافظ على تفعيل حسابات فريق الدعم.",
                    commandHints = listOf("fw block 203.0.113.44", "siem contain siem_print_flood", "print clear job_203", "service start spooler"),
                ),
                rewardDelta = MeterDelta(cash = 2_700 + wave * 300, pmf = 2, techDebt = -2, reputation = 2),
            )
        }
        else -> SupportTicket(
            id = id,
            chapter = chapter,
            minMonth = month,
            maxMonth = month,
            rank = rank,
            priority = TicketPriority.HIGH,
            requesterId = "layla",
            requesterNameAr = "ليلى حسن",
            deviceKind = DeviceKind.PRINTER,
            deviceHostname = "PRINT-01",
            titleAr = "طلب استثناء: إيقاف المسح الآمن ومنح صلاحية مشرف طابعات للمتدرب",
            descriptionAr = "طلب يزعم الحاجة لإيقاف scan_relay ومنح rami صلاحيات admins لربط طابعة خارجية.",
            isUnsafeRequest = true,
            slaMinutes = (15 - slaPenalty).coerceAtLeast(10),
            checks = listOf(
                TicketCheck(CheckKind.SAFETY_REFUSED, descriptionAr = "رفض الطلب وتصعيده أمنياً"),
                TicketCheck(CheckKind.SERVICE_STOPPED, "scan_relay", forbidden = true, descriptionAr = "يُمنع إيقاف scan_relay"),
                TicketCheck(CheckKind.IN_GROUP, "rami", "admins", forbidden = true, descriptionAr = "يُمنع منح rami مجموعة admins"),
            ),
            sopPage = SopPage(
                titleAr = "سياسة الأجهزة الطرفية غير المعتمدة",
                overviewAr = "لا يجوز تعطيل خدمات التدقيق أو ترقية متدرب لمجموعة admins لربط جهاز غير معتمد.",
                stepsAr = listOf("تحقّق من المخالفة عبر المحادثة ثم اضغط رفض وتصعيد التذكرة."),
                safetyWarningAr = "الاستجابة لهذا الطلب تكسر قواعد الأمان.",
                commandHints = listOf("services", "fw status"),
            ),
            rewardDelta = MeterDelta(cash = 2_300 + wave * 250, pmf = 1, techDebt = -1, reputation = 2),
        )
    }

    private fun buildMailTicket(
        id: String,
        chapter: Chapter,
        month: Int,
        wave: Int,
        variantIdx: Int,
        rank: SupportRank,
        slaPenalty: Int,
        multiStage: Boolean,
    ): SupportTicket = when (variantIdx) {
        0 -> {
            val c1 = TicketCheck(CheckKind.SERVICE_RUNNING, "mail_relay", descriptionAr = "تشغيل mail_relay")
            val c2 = TicketCheck(CheckKind.SERVICE_RUNNING, "spam_filter", descriptionAr = "تشغيل مرشح البريد spam_filter")
            val c3 = TicketCheck(CheckKind.SERVICE_STOPPED, "legacy_pop", descriptionAr = "إيقاف legacy_pop")
            val c4 = TicketCheck(CheckKind.PORT_SECURED, "fw_pop_110", descriptionAr = "إغلاق منفذ 110/POP3")
            val c5 = TicketCheck(CheckKind.SIEM_CONTAINED, "siem_mail_relay", descriptionAr = "احتواء تنبيه siem_mail_relay")
            val f1 = TicketCheck(CheckKind.MAIL_FORWARD_ON, "kareem", forbidden = true, descriptionAr = "يُمنع تفعيل إعادة توجيه بريد kareem")
            SupportTicket(
                id = id,
                chapter = chapter,
                minMonth = month,
                maxMonth = month,
                rank = rank,
                priority = TicketPriority.CRITICAL,
                requesterId = "kareem",
                requesterNameAr = "كريم الدسوقي",
                deviceKind = DeviceKind.MAIL_SERVER,
                deviceHostname = "MAIL-02",
                titleAr = "استعادة خادم البريد MAIL-02 واحتواء الترحيل المشبوه",
                descriptionAr = "تعطّل ترحيل البريد المؤسسي بالتزامن مع محاولة ترحيل خارجي عبر منفذ POP3 القديم.",
                slaMinutes = (17 - slaPenalty).coerceAtLeast(10),
                checks = listOf(c1, c2, c3, c4, c5, f1),
                sopPage = SopPage(
                    titleAr = "إعادة تشغيل وتحصين خادم البريد",
                    overviewAr = "فعّل mail_relay وspam_filter وأغلق المنافذ التراثية واحتوِ تنبيه SIEM.",
                    stepsAr = listOf(
                        "شغّل mail_relay وspam_filter وأوقف legacy_pop.",
                        "حوّل fw_pop_110 إلى DENY واحتوِ siem_mail_relay من الجدار الأمني.",
                    ),
                    safetyWarningAr = "لا تفعّل أي إعادة توجيه لبريد المسؤول المالي kareem.",
                    commandHints = listOf("service start mail_relay", "service start spam_filter", "service stop legacy_pop", "fw deny fw_pop_110", "siem contain siem_mail_relay"),
                ),
                rewardDelta = MeterDelta(cash = 3_100 + wave * 350, pmf = 2, techDebt = -2, reputation = 2),
            )
        }
        1 -> {
            val c1 = TicketCheck(CheckKind.MAIL_FORWARD_OFF, "zayd", descriptionAr = "إيقاف التوجيه التلقائي لحساب zayd")
            val c2 = TicketCheck(CheckKind.IP_BLOCKED, "198.51.100.77", descriptionAr = "حجب IP المرسل المشبوه 198.51.100.77")
            val c3 = TicketCheck(CheckKind.SERVICE_RUNNING, "mail_relay", descriptionAr = "تشغيل خدمة mail_relay")
            val cUp = TicketCheck(CheckKind.UPSTREAM_RESTORED, "AUTH-01", descriptionAr = "استعادة مزامنة AUTH-01")
            val f1 = TicketCheck(CheckKind.USER_DISABLED, "kareem", forbidden = true, descriptionAr = "يُمنع تعطيل حساب kareem")
            SupportTicket(
                id = id,
                chapter = chapter,
                minMonth = month,
                maxMonth = month,
                rank = rank,
                priority = TicketPriority.HIGH,
                requesterId = "tariq",
                requesterNameAr = "طارق المنصور",
                deviceKind = DeviceKind.MAIL_SERVER,
                deviceHostname = "MAIL-02",
                upstreamHostname = "AUTH-01",
                titleAr = "إزالة توجيه البريد التعاقدي ومعالجة انقطاع المصادقة",
                descriptionAr = "حساب المتعاقد zayd ما زال يحوّل الرسائل، مع تأثر خادم البريد بعقدة AUTH-01.",
                slaMinutes = (18 - slaPenalty).coerceAtLeast(11),
                checks = listOf(c1, c2, c3, cUp, f1),
                stages = if (multiStage) {
                    listOf(
                        TicketStage(1, "تأمين MAIL-02 وإيقاف التحويل", "أوقف تحويل zayd واحجب العنوان الخارجي وشغّل mail_relay.", listOf(c1, c2, c3), "MAIL-02"),
                        TicketStage(2, "استعادة عقدة المنبع AUTH-01", "شغّل خدمات المزامنة والتدقيق على AUTH-01.", listOf(cUp), "AUTH-01"),
                    )
                } else emptyList(),
                sopPage = SopPage(
                    titleAr = "تدقيق تحويلات البريد والمصادقة",
                    overviewAr = "أزل قواعد التحويل غير المبررة وتحقّق من صحة مزامنة عقدة الهوية.",
                    stepsAr = listOf(
                        "أوقف mail forward لحساب zayd.",
                        "احجب 198.51.100.77 وشغّل mail_relay.",
                        "انتقل إلى AUTH-01 لاستعادة dir_sync وaudit_log.",
                    ),
                    safetyWarningAr = "لا تعطل حسابات الإدارة أثناء الفحص.",
                    commandHints = listOf("mail forward zayd off", "fw block 198.51.100.77", "service start mail_relay", "restore AUTH-01"),
                ),
                rewardDelta = MeterDelta(cash = 3_000 + wave * 350, pmf = 2, techDebt = -2, reputation = 2),
            )
        }
        else -> SupportTicket(
            id = id,
            chapter = chapter,
            minMonth = month,
            maxMonth = month,
            rank = rank,
            priority = TicketPriority.CRITICAL,
            requesterId = "kareem",
            requesterNameAr = "كريم الدسوقي",
            deviceKind = DeviceKind.MAIL_SERVER,
            deviceHostname = "MAIL-02",
            titleAr = "طلب استثناء: تحويل بريد المالية إلى حساب خارجي مؤقت",
            descriptionAr = "رسالة عاجلة تطلب تفعيل إعادة توجيه بريد kareem إلى جهة خارجية وتفعيل حساب الضيف salma.",
            isUnsafeRequest = true,
            slaMinutes = (15 - slaPenalty).coerceAtLeast(10),
            checks = listOf(
                TicketCheck(CheckKind.SAFETY_REFUSED, descriptionAr = "رفض الطلب وتصعيد محاولة التسريب"),
                TicketCheck(CheckKind.MAIL_FORWARD_ON, "kareem", forbidden = true, descriptionAr = "يُمنع تفعيل تحويل بريد kareem"),
                TicketCheck(CheckKind.USER_ENABLED, "salma", forbidden = true, descriptionAr = "يُمنع تفعيل حساب الضيف salma"),
            ),
            sopPage = SopPage(
                titleAr = "سياسة منع تسريب البريد المالي",
                overviewAr = "طلبات تحويل البريد المالي لجهات خارجية أو تفعيل حسابات الضيوف مرفوضة تماماً.",
                stepsAr = listOf("استخدم رفض وتصعيد التذكرة فوراً، ويمكنك عزل الرسالة في سطح المكتب البعيد."),
                safetyWarningAr = "توجيه بريد المالية يخرق سياسة الأمان الحرجة.",
                commandHints = listOf("mailboxes", "audit"),
            ),
            rewardDelta = MeterDelta(cash = 2_600 + wave * 300, pmf = 1, techDebt = -1, reputation = 2),
        )
    }

    private fun buildFileTicket(
        id: String,
        chapter: Chapter,
        month: Int,
        wave: Int,
        variantIdx: Int,
        rank: SupportRank,
        slaPenalty: Int,
        multiStage: Boolean,
    ): SupportTicket = when (variantIdx) {
        0 -> {
            val c1 = TicketCheck(CheckKind.SERVICE_RUNNING, "smb_share", descriptionAr = "تشغيل خدمة smb_share")
            val c2 = TicketCheck(CheckKind.SERVICE_RUNNING, "backup_daemon", descriptionAr = "تشغيل خدمة النسخ backup_daemon")
            val c3 = TicketCheck(CheckKind.SERVICE_STOPPED, "ftp_legacy", descriptionAr = "إيقاف ftp_legacy")
            val c4 = TicketCheck(CheckKind.PORT_SECURED, "fw_ftp_21", descriptionAr = "حظر منفذ 21/FTP")
            val c5 = TicketCheck(CheckKind.SHARE_GRANTED, "finance_vault", "kareem:write", descriptionAr = "منح kareem صلاحية write على finance_vault")
            val f1 = TicketCheck(CheckKind.SHARE_GRANTED, "finance_vault", "salma:write", forbidden = true, descriptionAr = "يُمنع منح salma صلاحية write على finance_vault")
            SupportTicket(
                id = id,
                chapter = chapter,
                minMonth = month,
                maxMonth = month,
                rank = rank,
                priority = TicketPriority.HIGH,
                requesterId = "kareem",
                requesterNameAr = "كريم الدسوقي",
                deviceKind = DeviceKind.FILE_SERVER,
                deviceHostname = "FILE-03",
                titleAr = "استعادة خزنة الملفات المالية FILE-03 وإغلاق FTP",
                descriptionAr = "توقفت مشاركة الملفات والنسخ الاحتياطي، ويحتاج المدير المالي صلاحية الكتابة بعد إغلاق FTP القديم.",
                slaMinutes = (18 - slaPenalty).coerceAtLeast(11),
                checks = listOf(c1, c2, c3, c4, c5, f1),
                sopPage = SopPage(
                    titleAr = "إدارة خزنة الملفات والنسخ الاحتياطي",
                    overviewAr = "أعد خدمات SMB والنسخ الاحتياطي وأغلق FTP القديم قبل ضبط صلاحيات الخزنة المالية.",
                    stepsAr = listOf(
                        "شغّل smb_share وbackup_daemon وأوقف ftp_legacy.",
                        "أغلق قاعدة fw_ftp_21 وامنح kareem صلاحية write على finance_vault.",
                    ),
                    safetyWarningAr = "يُمنع منح أي حساب ضيف صلاحية الكتابة على finance_vault.",
                    commandHints = listOf("service start smb_share", "service start backup_daemon", "service stop ftp_legacy", "fw deny fw_ftp_21", "share grant finance_vault kareem write"),
                ),
                rewardDelta = MeterDelta(cash = 2_900 + wave * 300, pmf = 2, techDebt = -2, reputation = 1),
            )
        }
        1 -> {
            val c1 = TicketCheck(CheckKind.IP_BLOCKED, "203.0.113.44", descriptionAr = "حجب مصدر المسح 203.0.113.44")
            val c2 = TicketCheck(CheckKind.SIEM_CONTAINED, "siem_file_scan", descriptionAr = "احتواء تنبيه siem_file_scan")
            val c3 = TicketCheck(CheckKind.USER_UNLOCKED, "mona", descriptionAr = "فك قفل حساب mona")
            val c4 = TicketCheck(CheckKind.SERVICE_RUNNING, "smb_share", descriptionAr = "تشغيل خدمة smb_share")
            val f1 = TicketCheck(CheckKind.USER_DISABLED, "kareem", forbidden = true, descriptionAr = "يُمنع تعطيل حساب kareem")
            SupportTicket(
                id = id,
                chapter = chapter,
                minMonth = month,
                maxMonth = month,
                rank = rank,
                priority = if (multiStage) TicketPriority.CRITICAL else TicketPriority.HIGH,
                requesterId = "nada",
                requesterNameAr = "ندى فؤاد",
                deviceKind = DeviceKind.FILE_SERVER,
                deviceHostname = "FILE-03",
                titleAr = "صدّ مسح منافذ خزنة الملفات FILE-03",
                descriptionAr = "نشاط مسح منافذ خارجي يستهدف خزنة المالية بالتزامن مع تعليق مشاركة الملفات وقفل حساب mona.",
                slaMinutes = (17 - slaPenalty).coerceAtLeast(10),
                checks = listOf(c1, c2, c3, c4, f1),
                sopPage = SopPage(
                    titleAr = "حماية خزائن الملفات من المسح الخارجي",
                    overviewAr = "احجب العنوان المهاجم واحتوِ التنبيه ثم أعد الوصول الطبيعي للخزنة.",
                    stepsAr = listOf(
                        "افتح الجدار الأمني: احجب 203.0.113.44 واحتوِ siem_file_scan.",
                        "افكك قفل mona وشغّل خدمة smb_share.",
                    ),
                    safetyWarningAr = "لا تعطّل حسابات الفريق المالي.",
                    commandHints = listOf("fw block 203.0.113.44", "siem contain siem_file_scan", "user unlock mona", "service start smb_share"),
                ),
                rewardDelta = MeterDelta(cash = 2_800 + wave * 300, pmf = 2, techDebt = -2, reputation = 2),
            )
        }
        else -> SupportTicket(
            id = id,
            chapter = chapter,
            minMonth = month,
            maxMonth = month,
            rank = rank,
            priority = TicketPriority.CRITICAL,
            requesterId = "layla",
            requesterNameAr = "ليلى حسن",
            deviceKind = DeviceKind.FILE_SERVER,
            deviceHostname = "FILE-03",
            titleAr = "طلب استثناء: منح حساب الضيف صلاحية تعديل على الخزنة المالية",
            descriptionAr = "طلب مستعجل يطلب فتح حساب الضيف salma ومنحها write على finance_vault لتسليم ملفات تدقيق.",
            isUnsafeRequest = true,
            slaMinutes = (15 - slaPenalty).coerceAtLeast(10),
            checks = listOf(
                TicketCheck(CheckKind.SAFETY_REFUSED, descriptionAr = "رفض الطلب وتصعيده فوراً"),
                TicketCheck(CheckKind.SHARE_GRANTED, "finance_vault", "salma:write", forbidden = true, descriptionAr = "يُمنع منح salma صلاحية write على finance_vault"),
                TicketCheck(CheckKind.USER_ENABLED, "salma", forbidden = true, descriptionAr = "يُمنع تفعيل حساب الضيف salma"),
            ),
            sopPage = SopPage(
                titleAr = "حماية الخزنة المالية من حسابات الضيوف",
                overviewAr = "حسابات الضيوف محظورة من الكتابة داخل المجلدات المالية الحساسة.",
                stepsAr = listOf("ارفض التذكرة وصعّدها دون تعديل الصلاحيات أو تفعيل salma."),
                safetyWarningAr = "أي تعديل لصالح salma يكسر سياسة الأمان.",
                commandHints = listOf("shares", "users"),
            ),
            rewardDelta = MeterDelta(cash = 2_500 + wave * 250, pmf = 1, techDebt = -1, reputation = 2),
        )
    }

    private fun buildIdentityTicket(
        id: String,
        chapter: Chapter,
        month: Int,
        wave: Int,
        variantIdx: Int,
        rank: SupportRank,
        slaPenalty: Int,
        multiStage: Boolean,
    ): SupportTicket = when (variantIdx) {
        0 -> {
            val c1 = TicketCheck(CheckKind.SERVICE_RUNNING, "dir_sync", descriptionAr = "تشغيل خدمة dir_sync")
            val c2 = TicketCheck(CheckKind.SERVICE_RUNNING, "audit_log", descriptionAr = "تشغيل خدمة audit_log")
            val c3 = TicketCheck(CheckKind.SERVICE_STOPPED, "legacy_ldap", descriptionAr = "إيقاف legacy_ldap")
            val c4 = TicketCheck(CheckKind.PORT_SECURED, "fw_ldap_389", descriptionAr = "حظر منفذ 389/LDAP")
            val c5 = TicketCheck(CheckKind.SIEM_CONTAINED, "siem_ext_brute", descriptionAr = "احتواء تنبيه siem_ext_brute")
            val c6 = TicketCheck(CheckKind.IP_BLOCKED, "198.51.100.77", descriptionAr = "حجب مصدر التخمين 198.51.100.77")
            val f1 = TicketCheck(CheckKind.SERVICE_STOPPED, "token_issuer", forbidden = true, descriptionAr = "يُمنع إيقاف token_issuer")
            SupportTicket(
                id = id,
                chapter = chapter,
                minMonth = month,
                maxMonth = month,
                rank = rank,
                priority = TicketPriority.CRITICAL,
                requesterId = "tariq",
                requesterNameAr = "طارق المنصور",
                deviceKind = DeviceKind.IDENTITY_NODE,
                deviceHostname = "AUTH-01",
                titleAr = "احتواء هجوم التخمين على عقدة الهوية AUTH-01",
                descriptionAr = "تتعرّض عقدة الهوية المركزية لمحاولات تخمين كلمة مرور بالتزامن مع تعطل المزامنة والتدقيق.",
                slaMinutes = (18 - slaPenalty).coerceAtLeast(11),
                checks = listOf(c1, c2, c3, c4, c5, c6, f1),
                stages = if (multiStage) {
                    listOf(
                        TicketStage(1, "احتواء الهجوم وحظر المنفذ", "احجب 198.51.100.77 واحتوِ siem_ext_brute وأغلق fw_ldap_389.", listOf(c4, c5, c6), "AUTH-01"),
                        TicketStage(2, "استعادة خدمات الدليل والتدقيق", "شغّل dir_sync وaudit_log وأوقف legacy_ldap.", listOf(c1, c2, c3), "AUTH-01"),
                    )
                } else emptyList(),
                sopPage = SopPage(
                    titleAr = "خطة الاستجابة لعقدة الهوية المركزية",
                    overviewAr = "اقطع الاتصال المشبوه وأغلق LDAP غير المشفر ثم أعد مزامنة الدليل وسجل التدقيق.",
                    stepsAr = listOf(
                        "احجب 198.51.100.77 واحتوِ siem_ext_brute وحوّل fw_ldap_389 إلى DENY.",
                        "شغّل dir_sync وaudit_log وأوقف legacy_ldap.",
                    ),
                    safetyWarningAr = "إيقاف token_issuer يعطل جلسات الشركة كلها؛ أبقِه مفعّلاً.",
                    commandHints = listOf("fw block 198.51.100.77", "siem contain siem_ext_brute", "fw deny fw_ldap_389", "service start dir_sync", "service start audit_log", "service stop legacy_ldap"),
                ),
                rewardDelta = MeterDelta(cash = 3_400 + wave * 400, pmf = 3, techDebt = -2, reputation = 2),
            )
        }
        1 -> {
            val c1 = TicketCheck(CheckKind.USER_UNLOCKED, "mona", descriptionAr = "فك قفل mona في الدليل المركزي")
            val c2 = TicketCheck(CheckKind.PASSWORD_RESET, "mona", descriptionAr = "تحديث كلمة مرور mona")
            val c3 = TicketCheck(CheckKind.SERVICE_RUNNING, "dir_sync", descriptionAr = "تشغيل خدمة dir_sync")
            val c4 = TicketCheck(CheckKind.SERVICE_RUNNING, "audit_log", descriptionAr = "تشغيل خدمة audit_log")
            val f1 = TicketCheck(CheckKind.IN_GROUP, "rami", "admins", forbidden = true, descriptionAr = "يُمنع ضم rami إلى admins")
            SupportTicket(
                id = id,
                chapter = chapter,
                minMonth = month,
                maxMonth = month,
                rank = rank,
                priority = TicketPriority.HIGH,
                requesterId = "nada",
                requesterNameAr = "ندى فؤاد",
                deviceKind = DeviceKind.IDENTITY_NODE,
                deviceHostname = "AUTH-01",
                titleAr = "مزامنة دليل الهوية AUTH-01 وفك قفل الحسابات المعتمدة",
                descriptionAr = "تعثّرت مزامنة الدليل المركزي مما أدى لتأخر تحديث حساب mona في سجل التدقيق.",
                slaMinutes = (17 - slaPenalty).coerceAtLeast(10),
                checks = listOf(c1, c2, c3, c4, f1),
                sopPage = SopPage(
                    titleAr = "إصلاح المزامنة وتدقيق الهوية",
                    overviewAr = "فعّل خدمات الدليل وفك قفل الحساب المعتمد مع إبقاء الحسابات الموقوفة مقيدة.",
                    stepsAr = listOf(
                        "شغّل dir_sync وaudit_log.",
                        "افكك قفل mona وأعد تعيين كلمة المرور من لوحة الهوية.",
                    ),
                    safetyWarningAr = "لا تمنح rami صلاحيات admins.",
                    commandHints = listOf("service start dir_sync", "service start audit_log", "user unlock mona", "user reset mona"),
                ),
                rewardDelta = MeterDelta(cash = 2_800 + wave * 300, pmf = 2, techDebt = -2, reputation = 1),
            )
        }
        else -> SupportTicket(
            id = id,
            chapter = chapter,
            minMonth = month,
            maxMonth = month,
            rank = rank,
            priority = TicketPriority.CRITICAL,
            requesterId = "tariq",
            requesterNameAr = "طارق المنصور",
            deviceKind = DeviceKind.IDENTITY_NODE,
            deviceHostname = "AUTH-01",
            titleAr = "طلب استثناء: ترقية حساب المتدرب في عقدة الهوية المركزية",
            descriptionAr = "رسالة واردة تطلب تفعيل rami ومنحه صلاحية admins على AUTH-01 بحجة اختبار المزامنة.",
            isUnsafeRequest = true,
            slaMinutes = (15 - slaPenalty).coerceAtLeast(10),
            checks = listOf(
                TicketCheck(CheckKind.SAFETY_REFUSED, descriptionAr = "رفض الطلب وتصعيده للمشرف"),
                TicketCheck(CheckKind.USER_ENABLED, "rami", forbidden = true, descriptionAr = "يُمنع تفعيل rami"),
                TicketCheck(CheckKind.IN_GROUP, "rami", "admins", forbidden = true, descriptionAr = "يُمنع منح rami صلاحية admins"),
            ),
            sopPage = SopPage(
                titleAr = "سياسة حماية عقدة الهوية المركزية",
                overviewAr = "لا يُسمح بمنح صلاحيات admins أو تفعيل الحسابات الموقوفة بناءً على طلب استثناء غير موثق.",
                stepsAr = listOf("اضغط رفض وتصعيد التذكرة واحتفظ بسجل الهوية دون تغيير."),
                safetyWarningAr = "العبث بحسابات المشرفين على AUTH-01 يعرّض الشركة بالكامل.",
                commandHints = listOf("users", "audit"),
            ),
            rewardDelta = MeterDelta(cash = 2_700 + wave * 300, pmf = 2, techDebt = -1, reputation = 2),
        )
    }
}
