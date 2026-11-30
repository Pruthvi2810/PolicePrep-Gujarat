package com.example.viewmodel

import android.app.Activity
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.AppPreferences
import com.example.core.LocalAccountProfile
import com.example.core.OfflineCacheSnapshot
import com.example.core.OfflineResourceCache
import com.example.core.ThemeMode
import com.example.core.UserPrefsState
import com.example.data.AcademyRepository
import com.example.data.AiSolverRepository
import com.example.data.PaymentCallbackBridge
import com.example.data.PaymentRepository
import com.example.data.PaymentService
import com.example.data.PlayBillingCatalogState
import com.example.data.PlayBillingManager
import com.example.data.PlayProductUnavailableException
import com.example.data.PlayPurchaseEvent
import com.example.data.RazorpayCheckoutOutcome
import com.example.data.SeedCatalog
import com.example.model.AcademyNotification
import com.example.model.AdminAuthState
import com.example.model.AdminDirectMessage
import com.example.model.AdminPrivilegeCheck
import com.example.model.AdminUserDetail
import com.example.model.AiConversation
import com.example.model.AppFeatureCatalog
import com.example.model.AuditLog
import com.example.model.CommunityMessage
import com.example.model.ExamQuestion
import com.example.model.ExamTestBundle
import com.example.model.ExamTestRecord
import com.example.model.FitnessLog
import com.example.model.FirestoreSubscriptionPack
import com.example.model.ForumReply
import com.example.model.ForumThread
import com.example.model.LeaderboardEntry
import com.example.model.ModerationReport
import com.example.model.PaymentOrder
import com.example.model.RecruitmentNotice
import com.example.model.SavedQuestion
import com.example.model.SubscriptionPlan
import com.example.model.SyllabusProgress
import com.example.model.TestAttempt
import com.example.model.TopperStanding
import com.example.model.UserPrivateInfo
import com.example.model.UserProfile
import com.example.model.aggregateToppersStandings
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "AcademyVM"
private const val STOP_TIMEOUT_MS = 5000L
private const val GUEST_MAX_AI_QUERIES = 2L

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

data class ActiveExamSession(
    val sessionId: String = UUID.randomUUID().toString(),
    val bundle: ExamTestBundle,
    val currentQuestionIndex: Int = 0,
    val selectedAnswers: Map<String, Set<Int>> = emptyMap(),
    val markedForReview: Set<String> = emptySet(),
    val remainingSeconds: Long = 0L,
    val totalDurationSeconds: Long = 0L,
    val isSubmitting: Boolean = false
)

data class ExamResultSummary(
    val bundle: ExamTestBundle,
    val attempt: TestAttempt,
    val selectedAnswers: Map<String, Set<Int>>,
    val subjectBreakdown: Map<String, Pair<Int, Int>>,
    val negativeDeduction: Double,
    val autoSubmitted: Boolean = false
)

sealed interface CheckoutUiState {
    data object Idle : CheckoutUiState
    data class CreatingOrder(val plan: SubscriptionPlan) : CheckoutUiState
    data class AwaitingPayment(val plan: SubscriptionPlan, val orderId: String) : CheckoutUiState
    data object VerifyingPayment : CheckoutUiState
    data class Success(val planTitle: String, val paymentId: String) : CheckoutUiState
    data class Error(val message: String) : CheckoutUiState
    data class ConfigurationRequired(val plan: SubscriptionPlan, val isPlayStoreFlow: Boolean = false) : CheckoutUiState
    data class PlaySetupRequired(val plan: SubscriptionPlan, val detail: String) : CheckoutUiState
}

