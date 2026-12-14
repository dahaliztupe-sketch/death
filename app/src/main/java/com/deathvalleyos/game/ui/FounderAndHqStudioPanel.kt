package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.Chapter
import com.deathvalleyos.game.sim.CustomizationData
import com.deathvalleyos.game.sim.FounderCustomization
import com.deathvalleyos.game.sim.OfficeDecorStyle
import com.deathvalleyos.game.sim.OfficeLightingPreset
import com.deathvalleyos.game.sim.OfficeTheme
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.office.PixelFounderPortraitCanvas
import com.deathvalleyos.game.ui.office.PixelOfficeCanvas
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HqStudioScreen(
    uiState: GameUiState,
    isWide: Boolean,
    onUpdateFounder: (FounderCustomization) -> Unit,
    onSelectOfficeTheme: (OfficeTheme) -> Unit,
    onSelectOfficeDecorStyle: (OfficeDecorStyle) -> Unit,
    onSelectOfficeLighting: (OfficeLightingPreset) -> Unit,
    onInstallUpgrade: (String) -> Unit,
    onBackToCompany: () -> Unit,
    onRetryError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val screenState = uiState.tabStates[AppDestination.HQ_STUDIO] ?: ScreenState.SUCCESS
    val founder = run.founderCustomization
    val office = run.officeCustomization
    val world = run.toWorldViewState()

    var previewChapter by remember(run.chapter) { mutableStateOf(run.chapter) }
    var draftName by remember(run.founderCustomization.displayNameAr) {
        mutableStateOf(run.founderCustomization.displayNameAr)
    }

    LaunchedEffect(run.chapter) {
        previewChapter = run.chapter
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("hq_studio_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Apartment,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = TagAr.HQ_STUDIO_TITLE,
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.ink,
                )
                Text(
                    text = TagAr.HQ_STUDIO_SUBTITLE,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )
            }
        }

        if (screenState == ScreenState.ERROR || screenState == ScreenState.DISABLED) {
            ScreenStateCard(
                state = screenState,
                customErrorMessage = uiState.storageErrorMessageAr,
                onPrimaryAction = if (screenState == ScreenState.ERROR) onRetryError else null,
            )
            return
        }

        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hq_evolution_preview_card"),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PixelFounderPortraitCanvas(
                        customization = founder,
                        tier = world.founderTier,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("founder_studio_avatar"),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = founder.displayNameAr,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = founder.titleAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${TagAr.FOUNDER_TRAIT_LABEL}: ${founder.trait.labelAr}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.amber,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "الرصيد: ${TagAr.formatCurrencyAr(run.cash)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.teal,
                        )
                    }
                }

                Text(
                    text = TagAr.HQ_OFFICE_EVOLUTION_TITLE,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Chapter.entries.forEach { ch ->
                        val isCurrentRun = ch == run.chapter
                        val label = if (isCurrentRun) "${ch.titleAr} (الحالي)" else ch.titleAr
                        FilterChip(
                            selected = previewChapter == ch,
                            onClick = { previewChapter = ch },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("hq_preview_chapter_${ch.name.lowercase()}"),
                        )
                    }
                }

                val previewLighting = CustomizationData.lightingProfileFor(previewChapter, office.lightingPreset)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isWide) 186.dp else 166.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.5.dp, palette.goldTrim, RoundedCornerShape(10.dp))
                        .testTag("hq_diorama_canvas"),
                ) {
                    PixelOfficeCanvas(
                        runState = run,
                        previewChapter = previewChapter,
                        themeMode = uiState.settings.themeMode,
                        reducedMotion = uiState.settings.reducedMotion,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        color = palette.steelHeader.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, palette.goldTrim),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                    ) {
                        Text(
                            text = CustomizationData.chapterOfficeStageTitleAr(previewChapter),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.goldGlow,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Surface(
                        color = palette.steelHeader.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, Color(previewLighting.primaryBeamHex)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .testTag("hq_lighting_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LightMode,
                                contentDescription = null,
                                tint = Color(previewLighting.primaryBeamHex),
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = previewLighting.titleAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onSteel,
                            )
                        }
                    }
                }

                Text(
                    text = "${CustomizationData.chapterOfficeDescriptionAr(previewChapter)} • ${previewLighting.atmosphereDescAr}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )
            }
        }

        FounderCustomizationCard(
            founder = founder,
            draftName = draftName,
            onDraftNameChange = { draftName = it },
            onUpdateFounder = onUpdateFounder,
        )

        OfficeThemeAndUpgradesCard(
            run = run,
            office = office,
            onSelectOfficeTheme = onSelectOfficeTheme,
            onSelectOfficeDecorStyle = onSelectOfficeDecorStyle,
            onSelectOfficeLighting = onSelectOfficeLighting,
            onInstallUpgrade = onInstallUpgrade,
        )

        OutlinedButton(
            onClick = onBackToCompany,
            border = BorderStroke(1.2.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("hq_back_company_button"),
        ) {
            Text(TagAr.NAV_COMPANY, style = MaterialTheme.typography.labelLarge)
        }
    }
}
