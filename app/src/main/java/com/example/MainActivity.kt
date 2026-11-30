package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppCopy
import com.example.core.AppPreferences
import com.example.core.OfflineResourceCache
import com.example.core.UserPrefsState
import com.example.core.configureAppCheck
import com.example.data.AcademyRepository
import com.example.data.AiSolverRepository
import com.example.data.PaymentService
import com.example.data.PlayBillingManager
import com.example.data.SeedCatalog
import com.example.data.attemptAutoSignIn
import com.example.data.signOut
import com.example.model.AdminAuthState
import com.example.model.AdminDirectMessage
import com.example.model.AppFeatureCatalog
import com.example.model.UserProfile
import com.example.notifications.AcademyNotificationHelper
import com.example.ui.components.AnimatedLaunchExperience
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.screens.AiSolverScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommunityAndLeaderboardScreen
import com.example.ui.screens.CommunityForumScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FitnessTrackerScreen
import com.example.ui.screens.LiveExamScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RecruitmentsScreen
import com.example.ui.screens.SavedResourcesScreen
import com.example.ui.screens.SubscriptionPlansScreen
import com.example.ui.screens.SuperAdminConsoleScreen
import com.example.ui.screens.SyllabusScreen
import com.example.ui.screens.TestCategoriesScreen
import com.example.ui.screens.TestResultScreen
import com.example.ui.screens.ToppersLeaderboardScreen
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {
    private val pendingNotificationRoute = MutableStateFlow<String?>(null)
    private val paymentCallbackHandler = PaymentService.createCallbackHandler()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)
        AcademyNotificationHelper.ensureNotificationChannels(this)
        extractNotificationRoute(intent)

        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val appPrefs = remember(context) { AppPreferences(context.applicationContext) }
            val prefsState by appPrefs.prefsFlow.collectAsStateWithLifecycle(initialValue = UserPrefsState())
            val notificationRoute by pendingNotificationRoute.collectAsStateWithLifecycle()

            AcademyTheme(themeMode = prefsState.themeMode) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNavigation(
                        appPrefs = appPrefs,
                        prefsState = prefsState,
                        pendingNotificationRoute = notificationRoute,
                        onConsumeNotificationRoute = { pendingNotificationRoute.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractNotificationRoute(intent)
    }

    private fun extractNotificationRoute(intent: Intent?) {
        val allowedRoutes = setOf(
            "dashboard", "tests", "subscription", "profile",
            "recruitments", "forum", "saved", "notifications", "toppers"
        )
        val route = intent?.getStringExtra(AcademyNotificationHelper.EXTRA_NOTIFICATION_ROUTE)?.trim()
        if (!route.isNullOrBlank() && route in allowedRoutes) {
            pendingNotificationRoute.value = route
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        paymentCallbackHandler.onPaymentSuccess(razorpayPaymentId, paymentData)
    }

    override fun onPaymentError(code: Int, description: String?, paymentData: PaymentData?) {
        paymentCallbackHandler.onPaymentError(code, description, paymentData)
    }
}

private enum class TopDestination {
    DASHBOARD, TESTS, AI_SOLVER, FITNESS, MORE
}

private enum class SecondaryRoute {
    NONE, NOTIFICATIONS, TOPPERS_LEADERBOARD, SYLLABUS, RECRUITMENTS, COMMUNITY, FORUM, SAVED, PROFILE, SUBSCRIPTION, ADMIN, RESULT
}

@Composable
fun AppNavigation(
    appPrefs: AppPreferences,
    prefsState: UserPrefsState,
    pendingNotificationRoute: String? = null,
    onConsumeNotificationRoute: () -> Unit = {}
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

    LaunchedEffect(prefsState.localAccount.isActive, currentUser) {
        if (prefsState.localAccount.isActive && currentUser == null) {
            appPrefs.setLocalAccountActive(false)
        }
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

        currentUser == null && !isGuestMode -> {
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
                onContinueAsGuest = {
                    openAdminAfterSignIn = false
                    isGuestMode = true
                },
                onReplayIntro = {
                    showLaunchAnimation = true
                    scope.launch { appPrefs.setLaunchIntroSeen(false) }
                }
            )
        }

        currentUser == null && isGuestMode -> {
            val sessionKey = "guest_session"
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
                                currentUserEmail = "",
                                currentUserDisplayName = "Guest Cadet",
                                initialLocalAccount = null,
                                offlineCache = OfflineResourceCache(app)
                            )
                        }
                    }
                )
                AuthenticatedAcademyShell(
                    viewModel = viewModel,
                    initialSecondaryAdmin = false,
                    pendingNotificationRoute = pendingNotificationRoute,
                    onConsumeNotificationRoute = onConsumeNotificationRoute,
                    onConsumeInitialAdmin = {},
                    onSignOut = {
                        isGuestMode = false
                    },
                    onExitGuestToAuth = {
                        isGuestMode = false
                    },
                    onSwitchAccountForAdmin = {
                        isGuestMode = false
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
                                initialLocalAccount = prefsState.localAccount,
                                offlineCache = OfflineResourceCache(app),
                                playBillingManager = PlayBillingManager(app)
                            )
                        }
                    }
                )
                AuthenticatedAcademyShell(
                    viewModel = viewModel,
                    initialSecondaryAdmin = openAdminAfterSignIn,
                    pendingNotificationRoute = pendingNotificationRoute,
                    onConsumeNotificationRoute = onConsumeNotificationRoute,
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
    pendingNotificationRoute: String?,
    onConsumeNotificationRoute: () -> Unit,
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
    val savedQuestionsState by viewModel.savedQuestions.collectAsStateWithLifecycle()
    val forumThreadsState by viewModel.forumThreads.collectAsStateWithLifecycle()
    val selectedForumThreadId by viewModel.selectedForumThreadId.collectAsStateWithLifecycle()
    val forumRepliesState by viewModel.forumReplies.collectAsStateWithLifecycle()
    val recruitmentsState by viewModel.remoteRecruitments.collectAsStateWithLifecycle()
    val selectedRoomId by viewModel.selectedRoomId.collectAsStateWithLifecycle()
    val roomMessagesState by viewModel.roomMessages.collectAsStateWithLifecycle()
    val leaderboardExam by viewModel.leaderboardExam.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardEntries.collectAsStateWithLifecycle()
    val toppersExamFilter by viewModel.toppersExamFilter.collectAsStateWithLifecycle()
    val topperStandingsState by viewModel.topperStandings.collectAsStateWithLifecycle()
    val activeExam by viewModel.activeExam.collectAsStateWithLifecycle()
    val lastResult by viewModel.lastExamResult.collectAsStateWithLifecycle()
    val aiSolverState by viewModel.aiSolverState.collectAsStateWithLifecycle()
    val aiFitnessState by viewModel.aiFitnessState.collectAsStateWithLifecycle()
    val adminAuthState by viewModel.adminAuthState.collectAsStateWithLifecycle()
    val adminReports by viewModel.adminReports.collectAsStateWithLifecycle()
    val adminAuditLogs by viewModel.adminAuditLogs.collectAsStateWithLifecycle()
    val notificationsState by viewModel.academyNotifications.collectAsStateWithLifecycle()
    val adminNotifications by viewModel.adminNotifications.collectAsStateWithLifecycle()
    val isSendingNotification by viewModel.isSendingNotification.collectAsStateWithLifecycle()
    val banner by viewModel.actionBanner.collectAsStateWithLifecycle()
    val isSavingProfile by viewModel.isSavingProfile.collectAsStateWithLifecycle()
    val paymentOrdersState by viewModel.paymentOrders.collectAsStateWithLifecycle()
    val checkoutState by viewModel.checkoutState.collectAsStateWithLifecycle()
    val playCatalogState by viewModel.playCatalogState.collectAsStateWithLifecycle()
    val offlineSnapshot by viewModel.offlineCacheSnapshot.collectAsStateWithLifecycle()
    val isOnline by viewModel.isDeviceOnline.collectAsStateWithLifecycle()
    val effectivePlans by viewModel.effectiveSubscriptionPlans.collectAsStateWithLifecycle()
    val subscriptionPacks by viewModel.subscriptionPacks.collectAsStateWithLifecycle()
    val activeFeatures by viewModel.activePackFeatures.collectAsStateWithLifecycle()
    val userDirectMessages by viewModel.userDirectMessages.collectAsStateWithLifecycle()
    val unreadDirectCount by viewModel.unreadDirectMessagesCount.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val isLoadingAdminUsers by viewModel.isLoadingAdminUsers.collectAsStateWithLifecycle()
    val selectedAdminUserDetail by viewModel.selectedAdminUserDetail.collectAsStateWithLifecycle()
    val selectedAdminUserMessages by viewModel.selectedAdminUserMessages.collectAsStateWithLifecycle()
    val adminAllTests by viewModel.adminAllTests.collectAsStateWithLifecycle()
    val adminSelectedTestQuestions by viewModel.adminSelectedTestQuestions.collectAsStateWithLifecycle()
    val isLoadingAdminTestQuestions by viewModel.isLoadingAdminTestQuestions.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.restoreGooglePlayPurchases(userInitiated = false)
    }
    val hostContext = LocalContext.current
    val hostActivity = hostContext as? Activity
    var notificationPromptedThisSession by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setNotificationsEnabled(true)
        }
    }

    LaunchedEffect(viewModel.currentUserId, prefs.notificationsEnabled) {
        if (
            viewModel.currentUserId != null &&
            prefs.notificationsEnabled &&
            !notificationPromptedThisSession &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !AcademyNotificationHelper.hasNotificationPermission(hostContext)
        ) {
            notificationPromptedThisSession = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val privateInfo = (privateInfoState as? UiState.Success)?.data
    val attempts = (attemptsState as? UiState.Success)?.data.orEmpty()
    val remoteTests = (remoteTestsState as? UiState.Success)?.data.orEmpty()
    val fitnessLogs = (fitnessState as? UiState.Success)?.data.orEmpty()
    val aiHistory = (aiHistoryState as? UiState.Success)?.data.orEmpty()
    val syllabusProgress = (syllabusState as? UiState.Success)?.data.orEmpty()
    val savedQuestions = (savedQuestionsState as? UiState.Success)?.data.orEmpty()
    val bookmarkedTopicsCount = syllabusProgress.count { it.bookmarked }
    val totalSavedCount = savedQuestions.size + bookmarkedTopicsCount
    val recruitments = (recruitmentsState as? UiState.Success)?.data.orEmpty()
    val roomMessages = (roomMessagesState as? UiState.Success)?.data.orEmpty()
    val leaderboardEntries = (leaderboardState as? UiState.Success)?.data.orEmpty()
    val paymentOrders = (paymentOrdersState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadNotificationsCount = remember(notifications, prefs.lastSeenNotificationMs) {
        notifications.count { (it.createdAt?.toDate()?.time ?: 0L) > prefs.lastSeenNotificationMs }
    }
    val totalUnreadNotifications = unreadNotificationsCount + unreadDirectCount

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

    LaunchedEffect(
        notifications.firstOrNull()?.id,
        notifications.firstOrNull()?.createdAt,
        prefs.notificationsEnabled,
        prefs.lastNotifiedBroadcastId,
        viewModel.currentUserId
    ) {
        val latest = notifications.firstOrNull() ?: return@LaunchedEffect
        val createdMs = latest.createdAt?.toDate()?.time ?: return@LaunchedEffect
        if (
            viewModel.currentUserId != null &&
            prefs.notificationsEnabled &&
            latest.id.isNotBlank() &&
            latest.id != prefs.lastNotifiedBroadcastId
        ) {
            val isRecent = (System.currentTimeMillis() - createdMs) <= 24L * 60L * 60L * 1000L
            if (isRecent && createdMs > prefs.lastSeenNotificationMs) {
                AcademyNotificationHelper.showNotification(
                    context = hostContext,
                    type = AcademyNotificationHelper.TYPE_ADMIN_BROADCAST,
                    title = latest.title,
                    body = latest.body,
                    route = latest.targetRoute.ifBlank { "notifications" }
                )
            }
            viewModel.markBroadcastDelivered(latest.id)
        }
    }

    LaunchedEffect(pendingNotificationRoute) {
        when (pendingNotificationRoute) {
            "dashboard" -> {
                secondaryRoute = SecondaryRoute.NONE
                currentTab = TopDestination.DASHBOARD
                onConsumeNotificationRoute()
            }
            "notifications" -> {
                secondaryRoute = SecondaryRoute.NOTIFICATIONS
                onConsumeNotificationRoute()
            }
            "tests" -> {
                secondaryRoute = SecondaryRoute.NONE
                currentTab = TopDestination.TESTS
                onConsumeNotificationRoute()
            }
            "subscription" -> {
                secondaryRoute = SecondaryRoute.SUBSCRIPTION
                onConsumeNotificationRoute()
            }
            "profile" -> {
                secondaryRoute = SecondaryRoute.PROFILE
                onConsumeNotificationRoute()
            }
            "recruitments" -> {
                secondaryRoute = SecondaryRoute.RECRUITMENTS
                onConsumeNotificationRoute()
            }
            "forum" -> {
                secondaryRoute = SecondaryRoute.FORUM
                onConsumeNotificationRoute()
            }
            "saved" -> {
                secondaryRoute = SecondaryRoute.SAVED
                onConsumeNotificationRoute()
            }
            "toppers" -> {
                secondaryRoute = SecondaryRoute.TOPPERS_LEADERBOARD
                onConsumeNotificationRoute()
            }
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
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                val activeSavedQuestionIds = remember(savedQuestions, examSession.bundle.meta.id) {
                    savedQuestions
                        .filter { it.testId == examSession.bundle.meta.id }
                        .map { it.questionId }
                        .toSet()
                }
                LiveExamScreen(
                    session = examSession,
                    initialLanguage = prefs.language,
                    savedQuestionIds = activeSavedQuestionIds,
                    onSelectOption = viewModel::selectOption,
                    onToggleReview = viewModel::toggleMarkForReview,
                    onToggleBookmarkQuestion = { q ->
                        viewModel.toggleQuestionBookmark(
                            testId = examSession.bundle.meta.id,
                            testTitle = examSession.bundle.meta.title,
                            question = q
                        )
                    },
                    onNavigateQuestion = viewModel::navigateToQuestion,
                    onSubmitTest = { viewModel.submitActiveTest(false) },
                    onAutoSubmit = { viewModel.submitActiveTest(true) },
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
    val isPremium = viewModel.isAdminUser ||
        (AppFeatureCatalog.FEATURE_ALL_MOCK_TESTS in activeFeatures)
    val hasPhotoOcrAccess = viewModel.isAdminUser ||
        profile?.isPaidSubscriber() != true ||
        (AppFeatureCatalog.FEATURE_PHOTO_OCR in activeFeatures)
    val hasFullLeaderboard = viewModel.isAdminUser ||
        profile?.isPaidSubscriber() != true ||
        (AppFeatureCatalog.FEATURE_FULL_LEADERBOARD in activeFeatures)
    val lang = prefs.language

    if (profile != null && profile.isCurrentlyBlocked() && !viewModel.isAdminUser) {
        BlockedAccountGateScreen(
            profile = profile,
            messages = userDirectMessages,
            onSendAppeal = viewModel::sendStudentReplyToAdmin,
            onSignOut = onSignOut
        )
        return
    }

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
                            if (secondaryRoute == SecondaryRoute.FORUM && selectedForumThreadId != null) {
                                viewModel.selectForumThread(null)
                            } else {
                                if (secondaryRoute == SecondaryRoute.RESULT) {
                                    viewModel.clearLastExamResult()
                                }
                                secondaryRoute = SecondaryRoute.NONE
                            }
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
                    if (secondaryRoute != SecondaryRoute.NOTIFICATIONS) {
                        IconButton(
                            onClick = { secondaryRoute = SecondaryRoute.NOTIFICATIONS },
                            modifier = Modifier.testTag("topbar_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (totalUnreadNotifications > 0) {
                                        Badge(modifier = Modifier.testTag("topbar_notifications_badge")) {
                                            Text(if (totalUnreadNotifications > 9) "9+" else totalUnreadNotifications.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Notifications"
                                )
                            }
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
                                SecondaryRoute.NOTIFICATIONS -> "Notifications"
                                SecondaryRoute.TOPPERS_LEADERBOARD -> "Toppers Leaderboard"
                                SecondaryRoute.SYLLABUS -> "Syllabus"
                                SecondaryRoute.RECRUITMENTS -> "Recruitments"
                                SecondaryRoute.COMMUNITY -> "Community & Ranks"
                                SecondaryRoute.FORUM -> "Community Forum"
                                SecondaryRoute.SAVED -> "Saved Resources"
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
                        label = {
                            Text(
                                text = AppCopy.navHome(lang),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("nav_dashboard")
                    )
                    NavigationBarItem(
                        selected = currentTab == TopDestination.TESTS,
                        onClick = { currentTab = TopDestination.TESTS },
                        icon = { Icon(Icons.Default.Quiz, contentDescription = AppCopy.navTests(lang)) },
                        label = {
                            Text(
                                text = AppCopy.navTests(lang),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("nav_tests")
                    )
                    NavigationBarItem(
                        selected = currentTab == TopDestination.AI_SOLVER,
                        onClick = { currentTab = TopDestination.AI_SOLVER },
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = AppCopy.navAi(lang)) },
                        label = {
                            Text(
                                text = AppCopy.navAi(lang),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("nav_ai")
                    )
                    NavigationBarItem(
                        selected = currentTab == TopDestination.FITNESS,
                        onClick = { currentTab = TopDestination.FITNESS },
                        icon = { Icon(Icons.Default.DirectionsRun, contentDescription = AppCopy.navFitness(lang)) },
                        label = {
                            Text(
                                text = AppCopy.navFitness(lang),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("nav_fitness")
                    )
                    NavigationBarItem(
                        selected = currentTab == TopDestination.MORE,
                        onClick = { currentTab = TopDestination.MORE },
                        icon = { Icon(Icons.Default.Apps, contentDescription = AppCopy.navMore(lang)) },
                        label = {
                            Text(
                                text = AppCopy.navMore(lang),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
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
                        label = { Text(AppCopy.navHome(lang), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    )
                    NavigationRailItem(
                        selected = currentTab == TopDestination.TESTS,
                        onClick = { currentTab = TopDestination.TESTS },
                        icon = { Icon(Icons.Default.Quiz, contentDescription = null) },
                        label = { Text(AppCopy.navTests(lang), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    )
                    NavigationRailItem(
                        selected = currentTab == TopDestination.AI_SOLVER,
                        onClick = { currentTab = TopDestination.AI_SOLVER },
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                        label = { Text(AppCopy.navAi(lang), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    )
                    NavigationRailItem(
                        selected = currentTab == TopDestination.FITNESS,
                        onClick = { currentTab = TopDestination.FITNESS },
                        icon = { Icon(Icons.Default.DirectionsRun, contentDescription = null) },
                        label = { Text(AppCopy.navFitness(lang), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    )
                    NavigationRailItem(
                        selected = currentTab == TopDestination.MORE,
                        onClick = { currentTab = TopDestination.MORE },
                        icon = { Icon(Icons.Default.Apps, contentDescription = null) },
                        label = { Text(AppCopy.navMore(lang), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                    when (secondaryRoute) {
                        SecondaryRoute.NOTIFICATIONS -> NotificationsScreen(
                            language = lang,
                            notificationsState = notificationsState,
                            lastSeenNotificationMs = prefs.lastSeenNotificationMs,
                            isGuestMode = viewModel.isGuestMode,
                            directMessages = userDirectMessages,
                            onSendDirectReply = viewModel::sendStudentReplyToAdmin,
                            onMarkDirectMessagesRead = viewModel::markDirectMessagesRead,
                            onSignInClick = onExitGuestToAuth,
                            onMarkAllSeen = viewModel::markNotificationsSeen,
                            onNavigateRoute = { route ->
                                when (route) {
                                    "dashboard" -> {
                                        secondaryRoute = SecondaryRoute.NONE
                                        currentTab = TopDestination.DASHBOARD
                                    }
                                    "tests" -> {
                                        secondaryRoute = SecondaryRoute.NONE
                                        currentTab = TopDestination.TESTS
                                    }
                                    "recruitments" -> secondaryRoute = SecondaryRoute.RECRUITMENTS
                                    "forum" -> secondaryRoute = SecondaryRoute.FORUM
                                    "saved" -> secondaryRoute = SecondaryRoute.SAVED
                                    "subscription" -> secondaryRoute = SecondaryRoute.SUBSCRIPTION
                                    "profile" -> secondaryRoute = SecondaryRoute.PROFILE
                                    "toppers" -> secondaryRoute = SecondaryRoute.TOPPERS_LEADERBOARD
                                    else -> {
                                        secondaryRoute = SecondaryRoute.NONE
                                        currentTab = TopDestination.DASHBOARD
                                    }
                                }
                            }
                        )
                        SecondaryRoute.TOPPERS_LEADERBOARD -> ToppersLeaderboardScreen(
                            language = lang,
                            standingsState = topperStandingsState,
                            selectedExamFilter = toppersExamFilter,
                            currentUserId = viewModel.currentUserId ?: profile?.userId ?: "guest",
                            currentUserDistrict = profile?.district.orEmpty(),
                            isGuestMode = viewModel.isGuestMode,
                            hasFullAnalytics = hasFullLeaderboard,
                            onSelectExamFilter = viewModel::selectToppersExamFilter,
                            onStartMockTest = {
                                secondaryRoute = SecondaryRoute.NONE
                                currentTab = TopDestination.TESTS
                            },
                            onSignInClick = onExitGuestToAuth
                        )
                        SecondaryRoute.SYLLABUS -> SyllabusScreen(
                            language = lang,
                            progressList = syllabusProgress,
                            onToggleTopic = viewModel::toggleSyllabusTopic,
                            onOpenSavedResources = { secondaryRoute = SecondaryRoute.SAVED },
                            syllabusTopics = offlineSnapshot.syllabusTopics.ifEmpty { SeedCatalog.syllabusTopics },
                            isOffline = !isOnline,
                            offlineDownloadedAtMs = offlineSnapshot.syllabusDownloadedAtMs,
                            onDownloadForOffline = viewModel::downloadSyllabusAndResourcesForOffline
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
                        SecondaryRoute.FORUM -> CommunityForumScreen(
                            language = lang,
                            currentUserId = viewModel.currentUserId,
                            threadsState = forumThreadsState,
                            selectedThreadId = selectedForumThreadId,
                            repliesState = forumRepliesState,
                            isGuestMode = viewModel.currentUserId == null,
                            onSignInClick = onExitGuestToAuth,
                            onSelectThread = viewModel::selectForumThread,
                            onCreateThread = viewModel::createForumThread,
                            onDeleteThread = viewModel::deleteForumThread,
                            onPostReply = viewModel::postForumReply,
                            onDeleteReply = viewModel::deleteForumReply
                        )
                        SecondaryRoute.SAVED -> SavedResourcesScreen(
                            language = lang,
                            syllabusProgress = syllabusProgress,
                            savedQuestions = savedQuestions,
                            isGuestMode = viewModel.currentUserId == null,
                            onSignInClick = onExitGuestToAuth,
                            onToggleTopic = viewModel::toggleSyllabusTopic,
                            onRemoveSavedQuestion = viewModel::removeSavedQuestion,
                            onUpdateRevisionNote = viewModel::updateSavedQuestionNote,
                            onOpenSyllabus = { secondaryRoute = SecondaryRoute.SYLLABUS },
                            onOpenTests = {
                                secondaryRoute = SecondaryRoute.NONE
                                currentTab = TopDestination.TESTS
                            },
                            cachedSyllabusTopics = offlineSnapshot.syllabusTopics.ifEmpty { SeedCatalog.syllabusTopics },
                            isOffline = !isOnline,
                            lastSyncedAtMs = offlineSnapshot.lastSyncedAtMs,
                            onDownloadForOffline = viewModel::downloadSyllabusAndResourcesForOffline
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
                            plans = effectivePlans,
                            isAuthenticated = viewModel.currentUserId != null,
                            isGatewayConfigured = viewModel.isPaymentGatewayConfigured,
                            isBackendConfigured = viewModel.isBackendConfigured,
                            playCatalogState = playCatalogState,
                            checkoutState = checkoutState,
                            paymentOrders = paymentOrders,
                            onStartPlayCheckout = { plan -> viewModel.startGooglePlayCheckout(hostActivity, plan) },
                            onStartRazorpayCheckout = { plan -> viewModel.startSubscriptionCheckout(hostActivity, plan) },
                            onRestorePlayPurchases = { viewModel.restoreGooglePlayPurchases(userInitiated = true) },
                            onSignInRequired = onExitGuestToAuth,
                            onDismissCheckoutState = viewModel::dismissCheckoutState
                        )
                        SecondaryRoute.ADMIN -> {
                            LaunchedEffect(Unit) {
                                viewModel.verifyAdminAccess()
                            }
                            when (adminAuthState) {
                                is AdminAuthState.Authorized -> SuperAdminConsoleScreen(
                                    users = adminUsers,
                                    isLoadingUsers = isLoadingAdminUsers,
                                    selectedUserDetail = selectedAdminUserDetail,
                                    selectedUserMessages = selectedAdminUserMessages,
                                    subscriptionPacks = subscriptionPacks,
                                    availablePlans = effectivePlans,
                                    allTests = adminAllTests,
                                    selectedTestQuestions = adminSelectedTestQuestions,
                                    isLoadingTestQuestions = isLoadingAdminTestQuestions,
                                    reports = adminReports,
                                    auditLogs = adminAuditLogs,
                                    sentNotifications = adminNotifications,
                                    isSendingNotification = isSendingNotification,
                                    onLoadData = viewModel::loadAdminDashboardData,
                                    onRefreshUsers = viewModel::loadAdminUsers,
                                    onSelectUser = viewModel::selectAdminUser,
                                    onCreateUser = viewModel::adminCreateUser,
                                    onUpdateUserAccess = viewModel::adminUpdateUserAccess,
                                    onDeleteUser = viewModel::adminDeleteUser,
                                    onSendMessageToUser = viewModel::adminSendMessageToUser,
                                    onSeedDemoTest = viewModel::adminSeedDemoTestToFirestore,
                                    onPublishCustomTest = viewModel::adminPublishCustomTest,
                                    onLoadTestQuestions = viewModel::adminLoadTestQuestionsForEdit,
                                    onSaveQuestionAndSolution = viewModel::adminSaveQuestionAndSolution,
                                    onSaveSubscriptionPack = viewModel::adminSaveSubscriptionPack,
                                    onDeleteSubscriptionPack = viewModel::adminDeleteSubscriptionPack,
                                    onImportDefaultPacks = viewModel::adminImportDefaultSubscriptionPacks,
                                    onPublishRecruitment = viewModel::adminPublishRecruitment,
                                    onResolveReport = viewModel::adminResolveReport,
                                    onSendCustomNotification = viewModel::adminSendCustomNotification,
                                    onDeleteNotification = viewModel::adminDeleteNotification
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
                                val resultSavedIds = remember(savedQuestions, summary.bundle.meta.id) {
                                    savedQuestions
                                        .filter { it.testId == summary.bundle.meta.id }
                                        .map { it.questionId }
                                        .toSet()
                                }
                                val canViewSolutionMedia = viewModel.isAdminUser ||
                                    (AppFeatureCatalog.FEATURE_SOLUTION_MEDIA in activeFeatures) ||
                                    summary.bundle.meta.category == "DEMO" ||
                                    !summary.bundle.meta.premium ||
                                    (summary.bundle.meta.id in profile?.grantedTestIds.orEmpty())
                                TestResultScreen(
                                    summary = summary,
                                    language = lang,
                                    candidateName = profile?.username ?: viewModel.currentUserDisplayName.ifBlank { "Cadet" },
                                    isGuestMode = viewModel.isGuestMode,
                                    canViewSolutionMedia = canViewSolutionMedia,
                                    savedQuestionIds = resultSavedIds,
                                    onToggleBookmarkQuestion = { q ->
                                        viewModel.toggleQuestionBookmark(
                                            testId = summary.bundle.meta.id,
                                            testTitle = summary.bundle.meta.title,
                                            question = q
                                        )
                                    },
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
                                    notifications = notifications,
                                    unreadNotificationsCount = totalUnreadNotifications,
                                    isGuestMode = viewModel.isGuestMode,
                                    onSignInClick = onExitGuestToAuth,
                                    onStartContinueLearning = { viewModel.startTest(SeedCatalog.demoTests.first()) },
                                    onOpenTests = { currentTab = TopDestination.TESTS },
                                    onOpenAiSolver = { currentTab = TopDestination.AI_SOLVER },
                                    onOpenFitness = { currentTab = TopDestination.FITNESS },
                                    onOpenSyllabus = { secondaryRoute = SecondaryRoute.SYLLABUS },
                                    onOpenRecruitments = { secondaryRoute = SecondaryRoute.RECRUITMENTS },
                                    onOpenCommunity = { secondaryRoute = SecondaryRoute.COMMUNITY },
                                    onOpenForum = { secondaryRoute = SecondaryRoute.FORUM },
                                    onOpenSavedResources = { secondaryRoute = SecondaryRoute.SAVED },
                                    onOpenNotifications = { secondaryRoute = SecondaryRoute.NOTIFICATIONS },
                                    onOpenLeaderboard = { secondaryRoute = SecondaryRoute.TOPPERS_LEADERBOARD },
                                    onOpenSubscription = { secondaryRoute = SecondaryRoute.SUBSCRIPTION }
                                )
                                TopDestination.TESTS -> TestCategoriesScreen(
                                    language = lang,
                                    isPremiumUser = isPremium,
                                    remoteTests = remoteTests,
                                    savedQuestionsCount = savedQuestions.size,
                                    unlockedTestIds = profile?.grantedTestIds.orEmpty().toSet(),
                                    canAccessPaidTests = viewModel::canAccessTest,
                                    onStartTest = viewModel::startTest,
                                    onUpgradeClick = { secondaryRoute = SecondaryRoute.SUBSCRIPTION },
                                    onOpenSavedResources = { secondaryRoute = SecondaryRoute.SAVED }
                                )
                                TopDestination.AI_SOLVER -> AiSolverScreen(
                                    language = lang,
                                    aiState = aiSolverState,
                                    history = aiHistory,
                                    queriesToday = profile?.aiQueriesToday ?: 0L,
                                    isPremium = viewModel.isAdminUser || (AppFeatureCatalog.FEATURE_UNLIMITED_AI in activeFeatures),
                                    hasPhotoOcrAccess = hasPhotoOcrAccess,
                                    onSolveDoubt = viewModel::solveDoubt
                                )
                                TopDestination.FITNESS -> FitnessTrackerScreen(
                                    language = lang,
                                    logs = fitnessLogs,
                                    aiFitnessState = aiFitnessState,
                                    onAddLog = { type, distM, durSec, notes, distCm ->
                                        viewModel.addFitnessLog(type, distM, durSec, notes, distCm)
                                    },
                                    onDeleteLog = viewModel::deleteFitnessLog,
                                    onRequestAiPlan = viewModel::requestAiFitnessGuidance
                                )
                                TopDestination.MORE -> MoreHubScreen(
                                    language = lang,
                                    isAdmin = viewModel.isAdminUser,
                                    savedResourcesCount = totalSavedCount,
                                    unreadNotificationsCount = totalUnreadNotifications,
                                    onOpenNotifications = { secondaryRoute = SecondaryRoute.NOTIFICATIONS },
                                    onOpenSyllabus = { secondaryRoute = SecondaryRoute.SYLLABUS },
                                    onOpenRecruitments = { secondaryRoute = SecondaryRoute.RECRUITMENTS },
                                    onOpenForum = { secondaryRoute = SecondaryRoute.FORUM },
                                    onOpenSavedResources = { secondaryRoute = SecondaryRoute.SAVED },
                                    onOpenCommunity = { secondaryRoute = SecondaryRoute.COMMUNITY },
                                    onOpenLeaderboard = { secondaryRoute = SecondaryRoute.TOPPERS_LEADERBOARD },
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

@Composable
private fun BlockedAccountGateScreen(
    profile: UserProfile,
    messages: List<AdminDirectMessage>,
    onSendAppeal: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var appealText by remember { mutableStateOf("") }
    val dateFmt = remember { java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.US) }
    val expiryLabel = if (profile.accountStatus == "temp_blocked" && profile.blockedUntilMs > 0L) {
        dateFmt.format(java.util.Date(profile.blockedUntilMs))
    } else {
        null
    }

    androidx.compose.foundation.layout.Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("blocked_account_gate_screen"),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        androidx.compose.material3.Card(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (profile.accountStatus == "temp_blocked") {
                        "Account Temporarily Blocked"
                    } else {
                        "Account Blocked by Admin"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.error
                )
                if (expiryLabel != null) {
                    Text(
                        text = "Blocked until: $expiryLabel",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (profile.blockReason.isNotBlank()) {
                    Text(
                        text = "Reason: ${profile.blockReason}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (messages.isNotEmpty()) {
                    val latest = messages.last()
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "${latest.senderName}: ${latest.text}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                androidx.compose.material3.OutlinedTextField(
                    value = appealText,
                    onValueChange = { if (it.length <= 500) appealText = it },
                    label = { Text("Message Super Admin") },
                    modifier = Modifier.widthIn(min = 200.dp)
                )
                androidx.compose.material3.Button(
                    onClick = {
                        if (appealText.isNotBlank()) {
                            onSendAppeal(appealText)
                            appealText = ""
                        }
                    },
                    enabled = appealText.isNotBlank(),
                    modifier = Modifier.testTag("blocked_send_appeal_button")
                ) {
                    Text("Send Message to Admin")
                }
                androidx.compose.material3.OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("blocked_sign_out_button")
                ) {
                    Text("Sign Out")
                }
            }
        }
    }
}
