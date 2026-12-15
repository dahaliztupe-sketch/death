package com.deathvalleyos.game.ui.account

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.deathvalleyos.game.cloud.AuthRepository
import com.deathvalleyos.game.cloud.FounderEmblem
import com.deathvalleyos.game.cloud.attemptAutoSignIn
import com.deathvalleyos.game.cloud.onGoogleSignInClicked
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.ui.ModernAgeDesertMapBackdrop
import com.deathvalleyos.game.ui.theme.LocalDvosPalette
import com.deathvalleyos.game.ui.theme.ThemeMode

internal fun emblemIcon(emblem: FounderEmblem): ImageVector = when (emblem) {
    FounderEmblem.SHIELD -> Icons.Filled.Shield
    FounderEmblem.FALCON -> Icons.Filled.FlightTakeoff
    FounderEmblem.OASIS -> Icons.Filled.Spa
    FounderEmblem.CIRCUIT -> Icons.Filled.Hub
    FounderEmblem.CROWN -> Icons.Filled.WorkspacePremium
    FounderEmblem.COMPASS -> Icons.Filled.Explore
}

@Composable
fun AuthScreen(
    authRepository: AuthRepository,
    themeMode: ThemeMode,
    onAuthenticated: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDvosPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var authErrorAr by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(authRepository) {
        attemptAutoSignIn(
            context = context,
            authRepository = authRepository,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthenticated,
            onUnauthenticated = { /* Interactive Google Sign-In button stays ready */ },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("auth_gate_screen"),
    ) {
        ModernAgeDesertMapBackdrop(themeMode = themeMode)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                color = palette.surface.copy(alpha = 0.98f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(2.dp, palette.goldTrim),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        color = palette.steelHeader,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, palette.goldGlow),
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = TagAr.APP_TITLE,
                                tint = palette.goldGlow,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }

                    Text(
                        text = TagAr.APP_TITLE,
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.primary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = TagAr.AUTH_GATE_TITLE,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = TagAr.AUTH_GATE_SUBTITLE,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted,
                        textAlign = TextAlign.Center,
                    )

                    Surface(
                        color = palette.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.goldTrim.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDone,
                                    contentDescription = null,
                                    tint = palette.teal,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = TagAr.SAVE_SLOTS_TITLE,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.ink,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(
                                text = "حفظ فوري عبر 3 خانات مستقلة، لوحة صدارة عالمية، وأوسمة مسيرة تراكمية.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkMuted,
                            )
                        }
                    }

                    if (authErrorAr != null) {
                        Surface(
                            color = palette.terracotta.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.2.dp, palette.terracotta),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_error_banner"),
                        ) {
                            Text(
                                text = authErrorAr.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.terracotta,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (isSigningIn) return@Button
                            isSigningIn = true
                            authErrorAr = null
                            onGoogleSignInClicked(
                                context = context,
                                authRepository = authRepository,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    onAuthenticated()
                                },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    authErrorAr = msg
                                },
                                onAuthCancelled = {
                                    isSigningIn = false
                                },
                            )
                        },
                        enabled = !isSigningIn,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.steelHeader,
                            contentColor = palette.onSteel,
                        ),
                        border = BorderStroke(1.5.dp, palette.goldGlow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("google_sign_in_button"),
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                color = palette.goldGlow,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = TagAr.AUTH_SIGNING_IN_LABEL,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.goldGlow,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Login,
                                contentDescription = null,
                                tint = palette.goldGlow,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = TagAr.AUTH_SIGN_IN_GOOGLE_CTA,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.onSteel,
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))
                }
            }
        }
    }
}
