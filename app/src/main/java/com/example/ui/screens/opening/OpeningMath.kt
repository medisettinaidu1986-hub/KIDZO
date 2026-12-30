package com.example.ui.screens.opening

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal const val OPENING_TOTAL_DURATION_MS = 3000

// Dawn (soft orange) -> Morning (exact img_kidzo_hero.jpg sky blue) palette
internal object OpeningPalette {
    val DawnSkyTop = Color(0xFFF6A56E)
    val DawnSkyMid = Color(0xFFFFCEA0)
    val DawnSkyHorizon = Color(0xFFFFECD0)

    val DaySkyTop = Color(0xFFB5E3FA)
    val DaySkyMid = Color(0xFFD9F1FC)
    val DaySkyHorizon = Color(0xFFFFF7E9)

    val CloudDawn = Color(0xFFFFF0E2)
    val CloudDay = Color(0xFFFFFFFF)

    val SunGlow = Color(0xFFFDE68A)
    val SunWarmGlow = Color(0xFFFDBA74)
    val SunTop = Color(0xFFFFDF7A)
    val SunBottom = Color(0xFFF4AE45)
    val BirdSilhouette = Color(0xFF3E6385)

    val FarRidgeGold = Color(0xFFF6CE88)
    val FarRidgeShadow = Color(0xFFE7B66F)
    val FarHillMint = Color(0xFF9AD9B5)
    val FarHillMintShadow = Color(0xFF83C8A1)
    val MidHillLight = Color(0xFFA2E28C)
    val MidHillGreen = Color(0xFF72CA8F)
    val NearHillGreen = Color(0xFF53B282)
    val NearHillDark = Color(0xFF439870)
    val ForegroundBush = Color(0xFF478868)
    val ForegroundBushLight = Color(0xFF5FA076)
    val FootpathCream = Color(0xFFF9E5C0)
    val FootpathEdge = Color(0xFFE8CE9F)

    val TreeDark = Color(0xFF437A6E)
    val TreeMid = Color(0xFF5C9A6E)
    val TreeOlive = Color(0xFF7BB063)
    val TreeHighlight = Color(0xFFA8D47C)
    val TrunkBrown = Color(0xFF7A4F38)
    val BranchDark = Color(0xFF613D2B)

    val HouseCream = Color(0xFFFDF0C4)
    val HousePeach = Color(0xFFF7BD70)
    val HouseBlue = Color(0xFF2855B8)
    val RoofTerracotta = Color(0xFFDF8650)
    val RoofRust = Color(0xFFCB6F3D)
    val RoofNavy = Color(0xFF1D3A7A)
    val WindowGlow = Color(0xFFFDE68A)

    val RoadMain = Color(0xFF9FD9F8)
    val RoadEdge = Color(0xFF78BCE5)
    val RoadHighlight = Color(0xFFBDE6FC)
    val RoadStripe = Color(0xFFFFFFFF)

    val BusYellow = Color(0xFFFEC852)
    val BusYellowLight = Color(0xFFFFE28A)
    val BusYellowDark = Color(0xFFE59A2E)
    val BusYellowDeep = Color(0xFFCB7E1C)
    val BusNavy = Color(0xFF223656)
    val BusInterior = Color(0xFF1F2F49)
    val BusWindowBg = Color(0xFFE6F5FF)
    val BusWindowFrame = Color(0xFF78B3DB)
    val BusAmberLight = Color(0xFFF59E0B)
    val BusTailRed = Color(0xFFE05A47)
    val BusMouthDark = Color(0xFF3E1C23)
    val BusTongue = Color(0xFFF07F8E)
    val BusCheek = Color(0xFFF89C92)
    val HeadlightGlow = Color(0xFFFFF5CC)

    val SkinLight = Color(0xFFFBD1A8)
    val SkinWarm = Color(0xFFF2BC8E)
    val HairBrown = Color(0xFF5C3A24)
    val HairDark = Color(0xFF2D2532)
    val HairAuburn = Color(0xFF8C4A2B)
    val BoyShirt = Color(0xFF67C49B)
    val BoyBag = Color(0xFFE76A4E)
    val Girl1Shirt = Color(0xFFF495B0)
    val Girl1Bag = Color(0xFF3363DA)
    val Girl2Shirt = Color(0xFF74C0FC)
    val Girl2Bag = Color(0xFFF59E0B)
    val DriverShirt = Color(0xFF4DAB7E)
    val DriverCap = Color(0xFF2E5DB8)

