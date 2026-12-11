package com.deathvalleyos.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.BalanceConfig
import com.deathvalleyos.game.sim.CampaignDifficulty
import com.deathvalleyos.game.sim.LoopMode
import com.deathvalleyos.game.state.GameUiState
import com.deathvalleyos.game.ui.theme.LocalDvosPalette

@Composable
fun CampaignSetupScreen(
    uiState: GameUiState,
    suggestedRandomSeed: () -> String,
    onSetLoopMode: (LoopMode) -> Unit,
    onStartCampaign: (seedCode: String, difficulty: CampaignDifficulty) -> Unit,
    onOpenGuide: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    var seedCode by remember(uiState.runState.seedCode) { mutableStateOf(uiState.runState.seedCode) }
    var selectedDifficulty by remember(uiState.runState.difficulty) { mutableStateOf(uiState.runState.difficulty) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("campaign_setup_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Tune,
                contentDescription = TagAr.SETUP_TITLE,
                tint = palette.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(TagAr.SETUP_TITLE, style = MaterialTheme.typography.headlineSmall, color = palette.ink)
                Text(TagAr.SETUP_SUBTITLE, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            }
        }

        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(TagAr.SETUP_SEED_LABEL, style = MaterialTheme.typography.titleSmall, color = palette.ink, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = seedCode,
                    onValueChange = { seedCode = it },
                    singleLine = true,
                    label = { Text(TagAr.SETUP_SEED_LABEL) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_seed_input"),
                )
                OutlinedButton(
                    onClick = { seedCode = suggestedRandomSeed() },
                    border = BorderStroke(1.2.dp, palette.goldTrim),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("setup_random_seed_button"),
                ) {
                    Text(TagAr.SETUP_RANDOM_SEED_CTA, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(TagAr.SETUP_DIFFICULTY_LABEL, style = MaterialTheme.typography.titleSmall, color = palette.ink, fontWeight = FontWeight.Bold)
                CampaignDifficulty.entries.forEach { diff ->
                    val isSelected = selectedDifficulty == diff
                    val startCash = BalanceConfig.STARTING_CASH + diff.startingCashDelta
                    val startDebt = BalanceConfig.STARTING_TECH_DEBT + diff.startingDebtDelta
                    Surface(
                        onClick = { selectedDifficulty = diff },
                        color = if (isSelected) palette.steelHeader else palette.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.5.dp, if (isSelected) palette.goldGlow else palette.goldTrim),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("setup_difficulty_${diff.id}"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = diff.labelAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) palette.onSteel else palette.ink,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = diff.postureBadgeAr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) palette.goldGlow else palette.primary,
                                )
                            }
                            Text(
                                text = diff.summaryAr,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) palette.onSteel.copy(alpha = 0.88f) else palette.inkMuted,
                            )
                            Text(
                                text = "السيولة: ${TagAr.formatCurrencyAr(startCash)} • الدين الابتدائي: ${TagAr.bidiIsolate(startDebt.toString())}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) palette.goldGlow else palette.ink,
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, palette.goldTrim),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(TagAr.SETUP_LOOP_MODE_LABEL, style = MaterialTheme.typography.titleSmall, color = palette.ink, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.settings.loopMode == LoopMode.CARD_FIRST,
                        onClick = { onSetLoopMode(LoopMode.CARD_FIRST) },
                        label = { Text(TagAr.SETTINGS_LOOP_CARD_FIRST, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("setup_loop_card_first"),
                    )
                    FilterChip(
                        selected = uiState.settings.loopMode == LoopMode.FREE_TEXT_FIRST,
                        onClick = { onSetLoopMode(LoopMode.FREE_TEXT_FIRST) },
                        label = { Text(TagAr.SETTINGS_LOOP_TEXT_FIRST, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("setup_loop_free_text_first"),
                    )
                }
            }
        }

        Button(
            onClick = { onStartCampaign(seedCode, selectedDifficulty) },
            colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
            border = BorderStroke(1.5.dp, palette.goldGlow),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("setup_start_campaign_button"),
        ) {
            Text(TagAr.SETUP_START_CTA, style = MaterialTheme.typography.labelLarge)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onOpenGuide,
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("setup_open_guide_button"),
            ) {
                Text(TagAr.GUIDE_OPEN_CTA, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onBack,
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("setup_back_button"),
            ) {
                Text("رجوع", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun FounderGuideScreen(
    onOpenCampaignSetup: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val sections = listOf(
        "${TagAr.bidiIsolate("1.")} المقاييس الثلاثة الحاكمة" to
            "تراقب الشركة ثلاثة أعمدة دائمة: السيولة النقدية لدفع الرواتب والإيجار، وملاءمة السوق مقابل الدين التقني الذي يقتطع من الإيراد الشهري، وثبات المؤسِّس (الصحة والذهن) لضمان الاستمرار دون انهيار.",
        "${TagAr.bidiIsolate("2.")} قاعدة الإنذار المسبق (${TagAr.bidiIsolate("3")} أشهر)" to
            "عند هبوط السيولة أو الثبات أو فقدان السوق إلى منطقة الخطر الحرج لثلاثة أشهر متتالية، تدخل الشركة مرحلة الإنقاذ الطارئ ثم التوقف إذا لم تُعالَج الأزمة سريعاً.",
        "${TagAr.bidiIsolate("3.")} إيقاع الشهر الواحد" to
            "كل شهر يتدرج عبر: قرار الشهر (خياران أو قرار حر بالعربية) ثم كشف الأثر والحوار إن وُجد، فكشف المصروفات والختم، ثم اختيار استثمار دائم، يلي ذلك التقرير الفصلي كل ثلاثة أشهر.",
        "${TagAr.bidiIsolate("4.")} الفريق والوعود والمنتج" to
            "الوعود التي تقطعها في البطاقات أو الحوارات تبقى معلّقة حتى تنفّذها من شاشة الفريق، كما يمكنك عقد جلسة دعم ثنائية مرة كل فصل، وإطلاق سباق هندسي شهرياً من شاشة المنتج والتقنية.",
        "${TagAr.bidiIsolate("5.")} الفصول الأربعة والعبور" to
            "تمتد الرحلة عبر ${TagAr.bidiIsolate("60")} شهراً: المرآب (${TagAr.bidiIsolate("1")} إلى ${TagAr.bidiIsolate("12")})، ثم الوادي (${TagAr.bidiIsolate("13")} إلى ${TagAr.bidiIsolate("24")})، ثم الصحراء المفتوحة (${TagAr.bidiIsolate("25")} إلى ${TagAr.bidiIsolate("42")})، وأخيراً الإرث (${TagAr.bidiIsolate("43")} إلى ${TagAr.bidiIsolate("60")}) مع توثيق الإنجازات في صالة العرض الكبرى.",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("founder_guide_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = TagAr.GUIDE_TITLE,
                tint = palette.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(TagAr.GUIDE_TITLE, style = MaterialTheme.typography.headlineSmall, color = palette.ink)
                Text(TagAr.GUIDE_SUBTITLE, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            }
        }

        sections.forEachIndexed { idx, (heading, body) ->
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guide_section_$idx"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(heading, style = MaterialTheme.typography.titleSmall, color = palette.ink, fontWeight = FontWeight.Bold)
                    Text(body, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onOpenCampaignSetup,
                colors = ButtonDefaults.buttonColors(containerColor = palette.steelHeader, contentColor = palette.onSteel),
                border = BorderStroke(1.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("guide_open_setup_button"),
            ) {
                Text(TagAr.NAV_CAMPAIGN_SETUP, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onBack,
                border = BorderStroke(1.2.dp, palette.goldTrim),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("guide_back_button"),
            ) {
                Text("رجوع", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
