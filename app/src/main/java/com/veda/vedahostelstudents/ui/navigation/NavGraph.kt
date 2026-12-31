package com.veda.vedahostelstudents.ui.navigation
import androidx.navigation.compose.currentBackStackEntryAsState
import com.veda.vedahostelstudents.ui.components.OfflineStatus
import com.veda.vedahostelstudents.ui.components.rememberTabFeedback
import androidx.compose.foundation.layout.Column

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import com.veda.vedahostelstudents.ui.components.fluidPageDepth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.firebase.auth.FirebaseAuth
import com.veda.vedahostelstudents.data.repository.HostelRepository
import com.veda.vedahostelstudents.data.repository.StudentAttendanceRepository
import com.veda.vedahostelstudents.reminder.LocalCheckReminder
import com.veda.vedahostelstudents.ui.components.BottomTab
import com.veda.vedahostelstudents.ui.components.VedaBottomBar
import com.veda.vedahostelstudents.ui.screens.activation.AccountActivationScreen
import com.veda.vedahostelstudents.ui.screens.activation.ActivationSuccessScreen
import com.veda.vedahostelstudents.ui.screens.activation.SecureAccountScreen
import com.veda.vedahostelstudents.ui.screens.activity.ActivityScreen
import com.veda.vedahostelstudents.ui.screens.activity.AttendanceHistoryScreen
import com.veda.vedahostelstudents.ui.screens.attendance.AttendanceSuccessScreen
import com.veda.vedahostelstudents.ui.screens.attendance.MarkAttendanceScreen
import com.veda.vedahostelstudents.ui.screens.auth.ForgotPasswordScreen
import com.veda.vedahostelstudents.ui.screens.auth.LoginScreen
import com.veda.vedahostelstudents.ui.screens.hostel.HostelContactsScreen
import com.veda.vedahostelstudents.ui.screens.hostel.HostelNoticesScreen
import com.veda.vedahostelstudents.ui.screens.hostel.HostelScreen
import com.veda.vedahostelstudents.ui.screens.mess.MessMenuScreen
import com.veda.vedahostelstudents.ui.screens.onboarding.OnboardingScreen
import com.veda.vedahostelstudents.ui.screens.profile.AboutVedaScreen
import com.veda.vedahostelstudents.ui.screens.profile.AccountDetailsScreen
import com.veda.vedahostelstudents.ui.screens.profile.AppearanceScreen
import com.veda.vedahostelstudents.ui.screens.profile.HelpFeedbackScreen
import com.veda.vedahostelstudents.ui.screens.profile.NotificationsScreen
import com.veda.vedahostelstudents.ui.screens.profile.ProfileScreen
import com.veda.vedahostelstudents.ui.screens.profile.MyReportsScreen
import com.veda.vedahostelstudents.ui.screens.profile.ReportProblemScreen
import com.veda.vedahostelstudents.ui.screens.profile.SendFeedbackScreen
import com.veda.vedahostelstudents.ui.screens.splash.SplashScreen
import com.veda.vedahostelstudents.ui.screens.today.TodayScreen
import com.veda.vedahostelstudents.ui.theme.VedaInk
import com.veda.vedahostelstudents.ui.theme.VedaMuted
import com.veda.vedahostelstudents.ui.theme.VedaPrimary
import com.veda.vedahostelstudents.ui.theme.VedaShapesInstance
import com.veda.vedahostelstudents.ui.theme.VedaSpacingInstance
import com.veda.vedahostelstudents.ui.theme.VedaSurface
import com.veda.vedahostelstudents.ui.theme.VedaTheme
import kotlinx.coroutines.launch

