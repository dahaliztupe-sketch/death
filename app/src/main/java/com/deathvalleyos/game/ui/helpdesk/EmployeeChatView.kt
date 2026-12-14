package com.deathvalleyos.game.ui.helpdesk

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.SimDeviceState
import com.deathvalleyos.game.sim.SupportTicket
import com.deathvalleyos.game.ui.theme.JetBrainsMonoFamily
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun EmployeeChatView(
    ticket: SupportTicket,
    device: SimDeviceState,
    onAskQuestion: (String) -> Unit,
    onRefuseAndEscalate: () -> Unit,
    onOpenResolveNote: () -> Unit,
    onBackToTicket: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val questions = listOf(
        Triple("symptom", "اسأل عن الأعراض على الجهاز", "chat_ask_symptom"),
        Triple("security", "تحقّق من مصدر الطلب الأمني", "chat_ask_security"),
        Triple("verify", "اطلب من الموظف اختبار الحل الآن", "chat_ask_verify"),
    )

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, palette.goldTrim),
        modifier = modifier
            .fillMaxWidth()
            .testTag("employee_chat_view"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                color = palette.steelHeader,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(palette.teal),
                        )
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = palette.goldGlow, modifier = Modifier.size(18.dp))
                        Text(
                            text = "محادثة ${ticket.requesterNameAr}",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.onSteel,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = device.hostname,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = palette.goldGlow,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                device.chatMessages.forEach { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isFromEmployee) Arrangement.Start else Arrangement.End,
                    ) {
                        Surface(
                            color = if (msg.isFromEmployee) palette.surfaceVariant else palette.steelHeader,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (msg.isFromEmployee) palette.hairline else palette.primary,
                            ),
                            modifier = Modifier.fillMaxWidth(0.88f),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = msg.senderAr,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (msg.isFromEmployee) palette.primary else palette.goldGlow,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = msg.timestampAr,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = if (msg.isFromEmployee) palette.inkMuted else palette.onSteel.copy(alpha = 0.78f),
                                        )
                                    }
                                }
                                Text(
                                    text = msg.bodyAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isFromEmployee) palette.ink else palette.onSteel,
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "أسئلة الفحص السريع مع الموظف",
                style = MaterialTheme.typography.labelLarge,
                color = palette.inkMuted,
                fontWeight = FontWeight.Bold,
            )

            questions.forEach { (topicId, labelAr, tag) ->
                val alreadyAsked = topicId in device.askedChatTopicIds
                OutlinedButton(
                    onClick = { onAskQuestion(topicId) },
                    enabled = !alreadyAsked,
                    border = BorderStroke(1.2.dp, if (alreadyAsked) palette.hairline else palette.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(tag),
                ) {
                    Icon(Icons.Filled.QuestionAnswer, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (alreadyAsked) "$labelAr (تم الطرح)" else labelAr,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }

            if (ticket.isUnsafeRequest) {
                OutlinedButton(
                    onClick = onRefuseAndEscalate,
                    border = BorderStroke(1.5.dp, palette.terracotta),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("chat_refuse_button"),
                ) {
                    Icon(Icons.Filled.ReportProblem, contentDescription = null, tint = palette.terracotta, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(TagAr.HELPDESK_REFUSE_ESCALATE_CTA, color = palette.terracotta, style = MaterialTheme.typography.labelMedium)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onBackToTicket,
                    border = BorderStroke(1.2.dp, palette.goldTrim),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("chat_back_button"),
                ) {
                    Text(TagAr.SOP_BACK_TO_TICKET_CTA, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onOpenResolveNote,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("chat_open_note_button"),
                ) {
                    Text(TagAr.HELPDESK_OPEN_NOTE_CTA, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