    val WordmarkBlueTop = Color(0xFF2563EB)
    val WordmarkBlueBottom = Color(0xFF173D9E)
    val TaglineInk = Color(0xFF1E3A8A)
}

internal data class BirdSpec(
    val startX: Float,
    val baseY: Float,
    val speed: Float,
    val scale: Float,
    val flapPhase: Float,
)

internal data class PollenMote(
    val xFrac: Float,
    val yFrac: Float,
    val radiusU: Float,
    val driftSpeed: Float,
    val phase: Float,
)

internal data class RoadSample(
    val pos: Offset,
    val dx: Float,
    val dy: Float,
    val tiltDeg: Float,
    val roadWidth: Float,
)

/**
 * Single C1-continuous winding S-curve along the exact centre of the road.
 * Both road rendering and bus movement sample this exact same curve by arc-length
 * so the bus never leaves the road, jumps, or warps on any screen size.
 */
internal class RoadCurve(
    val far: Offset,
    val c1: Offset,
    val midIn: Offset,
    val mid: Offset,
    val midOut: Offset,
    val stopIn: Offset,
    val stop: Offset,
    val stopOut: Offset,
    val exitC2: Offset,
    val exit: Offset,
    val u: Float,
    val stopArcS: Float,
    val onScreenExitArcS: Float,
    private val points: Array<Offset>,
    private val tangents: Array<Offset>,
    private val tilts: FloatArray,
    private val widths: FloatArray,
    private val arcLengths: FloatArray,
    val totalLength: Float,
) {
    val sampleCount: Int get() = points.size

    fun pointAtIndex(i: Int): Offset = points[i]
    fun widthAtIndex(i: Int): Float = widths[i]

    fun buildCenterPath(target: Path): Path {
        target.reset()
        target.moveTo(far.x, far.y)
        target.cubicTo(c1.x, c1.y, midIn.x, midIn.y, mid.x, mid.y)
        target.cubicTo(midOut.x, midOut.y, stopIn.x, stopIn.y, stop.x, stop.y)
        target.cubicTo(stopOut.x, stopOut.y, exitC2.x, exitC2.y, exit.x, exit.y)
        return target
    }

    fun sampleAtArc(arcFraction: Float): RoadSample {
        val targetDist = arcFraction.coerceIn(0f, 1f) * totalLength
        val last = arcLengths.lastIndex
        var lo = 0
        var hi = last
        while (lo < hi - 1) {
            val midIdx = (lo + hi) ushr 1
            if (arcLengths[midIdx] <= targetDist) lo = midIdx else hi = midIdx
        }
        val segLen = (arcLengths[hi] - arcLengths[lo]).coerceAtLeast(1e-4f)
        val local = ((targetDist - arcLengths[lo]) / segLen).coerceIn(0f, 1f)

        val p0 = points[lo]
        val p1 = points[hi]
        val pos = Offset(lerp(p0.x, p1.x, local), lerp(p0.y, p1.y, local))

        val win = 4
        val aIdx = (lo - win).coerceAtLeast(0)
        val bIdx = (hi + win).coerceAtMost(last)
        val rawDx = points[bIdx].x - points[aIdx].x
        val rawDy = points[bIdx].y - points[aIdx].y

        val tiltDeg = lerp(tilts[lo], tilts[hi], local)
        val width = lerp(widths[lo], widths[hi], local)
        return RoadSample(pos = pos, dx = rawDx, dy = rawDy, tiltDeg = tiltDeg, roadWidth = width)
    }

    fun wheelAngleDegBetween(fromArc: Float, toArc: Float, wheelRadius: Float, scaleAt: (Float) -> Float): Float {
        if (toArc <= fromArc || wheelRadius <= 0.1f) return 0f
        val twoPiR = (2.0 * PI * wheelRadius).toFloat()
        val steps = 36
        var angle = 0f
        var prevS = fromArc
        for (i in 1..steps) {
            val curS = lerp(fromArc, toArc, i.toFloat() / steps)
            val dist = (curS - prevS) * totalLength
            val avgScale = ((scaleAt(prevS) + scaleAt(curS)) * 0.5f).coerceAtLeast(0.14f)
            angle += (dist / (twoPiR * avgScale)) * 360f
            prevS = curS
        }
        return angle
    }
}

