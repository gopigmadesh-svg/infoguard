package com.example.myapplication

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging
import androidx.activity.ComponentActivity
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.myapplication.data.BiometricAvailability
import com.example.myapplication.data.BiometricPromptManager
import com.example.myapplication.data.findFragmentActivity
import com.example.myapplication.data.network.model.AnalysisResultDto
import com.example.myapplication.data.network.model.toAnalysisResultDto
import com.example.myapplication.data.network.repository.AuthRepository
import com.example.myapplication.data.network.repository.SessionManager
import com.example.myapplication.notifications.TruthLensNotificationHelper
import kotlinx.coroutines.delay
import com.example.myapplication.ui.AnalysisScreen
import com.example.myapplication.ui.CameraScanScreen
import com.example.myapplication.ui.ChatScreen
import com.example.myapplication.ui.CompareSourcesScreen
import com.example.myapplication.ui.CompleteScreen
import com.example.myapplication.ui.EmptyStateScreen
import com.example.myapplication.ui.ErrorScreen
import com.example.myapplication.ui.ForgotPasswordScreen
import com.example.myapplication.ui.HelpSupportScreen
import com.example.myapplication.ui.HistoryScreen
import com.example.myapplication.ui.HomeScreen
import com.example.myapplication.ui.ImageAnalysisScreen
import com.example.myapplication.ui.ImageScanInputScreen
import com.example.myapplication.ui.LoginScreen
import com.example.myapplication.ui.LogoutScreen
import com.example.myapplication.ui.NewsScanInputScreen
import com.example.myapplication.ui.NotificationsScreen
import com.example.myapplication.ui.OnboardingScreen
import com.example.myapplication.ui.PresentationBoardScreen
import com.example.myapplication.ui.PrivacySecurityScreen
import com.example.myapplication.ui.ProfileScreen
import com.example.myapplication.ui.ProfileSetupScreen
import com.example.myapplication.ui.RemindersScreen
import com.example.myapplication.ui.ReportScreen
import com.example.myapplication.ui.ResultScreen
import com.example.myapplication.ui.SavedArticlesScreen
import com.example.myapplication.ui.ScanScreen
import com.example.myapplication.ui.SettingsScreen
import com.example.myapplication.ui.SignUpScreen
import com.example.myapplication.ui.SourceCredibilityScreen
import com.example.myapplication.ui.SplashScreen
import com.example.myapplication.ui.TipsScreen
import com.example.myapplication.ui.TopicInsightsScreen
import com.example.myapplication.ui.TrustScoreExplanationScreen
import com.example.myapplication.ui.UrlAnalysisScreen
import com.example.myapplication.ui.WhyResultScreen
import com.example.myapplication.ui.drawLockIcon
import com.example.myapplication.ui.theme.AppTheme
import com.example.myapplication.ui.theme.CyanAccent
import com.example.myapplication.ui.theme.DarkNavyEnd
import com.example.myapplication.ui.theme.DarkNavyStart
import com.example.myapplication.ui.theme.LocalAppPalette
import com.example.myapplication.ui.theme.LowTrustRed
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.ui.theme.TealBright
import com.example.myapplication.ui.viewmodel.AuthViewModel

enum class AppScreen {
    SPLASH,
    ONBOARDING,
    LOGIN,
    SIGN_UP,
    FORGOT_PASSWORD,
    PROFILE_SETUP,
    HOME,
    SCAN,
    NEWS_SCAN_INPUT,
    IMAGE_INPUT,
    TIPS,
    HISTORY,
    PROFILE,
    SETTINGS,
    SAVED_ARTICLES,
    CHAT,
    REMINDERS,
    NOTIFICATIONS,
    CAMERA_SCAN,
    IMAGE_ANALYSIS,
    URL_ANALYSIS,
    COMPARE_SOURCES,
    TOPIC_INSIGHTS,
    HELP_SUPPORT,
    PRIVACY_SECURITY,
    PRESENTATION_BOARD,
    TRUST_SCORE_EXPLANATION,
    ANALYSIS,
    COMPLETE,
    RESULT,
    WHY_RESULT,
    REPORT,
    SOURCE_CREDIBILITY,
    EMPTY_STATE,
    ERROR,
    LOGOUT
}

