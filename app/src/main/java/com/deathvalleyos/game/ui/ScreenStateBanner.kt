package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

/**
 * Explicit 8-state card renderer (AC11 & Section 12.1) usable on every screen and in the state strip.
 */
@Composable
fun ScreenStateCard(
    state: ScreenState,
    customErrorMessage: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val (title, body, icon) = when (state) {
        ScreenState.FIRST_RUN -> Triple(TagAr.STATE_FIRST_RUN_TITLE, TagAr.STATE_FIRST_RUN_BODY, Icons.Filled.RocketLaunch)
        ScreenState.LOADING -> Triple(state.labelAr, TagAr.STATE_LOADING, Icons.Filled.HourglassTop)
        ScreenState.EMPTY -> Triple(TagAr.STATE_EMPTY_TITLE, TagAr.STATE_EMPTY_BODY, Icons.Filled.Info)
        ScreenState.PARTIAL -> Triple(TagAr.STATE_PARTIAL_TITLE, TagAr.STATE_PARTIAL_BODY, Icons.Filled.Info)
        ScreenState.ERROR -> Triple(
            TagAr.STATE_ERROR_TITLE,
            customErrorMessage ?: TagAr.STATE_ERROR_BODY,
            Icons.Filled.ErrorOutline,
        )
        ScreenState.OFFLINE -> Triple(TagAr.STATE_OFFLINE_TITLE, TagAr.STATE_OFFLINE_BODY, Icons.Filled.CloudOff)
        ScreenState.SUCCESS -> Triple(TagAr.STATE_SUCCESS_TITLE, TagAr.STATE_SUCCESS_BODY, Icons.Filled.CheckCircle)
        ScreenState.DISABLED -> Triple(TagAr.STATE_DISABLED_TITLE, TagAr.STATE_DISABLED_BODY, Icons.Filled.Lock)
    }

    val accent = when (state) {
        ScreenState.ERROR -> palette.terracotta
        ScreenState.PARTIAL, ScreenState.OFFLINE -> palette.amber
        ScreenState.SUCCESS, ScreenState.FIRST_RUN -> palette.teal
        ScreenState.LOADING, ScreenState.EMPTY, ScreenState.DISABLED -> palette.inkMuted
    }

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, if (state == ScreenState.ERROR) palette.terracotta else palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("screen_state_${state.name.lowercase()}"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            androidx.compose.foundation.layout.Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state == ScreenState.LOADING) {
                    CircularProgressIndicator(
                        color = palette.primary,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink,
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
            )
            when (state) {
                ScreenState.FIRST_RUN -> if (onPrimaryAction != null) {
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onPrimaryAction,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                        border = BorderStroke(1.dp, palette.goldTrim),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("start_first_run_button"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("  ${TagAr.STATE_FIRST_RUN_CTA}", style = MaterialTheme.typography.labelLarge)
                    }
                }
                ScreenState.ERROR -> if (onPrimaryAction != null) {
                    OutlinedButton(
                        onClick = onPrimaryAction,
                        border = BorderStroke(1.dp, palette.terracotta),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("retry_error_button"),
                    ) {
                        Text(TagAr.STATE_ERROR_CTA, style = MaterialTheme.typography.labelLarge)
                    }
                }
                else -> Unit
            }
        }
    }
}