internal fun buildRoadCurve(
    w: Float,
    h: Float,
    u: Float,
    horizonY: Float,
    roadPanX: Float = 0f,
): RoadCurve {
    // Keep vertical road rise gentle and consistent on both tall phones and wide tablets
    val roadRise = minOf(h * 0.35f, w * 0.34f)

    // Base road coordinates shifted uniformly by roadPanX so the curve shape never warps.
    // Smooth winding S-curve entering monotonically down-left from the upper-right valley.
    val far = Offset(w * 0.86f + roadPanX, horizonY + roadRise * 0.03f)
    val mid = Offset(w * 0.74f + roadPanX, horizonY + roadRise * 0.28f)
    val stop = Offset(w * 0.51f + roadPanX, horizonY + roadRise * 0.54f)

    // Gentle S-curve entry handle keeps the entire road flowing smoothly down-left from the right valley
    val c1 = Offset(w * 0.82f + roadPanX, horizonY + roadRise * 0.14f)
    val midIn = Offset(mid.x + w * 0.068f, mid.y - roadRise * 0.078f)
    val midOut = Offset(mid.x - w * 0.068f, mid.y + roadRise * 0.078f)

    // Symmetric control handles around `stop` keep the slope calm (~6-10 deg) across screen sizes
    val stopIn = Offset(stop.x + w * 0.135f, stop.y - roadRise * 0.068f)
    val stopOut = Offset(stop.x - w * 0.135f, stop.y + roadRise * 0.068f)

    // Continue smoothly off the bottom-left edge far enough for the full bus bumper to clear every screen size
    val exitX = -maxOf(w * 0.24f, 220f * u) + roadPanX
    val slopeRatio = (roadRise * 0.068f) / (w * 0.135f).coerceAtLeast(1f)
    val exitY = stop.y + (stop.x - exitX) * slopeRatio * 1.05f
    val exit = Offset(exitX, exitY)
    val exitC2 = Offset(lerp(stopOut.x, exit.x, 0.55f), lerp(stopOut.y, exit.y, 0.55f))

    val segSamples = 40
    val totalSamples = segSamples * 3
    val points = Array(totalSamples + 1) { Offset.Zero }
    val tangents = Array(totalSamples + 1) { Offset.Zero }
    val tilts = FloatArray(totalSamples + 1)
    val arcLengths = FloatArray(totalSamples + 1)
    val widths = FloatArray(totalSamples + 1)

    val stopIdx = segSamples * 2
    var onScreenExitIdx = totalSamples
    var bestOnScreenDist = Float.MAX_VALUE

    for (i in 0..totalSamples) {
        val segIdx = (i / segSamples).coerceAtMost(2)
        val local = if (i == totalSamples) 1f else (i % segSamples).toFloat() / segSamples
        val p = when (segIdx) {
            0 -> cubicBezierPoint(far, c1, midIn, mid, local)
            1 -> cubicBezierPoint(mid, midOut, stopIn, stop, local)
            else -> cubicBezierPoint(stop, stopOut, exitC2, exit, local)
        }
        points[i] = p
        if (i > 0) {
            val dx = p.x - points[i - 1].x
            val dy = p.y - points[i - 1].y
            arcLengths[i] = arcLengths[i - 1] + sqrt(dx * dx + dy * dy)
            tangents[i - 1] = Offset(dx, dy)
        }
        if (i >= segSamples * 2 && p.x <= 0f && abs(p.x) < bestOnScreenDist) {
            bestOnScreenDist = abs(p.x)
            onScreenExitIdx = i
        }
    }
    tangents[totalSamples] = tangents[totalSamples - 1]

    val totalLength = arcLengths[totalSamples].coerceAtLeast(1f)
    val stopArcS = (arcLengths[stopIdx] / totalLength).coerceIn(0.05f, 0.95f)
    val onScreenExitArcS = (arcLengths[onScreenExitIdx] / totalLength).coerceIn(stopArcS + 0.05f, 1f)

    // Smooth perspective road width widening from far valley -> on-screen edge -> slightly off-screen
    // Plus smoothed bus tilt angles bounded gently so wheels track the road without abrupt rotation
    val rawTilts = FloatArray(totalSamples + 1)
    for (i in 0..totalSamples) {
        val arcF = arcLengths[i] / totalLength
        val visF = (arcF / onScreenExitArcS).coerceIn(0f, 1.18f)
        widths[i] = lerp(16f * u, 134f * u, (visF * visF * 0.45f + visF * 0.55f).coerceIn(0f, 1.22f))

        val aIdx = (i - 5).coerceAtLeast(0)
        val bIdx = (i + 5).coerceAtMost(totalSamples)
        val dx = points[bIdx].x - points[aIdx].x
        val dy = points[bIdx].y - points[aIdx].y
        val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(1e-4f)
        val safeRun = abs(dx).coerceAtLeast(dist * 0.35f)
        rawTilts[i] = Math.toDegrees(atan2((-dy).toDouble(), safeRun.toDouble()))
            .toFloat()
            .coerceIn(-11.5f, 3.5f)
    }
    // Box-smooth tilts across a small neighborhood so rotation glides calmly everywhere
    for (i in 0..totalSamples) {
        val start = (i - 4).coerceAtLeast(0)
        val end = (i + 4).coerceAtMost(totalSamples)
        var sum = 0f
        for (j in start..end) sum += rawTilts[j]
        tilts[i] = sum / (end - start + 1)
    }

    return RoadCurve(
        far = far,
        c1 = c1,
        midIn = midIn,
        mid = mid,
        midOut = midOut,
        stopIn = stopIn,
        stop = stop,
        stopOut = stopOut,
        exitC2 = exitC2,
        exit = exit,
        u = u,
        stopArcS = stopArcS,
        onScreenExitArcS = onScreenExitArcS,
        points = points,
        tangents = tangents,
        tilts = tilts,
        widths = widths,
        arcLengths = arcLengths,
        totalLength = totalLength,
    )
}

