package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.data.KIDZO_BUSES
import com.example.ui.KidzoUiState
import com.example.ui.theme.KidzoAdminBg
import com.example.ui.theme.KidzoBusYellow
import com.example.ui.theme.KidzoBusYellowAccent
import com.example.ui.theme.KidzoBusYellowInk
import com.example.ui.theme.KidzoCobalt
import com.example.ui.theme.KidzoDriverAccent
import com.example.ui.theme.KidzoDriverInk
import com.example.ui.theme.KidzoDriverOrange
import com.example.ui.theme.KidzoInk
import com.example.ui.theme.KidzoParentAccent
import com.example.ui.theme.KidzoParentGreen
import com.example.ui.theme.KidzoParentInk
import com.example.ui.theme.KidzoSkyTint

@Composable
fun RoleHubScreen(
    uiState: KidzoUiState,
    onOpenBuses: () -> Unit,
    onOpenDrivers: () -> Unit,
    onOpenParents: () -> Unit,
    onReplayIntro: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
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
                Brush.verticalGradient(
                    colors = listOf(KidzoSkyTint.copy(alpha = 0.55f), KidzoAdminBg),
                ),
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kidzo",
                        style = MaterialTheme.typography.displaySmall,
                        color = KidzoCobalt,
                    )
                    Text(
                        text = uiState.access?.schoolDisplayName.orEmpty().ifBlank { "Admin console" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = KidzoInk.copy(alpha = 0.7f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                    ) {
                        IconButton(
                            onClick = onReplayIntro,
                            modifier = Modifier.testTag("hub_replay_intro_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = stringResource(R.string.replay_intro_cd),
                                tint = KidzoCobalt,
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                    ) {
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("hub_sign_out_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sign out",
                                tint = KidzoCobalt,
                            )
                        }
                    }
                }
            }

            // Hero illustration banner
            Surface(
                shape = RoundedCornerShape(26.dp),
                shadowElevation = 1.dp,
                border = BorderStroke(2.dp, Color.White),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val bannerModifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                when {
                    heroBitmap != null -> Image(
                        bitmap = heroBitmap!!,
                        contentDescription = "Friendly Kidzo school bus driving on a sunny route",
                        contentScale = ContentScale.Crop,
                        modifier = bannerModifier,
                    )
                    isPreview -> Image(
                        painter = painterResource(R.drawable.img_kidzo_hero),
                        contentDescription = "Friendly Kidzo school bus driving on a sunny route",
                        contentScale = ContentScale.Crop,
                        modifier = bannerModifier,
                    )
                    else -> Box(
                        modifier = bannerModifier.background(KidzoSkyTint.copy(alpha = 0.55f)),
                    )
                }
            }

            val busCount = if (uiState.buses.isNotEmpty()) uiState.buses.size else KIDZO_BUSES.size
            val activeDriversCount = uiState.drivers.size
            val pendingDriversCount = uiState.invites.count {
                it.role.equals("driver", ignoreCase = true) && it.status.equals("pending", ignoreCase = true)
            }
            val totalDriversCount = activeDriversCount + pendingDriversCount
            val activeParentsCount = uiState.parents.size
            val pendingParentsCount = uiState.invites.count {
                it.role.equals("parent", ignoreCase = true) && it.status.equals("pending", ignoreCase = true)
            }
            val driversBadgeText = when {
                pendingDriversCount > 0 && activeDriversCount > 0 -> "$activeDriversCount active · $pendingDriversCount pending"
                pendingDriversCount > 0 -> "$pendingDriversCount pending"
                else -> "$activeDriversCount drivers"
            }
            val parentsBadgeText = when {
                pendingParentsCount > 0 && activeParentsCount > 0 -> "$activeParentsCount active · $pendingParentsCount pending"
                pendingParentsCount > 0 -> "$pendingParentsCount pending"
                else -> "$activeParentsCount parents"
            }

            // Live overview strip
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    HubStat("$busCount", "Buses", KidzoCobalt)
                    HubStat(
                        value = "$totalDriversCount",
                        label = "Drivers",
                        color = KidzoDriverAccent,
                        subLabel = if (pendingDriversCount > 0) "$pendingDriversCount pending" else null,
                    )
                    HubStat("${uiState.students.size}", "Students", Color(0xFF6D28D9))
                    HubStat("${uiState.notifications.size}", "Alerts", KidzoParentAccent)
                }
            }

            // Card 1: Buses (yellow)
            PortalRoleCard(
                title = "Buses",
                subtitle = "List of buses, with driver and students for each bus",
                badgeText = "$busCount buses",
                bgColor = KidzoBusYellow,
                accentColor = KidzoBusYellowAccent,
                inkColor = KidzoBusYellowInk,
                icon = Icons.Filled.DirectionsBus,
                testTag = "open_buses_card",
                onClick = onOpenBuses,
            )

            // Card 2: Drivers (orange)
            PortalRoleCard(
                title = "Drivers",
                subtitle = "Add and manage drivers",
                badgeText = driversBadgeText,
                bgColor = KidzoDriverOrange,
                accentColor = KidzoDriverAccent,
                inkColor = KidzoDriverInk,
                icon = Icons.Filled.AdminPanelSettings,
                testTag = "open_drivers_card",
                onClick = onOpenDrivers,
            )

            // Card 3: Parents (green)
            PortalRoleCard(
                title = "Parents",
                subtitle = "Add and manage parents",
                badgeText = parentsBadgeText,
                bgColor = KidzoParentGreen,
                accentColor = KidzoParentAccent,
                inkColor = KidzoParentInk,
                icon = Icons.Filled.FamilyRestroom,
                testTag = "open_parents_card",
                onClick = onOpenParents,
            )

            Text(
                text = "Role-scoped Firebase access enabled. Route map GPS uses simulated movement.",
                style = MaterialTheme.typography.labelMedium,
                color = KidzoInk.copy(alpha = 0.62f),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun HubStat(
    value: String,
    label: String,
    color: Color,
    subLabel: String? = null,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = color,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = KidzoInk.copy(alpha = 0.7f),
        )
        if (!subLabel.isNullOrBlank()) {
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = color,
            )
        }
    }
}

@Composable
private fun PortalRoleCard(
    title: String,
    subtitle: String,
    badgeText: String,
    bgColor: Color,
    accentColor: Color,
    inkColor: Color,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(30.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = inkColor,
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.65f),
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = inkColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = inkColor.copy(alpha = 0.84f),
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open $title",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
