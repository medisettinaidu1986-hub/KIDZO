package com.example.ui.screens.opening

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.abs
import kotlin.math.sin

/**
 * Draws the signature friendly yellow Kidzo school bus facing down-left (matching img_kidzo_hero.jpg),
 * with a smiling front face, bi-fold animated door, spinning tires, waving passengers, and headlight glow.
 * Coordinate origin inside the bus is centered horizontally and bottom-aligned to wheel contact.
 */
internal fun DrawScope.drawHeroSchoolBus(
    centerX: Float,
    groundY: Float,
    u: Float,
    busScale: Float,
    tiltDeg: Float,
    squashX: Float,
    squashY: Float,
    wheelAngleDeg: Float,
    doorOpen: Float,
    driverWavePhase: Float,
    child1Pop: Float,
    child2Pop: Float,
    child3Pop: Float,
    wavePhase: Float,
    headlightAlpha: Float,
    busPath: Path,
    tempPath: Path,
) {
    if (busScale <= 0.02f) return
    val bw = 248f * u
    val bh = 114f * u
    val wheelR = 22f * u

    val bodyBottomLocal = -wheelR * 0.46f
    val tireBottomLocalY = bodyBottomLocal + 1f * u + wheelR

    // Rotate and scale around exact wheel-to-road contact point (centerX, groundY)
    translate(left = centerX, top = groundY) {
        rotate(degrees = tiltDeg, pivot = Offset.Zero) {
            // Ground contact shadow hugging the bottom of both tires on the road surface
            drawOval(
                color = Color(0xFF1E4968).copy(alpha = (0.20f * busScale.coerceAtMost(1.2f)).coerceAtMost(0.28f)),
                topLeft = Offset(-bw * 0.42f * busScale, -5f * u * busScale),
                size = Size(bw * 0.84f * busScale, 11f * u * busScale),
            )
            scale(scaleX = busScale * squashX, scaleY = busScale * squashY, pivot = Offset.Zero) {
                translate(left = 0f, top = -tireBottomLocalY) {
                val left = -bw * 0.5f
                val bodyBottom = bodyBottomLocal
                val top = bodyBottom - bh * 0.88f

                // Front hood slopes toward the LEFT (matching img_kidzo_hero.jpg)
                val hoodRight = left + bw * 0.28f
                val hoodTop = top + bh * 0.36f

                // Soft headlight beams streaming ahead to the left
                if (headlightAlpha > 0.02f) {
                    tempPath.reset()
                    tempPath.moveTo(left + 4f * u, hoodTop + 28f * u)
                    tempPath.lineTo(left - 90f * u, hoodTop + 10f * u)
                    tempPath.lineTo(left - 90f * u, bodyBottom + 10f * u)
                    tempPath.lineTo(left + 4f * u, bodyBottom - 6f * u)
                    tempPath.close()
                    drawPath(
                        path = tempPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, OpeningPalette.HeadlightGlow.copy(alpha = 0.55f * headlightAlpha)),
                            startX = left - 90f * u,
                            endX = left + 4f * u,
                        ),
                    )
                }

                // Side mirror on front hood corner
                drawLine(
                    color = OpeningPalette.BusNavy,
                    start = Offset(hoodRight - 14f * u, top + 20f * u),
                    end = Offset(hoodRight - 28f * u, top + 16f * u),
                    strokeWidth = 2.8f * u,
                    cap = StrokeCap.Round,
                )
                drawRoundRect(
                    color = OpeningPalette.BusNavy,
                    topLeft = Offset(hoodRight - 34f * u, top + 10f * u),
                    size = Size(8f * u, 20f * u),
                    cornerRadius = CornerRadius(4f * u, 4f * u),
                )

                // Main golden bus body silhouette (cabin + front hood on left)
                busPath.reset()
                busPath.moveTo(left + bw - 14f * u, top)
                busPath.lineTo(hoodRight + 10f * u, top)
                busPath.quadraticTo(hoodRight - 6f * u, top, hoodRight - 8f * u, top + 16f * u)
                busPath.lineTo(hoodRight - 12f * u, hoodTop)
                busPath.lineTo(left + 16f * u, hoodTop + 4f * u)
                busPath.quadraticTo(left, hoodTop + 10f * u, left, hoodTop + 26f * u)
                busPath.lineTo(left, bodyBottom - 8f * u)
                busPath.quadraticTo(left, bodyBottom, left + 10f * u, bodyBottom)
                busPath.lineTo(left + bw - 10f * u, bodyBottom)
                busPath.quadraticTo(left + bw, bodyBottom, left + bw, bodyBottom - 10f * u)
                busPath.lineTo(left + bw, top + 16f * u)
                busPath.quadraticTo(left + bw, top, left + bw - 14f * u, top)
                busPath.close()

                drawPath(
                    path = busPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(OpeningPalette.BusYellowLight, OpeningPalette.BusYellow, OpeningPalette.BusYellowDark),
                        startY = top,
                        endY = bodyBottom,
                    ),
                )

                // Soft sunlit roof bevel highlight
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.28f),
                    topLeft = Offset(hoodRight + 8f * u, top + 2.5f * u),
                    size = Size(bw - (hoodRight - left) - 24f * u, 6.5f * u),
                    cornerRadius = CornerRadius(3.5f * u, 3.5f * u),
                )

                // Classic amber warning lights & destination board on roof brow
                drawRoundRect(
                    color = OpeningPalette.BusYellowDeep,
                    topLeft = Offset(hoodRight - 12f * u, top + 3f * u),
                    size = Size(34f * u, 11f * u),
                    cornerRadius = CornerRadius(4f * u, 4f * u),
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.92f),
                    topLeft = Offset(hoodRight - 2f * u, top + 5.5f * u),
                    size = Size(14f * u, 6f * u),
                    cornerRadius = CornerRadius(2f * u, 2f * u),
                )
                drawCircle(OpeningPalette.BusTailRed, radius = 3.2f * u, center = Offset(hoodRight - 7f * u, top + 8.5f * u))
                drawCircle(OpeningPalette.BusAmberLight, radius = 3.2f * u, center = Offset(hoodRight + 17f * u, top + 8.5f * u))

                // Friendly cartoon hood face (happy eyes, rosy cheeks, cheerful smile like img_kidzo_hero.jpg!)
                val faceX = left + 26f * u
                val faceY = hoodTop + 26f * u
                // Left & right cute headlights (expressive smiling eyes)
                drawCircle(Color.White, radius = 6.2f * u, center = Offset(faceX - 10f * u, faceY - 2f * u))
                drawCircle(OpeningPalette.BusNavy, radius = 2.6f * u, center = Offset(faceX - 11f * u, faceY - 2f * u))
                drawCircle(Color.White, radius = 1.0f * u, center = Offset(faceX - 12f * u, faceY - 3.2f * u))

                drawCircle(Color.White, radius = 6.2f * u, center = Offset(faceX + 10f * u, faceY - 2f * u))
                drawCircle(OpeningPalette.BusNavy, radius = 2.6f * u, center = Offset(faceX + 9f * u, faceY - 2f * u))
                drawCircle(Color.White, radius = 1.0f * u, center = Offset(faceX + 8f * u, faceY - 3.2f * u))

                // Rosy cheeks
                drawCircle(OpeningPalette.BusCheek.copy(alpha = 0.55f), radius = 3.4f * u, center = Offset(faceX - 14f * u, faceY + 5f * u))
                drawCircle(OpeningPalette.BusCheek.copy(alpha = 0.55f), radius = 3.4f * u, center = Offset(faceX + 14f * u, faceY + 5f * u))
                // Big joyful open mouth smile
                drawArc(
                    color = OpeningPalette.BusMouthDark,
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(faceX - 9f * u, faceY + 2f * u),
                    size = Size(18f * u, 11f * u),
                )
                drawArc(
                    color = OpeningPalette.BusTongue,
                    startAngle = 10f,
                    sweepAngle = 160f,
                    useCenter = true,
                    topLeft = Offset(faceX - 5.5f * u, faceY + 6.5f * u),
                    size = Size(11f * u, 6.2f * u),
                )

                // Hood crease lines
                drawLine(
                    color = OpeningPalette.BusYellowDeep.copy(alpha = 0.5f),
                    start = Offset(hoodRight - 10f * u, hoodTop + 4f * u),
                    end = Offset(left + 14f * u, hoodTop + 8f * u),
                    strokeWidth = 2.2f * u,
                    cap = StrokeCap.Round,
                )

                // Side decorative stripes (yellow-gold + classic navy stripe)
                val stripeLeft = left + bw * 0.42f
                val stripeW = bw * 0.56f
                drawRoundRect(
                    color = OpeningPalette.BusYellowDark.copy(alpha = 0.78f),
                    topLeft = Offset(stripeLeft, top + bh * 0.53f),
                    size = Size(stripeW, 5f * u),
                    cornerRadius = CornerRadius(2.5f * u, 2.5f * u),
                )
                drawRoundRect(
                    color = OpeningPalette.BusNavy,
                    topLeft = Offset(stripeLeft, top + bh * 0.61f),
                    size = Size(stripeW, 3.2f * u),
                    cornerRadius = CornerRadius(1.5f * u, 1.5f * u),
                )

                // Bumpers (front left & rear right)
                drawRoundRect(
                    color = OpeningPalette.BusNavy,
                    topLeft = Offset(left - 5f * u, bodyBottom - 10f * u),
                    size = Size(34f * u, 9.5f * u),
                    cornerRadius = CornerRadius(4.5f * u, 4.5f * u),
                )
                drawRoundRect(
                    color = OpeningPalette.BusNavy,
                    topLeft = Offset(left + bw - 10f * u, bodyBottom - 10f * u),
                    size = Size(15f * u, 9.5f * u),
                    cornerRadius = CornerRadius(4.5f * u, 4.5f * u),
                )
                // Taillight
                drawCircle(OpeningPalette.BusTailRed, radius = 4.2f * u, center = Offset(left + bw - 4f * u, top + bh * 0.68f))

                // Driver windshield (left front)
                val winY = top + 16f * u
                val winH = 31f * u
                val drvWinLeft = hoodRight - 6f * u
                val drvWinW = 34f * u
                drawBusGlassWindow(drvWinLeft, winY, drvWinW, winH, u, tempPath)
                clipRect(drvWinLeft + 2f * u, winY + 2f * u, drvWinLeft + drvWinW - 2f * u, winY + winH - 2f * u) {
                    val dx = drvWinLeft + drvWinW * 0.48f
                    val dy = winY + winH * 0.66f
                    drawCircle(OpeningPalette.DriverShirt, radius = 10f * u, center = Offset(dx, dy + 11f * u))
                    // Cheerful waving hand by driver when children board
                    if (abs(driverWavePhase) > 0.05f) {
                        val hx = dx - 10f * u + driverWavePhase * 2.5f * u
                        val hy = dy + 2f * u - abs(driverWavePhase) * 2.5f * u
                        drawLine(OpeningPalette.DriverShirt, Offset(dx - 5f * u, dy + 8f * u), Offset(hx, hy), 3.2f * u, StrokeCap.Round)
                        drawCircle(OpeningPalette.SkinLight, radius = 2.8f * u, center = Offset(hx, hy))
                    }
                    drawCircle(OpeningPalette.SkinLight, radius = 7.8f * u, center = Offset(dx, dy))
                    drawArc(
                        color = OpeningPalette.DriverCap,
                        startAngle = 180f, sweepAngle = 180f, useCenter = true,
                        topLeft = Offset(dx - 8.2f * u, dy - 8.8f * u),
                        size = Size(16.4f * u, 11.4f * u),
                    )
                    drawRoundRect(
                        color = OpeningPalette.DriverCap,
                        topLeft = Offset(dx - 10.5f * u, dy - 4.8f * u),
                        size = Size(11f * u, 3.2f * u),
                        cornerRadius = CornerRadius(1.6f * u, 1.6f * u),
                    )
                    drawCircle(OpeningPalette.BusNavy, radius = 1.3f * u, center = Offset(dx - 2.6f * u, dy - 0.5f * u))
                    drawCircle(OpeningPalette.BusNavy, radius = 1.3f * u, center = Offset(dx + 2.4f * u, dy - 0.5f * u))
                    drawArc(
                        color = OpeningPalette.BusNavy,
                        startAngle = 10f, sweepAngle = 160f, useCenter = false,
                        topLeft = Offset(dx - 3.2f * u, dy + 0.8f * u),
                        size = Size(6.4f * u, 4.4f * u),
                        style = Stroke(width = 1.4f * u, cap = StrokeCap.Round),
                    )
                }

                // Folding bi-fold passenger door right behind driver cab
                val doorLeft = drvWinLeft + drvWinW + 7f * u
                val doorW = 24f * u
                val doorTop = winY + 1f * u
                val doorH = bodyBottom - doorTop - 6f * u
                drawRoundRect(
                    color = OpeningPalette.BusInterior,
                    topLeft = Offset(doorLeft, doorTop),
                    size = Size(doorW, doorH),
                    cornerRadius = CornerRadius(3f * u, 3f * u),
                )
                // Warm interior step glow visible while open
                if (doorOpen > 0.05f) {
                    drawRoundRect(
                        color = Color(0xFFFFEAB0).copy(alpha = 0.25f * doorOpen),
                        topLeft = Offset(doorLeft + 2f * u, doorTop + 4f * u),
                        size = Size(doorW - 4f * u, doorH - 6f * u),
                        cornerRadius = CornerRadius(2f * u, 2f * u),
                    )
                }
                val leafW = (doorW * 0.48f) * (1f - doorOpen * 0.78f)
                if (leafW > 2f * u) {
                    drawRoundRect(OpeningPalette.BusYellowLight, Offset(doorLeft, doorTop), Size(leafW, doorH), CornerRadius(2f * u, 2f * u))
                    drawRoundRect(OpeningPalette.BusWindowBg, Offset(doorLeft + 2f * u, doorTop + 4f * u), Size((leafW - 4f * u).coerceAtLeast(0f), doorH * 0.42f), CornerRadius(2f * u, 2f * u))
                    val rightStart = doorLeft + doorW - leafW
                    drawRoundRect(OpeningPalette.BusYellowLight, Offset(rightStart, doorTop), Size(leafW, doorH), CornerRadius(2f * u, 2f * u))
                    drawRoundRect(OpeningPalette.BusWindowBg, Offset(rightStart + 2f * u, doorTop + 4f * u), Size((leafW - 4f * u).coerceAtLeast(0f), doorH * 0.42f), CornerRadius(2f * u, 2f * u))
                }

                // 3 Passenger Windows (for the 3 boarding children!)
                val pWinW = 35f * u
                val pWinGap = 6.5f * u
                val w1Left = doorLeft + doorW + 7f * u
                val w2Left = w1Left + pWinW + pWinGap
                val w3Left = w2Left + pWinW + pWinGap

                drawBusGlassWindow(w1Left, winY, pWinW, winH, u, tempPath)
                drawBusGlassWindow(w2Left, winY, pWinW, winH, u, tempPath)
                drawBusGlassWindow(w3Left, winY, pWinW * 0.90f, winH, u, tempPath)

                if (child1Pop > 0.02f) {
                    clipRect(w1Left + 2f * u, winY + 2f * u, w1Left + pWinW - 2f * u, winY + winH - 2f * u) {
                        drawWindowPassenger(
                            w1Left + pWinW * 0.50f, winY + winH * 0.67f, u,
                            OpeningPalette.BoyShirt, OpeningPalette.HairBrown, OpeningPalette.SkinLight,
                            isGirl = false, hasPigtails = false, pop = child1Pop, wave = wavePhase,
                        )
                    }
                }
                if (child2Pop > 0.02f) {
                    clipRect(w2Left + 2f * u, winY + 2f * u, w2Left + pWinW - 2f * u, winY + winH - 2f * u) {
                        drawWindowPassenger(
                            w2Left + pWinW * 0.50f, winY + winH * 0.67f, u,
                            OpeningPalette.Girl1Shirt, OpeningPalette.HairAuburn, OpeningPalette.SkinLight,
                            isGirl = true, hasPigtails = true, pop = child2Pop, wave = -wavePhase,
                        )
                    }
                }
                if (child3Pop > 0.02f) {
                    val w3Width = pWinW * 0.90f
                    clipRect(w3Left + 2f * u, winY + 2f * u, w3Left + w3Width - 2f * u, winY + winH - 2f * u) {
                        drawWindowPassenger(
                            w3Left + w3Width * 0.50f, winY + winH * 0.67f, u,
                            OpeningPalette.Girl2Shirt, OpeningPalette.HairDark, OpeningPalette.SkinWarm,
                            isGirl = true, hasPigtails = false, pop = child3Pop, wave = wavePhase * 0.9f,
                        )
                    }
                }

                // Wheel wells & spinning wheels
                val frontWheelX = left + bw * 0.25f
                val rearWheelX = left + bw * 0.77f
                drawCircle(OpeningPalette.BusInterior, radius = 25f * u, center = Offset(frontWheelX, bodyBottom))
                drawCircle(OpeningPalette.BusInterior, radius = 25f * u, center = Offset(rearWheelX, bodyBottom))
                drawBusWheel(Offset(frontWheelX, bodyBottom + 1f * u), wheelR, wheelAngleDeg)
                drawBusWheel(Offset(rearWheelX, bodyBottom + 1f * u), wheelR, wheelAngleDeg)
                }
            }
        }
    }
}