class AcademyViewModel(
    private val repository: AcademyRepository?,
    private val aiRepository: AiSolverRepository,
    private val prefs: AppPreferences,
    val currentUserId: String?,
    val currentUserEmail: String,
    val currentUserDisplayName: String,
    val currentUserPhotoUrl: String = "",
    private val initialLocalAccount: LocalAccountProfile? = null,
    private val paymentRepository: PaymentRepository = PaymentRepository(),
    private val offlineCache: OfflineResourceCache? = null,
    private val playBillingManager: PlayBillingManager? = null,
    private val paymentService: PaymentService = PaymentService(paymentRepository)
) : ViewModel() {

    private val cacheScope: String = currentUserId?.takeIf { it.isNotBlank() }
        ?: if (isLocalAccountMode) "local_${initialLocalAccount?.username.orEmpty()}" else "guest"

    val isLocalAccountMode: Boolean
        get() = (currentUserId == null || repository == null) && (initialLocalAccount?.isActive == true)

    val isGuestMode: Boolean
        get() = (currentUserId == null || repository == null) && !isLocalAccountMode

    private fun <T> unwrapFirestoreErrors(flow: kotlinx.coroutines.flow.Flow<T>, label: String): StateFlow<UiState<T>> =
        flow.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val prefsState: StateFlow<UserPrefsState> = prefs.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = UserPrefsState()
    )

    // In-memory / DataStore-backed local states used when in Guest Mode or Manual Local Account Mode (zero Firestore access)
    private val _guestProfile = MutableStateFlow<UiState<UserProfile?>>(
        UiState.Success(
            UserProfile(
                userId = if (initialLocalAccount?.isActive == true) "local_${initialLocalAccount.username}" else "guest_local",
                username = initialLocalAccount?.takeIf { it.isActive }?.username?.ifBlank { "Cadet" } ?: "Guest Cadet",
                targetExam = initialLocalAccount?.takeIf { it.isActive }?.targetExam?.ifBlank { "PSI" } ?: "PSI",
                applyJob = initialLocalAccount?.takeIf { it.isActive }?.applyJob?.ifBlank { "PSI" } ?: "PSI",
                district = initialLocalAccount?.takeIf { it.isActive }?.district?.ifBlank { "Gandhinagar" } ?: "Gandhinagar",
                language = "en",
                role = if (initialLocalAccount?.isActive == true) "local_cadet" else "guest",
                subscriptionTier = "free",
                dailyGoalMinutes = 60L,
                todayStudyMinutes = 15L,
                aiQueriesToday = 0L
            )
        )
    )
    private val _guestPrivateInfo = MutableStateFlow<UiState<UserPrivateInfo?>>(
        UiState.Success(
            if (initialLocalAccount?.isActive == true) {
                UserPrivateInfo(
                    fullName = initialLocalAccount.fullName.ifBlank { initialLocalAccount.username },
                    email = initialLocalAccount.email.ifBlank { initialLocalAccount.contact },
                    mobileNumber = initialLocalAccount.mobileNumber.ifBlank { initialLocalAccount.contact },
                    dob = initialLocalAccount.dob,
                    gender = initialLocalAccount.gender,
                    reservationCategory = initialLocalAccount.reservationCategory.ifBlank { "GENERAL" }
                )
            } else {
                UserPrivateInfo(fullName = "", email = "Guest Preview")
            }
        )
    )
    private val _guestAttempts = MutableStateFlow<UiState<List<TestAttempt>>>(UiState.Success(emptyList()))
    private val _guestFitnessLogs = MutableStateFlow<UiState<List<FitnessLog>>>(
        UiState.Success(
            listOf(
                FitnessLog(
                    id = "guest_run_sample",
                    userId = "guest_local",
                    activityType = "running",
                    distanceMeters = 5000L,
                    durationSeconds = 1410L,
                    paceSecPerKm = 282L,
                    notes = "Sample 5km ground trial (Guest Preview)"
                )
            )
        )
    )
    private val _guestAiHistory = MutableStateFlow<UiState<List<AiConversation>>>(UiState.Success(emptyList()))
    private val _guestSyllabusProgress = MutableStateFlow<UiState<List<SyllabusProgress>>>(UiState.Success(emptyList()))
    private val _guestSavedQuestions = MutableStateFlow<UiState<List<SavedQuestion>>>(UiState.Success(emptyList()))
    private val _guestForumThreads = MutableStateFlow<UiState<List<ForumThread>>>(UiState.Success(SeedCatalog.sampleForumThreads))
    private val _guestLeaderboard = MutableStateFlow<List<LeaderboardEntry>>(SeedCatalog.sampleLeaderboardEntries)

    val userProfile: StateFlow<UiState<UserProfile?>> =
        if (repository != null && currentUserId != null) {
            unwrapFirestoreErrors(repository.observeUserProfile(currentUserId), "profile")
        } else _guestProfile.asStateFlow()

    val userPrivateInfo: StateFlow<UiState<UserPrivateInfo?>> =
        if (repository != null && currentUserId != null) {
            unwrapFirestoreErrors(repository.observeUserPrivateInfo(currentUserId), "private info")
        } else _guestPrivateInfo.asStateFlow()

    val testAttempts: StateFlow<UiState<List<TestAttempt>>> =
        if (repository != null && currentUserId != null) {
            unwrapFirestoreErrors(repository.observeTestAttempts(currentUserId), "test attempts")
        } else _guestAttempts.asStateFlow()

    val remoteTests: StateFlow<UiState<List<ExamTestRecord>>> =
        if (repository != null && currentUserId != null) {
            unwrapFirestoreErrors(repository.observePublishedTests(currentUserId), "tests")
        } else MutableStateFlow<UiState<List<ExamTestRecord>>>(UiState.Success(emptyList())).asStateFlow()

    val fitnessLogs: StateFlow<UiState<List<FitnessLog>>> =
        if (repository != null && currentUserId != null) {
            unwrapFirestoreErrors(repository.observeFitnessLogs(currentUserId), "fitness logs")
        } else _guestFitnessLogs.asStateFlow()

    val aiConversations: StateFlow<UiState<List<AiConversation>>> =
        if (repository != null && currentUserId != null) {
            unwrapFirestoreErrors(repository.observeAiConversations(currentUserId), "AI conversations")
        } else _guestAiHistory.asStateFlow()

    val offlineCacheSnapshot: StateFlow<OfflineCacheSnapshot> =
        (offlineCache?.observeSnapshot(cacheScope) ?: flowOf(OfflineCacheSnapshot()))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = OfflineCacheSnapshot()
            )

    val isDeviceOnline: StateFlow<Boolean> =
        (offlineCache?.observeIsOnline() ?: flowOf(true))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = true
            )

    private val liveSyllabusProgress: StateFlow<UiState<List<SyllabusProgress>>>? =
        if (repository != null && currentUserId != null) {
            unwrapFirestoreErrors(
                repository.observeSyllabusProgress(currentUserId).onEach { list ->
                    offlineCache?.cacheSyllabusProgress(cacheScope, list)
                },
                "syllabus progress"
            )
        } else null

    val syllabusProgress: StateFlow<UiState<List<SyllabusProgress>>> =
        if (liveSyllabusProgress != null) {
            combine(liveSyllabusProgress, offlineCacheSnapshot, isDeviceOnline) { live, snapshot, online ->
                when (live) {
                    is UiState.Success -> live
                    is UiState.Error, is UiState.Loading -> {
                        if (!online || snapshot.hasOfflineContent) {
                            UiState.Success(snapshot.syllabusProgress)
                        } else {
                            live
                        }
                    }
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )
        } else {
            _guestSyllabusProgress.asStateFlow()
        }

    private val liveSavedQuestions: StateFlow<UiState<List<SavedQuestion>>>? =
        if (repository != null && currentUserId != null) {
            unwrapFirestoreErrors(
                repository.observeSavedQuestions(currentUserId).onEach { list ->
                    offlineCache?.cacheSavedQuestions(cacheScope, list)
                },
                "saved questions"
            )
        } else null

    val savedQuestions: StateFlow<UiState<List<SavedQuestion>>> =
        if (liveSavedQuestions != null) {
            combine(liveSavedQuestions, offlineCacheSnapshot, isDeviceOnline) { live, snapshot, online ->
                when (live) {
                    is UiState.Success -> live
                    is UiState.Error, is UiState.Loading -> {
                        if (!online || snapshot.hasOfflineContent) {
                            UiState.Success(snapshot.savedQuestions)
                        } else {
                            live
                        }
                    }
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )
        } else {
            _guestSavedQuestions.asStateFlow()
        }

    val forumThreads: StateFlow<UiState<List<ForumThread>>> =
        if (repository != null && currentUserId != null) {
            unwrapFirestoreErrors(repository.observeForumThreads(currentUserId), "forum threads")
        } else _guestForumThreads.asStateFlow()

    private val _selectedForumThreadId = MutableStateFlow<String?>(null)
    val selectedForumThreadId: StateFlow<String?> = _selectedForumThreadId.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val forumReplies: StateFlow<UiState<List<ForumReply>>> =
        if (repository != null && currentUserId != null) {
            _selectedForumThreadId.flatMapLatest { threadId ->
                if (threadId.isNullOrBlank()) {
                    flowOf(UiState.Success(emptyList()))
                } else {
                    repository.observeForumReplies(threadId, currentUserId)
                        .map<List<ForumReply>, UiState<List<ForumReply>>> { UiState.Success(it) }
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val root = firestoreError ?: error
                            emit(UiState.Error(root.message ?: "Failed to load replies"))
                        }
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Success(emptyList())
            )
        } else {
            MutableStateFlow<UiState<List<ForumReply>>>(UiState.Success(emptyList())).asStateFlow()
        }

    val remoteRecruitments: StateFlow<UiState<List<RecruitmentNotice>>> =
        if (repository != null && currentUserId != null) {
            unwrapFirestoreErrors(repository.observeRecruitments(currentUserId), "recruitments")
        } else MutableStateFlow<UiState<List<RecruitmentNotice>>>(UiState.Success(SeedCatalog.defaultRecruitments)).asStateFlow()

    val academyNotifications: StateFlow<UiState<List<AcademyNotification>>> =
        if (repository != null && currentUserId != null) {
            unwrapFirestoreErrors(repository.observeAcademyNotifications(currentUserId), "notifications")
        } else MutableStateFlow<UiState<List<AcademyNotification>>>(UiState.Success(SeedCatalog.sampleNotifications)).asStateFlow()

    val paymentOrders: StateFlow<UiState<List<PaymentOrder>>> =
        if (repository != null && currentUserId != null) {
            unwrapFirestoreErrors(repository.observePaymentOrders(currentUserId), "payment orders")
        } else MutableStateFlow<UiState<List<PaymentOrder>>>(UiState.Success(emptyList())).asStateFlow()

    private val _selectedRoomId = MutableStateFlow(SeedCatalog.communityRooms.first().id)
    val selectedRoomId: StateFlow<String> = _selectedRoomId.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val roomMessages: StateFlow<UiState<List<CommunityMessage>>> =
        if (repository != null && currentUserId != null) {
            _selectedRoomId.flatMapLatest { roomId ->
                repository.observeRoomMessages(roomId, currentUserId)
                    .map<List<CommunityMessage>, UiState<List<CommunityMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        emit(UiState.Error(root.message ?: "Failed to load room messages"))
                    }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )
        } else {
            _selectedRoomId.map<String, UiState<List<CommunityMessage>>> { roomId ->
                UiState.Success(SeedCatalog.sampleCommunityMessages.filter { it.roomId == roomId })
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Success(SeedCatalog.sampleCommunityMessages)
            )
        }

    private val _leaderboardExam = MutableStateFlow("PSI")
    val leaderboardExam: StateFlow<String> = _leaderboardExam.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val leaderboardEntries: StateFlow<UiState<List<LeaderboardEntry>>> =
        if (repository != null && currentUserId != null) {
            _leaderboardExam.flatMapLatest { exam ->
                repository.observeLeaderboard(exam, currentUserId)
                    .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        emit(UiState.Error(root.message ?: "Failed to load leaderboard"))
                    }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )
        } else {
            _leaderboardExam.flatMapLatest { exam ->
                _guestLeaderboard.map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { list ->
                    UiState.Success(
                        list.filter { it.examType == exam }
                            .sortedWith(compareByDescending<LeaderboardEntry> { it.score }.thenBy { it.timeConsumedSec })
                    )
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Success(SeedCatalog.sampleLeaderboardEntries)
            )
        }

    private val _toppersExamFilter = MutableStateFlow("ALL")
    val toppersExamFilter: StateFlow<String> = _toppersExamFilter.asStateFlow()

    private val allLeaderboardEntries: StateFlow<UiState<List<LeaderboardEntry>>> =
        if (repository != null && currentUserId != null) {
            repository.observeAllLeaderboardEntries(currentUserId)
                .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    emit(UiState.Error(root.message ?: "Failed to load toppers leaderboard"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = UiState.Loading
                )
        } else {
            _guestLeaderboard
                .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = UiState.Success(SeedCatalog.sampleLeaderboardEntries)
                )
        }

    val topperStandings: StateFlow<UiState<List<TopperStanding>>> =
        kotlinx.coroutines.flow.combine(allLeaderboardEntries, _toppersExamFilter) { state, examFilter ->
            when (state) {
                is UiState.Loading -> UiState.Loading
                is UiState.Error -> UiState.Error(state.message)
                is UiState.Success -> UiState.Success(aggregateToppersStandings(state.data, examFilter))
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    private val _activeExam = MutableStateFlow<ActiveExamSession?>(null)
    val activeExam: StateFlow<ActiveExamSession?> = _activeExam.asStateFlow()

    private val _lastExamResult = MutableStateFlow<ExamResultSummary?>(null)
    val lastExamResult: StateFlow<ExamResultSummary?> = _lastExamResult.asStateFlow()

    private var timerJob: Job? = null

    private val _aiSolverState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val aiSolverState: StateFlow<AiStreamState> = _aiSolverState.asStateFlow()

    private val _aiFitnessState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val aiFitnessState: StateFlow<AiStreamState> = _aiFitnessState.asStateFlow()

    private val _adminReports = MutableStateFlow<List<ModerationReport>>(emptyList())
    val adminReports: StateFlow<List<ModerationReport>> = _adminReports.asStateFlow()

    private val _adminAuditLogs = MutableStateFlow<List<AuditLog>>(emptyList())
    val adminAuditLogs: StateFlow<List<AuditLog>> = _adminAuditLogs.asStateFlow()

    private val _adminNotifications = MutableStateFlow<List<AcademyNotification>>(emptyList())
    val adminNotifications: StateFlow<List<AcademyNotification>> = _adminNotifications.asStateFlow()

    private val _isSendingNotification = MutableStateFlow(false)
    val isSendingNotification: StateFlow<Boolean> = _isSendingNotification.asStateFlow()

    private val _actionBanner = MutableStateFlow<String?>(null)
    val actionBanner: StateFlow<String?> = _actionBanner.asStateFlow()

    private val _adminAuthState = MutableStateFlow<AdminAuthState>(AdminAuthState.Unverified)
    val adminAuthState: StateFlow<AdminAuthState> = _adminAuthState.asStateFlow()

    val isAdminUser: Boolean
        get() = !isGuestMode && !isLocalAccountMode && (_adminAuthState.value is AdminAuthState.Authorized)

    private val isAuthorizedAdminSession: Boolean
        get() = _adminAuthState.value is AdminAuthState.Authorized

    val subscriptionPacks: StateFlow<List<FirestoreSubscriptionPack>> =
        if (repository != null && currentUserId != null) {
            repository.observeSubscriptionPacks(currentUserId)
                .catch { emit(emptyList()) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = emptyList()
                )
        } else {
            MutableStateFlow<List<FirestoreSubscriptionPack>>(emptyList()).asStateFlow()
        }

    val effectiveSubscriptionPlans: StateFlow<List<SubscriptionPlan>> =
        subscriptionPacks.map { packs ->
            val activePacks = packs.filter { it.active }
            if (activePacks.isEmpty()) {
                SeedCatalog.subscriptionPlans
            } else {
                val converted = activePacks.map { it.toSubscriptionPlan() }
                val hasFree = converted.any { it.id.equals("free", ignoreCase = true) || it.priceInr == 0 }
                if (hasFree) converted else listOf(SeedCatalog.subscriptionPlans.first()) + converted
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = SeedCatalog.subscriptionPlans
        )

    val activePackFeatures: StateFlow<Set<String>> =
        combine(userProfile, subscriptionPacks, _adminAuthState) { profileState, packs, adminState ->
            val profile = (profileState as? UiState.Success)?.data
            AppFeatureCatalog.resolveActiveFeatures(
                profile = profile,
                packs = packs,
                isAdmin = adminState is AdminAuthState.Authorized
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptySet()
        )

    val userDirectMessages: StateFlow<List<AdminDirectMessage>> =
        if (repository != null && currentUserId != null) {
            repository.observeAdminDirectMessages(currentUserId, currentUserId)
                .catch { emit(emptyList()) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = emptyList()
                )
        } else {
            MutableStateFlow<List<AdminDirectMessage>>(emptyList()).asStateFlow()
        }

    val unreadDirectMessagesCount: StateFlow<Int> =
        userDirectMessages.map { list ->
            list.count { it.senderRole == "admin" && !it.readByUser }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = 0
        )

    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    private val _isLoadingAdminUsers = MutableStateFlow(false)
    val isLoadingAdminUsers: StateFlow<Boolean> = _isLoadingAdminUsers.asStateFlow()

    private val _selectedAdminUserId = MutableStateFlow<String?>(null)
    private val _selectedAdminUserDetail = MutableStateFlow<AdminUserDetail?>(null)
    val selectedAdminUserDetail: StateFlow<AdminUserDetail?> = _selectedAdminUserDetail.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val selectedAdminUserMessages: StateFlow<List<AdminDirectMessage>> =
        if (repository != null && currentUserId != null) {
            _selectedAdminUserId.flatMapLatest { targetUid ->
                if (targetUid.isNullOrBlank()) flowOf(emptyList())
                else repository.observeAdminDirectMessages(targetUid, currentUserId).catch { emit(emptyList()) }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )
        } else {
            MutableStateFlow<List<AdminDirectMessage>>(emptyList()).asStateFlow()
        }

    private val _adminAllTests = MutableStateFlow<List<ExamTestRecord>>(emptyList())
    val adminAllTests: StateFlow<List<ExamTestRecord>> = _adminAllTests.asStateFlow()

    private val _adminSelectedTestQuestions = MutableStateFlow<List<ExamQuestion>>(emptyList())
    val adminSelectedTestQuestions: StateFlow<List<ExamQuestion>> = _adminSelectedTestQuestions.asStateFlow()

    private val _isLoadingAdminTestQuestions = MutableStateFlow(false)
    val isLoadingAdminTestQuestions: StateFlow<Boolean> = _isLoadingAdminTestQuestions.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _checkoutState = MutableStateFlow<CheckoutUiState>(CheckoutUiState.Idle)
    val checkoutState: StateFlow<CheckoutUiState> = _checkoutState.asStateFlow()

    val isPaymentGatewayConfigured: Boolean
        get() = paymentService.isConfigured()

    val isBackendConfigured: Boolean
        get() = paymentService.isBackendConfigured()

    val playCatalogState: StateFlow<PlayBillingCatalogState> =
        playBillingManager?.catalogState ?: MutableStateFlow(
            PlayBillingCatalogState(statusMessage = "Google Play Billing available on signed-in mobile devices.")
        ).asStateFlow()

    private var activeCheckoutOrderId: String? = null
    private var activeCheckoutPlan: SubscriptionPlan? = null
    private val verifiedPlayTokensInSession = mutableSetOf<String>()

    init {
        if (repository != null && currentUserId != null) {
            viewModelScope.launch {
                val pending = initialLocalAccount?.takeIf { it.hasAccount && it.pendingCloudSync }
                val initResult = repository.ensureUserProfileInitialized(
                    defaultName = currentUserDisplayName.ifBlank { "Cadet Aspirant" },
                    email = currentUserEmail,
                    photoUrl = currentUserPhotoUrl,
                    pendingRegistration = pending
                )
                if (pending != null && initResult.isSuccess) {
                    prefs.markCloudSyncCompleted()
                    _actionBanner.value = "Account created and synced with Firestore!"
                }
                verifyAdminAccess()
                val currentPrefs = prefsState.value
                repository.syncFcmSubscriptions(
                    notificationsEnabled = currentPrefs.notificationsEnabled,
                    examAlertsEnabled = currentPrefs.examAlertsEnabled
                )
            }
        }
        if (offlineCache != null) {
            viewModelScope.launch {
                val cached = offlineCache.observeSnapshot(cacheScope).first()
                if (cached.syllabusTopics.isEmpty()) {
                    offlineCache.cacheSyllabusDocuments(
                        userScope = cacheScope,
                        topics = SeedCatalog.syllabusTopics,
                        markDownloaded = false
                    )
                }
                if (repository == null || currentUserId == null) {
                    if (cached.syllabusProgress.isNotEmpty()) {
                        _guestSyllabusProgress.value = UiState.Success(cached.syllabusProgress)
                    }
                    if (cached.savedQuestions.isNotEmpty()) {
                        _guestSavedQuestions.value = UiState.Success(cached.savedQuestions)
                    }
                }
            }
        }
        viewModelScope.launch {
            PaymentCallbackBridge.outcomes.collect { outcome ->
                handleRazorpayOutcome(outcome)
            }
        }
        if (playBillingManager != null && repository != null && currentUserId != null) {
            playBillingManager.connectAndLoadProducts()
            viewModelScope.launch {
                playBillingManager.purchaseEvents.collect { event ->
                    handlePlayPurchaseEvent(event)
                }
            }
        }
    }

    fun refreshProfile() {
        val repo = repository ?: return
        if (currentUserId == null) return
        viewModelScope.launch {
            val res = repo.ensureUserProfileInitialized(
                defaultName = currentUserDisplayName.ifBlank { "Cadet Aspirant" },
                email = currentUserEmail,
                photoUrl = currentUserPhotoUrl
            )
            if (res.isFailure) {
                _actionBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to refresh Firestore profile."
            }
        }
    }

    fun verifyAdminAccess() {
        val repo = repository
        if (repo == null || currentUserId == null || isGuestMode || isLocalAccountMode) {
            _adminAuthState.value = AdminAuthState.Denied(
                check = AdminPrivilegeCheck(isSignedIn = false),
                reason = "Guest and local accounts cannot access the Admin Console. Sign in with an authorized Google Admin account."
            )
            return
        }
        viewModelScope.launch {
            _adminAuthState.value = AdminAuthState.Verifying
            val result = repo.verifyAdminAccess()
            result.onSuccess { check ->
                _adminAuthState.value = if (check.isAuthorized) {
                    AdminAuthState.Authorized(check)
                } else {
                    AdminAuthState.Denied(
                        check = check,
                        reason = "Access denied: '${check.email.ifBlank { check.uid }}' lacks Firebase Auth admin custom claims or an approved Firestore admin role."
                    )
                }
            }.onFailure { err ->
                _adminAuthState.value = AdminAuthState.Denied(
                    check = AdminPrivilegeCheck(
                        isSignedIn = true,
                        uid = currentUserId,
                        email = currentUserEmail
                    ),
                    reason = err.localizedMessage ?: "Failed to verify admin claims and Firestore role."
                )
            }
        }
    }

    fun clearBanner() {
        _actionBanner.value = null
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefs.setLanguage(language) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setNotificationsEnabled(enabled)
            if (repository != null && currentUserId != null) {
                repository.syncFcmSubscriptions(
                    notificationsEnabled = enabled,
                    examAlertsEnabled = prefsState.value.examAlertsEnabled
                )
            }
        }
    }

    fun replayLaunchIntro() {
        viewModelScope.launch { prefs.setLaunchIntroSeen(false) }
    }

    fun markNotificationsSeen(latestTimestampMs: Long) {
        viewModelScope.launch {
            prefs.markNotificationsSeen(latestTimestampMs)
        }
    }

    fun markBroadcastDelivered(notificationId: String) {
        viewModelScope.launch {
            prefs.markBroadcastDelivered(notificationId)
        }
    }

    fun selectRoom(roomId: String) {
        _selectedRoomId.value = roomId
    }

    fun selectLeaderboardExam(examType: String) {
        _leaderboardExam.value = examType
    }

    fun selectToppersExamFilter(examType: String) {
        _toppersExamFilter.value = examType
    }

    fun updateProfile(
        username: String,
        targetExam: String,
        district: String,
        language: AppLanguage,
        fullName: String,
        mobileNumber: String,
        dob: String,
        gender: String,
        applyJob: String = "PSI",
        reservationCategory: String = "GENERAL",
        email: String? = null
    ) {
        viewModelScope.launch { prefs.setLanguage(language) }
        if (repository == null || currentUserId == null) {
            val cleanedUser = username.trim().ifBlank { "cadet" }.take(30)
            val current = (_guestProfile.value as? UiState.Success)?.data ?: UserProfile()
            val currentPriv = (_guestPrivateInfo.value as? UiState.Success)?.data ?: UserPrivateInfo()
            val resolvedEmail = email?.trim()?.take(120) ?: currentPriv.email
            _guestProfile.value = UiState.Success(
                current.copy(
                    username = cleanedUser,
                    targetExam = targetExam,
                    applyJob = applyJob,
                    district = district,
                    language = language.code
                )
            )
            _guestPrivateInfo.value = UiState.Success(
                UserPrivateInfo(
                    fullName = fullName.trim().take(80),
                    email = resolvedEmail,
                    mobileNumber = mobileNumber.trim().take(20),
                    dob = dob.trim().take(20),
                    gender = gender,
                    reservationCategory = reservationCategory
                )
            )
            if (isLocalAccountMode) {
                viewModelScope.launch {
                    prefs.saveLocalAccount(
                        LocalAccountProfile(
                            hasAccount = true,
                            isActive = true,
                            pendingCloudSync = true,
                            username = cleanedUser,
                            fullName = fullName.trim().take(80),
                            mobileNumber = mobileNumber.trim().take(20),
                            email = resolvedEmail,
                            contact = mobileNumber.trim().take(120),
                            targetExam = targetExam,
                            applyJob = applyJob,
                            reservationCategory = reservationCategory,
                            district = district,
                            gender = gender,
                            dob = dob.trim().take(20)
                        )
                    )
                }
                _actionBanner.value = "Account profile saved on this device."
            } else {
                _actionBanner.value = "Guest preview updated locally. Sign in with Google to save."
            }
            return
        }
        viewModelScope.launch {
            _isSavingProfile.value = true
            val result = repository.updateStudentProfile(
                username = username,
                targetExam = targetExam,
                district = district,
                language = language.code,
                fullName = fullName,
                mobileNumber = mobileNumber,
                dob = dob,
                gender = gender,
                applyJob = applyJob,
                reservationCategory = reservationCategory,
                email = email
            )
            _isSavingProfile.value = false
            _actionBanner.value = if (result.isSuccess) {
                "Profile updated in Firestore."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to update profile."
            }
        }
    }

    // --- ONLINE EXAMINATION ENGINE ---
    fun canAccessTest(meta: ExamTestRecord): Boolean {
        if (!meta.premium || isAuthorizedAdminSession) return true
        val profile = (userProfile.value as? UiState.Success)?.data ?: return false
        if (profile.isCurrentlyBlocked()) return false
        if (profile.grantedTestIds.contains(meta.id)) return true
        val features = activePackFeatures.value
        return when (meta.category) {
            "TOPIC" -> AppFeatureCatalog.FEATURE_TOPIC_DRILLS in features ||
                AppFeatureCatalog.FEATURE_ALL_MOCK_TESTS in features
            else -> AppFeatureCatalog.FEATURE_ALL_MOCK_TESTS in features
        }
    }

    fun startTest(bundle: ExamTestBundle) {
        val currentProfile = (userProfile.value as? UiState.Success)?.data
        if (currentProfile?.isCurrentlyBlocked() == true && !isAuthorizedAdminSession) {
            _actionBanner.value = "Account access is temporarily restricted. Contact Academy Admin."
            return
        }
        if (!canAccessTest(bundle.meta)) {
            _actionBanner.value = "Upgrade to a Pro plan or request manual Admin access to unlock this test."
            return
        }
        timerJob?.cancel()
        val seedIds = rememberSeedIds()
        val isCustomRemote = bundle.meta.id !in seedIds
        val totalSec = (bundle.meta.durationMinutes.coerceAtLeast(1L)) * 60L

        if (repository != null && currentUserId != null && isCustomRemote) {
            viewModelScope.launch {
                val remoteResult = kotlinx.coroutines.withTimeoutOrNull(4500L) {
                    repository.fetchTestQuestionsOnce(bundle.meta.id)
                }
                val resolvedQuestions = remoteResult?.getOrNull()?.takeIf { it.isNotEmpty() } ?: bundle.questions
                launchExamSession(bundle.copy(questions = resolvedQuestions), totalSec, fetchInBackground = false)
            }
        } else {
            launchExamSession(bundle, totalSec, fetchInBackground = repository != null && currentUserId != null)
        }
    }

    private fun rememberSeedIds(): Set<String> =
        SeedCatalog.demoTests.map { it.meta.id }.toSet()

    private fun launchExamSession(
        bundle: ExamTestBundle,
        totalSec: Long,
        fetchInBackground: Boolean
    ) {
        val deadlineMs = System.currentTimeMillis() + totalSec * 1000L
        _activeExam.value = ActiveExamSession(
            sessionId = UUID.randomUUID().toString(),
            bundle = bundle,
            currentQuestionIndex = 0,
            selectedAnswers = emptyMap(),
            markedForReview = emptySet(),
            remainingSeconds = totalSec,
            totalDurationSeconds = totalSec,
            isSubmitting = false
        )
        if (fetchInBackground && repository != null && currentUserId != null) {
            viewModelScope.launch {
                repository.fetchTestQuestionsOnce(bundle.meta.id).onSuccess { remoteQuestions ->
                    val current = _activeExam.value
                    if (
                        remoteQuestions.isNotEmpty() &&
                        current != null &&
                        current.bundle.meta.id == bundle.meta.id &&
                        current.selectedAnswers.isEmpty() &&
                        current.currentQuestionIndex == 0
                    ) {
                        _activeExam.value = current.copy(
                            bundle = current.bundle.copy(questions = remoteQuestions)
                        )
                    }
                }
            }
        }
        timerJob = viewModelScope.launch {
            while (true) {
                delay(250L)
                val current = _activeExam.value ?: break
                if (current.isSubmitting) break
                val remainingMs = deadlineMs - System.currentTimeMillis()
                val nextRemainingSec = if (remainingMs <= 0L) 0L else (remainingMs + 999L) / 1000L
                if (nextRemainingSec <= 0L) {
                    if (current.remainingSeconds != 0L) {
                        _activeExam.value = current.copy(remainingSeconds = 0L)
                    }
                    submitActiveTest(autoSubmitted = true)
                    break
                } else if (nextRemainingSec != current.remainingSeconds) {
                    _activeExam.value = current.copy(remainingSeconds = nextRemainingSec)
                }
            }
        }
    }

    fun navigateToQuestion(index: Int) {
        val current = _activeExam.value ?: return
        if (index in current.bundle.questions.indices) {
            _activeExam.value = current.copy(currentQuestionIndex = index)
        }
    }

    fun selectOption(questionId: String, optionIndex: Int, multiSelect: Boolean) {
        val current = _activeExam.value ?: return
        val existing = current.selectedAnswers[questionId] ?: emptySet()
        val updated = if (multiSelect) {
            if (optionIndex in existing) existing - optionIndex else existing + optionIndex
        } else {
            if (existing == setOf(optionIndex)) emptySet() else setOf(optionIndex)
        }
        val newMap = current.selectedAnswers.toMutableMap()
        if (updated.isEmpty()) newMap.remove(questionId) else newMap[questionId] = updated
        _activeExam.value = current.copy(selectedAnswers = newMap)
    }

    fun toggleMarkForReview(questionId: String) {
        val current = _activeExam.value ?: return
        val updated = if (questionId in current.markedForReview) {
            current.markedForReview - questionId
        } else {
            current.markedForReview + questionId
        }
        _activeExam.value = current.copy(markedForReview = updated)
    }

    fun cancelActiveTest() {
        timerJob?.cancel()
        _activeExam.value = null
    }

    fun submitActiveTest(autoSubmitted: Boolean = false) {
        val current = _activeExam.value ?: return
        if (current.isSubmitting) return
        timerJob?.cancel()
        _activeExam.value = current.copy(isSubmitting = true)

        val bundle = current.bundle
        val questions = bundle.questions
        val marksPerQuestion = if (questions.isNotEmpty()) bundle.meta.totalMarks / questions.size else 1.0
        val negative = bundle.meta.negativeMarking

        var correct = 0L
        var incorrect = 0L
        var unattempted = 0L
        val subjectStats = mutableMapOf<String, Pair<Int, Int>>()

        for (q in questions) {
            val chosen = current.selectedAnswers[q.id].orEmpty()
            val prev = subjectStats[q.subject] ?: (0 to 0)
            if (chosen.isEmpty()) {
                unattempted++
                subjectStats[q.subject] = prev.first to (prev.second + 1)
            } else if (chosen == q.correctIndexSet) {
                correct++
                subjectStats[q.subject] = (prev.first + 1) to (prev.second + 1)
            } else {
                incorrect++
                subjectStats[q.subject] = prev.first to (prev.second + 1)
            }
        }

        val negativeDeduction = String.format("%.2f", incorrect * negative).toDouble()
        val obtained = (correct * marksPerQuestion) - negativeDeduction
        val attempted = correct + incorrect
        val accuracy = if (attempted > 0) (correct.toDouble() / attempted.toDouble()) * 100.0 else 0.0
        val consumedSec = (current.totalDurationSeconds - current.remainingSeconds).coerceAtLeast(1L)

        val attempt = TestAttempt(
            id = "att_${UUID.randomUUID().toString().take(8)}",
            userId = currentUserId ?: "guest_local",
            testId = bundle.meta.id,
            testTitle = bundle.meta.title,
            category = bundle.meta.category,
            subject = bundle.meta.subject,
            totalMarks = bundle.meta.totalMarks,
            obtainedMarks = String.format("%.2f", obtained).toDouble(),
            correctCount = correct,
            incorrectCount = incorrect,
            unattemptedCount = unattempted,
            accuracyPercent = String.format("%.1f", accuracy).toDouble(),
            timeConsumedSec = consumedSec,
            status = "completed"
        )

        if (repository == null || currentUserId == null) {
            val existingList = (_guestAttempts.value as? UiState.Success)?.data.orEmpty()
            val updatedList = listOf(attempt) + existingList
            _guestAttempts.value = UiState.Success(updatedList)
            val currentProf = (_guestProfile.value as? UiState.Success)?.data
                ?: UserProfile(username = if (isLocalAccountMode) currentUserDisplayName else "Guest Cadet")
            val scores = updatedList.map { it.obtainedMarks }
            _guestProfile.value = UiState.Success(
                currentProf.copy(
                    totalTests = updatedList.size.toLong(),
                    avgScore = scores.average(),
                    highestScore = (scores.maxOrNull() ?: 0.0).coerceAtLeast(0.0),
                    accuracyPercent = updatedList.map { it.accuracyPercent }.average(),
                    todayStudyMinutes = currentProf.todayStudyMinutes + (consumedSec / 60L).coerceAtLeast(5L)
                )
            )
            _guestLeaderboard.value = _guestLeaderboard.value + LeaderboardEntry(
                id = "guest_lb_${attempt.id}",
                userId = currentProf.userId,
                username = "${currentProf.username} (You)",
                district = currentProf.district,
                examType = bundle.meta.examType,
                testId = bundle.meta.id,
                testTitle = bundle.meta.title,
                score = attempt.obtainedMarks,
                accuracyPercent = attempt.accuracyPercent,
                timeConsumedSec = consumedSec
            )
            _lastExamResult.value = ExamResultSummary(
                bundle = bundle,
                attempt = attempt,
                selectedAnswers = current.selectedAnswers,
                subjectBreakdown = subjectStats,
                negativeDeduction = negativeDeduction,
                autoSubmitted = autoSubmitted
            )
            _activeExam.value = null
            if (autoSubmitted) {
                _actionBanner.value = "Time expired — test automatically submitted."
            }
            return
        }

        val profile = (userProfile.value as? UiState.Success)?.data
        val existingAttempts = (testAttempts.value as? UiState.Success)?.data.orEmpty()

        viewModelScope.launch {
            val res = repository.submitTestAttempt(
                attempt = attempt,
                username = profile?.username ?: "cadet",
                district = profile?.district ?: "Gandhinagar",
                examType = bundle.meta.examType,
                currentAttempts = existingAttempts
            )
            _lastExamResult.value = ExamResultSummary(
                bundle = bundle,
                attempt = attempt,
                selectedAnswers = current.selectedAnswers,
                subjectBreakdown = subjectStats,
                negativeDeduction = negativeDeduction,
                autoSubmitted = autoSubmitted
            )
            _activeExam.value = null
            if (res.isFailure) {
                _actionBanner.value = "Result shown locally; cloud sync error: ${res.exceptionOrNull()?.localizedMessage}"
            } else if (autoSubmitted) {
                _actionBanner.value = "Time expired — test automatically submitted."
            }
        }
    }

    fun clearLastExamResult() {
        _lastExamResult.value = null
    }

    // --- AI DOUBT SOLVER ---
    fun solveDoubt(question: String, subject: String, imageBitmap: Bitmap? = null) {
        if (question.isBlank() && imageBitmap == null) {
            _aiSolverState.value = AiStreamState.Error("Please type a question or attach a question photo.")
            return
        }

        if (repository == null || currentUserId == null) {
            val limit = if (isLocalAccountMode) 5L else GUEST_MAX_AI_QUERIES
            val used = ((_guestProfile.value as? UiState.Success)?.data?.aiQueriesToday ?: 0L)
            if (used >= limit) {
                _aiSolverState.value = AiStreamState.Error(
                    if (isLocalAccountMode) {
                        "Device account preview limit reached ($limit queries). Sign in with Google for daily cloud AI Doubt Solver."
                    } else {
                        "Guest limit reached ($GUEST_MAX_AI_QUERIES free previews). Create an account or sign in with Google for more AI Doubt Solver queries."
                    }
                )
                return
            }
        } else {
            val profile = (userProfile.value as? UiState.Success)?.data
            val features = activePackFeatures.value
            val isUnlimited = isAuthorizedAdminSession || (AppFeatureCatalog.FEATURE_UNLIMITED_AI in features)
            val used = profile?.aiQueriesToday ?: 0L
            if (!isUnlimited && used >= 5L) {
                _aiSolverState.value = AiStreamState.Error(
                    "Daily AI limit (5/day) reached. Subscribe to a pack with Unlimited AI Doubt Solver."
                )
                return
            }
            if (imageBitmap != null &&
                profile?.isPaidSubscriber() == true &&
                AppFeatureCatalog.FEATURE_PHOTO_OCR !in features &&
                !isAuthorizedAdminSession
            ) {
                _aiSolverState.value = AiStreamState.Error(
                    "Your current pack does not include Photo OCR solving. Upgrade to a Pro pack with Photo OCR."
                )
                return
            }
        }

        val lang = prefsState.value.language
        viewModelScope.launch {
            _aiSolverState.value = AiStreamState.Loading
            var finalAnswer = ""
            try {
                aiRepository.solveQuestionStream(question, subject, lang, imageBitmap)
                    .collect { partial ->
                        finalAnswer = partial
                        _aiSolverState.value = AiStreamState.Streaming(partial)
                    }
                _aiSolverState.value = AiStreamState.Success(finalAnswer)
                if (repository == null || currentUserId == null) {
                    val cur = (_guestProfile.value as? UiState.Success)?.data ?: UserProfile(username = "Cadet")
                    _guestProfile.value = UiState.Success(cur.copy(aiQueriesToday = cur.aiQueriesToday + 1L))
                    val curList = (_guestAiHistory.value as? UiState.Success)?.data.orEmpty()
                    _guestAiHistory.value = UiState.Success(
                        listOf(
                            AiConversation(
                                id = "local_ai_${System.currentTimeMillis()}",
                                subject = subject,
                                questionText = question.ifBlank { "[Image Question]" },
                                answerText = finalAnswer,
                                language = lang.code
                            )
                        ) + curList
                    )
                } else {
                    repository.saveAiConversation(
                        subject = subject,
                        questionText = question.ifBlank { "[Image Question]" },
                        answerText = finalAnswer,
                        language = lang.code
                    )
                }
            } catch (e: TimeoutCancellationException) {
                _aiSolverState.value = AiStreamState.Error("Gemini AI timed out after 60 seconds. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiSolverState.value = AiStreamState.Error(e.localizedMessage ?: "AI Doubt Solver failed.")
            }
        }
    }

    // --- PHYSICAL FITNESS ---
    fun addFitnessLog(
        activityType: String,
        distanceMeters: Long,
        durationSeconds: Long,
        notes: String,
        distanceCentimeters: Long = distanceMeters * 100L
    ) {
        val resolvedCm = distanceCentimeters.coerceIn(0L, 10_000_000L)
        val resolvedMeters = if (distanceMeters > 0L) distanceMeters.coerceIn(0L, 100_000L)
        else ((resolvedCm + 50L) / 100L).coerceIn(0L, 100_000L)

        if (repository == null || currentUserId == null) {
            val pace = if (resolvedCm > 0L && durationSeconds > 0L) {
                ((durationSeconds * 100_000.0) / resolvedCm).toLong().coerceIn(0L, 3600L)
            } else 0L
            val newLog = FitnessLog(
                id = "local_fit_${System.currentTimeMillis()}",
                userId = if (isLocalAccountMode) "local_cadet" else "guest_local",
                activityType = activityType,
                distanceMeters = resolvedMeters,
                distanceCentimeters = resolvedCm,
                durationSeconds = durationSeconds,
                paceSecPerKm = pace,
                notes = notes
            )
            val existing = (_guestFitnessLogs.value as? UiState.Success)?.data.orEmpty()
            _guestFitnessLogs.value = UiState.Success(listOf(newLog) + existing)
            _actionBanner.value = "Logged in Guest preview. Sign in to save permanently to Firestore."
            return
        }
        viewModelScope.launch {
            val res = repository.addFitnessLog(
                activityType = activityType,
                distanceMeters = resolvedMeters,
                durationSeconds = durationSeconds,
                notes = notes,
                distanceCentimeters = resolvedCm
            )
            _actionBanner.value = if (res.isSuccess) {
                "Physical fitness session saved to Firestore!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save fitness session."
            }
        }
    }

    fun deleteFitnessLog(logId: String) {
        if (repository == null || currentUserId == null) {
            val existing = (_guestFitnessLogs.value as? UiState.Success)?.data.orEmpty()
            _guestFitnessLogs.value = UiState.Success(existing.filterNot { it.id == logId })
            return
        }
        viewModelScope.launch { repository.deleteFitnessLog(logId) }
    }

    fun requestAiFitnessGuidance(gender: String) {
        if (isGuestMode) {
            _aiFitnessState.value = AiStreamState.Error(
                "Create an account or sign in to generate personalized AI Physical Training Schedules."
            )
            return
        }
        val profile = (userProfile.value as? UiState.Success)?.data
        val logs = (fitnessLogs.value as? UiState.Success)?.data.orEmpty()
        val summary = if (logs.isEmpty()) {
            "No runs or jumps logged yet. Starting fresh."
        } else {
            logs.take(5).joinToString("\n") {
                if (it.activityType == "long_jump" || it.activityType == "high_jump") {
                    "- ${it.activityType}: ${String.format("%.2f", it.effectiveDistanceMetersDecimal)}m"
                } else {
                    "- ${it.activityType}: ${it.distanceMeters}m in ${it.durationSeconds}s (pace ${it.paceSecPerKm}s/km)"
                }
            }
        }
        val lang = prefsState.value.language
        viewModelScope.launch {
            _aiFitnessState.value = AiStreamState.Loading
            var finalPlan = ""
            try {
                aiRepository.generateFitnessPlanStream(
                    targetExam = profile?.targetExam ?: "PSI",
                    gender = gender,
                    recentRunsSummary = summary,
                    language = lang
                ).collect { chunk ->
                    finalPlan = chunk
                    _aiFitnessState.value = AiStreamState.Streaming(chunk)
                }
                _aiFitnessState.value = AiStreamState.Success(finalPlan)
            } catch (e: TimeoutCancellationException) {
                _aiFitnessState.value = AiStreamState.Error("Fitness guidance timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiFitnessState.value = AiStreamState.Error(e.localizedMessage ?: "Could not generate AI fitness plan.")
            }
        }
    }

    // --- SYLLABUS & OFFLINE CACHE ---
    fun downloadSyllabusAndResourcesForOffline() {
        val topics = SeedCatalog.syllabusTopics
        val currentProgress = (syllabusProgress.value as? UiState.Success)?.data.orEmpty()
        val currentSaved = (savedQuestions.value as? UiState.Success)?.data.orEmpty()
        val cache = offlineCache
        if (cache == null) {
            _actionBanner.value = "Offline cache is unavailable on this session."
            return
        }
        viewModelScope.launch {
            cache.cacheAllOfflineResources(
                userScope = cacheScope,
                topics = topics,
                progress = currentProgress,
                questions = currentSaved
            )
            val totalSaved = currentSaved.size + currentProgress.count { it.bookmarked }
            _actionBanner.value = "Downloaded ${topics.size} syllabus guides & $totalSaved saved resources for offline viewing."
        }
    }

    fun toggleSyllabusTopic(topicId: String, examId: String, subjectId: String, completed: Boolean, bookmarked: Boolean) {
        if (repository == null || currentUserId == null) {
            val list = (_guestSyllabusProgress.value as? UiState.Success)?.data.orEmpty().toMutableList()
            list.removeAll { it.topicId == topicId }
            list.add(
                SyllabusProgress(
                    id = topicId,
                    userId = if (isLocalAccountMode) "local_cadet" else "guest_local",
                    topicId = topicId,
                    examId = examId,
                    subjectId = subjectId,
                    completed = completed,
                    bookmarked = bookmarked
                )
            )
            _guestSyllabusProgress.value = UiState.Success(list)
            viewModelScope.launch {
                offlineCache?.cacheSyllabusProgress(cacheScope, list)
            }
            return
        }
        val optimisticList = (syllabusProgress.value as? UiState.Success)?.data.orEmpty().toMutableList().apply {
            removeAll { it.topicId == topicId }
            add(
                SyllabusProgress(
                    id = topicId,
                    userId = currentUserId,
                    topicId = topicId,
                    examId = examId,
                    subjectId = subjectId,
                    completed = completed,
                    bookmarked = bookmarked
                )
            )
        }
        viewModelScope.launch {
            offlineCache?.cacheSyllabusProgress(cacheScope, optimisticList)
            repository.toggleSyllabusTopic(topicId, examId, subjectId, completed, bookmarked)
        }
    }

    // --- SAVED QUESTIONS BOOKMARKING ---
    private fun makeBookmarkId(testId: String, questionId: String): String {
        val cleanTest = testId.ifBlank { "demo_test" }.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(60)
        val cleanQ = questionId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(60)
        return "${cleanTest}__${cleanQ}"
    }

    fun toggleQuestionBookmark(testId: String, testTitle: String, question: ExamQuestion) {
        val resolvedTestId = testId.ifBlank { question.testId.ifBlank { "demo_test" } }
        val bookmarkId = makeBookmarkId(resolvedTestId, question.id)
        val currentSaved = (savedQuestions.value as? UiState.Success)?.data.orEmpty()
        val alreadySaved = currentSaved.any { it.id == bookmarkId || (it.testId == resolvedTestId && it.questionId == question.id) }

        if (repository == null || currentUserId == null) {
            val list = currentSaved.toMutableList()
            if (alreadySaved) {
                list.removeAll { it.id == bookmarkId || (it.testId == resolvedTestId && it.questionId == question.id) }
                _actionBanner.value = "Removed question from Saved Resources."
            } else {
                list.add(
                    0,
                    SavedQuestion(
                        id = bookmarkId,
                        userId = if (isLocalAccountMode) "local_cadet" else "guest_local",
                        questionId = question.id,
                        testId = resolvedTestId,
                        testTitle = testTitle.ifBlank { "Mock Test" },
                        subject = question.subject,
                        topic = question.topic,
                        questionEn = question.questionEn,
                        questionGu = question.questionGu,
                        optionsEn = question.optionsEn,
                        optionsGu = question.optionsGu,
                        correctIndices = question.correctIndices,
                        explanationEn = question.explanationEn,
                        explanationGu = question.explanationGu
                    )
                )
                _actionBanner.value = "Saved locally for revision. Sign in to sync across devices."
            }
            _guestSavedQuestions.value = UiState.Success(list)
            viewModelScope.launch {
                offlineCache?.cacheSavedQuestions(cacheScope, list)
            }
            return
        }

        val optimisticSaved = currentSaved.toMutableList().apply {
            if (alreadySaved) {
                removeAll { it.id == bookmarkId || (it.testId == resolvedTestId && it.questionId == question.id) }
            } else {
                add(
                    0,
                    SavedQuestion(
                        id = bookmarkId,
                        userId = currentUserId,
                        questionId = question.id,
                        testId = resolvedTestId,
                        testTitle = testTitle.ifBlank { "Mock Test" },
                        subject = question.subject,
                        topic = question.topic,
                        questionEn = question.questionEn,
                        questionGu = question.questionGu,
                        optionsEn = question.optionsEn,
                        optionsGu = question.optionsGu,
                        correctIndices = question.correctIndices,
                        explanationEn = question.explanationEn,
                        explanationGu = question.explanationGu
                    )
                )
            }
        }
        viewModelScope.launch {
            offlineCache?.cacheSavedQuestions(cacheScope, optimisticSaved)
            val res = if (alreadySaved) {
                repository.removeQuestionBookmark(bookmarkId)
            } else {
                repository.saveQuestionBookmark(resolvedTestId, testTitle, question)
            }
            _actionBanner.value = when {
                res.isFailure -> res.exceptionOrNull()?.localizedMessage ?: "Failed to update bookmark."
                alreadySaved -> "Removed from Saved Resources."
                else -> "Question saved to Saved Resources!"
            }
        }
    }

    fun removeSavedQuestion(bookmarkId: String) {
        if (repository == null || currentUserId == null) {
            val list = (_guestSavedQuestions.value as? UiState.Success)?.data.orEmpty().filterNot { it.id == bookmarkId }
            _guestSavedQuestions.value = UiState.Success(list)
            viewModelScope.launch {
                offlineCache?.cacheSavedQuestions(cacheScope, list)
            }
            _actionBanner.value = "Bookmark removed."
            return
        }
        val optimistic = (savedQuestions.value as? UiState.Success)?.data.orEmpty().filterNot { it.id == bookmarkId }
        viewModelScope.launch {
            offlineCache?.cacheSavedQuestions(cacheScope, optimistic)
            val res = repository.removeQuestionBookmark(bookmarkId)
            if (res.isFailure) {
                _actionBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to remove bookmark."
            } else {
                _actionBanner.value = "Removed from Saved Resources."
            }
        }
    }

    fun updateSavedQuestionNote(bookmarkId: String, note: String) {
        if (repository == null || currentUserId == null) {
            val list = (_guestSavedQuestions.value as? UiState.Success)?.data.orEmpty()
                .map { if (it.id == bookmarkId) it.copy(revisionNote = note.trim().take(500)) else it }
            _guestSavedQuestions.value = UiState.Success(list)
            viewModelScope.launch {
                offlineCache?.cacheSavedQuestions(cacheScope, list)
            }
            _actionBanner.value = "Revision note updated."
            return
        }
        val optimistic = (savedQuestions.value as? UiState.Success)?.data.orEmpty()
            .map { if (it.id == bookmarkId) it.copy(revisionNote = note.trim().take(500)) else it }
        viewModelScope.launch {
            offlineCache?.cacheSavedQuestions(cacheScope, optimistic)
            val res = repository.updateQuestionRevisionNote(bookmarkId, note)
            _actionBanner.value = if (res.isSuccess) {
                "Revision note saved to Firestore."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save note."
            }
        }
    }

    // --- COMMUNITY FORUM ---
    fun selectForumThread(threadId: String?) {
        _selectedForumThreadId.value = threadId
    }

    fun createForumThread(
        threadType: String,
        examType: String,
        subject: String,
        title: String,
        body: String
    ) {
        if (repository == null || currentUserId == null) {
            _actionBanner.value = "Sign in with Google to post questions or study tips in the Community Forum."
            return
        }
        val profile = (userProfile.value as? UiState.Success)?.data
        val username = profile?.username ?: "cadet"
        viewModelScope.launch {
            val res = repository.createForumThread(
                authorUsername = username,
                threadType = threadType,
                examType = examType,
                subject = subject,
                title = title,
                body = body
            )
            _actionBanner.value = if (res.isSuccess) {
                "Thread published to Community Forum!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to publish thread."
            }
        }
    }

    fun deleteForumThread(threadId: String) {
        if (repository == null || currentUserId == null) return
        viewModelScope.launch {
            val res = repository.deleteForumThread(threadId)
            if (res.isSuccess) {
                if (_selectedForumThreadId.value == threadId) {
                    _selectedForumThreadId.value = null
                }
                _actionBanner.value = "Thread deleted."
            } else {
                _actionBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete thread."
            }
        }
    }

    fun postForumReply(threadId: String, body: String) {
        if (repository == null || currentUserId == null) {
            _actionBanner.value = "Sign in with Google to reply to forum threads."
            return
        }
        val profile = (userProfile.value as? UiState.Success)?.data
        val username = profile?.username ?: "cadet"
        viewModelScope.launch {
            val res = repository.postForumReply(threadId, username, body)
            if (res.isFailure) {
                _actionBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to post reply."
            }
        }
    }

    fun deleteForumReply(threadId: String, replyId: String) {
        if (repository == null || currentUserId == null) return
        viewModelScope.launch {
            val res = repository.deleteForumReply(threadId, replyId)
            if (res.isFailure) {
                _actionBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete reply."
            }
        }
    }

    // --- COMMUNITY CHAT ---
    fun sendCommunityMessage(text: String) {
        if (repository == null || currentUserId == null) {
            _actionBanner.value = "Community posting requires Google Sign-In to verify your account."
            return
        }
        val profile = (userProfile.value as? UiState.Success)?.data
        val username = profile?.username ?: "cadet"
        val roomId = _selectedRoomId.value
        viewModelScope.launch {
            val res = repository.sendCommunityMessage(roomId, username, text)
            if (res.isFailure) {
                _actionBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not send message."
            }
        }
    }

    fun deleteCommunityMessage(messageId: String) {
        if (repository == null || currentUserId == null) return
        val roomId = _selectedRoomId.value
        viewModelScope.launch { repository.deleteOwnMessage(roomId, messageId) }
    }

    fun reportCommunityMessage(messageId: String, reason: String) {
        if (repository == null || currentUserId == null) {
            _actionBanner.value = "Sign in with Google to submit moderation reports."
            return
        }
        val roomId = _selectedRoomId.value
        viewModelScope.launch {
            val res = repository.reportMessage(roomId, messageId, reason)
            _actionBanner.value = if (res.isSuccess) {
                "Message reported to Academy moderators."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Report failed."
            }
        }
    }

    // --- DIRECT STUDENT <-> ADMIN MESSAGING ---
    fun markDirectMessagesRead() {
        val repo = repository ?: return
        val uid = currentUserId ?: return
        val messages = userDirectMessages.value
        if (messages.none { it.senderRole == "admin" && !it.readByUser }) return
        viewModelScope.launch {
            repo.markDirectMessagesReadByUser(uid, messages)
        }
    }

    fun sendStudentReplyToAdmin(text: String) {
        val repo = repository
        val uid = currentUserId
        if (repo == null || uid == null) {
            _actionBanner.value = "Sign in with Google to message Academy Admin."
            return
        }
        val senderName = (userProfile.value as? UiState.Success)?.data?.username
            ?.takeIf { it.isNotBlank() }
            ?: currentUserDisplayName.ifBlank { "Cadet" }
        viewModelScope.launch {
            val res = repo.sendAdminDirectMessage(
                targetUserId = uid,
                senderRole = "student",
                senderName = senderName,
                text = text
            )
            if (res.isFailure) {
                _actionBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to send message."
            }
        }
    }

    // --- ADMIN ---
    fun loadAdminDashboardData() {
        if (!isAuthorizedAdminSession || repository == null) return
        viewModelScope.launch {
            repository.adminFetchReports().onSuccess { _adminReports.value = it }
            repository.adminFetchAuditLogs().onSuccess { _adminAuditLogs.value = it }
            repository.adminFetchNotifications().onSuccess { _adminNotifications.value = it }
            repository.adminFetchAllTests().onSuccess { _adminAllTests.value = it }
        }
        loadAdminUsers()
    }

    fun loadAdminUsers() {
        if (!isAuthorizedAdminSession || repository == null) return
        viewModelScope.launch {
            _isLoadingAdminUsers.value = true
            repository.adminFetchAllUsers()
                .onSuccess { list ->
                    _adminUsers.value = list
                    val selectedId = _selectedAdminUserDetail.value?.user?.userId
                    if (!selectedId.isNullOrBlank()) {
                        list.firstOrNull { it.userId == selectedId || it.id == selectedId }?.let { updated ->
                            _selectedAdminUserDetail.value = _selectedAdminUserDetail.value?.copy(user = updated)
                        }
                    }
                }
                .onFailure { err ->
                    _actionBanner.value = err.localizedMessage ?: "Failed to load users."
                }
            _isLoadingAdminUsers.value = false
        }
    }

    fun selectAdminUser(user: UserProfile?) {
        if (user == null || !isAuthorizedAdminSession || repository == null) {
            _selectedAdminUserId.value = null
            _selectedAdminUserDetail.value = null
            return
        }
        val uid = user.userId.ifBlank { user.id }
        _selectedAdminUserId.value = uid
        _selectedAdminUserDetail.value = AdminUserDetail(user = user, isLoading = true)
        viewModelScope.launch {
            repository.adminFetchUserDetail(user)
                .onSuccess { detail ->
                    if (_selectedAdminUserId.value == uid) {
                        _selectedAdminUserDetail.value = detail
                    }
                }
                .onFailure { err ->
                    if (_selectedAdminUserId.value == uid) {
                        _selectedAdminUserDetail.value = AdminUserDetail(
                            user = user,
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "Unable to load user activity logs."
                        )
                    }
                }
        }
    }

    fun adminCreateUser(
        username: String,
        fullName: String,
        email: String,
        mobile: String,
        targetExam: String,
        district: String,
        makePaid: Boolean,
        tierId: String = "monthly"
    ) {
        if (!isAuthorizedAdminSession || repository == null) return
        viewModelScope.launch {
            val res = repository.adminCreateManagedUser(
                username = username,
                fullName = fullName,
                email = email,
                mobile = mobile,
                targetExam = targetExam,
                district = district,
                makePaid = makePaid,
                tierId = tierId
            )
            _actionBanner.value = if (res.isSuccess) {
                "User '${username.trim()}' created successfully."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to create user."
            }
            loadAdminUsers()
            repository.adminFetchAuditLogs().onSuccess { _adminAuditLogs.value = it }
        }
    }

    fun adminUpdateUserAccess(
        targetUser: UserProfile,
        subscriptionTier: String,
        manualPaidAccess: Boolean,
        grantedTestIds: List<String>,
        accountStatus: String,
        blockedUntilMs: Long,
        blockReason: String
    ) {
        if (!isAuthorizedAdminSession || repository == null) return
        viewModelScope.launch {
            val res = repository.adminUpdateUserAccessAndStatus(
                targetUser = targetUser,
                subscriptionTier = subscriptionTier,
                manualPaidAccess = manualPaidAccess,
                grantedTestIds = grantedTestIds,
                accountStatus = accountStatus,
                blockedUntilMs = blockedUntilMs,
                blockReason = blockReason
            )
            _actionBanner.value = if (res.isSuccess) {
                "Updated access & status for @${targetUser.username}."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to update user."
            }
            loadAdminUsers()
            repository.adminFetchAuditLogs().onSuccess { _adminAuditLogs.value = it }
        }
    }

    fun adminDeleteUser(user: UserProfile) {
        if (!isAuthorizedAdminSession || repository == null) return
        val uid = user.userId.ifBlank { user.id }
        viewModelScope.launch {
            val res = repository.adminDeleteUser(uid, user.username)
            if (res.isSuccess) {
                if (_selectedAdminUserId.value == uid) {
                    selectAdminUser(null)
                }
                _actionBanner.value = "User @${user.username} deleted."
                loadAdminUsers()
                repository.adminFetchAuditLogs().onSuccess { _adminAuditLogs.value = it }
            } else {
                _actionBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete user."
            }
        }
    }

    fun adminSendMessageToUser(userId: String, text: String) {
        if (!isAuthorizedAdminSession || repository == null) return
        val adminName = (userProfile.value as? UiState.Success)?.data?.username
            ?.takeIf { it.isNotBlank() }
            ?: currentUserDisplayName.ifBlank { "Super Admin" }
        viewModelScope.launch {
            val res = repository.sendAdminDirectMessage(
                targetUserId = userId,
                senderRole = "admin",
                senderName = adminName,
                text = text
            )
            if (res.isFailure) {
                _actionBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to send message."
            }
        }
    }

    fun adminSaveSubscriptionPack(pack: FirestoreSubscriptionPack) {
        if (!isAuthorizedAdminSession || repository == null) return
        viewModelScope.launch {
            val res = repository.adminUpsertSubscriptionPack(pack)
            _actionBanner.value = if (res.isSuccess) {
                "Subscription pack '${pack.nameEn}' saved & applied app-wide!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save pack."
            }
            repository.adminFetchAuditLogs().onSuccess { _adminAuditLogs.value = it }
        }
    }

    fun adminDeleteSubscriptionPack(packId: String) {
        if (!isAuthorizedAdminSession || repository == null) return
        viewModelScope.launch {
            val res = repository.adminDeleteSubscriptionPack(packId)
            _actionBanner.value = if (res.isSuccess) {
                "Subscription pack removed."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to delete pack."
            }
            repository.adminFetchAuditLogs().onSuccess { _adminAuditLogs.value = it }
        }
    }

    fun adminImportDefaultSubscriptionPacks() {
        if (!isAuthorizedAdminSession || repository == null) return
        viewModelScope.launch {
            SeedCatalog.subscriptionPlans.filter { it.priceInr > 0 }.forEach { plan ->
                val features = when (plan.id) {
                    "monthly" -> listOf(
                        AppFeatureCatalog.FEATURE_ALL_MOCK_TESTS,
                        AppFeatureCatalog.FEATURE_TOPIC_DRILLS,
                        AppFeatureCatalog.FEATURE_UNLIMITED_AI,
                        AppFeatureCatalog.FEATURE_PHOTO_OCR,
                        AppFeatureCatalog.FEATURE_SOLUTION_MEDIA,
                        AppFeatureCatalog.FEATURE_FULL_LEADERBOARD
                    )
                    else -> AppFeatureCatalog.allFeatureKeys.toList()
                }
                val days = when (plan.id) {
                    "monthly" -> 30
                    "quarterly" -> 90
                    else -> 365
                }
                repository.adminUpsertSubscriptionPack(
                    FirestoreSubscriptionPack(
                        id = plan.id,
                        nameEn = plan.nameEn,
                        nameGu = plan.nameGu,
                        priceInr = plan.priceInr,
                        originalPriceInr = plan.originalPriceInr,
                        durationDays = days,
                        durationLabel = plan.durationLabel,
                        badge = plan.badge.orEmpty(),
                        featureKeys = features,
                        customFeatures = plan.features,
                        active = true,
                        playProductId = plan.playProductId
                    )
                )
            }
            _actionBanner.value = "Default Academy packs imported to Firestore for live editing."
        }
    }

    fun adminSeedDemoTestToFirestore() {
        if (!isAuthorizedAdminSession || repository == null) return
        viewModelScope.launch {
            val res = repository.adminSeedDemoTestWithQuestions()
            _actionBanner.value = if (res.isSuccess) {
                "20-question Demo Mock Test seeded to Firestore."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to seed demo test."
            }
            loadAdminDashboardData()
        }
    }

    fun adminPublishTest(
        title: String,
        examType: String,
        category: String,
        subject: String,
        difficulty: String,
        durationMin: Long,
        totalMarks: Double,
        premium: Boolean
    ) {
        if (!isAuthorizedAdminSession || repository == null) return
        viewModelScope.launch {
            val demoQuestions = SeedCatalog.demoTests.first().questions
            val res = repository.adminPublishTest(
                test = ExamTestRecord(
                    title = title,
                    titleGu = title,
                    category = category,
                    examType = examType,
                    subject = subject,
                    difficulty = difficulty,
                    durationMinutes = durationMin,
                    totalMarks = totalMarks,
                    negativeMarking = 0.25,
                    premium = premium,
                    published = true,
                    questionCount = demoQuestions.size.toLong()
                ),
                questions = demoQuestions
            )
            _actionBanner.value = if (res.isSuccess) "Test & ${demoQuestions.size} questions published to Firestore." else res.exceptionOrNull()?.localizedMessage
            loadAdminDashboardData()
        }
    }

    fun adminPublishCustomTest(
        testMeta: ExamTestRecord,
        questions: List<ExamQuestion>
    ) {
        if (!isAuthorizedAdminSession || repository == null) return
        viewModelScope.launch {
            val res = repository.adminPublishTest(testMeta, questions)
            _actionBanner.value = if (res.isSuccess) {
                "Published '${testMeta.title}' with ${questions.size} questions!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to publish test series."
            }
            loadAdminDashboardData()
        }
    }

    fun adminLoadTestQuestionsForEdit(testId: String) {
        if (!isAuthorizedAdminSession || repository == null) return
        viewModelScope.launch {
            _isLoadingAdminTestQuestions.value = true
            repository.adminFetchTestQuestions(testId)
                .onSuccess { list -> _adminSelectedTestQuestions.value = list }
                .onFailure { err ->
                    _actionBanner.value = err.localizedMessage ?: "Failed to load questions."
                }
            _isLoadingAdminTestQuestions.value = false
        }
    }

    fun adminSaveQuestionAndSolution(testId: String, question: ExamQuestion) {
        if (!isAuthorizedAdminSession || repository == null) return
        viewModelScope.launch {
            val res = repository.adminUpdateQuestionAndSolution(testId, question)
            if (res.isSuccess) {
                _actionBanner.value = "Question ${question.orderIndex + 1} & solution media saved!"
                adminLoadTestQuestionsForEdit(testId)
                repository.adminFetchAllTests().onSuccess { _adminAllTests.value = it }
                repository.adminFetchAuditLogs().onSuccess { _adminAuditLogs.value = it }
            } else {
                _actionBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save solution."
            }
        }
    }

    fun adminPublishRecruitment(
        title: String,
        department: String,
        advtNo: String,
        examType: String,
        vacancies: String,
        lastDate: String,
        officialSource: Boolean
    ) {
        if (!isAuthorizedAdminSession || repository == null) return
        viewModelScope.launch {
            val res = repository.adminPublishRecruitment(
                RecruitmentNotice(
                    title = title,
                    department = department,
                    advtNo = advtNo,
                    examType = examType,
                    lastDate = lastDate,
                    vacancies = vacancies,
                    eligibility = "As per official recruitment notification.",
                    officialUrl = "https://ojas.gujarat.gov.in",
                    officialSource = officialSource,
                    published = true
                )
            )
            _actionBanner.value = if (res.isSuccess) "Recruitment notice published." else res.exceptionOrNull()?.localizedMessage
            loadAdminDashboardData()
        }
    }

    fun adminResolveReport(report: ModerationReport, removeMessage: Boolean) {
        if (!isAuthorizedAdminSession || repository == null) return
        viewModelScope.launch {
            val res = repository.adminResolveReport(report, removeMessage)
            _actionBanner.value = if (res.isSuccess) "Moderation action recorded in audit log." else res.exceptionOrNull()?.localizedMessage
            loadAdminDashboardData()
        }
    }

    fun adminSendCustomNotification(
        title: String,
        body: String,
        category: String,
        targetRoute: String,
        targetAudience: String = "all",
        priority: String = "normal"
    ) {
        if (!isAuthorizedAdminSession || repository == null) {
            _actionBanner.value = "Admin authorization required to broadcast notifications."
            return
        }
        val sender = (userProfile.value as? UiState.Success)?.data?.username
            ?.takeIf { it.isNotBlank() }
            ?: currentUserDisplayName.ifBlank { "Academy Admin" }
        viewModelScope.launch {
            _isSendingNotification.value = true
            val res = repository.adminSendCustomNotification(
                title = title,
                body = body,
                category = category,
                targetRoute = targetRoute,
                targetAudience = targetAudience,
                priority = priority,
                senderUsername = sender
            )
            _isSendingNotification.value = false
            _actionBanner.value = if (res.isSuccess) {
                "Notification sent to all app users!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to send notification."
            }
            loadAdminDashboardData()
        }
    }

    fun adminDeleteNotification(notificationId: String) {
        if (!isAuthorizedAdminSession || repository == null) return
        viewModelScope.launch {
            val res = repository.adminDeleteNotification(notificationId)
            _actionBanner.value = if (res.isSuccess) {
                "Notification removed."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to delete notification."
            }
            loadAdminDashboardData()
        }
    }

    // --- RAZORPAY SUBSCRIPTION CHECKOUT ---
    fun startSubscriptionCheckout(activity: Activity?, plan: SubscriptionPlan) {
        if (plan.priceInr <= 0) return
        if (currentUserId == null || repository == null || isGuestMode || isLocalAccountMode) {
            _checkoutState.value = CheckoutUiState.Error(
                "Please sign in with Google before purchasing a subscription."
            )
            return
        }
        if (!paymentService.isConfigured()) {
            _checkoutState.value = CheckoutUiState.ConfigurationRequired(plan)
            return
        }
        if (activity == null) {
            _checkoutState.value = CheckoutUiState.Error(
                "Unable to launch Razorpay checkout without an active screen."
            )
            return
        }
        viewModelScope.launch {
            _checkoutState.value = CheckoutUiState.CreatingOrder(plan)
            val privateData = (userPrivateInfo.value as? UiState.Success)?.data
            val profileData = (userProfile.value as? UiState.Success)?.data
            val email = privateData?.email?.takeIf { it.isNotBlank() } ?: currentUserEmail
            val phone = privateData?.mobileNumber.orEmpty()
            val name = privateData?.fullName?.takeIf { it.isNotBlank() }
                ?: profileData?.username?.takeIf { it.isNotBlank() }
                ?: currentUserDisplayName

            val launchResult = paymentService.initiateCheckout(
                activity = activity,
                plan = plan,
                userEmail = email,
                userPhone = phone,
                userName = name
            )
            launchResult.onFailure { err ->
                activeCheckoutOrderId = null
                activeCheckoutPlan = null
                _checkoutState.value = CheckoutUiState.Error(
                    err.localizedMessage ?: "Unable to open Razorpay payment sheet."
                )
            }.onSuccess { order ->
                activeCheckoutOrderId = order.orderId
                activeCheckoutPlan = plan
                _checkoutState.value = CheckoutUiState.AwaitingPayment(
                    plan = plan,
                    orderId = order.orderId
                )
            }
        }
    }

    private fun handleRazorpayOutcome(outcome: RazorpayCheckoutOutcome) {
        when (outcome) {
            is RazorpayCheckoutOutcome.Success -> {
                val expectedOrderId = activeCheckoutOrderId
                val orderId = outcome.orderId.ifBlank { expectedOrderId.orEmpty() }
                val planTitle = activeCheckoutPlan?.nameEn ?: "Pro Subscription"
                activeCheckoutOrderId = null
                activeCheckoutPlan = null

                viewModelScope.launch {
                    _checkoutState.value = CheckoutUiState.VerifyingPayment
                    repository?.markOrderPendingVerification(orderId, outcome.paymentId)
                    val verifyResult = paymentService.verifyPaymentSuccess(
                        orderId = orderId,
                        paymentId = outcome.paymentId,
                        signature = outcome.signature,
                        expectedOrderId = expectedOrderId
                    )
                    verifyResult.onSuccess { res ->
                        if (res.verified) {
                            _checkoutState.value = CheckoutUiState.Success(
                                planTitle = planTitle,
                                paymentId = res.paymentId
                            )
                            _actionBanner.value = "$planTitle activated!"
                        } else {
                            _checkoutState.value = CheckoutUiState.Error(
                                "Server rejected payment signature verification."
                            )
                        }
                    }.onFailure { err ->
                        _checkoutState.value = CheckoutUiState.Error(
                            err.localizedMessage ?: "Failed to verify payment with server."
                        )
                    }
                }
            }

            is RazorpayCheckoutOutcome.Failure -> {
                val orderId = outcome.orderId?.takeIf { it.isNotBlank() } ?: activeCheckoutOrderId
                activeCheckoutOrderId = null
                activeCheckoutPlan = null
                if (!orderId.isNullOrBlank()) {
                    viewModelScope.launch {
                        repository?.markOrderFailed(orderId)
                    }
                }
                val description = outcome.description.takeIf { it.isNotBlank() }
                    ?: "Payment cancelled or failed (code ${outcome.code})."
                _checkoutState.value = CheckoutUiState.Error(description)
            }
        }
    }

    // --- GOOGLE PLAY BILLING ---
    fun startGooglePlayCheckout(activity: Activity?, plan: SubscriptionPlan) {
        if (plan.priceInr <= 0 || plan.playProductId.isBlank()) return
        if (currentUserId == null || repository == null || isGuestMode || isLocalAccountMode) {
            _checkoutState.value = CheckoutUiState.Error(
                "Please sign in with Google before purchasing a Google Play subscription."
            )
            return
        }
        if (playBillingManager == null || activity == null) {
            _checkoutState.value = CheckoutUiState.Error(
                "Google Play Billing is unavailable in this session."
            )
            return
        }
        val launchResult = playBillingManager.launchSubscriptionFlow(
            activity = activity,
            plan = plan,
            firebaseUid = currentUserId
        )
        launchResult.onFailure { err ->
            when (err) {
                is PlayProductUnavailableException -> {
                    _checkoutState.value = CheckoutUiState.PlaySetupRequired(
                        plan = err.plan,
                        detail = err.message ?: "Play Console subscription product not active yet."
                    )
                }
                else -> {
                    _checkoutState.value = CheckoutUiState.Error(
                        err.localizedMessage ?: "Unable to start Google Play checkout."
                    )
                }
            }
        }
    }

    fun restoreGooglePlayPurchases(userInitiated: Boolean = true) {
        if (currentUserId == null || repository == null || isGuestMode || isLocalAccountMode) {
            if (userInitiated) {
                _actionBanner.value = "Sign in with Google to restore Play Store purchases."
            }
            return
        }
        playBillingManager?.queryActivePurchases(userInitiated = userInitiated)
    }

    private fun handlePlayPurchaseEvent(event: PlayPurchaseEvent) {
        when (event) {
            is PlayPurchaseEvent.Purchased -> {
                val purchase = event.purchase
                val productId = purchase.products.firstOrNull().orEmpty()
                val livePlans = effectiveSubscriptionPlans.value
                val plan = livePlans.firstOrNull { it.playProductId == productId }
                    ?: SeedCatalog.subscriptionPlans.firstOrNull { it.playProductId == productId }
                    ?: livePlans.firstOrNull { it.priceInr > 0 }
                    ?: return

                if (purchase.purchaseToken in verifiedPlayTokensInSession && !event.userInitiatedRestore) {
                    return
                }
                if (!event.userInitiatedRestore && purchase.isAcknowledged &&
                    (userProfile.value as? UiState.Success)?.data?.subscriptionTier == plan.id
                ) {
                    return
                }

                if (!paymentRepository.isBackendConfigured()) {
                    _checkoutState.value = CheckoutUiState.ConfigurationRequired(
                        plan = plan,
                        isPlayStoreFlow = true
                    )
                    return
                }

                viewModelScope.launch {
                    _checkoutState.value = CheckoutUiState.VerifyingPayment
                    val verifyResult = paymentRepository.verifyPlaySubscription(
                        planId = plan.id,
                        productId = productId.ifBlank { plan.playProductId },
                        purchaseToken = purchase.purchaseToken,
                        orderId = purchase.orderId.orEmpty()
                    )
                    verifyResult.onSuccess { res ->
                        if (res.verified) {
                            verifiedPlayTokensInSession.add(purchase.purchaseToken)
                            playBillingManager?.acknowledgePurchaseIfNeeded(purchase)
                            _checkoutState.value = CheckoutUiState.Success(
                                planTitle = plan.nameEn,
                                paymentId = res.orderId.ifBlank { purchase.orderId.orEmpty() }
                            )
                            _actionBanner.value = "${plan.nameEn} activated via Google Play!"
                        } else {
                            _checkoutState.value = CheckoutUiState.Error(
                                "Google Play purchase could not be verified."
                            )
                        }
                    }.onFailure { err ->
                        _checkoutState.value = CheckoutUiState.Error(
                            err.localizedMessage ?: "Failed to verify Google Play purchase."
                        )
                    }
                }
            }

            is PlayPurchaseEvent.Pending -> {
                _checkoutState.value = CheckoutUiState.Error(
                    "Payment is pending confirmation from Google Play (e.g., UPI or bank processing). Your Pro plan will unlock automatically once confirmed."
                )
            }

            PlayPurchaseEvent.Cancelled -> {
                if (_checkoutState.value is CheckoutUiState.AwaitingPayment ||
                    _checkoutState.value is CheckoutUiState.CreatingOrder
                ) {
                    _checkoutState.value = CheckoutUiState.Idle
                }
                _actionBanner.value = "Google Play checkout cancelled."
            }

            is PlayPurchaseEvent.NoActivePurchases -> {
                if (event.userInitiated) {
                    _actionBanner.value = "No active Google Play subscriptions found for this account."
                }
            }

            is PlayPurchaseEvent.Error -> {
                _checkoutState.value = CheckoutUiState.Error(event.message)
            }
        }
    }

    fun dismissCheckoutState() {
        _checkoutState.value = CheckoutUiState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        playBillingManager?.destroy()
    }
}
