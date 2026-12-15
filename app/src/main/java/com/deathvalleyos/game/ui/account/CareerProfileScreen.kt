package com.deathvalleyos.game.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.cloud.FounderEmblem
import com.deathvalleyos.game.cloud.FounderSpecialization
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.CareerAchievementsCatalog
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareerProfileScreen(
    uiState: GameUiState,
    isWide: Boolean,
    onUpdateProfileMetadata: (String, String, FounderEmblem, FounderSpecialization) -> Unit,
    onOpenSaveSlots: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onReplayTutorial: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val profile = uiState.userProfile
    val emblem = FounderEmblem.fromId(profile?.emblemId)
    val spec = FounderSpecialization.fromId(profile?.specializationId)

    var isEditing by remember { mutableStateOf(false) }
    var editName by remember(profile?.displayNameAr) { mutableStateOf(profile?.displayNameAr.orEmpty()) }
    var editCompany by remember(profile?.companyNameAr) { mutableStateOf(profile?.companyNameAr.orEmpty()) }
    var editEmblem by remember(profile?.emblemId) { mutableStateOf(emblem) }
    var editSpec by remember(profile?.specializationId) { mutableStateOf(spec) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("career_profile_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = TagAr.CAREER_PROFILE_TITLE,
            style = MaterialTheme.typography.headlineSmall,
            color = palette.ink,
        )

        if (profile != null) {
            Surface(
                color = palette.steelHeader,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(2.dp, palette.goldGlow),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("career_profile_header_card"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = palette.steelHeaderLight,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, palette.goldGlow),
                            modifier = Modifier.size(54.dp),
                        ) {
                            Icon(
                                imageVector = emblemIcon(emblem),
                                contentDescription = emblem.labelAr,
                                tint = palette.goldGlow,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = profile.displayNameAr,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.onSteel,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${profile.companyNameAr} • ${spec.titleAr}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.goldGlow,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    val kpis = listOf(
                        "التذاكر المنجزة" to TagAr.bidiIsolate(profile.totalTicketsSolved.toString()),
                        "الحملات المكتملة" to TagAr.bidiIsolate(profile.totalCampaignsCompleted.toString()),
                        "أعلى نتيجة إرث" to TagAr.bidiIsolate(profile.bestCampaignScore.toString()),
                        "أبعد موجة صمود" to TagAr.bidiIsolate(profile.bestEndlessWave.toString()),
                    )
                    val cols = if (isWide) 4 else 2
                    kpis.chunked(cols).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { (label, valueText) ->
                                Surface(
                                    color = palette.steelHeaderLight,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, palette.goldTrim.copy(alpha = 0.7f)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.onSteel.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = valueText,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.goldGlow,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { isEditing = !isEditing },
                            border = BorderStroke(1.2.dp, palette.goldGlow),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("edit_profile_button"),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, tint = palette.goldGlow, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(TagAr.CAREER_PROFILE_EDIT_CTA, style = MaterialTheme.typography.labelLarge, color = palette.onSteel)
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            border = BorderStroke(1.2.dp, palette.terracotta),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = palette.terracotta, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(TagAr.AUTH_SIGN_OUT_CTA, style = MaterialTheme.typography.labelLarge, color = palette.terracotta)
                        }
                    }
                }
            }
        }

        if (isEditing && profile != null) {
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldGlow),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_profile_form"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { if (it.length <= 40) editName = it },
                        singleLine = true,
                        label = { Text(TagAr.ONBOARDING_DISPLAY_NAME_LABEL) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_display_name_input"),
                    )
                    OutlinedTextField(
                        value = editCompany,
                        onValueChange = { if (it.length <= 50) editCompany = it },
                        singleLine = true,
                        label = { Text(TagAr.ONBOARDING_COMPANY_NAME_LABEL) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_company_name_input"),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FounderEmblem.entries.forEach { item ->
                            FilterChip(
                                selected = editEmblem == item,
                                onClick = { editEmblem = item },
                                label = { Text(item.labelAr, style = MaterialTheme.typography.labelMedium) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FounderSpecialization.entries.forEach { item ->
                            FilterChip(
                                selected = editSpec == item,
                                onClick = { editSpec = item },
                                label = { Text(item.titleAr, style = MaterialTheme.typography.labelMedium) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                    Button(
                        onClick = {
                            onUpdateProfileMetadata(editName, editCompany, editEmblem, editSpec)
                            isEditing = false
                        },
                        enabled = editName.trim().length >= 2 && editCompany.trim().length >= 2,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.steelHeader,
                            contentColor = palette.onSteel,
                        ),
                        border = BorderStroke(1.2.dp, palette.goldGlow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_profile_button"),
                    ) {
                        Text("حفظ التعديلات", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onOpenSaveSlots,
                colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("profile_open_slots_button"),
            ) {
                Text(TagAr.NAV_SAVE_SLOTS, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onOpenLeaderboard,
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("profile_open_leaderboard_button"),
            ) {
                Text(TagAr.NAV_LEADERBOARD, style = MaterialTheme.typography.labelLarge)
            }
        }

        OutlinedButton(
            onClick = onReplayTutorial,
            border = BorderStroke(1.2.dp, palette.teal),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("replay_tutorial_button"),
        ) {
            Icon(Icons.Filled.School, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(6.dp))
            Text(TagAr.TUTORIAL_REPLAY_CTA, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.size(4.dp))
            Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
        }

        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("career_achievements_section"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.MilitaryTech, contentDescription = null, tint = palette.goldTrim, modifier = Modifier.size(20.dp))
                        Text(
                            text = TagAr.CAREER_ACHIEVEMENTS_TITLE,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    val unlockedCount = profile?.unlockedAchievementIds?.size ?: 0
                    Text(
                        text = "${TagAr.bidiIsolate(unlockedCount.toString())} / ${TagAr.bidiIsolate(CareerAchievementsCatalog.all.size.toString())}",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.teal,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (profile != null) {
                    CareerAchievementsCatalog.all.forEach { ach ->
                        val unlocked = ach.id in profile.unlockedAchievementIds
                        val current = ach.currentProgress(profile, uiState.runState, uiState.archive).coerceAtMost(ach.targetValue)
                        val progress = (current.toFloat() / ach.targetValue.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        Surface(
                            color = if (unlocked) palette.surfaceVariant else palette.background,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, if (unlocked) palette.teal else palette.hairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("career_achievement_${ach.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = ach.titleAr,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (unlocked) palette.teal else palette.ink,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (unlocked) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "مكتمل",
                                            tint = palette.teal,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    } else {
                                        Text(
                                            text = "${TagAr.bidiIsolate(current.toString())} / ${TagAr.bidiIsolate(ach.targetValue.toString())}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.inkMuted,
                                        )
                                    }
                                }
                                Text(
                                    text = ach.summaryAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.inkMuted,
                                )
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = if (unlocked) palette.teal else palette.amber,
                                    trackColor = palette.hairline.copy(alpha = 0.4f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
