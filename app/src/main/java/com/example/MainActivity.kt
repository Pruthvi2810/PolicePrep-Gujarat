package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppCopy
import com.example.core.AppPreferences
import com.example.core.UserPrefsState
import com.example.core.configureAppCheck
import com.example.data.AcademyRepository
import com.example.data.AiSolverRepository
import com.example.data.PaymentCallbackBridge
import com.example.data.SeedCatalog
import com.example.data.attemptAutoSignIn
import com.example.data.signOut
import com.example.model.AdminAuthState
import com.example.ui.components.AnimatedLaunchExperience
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AiSolverScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommunityAndLeaderboardScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FitnessTrackerScreen
import com.example.ui.screens.LiveExamScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RecruitmentsScreen
import com.example.ui.screens.SubscriptionPlansScreen
import com.example.ui.screens.SyllabusScreen
import com.example.ui.screens.TestCategoriesScreen
import com.example.ui.screens.TestResultScreen
import com.example.ui.screens.UserProfileScreen
import com.example.ui.theme.AcademyTheme
import com.example.viewmodel.AcademyViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val appPrefs = remember(context) { AppPreferences(context.applicationContext) }
            val prefsState by appPrefs.prefsFlow.collectAsStateWithLifecycle(initialValue = UserPrefsState())

            AcademyTheme(themeMode = prefsState.themeMode) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNavigation(appPrefs = appPrefs, prefsState = prefsState)
                }
            }
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        PaymentCallbackBridge.emitSuccess(
            paymentId = razorpayPaymentId ?: paymentData?.paymentId.orEmpty(),
            orderId = paymentData?.orderId.orEmpty(),
            signature = paymentData?.signature.orEmpty()
        )
    }

    override fun onPaymentError(code: Int, description: String?, paymentData: PaymentData?) {
        PaymentCallbackBridge.emitFailure(
            code = code,
            description = description.orEmpty(),
            orderId = paymentData?.orderId
        )
    }
}

private enum class TopDestination {
    DASHBOARD, TESTS, AI_SOLVER, FITNESS, MORE
}

private enum class SecondaryRoute {
    NONE, SYLLABUS, RECRUITMENTS, COMMUNITY, PROFILE, SUBSCRIPTION, ADMIN, RESULT
}

