package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.CustomizationData
import com.deathvalleyos.game.sim.FounderAccessory
import com.deathvalleyos.game.sim.FounderAttire
import com.deathvalleyos.game.sim.FounderAura
import com.deathvalleyos.game.sim.FounderCustomization
import com.deathvalleyos.game.sim.FounderSkinTone
import com.deathvalleyos.game.sim.FounderTrait
import com.deathvalleyos.game.sim.HqOfficeCustomization
import com.deathvalleyos.game.sim.OfficeDecorStyle
import com.deathvalleyos.game.sim.OfficeLightingPreset
import com.deathvalleyos.game.sim.OfficeTheme
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FounderCustomizationCard(
    founder: FounderCustomization,
    draftName: String,
    onDraftNameChange: (String) -> Unit,
    onUpdateFounder: (FounderCustomization) -> Unit,
) {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("founder_customization_panel"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Filled.Person, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = TagAr.FOUNDER_CUSTOM_TITLE,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )
            }

            OutlinedTextField(
                value = draftName,
                onValueChange = { updated ->
                    onDraftNameChange(updated)
                    if (updated.trim().isNotEmpty()) {
                        onUpdateFounder(founder.copy(displayNameAr = updated))
                    }
                },
                label = { Text(TagAr.FOUNDER_NAME_LABEL) },
                placeholder = { Text(TagAr.FOUNDER_NAME_PLACEHOLDER) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("founder_name_input"),
            )

            Text("المسمى القيادي", style = MaterialTheme.typography.labelLarge, color = palette.ink)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CustomizationData.titlePresetsAr.forEachIndexed { idx, preset ->
                    FilterChip(
                        selected = founder.titleAr == preset,
                        onClick = { onUpdateFounder(founder.copy(titleAr = preset)) },
                        label = { Text(preset, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("founder_title_$idx"),
                    )
                }
            }

            Text("لون البشرة", style = MaterialTheme.typography.labelLarge, color = palette.ink)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FounderSkinTone.entries.forEach { tone ->
                    FilterChip(
                        selected = founder.skinTone == tone,
                        onClick = { onUpdateFounder(founder.copy(skinTone = tone)) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color(tone.skinHex))
                                    .border(1.dp, palette.ink, CircleShape),
                            )
                        },
                        label = { Text(tone.labelAr, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("founder_skin_${tone.name.lowercase()}"),
                    )
                }
            }

            Text("الزي التنفيذي", style = MaterialTheme.typography.labelLarge, color = palette.ink)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FounderAttire.entries.forEach { attire ->
                    FilterChip(
                        selected = founder.attire == attire,
                        onClick = { onUpdateFounder(founder.copy(attire = attire)) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color(attire.primaryHex))
                                    .border(1.dp, Color(attire.trimHex), CircleShape),
                            )
                        },
                        label = { Text(attire.labelAr, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("founder_attire_${attire.name.lowercase()}"),
                    )
                }
            }

            Text("الإكسسوارات", style = MaterialTheme.typography.labelLarge, color = palette.ink)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FounderAccessory.entries.forEach { acc ->
                    FilterChip(
                        selected = founder.accessory == acc,
                        onClick = { onUpdateFounder(founder.copy(accessory = acc)) },
                        label = { Text(acc.labelAr, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("founder_acc_${acc.name.lowercase()}"),
                    )
                }
            }

            Text("إطار الهالة", style = MaterialTheme.typography.labelLarge, color = palette.ink)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FounderAura.entries.forEach { aura ->
                    FilterChip(
                        selected = founder.aura == aura,
                        onClick = { onUpdateFounder(founder.copy(aura = aura)) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color(aura.bgHex))
                                    .border(1.5.dp, Color(aura.ringHex), CircleShape),
                            )
                        },
                        label = { Text(aura.labelAr, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("founder_aura_${aura.name.lowercase()}"),
                    )
                }
            }

            Text(TagAr.FOUNDER_TRAIT_LABEL, style = MaterialTheme.typography.labelLarge, color = palette.ink)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FounderTrait.entries.forEach { trait ->
                    val selected = founder.trait == trait
                    Surface(
                        onClick = { onUpdateFounder(founder.copy(trait = trait)) },
                        color = if (selected) palette.steelHeader else palette.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.5.dp, if (selected) palette.goldGlow else palette.goldTrim.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("founder_trait_${trait.name.lowercase()}"),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(
                                text = trait.labelAr,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) palette.goldGlow else palette.ink,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = trait.benefitAr,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) palette.onSteel else palette.inkMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OfficeThemeAndUpgradesCard(
    run: RunState,
    office: HqOfficeCustomization,
    onSelectOfficeTheme: (OfficeTheme) -> Unit,
    onSelectOfficeDecorStyle: (OfficeDecorStyle) -> Unit,
    onSelectOfficeLighting: (OfficeLightingPreset) -> Unit,
    onInstallUpgrade: (String) -> Unit,
) {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("office_upgrades_panel"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = TagAr.HQ_OFFICE_THEME_LABEL,
                style = MaterialTheme.typography.titleMedium,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OfficeTheme.entries.forEach { theme ->
                    FilterChip(
                        selected = office.theme == theme,
                        onClick = { onSelectOfficeTheme(theme) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color(theme.floorHex))
                                    .border(1.5.dp, Color(theme.accentHex), CircleShape),
                            )
                        },
                        label = { Text(theme.labelAr, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("office_theme_${theme.name.lowercase()}"),
                    )
                }
            }

            Text(
                text = TagAr.HQ_DECOR_STYLE_LABEL,
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OfficeDecorStyle.entries.forEach { style ->
                    FilterChip(
                        selected = office.decorStyle == style,
                        onClick = { onSelectOfficeDecorStyle(style) },
                        label = { Text(style.labelAr, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("office_decor_${style.name.lowercase()}"),
                    )
                }
            }
            Text(
                text = office.decorStyle.detailAr,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
            )

            Text(
                text = TagAr.HQ_LIGHTING_PRESET_LABEL,
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OfficeLightingPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = office.lightingPreset == preset,
                        onClick = { onSelectOfficeLighting(preset) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.beamHex))
                                    .border(1.dp, Color(preset.glowHex), CircleShape),
                            )
                        },
                        label = { Text(preset.labelAr, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("office_lighting_${preset.name.lowercase()}"),
                    )
                }
            }

            Text(
                text = TagAr.HQ_UPGRADES_TITLE,
                style = MaterialTheme.typography.titleMedium,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
            )

            CustomizationData.officeUpgrades.forEach { spec ->
                val isInstalled = spec.id in office.installedUpgrades
                val chapterUnlocked = CustomizationData.chapterRank(run.chapter) >= CustomizationData.chapterRank(spec.requiredChapter)
                val canInstall = SimEngine.canInstallOfficeUpgrade(run, spec.id)

                Surface(
                    color = if (isInstalled) palette.surfaceVariant else palette.background,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.5.dp,
                        when {
                            isInstalled -> palette.teal
                            canInstall -> palette.goldTrim
                            else -> palette.hairline
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("office_upgrade_${spec.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = spec.titleAr,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.ink,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                color = palette.steelHeader,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, palette.goldTrim),
                            ) {
                                Text(
                                    text = spec.requiredChapter.titleAr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.goldGlow,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = spec.descriptionAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                        )
                        Text(
                            text = spec.benefitAr,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.teal,
                            fontWeight = FontWeight.SemiBold,
                        )
                        when {
                            isInstalled -> {
                                Surface(
                                    color = palette.teal,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.goldTrim),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("upgrade_installed_${spec.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = palette.onPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text(
                                            text = TagAr.HQ_UPGRADE_INSTALLED_BADGE,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.onPrimary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                            !chapterUnlocked -> {
                                Surface(
                                    color = palette.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.hairline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("upgrade_locked_${spec.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Filled.Lock, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text(
                                            text = "${TagAr.HQ_UPGRADE_LOCKED_PREFIX} ${spec.requiredChapter.titleAr}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.inkMuted,
                                        )
                                    }
                                }
                            }
                            else -> {
                                Button(
                                    onClick = { onInstallUpgrade(spec.id) },
                                    enabled = canInstall,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.steelHeader,
                                        contentColor = palette.onSteel,
                                    ),
                                    border = BorderStroke(1.2.dp, palette.goldTrim),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("install_upgrade_${spec.id}"),
                                ) {
                                    Text(
                                        text = "${TagAr.HQ_UPGRADE_INSTALL_CTA} • ${TagAr.formatCurrencyAr(spec.costCash)}",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
