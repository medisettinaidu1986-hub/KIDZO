package com.example.ui.screens.opening

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawDawnToDaySky(
    w: Float,
    h: Float,
    skyProgress: Float,
) {
    val top = lerpColor(OpeningPalette.DawnSkyTop, OpeningPalette.DaySkyTop, skyProgress)
    val mid = lerpColor(OpeningPalette.DawnSkyMid, OpeningPalette.DaySkyMid, skyProgress)
    val horizon = lerpColor(OpeningPalette.DawnSkyHorizon, OpeningPalette.DaySkyHorizon, skyProgress)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(top, mid, horizon),
            startY = 0f,
            endY = h * 0.65f,
        ),
        size = Size(w, h),
    )
}

internal fun DrawScope.drawRisingSunWithRays(
    w: Float,
    h: Float,
    u: Float,
    t: Float,
    skyProgress: Float,
    horizonY: Float,
    cameraPanX: Float,
) {
    val sunRise = easeOutCubic(seg(t, 0f, 1350f))
    val sunRadius = 40f * u
    val sunCenter = Offset(
        x = w * 0.69f - cameraPanX * 0.06f,
        y = lerp(horizonY + 18f * u, h * 0.21f, sunRise),
    )
    val pulse = 1f + 0.045f * sin(t * 0.0028f)
    val warmTint = 1f - skyProgress

    // Delicate rotating morning sunbeams
    val rayAlpha = (0.16f + 0.10f * warmTint) * sunRise
    if (rayAlpha > 0.01f) {
        val rayCount = 12
        val baseAngle = t * 0.006f
        for (i in 0 until rayCount) {
            val angleDeg = baseAngle + i * (360f / rayCount)
            val rad = Math.toRadians(angleDeg.toDouble())
            val innerR = sunRadius * 1.18f
            val outerR = sunRadius * (if (i % 2 == 0) 3.4f else 2.65f) * pulse
            val p1 = Offset(
                sunCenter.x + cos(rad).toFloat() * innerR,
                sunCenter.y + sin(rad).toFloat() * innerR,
            )
            val p2 = Offset(
                sunCenter.x + cos(rad).toFloat() * outerR,
                sunCenter.y + sin(rad).toFloat() * outerR,
            )
            drawLine(
                color = lerpColor(OpeningPalette.SunGlow, OpeningPalette.SunWarmGlow, warmTint)
                    .copy(alpha = rayAlpha * (if (i % 2 == 0) 1f else 0.72f)),
                start = p1,
                end = p2,
                strokeWidth = 7f * u,
                cap = StrokeCap.Round,
            )
        }
    }

    // Broad atmospheric glow halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                lerpColor(OpeningPalette.SunGlow, OpeningPalette.SunWarmGlow, warmTint * 0.7f)
                    .copy(alpha = 0.72f * sunRise),
                OpeningPalette.SunGlow.copy(alpha = 0.26f * sunRise),
                Color.Transparent,
            ),
            center = sunCenter,
            radius = sunRadius * 3.4f * pulse,
        ),
        radius = sunRadius * 3.4f * pulse,
        center = sunCenter,
    )

    // Sun body
    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(
                OpeningPalette.SunTop,
                lerpColor(OpeningPalette.SunBottom, Color(0xFFF3933D), warmTint * 0.65f),
            ),
            startY = sunCenter.y - sunRadius,
            endY = sunCenter.y + sunRadius,
        ),
        radius = sunRadius,
        center = sunCenter,
        alpha = 0.35f + 0.65f * sunRise,
    )
}

