package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.KIDZO_BUSES
import com.example.data.StudentDoc
import com.example.ui.AdminTab
import com.example.ui.InviteBanner
import com.example.ui.KidzoUiState
import com.example.ui.KidzoViewModel
import com.example.ui.ScanResultState
import com.example.ui.components.KidzoCard
import com.example.ui.components.KidzoDetailRow
import com.example.ui.components.KidzoDropdownField
import com.example.ui.components.KidzoPortalHeader
import com.example.ui.components.QrCodeDisplay
import com.example.ui.components.QrPhotoScannerCard
import com.example.ui.components.SimulatedRouteMapCard
import com.example.ui.theme.KidzoAdminBg
import com.example.ui.theme.KidzoAdminLine
import com.example.ui.theme.KidzoBusYellow
import com.example.ui.theme.KidzoBusYellowAccent
import com.example.ui.theme.KidzoBusYellowInk
import com.example.ui.theme.KidzoBusYellowSoft
import com.example.ui.theme.KidzoCobalt
import com.example.ui.theme.KidzoDriverOrange
import com.example.ui.theme.KidzoInk
import com.example.ui.theme.KidzoParentAccent
import com.example.ui.theme.KidzoParentGreen
import com.example.ui.theme.KidzoSkyTint
import com.example.ui.theme.KidzoSosRed
import com.example.ui.theme.KidzoStudentViolet
import com.example.ui.theme.KidzoWarmCard

private val BUS_FLOW_TABS = listOf(AdminTab.BUSES, AdminTab.STUDENTS, AdminTab.SCAN, AdminTab.MAP)

private fun tintForAdminTab(tab: AdminTab): Color = when (tab) {
    AdminTab.BUSES -> KidzoBusYellowSoft
    AdminTab.DRIVERS -> KidzoDriverOrange
    AdminTab.PARENTS -> KidzoParentGreen
    AdminTab.STUDENTS -> KidzoStudentViolet
    AdminTab.SCAN -> KidzoAdminBg
    AdminTab.MAP -> KidzoSkyTint
}

private fun titleForAdminTab(tab: AdminTab): String = when (tab) {
    AdminTab.BUSES -> "Buses"
    AdminTab.DRIVERS -> "Drivers"
    AdminTab.PARENTS -> "Parents"
    AdminTab.STUDENTS -> "Students & QR"
    AdminTab.SCAN -> "Scan QR"
    AdminTab.MAP -> "Route Map"
}

@Composable
fun AdminScreen(
    uiState: KidzoUiState,
    viewModel: KidzoViewModel,
    onBackToHub: () -> Unit,
    onSignOut: () -> Unit,
) {
    val isInBusSubScreen = uiState.adminTab in listOf(AdminTab.STUDENTS, AdminTab.SCAN, AdminTab.MAP)
    val isInBusFlow = uiState.adminTab in BUS_FLOW_TABS

    val onHeaderBack: () -> Unit = {
        if (isInBusSubScreen) {
            viewModel.selectAdminTab(AdminTab.BUSES)
        } else {
            onBackToHub()
        }
    }

    BackHandler(onBack = onHeaderBack)

    val animatedBg by animateColorAsState(
        targetValue = tintForAdminTab(uiState.adminTab),
        animationSpec = tween(durationMillis = 260),
        label = "admin_tint_bg",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(animatedBg)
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
                subtitle = uiState.access?.schoolDisplayName.orEmpty().ifBlank { titleForAdminTab(uiState.adminTab) },
                headerBg = Color.White.copy(alpha = 0.78f),
                contentColor = KidzoInk,
                onSwitchRole = onHeaderBack,
                onSignOut = onSignOut,
                onReplayIntro = viewModel::replayOnboarding,
                backLabel = if (isInBusSubScreen) "Buses" else "Home",
                useBackArrow = true,
            )

            if (isInBusFlow) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BUS_FLOW_TABS.forEach { tab ->
                        val selected = uiState.adminTab == tab
                        val activeBg = if (tab == AdminTab.BUSES) KidzoBusYellowAccent else KidzoCobalt
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) activeBg else KidzoWarmCard,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) activeBg else KidzoAdminLine,
                            ),
                            modifier = Modifier
                                .testTag("admin_tab_${tab.name.lowercase()}")
                                .clickable { viewModel.selectAdminTab(tab) },
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else KidzoInk,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }

            when (uiState.adminTab) {
                AdminTab.BUSES -> AdminBusesContent(uiState, viewModel)
                AdminTab.DRIVERS -> AdminDriversContent(uiState, viewModel)
                AdminTab.PARENTS -> AdminParentsContent(uiState, viewModel)
                AdminTab.STUDENTS -> AdminStudentsContent(uiState, viewModel)
                AdminTab.SCAN -> AdminScanContent(uiState, viewModel)
                AdminTab.MAP -> AdminMapContent(uiState, viewModel)
            }
        }
    }
}

