package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FirestoreKidzoRepository
import com.example.data.KidzoPreferences
import com.example.data.KidzoRole
import com.example.ui.AdminTab
import com.example.ui.AppPortal
import com.example.ui.KidzoViewModel
import com.example.ui.LoginEntryMode
import com.example.ui.auth.performSignOut
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DriverScreen
import com.example.ui.screens.NotProvisionedScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.OpeningAnimationOverlay
import com.example.ui.screens.ParentScreen
import com.example.ui.screens.RoleHubScreen
import com.example.ui.screens.SchoolRegistrationScreen
import com.example.messaging.KidzoNotificationHelper
import com.example.ui.theme.KidzoCobalt
import com.example.ui.theme.KidzoTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.functions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Fresh app open: defer blocking Auth sign-out off the main thread so the first frame draws immediately
        val isFreshLaunch = savedInstanceState == null
        val openedFromNotification = intent?.hasExtra(KidzoNotificationHelper.EXTRA_NOTIFICATION_TYPE) == true
        KidzoNotificationHelper.ensureDroppedChannel(this)
        enableEdgeToEdge()
        setContent {
            KidzoTheme {
                var showOpeningAnimation by remember {
                    mutableStateOf(isFreshLaunch && !openedFromNotification)
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    KidzoAppRoot(isFreshLaunch = isFreshLaunch)
                    if (showOpeningAnimation) {
                        OpeningAnimationOverlay(
                            onFinished = { showOpeningAnimation = false },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KidzoAppRoot(isFreshLaunch: Boolean = true) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val getOrCreateCredentialManager = remember(context) {
        var cached: CredentialManager? = null
        {
            cached ?: CredentialManager.create(context.applicationContext).also { cached = it }
        }
    }

    var currentUser by remember {
        mutableStateOf(if (isFreshLaunch) null else Firebase.auth.currentUser)
    }
    var freshSignOutDone by remember { mutableStateOf(!isFreshLaunch) }
    var loginEntryMode by remember { mutableStateOf(LoginEntryMode.ADMIN_ONLY) }
    var loginErrorMessage by remember { mutableStateOf<String?>(null) }
    var authSessionNonce by remember { mutableStateOf(0) }
    val freshSignOutCancelled = remember { AtomicBoolean(false) }

    LaunchedEffect(isFreshLaunch) {
        if (isFreshLaunch) {
            withContext(Dispatchers.IO) {
                if (!freshSignOutCancelled.get() && Firebase.auth.currentUser != null) {
                    runCatching { Firebase.auth.signOut() }
                }
                if (!freshSignOutCancelled.get()) {
                    runCatching {
                        getOrCreateCredentialManager().clearCredentialState(ClearCredentialStateRequest())
                    }
                }
            }
            freshSignOutDone = true
        }
    }

    DisposableEffect(freshSignOutDone) {
        if (!freshSignOutDone) {
            onDispose {}
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                val nextUser = auth.currentUser
                if (nextUser == null && currentUser != null) {
                    authSessionNonce += 1
                }
                currentUser = nextUser
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }
    }

    val user = currentUser
    if (user == null) {
        // Strict auth gate: no Firestore ViewModel or listener is created while signed out,
        // and Back after logout exits the app rather than returning to any protected screen.
        AuthScreen(
            initialEntryMode = loginEntryMode,
            externalErrorMessage = loginErrorMessage,
            credentialManagerProvider = getOrCreateCredentialManager,
            onEntryModeChanged = { mode ->
                if (loginEntryMode != mode) {
                    loginErrorMessage = null
                }
                loginEntryMode = mode
            },
            onClearExternalError = {
                loginErrorMessage = null
            },
            onAuthAttemptStarted = {
                freshSignOutCancelled.set(true)
            },
            onAuthSuccess = { mode ->
                freshSignOutCancelled.set(true)
                loginEntryMode = mode
                loginErrorMessage = null
                freshSignOutDone = true
                currentUser = Firebase.auth.currentUser
            },
        )
    } else {
        val activeSessionKey = "${user.uid}_${loginEntryMode.name}_$authSessionNonce"
        key(activeSessionKey) {
            AuthenticatedKidzoApp(
                currentUserId = user.uid,
                sessionKey = activeSessionKey,
                entryMode = loginEntryMode,
                onForceSignOutWithError = { message ->
                    loginErrorMessage = message
                    performSignOut(getOrCreateCredentialManager(), scope)
                },
                onUserSignOut = {
                    loginEntryMode = LoginEntryMode.ADMIN_ONLY
                    loginErrorMessage = null
                    performSignOut(getOrCreateCredentialManager(), scope)
                },
            )
        }
    }
}

@Composable
private fun AuthenticatedKidzoApp(
    currentUserId: String,
    sessionKey: String,
    entryMode: LoginEntryMode,
    onForceSignOutWithError: (String) -> Unit,
    onUserSignOut: () -> Unit,
) {
    val viewModel: KidzoViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val functions = runCatching { Firebase.functions }.getOrNull()
                KidzoViewModel(
                    repository = FirestoreKidzoRepository(db = db, functions = functions),
                    preferences = KidzoPreferences(app),
                    currentUserId = currentUserId,
                    entryMode = entryMode,
                )
            }
        },
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val signOutScope = rememberCoroutineScope()

    val onSignOut: () -> Unit = {
        viewModel.cancelStreams()
        if (uiState.access?.role == KidzoRole.PARENT) {
            signOutScope.launch {
                withTimeoutOrNull(2500L) {
                    viewModel.unregisterParentFcmTokenIfNeeded()
                }
                onUserSignOut()
            }
        } else {
            onUserSignOut()
        }
    }

    // If server-side role does not match the login option tapped (or is unprovisioned),
    // immediately deny access, sign out, and display the error on the login screen.
    LaunchedEffect(uiState.accessDeniedMessage) {
        val denied = uiState.accessDeniedMessage
        if (denied != null) {
            viewModel.cancelStreams()
            onForceSignOutWithError(denied)
        }
    }

    LaunchedEffect(uiState.statusToast) {
        val message = uiState.statusToast
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.dismissToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val access = uiState.access
        when {
            uiState.roleError != null && !uiState.isResolvingRole -> {
                NotProvisionedScreen(
                    email = Firebase.auth.currentUser?.email.orEmpty().ifBlank { "your account" },
                    onRetry = viewModel::loadSessionAccess,
                    onSignOut = onSignOut,
                )
            }

            uiState.needsSchoolRegistration && !uiState.isResolvingRole -> {
                SchoolRegistrationScreen(
                    email = uiState.pendingRegistrationEmail.ifBlank {
                        Firebase.auth.currentUser?.email.orEmpty()
                    },
                    initialAdminName = uiState.pendingRegistrationDisplayName,
                    isSubmitting = uiState.isRegisteringSchool,
                    errorMessage = uiState.schoolRegistrationError,
                    onSubmit = viewModel::submitSchoolRegistration,
                    onSignOut = onSignOut,
                )
            }

            uiState.isResolvingRole || uiState.accessDeniedMessage != null || access == null -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(color = KidzoCobalt)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Verifying your Kidzo access…")
                }
            }

            uiState.showOnboarding && access.role == KidzoRole.ADMIN -> {
                OnboardingScreen(
                    currentIndex = uiState.onboardingIndex,
                    onIndexChanged = viewModel::setOnboardingIndex,
                    onFinish = viewModel::finishOnboarding,
                )
            }

            access.role == KidzoRole.DRIVER -> {
                DriverScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onSignOut = onSignOut,
                )
            }

            access.role == KidzoRole.PARENT -> {
                ParentScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onBackToHub = null,
                    onSignOut = onSignOut,
                )
            }

            else -> {
                // Admin screens and design remain unchanged
                Crossfade(
                    targetState = uiState.currentPortal,
                    animationSpec = tween(durationMillis = 220),
                    label = "portal_crossfade",
                ) { portal ->
                    when (portal) {
                        AppPortal.ADMIN -> AdminScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onBackToHub = { viewModel.openPortal(AppPortal.HUB) },
                            onSignOut = onSignOut,
                        )
                        else -> RoleHubScreen(
                            uiState = uiState,
                            onOpenBuses = { viewModel.openAdminSection(AdminTab.BUSES) },
                            onOpenDrivers = { viewModel.openAdminSection(AdminTab.DRIVERS) },
                            onOpenParents = { viewModel.openAdminSection(AdminTab.PARENTS) },
                            onReplayIntro = viewModel::replayOnboarding,
                            onSignOut = onSignOut,
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
        )
    }
}