internal fun cubicBezierPoint(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    val uuu = uu * u
    val ttt = tt * t
    return Offset(
        x = uuu * p0.x + 3f * uu * t * p1.x + 3f * u * tt * p2.x + ttt * p3.x,
        y = uuu * p0.y + 3f * uu * t * p1.y + 3f * u * tt * p2.y + ttt * p3.y,
    )
}

internal fun lerpColor(start: Color, end: Color, fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (end.red - start.red) * f,
        green = start.green + (end.green - start.green) * f,
        blue = start.blue + (end.blue - start.blue) * f,
        alpha = start.alpha + (end.alpha - start.alpha) * f,
    )
}

internal fun seg(t: Float, start: Float, end: Float): Float =
    ((t - start) / (end - start)).coerceIn(0f, 1f)

internal fun lerp(a: Float, b: Float, f: Float): Float = a + (b - a) * f

internal fun easeOutCubic(x: Float): Float {
    val inv = 1f - x.coerceIn(0f, 1f)
    return 1f - inv * inv * inv
}

internal fun easeInCubic(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return c * c * c
}

internal fun easeInOutCubic(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return if (c < 0.5f) 4f * c * c * c else 1f - ((-2f * c + 2f).let { it * it * it }) / 2f
}

internal fun easeInOutSine(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return -(cos(PI * c).toFloat() - 1f) / 2f
}

internal fun easeOutBack(x: Float, overshoot: Float = 1.70158f): Float {
    val c = x.coerceIn(0f, 1f)
    val c3 = overshoot + 1f
    val p = c - 1f
    return 1f + c3 * p * p * p + overshoot * p * p
}

internal fun easeOutQuad(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return 1f - (1f - c) * (1f - c)
}

internal fun easeInQuad(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return c * c
}

internal fun waveSin(tMs: Float, freq: Float, phase: Float = 0f): Float =
    sin(tMs * freq + phase)
