package com.deathvalleyos.game.sim

/**
 * Pool of recruitable IT & Cybersecurity specialists that players can hire, train (levels 1..3),
 * and assign across the 5 Corporate HQ rooms. All Arabic strings adhere to Neutral MSA + Western digits.
 */
object SpecialistRecruitmentData {

    val validRoomIds: List<String> = listOf(
        "zone_helpdesk",
        "zone_reception",
        "zone_finance_hr",
        "zone_engineering",
        "zone_noc_servers",
    )

    fun roomTitleAr(roomId: String): String = when (roomId) {
        "zone_helpdesk" -> "مركز الدعم الفني"
        "zone_reception" -> "الاستقبال والطباعة"
        "zone_finance_hr" -> "جناح المالية والموارد"
        "zone_engineering" -> "صالة الهندسة والمنتج"
        "zone_noc_servers" -> "غرفة الخوادم والعمليات"
        else -> "مركز الدعم الفني"
    }

    fun specialistPool(): List<PersonRecord> = listOf(
        PersonRecord(
            id = "spec_nour",
            nameAr = "نور الدين سالم",
            roleAr = SpecialistRole.CYBER_ANALYST.titleAr,
            skill = 74,
            morale = 78,
            salary = 3_600,
            isEmployee = false,
            relationshipToFounder = 66,
            memory = MemoryRecord(
                stance = 66,
                lastSpokenLineAr = "تحليل السجلات الأمنية وحظر المصادر المشبوهة يمنعان تسرب البيانات.",
            ),
            roleKind = SpecialistRole.CYBER_ANALYST,
            trainingLevel = 1,
            assignedRoomId = SpecialistRole.CYBER_ANALYST.preferredRoomId,
        ),
        PersonRecord(
            id = "spec_youssef",
            nameAr = "يوسف الحربي",
            roleAr = SpecialistRole.NETWORK_ENGINEER.titleAr,
            skill = 76,
            morale = 75,
            salary = 3_800,
            isEmployee = false,
            relationshipToFounder = 64,
            memory = MemoryRecord(
                stance = 64,
                lastSpokenLineAr = "عزل عقدة المنبع واستقرار المبدلات يحميان بقية الغرف من الانقطاع المترابط.",
            ),
            roleKind = SpecialistRole.NETWORK_ENGINEER,
            trainingLevel = 1,
            assignedRoomId = SpecialistRole.NETWORK_ENGINEER.preferredRoomId,
        ),
        PersonRecord(
            id = "spec_hana",
            nameAr = "هناء المنسي",
            roleAr = SpecialistRole.HELPDESK_LEAD.titleAr,
            skill = 72,
            morale = 82,
            salary = 3_300,
            isEmployee = false,
            relationshipToFounder = 70,
            memory = MemoryRecord(
                stance = 70,
                lastSpokenLineAr = "توزيع التذاكر بوضوح يمنح الفريق هامش وقت إضافياً قبل التصعيد.",
            ),
            roleKind = SpecialistRole.HELPDESK_LEAD,
            trainingLevel = 1,
            assignedRoomId = SpecialistRole.HELPDESK_LEAD.preferredRoomId,
        ),
        PersonRecord(
            id = "spec_ziad",
            nameAr = "زياد العتيبي",
            roleAr = SpecialistRole.SYSTEMS_ARCHITECT.titleAr,
            skill = 80,
            morale = 74,
            salary = 4_200,
            isEmployee = false,
            relationshipToFounder = 62,
            memory = MemoryRecord(
                stance = 62,
                lastSpokenLineAr = "مراجعة الصلاحيات وتصميم البنية يقلصان الأعطال المتكررة عبر الفصول.",
            ),
            roleKind = SpecialistRole.SYSTEMS_ARCHITECT,
            trainingLevel = 1,
            assignedRoomId = SpecialistRole.SYSTEMS_ARCHITECT.preferredRoomId,
        ),
        PersonRecord(
            id = "spec_marwan",
            nameAr = "مروان البكري",
            roleAr = SpecialistRole.CYBER_ANALYST.titleAr,
            skill = 71,
            morale = 77,
            salary = 3_400,
            isEmployee = false,
            relationshipToFounder = 65,
            memory = MemoryRecord(
                stance = 65,
                lastSpokenLineAr = "إغلاق المنافذ القديمة في الاستقبال والمالية يوقف محاولات الاختراق مبكراً.",
            ),
            roleKind = SpecialistRole.CYBER_ANALYST,
            trainingLevel = 1,
            assignedRoomId = "zone_reception",
        ),
    )
}
