package com.deathvalleyos.game.world

import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.CustomizationData
import com.deathvalleyos.game.sim.HistoryMark
import com.deathvalleyos.game.sim.MeterTier
import com.deathvalleyos.game.sim.OfficeDecorStyle
import com.deathvalleyos.game.sim.WorldViewState

internal data class World3DPrism(
    val tag: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val rgb: FloatArray,
)

internal data class World3DSceneBundle(
    val prisms: List<World3DPrism>,
    val clearRgb: FloatArray,
    val lightTintRgb: FloatArray,
)

internal object World3DSceneLayout {

    fun buildScene(w: WorldViewState, dark: Boolean): World3DSceneBundle {
        val office = w.officeCustomization
        val founderCustom = w.founderCustomization
        val installed = office.installedUpgrades
        val lightProfile = CustomizationData.lightingProfileFor(w.chapter, office.lightingPreset)

        val themeFloor = hexToRgb(office.theme.floorHex)
        val themeWall = hexToRgb(office.theme.wallHex)
        val themeAccent = hexToRgb(office.theme.accentHex)
        val beamRgb = hexToRgb(lightProfile.primaryBeamHex)
        val ambientRgb = hexToRgb(lightProfile.ambientTintHex)

        val clearRgb = if (dark) {
            mixRgb(floatArrayOf(0.086f, 0.082f, 0.078f), ambientRgb, 0.25f)
        } else {
            mixRgb(floatArrayOf(0.95f, 0.92f, 0.87f), beamRgb, 0.14f)
        }
        val lightTintRgb = mixRgb(floatArrayOf(1f, 1f, 1f), beamRgb, lightProfile.beamOpacity.coerceIn(0.15f, 0.48f))

        val floorRgb = adaptSurface(themeFloor, dark, 0.22f)
        val wallRgb = adaptSurface(themeWall, dark, 0.26f)
        val wallSideRgb = scaleRgb(wallRgb, 0.92f)
        val prisms = mutableListOf<World3DPrism>()

        when (w.chapter) {
            Chapter.GARAGE -> {
                prisms += World3DPrism("arch_floor", 0f, -0.1f, 0f, 3.6f, 0.2f, 3.6f, floorRgb)
                prisms += World3DPrism("arch_wall_l", -1.7f, 0.9f, 0f, 0.16f, 1.8f, 3.6f, wallRgb)
                prisms += World3DPrism("arch_wall_r", 0f, 0.9f, -1.7f, 3.6f, 1.8f, 0.16f, wallSideRgb)
            }
            Chapter.VALLEY -> {
                prisms += World3DPrism("arch_floor", 0f, -0.1f, 0f, 4.2f, 0.2f, 4.2f, floorRgb)
                prisms += World3DPrism("arch_wall_l", -1.95f, 0.95f, 0f, 0.16f, 1.9f, 4.2f, wallRgb)
                prisms += World3DPrism("arch_wall_r", 0f, 0.95f, -1.95f, 4.2f, 1.9f, 0.16f, wallSideRgb)
                prisms += World3DPrism("arch_glass", 0.15f, 0.85f, -1.75f, 1.9f, 1.35f, 0.08f, if (dark) floatArrayOf(0.24f, 0.36f, 0.44f) else floatArrayOf(0.45f, 0.62f, 0.72f))
                prisms += World3DPrism("arch_rival_tower", -2.25f, 1.2f, -1.25f, 0.55f, 2.35f, 0.55f, if (dark) floatArrayOf(0.32f, 0.19f, 0.16f) else floatArrayOf(0.58f, 0.35f, 0.28f))
                prisms += World3DPrism("arch_side_desk", 0.85f, 0.24f, 0.75f, 0.72f, 0.42f, 0.50f, wallSideRgb)
            }
            Chapter.OPEN_DESERT -> {
                val desertFloor = mixRgb(floorRgb, floatArrayOf(0.88f, 0.72f, 0.48f), if (dark) 0.18f else 0.32f)
                prisms += World3DPrism("arch_floor", 0f, -0.12f, 0f, 4.6f, 0.22f, 4.6f, desertFloor)
                prisms += World3DPrism("arch_wall_l", -1.85f, 0.55f, 0f, 0.16f, 1.1f, 3.8f, wallRgb)
                prisms += World3DPrism("arch_wall_r", 0f, 0.55f, -1.85f, 3.8f, 1.1f, 0.16f, wallSideRgb)
                prisms += World3DPrism("arch_comms_mast", -1.45f, 0.9f, -1.45f, 0.14f, 1.85f, 0.14f, floatArrayOf(0.62f, 0.43f, 0.18f))
                prisms += World3DPrism("arch_solar_roof", -1.25f, 1.45f, -1.25f, 0.68f, 0.10f, 0.55f, floatArrayOf(0.14f, 0.44f, 0.44f))
                prisms += World3DPrism("arch_monolith", 1.65f, 0.75f, -1.65f, 0.52f, 1.45f, 0.45f, if (dark) floatArrayOf(0.35f, 0.23f, 0.15f) else floatArrayOf(0.74f, 0.48f, 0.30f))
            }
            Chapter.LEGACY -> {
                val legacyFloor = mixRgb(floorRgb, floatArrayOf(0.14f, 0.46f, 0.42f), if (dark) 0.14f else 0.16f)
                prisms += World3DPrism("arch_floor", 0f, -0.10f, 0f, 4.5f, 0.24f, 4.5f, legacyFloor)
                prisms += World3DPrism("arch_wall_l", -1.85f, 0.95f, 0f, 0.16f, 1.85f, 4.1f, wallRgb)
                prisms += World3DPrism("arch_wall_r", 0f, 0.95f, -1.85f, 4.1f, 1.85f, 0.16f, wallSideRgb)
                val pillarRgb = if (dark) floatArrayOf(0.34f, 0.32f, 0.28f) else floatArrayOf(0.95f, 0.92f, 0.86f)
                prisms += World3DPrism("arch_pillar_1", -1.55f, 1.0f, -1.55f, 0.26f, 2.0f, 0.26f, pillarRgb)
                prisms += World3DPrism("arch_pillar_2", 1.55f, 1.0f, -1.55f, 0.26f, 2.0f, 0.26f, pillarRgb)
                prisms += World3DPrism("arch_pillar_3", -1.55f, 1.0f, 1.25f, 0.26f, 2.0f, 0.26f, pillarRgb)
                prisms += World3DPrism("arch_legacy_arch", 0f, 0.95f, -1.48f, 0.68f, 1.75f, 0.34f, floatArrayOf(0.11f, 0.45f, 0.42f))
            }
        }

        val decorRgb = when (office.decorStyle) {
            OfficeDecorStyle.CLASSIC_HERITAGE -> floatArrayOf(0.68f, 0.49f, 0.20f)
            OfficeDecorStyle.TECH_MODULAR -> floatArrayOf(0.24f, 0.65f, 0.65f)
            OfficeDecorStyle.BOTANIC_COURT -> floatArrayOf(0.18f, 0.52f, 0.34f)
            OfficeDecorStyle.EXECUTIVE_MONOLITH -> mixRgb(themeAccent, floatArrayOf(0.82f, 0.68f, 0.28f), 0.5f)
        }
        prisms += World3DPrism("decor_inlay", 0f, 0.01f, 0.1f, 1.85f, 0.04f, 1.35f, decorRgb)

        val ergonomic = "upgrade_ergonomic_desks" in installed
        val deskRgb = if (ergonomic) themeAccent else if (dark) floatArrayOf(0.32f, 0.29f, 0.26f) else floatArrayOf(0.75f, 0.67f, 0.56f)
        prisms += World3DPrism(
            tag = if (ergonomic) "upgrade_ergonomic_desks" else "center_desk",
            x = 0f, y = 0.3f, z = 0f,
            sx = if (ergonomic) 1.48f else 1.25f,
            sy = if (ergonomic) 0.54f else 0.5f,
            sz = if (ergonomic) 0.86f else 0.75f,
            rgb = deskRgb,
        )

        if ("upgrade_solar_microgrid" in installed) {
            prisms += World3DPrism("upgrade_solar_microgrid", -1.15f, 1.35f, -1.50f, 0.78f, 0.12f, 0.58f, floatArrayOf(0.16f, 0.46f, 0.58f))
        }
        if ("upgrade_trophy_gallery" in installed) {
            prisms += World3DPrism("upgrade_trophy_gallery", 1.12f, 1.18f, -1.52f, 0.72f, 0.48f, 0.10f, floatArrayOf(0.86f, 0.68f, 0.24f))
        }
        if ("upgrade_rnd_lab" in installed) {
            prisms += World3DPrism("upgrade_rnd_lab", 1.22f, 0.52f, 0.25f, 0.46f, 0.96f, 0.46f, floatArrayOf(0.14f, 0.52f, 0.49f))
        }
        if ("upgrade_executive_lounge" in installed) {
            prisms += World3DPrism("upgrade_executive_lounge", -1.10f, 0.24f, -0.15f, 0.64f, 0.38f, 0.52f, themeAccent)
        }
        if ("upgrade_hologram_warroom" in installed) {
            prisms += World3DPrism("upgrade_hologram_warroom", 0.55f, 0.28f, 0.92f, 0.56f, 0.34f, 0.56f, floatArrayOf(0.24f, 0.72f, 0.68f))
        }
        if ("upgrade_legacy_monument" in installed) {
            prisms += World3DPrism("upgrade_legacy_monument", 0f, 0.78f, -1.12f, 0.36f, 1.38f, 0.36f, floatArrayOf(0.92f, 0.76f, 0.28f))
        }

        val cashH = when (w.cashTier) {
            MeterTier.HEALTHY -> 1.25f
            MeterTier.WARNING -> 0.72f
            MeterTier.DANGER -> 0.28f
        }
        prisms += World3DPrism("meter_cash", -1.15f, cashH * 0.5f, 0.75f, 0.55f, cashH, 0.55f, tierRgb(w.cashTier))

        val debtShift = when (w.marketTier) {
            MeterTier.HEALTHY -> 0f
            MeterTier.WARNING -> 0.08f
            MeterTier.DANGER -> 0.18f
        }
        prisms += World3DPrism("meter_market", 1.1f + debtShift, 0.65f, -0.45f, 0.55f, 1.3f, 0.55f, tierRgb(w.marketTier))

        val slump = when (w.founderTier) {
            MeterTier.HEALTHY -> 0f
            MeterTier.WARNING -> 0.12f
            MeterTier.DANGER -> 0.26f
        }
        val dangerColor = tierRgb(w.founderTier)
        val auraRgb = hexToRgb(founderCustom.aura.ringHex)
        val bodyRgb = if (w.founderTier == MeterTier.DANGER) dangerColor else hexToRgb(founderCustom.attire.primaryHex)
        val headRgb = if (w.founderTier == MeterTier.DANGER) dangerColor else hexToRgb(founderCustom.skinTone.skinHex)
        prisms += World3DPrism("founder_aura", 0f, 0.04f, -0.55f, 0.62f, 0.06f, 0.62f, auraRgb)
        prisms += World3DPrism("founder_body", 0f, 0.85f - slump, -0.55f, 0.36f, 0.55f, 0.30f, bodyRgb)
        prisms += World3DPrism("founder_head", 0f, 1.26f - slump, -0.55f, 0.26f, 0.26f, 0.26f, headRgb)

        repeat(w.employeeCount.coerceAtMost(4)) { idx ->
            prisms += World3DPrism(
                "employee_$idx",
                -0.85f - idx * 0.22f,
                0.45f,
                -0.55f + idx * 0.30f,
                0.25f,
                0.55f,
                0.25f,
                floatArrayOf(0.12f, 0.42f, 0.40f),
            )
        }

        if (HistoryMark.RIVAL_BILLBOARD in w.historyMarks) {
            prisms += World3DPrism("mark_rival_billboard", -1.58f, 1.2f, -0.7f, 0.1f, 0.65f, 0.8f, floatArrayOf(0.72f, 0.24f, 0.16f))
        }
        if (HistoryMark.FRAMED_MILESTONE in w.historyMarks) {
            prisms += World3DPrism("mark_milestone", 0.7f, 1.25f, -1.58f, 0.55f, 0.45f, 0.08f, floatArrayOf(0.75f, 0.55f, 0.15f))
        }
        if (HistoryMark.EMPTY_CHAIR in w.historyMarks) {
            prisms += World3DPrism("mark_empty_chair", 0.65f, 0.25f, 0.9f, 0.35f, 0.42f, 0.35f, floatArrayOf(0.45f, 0.42f, 0.39f))
        }
        if (HistoryMark.SERVER_PATCH in w.historyMarks) {
            prisms += World3DPrism("mark_server_patch", 0.68f, 0.32f, -0.2f, 0.30f, 0.62f, 0.30f, floatArrayOf(0.15f, 0.45f, 0.43f))
        }
        if (HistoryMark.COFFEE_CLUTTER in w.historyMarks) {
            prisms += World3DPrism("mark_coffee", -0.35f, 0.62f, 0.15f, 0.14f, 0.18f, 0.14f, floatArrayOf(0.68f, 0.25f, 0.18f))
        }

        return World3DSceneBundle(prisms = prisms, clearRgb = clearRgb, lightTintRgb = lightTintRgb)
    }

