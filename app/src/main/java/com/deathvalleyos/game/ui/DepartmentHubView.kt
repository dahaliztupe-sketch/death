package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.R
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.HallOfFameData
import com.deathvalleyos.game.sim.MissionsData
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.CommandSurfaceMode
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

private data class DepartmentTileItem(
    val tag: String,
    val titleAr: String,
    val badgeAr: String,
    val icon: ImageVector,
    val accent: Color,
    val artRes: Int?,
    val onClick: () -> Unit,
)

@Composable
fun DepartmentHubView(
    uiState: GameUiState,
    isWide: Boolean,
    onOpenDecision: () -> Unit,
    onSelectDestination: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val columns = if (isWide) 4 else 2
    val hallSummary = HallOfFameData.buildHallOfFameSummary(run, uiState.archive)

    val items = listOf(
        DepartmentTileItem(
            tag = "dept_tile_decision",
            titleAr = TagAr.DEPT_DECISION,
            badgeAr = TagAr.formatMonthAr(run.month, BalanceConfig.FULL_CAMPAIGN_MONTHS),
            icon = Icons.Filled.Gavel,
            accent = palette.primary,
            artRes = R.drawable.img_card_growth_1796562023566,
            onClick = onOpenDecision,
        ),
        DepartmentTileItem(
            tag = "dept_tile_treasury",
            titleAr = TagAr.DEPT_TREASURY,
            badgeAr = TagAr.formatCurrencyAr(run.cash).replace(" وحدة", ""),
            icon = Icons.Filled.AccountBalance,
            accent = palette.teal,
            artRes = R.drawable.img_card_stability_1796562024035,
            onClick = { onSelectDestination(AppDestination.COMPANY) },
        ),
        DepartmentTileItem(
            tag = "dept_tile_product",
            titleAr = TagAr.DEPT_PRODUCT,
            badgeAr = "سوق ${TagAr.bidiIsolate(run.productMarketFit.toString())} • دين ${TagAr.bidiIsolate(run.techDebt.toString())}",
            icon = Icons.Filled.Build,
            accent = palette.steelHeaderLight,
            artRes = R.drawable.img_card_stability_1796562024035,
            onClick = { onSelectDestination(AppDestination.PRODUCT_TECH) },
        ),
        DepartmentTileItem(
            tag = "dept_tile_team",
            titleAr = TagAr.DEPT_TEAM,
            badgeAr = "${TagAr.bidiIsolate(run.activeEmployees().size.toString())} موظف",
            icon = Icons.Filled.Groups,
            accent = palette.primary,
            artRes = R.drawable.img_founder_portrait_1796562023683,
            onClick = { onSelectDestination(AppDestination.TEAM) },
        ),
        DepartmentTileItem(
            tag = "dept_tile_market",
            titleAr = TagAr.DEPT_MARKET,
            badgeAr = "${TagAr.bidiIsolate(run.rivals.firstOrNull()?.marketShare?.toString() ?: "0")}%",
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            accent = palette.terracotta,
            artRes = R.drawable.img_card_crisis_1796562024637,
            onClick = { onSelectDestination(AppDestination.MARKET_RIVALS) },
        ),
        DepartmentTileItem(
            tag = "dept_tile_timeline",
            titleAr = TagAr.DEPT_TIMELINE,
            badgeAr = "${TagAr.bidiIsolate(run.decisionLog.size.toString())} قرار",
            icon = Icons.Filled.History,
            accent = palette.amber,
            artRes = null,
            onClick = { onSelectDestination(AppDestination.TIMELINE) },
        ),
        DepartmentTileItem(
            tag = "dept_tile_archive",
            titleAr = TagAr.DEPT_ARCHIVE,
            badgeAr = "${TagAr.bidiIsolate(uiState.archive.entries.size.toString())} جولة",
            icon = Icons.Filled.Archive,
            accent = palette.teal,
            artRes = null,
            onClick = { onSelectDestination(AppDestination.ARCHIVE) },
        ),
        DepartmentTileItem(
            tag = "dept_tile_analytics",
            titleAr = TagAr.NAV_ANALYTICS,
            badgeAr = "${TagAr.bidiIsolate(run.metricsHistory.size.toString())} شهر",
            icon = Icons.Filled.Timeline,
            accent = palette.primary,
            artRes = null,
            onClick = { onSelectDestination(AppDestination.ANALYTICS) },
        ),
        DepartmentTileItem(
            tag = "dept_tile_missions",
            titleAr = TagAr.NAV_MISSIONS,
            badgeAr = "${TagAr.bidiIsolate(run.claimedMissionIds.distinct().size.toString())}/${TagAr.bidiIsolate(MissionsData.allMissions.size.toString())}",
            icon = Icons.Filled.EmojiEvents,
            accent = palette.amber,
            artRes = null,
            onClick = { onSelectDestination(AppDestination.MISSIONS) },
        ),
        DepartmentTileItem(
            tag = "dept_tile_hq_studio",
            titleAr = TagAr.NAV_HQ_STUDIO,
            badgeAr = "${run.chapter.titleAr} (${TagAr.bidiIsolate(run.officeCustomization.installedUpgrades.size.toString())})",
            icon = Icons.Filled.Apartment,
            accent = palette.teal,
            artRes = null,
            onClick = { onSelectDestination(AppDestination.HQ_STUDIO) },
        ),
        DepartmentTileItem(
            tag = "dept_tile_boardroom",
            titleAr = TagAr.NAV_BOARDROOM,
            badgeAr = "ملكية ${TagAr.bidiIsolate("${100 - run.investorEquityPercent}%")}",
            icon = Icons.Filled.AccountBalance,
            accent = palette.primary,
            artRes = null,
            onClick = { onSelectDestination(AppDestination.BOARDROOM) },
        ),
        DepartmentTileItem(
            tag = "dept_tile_hall_of_fame",
            titleAr = TagAr.NAV_HALL_OF_FAME,
            badgeAr = "أوسمة ${TagAr.bidiIsolate(hallSummary.unlockedMedalIds.size.toString())}/${TagAr.bidiIsolate(HallOfFameData.allMedals.size.toString())}",
            icon = Icons.Filled.MilitaryTech,
            accent = palette.goldTrim,
            artRes = null,
            onClick = { onSelectDestination(AppDestination.HALL_OF_FAME) },
        ),
        DepartmentTileItem(
            tag = "dept_tile_contracts_gear",
            titleAr = TagAr.NAV_CONTRACTS_GEAR,
            badgeAr = "${TagAr.bidiIsolate(run.activeContracts.size.toString())} عقود • ${TagAr.bidiIsolate(run.installedSecurityGearIds.size.toString())} معدات",
            icon = Icons.Filled.Security,
            accent = palette.teal,
            artRes = null,
            onClick = { onSelectDestination(AppDestination.CONTRACTS_GEAR) },
        ),
        DepartmentTileItem(
            tag = "dept_tile_campaign_setup",
            titleAr = TagAr.NAV_CAMPAIGN_SETUP,
            badgeAr = run.difficulty.postureBadgeAr,
            icon = Icons.Filled.Tune,
            accent = palette.primary,
            artRes = null,
            onClick = { onSelectDestination(AppDestination.CAMPAIGN_SETUP) },
        ),
        DepartmentTileItem(
            tag = "dept_tile_guide",
            titleAr = TagAr.NAV_GUIDE,
            badgeAr = TagAr.GUIDE_OPEN_CTA,
            icon = Icons.AutoMirrored.Filled.MenuBook,
            accent = palette.teal,
            artRes = null,
            onClick = { onSelectDestination(AppDestination.GUIDE) },
        ),
        DepartmentTileItem(
            tag = "dept_tile_save_slots",
            titleAr = TagAr.NAV_SAVE_SLOTS,
            badgeAr = uiState.activeSlotId.replace("slot_", "خانة "),
            icon = Icons.Filled.Save,
            accent = palette.primary,
            artRes = null,
            onClick = { onSelectDestination(AppDestination.SAVE_SLOTS) },
        ),
        DepartmentTileItem(
            tag = "dept_tile_career_profile",
            titleAr = TagAr.NAV_CAREER_PROFILE,
            badgeAr = uiState.userProfile?.displayNameAr?.ifBlank { TagAr.NAV_CAREER_PROFILE } ?: TagAr.NAV_CAREER_PROFILE,
            icon = Icons.Filled.Person,
            accent = palette.teal,
            artRes = null,
            onClick = { onSelectDestination(AppDestination.CAREER_PROFILE) },
        ),
        DepartmentTileItem(
            tag = "dept_tile_leaderboard",
            titleAr = TagAr.NAV_LEADERBOARD,
            badgeAr = TagAr.bidiIsolate((uiState.userProfile?.bestCampaignScore ?: 0L).toString()),
            icon = Icons.Filled.EmojiEvents,
            accent = palette.goldTrim,
            artRes = null,
            onClick = { onSelectDestination(AppDestination.LEADERBOARD) },
        ),
        DepartmentTileItem(
            tag = "dept_tile_settings",
            titleAr = TagAr.DEPT_SETTINGS,
            badgeAr = TagAr.NAV_SETTINGS,
            icon = Icons.Filled.Settings,
            accent = palette.steelHeader,
            artRes = null,
            onClick = { onSelectDestination(AppDestination.SETTINGS) },
        ),
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("department_hub_grid"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = TagAr.HUB_TITLE,
            style = MaterialTheme.typography.titleMedium,
            color = palette.ink,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = TagAr.HUB_SUBTITLE,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.inkMuted,
        )

        items.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { item ->
                    DepartmentTileCard(
                        item = item,
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DepartmentTileCard(
    item: DepartmentTileItem,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            onClick = item.onClick,
            color = palette.surfaceVariant,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(2.dp, palette.steelHeader),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 84.dp)
                .border(1.dp, palette.goldTrim, RoundedCornerShape(10.dp))
                .testTag(item.tag),
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (item.artRes != null) {
                    Image(
                        painter = painterResource(id = item.artRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.24f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp),
                    )
                }
                Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.surface.copy(alpha = 0.92f))
                            .border(1.5.dp, palette.goldTrim, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.titleAr,
                            tint = item.accent,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Text(
                        text = item.badgeAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Text(
            text = item.titleAr,
            style = MaterialTheme.typography.labelMedium,
            color = palette.ink,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ModalQuickSwitchBar(
    uiState: GameUiState,
    onOpenDecision: () -> Unit,
    onOpenHub: () -> Unit,
    onSelectDestination: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val tabs = listOf(
        Triple(TagAr.NAV_COMMAND, Icons.Filled.Dashboard, uiState.activeDestination == AppDestination.COMMAND && uiState.commandSurfaceMode == CommandSurfaceMode.ACTIVE_BEAT) to onOpenDecision,
        Triple(TagAr.ACTION_OPEN_HUB, Icons.Filled.Gavel, uiState.activeDestination == AppDestination.COMMAND && uiState.commandSurfaceMode == CommandSurfaceMode.DEPARTMENT_HUB) to onOpenHub,
        Triple(TagAr.NAV_COMPANY, Icons.Filled.AccountBalance, uiState.activeDestination == AppDestination.COMPANY) to { onSelectDestination(AppDestination.COMPANY) },
        Triple(TagAr.NAV_TEAM, Icons.Filled.Groups, uiState.activeDestination == AppDestination.TEAM) to { onSelectDestination(AppDestination.TEAM) },
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.steelHeader)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("modal_quick_tabs"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        tabs.forEach { (meta, action) ->
            val (label, icon, selected) = meta
            Surface(
                onClick = action,
                color = if (selected) palette.surface else palette.steelHeaderLight,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (selected) palette.goldGlow else palette.goldTrim.copy(alpha = 0.6f)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected) palette.steelHeader else palette.goldGlow,
                        modifier = Modifier.size(16.dp),
                    )
                    // Four tabs share the width, so a single line ellipsised the Arabic labels as
                    // soon as the user raised the font size. Two lines fit inside the 48dp target.
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) palette.ink else palette.onSteel,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
