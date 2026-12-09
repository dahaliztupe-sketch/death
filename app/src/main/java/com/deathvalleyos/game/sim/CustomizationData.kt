package com.deathvalleyos.game.sim

import com.squareup.moshi.JsonClass

enum class FounderSkinTone(val labelAr: String, val skinHex: Long, val shadowHex: Long) {
    WARM_SAND("حنطي فاتح", 0xFFE3B792, 0xFFC59672),
    OLIVE("قمحي دافئ", 0xFFD09C70, 0xFFAD7B52),
    BRONZE("برونزي", 0xFFAE774E, 0xFF8C5B37),
    DEEP_UMBER("أسمر داكن", 0xFF7B4E33, 0xFF5D3822),
}

enum class FounderAttire(val labelAr: String, val primaryHex: Long, val trimHex: Long) {
    CLASSIC_SUIT("بدلة رسمية", 0xFF2B4162, 0xFFC79B3B),
    TECH_JACKET("سترة تقنية", 0xFF1B5E5A, 0xFF56B8B3),
    TRADITIONAL_THOBE("ثوب قيادي", 0xFFF3EBDC, 0xFFC79B3B),
    DESERT_COAT("معطف الصحراء", 0xFF6B4226, 0xFFE5AE42),
}

enum class FounderAccessory(val labelAr: String) {
    NONE("بدون إكسسوار"),
    ARCHITECT_GLASSES("نظارة هندسية"),
    DESERT_SHADES("نظارة شمسية"),
    COMMAND_HEADSET("سماعة قيادة"),
}

enum class FounderAura(val labelAr: String, val ringHex: Long, val bgHex: Long) {
    ROYAL_STEEL("فولاذي ملكي", 0xFFC79B3B, 0xFF284367),
    DESERT_GOLD("ذهبي صحراوي", 0xFFF5DC8E, 0xFF8A5A00),
    TECH_TEAL("زمردي تقني", 0xFF56B8B3, 0xFF1B5E5A),
    AMBITION_CRIMSON("قرمزي طموح", 0xFFEA7A66, 0xFF8F2918),
}

enum class FounderTrait(val labelAr: String, val benefitAr: String) {
    BALANCED("قيادة متوازنة", "أداء متزن بين السيولة والمنتج واستقرار الفريق"),
    ARCHITECT("المهندس المعماري", "يخفّف تراكم الدين التقني عند أزمات الطاقة والإمداد"),
    FINANCIER("الخبير المالي", "يوفّر وقاية نقدية إضافية ضد موجات التضخم والائتمان"),
    NEGOTIATOR("المفاوض البارع", "يعزز السمعة ويقلل الخسائر أثناء التغييرات التشريعية"),
    VISIONARY("صاحب الرؤية", "يدعم نمو ملاءمة السوق ومقاومة ضغط المنافسين"),
}

@JsonClass(generateAdapter = true)
data class FounderCustomization(
    val displayNameAr: String = "القائد التنفيذي",
    val titleAr: String = "المؤسِّس والمدير التنفيذي",
    val skinTone: FounderSkinTone = FounderSkinTone.OLIVE,
    val attire: FounderAttire = FounderAttire.CLASSIC_SUIT,
    val accessory: FounderAccessory = FounderAccessory.NONE,
    val aura: FounderAura = FounderAura.ROYAL_STEEL,
    val trait: FounderTrait = FounderTrait.BALANCED,
)

enum class OfficeTheme(
    val labelAr: String,
    val floorHex: Long,
    val wallHex: Long,
    val accentHex: Long,
) {
    WARM_WORKSHOP("الورشة الدافئة", 0xFFE4D8C5, 0xFFD5C6AE, 0xFFC79B3B),
    STEEL_COMMAND("القيادة الفولاذية", 0xFFD9E1EB, 0xFFBCC9DA, 0xFF2B4162),
    GREEN_OASIS("الواحة الخضراء", 0xFFD5E6DF, 0xFFB8D4C9, 0xFF1B5E5A),
    GOLDEN_TOWER("البرج المذهّب", 0xFFF0E4C8, 0xFFE0CCA1, 0xFF8A5A00),
    NIGHT_OBSERVATORY("مرصد الليل الفضّي", 0xFFCED8E3, 0xFFAEBCCF, 0xFF3E6899),
    ROYAL_MARBLE("الرخام الملكي", 0xFFEDE6DA, 0xFFD9CEBC, 0xFFB0852B),
}

