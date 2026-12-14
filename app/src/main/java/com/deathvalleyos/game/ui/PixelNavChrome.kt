package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.CommandSurfaceMode
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun ModernAgeBottomMedallionsBar(
    uiState: GameUiState,
    isWide: Boolean,
    onSelectDestination: (AppDestination) -> Unit,
    onToggleHub: () -> Unit,
    onToggleMap: () -> Unit,
    onStepAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("bottom_nav_bar"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GoldMedallionButton(
                icon = Icons.Filled.Menu,
                label = TagAr.NAV_MORE,
                selected = uiState.activeDestination == AppDestination.SETTINGS,
                onClick = { onSelectDestination(AppDestination.SETTINGS) },
                modifier = Modifier.testTag("nav_more"),
            )
            GoldMedallionButton(
                icon = Icons.Filled.Apps,
                label = TagAr.ACTION_OPEN_HUB,
                selected = uiState.activeDestination == AppDestination.COMMAND &&
                    uiState.commandSurfaceMode == CommandSurfaceMode.DEPARTMENT_HUB,
                onClick = onToggleHub,
                modifier = Modifier.testTag("nav_departments"),
            )
            GoldMedallionButton(
                icon = Icons.Filled.AccountBalance,
                label = TagAr.NAV_COMPANY,
                selected = uiState.activeDestination == AppDestination.COMPANY,
                onClick = { onSelectDestination(AppDestination.COMPANY) },
                modifier = Modifier.testTag("nav_company"),
            )
            GoldMedallionButton(
                icon = Icons.Filled.Groups,
                label = TagAr.NAV_TEAM,
                selected = uiState.activeDestination == AppDestination.TEAM,
                onClick = { onSelectDestination(AppDestination.TEAM) },
                modifier = Modifier.testTag("nav_team"),
            )
            if (isWide) {
                GoldMedallionButton(
                    icon = Icons.Filled.History,
                    label = TagAr.NAV_TIMELINE,
                    selected = uiState.activeDestination == AppDestination.TIMELINE,
                    onClick = { onSelectDestination(AppDestination.TIMELINE) },
                    modifier = Modifier.testTag("nav_timeline"),
                )
            }
            GoldMedallionButton(
                icon = Icons.Filled.Dashboard,
                label = TagAr.NAV_COMMAND,
                selected = uiState.activeDestination == AppDestination.COMMAND &&
                    uiState.commandSurfaceMode == CommandSurfaceMode.ACTIVE_BEAT,
                onClick = { onSelectDestination(AppDestination.COMMAND) },
                modifier = Modifier.testTag("nav_command"),
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isWide) {
                Surface(
                    color = palette.steelHeader.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.5.dp, palette.goldTrim),
                ) {
                    Text(
                        text = TagAr.formatMonthAr(run.month, BalanceConfig.FULL_CAMPAIGN_MONTHS),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onSteel,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
            GoldMedallionButton(
                icon = Icons.Filled.Public,
                label = TagAr.ACTION_TOGGLE_MAP,
                selected = uiState.activeDestination == AppDestination.COMMAND &&
                    uiState.commandSurfaceMode == CommandSurfaceMode.MAP_ONLY,
                onClick = onToggleMap,
                modifier = Modifier.testTag("toggle_map_button"),
            )
            GoldMedallionButton(
                icon = Icons.Filled.PlayArrow,
                label = TagAr.ACTION_STEP_MONTH,
                selected = false,
                highlightPrimary = true,
                onClick = onStepAction,
                modifier = Modifier.testTag("action_step_medallion"),
            )
        }
    }
}

@Composable
fun GoldMedallionButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlightPrimary: Boolean = false,
) {
    val palette = LocalDvosPalette.current
    val fillBrush = when {
        highlightPrimary -> Brush.verticalGradient(listOf(palette.goldGlow, palette.goldTrim))
        selected -> Brush.verticalGradient(listOf(palette.steelHeaderLight, palette.steelHeader))
        else -> Brush.verticalGradient(listOf(palette.surface, palette.surfaceVariant))
    }
    val iconTint = when {
        highlightPrimary -> palette.onGold
        selected -> palette.goldGlow
        else -> palette.steelHeader
    }
    val ringColor = if (selected || highlightPrimary) palette.goldGlow else palette.goldTrim
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(shape)
            .background(brush = fillBrush, shape = shape)
            .border(width = if (selected) 2.5.dp else 1.5.dp, color = ringColor, shape = shape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun FramedParchmentWindow(
    titleAr: String,
    onShowMap: () -> Unit,
    bottomTabsContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    bodyContent: @Composable () -> Unit,
) {
    val palette = LocalDvosPalette.current
    Surface(
        color = palette.surface.copy(alpha = 0.97f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.2.dp, palette.goldTrim.copy(alpha = 0.65f)),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxSize()
            .testTag("parchment_modal_window"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.steelHeader)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(palette.teal),
                    )
                    Icon(
                        imageVector = Icons.Filled.Business,
                        contentDescription = null,
                        tint = palette.goldGlow,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = titleAr,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.onSteel,
                        fontWeight = FontWeight.Bold,
                    )
                }
                IconButton(
                    onClick = onShowMap,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("window_show_map_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = TagAr.ACTION_TOGGLE_MAP,
                        tint = palette.goldGlow,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(palette.goldTrim, palette.teal, palette.goldTrim.copy(alpha = 0.35f)),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                bodyContent()
            }
            bottomTabsContent()
        }
    }
}
