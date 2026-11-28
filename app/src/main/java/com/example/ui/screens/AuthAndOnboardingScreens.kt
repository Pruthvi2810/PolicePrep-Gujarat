package com.example.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.AppCopy
import com.example.core.AppLanguage
import com.example.core.LocalAccountProfile
import com.example.core.localized
import com.example.data.GoogleSignInButton
import com.example.data.MobileOtpDispatchResult
import com.example.data.OtpAuthRepository
import com.example.data.SeedCatalog
import com.example.data.onGoogleSignInClicked
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.KhakiGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SaffronPrimary
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private data class OnboardingPage(
    val icon: ImageVector,
    val titleEn: String,
    val titleGu: String,
    val bodyEn: String,
    val bodyGu: String
)

@Composable
fun OnboardingScreen(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onComplete: () -> Unit
) {
    val pages = remember {
        listOf(
            OnboardingPage(
                icon = Icons.Default.Quiz,
                titleEn = "PSI & LRD Online Exam Engine",
                titleGu = "PSI અને LRD ઓનલાઇન પરીક્ષા એન્જિન",
                bodyEn = "Practice Demo, Subject-wise, Full Mock & Previous Year Papers in Gujarati and English with negative marking & instant explanations.",
                bodyGu = "ગુજરાતી અને અંગ્રેજીમાં ડેમો, વિષય મુજબ, ફુલ મોક અને અગાઉના વર્ષના પેપર નેગેટિવ માર્કિંગ સાથે ઉકેલો."
            ),
            OnboardingPage(
                icon = Icons.Default.AutoAwesome,
                titleEn = "AI Doubt Solver with Photo OCR",
                titleGu = "ફોટો OCR સાથે AI ડાઉટ સોલ્વર",
                bodyEn = "Upload any question image or type your Maths, Reasoning, Grammar, or Constitution doubt for step-by-step explanations.",
                bodyGu = "ગણિત, તાર્કિક, વ્યાકરણ કે બંધારણનો પ્રશ્ન ટાઇપ કરો અથવા ફોટો અપલોડ કરી સ્ટેપ-બાય-સ્ટેપ સમજૂતી મેળવો."
            ),
            OnboardingPage(
                icon = Icons.Default.DirectionsRun,
                titleEn = "5000m / 1600m Physical Tracker",
                titleGu = "૫૦૦૦ મીટર / ૧૬૦૦ મીટર ફિટનેસ ટ્રેકર",
                bodyEn = "Log your ground running pace, track configurable PSI/Constable physical targets, and get AI-assisted training schedules.",
                bodyGu = "તમારી દોડની ઝડપ અને સમય નોંધો, PSI/કોન્સ્ટેબલ શારીરિક ધોરણો ટ્રેક કરો અને AI તાલીમ પ્લાન મેળવો."
            )
        )
    }

    var currentPage by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(NavyDeep, NavyPrimary, Color(0xFF173A77)))
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = language == lang,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(lang.label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
                TextButton(
                    onClick = onComplete,
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text(
                        text = localized(language, "Skip", "છોડો", "छोड़ें"),
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.5f))

            Image(
                painter = painterResource(id = R.drawable.img_parade_banner),
                contentDescription = "Academy Parade Ground",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.5.dp, KhakiGold.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
            )

            Spacer(modifier = Modifier.height(24.dp))

            AnimatedContent(targetState = pages[currentPage], label = "onboarding_card") { page ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.10f)),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(24.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(SaffronPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = page.icon,
                                contentDescription = null,
                                tint = SaffronPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = localized(language, page.titleEn, page.titleGu),
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = localized(language, page.bodyEn, page.bodyGu),
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Dot indicators
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pages.indices.forEach { idx ->
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (idx == currentPage) 28.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx == currentPage) SaffronPrimary
                                else Color.White.copy(alpha = 0.3f)
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    if (currentPage < pages.lastIndex) currentPage++ else onComplete()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_next_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SaffronPrimary,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = if (currentPage < pages.lastIndex) {
                        localized(language, "Continue", "આગળ વધો", "आगे बढ़ें")
                    } else {
                        localized(language, "Enter Academy", "એકેડેમીમાં પ્રવેશ કરો", "अकादमी में प्रवेश करें")
                    },
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    language: AppLanguage,
    initialAccountDraft: LocalAccountProfile = LocalAccountProfile(),
    onLanguageChange: (AppLanguage) -> Unit,
    onAuthSuccess: () -> Unit,
    onSavePendingRegistration: (LocalAccountProfile) -> Unit,
    onContinueAsGuest: () -> Unit,
    onReplayIntro: () -> Unit
) {
    val context = LocalContext.current
    val hostActivity = context as? Activity
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val otpRepo = remember { OtpAuthRepository() }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Sign In, 1 = Create Account
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Create Account Form State
    var username by remember { mutableStateOf(initialAccountDraft.username) }
    var fullName by remember { mutableStateOf(initialAccountDraft.fullName) }
    var mobileNumber by remember { mutableStateOf(initialAccountDraft.mobileNumber) }
    var email by remember { mutableStateOf(initialAccountDraft.email) }
    var district by remember {
        mutableStateOf(initialAccountDraft.district.ifBlank { "Gandhinagar" })
    }
    var districtMenuExpanded by remember { mutableStateOf(false) }
    var dob by remember { mutableStateOf(initialAccountDraft.dob) }
    var showDobPicker by remember { mutableStateOf(false) }
    var applyJob by remember {
        mutableStateOf(initialAccountDraft.applyJob.ifBlank { "PSI" })
    }
    var reservationCategory by remember {
        mutableStateOf(initialAccountDraft.reservationCategory.ifBlank { "GENERAL" })
    }
    var gender by remember {
        mutableStateOf(
            initialAccountDraft.gender.takeIf { it in SeedCatalog.genderOptions } ?: "Male"
        )
    }

    // OTP Verification State
    var otpChannel by remember { mutableStateOf("mobile") } // "mobile" or "email"
    var otpStepPending by remember { mutableStateOf(false) }
    var otpVerificationId by remember { mutableStateOf("") }
    var otpResendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var otpTargetLabel by remember { mutableStateOf("") }
    var otpCodeInput by remember { mutableStateOf("") }
    var otpBusy by remember { mutableStateOf(false) }
    var resendCountdownSec by remember { mutableIntStateOf(0) }
    var pendingDraft by remember { mutableStateOf<LocalAccountProfile?>(null) }

    LaunchedEffect(otpStepPending, resendCountdownSec) {
        if (otpStepPending && resendCountdownSec > 0) {
            delay(1000L)
            resendCountdownSec -= 1
        }
    }

    fun maskTarget(channel: String, target: String): String {
        return if (channel == "mobile") {
            val digits = target.filter { it.isDigit() }
            if (digits.length >= 4) "••••••${digits.takeLast(4)}" else target
        } else {
            val parts = target.split("@")
            if (parts.size == 2 && parts[0].length > 2) {
                "${parts[0].take(2)}***@${parts[1]}"
            } else target
        }
    }

    fun dispatchOtp(draft: LocalAccountProfile, isResend: Boolean) {
        if (otpBusy) return
        scope.launch {
            otpBusy = true
            errorMessage = null
            onSavePendingRegistration(draft.copy(pendingCloudSync = true, otpChannel = otpChannel))
            pendingDraft = draft
            if (otpChannel == "mobile") {
                val act = hostActivity
                if (act == null) {
                    otpBusy = false
                    errorMessage = "Unable to launch SMS verification from this context."
                    return@launch
                }
                val result = otpRepo.sendMobileOtp(
                    activity = act,
                    rawPhone = draft.mobileNumber,
                    resendToken = if (isResend) otpResendToken else null
                )
                otpBusy = false
                result.onSuccess { dispatch ->
                    when (dispatch) {
                        is MobileOtpDispatchResult.AutoVerifiedSignedIn -> {
                            onAuthSuccess()
                        }
                        is MobileOtpDispatchResult.CodeSent -> {
                            otpVerificationId = dispatch.verificationId
                            otpResendToken = dispatch.resendToken
                            otpTargetLabel = maskTarget("mobile", dispatch.formattedPhone)
                            otpStepPending = true
                            resendCountdownSec = 60
                            otpCodeInput = ""
                        }
                    }
                }.onFailure { err ->
                    errorMessage = err.localizedMessage ?: "Failed to send SMS OTP. Check mobile number and network."
                }
            } else {
                val result = otpRepo.sendEmailOtp(draft.email)
                otpBusy = false
                result.onSuccess {
                    otpTargetLabel = maskTarget("email", draft.email)
                    otpStepPending = true
                    resendCountdownSec = 60
                    otpCodeInput = ""
                }.onFailure { err ->
                    errorMessage = err.localizedMessage ?: "Failed to send Email OTP."
                }
            }
        }
    }

    fun validateAndBuildRegistration(): LocalAccountProfile? {
        val cleanUser = username.trim()
        val cleanMobileDigits = mobileNumber.filter { it.isDigit() }
        val cleanEmail = email.trim()
        val cleanDob = dob.trim()
        val cleanFullName = fullName.trim().ifBlank { cleanUser }

        when {
            cleanUser.length < 2 -> {
                errorMessage = "Please enter a username (at least 2 characters)."
                return null
            }
            cleanMobileDigits.length < 10 -> {
                errorMessage = "Please enter a valid 10-digit mobile number for OTP authentication."
                return null
            }
            !cleanEmail.contains("@") || !cleanEmail.contains(".") -> {
                errorMessage = "Please enter a valid email address for OTP & account recovery."
                return null
            }
            cleanDob.isBlank() -> {
                errorMessage = "Please enter or select your Date of Birth."
                return null
            }
        }
        errorMessage = null
        val derivedTargetExam = if (applyJob == "LRD") "LRD" else "PSI"
        return LocalAccountProfile(
            hasAccount = true,
            isActive = false,
            pendingCloudSync = true,
            username = cleanUser.take(30),
            fullName = cleanFullName.take(80),
            mobileNumber = cleanMobileDigits.take(15),
            email = cleanEmail.take(120),
            contact = cleanMobileDigits.take(15),
            targetExam = derivedTargetExam,
            applyJob = applyJob,
            reservationCategory = reservationCategory,
            district = district,
            gender = gender,
            dob = cleanDob.take(20)
        )
    }

    if (showDobPicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDobPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            dob = fmt.format(Date(millis))
                        }
                        showDobPicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDobPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NavyDeep, Color(0xFF102A57), MaterialTheme.colorScheme.background)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = language == lang,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(lang.label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
                TextButton(
                    onClick = onReplayIntro,
                    modifier = Modifier.testTag("replay_intro_button")
                ) {
                    Text("Replay Intro", color = KhakiGold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Police Officer Illustration + Crest Header
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier.size(132.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_police_officer),
                    contentDescription = "Academy Officer Illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .border(3.dp, KhakiGold, CircleShape)
                )
                Image(
                    painter = painterResource(id = R.drawable.img_app_icon_crest),
                    contentDescription = "Academy Crest",
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color.White, CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = AppCopy.appTitle(language).uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = AppCopy.tagline(language),
                style = MaterialTheme.typography.bodyMedium,
                color = SaffronPrimary,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Cadet Sign-In / Create Account Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Auth Mode Switcher Bar: Sign In | Create Account
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_mode_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                localized(language, "Sign In", "સાઇન ઇન", "साइन इन"),
                                localized(language, "Create Account", "એકાઉન્ટ બનાવો", "खाता बनाएं")
                            ).forEachIndexed { idx, label ->
                                val active = selectedTab == idx
                                Surface(
                                    color = if (active) SaffronPrimary else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            selectedTab = idx
                                            errorMessage = null
                                        }
                                        .testTag(if (idx == 0) "auth_tab_signin" else "auth_tab_create_account")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (selectedTab == 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = localized(
                                    language,
                                    "Cadet Sign-In",
                                    "કેડેટ લોગિન",
                                    "कैडेट साइन-इन"
                                ),
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = localized(
                                language,
                                "Sign in with Google for cloud sync, mock score cards, leaderboard & AI Doubt Solver, or create your cadet profile.",
                                "ક્લાઉડ સિંક, મોક સ્કોર કાર્ડ અને AI ડાઉટ સોલ્વર માટે Google થી સાઇન ઇન કરો અથવા નવું એકાઉન્ટ બનાવો."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        GoogleSignInButton(
                            label = localized(
                                language,
                                "Continue with Google",
                                "Google સાથે આગળ વધો",
                                "Google से जारी रखें"
                            ),
                            onAuthSuccess = {
                                errorMessage = null
                                onAuthSuccess()
                            },
                            onAuthError = { msg -> errorMessage = msg }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {
                                selectedTab = 1
                                errorMessage = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_create_account_button")
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                localized(
                                    language,
                                    "New Cadet? Create Account",
                                    "નવા કેડેટ છો? એકાઉન્ટ બનાવો"
                                )
                            )
                        }
                    } else {
                        // CREATE ACCOUNT FORM
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.PersonAdd,
                                    contentDescription = null,
                                    tint = SaffronPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = localized(
                                        language,
                                        "Cadet Account Registration",
                                        "કેડેટ એકાઉન્ટ રજિસ્ટ્રેશન"
                                    ),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = localized(
                                    language,
                                    "Enter your mobile number & email (OTP-ready), Gujarat district, DOB, applying post & category.",
                                    "OTP માટે મોબાઇલ નંબર, ઇમેઇલ, જિલ્લો, જન્મ તારીખ, પદ (LRD/PSI) અને કેટેગરી દાખલ કરો."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                label = { Text("Username *") },
                                placeholder = { Text("e.g. raj_psi_2026") },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_username_input")
                            )

                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text("Full Name") },
                                placeholder = { Text("As per 10th / 12th Marksheet") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_fullname_input")
                            )

                            OutlinedTextField(
                                value = mobileNumber,
                                onValueChange = { input ->
                                    mobileNumber = input.filter { it.isDigit() || it == '+' }.take(13)
                                },
                                label = { Text("Mobile Number (OTP Auth) *") },
                                placeholder = { Text("10-digit mobile number") },
                                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                                supportingText = { Text("Prepared for SMS OTP login & recruitment alerts") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_mobile_input")
                            )

                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Email Address (OTP & Sync) *") },
                                placeholder = { Text("name@example.com") },
                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                supportingText = { Text("Prepared for Email OTP & Google cloud verification") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_email_input")
                            )

                            // Gujarat District Dropdown Menu
                            ExposedDropdownMenuBox(
                                expanded = districtMenuExpanded,
                                onExpandedChange = { districtMenuExpanded = !districtMenuExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = district,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Gujarat District *") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = districtMenuExpanded)
                                    },
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                        .testTag("register_district_dropdown")
                                )
                                ExposedDropdownMenu(
                                    expanded = districtMenuExpanded,
                                    onDismissRequest = { districtMenuExpanded = false }
                                ) {
                                    SeedCatalog.gujaratDistricts.forEach { d ->
                                        DropdownMenuItem(
                                            text = { Text(d) },
                                            onClick = {
                                                district = d
                                                districtMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Date of Birth with Calendar Picker
                            OutlinedTextField(
                                value = dob,
                                onValueChange = { dob = it },
                                label = { Text("Date of Birth (DD/MM/YYYY) *") },
                                placeholder = { Text("15/08/2002") },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { showDobPicker = true },
                                        modifier = Modifier.testTag("register_dob_picker_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = "Select Date of Birth"
                                        )
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_dob_input")
                            )

                            // Apply Job: LRD / PSI / BOTH
                            Text(
                                text = "Apply Job Post *",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SeedCatalog.applyJobOptions.forEach { post ->
                                    FilterChip(
                                        selected = applyJob == post,
                                        onClick = { applyJob = post },
                                        label = { Text(post) },
                                        modifier = Modifier.testTag("register_apply_job_$post")
                                    )
                                }
                            }

                            // Reservation Category: GENERAL, EWS, OBC, SC, ST, EX ARMY
                            Text(
                                text = "Category *",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SeedCatalog.reservationCategories.forEach { cat ->
                                    FilterChip(
                                        selected = reservationCategory == cat,
                                        onClick = { reservationCategory = cat },
                                        label = { Text(SeedCatalog.categoryLabel(cat)) },
                                        modifier = Modifier.testTag("register_category_$cat")
                                    )
                                }
                            }

                            // Gender: Male / Female / Other
                            Text(
                                text = "Gender *",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SeedCatalog.genderOptions.forEach { g ->
                                    FilterChip(
                                        selected = gender == g,
                                        onClick = { gender = g },
                                        label = { Text(g) },
                                        modifier = Modifier.testTag("register_gender_$g")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            if (!otpStepPending) {
                                Text(
                                    text = localized(
                                        language,
                                        "Verify Genuine Cadet via OTP *",
                                        "OTP દ્વારા કેડેટ ચકાસણી કરો *"
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = otpChannel == "mobile",
                                        onClick = { otpChannel = "mobile" },
                                        leadingIcon = { Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text("Mobile SMS OTP") },
                                        modifier = Modifier.weight(1f).testTag("otp_channel_mobile")
                                    )
                                    FilterChip(
                                        selected = otpChannel == "email",
                                        onClick = { otpChannel = "email" },
                                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text("Email OTP") },
                                        modifier = Modifier.weight(1f).testTag("otp_channel_email")
                                    )
                                }

                                Button(
                                    onClick = {
                                        val draft = validateAndBuildRegistration() ?: return@Button
                                        dispatchOtp(draft = draft, isResend = false)
                                    },
                                    enabled = !otpBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SaffronPrimary,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("send_otp_button")
                                ) {
                                    if (otpBusy) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = localized(
                                                language,
                                                "Send 6-Digit OTP",
                                                "૬-અંકનો OTP મોકલો"
                                            ),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HorizontalDivider(modifier = Modifier.weight(1f))
                                    Text(
                                        text = "  OR  ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    HorizontalDivider(modifier = Modifier.weight(1f))
                                }

                                OutlinedButton(
                                    onClick = {
                                        val draft = validateAndBuildRegistration() ?: return@OutlinedButton
                                        onSavePendingRegistration(draft.copy(otpChannel = "google"))
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = {
                                                errorMessage = null
                                                onAuthSuccess()
                                            },
                                            onAuthError = { msg -> errorMessage = msg },
                                            scope = scope
                                        )
                                    },
                                    enabled = !otpBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("register_google_submit_button")
                                ) {
                                    Text(
                                        text = localized(
                                            language,
                                            "Verify & Create with Google",
                                            "Google થી ચકાસો અને બનાવો"
                                        ),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, SaffronPrimary.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = EmeraldSuccess)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (otpChannel == "mobile") "Verify Mobile SMS OTP" else "Verify Email OTP",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = "Enter the 6-digit verification code sent to $otpTargetLabel to activate your cadet profile and access the app.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        OutlinedTextField(
                                            value = otpCodeInput,
                                            onValueChange = { raw ->
                                                otpCodeInput = raw.filter { it.isDigit() }.take(6)
                                            },
                                            label = { Text("6-Digit OTP Code *") },
                                            placeholder = { Text("123456") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("otp_code_input")
                                        )
                                        Button(
                                            onClick = {
                                                if (otpBusy) return@Button
                                                scope.launch {
                                                    otpBusy = true
                                                    errorMessage = null
                                                    val res = if (otpChannel == "mobile") {
                                                        otpRepo.verifyMobileOtp(otpVerificationId, otpCodeInput)
                                                    } else {
                                                        otpRepo.verifyEmailOtpAndSignIn(
                                                            email = pendingDraft?.email ?: email,
                                                            otpCode = otpCodeInput,
                                                            displayName = pendingDraft?.fullName ?: username
                                                        )
                                                    }
                                                    otpBusy = false
                                                    res.onSuccess {
                                                        onAuthSuccess()
                                                    }.onFailure { err ->
                                                        errorMessage = err.localizedMessage ?: "Invalid or expired OTP code."
                                                    }
                                                }
                                            },
                                            enabled = otpCodeInput.length == 6 && !otpBusy,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EmeraldSuccess,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .testTag("verify_otp_submit_button")
                                        ) {
                                            if (otpBusy) {
                                                CircularProgressIndicator(
                                                    color = Color.White,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            } else {
                                                Text(
                                                    text = localized(
                                                        language,
                                                        "Verify OTP & Access App",
                                                        "OTP ચકાસો અને પ્રવેશ કરો"
                                                    ),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TextButton(
                                                onClick = {
                                                    otpStepPending = false
                                                    otpCodeInput = ""
                                                    errorMessage = null
                                                },
                                                enabled = !otpBusy,
                                                modifier = Modifier.testTag("otp_edit_details_button")
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Edit Details")
                                            }
                                            TextButton(
                                                onClick = {
                                                    val draft = pendingDraft ?: validateAndBuildRegistration() ?: return@TextButton
                                                    dispatchOtp(draft = draft, isResend = true)
                                                },
                                                enabled = resendCountdownSec == 0 && !otpBusy,
                                                modifier = Modifier.testTag("resend_otp_button")
                                            ) {
                                                Text(
                                                    if (resendCountdownSec > 0) "Resend (${resendCountdownSec}s)"
                                                    else "Resend OTP"
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(6.dp))

                    TextButton(
                        onClick = onContinueAsGuest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("guest_login_button")
                    ) {
                        Text(
                            localized(
                                language,
                                "Continue as Guest (Limited Access)",
                                "ગેસ્ટ તરીકે પ્રવેશ કરો (મર્યાદિત ઍક્સેસ)"
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Khaki & Saffron Pro Promotion Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = SaffronPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = localized(
                                language,
                                "Khaki Mission Pro Plans from ₹199",
                                "ખાખી મિશન પ્રો પ્લાન ₹૧૯૯ થી શરૂ"
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = localized(
                                language,
                                "Full PSI/LRD Mock Tests, Previous Year Papers & Unlimited Gemini AI Doubt Solver.",
                                "ફુલ PSI/LRD મોક ટેસ્ટ, અગાઉના પેપર્સ અને અનલિમિટેડ Gemini AI સોલ્વર."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = AppCopy.disclaimer(language),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