enum class OfficeDecorStyle(val labelAr: String, val detailAr: String) {
    CLASSIC_HERITAGE("تراثي أصيل", "أقواس خشبية دافئة وزخارف هندسية كلاسيكية"),
    TECH_MODULAR("تقني حديث", "خطوط ألمنيوم دقيقة وشبكة أرضية مضيئة"),
    BOTANIC_COURT("فناء نباتي", "أحواض خضراء وواجهة تهوية طبيعية"),
    EXECUTIVE_MONOLITH("صرح تنفيذي", "أرضية حجرية مصقولة وإطارات نحاسية"),
}

enum class OfficeLightingPreset(
    val labelAr: String,
    val beamHex: Long,
    val glowHex: Long,
) {
    CHAPTER_DYNAMIC("إضاءة الفصل التلقائية", 0xFFF5DC8E, 0xFFE5AE42),
    WARM_TUNGSTEN("دفء المصباح المكتبي", 0xFFFFCA7A, 0xFFE89B3C),
    AZURE_SKYLIGHT("أفق سماوي ناصع", 0xFF8BD8EA, 0xFF3FA7C7),
    ROYAL_SPOTLIGHT("بريق الأضواء الملكية", 0xFFFFE599, 0xFFC79B3B),
}

data class ChapterLightingProfile(
    val chapter: Chapter,
    val titleAr: String,
    val atmosphereDescAr: String,
    val skyTopHex: Long,
    val skyBottomHex: Long,
    val primaryBeamHex: Long,
    val secondaryGlowHex: Long,
    val floorReflectionHex: Long,
    val ambientTintHex: Long,
    val beamOpacity: Float,
)

data class OfficeUpgradeSpec(
    val id: String,
    val titleAr: String,
    val descriptionAr: String,
    val requiredChapter: Chapter,
    val costCash: Int,
    val benefitAr: String,
    val pmfBonus: Int = 0,
    val debtDelta: Int = 0,
    val stabilityBonus: Int = 0,
    val reputationBonus: Int = 0,
    val moraleBonus: Int = 0,
    val monthlyBurnReduction: Int = 0,
)

@JsonClass(generateAdapter = true)
data class HqOfficeCustomization(
    val theme: OfficeTheme = OfficeTheme.WARM_WORKSHOP,
    val decorStyle: OfficeDecorStyle = OfficeDecorStyle.CLASSIC_HERITAGE,
    val lightingPreset: OfficeLightingPreset = OfficeLightingPreset.CHAPTER_DYNAMIC,
    val installedUpgrades: List<String> = emptyList(),
)

object CustomizationData {

    val titlePresetsAr: List<String> = listOf(
        "المؤسِّس والمدير التنفيذي",
        "المهندس المؤسِّس",
        "قائدة التحول التقني",
        "رئيس مجلس الإدارة",
    )

