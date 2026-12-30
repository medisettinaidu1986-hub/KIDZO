package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.R
import com.example.ui.LoginEntryMode
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.theme.KidzoAdminBg
import com.example.ui.theme.KidzoAdminLine
import com.example.ui.theme.KidzoCobalt
import com.example.ui.theme.KidzoInk
import com.example.ui.theme.KidzoParentAccent
import com.example.ui.theme.KidzoSkyTint
import com.example.ui.theme.KidzoSosRed
import com.example.ui.theme.KidzoWarmCard

@Composable
fun AuthScreen(
    initialEntryMode: LoginEntryMode = LoginEntryMode.ADMIN_ONLY,
    externalErrorMessage: String? = null,
    credentialManagerProvider: (() -> CredentialManager)? = null,
    onEntryModeChanged: (LoginEntryMode) -> Unit = {},
    onClearExternalError: () -> Unit = {},
    onAuthAttemptStarted: () -> Unit = {},
    onAuthSuccess: (LoginEntryMode) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val resolveCredentialManager = remember(context, credentialManagerProvider) {
        var fallback: CredentialManager? = null
        {
            credentialManagerProvider?.invoke()
                ?: fallback
                ?: CredentialManager.create(context.applicationContext).also { fallback = it }
        }
    }

    var entryMode by remember(initialEntryMode) { mutableStateOf(initialEntryMode) }
    var isLoading by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    val errorToShow = externalErrorMessage ?: localError
    val isDriverParentMode = entryMode == LoginEntryMode.DRIVER_OR_PARENT

    var lastMode by remember { mutableStateOf(entryMode) }
    LaunchedEffect(entryMode) {
        if (lastMode != entryMode) {
            localError = null
            onClearExternalError()
            lastMode = entryMode
        }
    }

    BackHandler(enabled = isDriverParentMode) {
        entryMode = LoginEntryMode.ADMIN_ONLY
        onEntryModeChanged(LoginEntryMode.ADMIN_ONLY)
        localError = null
        onClearExternalError()
    }

    val isPreview = LocalInspectionMode.current
    var heroBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(isPreview) {
        if (!isPreview) {
            heroBitmap = withContext(Dispatchers.IO) {
                val options = BitmapFactory.Options().apply {
                    inSampleSize = 2
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeResource(context.resources, R.drawable.img_kidzo_hero, options)
                    ?.asImageBitmap()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(KidzoSkyTint.copy(alpha = 0.65f), KidzoAdminBg)),
            )
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = KidzoWarmCard,
                border = BorderStroke(1.5.dp, KidzoAdminLine),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (isDriverParentMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start,
                        ) {
                            TextButton(
                                onClick = {
                                    entryMode = LoginEntryMode.ADMIN_ONLY
                                    onEntryModeChanged(LoginEntryMode.ADMIN_ONLY)
                                    localError = null
                                    onClearExternalError()
                                },
                                modifier = Modifier.testTag("driver_parent_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to Admin Login",
                                    tint = KidzoCobalt,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Back",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = KidzoCobalt,
                                )
                            }
                        }
                    }

                    val bannerModifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(18.dp))
                    when {
                        heroBitmap != null -> Image(
                            bitmap = heroBitmap!!,
                            contentDescription = "Kidzo school bus banner",
                            contentScale = ContentScale.Crop,
                            modifier = bannerModifier,
                        )
                        isPreview -> Image(
                            painter = painterResource(R.drawable.img_kidzo_hero),
                            contentDescription = "Kidzo school bus banner",
                            contentScale = ContentScale.Crop,
                            modifier = bannerModifier,
                        )
                        else -> Box(
                            modifier = bannerModifier.background(KidzoSkyTint.copy(alpha = 0.55f)),
                        )
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = if (isDriverParentMode) "Driver / Parent Login" else "Admin Login",
                        style = MaterialTheme.typography.headlineMedium,
                        color = KidzoCobalt,
                        textAlign = TextAlign.Center,
                    )
                    if (isDriverParentMode) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Kidzo — Accounts created by your school admin",
                            style = MaterialTheme.typography.titleMedium,
                            color = KidzoInk,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    } else {
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFEFF6FF),
                        border = BorderStroke(1.dp, KidzoAdminLine),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = KidzoCobalt,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = if (isDriverParentMode) {
                                    "Sign in with the Google account assigned by your school admin. Your role is checked on the server and opens only your Driver or Parent screen."
                                } else {
                                    "Sign-in is required. Admin accounts only. No self sign-up: only an admin can create Driver and Parent accounts."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = KidzoInk.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    if (errorToShow != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFFEE2E2),
                            border = BorderStroke(1.dp, KidzoSosRed.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_error_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = KidzoSosRed,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = errorToShow,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KidzoSosRed,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            onAuthAttemptStarted()
                            onClearExternalError()
                            localError = null
                            isLoading = true
                            val activeMode = entryMode
                            onEntryModeChanged(activeMode)
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = resolveCredentialManager(),
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess(activeMode)
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    localError = msg
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                },
                            )
                        },
                        enabled = !isLoading,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = KidzoCobalt),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button"),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                            )
                        } else {
                            Icon(Icons.Filled.Login, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign in with Google", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    if (!isDriverParentMode) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = {
                                entryMode = LoginEntryMode.DRIVER_OR_PARENT
                                onEntryModeChanged(LoginEntryMode.DRIVER_OR_PARENT)
                                localError = null
                                onClearExternalError()
                            },
                            modifier = Modifier.testTag("toggle_driver_parent_login_link"),
                        ) {
                            Text(
                                text = "Driver / Parent login",
                                style = MaterialTheme.typography.labelLarge,
                                color = KidzoCobalt,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotProvisionedScreen(
    email: String,
    onRetry: () -> Unit,
    onSignOut: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KidzoAdminBg)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = KidzoWarmCard,
                border = BorderStroke(1.5.dp, KidzoAdminLine),
                shadowElevation = 1.dp,
                modifier = Modifier.widthIn(max = 420.dp),
            ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFEF3C7)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = Color(0xFFB45309),
                        modifier = Modifier.size(36.dp),
                    )
                }
                Text(
                    text = "Account not assigned yet",
                    style = MaterialTheme.typography.headlineMedium,
                    color = KidzoInk,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "You signed in as $email, but no Kidzo role has been created for this account. Ask your school admin to provision you as a Driver or Parent.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = KidzoInk.copy(alpha = 0.82f),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Users cannot assign or change their own role.",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = KidzoParentAccent,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onRetry,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = KidzoCobalt),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("retry_role_check_button"),
                ) {
                    Text("Check Access Again")
                }
                OutlinedButton(
                    onClick = onSignOut,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("not_provisioned_sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign out")
                }
            }
        }
    }
}
