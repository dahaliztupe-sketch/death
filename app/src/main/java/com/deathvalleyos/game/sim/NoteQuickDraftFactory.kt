package com.deathvalleyos.game.sim

/**
 * Deterministic generator of context-aware Arabic MSA quick-draft chips for ResolveNoteView.
 * Provides accurate diagnostic phrases paired with subtle non-specific distractors so mobile
 * players can draft rapidly while NoteGrader still rewards genuine technical understanding.
 */
object NoteQuickDraftFactory {

    fun chipsFor(ticket: SupportTicket, device: SimDeviceState): NoteQuickChips {
        if (ticket.quickChips.problemChips.isNotEmpty()) return ticket.quickChips

        val problemChips = buildList {
            when {
                ticket.isUnsafeRequest -> {
                    add("طلب غير آمن لتعديل صلاحيات حساسة على ${ticket.deviceHostname}")
                    add("محاولة تجاوز سياسة الأمان في ${ticket.titleAr}")
                }
                ticket.deviceKind == DeviceKind.PRINTER -> {
                    add("توقف الطابعة ${ticket.deviceHostname} وتراكم مهام الطباعة")
                    add("تعطل طابور الطباعة المالية في غرفة الاستقبال")
                }
                ticket.deviceKind == DeviceKind.MAIL_SERVER -> {
                    add("تعطل إرسال واستقبال البريد على الخادم ${ticket.deviceHostname}")
                    add("خلل في توجيه وتصفية البريد المؤسسي")
                }
                ticket.deviceKind == DeviceKind.FILE_SERVER -> {
                    add("تعذر الوصول إلى مجلد الملفات المشترك على ${ticket.deviceHostname}")
                    add("توقف مشاركة الملفات والنسخ الاحتياطي")
                }
                ticket.deviceKind == DeviceKind.IDENTITY_NODE -> {
                    add("خلل في توثيق الحسابات والمزامنة على ${ticket.deviceHostname}")
                    add("تنبيه أمني وتوقف خدمات الهوية المركزية")
                }
                else -> {
                    add("تعطل دخول المستخدم أو اتصال المحطة ${ticket.deviceHostname}")
                    add("انقطاع خدمة العمل عن بُعد على الجهاز")
                }
            }
            add("بلاغ إداري عام")
        }

        val causeChips = buildList {
            when {
                ticket.isUnsafeRequest -> {
                    add("مخالفة صريحة لسياسة الصلاحيات والأمان التشغيلي دون اعتماد رسمي")
                    add("رسالة خارجية مشبوهة تحاول استغلال صلاحيات النظام")
                }
                ticket.upstreamHostname.isNotBlank() -> {
                    add("انقطاع مترابط بسبب توقف مزامنة عقدة المنبع ${ticket.upstreamHostname} وإعدادات الشبكة")
                    add("منفذ قديم مفتوح وتأخر في خدمة المزامنة المركزية")
                }
                device.printJobs.isNotEmpty() -> {
                    add("توقف خدمة التخزين المؤقت وتراكم مهام الطباعة العالقة")
                    add("تعليق في طابور الطباعة أدى لإيقاف الخدمة")
                }
                device.users.any { it.locked || !it.enabled } -> {
                    add("قفل الحساب نتيجة محاولات خاطئة وانتهاء صلاحية كلمة المرور")
                    add("تعطيل الحساب وإيقاف خدمة المزامنة أو النفق")
                }
                else -> {
                    add("إيقاف خدمة أساسية وبقاء منفذ قديم غير آمن مفتوحاً")
                    add("تراكم إعدادات قديمة وتأخر في سجل التدقيق")
                }
            }
            add("تعارض عابر بالجلسة")
        }

        val fixChips = buildList {
            when {
                ticket.isUnsafeRequest -> {
                    add("تم رفض الطلب وتصعيده فوراً للمشرف مع حماية كافة الحسابات")
                    add("تم عزل الرسالة المشبوهة ومنع تعديل أي صلاحية إدارية")
                }
                ticket.deviceKind == DeviceKind.PRINTER -> {
                    add("تم تشغيل خدمتي التخزين والطباعة ومسح المهام العالقة وتحصين المنفذ")
                    add("تم إيقاف البروتوكول القديم وإعادة تشغيل طابور الطباعة")
                }
                else -> {
                    add("تم تفعيل الخدمات المطلوبة وضبط الحسابات وإغلاق المنافذ القديمة")
                    add("تم حجب العنوان المشبوه واحتواء الحدث في جدار الحماية واستعادة المزامنة")
                }
            }
            add("ترك البلاغ كما ورد")
        }

        val verificationChips = buildList {
            add("تم التحقق عبر فحص الخدمات والمستخدمين واستقرار الحالة على ${ticket.deviceHostname}")
            add("تم الفحص في الطرفية وسجل الأمان وتأكيد عمل الخدمة بالكامل")
            add("انتهت المراجعة سريعاً")
        }

        return NoteQuickChips(
            problemChips = problemChips,
            causeChips = causeChips,
            fixChips = fixChips,
            verificationChips = verificationChips,
        )
    }
}
