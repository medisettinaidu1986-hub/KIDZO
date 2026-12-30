package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.KidzoRole
import com.example.messaging.KidzoNotificationHelper
import com.example.ui.KidzoUiState
import com.example.ui.KidzoViewModel
import com.example.ui.ParentTab
import com.example.ui.ScanResultState
import com.example.ui.components.KidzoCard
import com.example.ui.components.KidzoPortalHeader
import com.example.ui.components.QrPhotoScannerCard
import com.example.ui.components.SimulatedRouteMapCard
import com.example.ui.theme.KidzoCobalt
import com.example.ui.theme.KidzoDriverAccent
import com.example.ui.theme.KidzoDriverLine
import com.example.ui.theme.KidzoParentAccent
import com.example.ui.theme.KidzoParentGreen
import com.example.ui.theme.KidzoParentHeader
import com.example.ui.theme.KidzoParentInk
import com.example.ui.theme.KidzoSosRed
import com.example.ui.theme.KidzoWarmCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ParentScreen(
    uiState: KidzoUiState,
    viewModel: KidzoViewModel,
    onBackToHub: (() -> Unit)?,
    onSignOut: () -> Unit,
) {
    if (onBackToHub != null) {
        BackHandler(onBack = onBackToHub)
    }

    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.syncParentFcmToken()
        }
    }

    LaunchedEffect(uiState.access?.uid, uiState.access?.role) {
        if (uiState.access?.role == KidzoRole.PARENT) {
            KidzoNotificationHelper.ensureDroppedChannel(context)
            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !KidzoNotificationHelper.hasNotificationPermission(context)
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.syncParentFcmToken()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KidzoParentGreen)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
        ) {
            KidzoPortalHeader(
                title = "Kidzo",
                subtitle = uiState.access?.schoolDisplayName.orEmpty().ifBlank { uiState.access?.displayName.orEmpty().ifBlank { "Parent portal" } },
                headerBg = KidzoParentHeader,
                contentColor = KidzoParentInk,
                onSwitchRole = if (uiState.access?.role == KidzoRole.ADMIN) onBackToHub else null,
                onSignOut = onSignOut,
            )

            Box(modifier = Modifier.weight(1f)) {
                when (uiState.parentTab) {
                    ParentTab.BUSES -> ParentBusesContent(uiState, viewModel)
                    ParentTab.DRIVERS -> ParentDriversContent(uiState)
                    ParentTab.SCANNER -> ParentScannerContent(uiState, viewModel)
                    ParentTab.GPS -> ParentGpsContent(uiState, viewModel)
                    ParentTab.NOTIFICATIONS -> ParentNotificationsContent(uiState)
                }
            }

            Surface(
                color = KidzoWarmCard,
                border = BorderStroke(2.dp, KidzoDriverLine),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    ParentTab.entries.forEach { tab ->
                        val selected = uiState.parentTab == tab
                        val icon = when (tab) {
                            ParentTab.BUSES -> Icons.Filled.DirectionsBus
                            ParentTab.DRIVERS -> Icons.Filled.Badge
                            ParentTab.SCANNER -> Icons.Filled.QrCodeScanner
                            ParentTab.GPS -> Icons.Filled.LocationOn
                            ParentTab.NOTIFICATIONS -> Icons.Filled.Notifications
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (selected) KidzoDriverAccent else KidzoWarmCard,
                            border = BorderStroke(1.5.dp, if (selected) KidzoDriverAccent else KidzoDriverLine),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("parent_tab_${tab.name.lowercase()}")
                                .clickable { viewModel.selectParentTab(tab) },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(icon, contentDescription = null, tint = if (selected) Color.White else KidzoParentAccent, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "${tab.number}. ${tab.label}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else KidzoParentInk,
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
private fun ParentBusesContent(
    uiState: KidzoUiState,
    viewModel: KidzoViewModel,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            KidzoCard(containerColor = KidzoWarmCard, borderColor = KidzoDriverLine, borderWidth = 2.dp, cornerRadius = 24.dp) {
                Text("${uiState.buses.size} bus${if (uiState.buses.size == 1) "" else "es"}", style = MaterialTheme.typography.displaySmall, color = KidzoParentInk)
                Spacer(modifier = Modifier.height(6.dp))
                val label = uiState.buses.joinToString(", ") { it.name }.ifBlank { "No bus assigned yet" }
                Text("$label, your child's route", style = MaterialTheme.typography.bodyLarge, color = KidzoParentInk)
            }
        }

        // Explicit Parent Photo Consent toggle per child (enforced in firestore.rules & storage.rules)
        items(uiState.students, key = { it.studentId }) { student ->
            KidzoCard(containerColor = KidzoWarmCard, borderColor = KidzoDriverLine, borderWidth = 2.dp, cornerRadius = 24.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(student.name, style = MaterialTheme.typography.titleLarge, color = KidzoParentInk)
                        Text(
                            text = if (student.boarded) "On ${student.busName}" else "Waiting at ${student.stopName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KidzoParentInk.copy(alpha = 0.72f),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (student.boarded) Color(0xFFDCFCE7) else Color(0xFFFEF3C7),
                    ) {
                        Text(
                            text = if (student.boarded) "Boarded" else "Waiting",
                            style = MaterialTheme.typography.labelSmall,
                            color = KidzoParentInk,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF0FDF4),
                    border = BorderStroke(1.dp, KidzoParentAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = KidzoParentAccent, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Photo storage consent", style = MaterialTheme.typography.labelLarge, color = KidzoParentInk)
                            Text(
                                text = if (student.photoConsent) "Consent granted. Child photos may be stored securely." else "Off. Storage & database rules block storing any child photo.",
                                style = MaterialTheme.typography.labelSmall,
                                color = KidzoParentInk.copy(alpha = 0.78f),
                            )
                        }
                        Switch(
                            checked = student.photoConsent,
                            onCheckedChange = { checked -> viewModel.setParentPhotoConsent(student, checked) },
                            modifier = Modifier.testTag("photo_consent_switch_${student.studentId}"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentDriversContent(uiState: KidzoUiState) {
    val context = LocalContext.current
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (uiState.buses.isEmpty()) {
            item {
                KidzoCard(containerColor = KidzoWarmCard, borderColor = KidzoDriverLine, borderWidth = 2.dp, cornerRadius = 24.dp) {
                    Text("No driver assigned yet.", style = MaterialTheme.typography.bodyLarge, color = KidzoParentInk)
                }
            }
        } else {
            items(uiState.buses, key = { it.busId }) { bus ->
                KidzoCard(containerColor = KidzoWarmCard, borderColor = KidzoDriverLine, borderWidth = 2.dp, cornerRadius = 24.dp) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${bus.name}: ${bus.driverName.ifBlank { "Unassigned" }}", style = MaterialTheme.typography.titleLarge, color = KidzoParentInk)
                            if (bus.driverPhone.isNotBlank()) {
                                Text("Phone: ${bus.driverPhone}", style = MaterialTheme.typography.bodyMedium, color = KidzoParentInk.copy(alpha = 0.72f))
                            }
                        }
                        if (bus.driverPhone.isNotBlank()) {
                            Surface(shape = CircleShape, color = KidzoParentAccent.copy(alpha = 0.14f)) {
                                IconButton(
                                    onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${bus.driverPhone}"))) },
                                    modifier = Modifier.testTag("call_driver_${bus.busId}"),
                                ) {
                                    Icon(Icons.Filled.Call, contentDescription = "Call ${bus.driverName}", tint = KidzoParentAccent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentScannerContent(
    uiState: KidzoUiState,
    viewModel: KidzoViewModel,
) {
    val context = LocalContext.current
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            QrPhotoScannerCard(
                prompt = "Choose a photo of your child's QR code.",
                accentColor = KidzoParentAccent,
                inkColor = KidzoParentInk,
                cardBg = KidzoWarmCard,
                borderColor = KidzoDriverLine,
                isScanning = uiState.parentScanState is ScanResultState.Scanning,
                onImageSelected = { uri -> viewModel.scanParentQr(context, uri) },
            ) {
                when (val result = uiState.parentScanState) {
                    is ScanResultState.ParentMatch -> ScanFeedbackBox("Your child: ${result.student.name}", isError = false)
                    is ScanResultState.NoMatch -> ScanFeedbackBox(result.message, isError = true)
                    is ScanResultState.Error -> ScanFeedbackBox(result.message, isError = true)
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun ParentGpsContent(
    uiState: KidzoUiState,
    viewModel: KidzoViewModel,
) {
    val busName = uiState.buses.firstOrNull()?.name ?: "Bus 1"
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            SimulatedRouteMapCard(
                busName = busName,
                routeVariant = 0,
                subtitle = "Child's route: start to school",
                routeColor = KidzoCobalt,
                cardBg = KidzoWarmCard,
                borderColor = KidzoDriverLine,
                inkColor = KidzoParentInk,
                isPlaying = uiState.mapPlaying,
                onTogglePlay = viewModel::toggleMapPlaying,
            )
        }
    }
}

@Composable
private fun ParentNotificationsContent(uiState: KidzoUiState) {
    val formatter = SimpleDateFormat("h:mm a", Locale.getDefault())
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (uiState.notifications.isEmpty()) {
            item {
                KidzoCard(containerColor = KidzoWarmCard, borderColor = KidzoDriverLine, borderWidth = 2.dp, cornerRadius = 24.dp) {
                    Text("No notifications yet.", style = MaterialTheme.typography.bodyLarge, color = KidzoParentInk)
                }
            }
        } else {
            items(uiState.notifications, key = { it.notificationId }) { item ->
                val isSos = item.type == "sos"
                val isDropped = item.type == "dropped"
                val millis = (item.droppedAt ?: item.createdAt)?.toDate()?.time ?: System.currentTimeMillis()
                val formattedTime = formatter.format(Date(millis))
                val cardBg = when {
                    isSos -> Color(0xFFFEE2E2)
                    isDropped -> Color(0xFFDCFCE7)
                    else -> KidzoWarmCard
                }
                val cardBorder = when {
                    isSos -> KidzoSosRed
                    isDropped -> KidzoParentAccent
                    else -> KidzoDriverLine
                }
                val iconTint = when {
                    isSos -> KidzoSosRed
                    else -> KidzoParentAccent
                }
                val bodyColor = if (isSos) KidzoSosRed else KidzoParentInk
                KidzoCard(
                    containerColor = cardBg,
                    borderColor = cardBorder,
                    borderWidth = 2.dp,
                    cornerRadius = 24.dp,
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = when {
                                isSos -> Icons.Filled.Warning
                                isDropped -> Icons.Filled.CheckCircle
                                else -> Icons.Filled.Notifications
                            },
                            contentDescription = when {
                                isSos -> "SOS alert"
                                isDropped -> "Dropped notification"
                                else -> "Notification"
                            },
                            tint = iconTint,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            if (isDropped) {
                                Text(
                                    text = "Dropped",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = KidzoParentAccent,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                if (item.studentName.isNotBlank()) {
                                    Text(
                                        text = "Child: ${item.studentName}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = bodyColor,
                                    )
                                } else {
                                    Text(
                                        text = item.message,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = bodyColor,
                                    )
                                }
                                Text(
                                    text = "Time: $formattedTime",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = bodyColor.copy(alpha = 0.85f),
                                )
                                if (item.location.isNotBlank()) {
                                    Text(
                                        text = "Location: ${item.location}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = bodyColor.copy(alpha = 0.85f),
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.busName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bodyColor.copy(alpha = 0.65f),
                                )
                            } else {
                                Text(item.message, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = bodyColor)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("${item.busName} • $formattedTime", style = MaterialTheme.typography.labelSmall, color = bodyColor.copy(alpha = 0.65f))
                            }
                        }
                    }
                }
            }
        }
    }
}
