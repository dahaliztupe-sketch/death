package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.PersonRecord
import com.deathvalleyos.game.sim.RunState
import com.deathvalleyos.game.sim.SimEngine
import com.deathvalleyos.game.state.AppDestination
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.state.ScreenState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun TeamScreen(
    uiState: GameUiState,
    onFulfillPromise: (personId: String, promiseTitle: String) -> Unit = { _, _ -> },
    onHoldCheckIn: (personId: String) -> Unit = {},
    onRetryError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val run = uiState.runState
    val screenState = uiState.tabStates[AppDestination.TEAM] ?: ScreenState.SUCCESS

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("team_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("الأشخاص والذاكرة المتراكمة", style = MaterialTheme.typography.headlineSmall, color = palette.ink)

        if (screenState != ScreenState.SUCCESS && screenState != ScreenState.PARTIAL) {
            ScreenStateCard(
                state = screenState,
                customErrorMessage = uiState.storageErrorMessageAr,
                onPrimaryAction = if (screenState == ScreenState.ERROR) onRetryError else null,
            )
        } else {
            run.people.forEach { person ->
                PersonMemoryCard(
                    person = person,
                    run = run,
                    onFulfillPromise = onFulfillPromise,
                    onHoldCheckIn = onHoldCheckIn,
                )
            }
        }
    }
}

@Composable
private fun PersonMemoryCard(
    person: PersonRecord,
    run: RunState,
    onFulfillPromise: (personId: String, promiseTitle: String) -> Unit,
    onHoldCheckIn: (personId: String) -> Unit,
) {
    val palette = LocalDvosPalette.current
    val stanceColor = when {
        person.memory.stance >= 60 -> palette.teal
        person.memory.stance >= 35 -> palette.amber
        else -> palette.terracotta
    }
    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, if (person.memory.leftCompany) palette.terracotta else palette.goldTrim),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("team_person_card_${person.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(person.nameAr, style = MaterialTheme.typography.titleMedium, color = palette.ink, fontWeight = FontWeight.Bold)
                Surface(
                    color = if (person.isEmployee) palette.steelHeader else palette.surfaceVariant,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, palette.goldTrim),
                ) {
                    Text(
                        text = if (person.isEmployee) "موظف" else "طرف مؤثّر",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (person.isEmployee) palette.goldGlow else palette.ink,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(person.roleAr, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            InfoPair("الموقف والثقة", "${TagAr.bidiIsolate(person.memory.stance.toString())} / 100")
            LinearProgressIndicator(
                progress = { (person.memory.stance / 100f).coerceIn(0.05f, 1f) },
                color = stanceColor,
                trackColor = palette.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
            if (person.isEmployee) {
                InfoPair("الراتب الشهري", TagAr.formatCurrencyAr(person.salary))
                InfoPair("المعنويات", "${TagAr.bidiIsolate(person.morale.toString())} / 100")
            }
            if (person.memory.keptPromises.isNotEmpty()) {
                Text(
                    text = "${TagAr.TEAM_KEPT_PROMISES_PREFIX} ${person.memory.keptPromises.joinToString("، ")}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.teal,
                    modifier = Modifier.testTag("kept_promises_${person.id}"),
                )
            }
            if (person.memory.unkeptPromises.isNotEmpty()) {
                Text(
                    text = "وعود معلّقة: ${person.memory.unkeptPromises.joinToString("، ")}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.terracotta,
                )
                if (!person.memory.leftCompany && !run.gameOver) {
                    Text(
                        text = SimEngine.promiseCostSummaryAr(person.id),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkMuted,
                    )
                    person.memory.unkeptPromises.forEachIndexed { idx, promiseTitle ->
                        val canFulfill = SimEngine.canFulfillPromise(run, person.id, promiseTitle)
                        Button(
                            onClick = { onFulfillPromise(person.id, promiseTitle) },
                            enabled = canFulfill,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.steelHeader,
                                contentColor = palette.onSteel,
                            ),
                            border = BorderStroke(1.dp, if (canFulfill) palette.goldTrim else palette.hairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("fulfill_promise_button_${person.id}_$idx"),
                        ) {
                            Text(
                                text = "${TagAr.TEAM_FULFILL_PROMISE_CTA}: $promiseTitle",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
            if (!person.memory.leftCompany && person.id != "salma" && !run.gameOver) {
                val heldCheckIn = SimEngine.hasHeldCheckInThisChapter(run, person.id)
                val canCheckIn = SimEngine.canHoldTeamCheckIn(run, person.id)
                if (heldCheckIn) {
                    Text(
                        text = TagAr.TEAM_CHECKIN_DONE_BADGE,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.teal,
                        modifier = Modifier.testTag("team_checkin_done_${person.id}"),
                    )
                } else {
                    OutlinedButton(
                        onClick = { onHoldCheckIn(person.id) },
                        enabled = canCheckIn,
                        border = BorderStroke(1.2.dp, if (canCheckIn) palette.goldTrim else palette.hairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("team_checkin_button_${person.id}"),
                    ) {
                        Text(
                            text = "${TagAr.TEAM_CHECKIN_CTA} (${TagAr.formatCurrencyAr(1_500)})",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
            if (person.memory.lastSpokenLineAr.isNotBlank()) {
                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.goldTrim.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "آخر ما قاله: «${person.memory.lastSpokenLineAr}»",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.ink,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
        }
    }
}
