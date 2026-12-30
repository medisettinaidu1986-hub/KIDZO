package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.KidzoCobalt
import com.example.ui.theme.KidzoDashboardBlue
import com.example.ui.theme.KidzoDriverOrange
import com.example.ui.theme.KidzoInk
import com.example.ui.theme.KidzoParentGreen
import com.example.ui.theme.KidzoSkyTint
import com.example.ui.theme.KidzoStudentViolet
import com.example.ui.theme.KidzoWarmCard

private data class OnboardingSlide(
    val title: String,
    val description: String,
    val bgTint: Color,
    val accent: Color,
    val icon: ImageVector,
)

private val onboardingSlides = listOf(
    OnboardingSlide(
        title = "Driver management",
        description = "Admin registers each driver and gives the login. Drivers cannot sign up.",
        bgTint = KidzoDriverOrange,
        accent = Color(0xFF9A3412),
        icon = Icons.Filled.Badge,
    ),
    OnboardingSlide(
        title = "Parent management",
        description = "Admin creates each parent account and hands over the login. Parents cannot sign up.",
        bgTint = KidzoParentGreen,
        accent = Color(0xFF166534),
        icon = Icons.Filled.FamilyRestroom,
    ),
    OnboardingSlide(
        title = "Students and QR codes",
        description = "Admin adds students. Each QR code holds only a secure ID. Scanning it shows the details.",
        bgTint = KidzoStudentViolet,
        accent = Color(0xFF5B21B6),
        icon = Icons.Filled.QrCode2,
    ),
    OnboardingSlide(
        title = "Dashboard",
        description = "See total buses, total drivers and the students on each bus.",
        bgTint = KidzoDashboardBlue,
        accent = KidzoCobalt,
        icon = Icons.Filled.Dashboard,
    ),
    OnboardingSlide(
        title = "Route maps and GPS",
        description = "See each bus route and its location (simulated in this demo).",
        bgTint = KidzoSkyTint,
        accent = Color(0xFF0369A1),
        icon = Icons.Filled.Map,
    ),
)

@Composable
fun OnboardingScreen(
    currentIndex: Int,
    onIndexChanged: (Int) -> Unit,
    onFinish: () -> Unit,
) {
    val safeIndex = currentIndex.coerceIn(0, onboardingSlides.lastIndex)
    val slide = onboardingSlides[safeIndex]
    val animatedBg by animateColorAsState(
        targetValue = slide.bgTint,
        animationSpec = tween(durationMillis = 280),
        label = "onboarding_bg",
    )
    val isLast = safeIndex == onboardingSlides.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(animatedBg)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = KidzoWarmCard,
                border = BorderStroke(2.dp, Color.White.copy(alpha = 0.85f)),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "${safeIndex + 1} of ${onboardingSlides.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = slide.accent,
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(slide.bgTint.copy(alpha = 0.4f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = slide.icon,
                            contentDescription = slide.title,
                            tint = slide.accent,
                            modifier = Modifier.size(48.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = KidzoInk,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = slide.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = KidzoInk.copy(alpha = 0.82f),
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Slide indicator dots
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        onboardingSlides.indices.forEach { idx ->
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .size(width = if (idx == safeIndex) 24.dp else 8.dp, height = 8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (idx == safeIndex) slide.accent else KidzoInk.copy(alpha = 0.18f),
                                    ),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = { if (safeIndex > 0) onIndexChanged(safeIndex - 1) },
                            enabled = safeIndex > 0,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("onboarding_back_button"),
                        ) {
                            Text("Back")
                        }
                        Button(
                            onClick = {
                                if (isLast) onFinish() else onIndexChanged(safeIndex + 1)
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = KidzoCobalt),
                            modifier = Modifier
                                .weight(1.35f)
                                .height(48.dp)
                                .testTag("onboarding_next_button"),
                        ) {
                            Text(if (isLast) "Get started" else "Next")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("onboarding_skip_button"),
                    ) {
                        Text(
                            text = "Skip",
                            color = KidzoInk.copy(alpha = 0.72f),
                        )
                    }
                }
            }
        }
    }
}