private fun DrawScope.drawBusGlassWindow(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    u: Float,
    tempPath: Path,
) {
    drawRoundRect(
        color = OpeningPalette.BusWindowFrame,
        topLeft = Offset(left - 1.5f * u, top - 1.5f * u),
        size = Size(width + 3f * u, height + 3f * u),
        cornerRadius = CornerRadius(7f * u, 7f * u),
    )
    drawRoundRect(
        color = OpeningPalette.BusWindowBg,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(6f * u, 6f * u),
    )
    tempPath.reset()
    tempPath.moveTo(left + 5f * u, top + height)
    tempPath.lineTo(left + 13f * u, top)
    tempPath.lineTo(left + 19f * u, top)
    tempPath.lineTo(left + 11f * u, top + height)
    tempPath.close()
    drawPath(tempPath, color = Color.White.copy(alpha = 0.56f))
}

private fun DrawScope.drawWindowPassenger(
    cx: Float,
    cy: Float,
    u: Float,
    shirt: Color,
    hair: Color,
    skin: Color,
    isGirl: Boolean,
    hasPigtails: Boolean,
    pop: Float,
    wave: Float,
) {
    val rise = (1f - pop) * 22f * u
    translate(left = 0f, top = rise) {
        drawCircle(shirt, radius = 9.5f * u, center = Offset(cx, cy + 10.5f * u))
        // Waving arm + cute hand
        val handX = cx - 10.5f * u + wave * 2.8f * u
        val handY = cy + 1.5f * u - abs(wave) * 2.4f * u
        drawLine(shirt, Offset(cx - 5.5f * u, cy + 7f * u), Offset(handX, handY), 3.3f * u, StrokeCap.Round)
        drawCircle(skin, radius = 2.8f * u, center = Offset(handX, handY))

        if (hasPigtails) {
            drawCircle(hair, radius = 4.2f * u, center = Offset(cx - 8.2f * u, cy - 3.2f * u))
            drawCircle(hair, radius = 4.2f * u, center = Offset(cx + 8.2f * u, cy - 3.2f * u))
        } else if (isGirl) {
            drawRoundRect(
                color = hair,
                topLeft = Offset(cx - 8.6f * u, cy - 4f * u),
                size = Size(17.2f * u, 11f * u),
                cornerRadius = CornerRadius(6f * u, 6f * u),
            )
        }
        drawCircle(skin, radius = 7.6f * u, center = Offset(cx, cy))
        drawArc(
            color = hair,
            startAngle = 180f, sweepAngle = 180f, useCenter = true,
            topLeft = Offset(cx - 8.1f * u, cy - 8.2f * u),
            size = Size(16.2f * u, 11.2f * u),
        )
        drawCircle(OpeningPalette.BusCheek.copy(alpha = 0.65f), radius = 1.7f * u, center = Offset(cx - 4.2f * u, cy + 2f * u))
        drawCircle(OpeningPalette.BusCheek.copy(alpha = 0.65f), radius = 1.7f * u, center = Offset(cx + 4.2f * u, cy + 2f * u))
        drawCircle(OpeningPalette.BusNavy, radius = 1.25f * u, center = Offset(cx - 2.6f * u, cy))
        drawCircle(OpeningPalette.BusNavy, radius = 1.25f * u, center = Offset(cx + 2.6f * u, cy))
        drawArc(
            color = OpeningPalette.BusNavy,
            startAngle = 10f, sweepAngle = 160f, useCenter = false,
            topLeft = Offset(cx - 3.2f * u, cy + 0.8f * u),
            size = Size(6.4f * u, 4.4f * u),
            style = Stroke(width = 1.4f * u, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawBusWheel(center: Offset, radius: Float, angleDeg: Float) {
    rotate(degrees = angleDeg, pivot = center) {
        drawCircle(color = OpeningPalette.BusNavy, radius = radius, center = center)
        drawCircle(color = Color(0xFFF1F5F9), radius = radius * 0.56f, center = center)
        for (i in 0 until 4) {
            rotate(degrees = i * 90f, pivot = center) {
                drawLine(
                    color = Color(0xFF94A3B8),
                    start = Offset(center.x, center.y - radius * 0.50f),
                    end = Offset(center.x, center.y + radius * 0.50f),
                    strokeWidth = radius * 0.14f,
                    cap = StrokeCap.Round,
                )
            }
        }
        drawCircle(color = OpeningPalette.BusNavy, radius = radius * 0.22f, center = center)
    }
}

/**
 * Animated child running & hopping toward the left (into the open bus door!) with backpack,
 * swinging legs/arms, and bouncing hair.
 */
internal fun DrawScope.drawRunningChild(
    centerX: Float,
    footY: Float,
    u: Float,
    runCycle: Float,
    shirt: Color,
    bag: Color,
    hair: Color,
    skin: Color,
    isGirl: Boolean,
    hasPigtails: Boolean,
    alpha: Float,
) {
    if (alpha <= 0.02f) return
    val a = alpha.coerceIn(0f, 1f)
    val stride = sin(runCycle) * 7f * u
    val armSwing = -sin(runCycle) * 6f * u
    val torsoTop = footY - 28f * u
    val headY = footY - 36f * u

    // Soft foot shadow
    drawOval(
        color = Color(0xFF1E4968).copy(alpha = 0.16f * a),
        topLeft = Offset(centerX - 8f * u, footY - 2f * u),
        size = Size(16f * u, 5f * u),
    )

    // Backpack (trailing on the RIGHT since child runs LEFT toward the bus door!)
    drawRoundRect(
        color = bag.copy(alpha = a),
        topLeft = Offset(centerX + 3.5f * u, torsoTop + 1f * u - abs(sin(runCycle)) * 2f * u),
        size = Size(10.5f * u, 14.5f * u),
        cornerRadius = CornerRadius(4f * u, 4f * u),
    )

    // Animated running legs
    drawLine(
        OpeningPalette.BusNavy.copy(alpha = a),
        Offset(centerX - 1f * u, footY - 12f * u),
        Offset(centerX - 1f * u + stride, footY),
        strokeWidth = 3.8f * u,
        cap = StrokeCap.Round,
    )
    drawLine(
        OpeningPalette.BusNavy.copy(alpha = a),
        Offset(centerX + 1.5f * u, footY - 12f * u),
        Offset(centerX + 1.5f * u - stride, footY),
        strokeWidth = 3.8f * u,
        cap = StrokeCap.Round,
    )

    // Torso
    drawRoundRect(
        color = shirt.copy(alpha = a),
        topLeft = Offset(centerX - 6.5f * u, torsoTop),
        size = Size(13f * u, 16.5f * u),
        cornerRadius = CornerRadius(5f * u, 5f * u),
    )

    // Swinging front arm
    drawLine(
        shirt.copy(alpha = a),
        Offset(centerX - 1f * u, torsoTop + 5f * u),
        Offset(centerX - 3f * u + armSwing, torsoTop + 12f * u),
        strokeWidth = 3.2f * u,
        cap = StrokeCap.Round,
    )

    // Bouncing pigtails / hair
    if (hasPigtails) {
        drawCircle(
            hair.copy(alpha = a),
            radius = 3.9f * u,
            center = Offset(centerX + 8.0f * u, headY - 1f * u - abs(sin(runCycle)) * 1.5f * u),
        )
    } else if (isGirl) {
        drawRoundRect(
            color = hair.copy(alpha = a),
            topLeft = Offset(centerX + 1f * u, headY - 3f * u),
            size = Size(8f * u, 10f * u),
            cornerRadius = CornerRadius(4f * u, 4f * u),
        )
    }

    // Head facing LEFT toward the bus door
    drawCircle(skin.copy(alpha = a), radius = 7.4f * u, center = Offset(centerX, headY))
    drawArc(
        color = hair.copy(alpha = a),
        startAngle = 175f, sweepAngle = 190f, useCenter = true,
        topLeft = Offset(centerX - 7.8f * u, headY - 7.8f * u),
        size = Size(15.6f * u, 10.6f * u),
    )
    drawCircle(OpeningPalette.BusNavy.copy(alpha = a), radius = 1.25f * u, center = Offset(centerX - 3.2f * u, headY))
    drawArc(
        color = OpeningPalette.BusNavy.copy(alpha = a),
        startAngle = 25f, sweepAngle = 140f, useCenter = false,
        topLeft = Offset(centerX - 5.2f * u, headY + 1.0f * u),
        size = Size(4.6f * u, 3.2f * u),
        style = Stroke(width = 1.3f * u, cap = StrokeCap.Round),
    )
}
