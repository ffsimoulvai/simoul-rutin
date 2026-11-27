package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.alarm.AlarmSoundPlayer
import com.example.alarm.RoutineAlarmScheduler
import com.example.auth.signOutUser
import com.example.data.model.UiState
import com.example.data.repository.ShimulRepository
import com.example.ui.components.AlarmPopupModal
import com.example.ui.components.CosmicAnimatedBackground
import com.example.ui.components.LiveClockHeader
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.RoutineScreen
import com.example.ui.theme.CosmicAbyss
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.RoutineQuizViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class MainTab {
    ROUTINE,
    QUIZ
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        RoutineAlarmScheduler.ensureNotificationChannel(this)
        setContent {
            MyApplicationTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            ShimulMainScreen(
                currentUserId = uid,
                userDisplayName = user.displayName ?: user.email
            )
        }
    }
}

@Composable
private fun ShimulMainScreen(
    currentUserId: String,
    userDisplayName: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: RoutineQuizViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                RoutineQuizViewModel(
                    repository = ShimulRepository(db),
                    currentUserId = currentUserId,
                    appContext = app.applicationContext
                )
            }
        }
    )

    // Request POST_NOTIFICATIONS gracefully on Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* Alarms continue working; notifications appear when granted */ }
    )

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val routinesState by viewModel.routinesState.collectAsStateWithLifecycle()
    val quizResultsState by viewModel.quizResultsState.collectAsStateWithLifecycle()
    val currentTimeMillis by viewModel.currentTimeMillis.collectAsStateWithLifecycle()
    val activeAlarmRoutine by viewModel.activeAlarmRoutine.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutatingRoutine.collectAsStateWithLifecycle()
    val quizState by viewModel.quizUiState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(MainTab.ROUTINE) }
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler(enabled = selectedTab == MainTab.QUIZ) {
        selectedTab = MainTab.ROUTINE
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    DisposableEffect(activeAlarmRoutine) {
        if (activeAlarmRoutine != null) {
            AlarmSoundPlayer.startAlarmFeedback(context)
        } else {
            AlarmSoundPlayer.stopAlarmFeedback(context)
        }
        onDispose {
            AlarmSoundPlayer.stopAlarmFeedback(context)
        }
    }

    CosmicAnimatedBackground {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    LiveClockHeader(
                        currentTimeMillis = currentTimeMillis,
                        userName = userDisplayName,
                        onTestAlarmClick = { viewModel.triggerTestAlarm() },
                        onShareClick = {
                            val items = (routinesState as? UiState.Success)?.data.orEmpty()
                            val summary = if (items.isEmpty()) {
                                "শিমুল ভাই অ্যাপে আমার রুটিন তালিকা"
                            } else {
                                buildString {
                                    appendLine("⏰ শিমুল ভাই — আমার দৈনন্দিন রুটিন:")
                                    items.forEachIndexed { idx, r ->
                                        val status = if (r.enabled) "সক্রিয়" else "বন্ধ"
                                        appendLine("${idx + 1}. ${r.title} — ${r.formattedTime12h()} ($status)")
                                    }
                                }
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "রুটিন শেয়ার করুন"))
                        },
                        onSignOutClick = {
                            signOutUser(credentialManager, scope)
                        }
                    )

                    GlassNavTabs(
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it }
                    )

                    Crossfade(
                        targetState = selectedTab,
                        modifier = Modifier.weight(1f),
                        label = "main_tab_crossfade"
                    ) { tab ->
                        when (tab) {
                            MainTab.ROUTINE -> {
                                RoutineScreen(
                                    routinesState = routinesState,
                                    isMutating = isMutating,
                                    onAddRoutine = viewModel::addRoutine,
                                    onUpdateRoutine = viewModel::updateRoutine,
                                    onToggleRoutine = viewModel::toggleRoutine,
                                    onDeleteRoutine = viewModel::deleteRoutine
                                )
                            }

                            MainTab.QUIZ -> {
                                QuizScreen(
                                    quizState = quizState,
                                    quizResultsState = quizResultsState,
                                    onSelectCategory = viewModel::selectQuizCategory,
                                    onSelectOption = viewModel::selectQuizOption,
                                    onNextQuestion = viewModel::nextQuizQuestion,
                                    onRestartQuiz = viewModel::restartQuiz
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val ringingRoutine = activeAlarmRoutine
    if (ringingRoutine != null) {
        AlarmPopupModal(
            routine = ringingRoutine,
            onDismiss = { viewModel.dismissAlarm() },
            onSnooze = { viewModel.snoozeAlarm() }
        )
    }
}

@Composable
private fun GlassNavTabs(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CosmicAbyss.copy(alpha = 0.55f))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NavTabItem(
            label = stringResource(R.string.tab_routine),
            icon = Icons.Filled.Alarm,
            selected = selectedTab == MainTab.ROUTINE,
            onClick = { onSelectTab(MainTab.ROUTINE) },
            modifier = Modifier
                .weight(1f)
                .testTag("tab_routine")
        )
        NavTabItem(
            label = stringResource(R.string.tab_quiz),
            icon = Icons.Filled.Psychology,
            selected = selectedTab == MainTab.QUIZ,
            onClick = { onSelectTab(MainTab.QUIZ) },
            modifier = Modifier
                .weight(1f)
                .testTag("tab_quiz")
        )
    }
}

@Composable
private fun NavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(
                brush = if (selected) {
                    Brush.linearGradient(listOf(CyanGlow, ElectricBlue))
                } else {
                    Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MidnightNavy else TextSecondary
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) MidnightNavy else TextSecondary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
