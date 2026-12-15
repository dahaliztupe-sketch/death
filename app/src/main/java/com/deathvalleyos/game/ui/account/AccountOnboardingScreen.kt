package com.deathvalleyos.game.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.deathvalleyos.game.cloud.FounderEmblem
import com.deathvalleyos.game.cloud.FounderSpecialization
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.ui.ModernAgeDesertMapBackdrop
import com.deathvalleyos.game.ui.theme.LocalDvosPalette
import com.deathvalleyos.game.ui.theme.ThemeMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountOnboardingScreen(
    themeMode: ThemeMode,
    initialDisplayName: String,
    initialCompanyName: String,
    isSubmitting: Boolean,
    errorMessageAr: String?,
    onSubmitProfile: (
        displayNameAr: String,
        companyNameAr: String,
        emblem: FounderEmblem,
        specialization: FounderSpecialization,
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    var displayName by remember(initialDisplayName) { mutableStateOf(initialDisplayName) }
    var companyName by remember(initialCompanyName) { mutableStateOf(initialCompanyName) }
    var selectedEmblem by remember { mutableStateOf(FounderEmblem.SHIELD) }
    var selectedSpec by remember { mutableStateOf(FounderSpecialization.STABILITY_ARCHITECT) }
    var localValidationError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("onboarding_screen"),
    ) {
        ModernAgeDesertMapBackdrop(themeMode = themeMode)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                color = palette.surface.copy(alpha = 0.98f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(2.dp, palette.goldTrim),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = TagAr.ONBOARDING_TITLE,
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = TagAr.ONBOARDING_SUBTITLE,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted,
                    )

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = {
                            if (it.length <= 40) {
                                displayName = it
                                localValidationError = null
                            }
                        },
                        singleLine = true,
                        label = { Text(TagAr.ONBOARDING_DISPLAY_NAME_LABEL) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_display_name_input"),
                    )

                    OutlinedTextField(
                        value = companyName,
                        onValueChange = {
                            if (it.length <= 50) {
                                companyName = it
                                localValidationError = null
                            }
                        },
                        singleLine = true,
                        label = { Text(TagAr.ONBOARDING_COMPANY_NAME_LABEL) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_company_name_input"),
                    )

                    Text(
                        text = TagAr.ONBOARDING_EMBLEM_LABEL,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FounderEmblem.entries.forEach { emblem ->
                            val selected = selectedEmblem == emblem
                            FilterChip(
                                selected = selected,
                                onClick = { selectedEmblem = emblem },
                                leadingIcon = {
                                    Icon(
                                        imageVector = emblemIcon(emblem),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = { Text(emblem.labelAr, style = MaterialTheme.typography.labelMedium) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("onboarding_emblem_${emblem.id}"),
                            )
                        }
                    }

                    Text(
                        text = TagAr.ONBOARDING_SPEC_LABEL,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    FounderSpecialization.entries.forEach { spec ->
                        val isSelected = selectedSpec == spec
                        Surface(
                            onClick = { selectedSpec = spec },
                            color = if (isSelected) palette.steelHeader else palette.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.5.dp, if (isSelected) palette.goldGlow else palette.goldTrim),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("onboarding_spec_${spec.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = spec.titleAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) palette.goldGlow else palette.ink,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = spec.bonusNoteAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) palette.onSteel else palette.inkMuted,
                                )
                            }
                        }
                    }

                    val shownError = localValidationError ?: errorMessageAr
                    if (shownError != null) {
                        Surface(
                            color = palette.terracotta.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.2.dp, palette.terracotta),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_error_banner"),
                        ) {
                            Text(
                                text = shownError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.terracotta,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                val cleanDisplay = displayName.trim()
                                val cleanCompany = companyName.trim()
                                if (cleanDisplay.length < 2 || cleanCompany.length < 2) {
                                    localValidationError = TagAr.ONBOARDING_VALIDATION_ERR
                                } else {
                                    localValidationError = null
                                    onSubmitProfile(cleanDisplay, cleanCompany, selectedEmblem, selectedSpec)
                                }
                            },
                            enabled = !isSubmitting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.steelHeader,
                                contentColor = palette.onSteel,
                            ),
                            border = BorderStroke(1.5.dp, palette.goldGlow),
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 52.dp)
                                .testTag("onboarding_submit_button"),
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    color = palette.goldGlow,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.size(6.dp))
                            }
                            Text(TagAr.ONBOARDING_SUBMIT_CTA, style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = onSignOut,
                            border = BorderStroke(1.2.dp, palette.terracotta),
                            modifier = Modifier
                                .weight(0.6f)
                                .heightIn(min = 52.dp)
                                .testTag("onboarding_sign_out_button"),
                        ) {
                            Text(
                                text = TagAr.AUTH_SIGN_OUT_CTA,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.terracotta,
                            )
                        }
                    }
                }
            }
        }
    }
}
