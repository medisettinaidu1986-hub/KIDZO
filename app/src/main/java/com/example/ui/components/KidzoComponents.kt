package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.KidzoBusAmber
import com.example.ui.theme.KidzoCobalt
import com.example.ui.theme.KidzoCobaltLight
import com.example.ui.theme.KidzoDriverInk
import com.example.ui.theme.KidzoInk
import com.example.ui.theme.KidzoWarmCard
import com.example.util.QrUtils

@Composable
fun KidzoCard(
    modifier: Modifier = Modifier,
    containerColor: Color = KidzoWarmCard,
    borderColor: Color = Color(0xFFBFDBFE),
    borderWidth: Dp = 1.5.dp,
    cornerRadius: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(borderWidth, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content,
        )
    }
}

@Composable
fun KidzoPortalHeader(
    title: String,
    subtitle: String,
    headerBg: Color,
    contentColor: Color,
    onSwitchRole: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
    onReplayIntro: (() -> Unit)? = null,
    backLabel: String = "Apps",
    useBackArrow: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = headerBg,
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor.copy(alpha = 0.82f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onReplayIntro != null) {
                    IconButton(
                        onClick = onReplayIntro,
                        modifier = Modifier.testTag("replay_intro_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = stringResource(R.string.replay_intro_cd),
                            tint = contentColor,
                        )
                    }
                }
                if (onSwitchRole != null) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .testTag("switch_role_button")
                            .clickable(onClick = onSwitchRole),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (useBackArrow) Icons.AutoMirrored.Filled.ArrowBack else Icons.Filled.SwapHoriz,
                                contentDescription = if (useBackArrow) "Back to $backLabel" else stringResource(R.string.switch_app_cd),
                                tint = contentColor,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = backLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = contentColor,
                            )
                        }
                    }
                }
                if (onSignOut != null) {
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("portal_sign_out_button"),
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sign out",
                            tint = contentColor,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KidzoDropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
    onValueSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "dropdown_field",
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = selectedValue,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text("Choose $label") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = KidzoCobalt,
                unfocusedBorderColor = Color(0xFFBFDBFE),
                focusedTextColor = KidzoInk,
                unfocusedTextColor = KidzoInk,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .testTag(testTag),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            if (options.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("Add a $label first") },
                    onClick = { expanded = false },
                    enabled = false,
                )
            } else {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onValueSelected(option)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun SimulatedRouteMapCard(
    busName: String,
    routeVariant: Int, // 0 = Bus 1 curve, 1 = Bus 2 curve (matching HTML SVGs)
    subtitle: String = "School route: start to school",
    routeColor: Color = KidzoCobaltLight,
    cardBg: Color = KidzoWarmCard,
    borderColor: Color = Color(0xFFBFDBFE),
    inkColor: Color = KidzoInk,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "bus_route_$busName")
    val animatedProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "progress_$busName",
    )
    val progress = if (isPlaying) animatedProgress else 0.38f

    KidzoCard(
        modifier = modifier,
        containerColor = cardBg,
        borderColor = borderColor,
        cornerRadius = 24.dp,
        borderWidth = 2.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = busName,
                    style = MaterialTheme.typography.titleLarge,
                    color = inkColor,
                )
                Text(
                    text = "Simulated location",
                    style = MaterialTheme.typography.labelMedium,
                    color = routeColor,
                )
            }
            Surface(
                shape = CircleShape,
                color = routeColor.copy(alpha = 0.14f),
            ) {
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("toggle_map_${busName.lowercase().replace(" ", "_")}"),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause route simulation" else "Play route simulation",
                        tint = routeColor,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFFF0F9FF)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 12.dp)) {
                val sx = size.width / 300f
                val sy = size.height / 90f

                // Subtle map grid lines for spatial depth
                for (i in 1..3) {
                    val y = size.height * (i / 4f)
                    drawLine(
                        color = Color(0xFFDBEAFE),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.5f,
                    )
                }
                for (i in 1..4) {
                    val x = size.width * (i / 5f)
                    drawLine(
                        color = Color(0xFFDBEAFE),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1.5f,
                    )
                }

                // Exact cubic bezier curves from Kidzo HTML SVGs
                val path = Path().apply {
                    if (routeVariant == 0) {
                        moveTo(15f * sx, 70f * sy)
                        cubicTo(90f * sx, 0f * sy, 190f * sx, 100f * sy, 285f * sx, 25f * sy)
                    } else {
                        moveTo(15f * sx, 20f * sy)
                        cubicTo(90f * sx, 90f * sy, 190f * sx, 0f * sy, 285f * sx, 65f * sy)
                    }
                }

                // Road shadow under curve
                drawPath(
                    path = path,
                    color = routeColor.copy(alpha = 0.22f),
                    style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round),
                )
                drawPath(
                    path = path,
                    color = routeColor,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
                )

                val pm = PathMeasure()
                pm.setPath(path, false)
                val length = pm.length

                // Intermediate stop pins
                listOf(0f, 0.35f, 0.7f, 1f).forEachIndexed { idx, frac ->
                    val pos = pm.getPosition(length * frac)
                    drawCircle(
                        color = if (idx == 3) Color(0xFF15803D) else Color.White,
                        radius = if (idx == 0 || idx == 3) 8.dp.toPx() else 5.dp.toPx(),
                        center = pos,
                    )
                    drawCircle(
                        color = if (idx == 3) Color(0xFF15803D) else routeColor,
                        radius = if (idx == 0 || idx == 3) 8.dp.toPx() else 5.dp.toPx(),
                        center = pos,
                        style = Stroke(width = 2.5.dp.toPx()),
                    )
                }

                // Animated amber bus marker
                val busPos = pm.getPosition(length * progress)
                drawCircle(
                    color = KidzoBusAmber.copy(alpha = 0.28f),
                    radius = 18.dp.toPx(),
                    center = busPos,
                )
                drawCircle(
                    color = KidzoBusAmber,
                    radius = 10.dp.toPx(),
                    center = busPos,
                )
                drawCircle(
                    color = Color.White,
                    radius = 10.dp.toPx(),
                    center = busPos,
                    style = Stroke(width = 2.5.dp.toPx()),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = Icons.Filled.DirectionsBus,
                    contentDescription = null,
                    tint = KidzoBusAmber,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = inkColor.copy(alpha = 0.85f),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    imageVector = Icons.Filled.School,
                    contentDescription = null,
                    tint = Color(0xFF15803D),
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = inkColor,
                )
            }
        }
    }
}

