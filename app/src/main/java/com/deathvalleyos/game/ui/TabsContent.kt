package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.BuildConfig
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.HistoryMark
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.GameAudioAndHaptics
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette
import com.deathvalleyos.game.ui.theme.ThemeMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreAndSettingsScreen(
    uiState: GameUiState,
    onSelectSubDestination: (AppDestination) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onSetReducedMotion: (Boolean) -> Unit,
    onSetSoundMuted: (Boolean) -> Unit,
    onSetSfxDecisions: (Boolean) -> Unit,
    onSetSfxEvents: (Boolean) -> Unit,
    onSetSfxNotifications: (Boolean) -> Unit,
    onPreviewCue: (GameAudioAndHaptics.Cue) -> Unit,
    onExportLog: () -> Unit,
    onPreviewScreenState: (AppDestination, ScreenState) -> Unit,
    onNewRun: () -> Unit,
    modifier: Modifier = Modifier,
    onSetAutoPauseOnEscalation: (Boolean) -> Unit = {},
    onReplayTutorial: () -> Unit = {},
    onSignOut: () -> Unit = {},
) {
    val palette = LocalDvosPalette.current
    val settings = uiState.settings

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("more_settings_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(TagAr.NAV_SETTINGS, style = MaterialTheme.typography.headlineSmall, color = palette.ink)

        ScreenStateCard(state = ScreenState.OFFLINE)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.TIMELINE) },
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_timeline_tab"),
            ) {
                Text(TagAr.NAV_TIMELINE, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.ARCHIVE) },
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_archive_tab"),
            ) {
                Text(TagAr.NAV_ARCHIVE, style = MaterialTheme.typography.labelLarge)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.ANALYTICS) },
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_analytics_tab"),
            ) {
                Text(TagAr.NAV_ANALYTICS, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.MISSIONS) },
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_missions_tab"),
            ) {
                Text(TagAr.NAV_MISSIONS, style = MaterialTheme.typography.labelLarge)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.HQ_STUDIO) },
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_hq_studio_tab"),
            ) {
                Text(TagAr.NAV_HQ_STUDIO, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.BOARDROOM) },
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_boardroom_tab"),
            ) {
                Text(TagAr.NAV_BOARDROOM, style = MaterialTheme.typography.labelLarge)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.HALL_OF_FAME) },
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_hall_of_fame_tab"),
            ) {
                Text(TagAr.NAV_HALL_OF_FAME, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.CONTRACTS_GEAR) },
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_contracts_gear_tab"),
            ) {
                Text(TagAr.NAV_CONTRACTS_GEAR, style = MaterialTheme.typography.labelLarge)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.CAMPAIGN_SETUP) },
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_campaign_setup_tab"),
            ) {
                Text(TagAr.NAV_CAMPAIGN_SETUP, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.GUIDE) },
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_guide_tab"),
            ) {
                Text(TagAr.NAV_GUIDE, style = MaterialTheme.typography.labelLarge)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.SAVE_SLOTS) },
                border = BorderStroke(1.2.dp, palette.goldGlow),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_save_slots_tab"),
            ) {
                Text(TagAr.NAV_SAVE_SLOTS, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.CAREER_PROFILE) },
                border = BorderStroke(1.2.dp, palette.goldGlow),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_career_profile_tab"),
            ) {
                Text(TagAr.NAV_CAREER_PROFILE, style = MaterialTheme.typography.labelLarge)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSelectSubDestination(AppDestination.LEADERBOARD) },
                border = BorderStroke(1.2.dp, palette.teal),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_leaderboard_tab"),
            ) {
                Text(TagAr.NAV_LEADERBOARD, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onReplayTutorial,
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_replay_tutorial_button"),
            ) {
                Text(TagAr.TUTORIAL_REPLAY_CTA, style = MaterialTheme.typography.labelMedium)
            }
        }
        OutlinedButton(
            onClick = onSignOut,
            border = BorderStroke(1.2.dp, palette.terracotta),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_sign_out_button"),
        ) {
            Text(TagAr.AUTH_SIGN_OUT_CTA, style = MaterialTheme.typography.labelLarge, color = palette.terracotta)
        }

        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingToggleRow(
                    title = TagAr.SETTINGS_THEME_CHARCOAL,
                    checked = settings.themeMode == ThemeMode.CHARCOAL,
                    onCheckedChange = { onSetTheme(if (it) ThemeMode.CHARCOAL else ThemeMode.DAYLIGHT) },
                    tag = "toggle_theme",
                )
                SettingToggleRow(
                    title = TagAr.SETTINGS_REDUCED_MOTION,
                    checked = settings.reducedMotion,
                    onCheckedChange = onSetReducedMotion,
                    tag = "toggle_reduced_motion",
                )
                SettingToggleRow(
                    title = TagAr.SETTINGS_SOUND_MUTE,
                    checked = settings.soundMuted,
                    onCheckedChange = onSetSoundMuted,
                    tag = "toggle_sound_mute",
                )
                SettingToggleRow(
                    title = TagAr.SETTINGS_SFX_DECISIONS,
                    checked = settings.sfxDecisionsEnabled,
                    onCheckedChange = onSetSfxDecisions,
                    tag = "toggle_sfx_decisions",
                )
                SettingToggleRow(
                    title = TagAr.SETTINGS_SFX_EVENTS,
                    checked = settings.sfxEventsEnabled,
                    onCheckedChange = onSetSfxEvents,
                    tag = "toggle_sfx_events",
                )
                SettingToggleRow(
                    title = TagAr.SETTINGS_SFX_NOTIFICATIONS,
                    checked = settings.sfxNotificationsEnabled,
                    onCheckedChange = onSetSfxNotifications,
                    tag = "toggle_sfx_notifications",
                )
                SettingToggleRow(
                    title = TagAr.SETTINGS_AUTO_PAUSE_ESCALATION,
                    checked = settings.autoPauseOnEscalation,
                    onCheckedChange = onSetAutoPauseOnEscalation,
                    tag = "toggle_auto_pause_escalation",
                )

                Text(
                    text = TagAr.SETTINGS_SFX_PREVIEW_TITLE,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(
                        onClick = { onPreviewCue(GameAudioAndHaptics.Cue.DECISION_CALM) },
                        border = BorderStroke(1.dp, palette.goldTrim),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sfx_preview_decision"),
                    ) {
                        Text(TagAr.SETTINGS_SFX_PREVIEW_DECISION, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onPreviewCue(GameAudioAndHaptics.Cue.EVENT_EXPANSION) },
                        border = BorderStroke(1.dp, palette.goldTrim),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sfx_preview_event"),
                    ) {
                        Text(TagAr.SETTINGS_SFX_PREVIEW_EVENT, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onPreviewCue(GameAudioAndHaptics.Cue.NOTIFICATION_MESSAGE) },
                        border = BorderStroke(1.dp, palette.goldTrim),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sfx_preview_notification"),
                    ) {
                        Text(TagAr.SETTINGS_SFX_PREVIEW_NOTIFICATION, style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (uiState.sfxNoticeAr != null) {
                    Text(
                        text = uiState.sfxNoticeAr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.terracotta,
                        modifier = Modifier.testTag("sfx_muted_notice"),
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onExportLog,
                colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_log_button"),
            ) {
                Text(TagAr.SETTINGS_EXPORT_LOG, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onNewRun,
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("reset_run_button"),
            ) {
                Text("جولة جديدة", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (uiState.exportedSessionLog != null) {
            Surface(
                color = palette.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "تم تجهيز سجل الجلسة محلياً (${TagAr.bidiIsolate(uiState.exportedSessionLog.length.toString())} حرفاً) دون أي إرسال شبكي.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.ink,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }

        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier.fillMaxWidth().testTag("playtest_sheet"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(TagAr.PLAYTEST_SHEET_TITLE, style = MaterialTheme.typography.titleMedium, color = palette.ink, fontWeight = FontWeight.Bold)
                val questions = listOf(
                    "${TagAr.bidiIsolate("1.")} هل فهمت قاعدة اللعب الأساسية خلال أول ${TagAr.bidiIsolate("30")} ثانية دون قراءة دليل؟",
                    "${TagAr.bidiIsolate("2.")} ${TagAr.PLAYTEST_Q2_HELPDESK}",
                    "${TagAr.bidiIsolate("3.")} قبل انتهاء الجولة أو الخسارة، هل توقّعت سبب الخطر قبل حدوثه بثلاثة أشهر؟",
                    "${TagAr.bidiIsolate("4.")} هل بدت النصوص العربية والأرقام واضحة في ضوء النهار على شاشة ${TagAr.bidiIsolate("360")} بكسل؟",
                    "${TagAr.bidiIsolate("5.")} هل تذكر قراراً واحداً ترويه عن شخصيات الشركة بعد انتهاء الفصل الأول؟",
                )
                questions.forEach { q ->
                    Text(q, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                }
            }
        }

        if (BuildConfig.DEBUG) {
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth().testTag("qa_state_inspector"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("معاينة حالات الشاشة الثماني (لشاشة القيادة)", style = MaterialTheme.typography.titleSmall, color = palette.ink, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ScreenState.entries.forEach { state ->
                            FilterChip(
                                selected = uiState.tabStates[AppDestination.COMMAND] == state,
                                onClick = { onPreviewScreenState(AppDestination.COMMAND, state) },
                                label = { Text(state.labelAr, style = MaterialTheme.typography.labelMedium) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    val palette = LocalDvosPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.ink,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
        )
    }
    HorizontalDivider(color = palette.hairline.copy(alpha = 0.5f))
}

@Composable
internal fun InfoPair(label: String, value: String) {
    val palette = LocalDvosPalette.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
        Text(value, style = MaterialTheme.typography.titleSmall, color = palette.ink, fontWeight = FontWeight.SemiBold)
    }
}

internal fun historyMarkLabel(mark: HistoryMark): String = when (mark) {
    HistoryMark.EMPTY_CHAIR -> "مقعد شاغر بعد توتر الفريق"
    HistoryMark.FRAMED_MILESTONE -> "شهادة إنجاز معلّقة على الجدار"
    HistoryMark.RIVAL_BILLBOARD -> "لوحة المنافِسة مدار المقابلة للنافذة"
    HistoryMark.COFFEE_CLUTTER -> "أكواب قهوة متراكمة من ليالي السهر"
    HistoryMark.SERVER_PATCH -> "وحدة خادم منظَّمة بعد إصلاح الدين التقني"
}