@Composable
private fun AdminBusesContent(
    uiState: KidzoUiState,
    viewModel: KidzoViewModel,
) {
    val busNames = remember(uiState.buses) {
        if (uiState.buses.isNotEmpty()) uiState.buses.map { it.name }.sorted() else KIDZO_BUSES
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            KidzoCard(borderColor = KidzoBusYellowAccent.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    AdminMetricPill("Buses", "${busNames.size}", Icons.Filled.DirectionsBus, KidzoBusYellowAccent)
                    AdminMetricPill("Drivers", "${uiState.drivers.size}", Icons.Filled.Badge, Color(0xFFC2410C))
                    AdminMetricPill("Students", "${uiState.students.size}", Icons.Filled.School, Color(0xFF6D28D9))
                }
            }
        }

        items(busNames) { busName ->
            val busStudents = uiState.students.filter { it.busName == busName }
            val busDoc = uiState.buses.find { it.name == busName }
            val matchedDriver = uiState.drivers.find { it.busName == busName }
            val driverLabel = when {
                !matchedDriver?.name.isNullOrBlank() -> matchedDriver!!.name
                !busDoc?.driverName.isNullOrBlank() && busDoc!!.driverName != "Unassigned" -> busDoc.driverName
                else -> "Unassigned"
            }
            val driverPhone = matchedDriver?.phone?.takeIf { it.isNotBlank() }
                ?: busDoc?.driverPhone?.takeIf { it.isNotBlank() }

            KidzoCard(borderColor = KidzoBusYellowAccent.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = busName,
                            style = MaterialTheme.typography.titleLarge,
                            color = KidzoBusYellowInk,
                        )
                        Text(
                            text = busDoc?.routeLabel ?: "School route: start to school",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KidzoInk.copy(alpha = 0.7f),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = KidzoBusYellow,
                    ) {
                        Text(
                            text = "${busStudents.size} students",
                            style = MaterialTheme.typography.labelMedium,
                            color = KidzoBusYellowInk,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = KidzoDriverOrange.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Badge,
                            contentDescription = null,
                            tint = Color(0xFF9A3412),
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (driverPhone != null) "Driver: $driverLabel ($driverPhone)" else "Driver: $driverLabel",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = KidzoInk,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Students",
                    style = MaterialTheme.typography.labelLarge,
                    color = KidzoInk.copy(alpha = 0.78f),
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (busStudents.isEmpty()) {
                    Text(
                        text = "No students assigned yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KidzoInk.copy(alpha = 0.65f),
                    )
                } else {
                    busStudents.forEach { student ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${student.name}, class ${student.studentClass}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = KidzoInk,
                                )
                                Text(
                                    text = "Stop: ${student.stopName} · Parent: ${student.parentName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KidzoInk.copy(alpha = 0.65f),
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (student.boarded) Color(0xFFDCFCE7) else Color(0xFFF3F4F6),
                            ) {
                                Text(
                                    text = if (student.boarded) "Boarded" else "Waiting",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (student.boarded) KidzoParentAccent else KidzoInk.copy(alpha = 0.7f),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Bus tools",
                style = MaterialTheme.typography.titleMedium,
                color = KidzoBusYellowInk,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BusToolCard(
                    title = "Students & QR",
                    subtitle = "Add students and view or save QR badges",
                    bgColor = KidzoStudentViolet.copy(alpha = 0.45f),
                    accentColor = Color(0xFF6D28D9),
                    icon = Icons.Filled.School,
                    testTag = "buses_open_students_button",
                    onClick = { viewModel.selectAdminTab(AdminTab.STUDENTS) },
                )
                BusToolCard(
                    title = "Scan QR",
                    subtitle = "Look up a student from a QR photo",
                    bgColor = Color(0xFFDBEAFE),
                    accentColor = KidzoCobalt,
                    icon = Icons.Filled.QrCodeScanner,
                    testTag = "buses_open_scan_button",
                    onClick = { viewModel.selectAdminTab(AdminTab.SCAN) },
                )
                BusToolCard(
                    title = "Route Map",
                    subtitle = "View simulated live route movement",
                    bgColor = KidzoSkyTint.copy(alpha = 0.7f),
                    accentColor = KidzoCobalt,
                    icon = Icons.Filled.Map,
                    testTag = "buses_open_map_button",
                    onClick = { viewModel.selectAdminTab(AdminTab.MAP) },
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun BusToolCard(
    title: String,
    subtitle: String,
    bgColor: Color,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = KidzoInk)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = KidzoInk.copy(alpha = 0.75f))
            }
        }
    }
}

@Composable
private fun AdminMetricPill(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = CircleShape,
            color = tint.copy(alpha = 0.14f),
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.headlineMedium, color = KidzoInk)
        Text(label, style = MaterialTheme.typography.labelMedium, color = KidzoInk.copy(alpha = 0.68f))
    }
}