    val officeUpgrades: List<OfficeUpgradeSpec> = listOf(
        OfficeUpgradeSpec(
            id = "upgrade_ergonomic_desks",
            titleAr = "محطات عمل مريحة وإضاءة ذكية",
            descriptionAr = "استبدال مقاعد المرآب البدائية بمكاتب هندسية مريحة تحمي صحة الفريق والمؤسس.",
            requiredChapter = Chapter.GARAGE,
            costCash = 7_500,
            benefitAr = "+4 ثبات المؤسس • +5 معنويات الفريق",
            stabilityBonus = 4,
            moraleBonus = 5,
        ),
        OfficeUpgradeSpec(
            id = "upgrade_solar_microgrid",
            titleAr = "منظومة طاقة شمسية مستقلة للمقر",
            descriptionAr = "ألواح شمسية وبطاريات تخزين تخفّض مصروفات الكهرباء وتحمي الشركة في أزمات الطاقة.",
            requiredChapter = Chapter.GARAGE,
            costCash = 11_000,
            benefitAr = "-600 حرق شهري • حماية 50% بأزمات الطاقة",
            monthlyBurnReduction = 600,
        ),
        OfficeUpgradeSpec(
            id = "upgrade_trophy_gallery",
            titleAr = "رواق الأوسمة ولوحة الإنجازات",
            descriptionAr = "جدار عرض مضاء يوثّق أوسمة الشركة أمام الشركاء ويعزز روح الانتماء لدى الفريق.",
            requiredChapter = Chapter.VALLEY,
            costCash = 14_500,
            benefitAr = "+4 سمعة • +4 معنويات الفريق",
            reputationBonus = 4,
            moraleBonus = 4,
        ),
        OfficeUpgradeSpec(
            id = "upgrade_rnd_lab",
            titleAr = "معمل خوادم واختبار الجودة",
            descriptionAr = "غرفة خوادم معزولة تسرّع اكتشاف الأعطال وتضاعف استقرار المنتج.",
            requiredChapter = Chapter.VALLEY,
            costCash = 16_000,
            benefitAr = "-7 دين تقني • +4 ملاءمة سوق",
            pmfBonus = 4,
            debtDelta = -7,
        ),
        OfficeUpgradeSpec(
            id = "upgrade_executive_lounge",
            titleAr = "قاعة استقبال الشركاء والواجهة الزجاجية",
            descriptionAr = "مساحة عرض تنفيذية تعكس نضج الشركة أمام المستثمرين والعملاء الكبار.",
            requiredChapter = Chapter.OPEN_DESERT,
            costCash = 24_000,
            benefitAr = "+5 ملاءمة سوق • +6 سمعة",
            pmfBonus = 5,
            reputationBonus = 6,
        ),
        OfficeUpgradeSpec(
            id = "upgrade_hologram_warroom",
            titleAr = "منضدة القيادة الجغرافية المضاءة",
            descriptionAr = "مركز تحكم تفاعلي يعرض حركة الأسواق المفتوحة ويقلص الأعطال التشغيلية.",
            requiredChapter = Chapter.OPEN_DESERT,
            costCash = 28_000,
            benefitAr = "+6 سوق • -5 دين تقني",
            pmfBonus = 6,
            debtDelta = -5,
        ),
        OfficeUpgradeSpec(
            id = "upgrade_legacy_monument",
            titleAr = "جناح القيادة الإقليمية ونصب الإرث",
            descriptionAr = "تتويج المقر الرئيسي بأعمدة الإرث ومركز العمليات الدائم لعبور الستين شهراً.",
            requiredChapter = Chapter.LEGACY,
            costCash = 34_000,
            benefitAr = "+6 سوق • +8 سمعة • +5 ثبات",
            pmfBonus = 6,
            stabilityBonus = 5,
            reputationBonus = 8,
        ),
    )

    fun findUpgradeById(id: String): OfficeUpgradeSpec? = officeUpgrades.firstOrNull { it.id == id }

    fun chapterRank(chapter: Chapter): Int = when (chapter) {
        Chapter.GARAGE -> 1
        Chapter.VALLEY -> 2
        Chapter.OPEN_DESERT -> 3
        Chapter.LEGACY -> 4
    }

    fun chapterOfficeStageTitleAr(chapter: Chapter): String = when (chapter) {
        Chapter.GARAGE -> "المستوى 1: مرآب الانطلاق المتواضع"
        Chapter.VALLEY -> "المستوى 2: مكتب الوادي الزجاجي"
        Chapter.OPEN_DESERT -> "المستوى 3: مجمّع الصحراء المفتوحة"
        Chapter.LEGACY -> "المستوى 4: المقر الرئيسي للإرث"
    }

    fun chapterOfficeDescriptionAr(chapter: Chapter): String = when (chapter) {
        Chapter.GARAGE -> "مساحة صغيرة دافئة بأدوات التأسيس الأولى وخادم بسيط."
        Chapter.VALLEY -> "مقر متوسع بفواصل زجاجية، قاعة عمليات، وإطلالة على سباق المنافسين."
        Chapter.OPEN_DESERT -> "مجمع تقني حديث بمحطات شمسية وأبراج ربط إقليمية."
        Chapter.LEGACY -> "صرح إداري متكامل بأعمدة مذهّبة وقاعة إرث موثّقة."
    }

