package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.core.AppLanguage
import com.example.core.ThemeMode
import com.example.core.UserPrefsState
import com.example.core.localized
import com.example.data.SeedCatalog
import com.example.model.TargetExam
import com.example.model.UserPrivateInfo
import com.example.model.UserProfile
import com.example.notifications.AcademyNotificationHelper
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.KhakiGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SaffronPrimary
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UserProfileScreen(
    prefs: UserPrefsState,
    profileState: UiState<UserProfile?>,
    privateInfoState: UiState<UserPrivateInfo?>,
    fallbackPhotoUrl: String,
    isGuestMode: Boolean,
    isLocalAccountMode: Boolean = false,
    isSavingProfile: Boolean,
    onRefresh: () -> Unit,
    onSignInFromGuest: () -> Unit,
    onOpenSubscription: () -> Unit,
    onSaveProfile: (
        username: String,
        targetExam: String,
        district: String,
        language: AppLanguage,
        fullName: String,
        mobileNumber: String,
        dob: String,
        gender: String,
        applyJob: String,
        reservationCategory: String,
        email: String?
    ) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onNotificationsToggle: (Boolean) -> Unit,
    onReplayIntro: () -> Unit,
    onSignOut: () -> Unit
) {
    if (profileState is UiState.Loading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("user_profile_loading"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(color = SaffronPrimary)
                Text(
                    text = localized(prefs.language, "Loading Cadet Profile from Firestore...", "Firestore માંથી પ્રોફાઇલ લોડ થઈ રહી છે..."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    if (profileState is UiState.Error) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("user_profile_error"),
            contentAlignment = Alignment.Center
        ) {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = localized(prefs.language, "Unable to Load Profile", "પ્રોફાઇલ લોડ થઈ શકી નથી"),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(profileState.message, style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(localized(prefs.language, "Retry", "ફરી પ્રયાસ કરો"))
                    }
                }
            }
        }
        return
    }

    val profile = (profileState as? UiState.Success)?.data
    val privateInfo = (privateInfoState as? UiState.Success)?.data

    var isEditing by remember { mutableStateOf(false) }
    var showMoreFields by remember { mutableStateOf(false) }
    var districtExpanded by remember { mutableStateOf(false) }

    var fullName by remember(privateInfo?.fullName, profile?.username) {
        mutableStateOf(privateInfo?.fullName?.ifBlank { profile?.username ?: "" } ?: "")
    }
    var username by remember(profile?.username) {
        mutableStateOf(profile?.username ?: "cadet")
    }
    var targetExam by remember(profile?.targetExam) {
        mutableStateOf(profile?.targetExam ?: "PSI")
    }
    var applyJob by remember(profile?.applyJob) {
        mutableStateOf(profile?.applyJob ?: "PSI")
    }
    var district by remember(profile?.district) {
        mutableStateOf(profile?.district ?: "Gandhinagar")
    }
    var mobile by remember(privateInfo?.mobileNumber) {
        mutableStateOf(privateInfo?.mobileNumber ?: "")
    }
    var email by remember(privateInfo?.email) {
        mutableStateOf(privateInfo?.email ?: "")
    }
    var dob by remember(privateInfo?.dob) {
        mutableStateOf(privateInfo?.dob ?: "")
    }
    var gender by remember(privateInfo?.gender) {
        mutableStateOf(privateInfo?.gender ?: "Unspecified")
    }
    var reservationCategory by remember(privateInfo?.reservationCategory) {
        mutableStateOf(privateInfo?.reservationCategory ?: "GENERAL")
    }
    var selectedLang by remember(prefs.language) {
        mutableStateOf(prefs.language)
    }

    val context = LocalContext.current
    var hasSystemNotificationPermission by remember {
        mutableStateOf(AcademyNotificationHelper.hasNotificationPermission(context))
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasSystemNotificationPermission = granted
        if (granted) {
            onNotificationsToggle(true)
        }
    }

    val effectivePhotoUrl = profile?.photoUrl?.takeIf { it.isNotBlank() } ?: fallbackPhotoUrl
    val tier = (profile?.subscriptionTier ?: "free").lowercase()
    val tierTitle = when (tier) {
        "monthly" -> "Pro Monthly"
        "quarterly" -> "Pro Quarterly"
        "half_yearly" -> "Pro Half-Yearly"
        "yearly" -> "Khaki Annual Pro"
        else -> "Free Cadet Plan"
    }
    val isPaidTier = tier != "free"
    val examEnum = TargetExam.fromCode(profile?.targetExam)
    val isOtpVerified = privateInfo?.otpVerified == true
    val otpChannelLabel = when (privateInfo?.otpChannel?.lowercase()) {
        "mobile" -> "Mobile OTP Verified"
        "email" -> "Email OTP Verified"
        "google" -> "Google Verified"
        else -> if (isOtpVerified) "Verified Cadet" else "Pending Verification"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("user_profile_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Hero Identity Card with Profile Picture, Username, Name & Subscription Status
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = NavyDeep),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(NavyDeep, NavyPrimary))
                        )
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .border(2.5.dp, KhakiGold, CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (effectivePhotoUrl.isNotBlank()) {
                                    SubcomposeAsyncImage(
                                        model = effectivePhotoUrl,
                                        contentDescription = "User Profile Picture",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                        loading = {
                                            CircularProgressIndicator(
                                                color = SaffronPrimary,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        },
                                        error = {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_police_officer),
                                                contentDescription = "Default Cadet Avatar",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_police_officer),
                                        contentDescription = "Default Cadet Avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = privateInfo?.fullName?.ifBlank { null }
                                        ?: profile?.username
                                        ?: "Cadet Aspirant",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("profile_display_name")
                                )
                                Text(
                                    text = "@${profile?.username ?: "cadet"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = MonoFontFamily,
                                    color = KhakiGold,
                                    modifier = Modifier.testTag("profile_display_username")
                                )
                                if (privateInfo?.email?.isNotBlank() == true) {
                                    Text(
                                        text = privateInfo.email,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.72f)
                                    )
                                }
                            }
                        }

                        if (!isGuestMode) {
                            IconButton(onClick = onRefresh) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Sync from Firestore",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = SaffronPrimary.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Target: ${examEnum.code}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("profile_target_exam_badge")
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = profile?.district ?: "Gandhinagar",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${profile?.totalTests ?: 0L} Tests",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = MonoFontFamily,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (!isGuestMode) {
                        Surface(
                            color = if (isOtpVerified) EmeraldSuccess.copy(alpha = 0.22f) else SaffronPrimary.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (isOtpVerified) EmeraldSuccess.copy(alpha = 0.65f) else SaffronPrimary.copy(alpha = 0.5f),
                                    RoundedCornerShape(10.dp)
                                )
                                .testTag("profile_otp_verified_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = if (isOtpVerified) EmeraldSuccess else KhakiGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = otpChannelLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Current Subscription Status Strip
                    Surface(
                        color = Color.White.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (isPaidTier) KhakiGold.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.2f),
                                RoundedCornerShape(16.dp)
                            )
                            .testTag("profile_subscription_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isPaidTier) Icons.Default.WorkspacePremium else Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = if (isPaidTier) KhakiGold else EmeraldSuccess,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = tierTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isPaidTier) {
                                            "Active • Full Mock Tests, PDFs & Unlimited AI"
                                        } else {
                                            "Active • Free Demo Tests & Daily AI Previews"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }
                            }
                            TextButton(onClick = onOpenSubscription) {
                                Text(
                                    text = if (isPaidTier) "Manage" else "Upgrade",
                                    color = SaffronPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isGuestMode) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = SaffronPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = localized(prefs.language, "Guest Mode Preview", "ગેસ્ટ મોડ પ્રીવ્યૂ"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = localized(
                                prefs.language,
                                "Sign in with Google to fetch and sync your profile, photo, subscription status, and scores across devices.",
                                "તમારી પ્રોફાઇલ, ફોટો અને સબસ્ક્રિપ્શન સ્ટેટસ Firestore માં સિંક કરવા Google થી સાઇન ઇન કરો."
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = onSignInFromGuest,
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(localized(prefs.language, "Sign In with Google", "Google થી સાઇન ઇન કરો"))
                        }
                    }
                }
            }
        } else if (isLocalAccountMode) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = SaffronPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = localized(prefs.language, "Device Profile (@${profile?.username ?: "cadet"})", "ડિવાઇસ પ્રોફાઇલ"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = localized(
                                prefs.language,
                                "Your registration details are saved on this device. Link Google Sign-In to sync this profile to Firestore.",
                                "તમારી વિગતો આ ડિવાઇસમાં સાચવેલી છે. Firestore માં સિંક કરવા Google એકાઉન્ટ લિંક કરો."
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = onSignInFromGuest,
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(localized(prefs.language, "Link Google Account for Cloud Sync", "ક્લાઉડ સિંક માટે Google લિંક કરો"))
                        }
                    }
                }
            }
        }

        // 2. Edit Name & Target Examination Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = localized(prefs.language, "Name & Target Examination", "નામ અને લક્ષ્ય પરીક્ષા"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = localized(
                                    prefs.language,
                                    "Synced with your Firestore cadet record",
                                    "તમારા Firestore એકાઉન્ટ સાથે સિંક થયેલ"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { isEditing = !isEditing },
                            modifier = Modifier.testTag("profile_edit_toggle_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isEditing) "Cancel" else "Edit")
                        }
                    }

                    if (!isEditing) {
                        HorizontalDivider()
                        ProfileInfoRow(
                            label = localized(prefs.language, "Full Name", "પૂરું નામ"),
                            value = fullName.ifBlank { "Not set" }
                        )
                        ProfileInfoRow(
                            label = localized(prefs.language, "Username", "યુઝરનેમ"),
                            value = "@$username"
                        )
                        ProfileInfoRow(
                            label = localized(prefs.language, "Target Exam", "લક્ષ્ય પરીક્ષા"),
                            value = if (prefs.language == AppLanguage.GU) examEnum.displayNameGu else examEnum.displayName
                        )
                        ProfileInfoRow(
                            label = localized(prefs.language, "Apply Job", "અરજી પોસ્ટ"),
                            value = applyJob
                        )
                        ProfileInfoRow(
                            label = localized(prefs.language, "Category", "કેટેગરી"),
                            value = SeedCatalog.categoryLabel(reservationCategory)
                        )
                        ProfileInfoRow(
                            label = localized(prefs.language, "District", "જિલ્લો"),
                            value = district
                        )
                        if (mobile.isNotBlank()) {
                            ProfileInfoRow(
                                label = localized(prefs.language, "Mobile (OTP)", "મોબાઇલ"),
                                value = mobile
                            )
                        }
                        if (dob.isNotBlank()) {
                            ProfileInfoRow(
                                label = localized(prefs.language, "Date of Birth", "જન્મ તારીખ"),
                                value = dob
                            )
                        }
                        if (gender != "Unspecified") {
                            ProfileInfoRow(
                                label = localized(prefs.language, "Gender", "લિંગ"),
                                value = gender
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text(localized(prefs.language, "Full Name", "પૂરું નામ")) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_fullname_input")
                        )

                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text(localized(prefs.language, "Username", "યુઝરનેમ")) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_username_input")
                        )

                        Text(
                            text = localized(prefs.language, "Target Examination", "લક્ષ્ય પરીક્ષા"),
                            style = MaterialTheme.typography.labelLarge
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(TargetExam.entries) { exam ->
                                FilterChip(
                                    selected = targetExam == exam.code,
                                    onClick = { targetExam = exam.code },
                                    label = { Text(exam.code) },
                                    modifier = Modifier.testTag("profile_exam_${exam.code}")
                                )
                            }
                        }

                        Text(
                            text = localized(prefs.language, "Apply Job (LRD / PSI / BOTH)", "અરજી પોસ્ટ"),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SeedCatalog.applyJobOptions.forEach { post ->
                                FilterChip(
                                    selected = applyJob == post,
                                    onClick = { applyJob = post },
                                    label = { Text(post) }
                                )
                            }
                        }

                        TextButton(
                            onClick = { showMoreFields = !showMoreFields },
                            modifier = Modifier.align(Alignment.Start)
                        ) {
                            Text(
                                if (showMoreFields) "Hide District, Category, OTP Info & Language"
                                else "More Profile Details (District, Category, Mobile, DOB)"
                            )
                        }

                        AnimatedVisibility(visible = showMoreFields) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                ExposedDropdownMenuBox(
                                    expanded = districtExpanded,
                                    onExpandedChange = { districtExpanded = !districtExpanded },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = district,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Gujarat District") },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = districtExpanded)
                                        },
                                        modifier = Modifier
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                            .fillMaxWidth()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = districtExpanded,
                                        onDismissRequest = { districtExpanded = false }
                                    ) {
                                        SeedCatalog.gujaratDistricts.forEach { d ->
                                            DropdownMenuItem(
                                                text = { Text(d) },
                                                onClick = {
                                                    district = d
                                                    districtExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                Text("Category", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    SeedCatalog.reservationCategories.forEach { cat ->
                                        FilterChip(
                                            selected = reservationCategory == cat,
                                            onClick = { reservationCategory = cat },
                                            label = { Text(SeedCatalog.categoryLabel(cat)) }
                                        )
                                    }
                                }

                                Text("Language", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AppLanguage.entries.forEach { lang ->
                                        FilterChip(selected = selectedLang == lang, onClick = { selectedLang = lang }, label = { Text(lang.label) })
                                    }
                                }
                                OutlinedTextField(
                                    value = mobile,
                                    onValueChange = { mobile = it },
                                    label = { Text("Mobile Number (OTP Auth)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { email = it },
                                    label = { Text("Email Address") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = dob,
                                    onValueChange = { dob = it },
                                    label = { Text("Date of Birth (DD/MM/YYYY)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text("Gender", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SeedCatalog.genderOptions.forEach { g ->
                                        FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g) })
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onSaveProfile(
                                    username,
                                    targetExam,
                                    district,
                                    selectedLang,
                                    fullName,
                                    mobile,
                                    dob,
                                    gender,
                                    applyJob,
                                    reservationCategory,
                                    email.takeIf { it.isNotBlank() }
                                )
                                isEditing = false
                            },
                            enabled = !isSavingProfile && username.trim().length >= 2,
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("profile_save_button")
                        ) {
                            if (isSavingProfile) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Text(localized(prefs.language, "Save Changes", "ફેરફારો સાચવો"))
                            }
                        }
                    }
                }
            }
        }

        // 3. Appearance & Session Controls
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = localized(prefs.language, "Appearance & Alerts", "થીમ અને સૂચનાઓ"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(selected = prefs.themeMode == mode, onClick = { onThemeChange(mode) }, label = { Text(mode.name) })
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Exam Results, Mock Tests & Plan Alerts")
                            Text(
                                text = if (hasSystemNotificationPermission) {
                                    "Push notifications active (FCM)"
                                } else {
                                    "Notification permission required for push alerts"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.notificationsEnabled,
                            onCheckedChange = { wantEnabled ->
                                if (wantEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasSystemNotificationPermission) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onNotificationsToggle(wantEnabled)
                                }
                            },
                            modifier = Modifier.testTag("profile_notifications_switch")
                        )
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasSystemNotificationPermission) {
                        OutlinedButton(
                            onClick = {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            modifier = Modifier.fillMaxWidth().testTag("allow_notifications_permission_button")
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Allow Push Notification Permission")
                        }
                    }
                    OutlinedButton(onClick = onReplayIntro, modifier = Modifier.fillMaxWidth()) {
                        Text("Replay Police March Launch Intro")
                    }
                    if (isGuestMode) {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("exit_guest_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(localized(prefs.language, "Exit Guest Mode", "ગેસ્ટ મોડ બંધ કરો"))
                        }
                    } else {
                        Button(
                            onClick = onSignOut,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Secure Sign Out")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
