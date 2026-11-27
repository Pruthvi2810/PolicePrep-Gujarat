package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.localized
import com.example.data.GoogleSignInButton
import com.example.model.AdminAuthState
import com.example.model.AdminPrivilegeCheck
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.KhakiGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SaffronPrimary

@Composable
fun AdminLoginScreen(
    language: AppLanguage,
    adminAuthState: AdminAuthState,
    isAuthenticatedSession: Boolean,
    onGoogleSignInSuccess: () -> Unit,
    onRetryVerification: () -> Unit,
    onSwitchAccount: () -> Unit,
    onEnterConsole: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var signInError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NavyDeep, NavyPrimary, MaterialTheme.colorScheme.background)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("admin_login_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("admin_login_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = localized(language, "Back", "પાછા જાઓ"),
                        tint = Color.White
                    )
                }

                Surface(
                    color = KhakiGold.copy(alpha = 0.20f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(1.dp, KhakiGold.copy(alpha = 0.55f), RoundedCornerShape(50))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = KhakiGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "RESTRICTED ADMIN GATE",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = KhakiGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(KhakiGold.copy(alpha = 0.16f))
                    .border(2.dp, KhakiGold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = "Admin Portal Crest",
                    tint = KhakiGold,
                    modifier = Modifier.size(44.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = localized(
                    language,
                    "Academy Admin Portal",
                    "એકેડેમી એડમિન પોર્ટલ"
                ),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = localized(
                    language,
                    "Requires Firebase Auth custom claims or a verified Firestore admin role before unlocking administrative controls.",
                    "એડમિન કંટ્રોલ્સ ખોલતા પહેલા Firebase Auth કસ્ટમ ક્લેમ્સ અથવા Firestore એડમિન રોલની ચકાસણી ફરજિયાત છે."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.80f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when {
                        !isAuthenticatedSession -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = localized(
                                        language,
                                        "Administrator Sign-In",
                                        "એડમિન સાઇન-ઇન"
                                    ),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = localized(
                                    language,
                                    "Sign in with your authorized Google Administrator account. Standard student accounts and guest sessions are rejected automatically.",
                                    "ફક્ત અધિકૃત Google એડમિન એકાઉન્ટ વડે સાઇન ઇન કરો. સામાન્ય વિદ્યાર્થી અને ગેસ્ટ એકાઉન્ટ્સ આપમેળે અટકાવવામાં આવશે."
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            GoogleSignInButton(
                                label = localized(
                                    language,
                                    "Sign in with Admin Google Account",
                                    "એડમિન Google એકાઉન્ટથી સાઇન ઇન કરો"
                                ),
                                onAuthSuccess = {
                                    signInError = null
                                    onGoogleSignInSuccess()
                                },
                                onAuthError = { msg -> signInError = msg }
                            )

                            if (!signInError.isNullOrBlank()) {
                                Surface(
                                    color = CrimsonError.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = signInError!!,
                                        color = CrimsonError,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }

                        adminAuthState is AdminAuthState.Verifying || adminAuthState is AdminAuthState.Unverified -> {
                            CircularProgressIndicator(
                                color = SaffronPrimary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = localized(
                                    language,
                                    "Verifying Firebase Auth Claims & Firestore Role...",
                                    "Firebase Auth ક્લેમ્સ અને Firestore એડમિન રોલ ચકાસી રહ્યા છીએ..."
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Refreshing ID token & querying /admins and /users role permissions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        adminAuthState is AdminAuthState.Authorized -> {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = localized(
                                    language,
                                    "Admin Privileges Verified",
                                    "એડમિન અધિકારો ચકાસાયેલ છે"
                                ),
                                style = MaterialTheme.typography.titleLarge,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold
                            )
                            VerificationChecksMatrix(check = adminAuthState.check)

                            Button(
                                onClick = onEnterConsole,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SaffronPrimary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("enter_admin_console_button")
                            ) {
                                Text(localized(language, "Open Super Admin Console", "સુપર એડમિન કન્સોલ ખોલો"))
                            }
                        }

                        adminAuthState is AdminAuthState.Denied -> {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = CrimsonError,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = localized(
                                    language,
                                    "Admin Access Denied",
                                    "એડમિન ઍક્સેસ નકારવામાં આવ્યો"
                                ),
                                style = MaterialTheme.typography.titleLarge,
                                color = CrimsonError,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = CrimsonError.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = adminAuthState.reason,
                                    color = CrimsonError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            VerificationChecksMatrix(check = adminAuthState.check)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onRetryVerification,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_reverify_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Re-Verify")
                                }
                                Button(
                                    onClick = onSwitchAccount,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SaffronPrimary,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_switch_account_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Switch Account")
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    TextButton(
                        onClick = onBack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_return_app_button")
                    ) {
                        Text(
                            localized(
                                language,
                                "Return to Cadet Sign-In / App",
                                "કેડેટ એપમાં પાછા જાઓ"
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerificationChecksMatrix(check: AdminPrivilegeCheck) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (check.email.isNotBlank()) {
                Text(
                    text = "Account: ${check.email}",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = MonoFontFamily
                )
            }
            CheckRow("Firebase Auth Custom Claims (admin / role)", check.hasAdminCustomClaim)
            CheckRow("Firestore /admins/{uid} Registry", check.hasAdminsCollectionDoc)
            CheckRow(
                "Firestore /users/{uid} Role (${check.firestoreUserRole.ifBlank { "none" }})",
                check.firestoreUserRole in setOf("admin", "super_admin")
            )
            CheckRow("Verified Admin Email Claim", check.isVerifiedBootstrapAdmin)
        }
    }
}

@Composable
private fun CheckRow(label: String, passed: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (passed) "PASS" else "NO",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = if (passed) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