    private fun tierRgb(tier: MeterTier): FloatArray = when (tier) {
        MeterTier.HEALTHY -> floatArrayOf(0.12f, 0.39f, 0.37f)
        MeterTier.WARNING -> floatArrayOf(0.76f, 0.50f, 0.11f)
        MeterTier.DANGER -> floatArrayOf(0.72f, 0.24f, 0.16f)
    }

    private fun hexToRgb(hex: Long): FloatArray = floatArrayOf(
        ((hex shr 16) and 0xFF) / 255f,
        ((hex shr 8) and 0xFF) / 255f,
        (hex and 0xFF) / 255f,
    )

    private fun mixRgb(a: FloatArray, b: FloatArray, t: Float): FloatArray = floatArrayOf(
        a[0] * (1f - t) + b[0] * t,
        a[1] * (1f - t) + b[1] * t,
        a[2] * (1f - t) + b[2] * t,
    )

    private fun scaleRgb(a: FloatArray, factor: Float): FloatArray = floatArrayOf(
        (a[0] * factor).coerceIn(0f, 1f),
        (a[1] * factor).coerceIn(0f, 1f),
        (a[2] * factor).coerceIn(0f, 1f),
    )

    private fun adaptSurface(base: FloatArray, dark: Boolean, darkFactor: Float): FloatArray =
        if (dark) scaleRgb(base, darkFactor) else base
}