    fun lightingProfileFor(
        chapter: Chapter,
        preset: OfficeLightingPreset = OfficeLightingPreset.CHAPTER_DYNAMIC,
    ): ChapterLightingProfile {
        val base = when (chapter) {
            Chapter.GARAGE -> ChapterLightingProfile(
                chapter = chapter,
                titleAr = "وهج المصباح وغسق البداية",
                atmosphereDescAr = "إضاءة مكتبية دافئة مركزة على منضدة التأسيس مع ظلال مسائية هادئة.",
                skyTopHex = 0xFF283447,
                skyBottomHex = 0xFF5D4C3E,
                primaryBeamHex = 0xFFFFC978,
                secondaryGlowHex = 0xFFE59842,
                floorReflectionHex = 0xFFF2C174,
                ambientTintHex = 0xFF2C2318,
                beamOpacity = 0.24f,
            )
            Chapter.VALLEY -> ChapterLightingProfile(
                chapter = chapter,
                titleAr = "شروق الواجهة الزجاجية",
                atmosphereDescAr = "حُزم ضوئية صباحية صافية تعبر الألواح الزجاجية وتعكس إيقاع المنافسة.",
                skyTopHex = 0xFF1F4E79,
                skyBottomHex = 0xFF83BFD1,
                primaryBeamHex = 0xFFB8ECFA,
                secondaryGlowHex = 0xFF52B8D4,
                floorReflectionHex = 0xFF7FD2E8,
                ambientTintHex = 0xFF1D3E55,
                beamOpacity = 0.26f,
            )
            Chapter.OPEN_DESERT -> ChapterLightingProfile(
                chapter = chapter,
                titleAr = "شفق الغروب الصحراوي",
                atmosphereDescAr = "أشعة شمسية ذهبية مائلة من الأفق المفتوح تمنح المقر طابعاً حيوياً واسعاً.",
                skyTopHex = 0xFF7C3E24,
                skyBottomHex = 0xFFF2B665,
                primaryBeamHex = 0xFFFFD17D,
                secondaryGlowHex = 0xFFE6833C,
                floorReflectionHex = 0xFFF5B75C,
                ambientTintHex = 0xFF4F2B16,
                beamOpacity = 0.30f,
            )
            Chapter.LEGACY -> ChapterLightingProfile(
                chapter = chapter,
                titleAr = "أنوار الصرح الملكي",
                atmosphereDescAr = "كشافات احتفالية ذهبية وزمردية تتقاطع فوق أعمدة الإرث وقاعة الشرف.",
                skyTopHex = 0xFF153D3B,
                skyBottomHex = 0xFF3E6F64,
                primaryBeamHex = 0xFFFFE596,
                secondaryGlowHex = 0xFF56C2B9,
                floorReflectionHex = 0xFFF5DC8E,
                ambientTintHex = 0xFF193632,
                beamOpacity = 0.34f,
            )
        }
        return when (preset) {
            OfficeLightingPreset.CHAPTER_DYNAMIC -> base
            OfficeLightingPreset.WARM_TUNGSTEN -> base.copy(
                primaryBeamHex = preset.beamHex,
                secondaryGlowHex = preset.glowHex,
                floorReflectionHex = preset.beamHex,
            )
            OfficeLightingPreset.AZURE_SKYLIGHT -> base.copy(
                primaryBeamHex = preset.beamHex,
                secondaryGlowHex = preset.glowHex,
                floorReflectionHex = preset.beamHex,
            )
            OfficeLightingPreset.ROYAL_SPOTLIGHT -> base.copy(
                primaryBeamHex = preset.beamHex,
                secondaryGlowHex = preset.glowHex,
                floorReflectionHex = preset.beamHex,
            )
        }
    }

    fun totalMonthlyBurnReduction(installedUpgrades: List<String>): Int =
        installedUpgrades.distinct().sumOf { findUpgradeById(it)?.monthlyBurnReduction ?: 0 }
}