@Composable
private fun AdminDriversContent(
    uiState: KidzoUiState,
    viewModel: KidzoViewModel,
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var loginId by remember { mutableStateOf("") }
    var bus by remember { mutableStateOf(KIDZO_BUSES.first()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val activeDriverEmails = remember(uiState.drivers) {
        uiState.drivers.map { it.email.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
    }
    val driverInvites = uiState.invites.filter { invite ->
        invite.role.equals("driver", ignoreCase = true) &&
            !(invite.status.equals("claimed", ignoreCase = true) && activeDriverEmails.contains(invite.email.trim().lowercase()))
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            KidzoCard(borderColor = Color(0xFFFB923C)) {
                Text("Add Driver", style = MaterialTheme.typography.titleLarge, color = KidzoInk)
                Text(
                    text = "Authorizes this Google email on the server so the driver can sign in with Google (you stay signed in as Admin).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KidzoInk.copy(alpha = 0.72f),
                )
                Spacer(modifier = Modifier.height(10.dp))
                AdminTextField(name, { name = it; validationError = null }, "Name", testTag = "driver_name_input")
                Spacer(modifier = Modifier.height(8.dp))
                AdminTextField(phone, { phone = it; validationError = null }, "Phone", KeyboardType.Phone, "driver_phone_input")
                Spacer(modifier = Modifier.height(8.dp))
                AdminTextField(email, { email = it; validationError = null }, "Email", KeyboardType.Email, "driver_email_input")
                Spacer(modifier = Modifier.height(8.dp))
                AdminTextField(loginId, { loginId = it; validationError = null }, "Login ID", testTag = "driver_login_input")
                Spacer(modifier = Modifier.height(8.dp))
                KidzoDropdownField("Bus", bus, KIDZO_BUSES, { bus = it }, testTag = "driver_bus_dropdown")
                if (validationError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(validationError!!, color = KidzoSosRed, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (name.isBlank() || phone.isBlank() || !email.contains("@") || loginId.isBlank()) {
                            validationError = "Enter Name, Phone, valid Google Email, and Login ID."
                        } else {
                            viewModel.createDriverInvite(name, phone, email, loginId, bus)
                            name = ""; phone = ""; email = ""; loginId = ""; validationError = null
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KidzoCobalt),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("add_driver_button"),
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Driver")
                }
            }
        }

        uiState.adminInviteBanner?.let { banner ->
            item { InviteBannerCard(banner = banner, onDismiss = viewModel::dismissInviteBanner) }
        }

        items(driverInvites, key = { "inv_${it.inviteId}" }) { invite ->
            val isActive = invite.status.equals("claimed", ignoreCase = true)
            val isRevoked = invite.status.equals("revoked", ignoreCase = true)
            val statusLabel = when {
                isActive -> "Active"
                isRevoked -> "Revoked"
                else -> "Invite pending"
            }
            val statusColor = when {
                isActive -> KidzoParentAccent
                isRevoked -> KidzoSosRed
                else -> Color(0xFFB45309)
            }
            val borderColor = when {
                isActive -> KidzoParentAccent.copy(alpha = 0.7f)
                isRevoked -> KidzoSosRed.copy(alpha = 0.7f)
                else -> Color(0xFFF59E0B)
            }
            KidzoCard(borderColor = borderColor) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        KidzoDetailRow("Name", invite.name, KidzoInk)
                        KidzoDetailRow("Email", invite.email, KidzoInk)
                        KidzoDetailRow("Phone", invite.phone, KidzoInk)
                        KidzoDetailRow("Login ID", invite.loginId, KidzoInk)
                        KidzoDetailRow("Bus", invite.busName, KidzoInk)
                        KidzoDetailRow("Status", statusLabel, statusColor)
                    }
                    IconButton(onClick = { viewModel.deleteInvite(invite.inviteId) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_item_cd), tint = KidzoSosRed.copy(alpha = 0.8f))
                    }
                }
            }
        }

        items(uiState.drivers, key = { it.driverId }) { driver ->
            KidzoCard(borderColor = Color(0xFFFB923C).copy(alpha = 0.65f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        KidzoDetailRow("Name", driver.name, KidzoInk)
                        if (driver.email.isNotBlank()) {
                            KidzoDetailRow("Email", driver.email, KidzoInk)
                        }
                        KidzoDetailRow("Phone", driver.phone, KidzoInk)
                        KidzoDetailRow("Login ID", driver.loginId, KidzoInk)
                        KidzoDetailRow("Bus", driver.busName, KidzoInk)
                        KidzoDetailRow("Status", "Active", KidzoParentAccent)
                    }
                    IconButton(onClick = { viewModel.deleteDriver(driver.driverId) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_item_cd), tint = KidzoSosRed.copy(alpha = 0.8f))
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun AdminParentsContent(
    uiState: KidzoUiState,
    viewModel: KidzoViewModel,
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var loginId by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val activeParentEmails = remember(uiState.parents) {
        uiState.parents.map { it.email.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
    }
    val parentInvites = uiState.invites.filter { invite ->
        invite.role.equals("parent", ignoreCase = true) &&
            !(invite.status.equals("claimed", ignoreCase = true) && activeParentEmails.contains(invite.email.trim().lowercase()))
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            KidzoCard(borderColor = Color(0xFF4ADE80)) {
                Text("Add Parent", style = MaterialTheme.typography.titleLarge, color = KidzoInk)
                Text(
                    text = "Authorizes this Google email on the server so the parent can sign in with Google (you stay signed in as Admin).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KidzoInk.copy(alpha = 0.72f),
                )
                Spacer(modifier = Modifier.height(10.dp))
                AdminTextField(name, { name = it; validationError = null }, "Name", testTag = "parent_name_input")
                Spacer(modifier = Modifier.height(8.dp))
                AdminTextField(phone, { phone = it; validationError = null }, "Phone", KeyboardType.Phone, "parent_phone_input")
                Spacer(modifier = Modifier.height(8.dp))
                AdminTextField(email, { email = it; validationError = null }, "Email", KeyboardType.Email, "parent_email_input")
                Spacer(modifier = Modifier.height(8.dp))
                AdminTextField(loginId, { loginId = it; validationError = null }, "Login ID", testTag = "parent_login_input")
                Spacer(modifier = Modifier.height(8.dp))
                AdminTextField(address, { address = it; validationError = null }, "Address", testTag = "parent_address_input")
                if (validationError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(validationError!!, color = KidzoSosRed, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (name.isBlank() || phone.isBlank() || !email.contains("@") || loginId.isBlank() || address.isBlank()) {
                            validationError = "Enter Name, Phone, valid Google Email, Login ID, and Address."
                        } else {
                            viewModel.createParentInvite(name, phone, email, loginId, address)
                            name = ""; phone = ""; email = ""; loginId = ""; address = ""; validationError = null
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KidzoCobalt),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("add_parent_button"),
                ) {
                    Icon(Icons.Filled.FamilyRestroom, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Parent")
                }
            }
        }

        uiState.adminInviteBanner?.let { banner ->
            item { InviteBannerCard(banner = banner, onDismiss = viewModel::dismissInviteBanner) }
        }

        items(parentInvites, key = { "pinv_${it.inviteId}" }) { invite ->
            val isActive = invite.status.equals("claimed", ignoreCase = true)
            val isRevoked = invite.status.equals("revoked", ignoreCase = true)
            val statusLabel = when {
                isActive -> "Active"
                isRevoked -> "Revoked"
                else -> "Invite pending"
            }
            val statusColor = when {
                isActive -> KidzoParentAccent
                isRevoked -> KidzoSosRed
                else -> Color(0xFFB45309)
            }
            val borderColor = when {
                isActive -> KidzoParentAccent.copy(alpha = 0.7f)
                isRevoked -> KidzoSosRed.copy(alpha = 0.7f)
                else -> Color(0xFFF59E0B)
            }
            KidzoCard(borderColor = borderColor) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        KidzoDetailRow("Name", invite.name, KidzoInk)
                        KidzoDetailRow("Email", invite.email, KidzoInk)
                        KidzoDetailRow("Phone", invite.phone, KidzoInk)
                        KidzoDetailRow("Login ID", invite.loginId, KidzoInk)
                        KidzoDetailRow("Address", invite.address, KidzoInk)
                        KidzoDetailRow("Status", statusLabel, statusColor)
                    }
                    IconButton(onClick = { viewModel.deleteInvite(invite.inviteId) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_item_cd), tint = KidzoSosRed.copy(alpha = 0.8f))
                    }
                }
            }
        }

        items(uiState.parents, key = { it.parentId }) { parent ->
            KidzoCard(borderColor = Color(0xFF4ADE80).copy(alpha = 0.7f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        KidzoDetailRow("Name", parent.name, KidzoInk)
                        if (parent.email.isNotBlank()) {
                            KidzoDetailRow("Email", parent.email, KidzoInk)
                        }
                        KidzoDetailRow("Phone", parent.phone, KidzoInk)
                        KidzoDetailRow("Login ID", parent.loginId, KidzoInk)
                        KidzoDetailRow("Address", parent.address, KidzoInk)
                        KidzoDetailRow("Status", "Active", KidzoParentAccent)
                    }
                    IconButton(onClick = { viewModel.deleteParent(parent.parentId) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_item_cd), tint = KidzoSosRed.copy(alpha = 0.8f))
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun AdminStudentsContent(
    uiState: KidzoUiState,
    viewModel: KidzoViewModel,
) {
    val context = LocalContext.current
    val parentLabels = remember(uiState.parents) { uiState.parents.map { it.name } }

    var name by remember { mutableStateOf("") }
    var studentClass by remember { mutableStateOf("") }
    var selectedParentName by remember(parentLabels) { mutableStateOf(parentLabels.firstOrNull().orEmpty()) }
    var stop by remember { mutableStateOf("") }
    var bus by remember { mutableStateOf(KIDZO_BUSES.first()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            KidzoCard(borderColor = Color(0xFFA78BFA)) {
                Text("Add Student", style = MaterialTheme.typography.titleLarge, color = KidzoInk)
                Spacer(modifier = Modifier.height(10.dp))
                AdminTextField(name, { name = it; validationError = null }, "Name", testTag = "student_name_input")
                Spacer(modifier = Modifier.height(8.dp))
                AdminTextField(studentClass, { studentClass = it; validationError = null }, "Class", testTag = "student_class_input")
                Spacer(modifier = Modifier.height(8.dp))
                if (parentLabels.isNotEmpty()) {
                    KidzoDropdownField("Parent", selectedParentName, parentLabels, { selectedParentName = it; validationError = null }, testTag = "student_parent_dropdown")
                } else {
                    AdminTextField(selectedParentName, { selectedParentName = it; validationError = null }, "Parent name", testTag = "student_parent_input")
                }
                Spacer(modifier = Modifier.height(8.dp))
                AdminTextField(stop, { stop = it; validationError = null }, "Stop", testTag = "student_stop_input")
                Spacer(modifier = Modifier.height(8.dp))
                KidzoDropdownField("Bus", bus, KIDZO_BUSES, { bus = it }, testTag = "student_bus_dropdown")
                if (validationError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(validationError!!, color = KidzoSosRed, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (name.isBlank() || studentClass.isBlank() || selectedParentName.isBlank() || stop.isBlank()) {
                            validationError = "Please fill in all fields."
                        } else {
                            val matchedParent = uiState.parents.find { it.name == selectedParentName }
                            viewModel.addStudent(name, studentClass, matchedParent, selectedParentName, stop, bus)
                            name = ""; studentClass = ""; stop = ""; validationError = null
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KidzoCobalt),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("add_student_button"),
                ) {
                    Icon(Icons.Filled.School, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Student")
                }
            }
        }

        items(uiState.students, key = { it.studentId }) { student ->
            KidzoCard(borderColor = Color(0xFFA78BFA).copy(alpha = 0.7f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        KidzoDetailRow("Name", student.name, KidzoInk)
                        KidzoDetailRow("Class", student.studentClass, KidzoInk)
                        KidzoDetailRow("Parent", student.parentName, KidzoInk)
                        KidzoDetailRow("Stop", student.stopName, KidzoInk)
                        KidzoDetailRow("Bus", student.busName, KidzoInk)
                        KidzoDetailRow(
                            "Photo consent",
                            if (student.photoConsent) "Granted by parent" else "Not granted (photo storage blocked)",
                            if (student.photoConsent) KidzoParentAccent else KidzoSosRed,
                        )
                    }
                    IconButton(onClick = { viewModel.deleteStudent(student.studentId) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_item_cd), tint = KidzoSosRed.copy(alpha = 0.8f))
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("QR ID: ${student.qrId}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF5B21B6))
                Spacer(modifier = Modifier.height(6.dp))
                QrCodeDisplay(
                    qrId = student.qrId,
                    studentName = student.name,
                    sizeDp = 148.dp,
                    onSaveToGallery = { viewModel.saveStudentQr(context, student) },
                )
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun AdminScanContent(
    uiState: KidzoUiState,
    viewModel: KidzoViewModel,
) {
    val context = LocalContext.current
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            QrPhotoScannerCard(
                prompt = "Choose a photo or screenshot of a student QR code.",
                accentColor = KidzoCobalt,
                inkColor = KidzoInk,
                cardBg = KidzoWarmCard,
                borderColor = KidzoAdminLine,
                isScanning = uiState.adminScanState is ScanResultState.Scanning,
                onImageSelected = { uri -> viewModel.scanAdminQr(context, uri) },
            ) {
                when (val result = uiState.adminScanState) {
                    is ScanResultState.AdminMatch -> StudentMatchResultBox(result.student)
                    is ScanResultState.NoMatch -> ScanFeedbackBox(result.message, isError = true)
                    is ScanResultState.Error -> ScanFeedbackBox(result.message, isError = true)
                    else -> Unit
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun AdminMapContent(
    uiState: KidzoUiState,
    viewModel: KidzoViewModel,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(KIDZO_BUSES.indices.toList()) { idx ->
            SimulatedRouteMapCard(
                busName = KIDZO_BUSES[idx],
                routeVariant = idx,
                subtitle = "School route: start to school",
                routeColor = KidzoCobalt,
                isPlaying = uiState.mapPlaying,
                onTogglePlay = viewModel::toggleMapPlaying,
            )
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun InviteBannerCard(
    banner: InviteBanner,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val copyText = buildString {
        append("Kidzo ${banner.roleLabel} access for ${banner.personName}\n")
        append("Google email: ${banner.email}\n")
        append("Login ID: ${banner.loginId}")
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFFEF3C7),
        border = BorderStroke(1.5.dp, Color(0xFFF59E0B)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Access ready for ${banner.personName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = KidzoInk,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Role: ${banner.roleLabel}\nGoogle email: ${banner.email}\nLogin ID: ${banner.loginId}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KidzoInk,
                )
                if (!banner.statusNote.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = banner.statusNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF92400E),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Kidzo login", copyText))
                    },
                    modifier = Modifier.testTag("copy_credentials_button"),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.copy_credentials_cd), tint = Color(0xFF92400E))
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dismiss_credentials_button"),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = Color(0xFF92400E))
                }
            }
        }
    }
}

@Composable
private fun StudentMatchResultBox(student: StudentDoc) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFDCFCE7),
        border = BorderStroke(1.dp, KidzoParentAccent.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = KidzoParentAccent)
                Text("Student Found", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF14321F))
            }
            Spacer(modifier = Modifier.height(6.dp))
            KidzoDetailRow("Name", student.name, Color(0xFF14321F))
            KidzoDetailRow("Class", student.studentClass, Color(0xFF14321F))
            KidzoDetailRow("Parent", student.parentName, Color(0xFF14321F))
            KidzoDetailRow("Stop", student.stopName, Color(0xFF14321F))
            KidzoDetailRow("Bus", student.busName, Color(0xFF14321F))
        }
    }
}

@Composable
fun ScanFeedbackBox(message: String, isError: Boolean) {
    val bg = if (isError) Color(0xFFFEE2E2) else Color(0xFFDCFCE7)
    val fg = if (isError) KidzoSosRed else Color(0xFF14321F)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (isError) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = fg,
            )
            Text(message, style = MaterialTheme.typography.bodyLarge, color = fg, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun AdminTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    testTag: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedBorderColor = KidzoCobalt,
            unfocusedBorderColor = KidzoAdminLine,
            focusedTextColor = KidzoInk,
            unfocusedTextColor = KidzoInk,
        ),
        modifier = Modifier.fillMaxWidth().testTag(testTag),
    )
}