class MainActivity : FragmentActivity() {
    companion object {
        @Volatile
        var lastTouchTimestampMs: Long = SystemClock.elapsedRealtime()
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        lastTouchTimestampMs = SystemClock.elapsedRealtime()
        return super.dispatchTouchEvent(ev)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                1001
            )
        }
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                android.util.Log.d("TRUTHLENS_FCM", "FCM_TOKEN=$token")
            }
        }
        setContent {
            val context = LocalContext.current
            val sessionManager = remember { SessionManager(context) }
            var currentTheme by remember { mutableStateOf(sessionManager.appTheme) }
            var currentTextScale by remember { mutableStateOf(sessionManager.textScale) }

            val isDarkTheme = AppTheme.isDark(currentTheme)
            val fontScaleMultiplier = when {
                currentTextScale.contains("115") -> 1.15f
                currentTextScale.contains("130") -> 1.30f
                else -> 1.0f
            }
            val baseDensity = androidx.compose.ui.platform.LocalDensity.current

            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
                    density = baseDensity.density,
                    fontScale = baseDensity.fontScale * fontScaleMultiplier
                )
            ) {
                MyApplicationTheme(
                    appTheme = currentTheme,
                    darkTheme = isDarkTheme
                ) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        MainAppNav(
                            currentTheme = currentTheme,
                            onThemeChange = { newTheme ->
                                currentTheme = newTheme
                                sessionManager.appTheme = newTheme
                            },
                            onTextScaleChange = { newScale ->
                                currentTextScale = newScale
                                sessionManager.textScale = newScale
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MainAppNav(
    currentTheme: String = "Dark Cyan",
    onThemeChange: (String) -> Unit = {},
    onTextScaleChange: (String) -> Unit = {}
) {
    val navigationStack = remember { mutableStateListOf(AppScreen.SPLASH) }
    val context = LocalContext.current
    val sessionManager = remember { SessionManager(context) }
    val authRepository = remember { AuthRepository(sessionManager) }
    val authViewModel = remember { AuthViewModel(authRepository) }

    var activeClaimText by remember { mutableStateOf("") }
    var quickClaimPrefill by remember { mutableStateOf("") }
    var activeImageUri by remember { mutableStateOf<Uri?>(null) }
    var activeScanResult by remember { mutableStateOf<AnalysisResultDto?>(null) }

    var isAppLocked by remember { mutableStateOf(false) }
    var backgroundTimestampMs by remember { mutableStateOf(0L) }
    var lastActiveTimestamp by remember { mutableStateOf(SystemClock.elapsedRealtime()) }
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentScreen = navigationStack.lastOrNull() ?: AppScreen.HOME
    val latestCurrentScreen by androidx.compose.runtime.rememberUpdatedState(currentScreen)

    LaunchedEffect(Unit) {
        TruthLensNotificationHelper.syncReminderSchedules(context, sessionManager)
        com.example.myapplication.notifications.HourlyReminderWorker.schedule(context)
    }

    // Touch interaction tracking
    LaunchedEffect(Unit) {
        while (true) {
            val touchTime = MainActivity.lastTouchTimestampMs
            if (touchTime > lastActiveTimestamp) {
                lastActiveTimestamp = touchTime
            }
            delay(1000L)
        }
    }

    // In-app inactivity check
    LaunchedEffect(isAppLocked, sessionManager.autoLockTimeout, currentScreen, sessionManager.isLoggedIn) {
        val timeoutMs = BiometricPromptManager.computeAutoLockTimeoutMillis(sessionManager.autoLockTimeout)
        if (timeoutMs <= 0L) return@LaunchedEffect

        val isAuthScreen = currentScreen == AppScreen.LOGIN ||
            currentScreen == AppScreen.SPLASH ||
            currentScreen == AppScreen.ONBOARDING ||
            currentScreen == AppScreen.SIGN_UP ||
            currentScreen == AppScreen.FORGOT_PASSWORD

        if (isAuthScreen || isAppLocked || !sessionManager.isLoggedIn) return@LaunchedEffect

        while (!isAppLocked && sessionManager.isLoggedIn) {
            val idleMs = SystemClock.elapsedRealtime() - lastActiveTimestamp
            if (idleMs >= timeoutMs && !BiometricPromptManager.isPromptActive) {
                isAppLocked = true
                break
            }
            delay(1000L)
        }
    }

    // Background to foreground transition check
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                if (!BiometricPromptManager.isPromptActive) {
                    backgroundTimestampMs = SystemClock.elapsedRealtime()
                }
            } else if (event == Lifecycle.Event.ON_START || event == Lifecycle.Event.ON_RESUME) {
                if (BiometricPromptManager.isPromptActive || isAppLocked) {
                    return@LifecycleEventObserver
                }
                val screenNow = latestCurrentScreen
                val isAuthFlowScreen = screenNow == AppScreen.LOGIN ||
                    screenNow == AppScreen.SPLASH ||
                    screenNow == AppScreen.ONBOARDING ||
                    screenNow == AppScreen.SIGN_UP ||
                    screenNow == AppScreen.FORGOT_PASSWORD

                if (sessionManager.isLoggedIn && !isAuthFlowScreen && sessionManager.autoLockTimeout != "Off") {
                    val timeoutMs = BiometricPromptManager.computeAutoLockTimeoutMillis(sessionManager.autoLockTimeout)
                    val nowMs = SystemClock.elapsedRealtime()
                    if (timeoutMs == 0L && backgroundTimestampMs > 0L) {
                        isAppLocked = true
                    } else if (timeoutMs > 0L && backgroundTimestampMs > 0L && (nowMs - backgroundTimestampMs) >= timeoutMs) {
                        isAppLocked = true
                    } else if (timeoutMs > 0L && (nowMs - lastActiveTimestamp) >= timeoutMs) {
                        isAppLocked = true
                    }
                }
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun navigateTo(screen: AppScreen) {
        if (navigationStack.lastOrNull() != screen) {
            navigationStack.add(screen)
        }
    }

    fun switchTab(tabScreen: AppScreen) {
        if (navigationStack.lastOrNull() != tabScreen) {
            navigationStack.removeAll { it == tabScreen }
            navigationStack.add(tabScreen)
        }
    }

    fun goBack() {
        if (navigationStack.size > 1) {
            navigationStack.removeAt(navigationStack.lastIndex)
        }
    }

    fun selectBottomTab(index: Int) {
        when (index) {
            0 -> switchTab(AppScreen.HOME)
            1 -> switchTab(AppScreen.SCAN)
            2 -> switchTab(AppScreen.CHAT)
            3 -> switchTab(AppScreen.PROFILE)
            4 -> switchTab(AppScreen.HISTORY)
        }
    }

    // Android System Back Button Handler (consume Back when AppLockOverlay is active so it cannot be bypassed)
    BackHandler(
        enabled = isAppLocked ||
                (navigationStack.size > 1 &&
                    currentScreen != AppScreen.LOGIN &&
                    currentScreen != AppScreen.HOME)
    ) {
        if (!isAppLocked) {
            goBack()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        if (isAppLocked) {
            AppLockOverlay(
                onUnlockSuccess = {
                    lastActiveTimestamp = SystemClock.elapsedRealtime()
                    backgroundTimestampMs = 0L
                    isAppLocked = false
                },
                onLogoutClick = {
                    isAppLocked = false
                    authViewModel.logout {
                        navigationStack.clear()
                        navigationStack.add(AppScreen.LOGIN)
                    }
                }
            )
        } else {
            Crossfade(
                targetState = currentScreen,
                animationSpec = tween(durationMillis = 220),
                label = "AppScreenTransition"
            ) { screen ->
                when (screen) {
            AppScreen.SPLASH -> {
                SplashScreen(
                    onSplashFinished = {
                        navigationStack.clear()
                        if (authRepository.isLoggedIn()) {
                            navigationStack.add(AppScreen.HOME)
                            if (sessionManager.biometricLockEnabled) {
                                isAppLocked = true
                            }
                        } else {
                            navigationStack.add(AppScreen.ONBOARDING)
                        }
                    }
                )
            }
            AppScreen.ONBOARDING -> {
                OnboardingScreen(
                    onGetStartedClick = {
                        navigateTo(AppScreen.LOGIN)
                    }
                )
            }
            AppScreen.LOGIN -> {
                LoginScreen(
                    authViewModel = authViewModel,
                    onLoginSuccess = {
                        lastActiveTimestamp = SystemClock.elapsedRealtime()
                        backgroundTimestampMs = 0L
                        val alertTriggered = TruthLensNotificationHelper.notifyLoginAlert(
                            context = context,
                            sessionManager = sessionManager,
                            email = sessionManager.currentUserEmail,
                            token = sessionManager.authToken
                        )
                        if (alertTriggered) {
                            Toast.makeText(
                                context,
                                "Login alert sent for ${sessionManager.currentUserEmail}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        navigationStack.clear()
                        navigationStack.add(AppScreen.HOME)
                    },
                    onNavigateToSignUp = {
                        navigateTo(AppScreen.SIGN_UP)
                    },
                    onForgotPasswordClick = {
                        authViewModel.setResetPasswordEmail("")
                        navigateTo(AppScreen.FORGOT_PASSWORD)
                    }
                )
            }
            AppScreen.SIGN_UP -> {
                SignUpScreen(
                    authViewModel = authViewModel,
                    onSignUpSuccess = {
                        navigationStack.clear()
                        navigationStack.add(AppScreen.HOME)
                    },
                    onNavigateToLogin = {
                        goBack()
                    }
                )
            }
            AppScreen.FORGOT_PASSWORD -> {
                ForgotPasswordScreen(
                    authViewModel = authViewModel,
                    onResetPasswordSuccess = {
                        sessionManager.clearSession()
                        navigationStack.clear()
                        navigationStack.add(AppScreen.LOGIN)
                    },
                    onBackToLoginClick = {
                        goBack()
                    }
                )
            }
            AppScreen.PROFILE_SETUP -> {
                ProfileSetupScreen(
                    onSavePreferences = {
                        if (navigationStack.contains(AppScreen.HOME)) {
                            goBack()
                        } else {
                            navigationStack.clear()
                            navigationStack.add(AppScreen.HOME)
                        }
                    },
                    onBackClick = {
                        goBack()
                    }
                )
            }
            AppScreen.HOME -> {
                HomeScreen(
                    currentTheme = currentTheme,
                    onBackToSplash = {
                        navigateTo(AppScreen.PRESENTATION_BOARD)
                    },
                    onAskAiClick = {
                        navigateTo(AppScreen.CHAT)
                    },
                    onScanNewsClick = {
                        quickClaimPrefill = ""
                        navigateTo(AppScreen.NEWS_SCAN_INPUT)
                    },
                    onScanImageClick = {
                        navigateTo(AppScreen.IMAGE_INPUT)
                    },
                    onCheckUrlClick = {
                        activeClaimText = ""
                        activeScanResult = null
                        navigateTo(AppScreen.URL_ANALYSIS)
                    },
                    onScanHistoryClick = {
                        navigateTo(AppScreen.HISTORY)
                    },
                    onOpenTrendScoreClick = {
                        navigateTo(AppScreen.TOPIC_INSIGHTS)
                    },
                    onQuickFactCheckClick = { claim ->
                        quickClaimPrefill = claim
                        navigateTo(AppScreen.NEWS_SCAN_INPUT)
                    },
                    onRecentScanClick = { scanDto ->
                        activeScanResult = scanDto.toAnalysisResultDto()
                        navigateTo(AppScreen.RESULT)
                    },
                    onTabSelected = { index ->
                        selectBottomTab(index)
                    }
                )
            }
            AppScreen.SCAN -> {
                ScanScreen(
                    currentTheme = currentTheme,
                    onBackClick = {
                        goBack()
                    },
                    onScanNewsCardClick = {
                        quickClaimPrefill = ""
                        navigateTo(AppScreen.NEWS_SCAN_INPUT)
                    },
                    onScanImageCardClick = {
                        navigateTo(AppScreen.IMAGE_INPUT)
                    },
                    onAiAssistantCardClick = {
                        navigateTo(AppScreen.CHAT)
                    },
                    onTabSelected = { index ->
                        selectBottomTab(index)
                    }
                )
            }
            AppScreen.NEWS_SCAN_INPUT -> {
                NewsScanInputScreen(
                    currentTheme = currentTheme,
                    initialClaim = quickClaimPrefill,
                    onBackClick = {
                        quickClaimPrefill = ""
                        goBack()
                    },
                    onScanNewsSubmit = { textOrUrl ->
                        quickClaimPrefill = ""
                        activeScanResult = null
                        activeImageUri = null
                        activeClaimText = textOrUrl
                        navigateTo(AppScreen.ANALYSIS)
                    }
                )
            }
            AppScreen.IMAGE_INPUT -> {
                ImageScanInputScreen(
                    currentTheme = currentTheme,
                    onBackClick = {
                        goBack()
                    },
                    onScanImageSubmit = { uri, ocrText ->
                        activeScanResult = null
                        activeImageUri = uri
                        activeClaimText = ocrText
                        navigateTo(AppScreen.ANALYSIS)
                    }
                )
            }
            AppScreen.TIPS -> {
                TipsScreen(
                    currentTheme = currentTheme,
                    onBackClick = {
                        goBack()
                    },
                    onTabSelected = { index ->
                        selectBottomTab(index)
                    }
                )
            }
            AppScreen.CAMERA_SCAN -> {
                CameraScanScreen(
                    onBackClick = {
                        goBack()
                    },
                    onImageSelected = { uri ->
                        activeScanResult = null
                        activeImageUri = uri
                        activeClaimText = ""
                        navigateTo(AppScreen.ANALYSIS)
                    }
                )
            }
            AppScreen.IMAGE_ANALYSIS -> {
                ImageAnalysisScreen(
                    analysisResult = activeScanResult,
                    imageUri = activeImageUri,
                    onBackClick = {
                        goBack()
                    },
                    onStartFullAnalysisClick = {
                        navigateTo(AppScreen.ANALYSIS)
                    },
                    onViewReportClick = {
                        navigateTo(AppScreen.RESULT)
                    },
                    onShareClick = { }
                )
            }
            AppScreen.URL_ANALYSIS -> {
                UrlAnalysisScreen(
                    initialUrl = activeClaimText,
                    analysisResult = if (activeScanResult?.scanType == "url") activeScanResult else null,
                    onBackClick = {
                        goBack()
                    },
                    onAnalyzePageClick = { url ->
                        if (url.isNotBlank()) {
                            activeScanResult = null
                            activeImageUri = null
                            activeClaimText = url
                            navigateTo(AppScreen.ANALYSIS)
                        } else {
                            activeImageUri = null
                            activeClaimText = ""
                            activeScanResult = null
                        }
                    },
                    onViewFullReportClick = {
                        navigateTo(AppScreen.RESULT)
                    },
                    onCopyLinkClick = { }
                )
            }
            AppScreen.COMPARE_SOURCES -> {
                CompareSourcesScreen(
                    analysisResult = activeScanResult,
                    onBackClick = {
                        goBack()
                    },
                    onOpenReportClick = {
                        navigateTo(AppScreen.REPORT)
                    },
                    onFilterClick = { }
                )
            }
            AppScreen.TOPIC_INSIGHTS -> {
                TopicInsightsScreen(
                    onBackClick = {
                        goBack()
                    },
                    onClaimClick = {
                        navigateTo(AppScreen.TRUST_SCORE_EXPLANATION)
                    },
                    onTabSelected = { index ->
                        selectBottomTab(index)
                    }
                )
            }
            AppScreen.HELP_SUPPORT -> {
                HelpSupportScreen(
                    onBackClick = {
                        goBack()
                    },
                    onStartConversationClick = {
                        navigateTo(AppScreen.CHAT)
                    },
                    onReportIssueClick = {
                        navigateTo(AppScreen.ERROR)
                    }
                )
            }
            AppScreen.PRIVACY_SECURITY -> {
                PrivacySecurityScreen(
                    currentTheme = currentTheme,
                    onBackClick = {
                        goBack()
                    },
                    onDeleteAccountClick = {
                        navigateTo(AppScreen.LOGOUT)
                    }
                )
            }
            AppScreen.PRESENTATION_BOARD -> {
                PresentationBoardScreen(
                    onBackClick = {
                        goBack()
                    },
                    onAskAiClick = {
                        navigateTo(AppScreen.CHAT)
                    }
                )
            }
            AppScreen.TRUST_SCORE_EXPLANATION -> {
                TrustScoreExplanationScreen(
                    analysisResult = activeScanResult,
                    onBackClick = {
                        goBack()
                    },
                    onViewReportClick = {
                        navigateTo(AppScreen.REPORT)
                    },
                    onCompareSourcesClick = {
                        navigateTo(AppScreen.COMPARE_SOURCES)
                    },
                    onShareClick = {
                        navigateTo(AppScreen.REPORT)
                    }
                )
            }
            AppScreen.ANALYSIS -> {
                AnalysisScreen(
                    claimText = activeClaimText,
                    imageUri = activeImageUri,
                    userId = if (authRepository.getCurrentUserId() > 0) authRepository.getCurrentUserId() else null,
                    onBackClick = {
                        goBack()
                    },
                    onAnalysisSuccess = { result ->
                        activeScanResult = result
                        navigationStack.removeAll { it == AppScreen.ANALYSIS }
                        navigateTo(AppScreen.COMPLETE)
                    },
                    onAnalysisComplete = {
                        navigationStack.removeAll { it == AppScreen.ANALYSIS }
                        navigateTo(AppScreen.COMPLETE)
                    }
                )
            }
            AppScreen.COMPLETE -> {
                CompleteScreen(
                    analysisResult = activeScanResult,
                    onViewResultClick = {
                        navigationStack.removeAll { it == AppScreen.COMPLETE }
                        navigateTo(AppScreen.RESULT)
                    },
                    onBackToHomeClick = {
                        navigationStack.removeAll { it == AppScreen.COMPLETE }
                        switchTab(AppScreen.HOME)
                    }
                )
            }
            AppScreen.RESULT -> {
                ResultScreen(
                    analysisResult = activeScanResult,
                    onBackClick = {
                        goBack()
                    },
                    onViewDetailsClick = {
                        navigateTo(AppScreen.TRUST_SCORE_EXPLANATION)
                    },
                    onShareClick = {
                        navigateTo(AppScreen.REPORT)
                    }
                )
            }
            AppScreen.WHY_RESULT -> {
                WhyResultScreen(
                    analysisResult = activeScanResult,
                    onBackClick = {
                        goBack()
                    }
                )
            }
            AppScreen.REPORT -> {
                ReportScreen(
                    analysisResult = activeScanResult,
                    onBackClick = {
                        goBack()
                    },
                    onDownloadClick = {
                        navigateTo(AppScreen.SAVED_ARTICLES)
                    },
                    onShareClick = { }
                )
            }
            AppScreen.HISTORY -> {
                HistoryScreen(
                    currentTheme = currentTheme,
                    onBackClick = {
                        goBack()
                    },
                    onItemClick = { scanDto ->
                        activeScanResult = scanDto.toAnalysisResultDto()
                        navigateTo(AppScreen.RESULT)
                    },
                    onTabSelected = { index ->
                        selectBottomTab(index)
                    },
                    onStartCheckingClick = {
                        navigateTo(AppScreen.SCAN)
                    }
                )
            }
            AppScreen.SAVED_ARTICLES -> {
                SavedArticlesScreen(
                    onBackClick = {
                        goBack()
                    },
                    onArticleClick = {
                        navigateTo(AppScreen.TRUST_SCORE_EXPLANATION)
                    }
                )
            }
            AppScreen.CHAT -> {
                ChatScreen(
                    currentTheme = currentTheme,
                    onBackClick = {
                        goBack()
                    },
                    onTabSelected = { index ->
                        selectBottomTab(index)
                    }
                )
            }
            AppScreen.REMINDERS -> {
                RemindersScreen(
                    onBackClick = {
                        goBack()
                    },
                    onAddReminderClick = {
                        switchTab(AppScreen.HOME)
                    }
                )
            }
            AppScreen.NOTIFICATIONS -> {
                NotificationsScreen(
                    onBackClick = {
                        goBack()
                    },
                    onNotificationClick = {
                        navigateTo(AppScreen.TRUST_SCORE_EXPLANATION)
                    }
                )
            }
            AppScreen.PROFILE -> {
                ProfileScreen(
                    currentTheme = currentTheme,
                    onThemeChange = onThemeChange,
                    onNavigateToPersonalInfo = {
                        navigateTo(AppScreen.PROFILE_SETUP)
                    },
                    onNavigateToSavedArticles = {
                        navigateTo(AppScreen.SAVED_ARTICLES)
                    },
                    onNavigateToHistory = {
                        navigateTo(AppScreen.HISTORY)
                    },
                    onNavigateToPrivacySecurity = {
                        navigateTo(AppScreen.PRIVACY_SECURITY)
                    },
                    onNavigateToSettings = {
                        navigateTo(AppScreen.SETTINGS)
                    },
                    onNavigateToHelpSupport = {
                        navigateTo(AppScreen.HELP_SUPPORT)
                    },
                    onLogOutClick = {
                        navigateTo(AppScreen.LOGOUT)
                    },
                    onTabSelected = { index ->
                        selectBottomTab(index)
                    }
                )
            }
            AppScreen.SETTINGS -> {
                SettingsScreen(
                    currentTheme = currentTheme,
                    onThemeChange = onThemeChange,
                    onTextScaleChange = onTextScaleChange,
                    onBackClick = {
                        goBack()
                    },
                    onNavigateToProfile = {
                        switchTab(AppScreen.PROFILE)
                    },
                    onNavigateToPersonalInfo = {
                        navigateTo(AppScreen.PROFILE_SETUP)
                    },
                    onNavigateToChangePassword = {
                        authViewModel.setResetPasswordEmail(sessionManager.currentUserEmail)
                        navigateTo(AppScreen.FORGOT_PASSWORD)
                    },
                    onNavigateToPreferences = {
                        navigateTo(AppScreen.PROFILE_SETUP)
                    },
                    onNavigateToNotifications = {
                        navigateTo(AppScreen.NOTIFICATIONS)
                    },
                    onNavigateToReminders = {
                        navigateTo(AppScreen.REMINDERS)
                    },
                    onNavigateToPrivacySettings = {
                        navigateTo(AppScreen.PRIVACY_SECURITY)
                    },
                    onNavigateToAbout = {
                        navigateTo(AppScreen.PRESENTATION_BOARD)
                    },
                    onLogOutClick = {
                        authViewModel.logout {
                            navigationStack.clear()
                            navigationStack.add(AppScreen.LOGIN)
                        }
                    }
                )
            }
            AppScreen.SOURCE_CREDIBILITY -> {
                SourceCredibilityScreen(
                    onBackClick = {
                        goBack()
                    },
                    onViewDetailsClick = {
                        navigateTo(AppScreen.COMPARE_SOURCES)
                    },
                    onRescanClick = {
                        navigateTo(AppScreen.CAMERA_SCAN)
                    },
                    onShareClick = { }
                )
            }
            AppScreen.EMPTY_STATE -> {
                EmptyStateScreen(
                    onStartCheckingClick = {
                        navigateTo(AppScreen.SCAN)
                    }
                )
            }
            AppScreen.ERROR -> {
                ErrorScreen(
                    onTryAgainClick = {
                        activeScanResult = null
                        navigateTo(AppScreen.ANALYSIS)
                    },
                    onBackToScanClick = {
                        navigateTo(AppScreen.SCAN)
                    }
                )
            }
            AppScreen.LOGOUT -> {
                LogoutScreen(
                    authViewModel = authViewModel,
                    onConfirmLogoutClick = {
                        navigationStack.clear()
                        navigationStack.add(AppScreen.LOGIN)
                    },
                    onCancelClick = {
                        goBack()
                    }
                )
                }
            }
        }
    }
}
}

@Composable
fun AppLockOverlay(
    onUnlockSuccess: () -> Unit,
    onLogoutClick: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val palette = LocalAppPalette.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnUnlock by androidx.compose.runtime.rememberUpdatedState(onUnlockSuccess)
    var availabilityState by remember {
        mutableStateOf(
            activity?.let { BiometricPromptManager(it).checkAvailability() }
                ?: BiometricAvailability.UNSUPPORTED
        )
    }
    var lockStatusMessage by remember {
        mutableStateOf("Your TruthLens session was locked due to inactivity.")
    }

    fun triggerBiometricUnlock() {
        val host = activity
        if (host == null) {
            availabilityState = BiometricAvailability.UNSUPPORTED
            lockStatusMessage = "Your TruthLens session was locked due to inactivity."
            return
        }
        val promptMgr = BiometricPromptManager(host)
        val availability = promptMgr.checkAvailability()
        availabilityState = availability
        if (availability == BiometricAvailability.READY) {
            promptMgr.showBiometricPrompt(
                onSuccess = { latestOnUnlock() },
                onCancelled = {
                    lockStatusMessage = "Authentication cancelled. Tap 'Unlock Session' to try again."
                },
                onError = { err ->
                    lockStatusMessage = "Authentication required: $err"
                },
                onFailed = {
                    lockStatusMessage = "Biometric not recognized. Please try again."
                },
                onUnavailable = { status, msg ->
                    availabilityState = status
                    lockStatusMessage = "$msg Tap 'Unlock Session' to resume."
                }
            )
        } else {
            lockStatusMessage = "Your TruthLens session was locked due to inactivity."
        }
    }

    // Trigger biometric prompt cleanly once the Activity window is RESUMED (re-evaluates if returning from OS Settings)
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && !BiometricPromptManager.isPromptActive) {
                if (availabilityState == BiometricAvailability.READY) {
                    triggerBiometricUnlock()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(obs)
        }
    }

    LaunchedEffect(Unit) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && !BiometricPromptManager.isPromptActive) {
            if (availabilityState == BiometricAvailability.READY) {
                triggerBiometricUnlock()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = palette.bgColors
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = palette.cardBg),
            border = BorderStroke(1.dp, palette.accent),
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        drawLockIcon(color = palette.accent, strokeWidth = 5f)
                    }
                }

                Text(
                    text = "Session Locked",
                    color = palette.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    text = lockStatusMessage,
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )

                Button(
                    onClick = {
                        if (availabilityState == BiometricAvailability.READY) {
                            triggerBiometricUnlock()
                        } else {
                            latestOnUnlock()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentSecondary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = "Unlock Session",
                        color = palette.onAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                if (availabilityState == BiometricAvailability.NONE_ENROLLED && activity != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { BiometricPromptManager(activity).openBiometricEnrollSettings() }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "Open Biometric Settings",
                                color = palette.accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x26F87171),
                    border = BorderStroke(1.dp, Color(0x4DF87171)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLogoutClick() }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "Log Out of Account",
                            color = LowTrustRed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MainAppNavPreview() {
    MyApplicationTheme {
        MainAppNav()
    }
}
