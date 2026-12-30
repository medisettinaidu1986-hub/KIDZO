package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DriverRosterDoc
import com.example.ui.DriverTab
import com.example.ui.KidzoUiState
import com.example.ui.KidzoViewModel
import com.example.ui.ScanResultState
import com.example.ui.TripPeriod
import com.example.ui.components.KidzoCard
import com.example.ui.components.KidzoPortalHeader
import com.example.ui.components.QrPhotoScannerCard
import com.example.ui.components.SimulatedRouteMapCard
import com.example.ui.theme.KidzoCobalt
import com.example.ui.theme.KidzoDriverAccent
import com.example.ui.theme.KidzoDriverInk
import com.example.ui.theme.KidzoDriverLine
import com.example.ui.theme.KidzoDriverOrange
import com.example.ui.theme.KidzoParentAccent
import com.example.ui.theme.KidzoSosRed
import com.example.ui.theme.KidzoWarmCard

@Composable
fun DriverScreen(
    uiState: KidzoUiState,
    viewModel: KidzoViewModel,
    onSignOut: () -> Unit,
) {
    val bus = uiState.driverBuses.firstOrNull()
    val busName = bus?.name ?: "Assigned Bus"
    val routeLabel = bus?.routeLabel?.ifBlank { "Start to school" } ?: "Start to school"
    val assignedRoster = uiState.driverRoster

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KidzoDriverOrange)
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
                subtitle = uiState.access?.schoolDisplayName.orEmpty().ifBlank { "$busName • ${uiState.access?.displayName.orEmpty()}" },
                headerBg = KidzoDriverOrange,
                contentColor = KidzoDriverInk,
                onSwitchRole = null, // No switching out of Driver role or bus management
                onSignOut = onSignOut,
            )

            Box(modifier = Modifier.weight(1f)) {
                when (uiState.driverTab) {
                    DriverTab.ROUTE_MAP -> DriverRouteMapContent(busName, routeLabel, uiState, viewModel, assignedRoster.size)
                    DriverTab.SCANNER -> DriverScannerContent(uiState, viewModel)
                    DriverTab.SOS -> DriverSosContent(uiState, viewModel)
                    DriverTab.STUDENTS -> DriverStudentsContent(assignedRoster, viewModel)
                }
            }

            Surface(
                color = KidzoWarmCard,
                border = androidx.compose.foundation.BorderStroke(2.dp, KidzoDriverLine),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DriverTab.entries.forEach { tab ->
                        val selected = uiState.driverTab == tab
                        val icon = when (tab) {
                            DriverTab.ROUTE_MAP -> Icons.Filled.DirectionsBus
                            DriverTab.SCANNER -> Icons.Filled.QrCodeScanner
                            DriverTab.SOS -> Icons.Filled.Warning
                            DriverTab.STUDENTS -> Icons.Filled.Groups
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (selected) KidzoDriverAccent else KidzoWarmCard,
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, if (selected) KidzoDriverAccent else KidzoDriverLine),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("driver_tab_${tab.name.lowercase()}")
                                .clickable { viewModel.selectDriverTab(tab) },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(icon, contentDescription = null, tint = if (selected) Color.White else KidzoDriverAccent, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "${tab.number}. ${tab.label}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else KidzoDriverInk,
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
private fun DriverRouteMapContent(
    busName: String,
    routeLabel: String,
    uiState: KidzoUiState,
    viewModel: KidzoViewModel,
    studentCount: Int,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            SimulatedRouteMapCard(
                busName = "$busName route",
                routeVariant = 0,
                subtitle = routeLabel,
                routeColor = KidzoCobalt,
                cardBg = KidzoWarmCard,
                borderColor = KidzoDriverLine,
                inkColor = KidzoDriverInk,
                isPlaying = uiState.mapPlaying,
                onTogglePlay = viewModel::toggleMapPlaying,
            )
        }
        item {
            TripPeriodSelectorCard(
                selectedPeriod = uiState.tripPeriod,
                onPeriodSelected = viewModel::selectTripPeriod,
            )
        }
        item {
            KidzoCard(containerColor = KidzoWarmCard, borderColor = KidzoDriverLine, borderWidth = 2.dp, cornerRadius = 24.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Assigned students", style = MaterialTheme.typography.bodyMedium, color = KidzoDriverInk.copy(alpha = 0.72f))
                        Text("$studentCount students on $busName", style = MaterialTheme.typography.titleLarge, color = KidzoDriverInk)
                    }
                    Surface(
                        shape = CircleShape,
                        color = KidzoDriverAccent.copy(alpha = 0.14f),
                        modifier = Modifier.clickable { viewModel.selectDriverTab(DriverTab.STUDENTS) },
                    ) {
                        Text("View", style = MaterialTheme.typography.labelLarge, color = KidzoDriverAccent, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TripPeriodSelectorCard(
    selectedPeriod: TripPeriod,
    onPeriodSelected: (TripPeriod) -> Unit,
) {
    KidzoCard(containerColor = KidzoWarmCard, borderColor = KidzoDriverLine, borderWidth = 2.dp, cornerRadius = 24.dp) {
        Text(
            text = "Trip",
            style = MaterialTheme.typography.titleMedium,
            color = KidzoDriverInk,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (selectedPeriod == TripPeriod.MORNING) {
                "Morning: Pick Up at home • Drop at school"
            } else {
                "Evening: Pick Up at school • Drop at home"
            },
            style = MaterialTheme.typography.bodySmall,
            color = KidzoDriverInk.copy(alpha = 0.72f),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TripPeriod.entries.forEach { period ->
                val selected = selectedPeriod == period
                FilterChip(
                    selected = selected,
                    onClick = { onPeriodSelected(period) },
                    label = {
                        Text(
                            text = period.label,
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    leadingIcon = if (selected) {
                        { Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = KidzoDriverAccent,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("driver_trip_${period.wireValue}"),
                )
            }
        }
    }
}

@Composable
private fun DriverScannerContent(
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
            TripPeriodSelectorCard(
                selectedPeriod = uiState.tripPeriod,
                onPeriodSelected = viewModel::selectTripPeriod,
            )
        }
        item {
            QrPhotoScannerCard(
                prompt = "Choose a photo of an assigned student's QR code.",
                accentColor = KidzoDriverAccent,
                inkColor = KidzoDriverInk,
                cardBg = KidzoWarmCard,
                borderColor = KidzoDriverLine,
                isScanning = uiState.driverScanState is ScanResultState.Scanning,
                onImageSelected = { uri -> viewModel.scanDriverQr(context, uri) },
            ) {
                when (val result = uiState.driverScanState) {
                    is ScanResultState.DriverMatch -> {
                        val student = result.student
                        val pickedUpDone = viewModel.isTripActionCompleted(student.studentId, isPickup = true)
                        val droppedDone = viewModel.isTripActionCompleted(student.studentId, isPickup = false)
                        ScanFeedbackBox(student.name, isError = false)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { viewModel.submitDriverTripAction(student, isPickup = true) },
                                enabled = !uiState.isTripActionInFlight && !pickedUpDone,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = KidzoParentAccent),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("driver_scan_pick_up_button"),
                            ) {
                                if (pickedUpDone) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(if (pickedUpDone) "Picked Up" else "Pick Up")
                            }
                            OutlinedButton(
                                onClick = { viewModel.submitDriverTripAction(student, isPickup = false) },
                                enabled = !uiState.isTripActionInFlight && !droppedDone,
                                shape = CircleShape,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = KidzoDriverAccent),
                                border = androidx.compose.foundation.BorderStroke(1.5.dp, KidzoDriverAccent),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("driver_scan_drop_button"),
                            ) {
                                if (droppedDone) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(if (droppedDone) "Dropped" else "Drop")
                            }
                        }
                    }
                    is ScanResultState.NoMatch -> ScanFeedbackBox(result.message, isError = true)
                    is ScanResultState.Error -> ScanFeedbackBox(result.message, isError = true)
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun DriverSosContent(
    uiState: KidzoUiState,
    viewModel: KidzoViewModel,
) {
    val context = LocalContext.current
    val emergencyNumber = stringResource(R.string.emergency_call_number)

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            KidzoCard(containerColor = KidzoWarmCard, borderColor = KidzoDriverLine, borderWidth = 2.dp, cornerRadius = 24.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(160.dp)
                            .clip(CircleShape)
                            .background(KidzoSosRed)
                            .testTag("driver_sos_button")
                            .clickable(onClick = viewModel::triggerSosDemo),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("SOS", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = uiState.driverSosMessage ?: "Demo: no alert is really sent.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (uiState.driverSosMessage != null) KidzoSosRed else KidzoDriverInk,
                        fontWeight = if (uiState.driverSosMessage != null) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$emergencyNumber"))) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = KidzoDriverAccent),
                        modifier = Modifier.height(48.dp).testTag("call_emergency_112_button"),
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Call $emergencyNumber")
                    }
                }
            }
        }
    }
}

@Composable
private fun DriverStudentsContent(
    students: List<DriverRosterDoc>,
    viewModel: KidzoViewModel,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            KidzoCard(containerColor = KidzoWarmCard, borderColor = KidzoDriverLine, borderWidth = 2.dp, cornerRadius = 24.dp) {
                Text("${students.size} students", style = MaterialTheme.typography.displaySmall, color = KidzoDriverInk)
            }
        }
        items(students, key = { it.studentId }) { student ->
            // Driver view shows ONLY: name, photo (strictly if parent consented), stop, and boarding status.
            KidzoCard(containerColor = KidzoWarmCard, borderColor = KidzoDriverLine, borderWidth = 2.dp, cornerRadius = 24.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (student.photoConsent && student.photoUrl.isNotBlank()) {
                        AsyncImage(
                            model = student.photoUrl,
                            contentDescription = "Photo of ${student.name}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(KidzoDriverLine.copy(alpha = 0.4f)),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(KidzoDriverOrange.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "No photo available for ${student.name}",
                                tint = KidzoDriverAccent,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }

                    Column(Modifier.weight(1f)) {
                        Text(student.name, style = MaterialTheme.typography.titleLarge, color = KidzoDriverInk)
                        Text(
                            text = "Stop: ${student.stopName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KidzoDriverInk.copy(alpha = 0.72f),
                        )
                    }
                    FilterChip(
                        selected = student.boarded,
                        onClick = { viewModel.toggleRosterStudentBoarding(student, !student.boarded) },
                        label = { Text(if (student.boarded) "Mark Dropped" else "Board") },
                        leadingIcon = if (student.boarded) {
                            { Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFDCFCE7),
                            selectedLabelColor = KidzoParentAccent,
                            selectedLeadingIconColor = KidzoParentAccent,
                        ),
                        modifier = Modifier.testTag("toggle_board_${student.qrId}"),
                    )
                }
            }
        }
    }
}