@Composable
fun QrCodeDisplay(
    qrId: String,
    studentName: String,
    sizeDp: Dp = 150.dp,
    onSaveToGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bitmap: Bitmap? = remember(qrId) { QrUtils.generateQrBitmap(qrId, sizePx = 512) }
    var enlarged by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start,
    ) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
            modifier = Modifier
                .testTag("qr_code_${qrId}")
                .clickable { enlarged = true },
        ) {
            Box(
                modifier = Modifier.padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "QR code for $studentName",
                        modifier = Modifier.size(sizeDp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.QrCode2,
                        contentDescription = "QR unavailable",
                        modifier = Modifier.size(sizeDp),
                        tint = KidzoInk,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onSaveToGallery,
                shape = CircleShape,
                modifier = Modifier.testTag("save_qr_${qrId}"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = stringResource(R.string.save_qr_cd),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save QR")
            }
        }
    }

    if (enlarged && bitmap != null) {
        Dialog(onDismissRequest = { enlarged = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = studentName,
                            style = MaterialTheme.typography.titleLarge,
                            color = KidzoInk,
                        )
                        IconButton(onClick = { enlarged = false }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close QR preview")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Enlarged QR code for $studentName",
                        modifier = Modifier.size(240.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = qrId,
                        style = MaterialTheme.typography.labelMedium,
                        color = KidzoInk.copy(alpha = 0.68f),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onSaveToGallery()
                            enlarged = false
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = KidzoCobalt),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save QR to Gallery")
                    }
                }
            }
        }
    }
}

@Composable
fun QrPhotoScannerCard(
    prompt: String,
    accentColor: Color,
    inkColor: Color,
    cardBg: Color,
    borderColor: Color,
    isScanning: Boolean,
    onImageSelected: (android.net.Uri) -> Unit,
    modifier: Modifier = Modifier,
    resultContent: @Composable ColumnScope.() -> Unit,
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onImageSelected(uri)
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_qr_badge)
    } else {
        null
    }

    KidzoCard(
        modifier = modifier,
        containerColor = cardBg,
        borderColor = borderColor,
        cornerRadius = 24.dp,
        borderWidth = 2.dp,
    ) {
        AsyncImage(
            model = R.drawable.img_qr_badge,
            contentDescription = "Student QR badge illustration",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(16.dp)),
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = prompt,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = inkColor,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            enabled = !isScanning,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("pick_qr_photo_button"),
        ) {
            if (isScanning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Scanning QR…")
            } else {
                Icon(
                    imageVector = Icons.Filled.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Choose QR Photo", style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        resultContent()
    }
}

@Composable
fun KidzoDetailRow(
    label: String,
    value: String,
    inkColor: Color = KidzoDriverInk,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = inkColor,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = inkColor.copy(alpha = 0.9f),
        )
    }
}