internal fun DrawScope.drawCloudsAndBirds(
    w: Float,
    h: Float,
    u: Float,
    t: Float,
    skyProgress: Float,
    horizonY: Float,
    cameraPanX: Float,
    birds: List<BirdSpec>,
    tempPath: Path,
) {
    val cloudColor = lerpColor(OpeningPalette.CloudDawn, OpeningPalette.CloudDay, skyProgress)
    val drift = (t / OPENING_TOTAL_DURATION_MS) * 44f * u

    // High drifting clouds (slowest parallax)
    drawFluffyCloud(
        Offset(w * 0.14f + drift * 0.65f - cameraPanX * 0.10f, h * 0.14f),
        27f * u,
        cloudColor.copy(alpha = 0.92f),
    )
    drawFluffyCloud(
        Offset(w * 0.44f - drift * 0.45f - cameraPanX * 0.08f, h * 0.10f),
        19f * u,
        cloudColor.copy(alpha = 0.85f),
    )
    drawFluffyCloud(
        Offset(w * 0.86f - drift * 0.6f - cameraPanX * 0.11f, h * 0.16f),
        23f * u,
        cloudColor.copy(alpha = 0.90f),
    )
    drawFluffyCloud(
        Offset(w * 0.28f + drift * 0.50f - cameraPanX * 0.14f, h * 0.25f),
        16f * u,
        cloudColor.copy(alpha = 0.82f),
    )
    drawFluffyCloud(
        Offset(w * 0.55f + drift * 0.35f - cameraPanX * 0.12f, h * 0.28f),
        21f * u,
        cloudColor.copy(alpha = 0.88f),
    )

    // Flying morning birds (graceful animated wing flaps across the sky)
    val birdFade = easeOutCubic(seg(t, 120f, 700f)) * (1f - seg(t, 4200f, 5100f))
    if (birdFade > 0.02f) {
        val birdColor = lerpColor(Color(0xFF84554A), OpeningPalette.BirdSilhouette, skyProgress)
            .copy(alpha = 0.72f * birdFade)
        birds.forEach { bird ->
            val bx = (bird.startX * w) + (t / OPENING_TOTAL_DURATION_MS) * bird.speed * w - cameraPanX * 0.14f
            val by = bird.baseY * h + sin(t * 0.0024f + bird.flapPhase) * 8f * u
            val flap = sin(t * 0.0115f + bird.flapPhase)
            val span = 12f * u * bird.scale
            val tipDrop = -flap * 5.2f * u * bird.scale
            tempPath.reset()
            tempPath.moveTo(bx - span, by + tipDrop)
            tempPath.quadraticTo(bx - span * 0.45f, by - 4.5f * u * bird.scale, bx, by + 1.5f * u * bird.scale)
            tempPath.quadraticTo(bx + span * 0.45f, by - 4.5f * u * bird.scale, bx + span, by + tipDrop)
            drawPath(
                path = tempPath,
                color = birdColor,
                style = Stroke(width = 2.0f * u * bird.scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }

    // Billowing white horizon cloud bank right behind the hills (matches header artwork)
    val bankColor = lerpColor(Color(0xFFFFF4E8), Color.White, skyProgress)
    val count = 10
    val step = (w + 180f * u) / (count - 1)
    val bankOffsetX = -90f * u - cameraPanX * 0.16f
    for (i in 0 until count) {
        val cx = bankOffsetX + i * step
        val r = (34f + ((i * 23) % 24)) * u
        val bob = sin(t * 0.0012f + i * 0.8f) * 2f * u
        drawCircle(bankColor, radius = r, center = Offset(cx, horizonY - 26f * u + (i % 2) * 14f * u + bob))
    }
    drawRect(bankColor, topLeft = Offset(-80f * u, horizonY - 12f * u), size = Size(w + 160f * u, 90f * u))
}

internal fun DrawScope.drawParallaxHillsAndVillage(
    w: Float,
    h: Float,
    u: Float,
    t: Float,
    horizonY: Float,
    cameraPanX: Float,
    hillPath: Path,
    tempPath: Path,
) {
    val sway = sin(t * 0.0020f) * 2.2f * u

    // Layer 1: Distant golden ridge (0.20x parallax)
    val pan1 = -cameraPanX * 0.20f
    drawRollingHill(
        path = hillPath,
        startX = -120f * u + pan1,
        endX = w + 160f * u + pan1,
        bottomY = horizonY + 80f * u,
        baseY = horizonY - 2f * u,
        peaks = listOf(0.0f to 0.20f, 0.25f to 0.08f, 0.50f to 0.28f, 0.76f to 0.12f, 1.0f to 0.24f),
        amp = 42f * u,
        color = OpeningPalette.FarRidgeGold,
    )

    // Layer 2: Distant mint hills (0.32x parallax)
    val pan2 = -cameraPanX * 0.32f
    drawRollingHill(
        path = hillPath,
        startX = -140f * u + pan2,
        endX = w + 180f * u + pan2,
        bottomY = h,
        baseY = horizonY + 12f * u,
        peaks = listOf(0.0f to 0.42f, 0.20f to 0.85f, 0.42f to 0.24f, 0.62f to 0.78f, 0.82f to 0.28f, 1.0f to 0.64f),
        amp = 54f * u,
        color = OpeningPalette.FarHillMint,
    )

    // Layer 3: Mid lime rolling hills + left/right hillside villages (0.48x parallax)
    val pan3 = -cameraPanX * 0.48f
    drawRollingHill(
        path = hillPath,
        startX = -160f * u + pan3,
        endX = w + 200f * u + pan3,
        bottomY = h,
        baseY = horizonY + 34f * u,
        peaks = listOf(0.0f to 0.74f, 0.24f to 0.40f, 0.52f to 0.16f, 0.78f to 0.52f, 1.0f to 0.88f),
        amp = 58f * u,
        color = OpeningPalette.MidHillLight,
    )

    // Winding cream country footpath on upper-left hill (signature detail from img_kidzo_hero.jpg)
    tempPath.reset()
    tempPath.moveTo(w * 0.18f + pan3, horizonY + 18f * u)
    tempPath.cubicTo(
        w * 0.26f + pan3, horizonY + 36f * u,
        w * 0.14f + pan3, horizonY + 56f * u,
        w * 0.28f + pan3, horizonY + 86f * u,
    )
    drawPath(
        path = tempPath,
        color = OpeningPalette.FootpathCream,
        style = Stroke(width = 11f * u, cap = StrokeCap.Round),
    )

    // Upper-left village cluster
    drawDetailedTree(w * 0.09f + pan3, horizonY + 12f * u, 21f * u, OpeningPalette.TreeDark, sway * 0.6f)
    drawDetailedTree(w * 0.14f + pan3, horizonY + 18f * u, 16f * u, OpeningPalette.TreeOlive, sway * 0.5f)
    drawCozyHouse(
        x = w * 0.19f + pan3, y = horizonY + 18f * u, sizeU = 17f * u,
        wall = OpeningPalette.HouseCream, roof = OpeningPalette.RoofTerracotta, window = OpeningPalette.BusNavy,
        smokePhase = ((t / 1600f) % 1f), tempPath = tempPath,
    )
    drawCozyHouse(
        x = w * 0.245f + pan3, y = horizonY + 21f * u, sizeU = 12f * u,
        wall = OpeningPalette.HouseBlue, roof = OpeningPalette.RoofNavy, window = OpeningPalette.WindowGlow,
        tempPath = tempPath,
    )
    drawCozyHouse(
        x = w * 0.295f + pan3, y = horizonY + 19f * u, sizeU = 15f * u,
        wall = OpeningPalette.HousePeach, roof = OpeningPalette.RoofNavy, window = OpeningPalette.BusNavy,
        tempPath = tempPath,
    )
    drawPineTree(w * 0.35f + pan3, horizonY + 22f * u, 19f * u, OpeningPalette.TreeDark, tempPath)
    drawPineTree(w * 0.385f + pan3, horizonY + 25f * u, 14f * u, OpeningPalette.TreeMid, tempPath)

    // Upper-right village cluster (near the road origin)
    drawPineTree(w * 0.72f + pan3, horizonY + 18f * u, 17f * u, OpeningPalette.TreeDark, tempPath)
    drawCozyHouse(
        x = w * 0.78f + pan3, y = horizonY + 16f * u, sizeU = 16f * u,
        wall = OpeningPalette.HouseCream, roof = OpeningPalette.RoofNavy, window = OpeningPalette.BusNavy,
        smokePhase = (((t + 700f) / 1600f) % 1f), tempPath = tempPath,
    )
    drawCozyHouse(
        x = w * 0.845f + pan3, y = horizonY + 18f * u, sizeU = 14f * u,
        wall = OpeningPalette.HousePeach, roof = OpeningPalette.RoofRust, window = OpeningPalette.BusNavy,
        tempPath = tempPath,
    )
    drawDetailedTree(w * 0.91f + pan3, horizonY + 15f * u, 22f * u, OpeningPalette.TreeMid, -sway * 0.6f)
    drawDetailedTree(w * 0.96f + pan3, horizonY + 24f * u, 18f * u, OpeningPalette.TreeOlive, sway * 0.4f)

    // Layer 4: Near emerald meadow hills (0.68x parallax)
    val pan4 = -cameraPanX * 0.68f
    drawRollingHill(
        path = hillPath,
        startX = -180f * u + pan4,
        endX = w + 220f * u + pan4,
        bottomY = h,
        baseY = horizonY + 62f * u,
        peaks = listOf(0.0f to 0.45f, 0.28f to 0.16f, 0.60f to 0.42f, 0.88f to 0.18f, 1.0f to 0.56f),
        amp = 46f * u,
        color = OpeningPalette.MidHillGreen,
    )
    drawRollingHill(
        path = hillPath,
        startX = -180f * u + pan4,
        endX = w + 220f * u + pan4,
        bottomY = h,
        baseY = horizonY + 92f * u,
        peaks = listOf(0.0f to 0.28f, 0.35f to 0.55f, 0.72f to 0.22f, 1.0f to 0.38f),
        amp = 32f * u,
        color = OpeningPalette.NearHillGreen,
    )

    // Cozy left-foreground cottage on green bank
    drawDetailedTree(w * 0.06f + pan4, horizonY + 108f * u, 26f * u, OpeningPalette.TreeDark, sway)
    drawCozyHouse(
        x = w * 0.14f + pan4, y = horizonY + 114f * u, sizeU = 22f * u,
        wall = OpeningPalette.HousePeach, roof = OpeningPalette.RoofTerracotta, window = OpeningPalette.BusNavy,
        smokePhase = (((t + 350f) / 1500f) % 1f), tempPath = tempPath,
    )
    drawPineTree(w * 0.22f + pan4, horizonY + 98f * u, 22f * u, OpeningPalette.TreeDark, tempPath)
    drawDetailedTree(w * 0.36f + pan4, horizonY + 88f * u, 23f * u, OpeningPalette.TreeOlive, -sway)
}

internal fun DrawScope.drawWindingSkyBlueRoad(
    u: Float,
    road: RoadCurve,
    roadPath: Path,
) {
    val center = road.buildCenterPath(roadPath)
    val lastIdx = road.sampleCount - 1

    // Outer road edge (subtle blue curb)
    for (i in 0 until lastIdx) {
        val roadW = (road.widthAtIndex(i) + road.widthAtIndex(i + 1)) * 0.5f
        drawLine(
            color = OpeningPalette.RoadEdge,
            start = road.pointAtIndex(i),
            end = road.pointAtIndex(i + 1),
            strokeWidth = roadW + 6f * u,
            cap = StrokeCap.Round,
        )
    }
    // Main sky-blue road surface
    for (i in 0 until lastIdx) {
        val roadW = (road.widthAtIndex(i) + road.widthAtIndex(i + 1)) * 0.5f
        drawLine(
            color = OpeningPalette.RoadMain,
            start = road.pointAtIndex(i),
            end = road.pointAtIndex(i + 1),
            strokeWidth = roadW,
            cap = StrokeCap.Round,
        )
    }

    // Crisp dashed white center line
    drawPath(
        path = center,
        color = OpeningPalette.RoadStripe.copy(alpha = 0.94f),
        style = Stroke(
            width = 5.2f * u,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f * u, 24f * u), phase = 0f),
        ),
    )
}

internal fun DrawScope.drawForegroundFraming(
    w: Float,
    h: Float,
    u: Float,
    t: Float,
    cameraPanX: Float,
    tempPath: Path,
) {
    // Fastest parallax layer (1.12x) for cinematic depth!
    val panFg = -cameraPanX * 1.12f
    val sway = sin(t * 0.0026f + 0.7f) * 3.0f * u

    drawBushCluster(w * 0.06f + panFg * 0.6f, h - 18f * u, 42f * u, OpeningPalette.ForegroundBush)
    drawBushCluster(w * 0.24f + panFg * 0.5f, h - 10f * u, 30f * u, OpeningPalette.ForegroundBushLight)
    drawBushCluster(w * 0.62f + panFg * 0.4f, h - 8f * u, 34f * u, OpeningPalette.ForegroundBush)
    drawBushCluster(w * 0.80f + panFg * 0.5f, h - 14f * u, 38f * u, OpeningPalette.ForegroundBushLight)
    drawBushCluster(w * 0.95f + panFg * 0.6f, h - 22f * u, 46f * u, OpeningPalette.ForegroundBush)

    // Bottom-right signature blue cottage + warm peach cottage
    drawCozyHouse(
        x = w * 0.82f + panFg * 0.55f, y = h - 38f * u, sizeU = 22f * u,
        wall = OpeningPalette.HousePeach, roof = OpeningPalette.RoofTerracotta, window = OpeningPalette.BusNavy,
        tempPath = tempPath,
    )
    drawCozyHouse(
        x = w * 0.90f + panFg * 0.55f, y = h - 34f * u, sizeU = 26f * u,
        wall = OpeningPalette.HouseBlue, roof = OpeningPalette.RoofNavy, window = OpeningPalette.WindowGlow,
        tempPath = tempPath,
    )
    drawDetailedTree(w * 0.71f + panFg * 0.5f, h - 20f * u, 28f * u, OpeningPalette.TreeDark, -sway)
    drawDetailedTree(w * 0.97f + panFg * 0.6f, h - 42f * u, 32f * u, OpeningPalette.TreeOlive, sway)
}

internal fun DrawScope.drawPollenMotes(
    w: Float,
    h: Float,
    u: Float,
    t: Float,
    motes: List<PollenMote>,
) {
    val fade = easeOutCubic(seg(t, 400f, 1200f)) * (1f - seg(t, 4900f, 5500f))
    if (fade <= 0.02f) return
    motes.forEach { m ->
        val mx = ((m.xFrac * w) + (t / OPENING_TOTAL_DURATION_MS) * m.driftSpeed * w) % (w + 40f * u) - 20f * u
        val my = m.yFrac * h + sin(t * 0.0022f + m.phase) * 16f * u
        val twinkle = 0.45f + 0.55f * abs(sin(t * 0.004f + m.phase * 1.7f))
        drawCircle(
            color = Color.White.copy(alpha = 0.48f * twinkle * fade),
            radius = m.radiusU * u,
            center = Offset(mx, my),
        )
    }
}

private fun DrawScope.drawFluffyCloud(center: Offset, size: Float, color: Color) {
    drawCircle(color, radius = size * 0.52f, center = Offset(center.x - size * 0.56f, center.y + size * 0.14f))
    drawCircle(color, radius = size * 0.70f, center = Offset(center.x - size * 0.04f, center.y - size * 0.08f))
    drawCircle(color, radius = size * 0.50f, center = Offset(center.x + size * 0.58f, center.y + size * 0.14f))
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - size * 1.02f, center.y + size * 0.04f),
        size = Size(size * 2.04f, size * 0.58f),
        cornerRadius = CornerRadius(size * 0.29f, size * 0.29f),
    )
}