@Composable
fun AppNavigation(
    appPrefs: AppPreferences,
    prefsState: UserPrefsState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showLaunchAnimation by remember(prefsState.hasSeenLaunchIntro) {
        mutableStateOf(!prefsState.hasSeenLaunchIntro)
    }

    var isGuestMode by remember { mutableStateOf(false) }
    var showAdminLoginRoute by remember { mutableStateOf(false) }
    var openAdminAfterSignIn by remember { mutableStateOf(false) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
                isGuestMode = false
            },
            onUnauthenticated = {},
            scope = scope
        )
    }

    when {
        showLaunchAnimation -> {
            AnimatedLaunchExperience(
                onFinished = {
                    showLaunchAnimation = false
                    scope.launch { appPrefs.setLaunchIntroSeen(true) }
                }
            )
        }

        !prefsState.hasCompletedOnboarding -> {
            OnboardingScreen(
                language = prefsState.language,
                onLanguageChange = { lang -> scope.launch { appPrefs.setLanguage(lang) } },
                onComplete = { scope.launch { appPrefs.setOnboardingDone(true) } }
            )
        }

        currentUser == null && showAdminLoginRoute -> {
            AdminLoginScreen(
                language = prefsState.language,
                adminAuthState = AdminAuthState.Unverified,
                isAuthenticatedSession = false,
                onGoogleSignInSuccess = {
                    openAdminAfterSignIn = true
                    showAdminLoginRoute = false
                    currentUser = Firebase.auth.currentUser
                    isGuestMode = false
                },
                onRetryVerification = {},
                onSwitchAccount = {},
                onEnterConsole = {},
                onBack = {
                    openAdminAfterSignIn = false
                    showAdminLoginRoute = false
                }
            )
        }

        currentUser == null && !isGuestMode && !prefsState.localAccount.isActive -> {
            AuthScreen(
                language = prefsState.language,
                initialAccountDraft = prefsState.localAccount,
                onLanguageChange = { lang -> scope.launch { appPrefs.setLanguage(lang) } },
                onAuthSuccess = {
                    openAdminAfterSignIn = false
                    currentUser = Firebase.auth.currentUser
                    isGuestMode = false
                },
                onSavePendingRegistration = { draft ->
                    scope.launch { appPrefs.saveLocalAccount(draft) }
                },
                onCreateDeviceAccount = { account ->
                    openAdminAfterSignIn = false
                    isGuestMode = false
                    scope.launch { appPrefs.saveLocalAccount(account) }
                },
                onContinueAsGuest = {
                    openAdminAfterSignIn = false
                    isGuestMode = true
                },
                onOpenAdminLogin = { showAdminLoginRoute = true },
                onReplayIntro = {
                    showLaunchAnimation = true
                    scope.launch { appPrefs.setLaunchIntroSeen(false) }
                }
            )
        }

        currentUser == null && (isGuestMode || prefsState.localAccount.isActive) -> {
            val isLocalDeviceSession = !isGuestMode && prefsState.localAccount.isActive
            val sessionKey = if (isLocalDeviceSession) "local_${prefsState.localAccount.username}" else "guest_session"
            key(sessionKey) {
                val viewModel: AcademyViewModel = viewModel(
                    key = sessionKey,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            AcademyViewModel(
                                repository = null,
                                aiRepository = AiSolverRepository(),
                                prefs = AppPreferences(app),
                                currentUserId = null,
                                currentUserEmail = if (isLocalDeviceSession) prefsState.localAccount.email else "",
                                currentUserDisplayName = if (isLocalDeviceSession) {
                                    prefsState.localAccount.fullName.ifBlank { prefsState.localAccount.username }
                                } else "Guest Cadet",
                                initialLocalAccount = if (isLocalDeviceSession) prefsState.localAccount else null
                            )
                        }
                    }
                )
                AuthenticatedAcademyShell(
                    viewModel = viewModel,
                    initialSecondaryAdmin = false,
                    onConsumeInitialAdmin = {},
                    onSignOut = {
                        isGuestMode = false
                        if (isLocalDeviceSession) {
                            scope.launch { appPrefs.setLocalAccountActive(false) }
                        }
                    },
                    onExitGuestToAuth = {
                        isGuestMode = false
                        if (isLocalDeviceSession) {
                            scope.launch { appPrefs.setLocalAccountActive(false) }
                        }
                    },
                    onSwitchAccountForAdmin = {
                        isGuestMode = false
                        if (isLocalDeviceSession) {
                            scope.launch { appPrefs.setLocalAccountActive(false) }
                        }
                        showAdminLoginRoute = true
                    },
                    onReplayIntro = {
                        viewModel.replayLaunchIntro()
                        showLaunchAnimation = true
                    }
                )
            }
        }

        else -> {
            val user = currentUser!!
            val uid = user.uid
            key(uid) {
                val viewModel: AcademyViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            AcademyViewModel(
                                repository = AcademyRepository(db),
                                aiRepository = AiSolverRepository(),
                                prefs = AppPreferences(app),
                                currentUserId = uid,
                                currentUserEmail = user.email.orEmpty(),
                                currentUserDisplayName = user.displayName.orEmpty(),
                                currentUserPhotoUrl = user.photoUrl?.toString().orEmpty(),
                                initialLocalAccount = prefsState.localAccount
                            )
                        }
                    }
                )
                AuthenticatedAcademyShell(
                    viewModel = viewModel,
                    initialSecondaryAdmin = openAdminAfterSignIn,
                    onConsumeInitialAdmin = { openAdminAfterSignIn = false },
                    onSignOut = {
                        openAdminAfterSignIn = false
                        signOut(credentialManager, scope) {
                            currentUser = null
                        }
                    },
                    onExitGuestToAuth = {},
                    onSwitchAccountForAdmin = {
                        openAdminAfterSignIn = true
                        showAdminLoginRoute = true
                        signOut(credentialManager, scope) {
                            currentUser = null
                        }
                    },
                    onReplayIntro = {
                        viewModel.replayLaunchIntro()
                        showLaunchAnimation = true
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAcademyShell(
    viewModel: AcademyViewModel,
    initialSecondaryAdmin: Boolean,
    onConsumeInitialAdmin: () -> Unit,
    onSignOut: () -> Unit,
    onExitGuestToAuth: () -> Unit,
    onSwitchAccountForAdmin: () -> Unit,
    onReplayIntro: () -> Unit
) {
    val prefs by viewModel.prefsState.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val privateInfoState by viewModel.userPrivateInfo.collectAsStateWithLifecycle()
    val attemptsState by viewModel.testAttempts.collectAsStateWithLifecycle()
    val remoteTestsState by viewModel.remoteTests.collectAsStateWithLifecycle()
    val fitnessState by viewModel.fitnessLogs.collectAsStateWithLifecycle()
    val aiHistoryState by viewModel.aiConversations.collectAsStateWithLifecycle()
    val syllabusState by viewModel.syllabusProgress.collectAsStateWithLifecycle()
    val recruitmentsState by viewModel.remoteRecruitments.collectAsStateWithLifecycle()
    val selectedRoomId by viewModel.selectedRoomId.collectAsStateWithLifecycle()
    val roomMessagesState by viewModel.roomMessages.collectAsStateWithLifecycle()
    val leaderboardExam by viewModel.leaderboardExam.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardEntries.collectAsStateWithLifecycle()
    val activeExam by viewModel.activeExam.collectAsStateWithLifecycle()
    val lastResult by viewModel.lastExamResult.collectAsStateWithLifecycle()
    val aiSolverState by viewModel.aiSolverState.collectAsStateWithLifecycle()
    val aiFitnessState by viewModel.aiFitnessState.collectAsStateWithLifecycle()
    val adminAuthState by viewModel.adminAuthState.collectAsStateWithLifecycle()
    val adminReports by viewModel.adminReports.collectAsStateWithLifecycle()
    val adminAuditLogs by viewModel.adminAuditLogs.collectAsStateWithLifecycle()
    val banner by viewModel.actionBanner.collectAsStateWithLifecycle()
    val isSavingProfile by viewModel.isSavingProfile.collectAsStateWithLifecycle()
    val paymentOrdersState by viewModel.paymentOrders.collectAsStateWithLifecycle()
    val checkoutState by viewModel.checkoutState.collectAsStateWithLifecycle()
    val hostActivity = LocalContext.current as? Activity

    val profile = (profileState as? UiState.Success)?.data
    val privateInfo = (privateInfoState as? UiState.Success)?.data
    val attempts = (attemptsState as? UiState.Success)?.data.orEmpty()
    val remoteTests = (remoteTestsState as? UiState.Success)?.data.orEmpty()
    val fitnessLogs = (fitnessState as? UiState.Success)?.data.orEmpty()
    val aiHistory = (aiHistoryState as? UiState.Success)?.data.orEmpty()
    val syllabusProgress = (syllabusState as? UiState.Success)?.data.orEmpty()
    val recruitments = (recruitmentsState as? UiState.Success)?.data.orEmpty()
    val roomMessages = (roomMessagesState as? UiState.Success)?.data.orEmpty()
    val leaderboardEntries = (leaderboardState as? UiState.Success)?.data.orEmpty()
    val paymentOrders = (paymentOrdersState as? UiState.Success)?.data.orEmpty()

    var currentTab by remember { mutableStateOf(TopDestination.DASHBOARD) }
    var secondaryRoute by remember {
        mutableStateOf(if (initialSecondaryAdmin) SecondaryRoute.ADMIN else SecondaryRoute.NONE)
    }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(initialSecondaryAdmin) {
        if (initialSecondaryAdmin) {
            secondaryRoute = SecondaryRoute.ADMIN
            viewModel.verifyAdminAccess()
            onConsumeInitialAdmin()
        }
    }

    LaunchedEffect(banner) {
        banner?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearBanner()
        }
    }

    LaunchedEffect(lastResult) {
        if (lastResult != null && activeExam == null) {
            secondaryRoute = SecondaryRoute.RESULT
        }
    }

    // Live Exam takes over full screen cleanly
    val examSession = activeExam
    if (examSession != null) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                LiveExamScreen(
                    session = examSession,
                    initialLanguage = prefs.language,
                    onSelectOption = viewModel::selectOption,
                    onToggleReview = viewModel::toggleMarkForReview,
                    onNavigateQuestion = viewModel::navigateToQuestion,
                    onSubmitTest = { viewModel.submitActiveTest(false) },
                    onExitTest = viewModel::cancelActiveTest
                )
            }
        }
        return
    }

    if (secondaryRoute != SecondaryRoute.NONE) {
        BackHandler {
            if (secondaryRoute == SecondaryRoute.RESULT) {
                viewModel.clearLastExamResult()
            }
            secondaryRoute = SecondaryRoute.NONE
        }
    }

    val isExpandedWidth = LocalConfiguration.current.screenWidthDp >= 600
    val isPremium = (profile?.subscriptionTier ?: "free") != "free"
    val lang = prefs.language

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    if (secondaryRoute != SecondaryRoute.NONE) {
                        IconButton(onClick = {
                            if (secondaryRoute == SecondaryRoute.RESULT) {
                                viewModel.clearLastExamResult()
                            }
                            secondaryRoute = SecondaryRoute.NONE
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    if (viewModel.isGuestMode) {
                        TextButton(
                            onClick = onExitGuestToAuth,
                            modifier = Modifier.testTag("topbar_guest_signin_button")
                        ) {
                            Text("Sign In")
                        }
                    }
                    if (secondaryRoute != SecondaryRoute.PROFILE) {
                        IconButton(
                            onClick = { secondaryRoute = SecondaryRoute.PROFILE },
                            modifier = Modifier.testTag("topbar_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "User Profile"
                            )
                        }
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_app_icon_crest),
                            contentDescription = "Academy Crest",
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = when (secondaryRoute) {
                                SecondaryRoute.NONE -> AppCopy.appTitle(lang)
                                SecondaryRoute.SYLLABUS -> "Syllabus"
                                SecondaryRoute.RECRUITMENTS -> "Recruitments"
                                SecondaryRoute.COMMUNITY -> "Community & Ranks"
                                SecondaryRoute.PROFILE -> "User Profile"
                                SecondaryRoute.SUBSCRIPTION -> "Pro Plans"
                                SecondaryRoute.ADMIN -> "Admin Console"
                                SecondaryRoute.RESULT -> "Score Card"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (!isExpandedWidth && secondaryRoute == SecondaryRoute.NONE) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentTab == TopDestination.DASHBOARD,
                        onClick = { currentTab = TopDestination.DASHBOARD },
                        icon = { Icon(Icons.Default.Home, contentDescription = AppCopy.navHome(lang)) },
                        label = { Text(AppCopy.navHome(lang)) },
                        modifier = Modifier.testTag("nav_dashboard")
                    )
                    NavigationBarItem(
                        selected = currentTab == TopDestination.TESTS,
                        onClick = { currentTab = TopDestination.TESTS },
                        icon = { Icon(Icons.Default.Quiz, contentDescription = AppCopy.navTests(lang)) },
                        label = { Text(AppCopy.navTests(lang)) },
                        modifier = Modifier.testTag("nav_tests")
                    )
                    NavigationBarItem(
                        selected = currentTab == TopDestination.AI_SOLVER,
                        onClick = { currentTab = TopDestination.AI_SOLVER },
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = AppCopy.navAi(lang)) },
                        label = { Text(AppCopy.navAi(lang)) },
                        modifier = Modifier.testTag("nav_ai")
                    )
                    NavigationBarItem(
                        selected = currentTab == TopDestination.FITNESS,
                        onClick = { currentTab = TopDestination.FITNESS },
                        icon = { Icon(Icons.Default.DirectionsRun, contentDescription = AppCopy.navFitness(lang)) },
                        label = { Text(AppCopy.navFitness(lang)) },
                        modifier = Modifier.testTag("nav_fitness")
                    )
                    NavigationBarItem(
                        selected = currentTab == TopDestination.MORE,
                        onClick = { currentTab = TopDestination.MORE },
                        icon = { Icon(Icons.Default.Apps, contentDescription = AppCopy.navMore(lang)) },
                        label = { Text(AppCopy.navMore(lang)) },
                        modifier = Modifier.testTag("nav_more")
                    )
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isExpandedWidth && secondaryRoute == SecondaryRoute.NONE) {
                NavigationRail {
                    NavigationRailItem(
                        selected = currentTab == TopDestination.DASHBOARD,
                        onClick = { currentTab = TopDestination.DASHBOARD },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text(AppCopy.navHome(lang)) }
                    )
                    NavigationRailItem(
                        selected = currentTab == TopDestination.TESTS,
                        onClick = { currentTab = TopDestination.TESTS },
                        icon = { Icon(Icons.Default.Quiz, contentDescription = null) },
                        label = { Text(AppCopy.navTests(lang)) }
                    )
                    NavigationRailItem(
                        selected = currentTab == TopDestination.AI_SOLVER,
                        onClick = { currentTab = TopDestination.AI_SOLVER },
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                        label = { Text(AppCopy.navAi(lang)) }
                    )
                    NavigationRailItem(
                        selected = currentTab == TopDestination.FITNESS,
                        onClick = { currentTab = TopDestination.FITNESS },
                        icon = { Icon(Icons.Default.DirectionsRun, contentDescription = null) },
                        label = { Text(AppCopy.navFitness(lang)) }
                    )
                    NavigationRailItem(
                        selected = currentTab == TopDestination.MORE,
                        onClick = { currentTab = TopDestination.MORE },
                        icon = { Icon(Icons.Default.Apps, contentDescription = null) },
                        label = { Text(AppCopy.navMore(lang)) }
                    )
                }
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                    when (secondaryRoute) {
                        SecondaryRoute.SYLLABUS -> SyllabusScreen(
                            language = lang,
                            progressList = syllabusProgress,
                            onToggleTopic = viewModel::toggleSyllabusTopic
                        )
                        SecondaryRoute.RECRUITMENTS -> RecruitmentsScreen(
                            language = lang,
                            remoteRecruitments = recruitments
                        )
                        SecondaryRoute.COMMUNITY -> CommunityAndLeaderboardScreen(
                            language = lang,
                            currentUserId = viewModel.currentUserId,
                            selectedRoomId = selectedRoomId,
                            messages = roomMessages,
                            selectedLeaderboardExam = leaderboardExam,
                            leaderboardEntries = leaderboardEntries,
                            isGuestMode = viewModel.currentUserId == null,
                            onSignInClick = onExitGuestToAuth,
                            onSelectRoom = viewModel::selectRoom,
                            onSendMessage = viewModel::sendCommunityMessage,
                            onDeleteMessage = viewModel::deleteCommunityMessage,
                            onReportMessage = viewModel::reportCommunityMessage,
                            onSelectLeaderboardExam = viewModel::selectLeaderboardExam
                        )
                        SecondaryRoute.PROFILE -> UserProfileScreen(
                            prefs = prefs,
                            profileState = profileState,
                            privateInfoState = privateInfoState,
                            fallbackPhotoUrl = viewModel.currentUserPhotoUrl,
                            isGuestMode = viewModel.isGuestMode,
                            isLocalAccountMode = viewModel.isLocalAccountMode,
                            isSavingProfile = isSavingProfile,
                            onRefresh = viewModel::refreshProfile,
                            onSignInFromGuest = onExitGuestToAuth,
                            onOpenSubscription = { secondaryRoute = SecondaryRoute.SUBSCRIPTION },
                            onSaveProfile = viewModel::updateProfile,
                            onThemeChange = viewModel::setThemeMode,
                            onNotificationsToggle = viewModel::setNotificationsEnabled,
                            onReplayIntro = onReplayIntro,
                            onSignOut = onSignOut
                        )
                        SecondaryRoute.SUBSCRIPTION -> SubscriptionPlansScreen(
                            language = lang,
                            currentTier = profile?.subscriptionTier ?: "free",
                            isAuthenticated = viewModel.currentUserId != null,
                            isGatewayConfigured = viewModel.isPaymentGatewayConfigured,
                            checkoutState = checkoutState,
                            paymentOrders = paymentOrders,
                            onStartCheckout = { plan -> viewModel.startSubscriptionCheckout(hostActivity, plan) },
                            onSignInRequired = onExitGuestToAuth,
                            onDismissCheckoutState = viewModel::dismissCheckoutState
                        )
                        SecondaryRoute.ADMIN -> {
                            LaunchedEffect(Unit) {
                                viewModel.verifyAdminAccess()
                            }
                            when (adminAuthState) {
                                is AdminAuthState.Authorized -> AdminPanelScreen(
                                    reports = adminReports,
                                    auditLogs = adminAuditLogs,
                                    onLoadData = viewModel::loadAdminDashboardData,
                                    onSeedDemoTest = viewModel::adminSeedDemoTestToFirestore,
                                    onPublishTest = viewModel::adminPublishTest,
                                    onPublishRecruitment = viewModel::adminPublishRecruitment,
                                    onResolveReport = viewModel::adminResolveReport
                                )
                                else -> AdminLoginScreen(
                                    language = lang,
                                    adminAuthState = adminAuthState,
                                    isAuthenticatedSession = viewModel.currentUserId != null,
                                    onGoogleSignInSuccess = { viewModel.verifyAdminAccess() },
                                    onRetryVerification = { viewModel.verifyAdminAccess() },
                                    onSwitchAccount = onSwitchAccountForAdmin,
                                    onEnterConsole = { viewModel.verifyAdminAccess() },
                                    onBack = { secondaryRoute = SecondaryRoute.NONE }
                                )
                            }
                        }
                        SecondaryRoute.RESULT -> {
                            lastResult?.let { summary ->
                                TestResultScreen(
                                    summary = summary,
                                    language = lang,
                                    candidateName = profile?.username ?: viewModel.currentUserDisplayName.ifBlank { "Cadet" },
                                    isGuestMode = viewModel.isGuestMode,
                                    onSignInClick = onExitGuestToAuth,
                                    onDone = {
                                        viewModel.clearLastExamResult()
                                        secondaryRoute = SecondaryRoute.NONE
                                    }
                                )
                            }
                        }
                        SecondaryRoute.NONE -> {
                            when (currentTab) {
                                TopDestination.DASHBOARD -> DashboardScreen(
                                    language = lang,
                                    profile = profile,
                                    attempts = attempts,
                                    fitnessLogs = fitnessLogs,
                                    recruitments = recruitments,
                                    isGuestMode = viewModel.isGuestMode,
                                    onSignInClick = onExitGuestToAuth,
                                    onStartContinueLearning = { viewModel.startTest(SeedCatalog.demoTests.first()) },
                                    onOpenTests = { currentTab = TopDestination.TESTS },
                                    onOpenAiSolver = { currentTab = TopDestination.AI_SOLVER },
                                    onOpenFitness = { currentTab = TopDestination.FITNESS },
                                    onOpenSyllabus = { secondaryRoute = SecondaryRoute.SYLLABUS },
                                    onOpenRecruitments = { secondaryRoute = SecondaryRoute.RECRUITMENTS },
                                    onOpenCommunity = { secondaryRoute = SecondaryRoute.COMMUNITY },
                                    onOpenLeaderboard = { secondaryRoute = SecondaryRoute.COMMUNITY },
                                    onOpenSubscription = { secondaryRoute = SecondaryRoute.SUBSCRIPTION }
                                )
                                TopDestination.TESTS -> TestCategoriesScreen(
                                    language = lang,
                                    isPremiumUser = isPremium,
                                    remoteTests = remoteTests,
                                    onStartTest = viewModel::startTest,
                                    onUpgradeClick = { secondaryRoute = SecondaryRoute.SUBSCRIPTION }
                                )
                                TopDestination.AI_SOLVER -> AiSolverScreen(
                                    language = lang,
                                    aiState = aiSolverState,
                                    history = aiHistory,
                                    queriesToday = profile?.aiQueriesToday ?: 0L,
                                    isPremium = isPremium,
                                    onSolveDoubt = viewModel::solveDoubt
                                )
                                TopDestination.FITNESS -> FitnessTrackerScreen(
                                    language = lang,
                                    logs = fitnessLogs,
                                    aiFitnessState = aiFitnessState,
                                    onAddLog = viewModel::addFitnessLog,
                                    onDeleteLog = viewModel::deleteFitnessLog,
                                    onRequestAiPlan = viewModel::requestAiFitnessGuidance
                                )
                                TopDestination.MORE -> MoreHubScreen(
                                    language = lang,
                                    isAdmin = viewModel.isAdminUser,
                                    onOpenSyllabus = { secondaryRoute = SecondaryRoute.SYLLABUS },
                                    onOpenRecruitments = { secondaryRoute = SecondaryRoute.RECRUITMENTS },
                                    onOpenCommunity = { secondaryRoute = SecondaryRoute.COMMUNITY },
                                    onOpenLeaderboard = { secondaryRoute = SecondaryRoute.COMMUNITY },
                                    onOpenSubscription = { secondaryRoute = SecondaryRoute.SUBSCRIPTION },
                                    onOpenProfile = { secondaryRoute = SecondaryRoute.PROFILE },
                                    onOpenAdmin = { secondaryRoute = SecondaryRoute.ADMIN }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