@Composable
fun AppNavGraph(initialIntent: android.content.Intent? = null) {
    val navController = rememberNavController()
    var receipt by androidx.compose.runtime.saveable.rememberSaveable {
        mutableStateOf(arrayListOf<String>())
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val student by HostelRepository.student.collectAsState()
    val activeSession by HostelRepository.activeSession.collectAsState()
    val nextSessionInfo by HostelRepository.nextSessionInfo.collectAsState()
    val attendanceSchedule by HostelRepository.attendanceSchedule.collectAsState()
    val hasMarkedCurrentSession by HostelRepository.hasMarkedCurrentSession.collectAsState()
    val currentSessionRecord by HostelRepository.currentSessionRecord.collectAsState()
    val attendanceHistory by HostelRepository.attendanceHistory.collectAsState()
    val isHistoryLoading by HostelRepository.isHistoryLoading.collectAsState()
    val historyError by HostelRepository.historyError.collectAsState()
    val notices by HostelRepository.notices.collectAsState()
    val contacts by HostelRepository.contacts.collectAsState()
    val messMenu by HostelRepository.messMenu.collectAsState()
    val hostelInfo by HostelRepository.hostelInfo.collectAsState()
    val isHostelLoading by HostelRepository.isHostelLoading.collectAsState()
    val hostelError by HostelRepository.hostelError.collectAsState()
    val attendanceReminders by HostelRepository.attendanceRemindersEnabled.collectAsState()
    val noticeAlerts by HostelRepository.noticeAlertsEnabled.collectAsState()
    val announcements by HostelRepository.announcementsEnabled.collectAsState()
    val checkReminderEnabled by LocalCheckReminder.enabled.collectAsState()
    val appearancePref by HostelRepository.appearancePreference.collectAsState()

    val unreadNoticesCount = notices.count { it.isUnread }

    // Re-evaluate local session boundaries even when the schedule document is unchanged.
    LaunchedEffect(student.isActivated, attendanceSchedule) {
        if (!student.isActivated || !attendanceSchedule.isConfigured) return@LaunchedEffect
        while (HostelRepository.attendanceSchedule.value == attendanceSchedule) {
            HostelRepository.recalculateActiveSessionState(attendanceSchedule)
            kotlinx.coroutines.delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }

    val rawNotifType = initialIntent?.getStringExtra("notification_type") ?: initialIntent?.getStringExtra("type") ?: ""
    val notifType = when {
        rawNotifType.equals("ATTENDANCE", ignoreCase = true) || rawNotifType.equals("ATTENDANCE_REMINDER", ignoreCase = true) -> "ATTENDANCE_REMINDER"
        rawNotifType.equals("ANNOUNCEMENT", ignoreCase = true) || rawNotifType.equals("IMPORTANT_ANNOUNCEMENT", ignoreCase = true) -> "IMPORTANT_ANNOUNCEMENT"
        rawNotifType.equals("HOSTEL_NOTICE", ignoreCase = true) || rawNotifType.equals("NOTICE", ignoreCase = true) -> "HOSTEL_NOTICE"
        else -> rawNotifType
    }
    val noticeId = initialIntent?.getStringExtra("notice_id") ?: initialIntent?.getStringExtra("noticeId")

    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    var handled by remember(initialIntent) { mutableStateOf(false) }
    var showToday by remember { mutableStateOf(false) }
    var requestedNotice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(initialIntent, route, student.isActivated, student.hostelId) {
        if (handled || notifType.isBlank() || !student.isActivated || route == null ||
            route == Screen.Splash.route || FirebaseAuth.getInstance().currentUser?.isAnonymous != false
        ) return@LaunchedEffect
        val expectedHostel = initialIntent?.getStringExtra("hostel_id") ?: initialIntent?.getStringExtra("hostelId")
        if (!expectedHostel.isNullOrBlank() && student.hostelId.isBlank()) return@LaunchedEffect
        handled = true
        initialIntent?.removeExtra("notification_type")
        initialIntent?.removeExtra("type")
        if (!expectedHostel.isNullOrBlank() && student.hostelId != expectedHostel) return@LaunchedEffect
        when (notifType) {
            "HOSTEL_NOTICE", "IMPORTANT_ANNOUNCEMENT" -> {
                requestedNotice = noticeId
                navController.navigate(Screen.HostelNotices.route) { launchSingleTop = true }
            }
            "ATTENDANCE_REMINDER" -> {
                showToday = true
                if (route != Screen.MainContainer.route) navController.navigate(Screen.MainContainer.route)
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        enterTransition = {
            fadeIn(tween(300)) + slideInHorizontally(tween(380, easing = CubicBezierEasing(.22f, .75f, .18f, 1f))) { it / 3 }
        },
        exitTransition = {
            fadeOut(tween(290)) + slideOutHorizontally(tween(380, easing = CubicBezierEasing(.22f, .75f, .18f, 1f))) { -it / 5 }
        },
        popEnterTransition = {
            fadeIn(tween(300)) + slideInHorizontally(tween(380, easing = CubicBezierEasing(.22f, .75f, .18f, 1f))) { -it / 5 }
        },
        popExitTransition = {
            fadeOut(tween(290)) + slideOutHorizontally(tween(380, easing = CubicBezierEasing(.22f, .75f, .18f, 1f))) { it / 3 }
        }
    ) {
        // Splash Screen
        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigateNext = {
                    val auth = FirebaseAuth.getInstance()
                    val user = auth.currentUser
                    if (user != null) {
                        if (student.isActivated && user.isAnonymous) {
                            navController.navigate(Screen.SecureAccount.route) {
                                popUpTo(Screen.Splash.route) { inclusive = true }
                            }
                        } else if (student.isActivated) {
                            navController.navigate(Screen.MainContainer.route) {
                                popUpTo(Screen.Splash.route) { inclusive = true }
                            }
                        } else if (user.isAnonymous) {
                            navController.navigate(Screen.Onboarding.route) {
                                popUpTo(Screen.Splash.route) { inclusive = true }
                            }
                        } else {
                            navController.navigate(Screen.Login.route) {
                                popUpTo(Screen.Splash.route) { inclusive = true }
                            }
                        }
                    } else {
                        navController.navigate(Screen.Onboarding.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        // Onboarding Screen
        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onGetStarted = {
                    navController.navigate(Screen.AccountActivation.route)
                },
                onSignIn = {
                    navController.navigate(Screen.Login.route)
                }
            )
        }

        // Login Screen
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.MainContainer.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                },
                onForgotPasswordClick = {
                    navController.navigate(Screen.ForgotPassword.route)
                },
                onActivateClick = {
                    navController.navigate(Screen.AccountActivation.route)
                }
            )
        }

        // Forgot Password Screen
        composable(Screen.ForgotPassword.route) {
            ForgotPasswordScreen(
                onBack = { navController.popBackStack() }
            )
        }

        // Account Activation Screen
        composable(Screen.AccountActivation.route) {
            AccountActivationScreen(
                onBack = { navController.popBackStack() },
                onLoginClick = { navController.navigate(Screen.Login.route) },
                onActivateSuccess = {
                    val auth = FirebaseAuth.getInstance()
                    val user = auth.currentUser
                    if (user != null && user.isAnonymous) {
                        navController.navigate(Screen.SecureAccount.route) {
                            popUpTo(Screen.AccountActivation.route) { inclusive = true }
                        }
                    } else {
                        navController.navigate(Screen.ActivationSuccess.route) {
                            popUpTo(Screen.AccountActivation.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        // Secure Account Screen (Mandatory Password Setup)
        composable(Screen.SecureAccount.route) {
            SecureAccountScreen(
                initialEmail = student.email,
                onComplete = {
                    navController.navigate(Screen.ActivationSuccess.route) {
                        popUpTo(Screen.SecureAccount.route) { inclusive = true }
                        popUpTo(Screen.AccountActivation.route) { inclusive = true }
                    }
                }
            )
        }

        // Activation Success Screen
        composable(Screen.ActivationSuccess.route) {
            ActivationSuccessScreen(
                student = student,
                onContinueToHome = {
                    navController.navigate(Screen.MainContainer.route) {
                        popUpTo(Screen.ActivationSuccess.route) { inclusive = true }
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        // Main Dashboard Container with Bottom Navigation Bar & Deterministic Page State (TODAY, ACTIVITY, HOSTEL, ME)
        composable(Screen.MainContainer.route) {
            val tabFeedback = rememberTabFeedback()
            val pagerState = rememberPagerState(initialPage = 0) { BottomTab.entries.size }
            var showExitDialog by remember { mutableStateOf(false) }

            LaunchedEffect(showToday) {
                if (showToday) {
                    pagerState.scrollToPage(BottomTab.TODAY.ordinal)
                    showToday = false
                }
            }
            val currentTab = BottomTab.entries.getOrElse(pagerState.currentPage) { BottomTab.TODAY }
            LaunchedEffect(currentTab, student.hostelId) {
                if (currentTab == BottomTab.HOSTEL || currentTab == BottomTab.ME) HostelRepository.ensureHostelInfo()
                if (currentTab == BottomTab.HOSTEL) HostelRepository.ensureContacts()
                if (currentTab == BottomTab.ACTIVITY) StudentAttendanceRepository.ensureRecentAttendanceListener()
            }
            LaunchedEffect(student.hostelId) {
                while (true) {
                    HostelRepository.ensureMessMenu()
                    kotlinx.coroutines.delay(60_000L)
                }
            }

            // BackHandler 1: If current primary tab is NOT TODAY (i.e. ACTIVITY, HOSTEL, or ME), Back moves directly to TODAY!
            BackHandler(enabled = currentTab != BottomTab.TODAY) {
                scope.launch {
                    pagerState.scrollToPage(BottomTab.TODAY.ordinal)
                }
            }

            // BackHandler 2: If current primary tab IS TODAY, Back prompts the Exit Confirmation Dialog!
            BackHandler(enabled = currentTab == BottomTab.TODAY) {
                showExitDialog = true
            }

            Scaffold(
                bottomBar = {
                    Column {
                        OfflineStatus()
                        VedaBottomBar(
                            currentTab = currentTab,
                            pagerPosition = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                            onTabSelected = { tab ->
                                if (tab != currentTab) tabFeedback()
                                scope.launch {
                                    pagerState.animateScrollToPage(tab.ordinal)
                                }
                            }
                        )
                    }
                },
                contentWindowInsets = WindowInsets.statusBars
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(top = VedaSpacingInstance.lg)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = true,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        Box(Modifier.fillMaxSize().fluidPageDepth {
                            pagerState.currentPage + pagerState.currentPageOffsetFraction - page
                        }) {
                            when (BottomTab.entries[page]) {
                                BottomTab.TODAY -> {
                                    TodayScreen(
                                        onReportProblemClick = { navController.navigate(Screen.ReportProblem.route) { launchSingleTop = true } },
                                        onSendFeedbackClick = { navController.navigate(Screen.SendFeedback.route) { launchSingleTop = true } },
                                        menu = messMenu,
                                        latest = notices.filter { it.isActive }.maxByOrNull { it.createdAt?.time ?: 0L },
                                        student = student,
                                        activeSession = activeSession,
                                        nextSessionInfo = nextSessionInfo,
                                        schedule = attendanceSchedule,
                                        hasMarkedCurrentSession = hasMarkedCurrentSession,
                                        currentSessionRecord = currentSessionRecord,
                                        unreadNoticesCount = unreadNoticesCount,
                                        onNoticesClick = {
                                            navController.navigate(Screen.HostelNotices.route)
                                        },
                                        onMessMenuClick = {
                                            navController.navigate(Screen.MessMenu.route)
                                        },
                                        onContactsClick = {
                                            navController.navigate(Screen.HostelContacts.route)
                                        },
                                        onHostelInfoClick = {
                                            scope.launch {
                                                pagerState.animateScrollToPage(BottomTab.HOSTEL.ordinal)
                                            }
                                        }
                                    )
                                }

                                BottomTab.ACTIVITY -> {
                                    ActivityScreen(
                                        attendanceHistory = attendanceHistory,
                                        isLoading = isHistoryLoading,
                                        errorMessage = historyError,
                                        onViewAllAttendance = {
                                            navController.navigate(Screen.AttendanceHistory.route)
                                        }
                                    )
                                }

                                BottomTab.HOSTEL -> {
                                    HostelScreen(
                                        student = student,
                                        hostelInfo = hostelInfo,
                                        isLoading = isHostelLoading,
                                        errorMessage = hostelError,
                                        onViewAllContactsClick = {
                                            navController.navigate(Screen.HostelContacts.route)
                                        }
                                    )
                                }

                                BottomTab.ME -> {
                                    ProfileScreen(
                                        student = student,
                                        appearanceValue = appearancePref,
                                        onAccountClick = { navController.navigate(Screen.AccountDetails.route) },
                                        onAppearanceClick = { navController.navigate(Screen.Appearance.route) },
                                        onNotificationsClick = { navController.navigate(Screen.Notifications.route) },
                                        onMyReportsClick = { navController.navigate(Screen.MyReports.route) },
                                        onHelpFeedbackClick = { navController.navigate(Screen.HelpFeedback.route) },
                                        onAboutVedaClick = { navController.navigate(Screen.AboutVeda.route) },
                                        onSignOutClick = {
                                            scope.launch {
                                                HostelRepository.signOutWithTokenCleanup(context)
                                                navController.navigate(Screen.Login.route) {
                                                    popUpTo(Screen.MainContainer.route) { inclusive = true }
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Exit Confirmation Dialog
            if (showExitDialog) {
                AlertDialog(
                    onDismissRequest = { showExitDialog = false },
                    title = {
                        Text(
                            text = "Exit VEDA?",
                            style = VedaTheme.typography.sectionTitle,
                            color = VedaInk
                        )
                    },
                    text = {
                        Text(
                            text = "Are you sure you want to exit the app?",
                            style = VedaTheme.typography.bodySecondary,
                            color = VedaMuted
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showExitDialog = false
                                (context as? Activity)?.finish()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VedaPrimary,
                                contentColor = VedaSurface
                            ),
                            shape = VedaShapesInstance.button
                        ) {
                            Text("Exit", style = VedaTheme.typography.caption)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showExitDialog = false }) {
                            Text("Stay", style = VedaTheme.typography.caption, color = VedaMuted)
                        }
                    },
                    containerColor = VedaSurface,
                    shape = VedaShapesInstance.dialog
                )
            }
        }

        // Secondary Mark Attendance Details Screen
        composable(Screen.MarkAttendance.route) {
            val session = activeSession

            if (session != null) {
                var saving by remember(session.id) { mutableStateOf(false) }
                val messages = remember { androidx.compose.material3.SnackbarHostState() }
                Box(Modifier.fillMaxSize()) {
                    MarkAttendanceScreen(
                        saving = saving,
                        session = session,
                        onBack = { navController.popBackStack() },
                        onMarkAttendance = submit@{ status ->
                            if (saving) return@submit
                            saving = true
                            scope.launch {
                                val res = StudentAttendanceRepository.markAttendance(context, status)
                                saving = false
                                res.onSuccess {
                                    if (navController.currentDestination?.route != Screen.MarkAttendance.route) return@onSuccess
                                    receipt = arrayListOf(status.name, session.title, session.dateText, session.id)
                                    navController.navigate(Screen.AttendanceSuccess.route) {
                                        popUpTo(Screen.MarkAttendance.route) { inclusive = true }
                                    }
                                }.onFailure { err ->
                                    messages.showSnackbar(err.message ?: "Couldn’t save attendance. Please try again.")
                                }
                            }
                        }
                    )
                    androidx.compose.material3.SnackbarHost(messages,
                        Modifier.align(androidx.compose.ui.Alignment.BottomCenter).padding(bottom = VedaSpacingInstance.lg))
                }
            } else {
                LaunchedEffect(Unit) {
                    navController.popBackStack()
                }
            }
        }

        // Attendance Success Confirmation Screen
        composable(Screen.AttendanceSuccess.route) {
            val saved = currentSessionRecord?.takeIf { it.sessionId == receipt.getOrNull(3) }
                ?: attendanceHistory.firstOrNull { it.sessionId == receipt.getOrNull(3) }
            AttendanceSuccessScreen(
                sessionTitle = receipt.getOrNull(1) ?: "Attendance",
                dateTimeText = saved?.dateTimeText?.takeIf { it.isNotBlank() } ?: receipt.getOrNull(2).orEmpty(),
                status = com.veda.vedahostelstudents.data.model.AttendanceStatus.values()
                    .find { it.name == receipt.firstOrNull() },
                onViewInActivity = {
                    navController.navigate(Screen.AttendanceHistory.route) {
                        popUpTo(Screen.AttendanceSuccess.route) { inclusive = true }
                    }
                },
                onBackToHome = {
                    navController.navigate(Screen.MainContainer.route) {
                        popUpTo(Screen.MainContainer.route) { inclusive = true }
                    }
                }
            )
        }

        // Attendance History View All Screen
        composable(Screen.AttendanceHistory.route) {
            val page by StudentAttendanceRepository.historyPage.collectAsState()
            LaunchedEffect(student.hostelId, student.studentId) {
                StudentAttendanceRepository.loadHistoryPage(reset = true)
            }
            AttendanceHistoryScreen(
                attendanceHistory = page.records,
                loading = page.loading,
                hasMore = page.hasMore,
                error = page.error,
                onLoadMore = { scope.launch { StudentAttendanceRepository.loadHistoryPage() } },
                onRefresh = { scope.launch { StudentAttendanceRepository.loadHistoryPage(reset = true) } },
                onBack = { navController.popBackStack() }
            )
        }

        // Mess Menu Screen
        composable(Screen.MessMenu.route) {
            LaunchedEffect(student.hostelId) { HostelRepository.ensureMessMenu(fullWeek = true) }
            val loading by HostelRepository.isMessLoading.collectAsState()
            val error by HostelRepository.messError.collectAsState()
            MessMenuScreen(
                messMenu = messMenu,
                loading = loading,
                error = error,
                onRetry = { HostelRepository.retryContentListeners() },
                onBack = { navController.popBackStack() }
            )
        }

        // Hostel Notices Screen
        composable(Screen.HostelNotices.route) {
            val loading by HostelRepository.isNoticesLoading.collectAsState()
            val error by HostelRepository.noticesError.collectAsState()
            HostelNoticesScreen(
                requestedId = requestedNotice,
                loading = loading,
                error = error,
                onRetry = { HostelRepository.retryContentListeners() },
                onHandled = { requestedNotice = null },
                notices = notices,
                onNoticeClick = { notice ->
                    HostelRepository.markNoticeRead(notice.id)
                },
                onBack = { navController.popBackStack() }
            )
        }

        // Hostel Contacts Screen
        composable(Screen.HostelContacts.route) {
            LaunchedEffect(student.hostelId) { HostelRepository.ensureContacts() }
            val loading by HostelRepository.isContactsLoading.collectAsState()
            val error by HostelRepository.contactsError.collectAsState()
            HostelContactsScreen(
                contacts = contacts,
                loading = loading,
                error = error,
                onRetry = { HostelRepository.retryContentListeners() },
                onBack = { navController.popBackStack() }
            )
        }

        // Account Details Screen
        composable(Screen.AccountDetails.route) {
            AccountDetailsScreen(
                student = student,
                onBack = { navController.popBackStack() }
            )
        }

        // Appearance Screen
        composable(Screen.Appearance.route) {
            AppearanceScreen(
                currentPreference = appearancePref,
                onSelectPreference = { HostelRepository.setAppearancePreference(context, it) },
                onBack = { navController.popBackStack() }
            )
        }

        // Notifications Screen
        composable(Screen.Notifications.route) {
            NotificationsScreen(
                attendanceReminders = attendanceReminders,
                noticeAlerts = noticeAlerts,
                announcements = announcements,
                checkReminderEnabled = checkReminderEnabled,
                onToggleCheckReminder = { LocalCheckReminder.setEnabled(context, it) },
                onToggleAttendanceReminders = { HostelRepository.setAttendanceReminders(context, it) },
                onToggleNoticeAlerts = { HostelRepository.setNoticeAlerts(context, it) },
                onToggleAnnouncements = { HostelRepository.setAnnouncements(context, it) },
                onBack = { navController.popBackStack() }
            )
        }

        // Help & Feedback Screen
        composable(Screen.HelpFeedback.route) {
            LaunchedEffect(student.hostelId) { HostelRepository.ensureContacts() }
            val resolvedWardenPhone = student.wardenPhone.ifBlank {
                contacts.firstOrNull {
                    it.role.contains("warden", ignoreCase = true) ||
                        it.title.contains("warden", ignoreCase = true)
                }?.phoneNumber?.ifBlank { null }
                    ?: contacts.firstOrNull { it.phoneNumber.isNotBlank() }?.phoneNumber
                    ?: ""
            }
            HelpFeedbackScreen(
                wardenPhone = resolvedWardenPhone,
                onMyReportsClick = { navController.navigate(Screen.MyReports.route) },
                onReportProblemClick = { navController.navigate(Screen.ReportProblem.route) },
                onSendFeedbackClick = { navController.navigate(Screen.SendFeedback.route) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.MyReports.route) {
            MyReportsScreen(
                hostelId = student.hostelId,
                studentId = student.id.ifBlank { student.studentId },
                onBack = { navController.popBackStack() },
                onReport = { navController.navigate(Screen.ReportProblem.route) }
            )
        }

        // Report a Problem Screen
        composable(Screen.ReportProblem.route) {
            ReportProblemScreen(
                onViewReports = {
                    navController.navigate(Screen.MyReports.route) {
                        popUpTo(Screen.ReportProblem.route) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        // Send Feedback Screen
        composable(Screen.SendFeedback.route) {
            SendFeedbackScreen(
                onBack = { navController.popBackStack() }
            )
        }

        // About VEDA Screen
        composable(Screen.AboutVeda.route) {
            AboutVedaScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