private fun DrawScope.drawRollingHill(
    path: Path,
    startX: Float,
    endX: Float,
    bottomY: Float,
    baseY: Float,
    peaks: List<Pair<Float, Float>>,
    amp: Float,
    color: Color,
) {
    val span = endX - startX
    path.reset()
    path.moveTo(startX, bottomY)
    path.lineTo(startX + peaks.first().first * span, baseY - peaks.first().second * amp)
    for (i in 0 until peaks.lastIndex) {
        val x0 = startX + peaks[i].first * span
        val y0 = baseY - peaks[i].second * amp
        val x1 = startX + peaks[i + 1].first * span
        val y1 = baseY - peaks[i + 1].second * amp
        val midX = (x0 + x1) * 0.5f
        path.cubicTo(midX, y0, midX, y1, x1, y1)
    }
    path.lineTo(endX, bottomY)
    path.close()
    drawPath(path, color = color)
}

private fun DrawScope.drawDetailedTree(
    x: Float,
    groundY: Float,
    sizeU: Float,
    leafColor: Color,
    swayPx: Float,
) {
    val trunkW = sizeU * 0.17f
    val trunkH = sizeU * 1.0f
    // Canopy slightly sways with the morning breeze
    val cx = x + swayPx
    val canopyTop = groundY - trunkH - sizeU * 1.38f
    drawOval(
        color = leafColor,
        topLeft = Offset(cx - sizeU * 0.62f, canopyTop),
        size = Size(sizeU * 1.24f, sizeU * 1.48f),
    )
    // Sunlit inner highlight lobe
    drawOval(
        color = Color.White.copy(alpha = 0.14f),
        topLeft = Offset(cx - sizeU * 0.42f, canopyTop + sizeU * 0.14f),
        size = Size(sizeU * 0.52f, sizeU * 0.68f),
    )
    // Trunk
    drawRoundRect(
        color = OpeningPalette.TrunkBrown,
        topLeft = Offset(x - trunkW * 0.5f, groundY - trunkH),
        size = Size(trunkW, trunkH + 2f),
        cornerRadius = CornerRadius(trunkW * 0.5f, trunkW * 0.5f),
    )
    // Storybook Y-shaped inner branches inside the canopy (just like img_kidzo_hero.jpg!)
    val branchBaseY = groundY - trunkH + sizeU * 0.08f
    drawLine(
        color = OpeningPalette.BranchDark,
        start = Offset(x, branchBaseY),
        end = Offset(cx - sizeU * 0.24f, branchBaseY - sizeU * 0.42f),
        strokeWidth = sizeU * 0.08f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = OpeningPalette.BranchDark,
        start = Offset(x, branchBaseY),
        end = Offset(cx + sizeU * 0.24f, branchBaseY - sizeU * 0.46f),
        strokeWidth = sizeU * 0.08f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawPineTree(
    x: Float,
    groundY: Float,
    sizeU: Float,
    leafColor: Color,
    tempPath: Path,
) {
    val trunkW = sizeU * 0.14f
    val trunkH = sizeU * 0.55f
    drawRect(
        color = OpeningPalette.TrunkBrown,
        topLeft = Offset(x - trunkW * 0.5f, groundY - trunkH),
        size = Size(trunkW, trunkH + 2f),
    )
    tempPath.reset()
    tempPath.moveTo(x, groundY - sizeU * 2.15f)
    tempPath.lineTo(x + sizeU * 0.60f, groundY - trunkH)
    tempPath.lineTo(x - sizeU * 0.60f, groundY - trunkH)
    tempPath.close()
    drawPath(tempPath, color = leafColor)
    // Subtle sunlit side accent
    tempPath.reset()
    tempPath.moveTo(x, groundY - sizeU * 2.15f)
    tempPath.lineTo(x, groundY - trunkH)
    tempPath.lineTo(x - sizeU * 0.60f, groundY - trunkH)
    tempPath.close()
    drawPath(tempPath, color = Color.White.copy(alpha = 0.09f))
}

private fun DrawScope.drawBushCluster(x: Float, baseY: Float, sizeU: Float, color: Color) {
    drawCircle(color, radius = sizeU * 0.72f, center = Offset(x - sizeU * 0.62f, baseY + sizeU * 0.16f))
    drawCircle(color, radius = sizeU * 0.94f, center = Offset(x, baseY))
    drawCircle(color, radius = sizeU * 0.68f, center = Offset(x + sizeU * 0.66f, baseY + sizeU * 0.18f))
}

private fun DrawScope.drawCozyHouse(
    x: Float,
    y: Float,
    sizeU: Float,
    wall: Color,
    roof: Color,
    window: Color,
    smokePhase: Float = -1f,
    tempPath: Path,
) {
    val hw = sizeU * 1.48f
    val hh = sizeU * 1.06f
    val left = x - hw * 0.5f
    val top = y - hh

    // Chimney & drifting smoke curl
    val chimW = sizeU * 0.24f
    val chimH = sizeU * 0.54f
    drawRect(color = roof, topLeft = Offset(left + hw * 0.68f, top - hh * 0.56f), size = Size(chimW, chimH))
    if (smokePhase in 0f..1f) {
        val sp = smokePhase
        drawCircle(
            color = Color.White.copy(alpha = 0.74f * (1f - sp)),
            radius = sizeU * (0.14f + 0.19f * sp),
            center = Offset(left + hw * 0.76f + sizeU * 0.42f * sp, top - hh * 0.68f - sizeU * 1.02f * sp),
        )
        val sp2 = (smokePhase + 0.5f) % 1f
        drawCircle(
            color = Color.White.copy(alpha = 0.62f * (1f - sp2)),
            radius = sizeU * (0.12f + 0.16f * sp2),
            center = Offset(left + hw * 0.76f + sizeU * 0.36f * sp2, top - hh * 0.68f - sizeU * 0.90f * sp2),
        )
    }

    // Walls
    drawRoundRect(
        color = wall,
        topLeft = Offset(left, top),
        size = Size(hw, hh),
        cornerRadius = CornerRadius(2f, 2f),
    )
    // Triangular roof
    tempPath.reset()
    tempPath.moveTo(left - hw * 0.13f, top + 1f)
    tempPath.lineTo(x, top - hh * 0.68f)
    tempPath.lineTo(left + hw * 1.13f, top + 1f)
    tempPath.close()
    drawPath(tempPath, color = roof)

    // Door & glowing windows
    drawRoundRect(
        color = roof.copy(alpha = 0.88f),
        topLeft = Offset(x - hw * 0.15f, y - hh * 0.44f),
        size = Size(hw * 0.30f, hh * 0.44f),
        cornerRadius = CornerRadius(2f, 2f),
    )
    val winSize = sizeU * 0.25f
    drawRect(color = window, topLeft = Offset(left + hw * 0.14f, top + hh * 0.28f), size = Size(winSize, winSize))
    drawRect(color = window, topLeft = Offset(left + hw * 0.66f, top + hh * 0.28f), size = Size(winSize, winSize))
}

internal fun DrawScope.drawDiamondSparkle(
    center: Offset,
    radius: Float,
    color: Color,
    rotationDeg: Float = 0f,
    tempPath: Path,
) {
    if (radius <= 0.5f || color.alpha <= 0.01f) return
    rotate(degrees = rotationDeg, pivot = center) {
        tempPath.reset()
        tempPath.moveTo(center.x, center.y - radius)
        tempPath.quadraticTo(center.x, center.y, center.x + radius, center.y)
        tempPath.quadraticTo(center.x, center.y, center.x, center.y + radius)
        tempPath.quadraticTo(center.x, center.y, center.x - radius, center.y)
        tempPath.quadraticTo(center.x, center.y, center.x, center.y - radius)
        tempPath.close()
        drawPath(tempPath, color = color)
    }
}
