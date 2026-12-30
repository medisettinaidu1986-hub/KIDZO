package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import com.example.ui.screens.opening.OPENING_TOTAL_DURATION_MS
import com.example.ui.screens.opening.OpeningPalette
import com.example.ui.screens.opening.drawRunningChild
import com.example.ui.screens.opening.easeInOutCubic
import com.example.ui.screens.opening.easeInOutSine
import com.example.ui.screens.opening.easeOutCubic
import com.example.ui.screens.opening.lerp
import com.example.ui.screens.opening.seg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// Exact pixel dimensions of img_kidzo_hero.jpg / img_kidzo_opening_bg.jpg and img_kidzo_opening_bus.png
internal const val HERO_SCENE_WIDTH = 1376f
internal const val HERO_SCENE_HEIGHT = 768f
internal const val HERO_SCENE_ASPECT = HERO_SCENE_WIDTH / HERO_SCENE_HEIGHT

internal const val HERO_BUS_WIDTH_NORM = 409f / HERO_SCENE_WIDTH
internal const val HERO_BUS_HEIGHT_NORM = 229f / HERO_SCENE_HEIGHT

// Wheel-contact midpoint inside img_kidzo_opening_bus.png (derived directly from front & rear tire bottoms)
internal const val HERO_BUS_ANCHOR_X = 0.6155f
internal const val HERO_BUS_ANCHOR_Y = 0.9127f

// Exact front and rear tire bottoms inside img_kidzo_opening_bus.png
internal const val HERO_BUS_FRONT_TIRE_X = 0.3973f
internal const val HERO_BUS_FRONT_TIRE_Y = 0.9956f
internal const val HERO_BUS_REAR_TIRE_X = 0.8337f
internal const val HERO_BUS_REAR_TIRE_Y = 0.8297f

// Exact door glass rectangle inside the 1376x768 scene when the bus is stopped
private const val DOOR_LEFT_NORM = 766f / HERO_SCENE_WIDTH
private const val DOOR_TOP_NORM = 414f / HERO_SCENE_HEIGHT
private const val DOOR_RIGHT_NORM = 809f / HERO_SCENE_WIDTH
private const val DOOR_BOTTOM_NORM = 529f / HERO_SCENE_HEIGHT
private const val DOOR_CENTER_X_NORM = (DOOR_LEFT_NORM + DOOR_RIGHT_NORM) * 0.5f

// Exact colors sampled from the top and bottom edges of img_kidzo_opening_bg.jpg
private val SceneSkyTop = Color(0xFFD2F1FD)
private val SceneSkyEdge = Color(0xFFBCEAFC)
private val SceneMeadowLeft = Color(0xFF9CD9F0)
private val SceneMeadowMid = Color(0xFF6FB77F)
private val SceneMeadowRight = Color(0xFF489273)
private val SceneMeadowBottom = Color(0xFF468C6E)

internal data class HeroRoadPose(
    val normX: Float,
    val normY: Float,
    val scale: Float,
    val extraTiltDeg: Float,
)

/**
 * Exact waypoints measured directly from the painted sky-blue road curve in img_kidzo_opening_bg.jpg.
 * Index 5 is the pixel-exact stopping position of the bus in img_kidzo_hero.jpg (scale = 1, tilt = 0).
 */
internal val HERO_ROAD_WAYPOINTS: List<HeroRoadPose> = listOf(
    HeroRoadPose(normX = 0.6490f, normY = 0.5000f, scale = 0.14f, extraTiltDeg = 2.0f),
    HeroRoadPose(normX = 0.7550f, normY = 0.5240f, scale = 0.22f, extraTiltDeg = 1.5f),
    HeroRoadPose(normX = 0.8180f, normY = 0.5780f, scale = 0.32f, extraTiltDeg = 0.5f),
    HeroRoadPose(normX = 0.7680f, normY = 0.6520f, scale = 0.50f, extraTiltDeg = 0.0f),
    HeroRoadPose(normX = 0.6740f, normY = 0.6970f, scale = 0.78f, extraTiltDeg = 0.0f),
    HeroRoadPose(normX = 0.58848f, normY = 0.73307f, scale = 1.00f, extraTiltDeg = 0.0f),
    HeroRoadPose(normX = 0.4500f, normY = 0.7850f, scale = 1.04f, extraTiltDeg = -1.5f),
    HeroRoadPose(normX = 0.3000f, normY = 0.8550f, scale = 1.08f, extraTiltDeg = -2.5f),
    HeroRoadPose(normX = 0.1450f, normY = 0.9250f, scale = 1.12f, extraTiltDeg = -3.0f),
)

internal const val HERO_ROAD_STOP_INDEX = 5

internal class HeroRoadSpline(
    private val waypoints: List<HeroRoadPose> = HERO_ROAD_WAYPOINTS,
    private val stopIndex: Int = HERO_ROAD_STOP_INDEX,
) {
    private val arrivalSamples: Array<HeroRoadPose>
    private val arrivalArcs: FloatArray
    private val arrivalTotalLen: Float

    private val departSamples: Array<HeroRoadPose>
    private val departArcs: FloatArray
    private val departTotalLen: Float

    init {
        val arrive = buildArcTable(0, stopIndex)
        arrivalSamples = arrive.first
        arrivalArcs = arrive.second
        arrivalTotalLen = arrive.third

        val depart = buildArcTable(stopIndex, waypoints.lastIndex)
        departSamples = depart.first
        departArcs = depart.second
        departTotalLen = depart.third
    }

    val stopPose: HeroRoadPose get() = waypoints[stopIndex]

    fun sampleArrival(fraction: Float): HeroRoadPose =
        sampleTable(arrivalSamples, arrivalArcs, arrivalTotalLen, fraction)

    fun sampleDeparture(fraction: Float): HeroRoadPose =
        sampleTable(departSamples, departArcs, departTotalLen, fraction)

    private fun buildArcTable(startIdx: Int, endIdx: Int): Triple<Array<HeroRoadPose>, FloatArray, Float> {
        val stepsPerSeg = 24
        val segCount = endIdx - startIdx
        val total = segCount * stepsPerSeg
        val poses = Array(total + 1) { waypoints[startIdx] }
        val arcs = FloatArray(total + 1)
        for (i in 0..total) {
            val segIdx = (startIdx + i / stepsPerSeg).coerceAtMost(endIdx - 1)
            val localT = if (i == total) 1f else (i % stepsPerSeg).toFloat() / stepsPerSeg
            val p0 = waypoints[(segIdx - 1).coerceAtLeast(0)]
            val p1 = waypoints[segIdx]
            val p2 = waypoints[(segIdx + 1).coerceAtMost(waypoints.lastIndex)]
            val p3 = waypoints[(segIdx + 2).coerceAtMost(waypoints.lastIndex)]
            val pose = HeroRoadPose(
                normX = catmullRom(p0.normX, p1.normX, p2.normX, p3.normX, localT),
                normY = catmullRom(p0.normY, p1.normY, p2.normY, p3.normY, localT),
                scale = catmullRom(p0.scale, p1.scale, p2.scale, p3.scale, localT),
                extraTiltDeg = catmullRom(p0.extraTiltDeg, p1.extraTiltDeg, p2.extraTiltDeg, p3.extraTiltDeg, localT),
            )
            poses[i] = pose
            if (i > 0) {
                val dx = (pose.normX - poses[i - 1].normX) * HERO_SCENE_ASPECT
                val dy = pose.normY - poses[i - 1].normY
                arcs[i] = arcs[i - 1] + sqrt(dx * dx + dy * dy)
            }
        }
        return Triple(poses, arcs, arcs[total].coerceAtLeast(1e-4f))
    }

    private fun sampleTable(
        samples: Array<HeroRoadPose>,
        arcs: FloatArray,
        totalLen: Float,
        fraction: Float,
    ): HeroRoadPose {
        val target = fraction.coerceIn(0f, 1f) * totalLen
        var lo = 0
        var hi = arcs.lastIndex
        while (lo < hi - 1) {
            val mid = (lo + hi) ushr 1
            if (arcs[mid] <= target) lo = mid else hi = mid
        }
        val span = (arcs[hi] - arcs[lo]).coerceAtLeast(1e-5f)
        val f = ((target - arcs[lo]) / span).coerceIn(0f, 1f)
        val a = samples[lo]
        val b = samples[hi]
        return HeroRoadPose(
            normX = lerp(a.normX, b.normX, f),
            normY = lerp(a.normY, b.normY, f),
            scale = lerp(a.scale, b.scale, f),
            extraTiltDeg = lerp(a.extraTiltDeg, b.extraTiltDeg, f),
        )
    }

    private fun catmullRom(p0: Float, p1: Float, p2: Float, p3: Float, t: Float): Float {
        val t2 = t * t
        val t3 = t2 * t
        return 0.5f * ((2f * p1) + (-p0 + p2) * t + (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 + (-p0 + 3f * p1 - 3f * p2 + p3) * t3)
    }
}

@Composable
fun OpeningAnimationOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val timelineMs = remember { Animatable(0f) }
    val interactionSource = remember { MutableInteractionSource() }
    val roadSpline = remember { HeroRoadSpline() }

    var bgBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var busBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(Unit) {
        if (!isPreview) {
            val loaded = withContext(Dispatchers.IO) {
                val bgOpts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
                val busOpts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
                val bg = BitmapFactory.decodeResource(context.resources, R.drawable.img_kidzo_opening_bg, bgOpts)
                    ?.asImageBitmap()
                val bus = BitmapFactory.decodeResource(context.resources, R.drawable.img_kidzo_opening_bus, busOpts)
                    ?.asImageBitmap()
                bg to bus
            }
            bgBitmap = loaded.first
            busBitmap = loaded.second
        }
    }

    LaunchedEffect(Unit) {
        timelineMs.animateTo(
            targetValue = OPENING_TOTAL_DURATION_MS.toFloat(),
            animationSpec = tween(durationMillis = OPENING_TOTAL_DURATION_MS, easing = LinearEasing),
        )
        onFinished()
    }

    val t = timelineMs.value

    // Smooth fade into the existing first screen during the final 0.45s
    val fadeProgress = easeInOutCubic(seg(t, 2550f, OPENING_TOTAL_DURATION_MS.toFloat()))
    val overlayAlpha = (1f - fadeProgress).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha }
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to SceneSkyTop,
                        0.46f to SceneSkyEdge,
                        0.56f to SceneMeadowMid,
                        1.0f to SceneMeadowBottom,
                    ),
                ),
            )
            .testTag("opening_animation_overlay")
            .semantics {
                contentDescription = "Kidzo opening animation. Tap to skip."
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onFinished,
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasW = size.width
            val canvasH = size.height

            // Fit the exact 1376x768 header image cleanly across every screen size without cropping the road
            val scaleToFit = minOf(canvasW / HERO_SCENE_WIDTH, canvasH / HERO_SCENE_HEIGHT)
            val sceneW = HERO_SCENE_WIDTH * scaleToFit
            val sceneH = HERO_SCENE_HEIGHT * scaleToFit
            val sceneLeft = (canvasW - sceneW) * 0.5f
            val sceneTop = (canvasH - sceneH) * 0.5f

            // Seamless horizontal meadow blend immediately beneath the scene on tall portrait phones
            if (sceneTop + sceneH < canvasH) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(SceneMeadowLeft, SceneMeadowMid, SceneMeadowRight),
                        startX = sceneLeft,
                        endX = sceneLeft + sceneW,
                    ),
                    topLeft = Offset(0f, sceneTop + sceneH - 1f),
                    size = Size(canvasW, 24f),
                    alpha = 0.55f,
                )
            }

            // 1. Exact bus-free scene from img_kidzo_hero.jpg (same road, hills, trees, houses, sun & clouds)
            val sceneBg = bgBitmap
            if (sceneBg != null) {
                drawImage(
                    image = sceneBg,
                    dstOffset = IntOffset(sceneLeft.roundToInt(), sceneTop.roundToInt()),
                    dstSize = IntSize(sceneW.roundToInt(), sceneH.roundToInt()),
                )
            }

            clipRect(sceneLeft, sceneTop, sceneLeft + sceneW, sceneTop + sceneH) {
                // 2. Smooth 3-second bus timeline along the exact painted road curve
                val pose = when {
                    t < 1200f -> roadSpline.sampleArrival(easeOutCubic(seg(t, 0f, 1200f)))
                    t < 2000f -> roadSpline.stopPose
                    else -> roadSpline.sampleDeparture(easeInOutSine(seg(t, 2000f, OPENING_TOTAL_DURATION_MS.toFloat())))
                }

                val busDrawW = HERO_BUS_WIDTH_NORM * sceneW * pose.scale
                val busDrawH = HERO_BUS_HEIGHT_NORM * sceneH * pose.scale
                val anchorScreenX = sceneLeft + pose.normX * sceneW
                val anchorScreenY = sceneTop + pose.normY * sceneH

                val busLeft = anchorScreenX - HERO_BUS_ANCHOR_X * busDrawW
                val busTop = anchorScreenY - HERO_BUS_ANCHOR_Y * busDrawH

                // Exact yellow school bus cropped from img_kidzo_hero.jpg
                val busImg = busBitmap
                if (busImg != null) {
                    rotate(degrees = pose.extraTiltDeg, pivot = Offset(anchorScreenX, anchorScreenY)) {
                        drawImage(
                            image = busImg,
                            dstOffset = IntOffset(busLeft.roundToInt(), busTop.roundToInt()),
                            dstSize = IntSize(busDrawW.roundToInt().coerceAtLeast(1), busDrawH.roundToInt().coerceAtLeast(1)),
                        )
                    }
                }

                // 3. Door open/close & two children with school bags walking in (1.2s -> 2.0s)
                if (t in 1180f..2040f) {
                    val doorOpen = when {
                        t < 1310f -> easeOutCubic(seg(t, 1180f, 1310f))
                        t < 1860f -> 1f
                        else -> 1f - easeOutCubic(seg(t, 1860f, 2020f))
                    }
                    drawDoorOpeningOverlay(sceneLeft, sceneTop, sceneW, sceneH, doorOpen)

                    val childUnit = (sceneH / 340f).coerceIn(0.42f, 2.20f)
                    val doorCenterX = sceneLeft + DOOR_CENTER_X_NORM * sceneW
                    val footRoadY = sceneTop + 0.736f * sceneH

                    // Child 1: boy in green shirt with coral backpack
                    if (t in 1200f..1700f) {
                        val walk = seg(t, 1200f, 1580f)
                        val stepIn = seg(t, 1540f, 1690f)
                        val cx = lerp(doorCenterX + 0.068f * sceneW, doorCenterX, easeOutCubic(walk))
                        val hop = abs(sin(walk * PI.toFloat() * 3f)) * 3.5f * childUnit
                        val climb = easeOutCubic(stepIn) * 16f * childUnit
                        val alpha = 1f - seg(t, 1580f, 1690f)
                        drawRunningChild(
                            centerX = cx,
                            footY = footRoadY - hop - climb,
                            u = childUnit,
                            runCycle = walk * 14f,
                            shirt = OpeningPalette.BoyShirt,
                            bag = OpeningPalette.BoyBag,
                            hair = OpeningPalette.HairBrown,
                            skin = OpeningPalette.SkinLight,
                            isGirl = false,
                            hasPigtails = false,
                            alpha = alpha,
                        )
                    }

                    // Child 2: girl in pink shirt with blue backpack & pigtails
                    if (t in 1400f..1910f) {
                        val walk = seg(t, 1400f, 1790f)
                        val stepIn = seg(t, 1750f, 1900f)
                        val cx = lerp(doorCenterX + 0.074f * sceneW, doorCenterX, easeOutCubic(walk))
                        val hop = abs(sin(walk * PI.toFloat() * 3f)) * 3.5f * childUnit
                        val climb = easeOutCubic(stepIn) * 16f * childUnit
                        val alpha = 1f - seg(t, 1790f, 1900f)
                        drawRunningChild(
                            centerX = cx,
                            footY = footRoadY + 2f * childUnit - hop - climb,
                            u = childUnit,
                            runCycle = walk * 14f,
                            shirt = OpeningPalette.Girl1Shirt,
                            bag = OpeningPalette.Girl1Bag,
                            hair = OpeningPalette.HairAuburn,
                            skin = OpeningPalette.SkinLight,
                            isGirl = true,
                            hasPigtails = true,
                            alpha = alpha,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean bi-fold door animation aligned directly over the twin glass door panels
 * of the exact yellow bus image during the boarding pause.
 */
private fun DrawScope.drawDoorOpeningOverlay(
    sceneLeft: Float,
    sceneTop: Float,
    sceneW: Float,
    sceneH: Float,
    doorOpen: Float,
) {
    if (doorOpen <= 0.02f) return
    val left = sceneLeft + DOOR_LEFT_NORM * sceneW
    val top = sceneTop + DOOR_TOP_NORM * sceneH
    val width = (DOOR_RIGHT_NORM - DOOR_LEFT_NORM) * sceneW
    val height = (DOOR_BOTTOM_NORM - DOOR_TOP_NORM) * sceneH
    val radius = CornerRadius(width * 0.14f, width * 0.14f)

    // Warm darkened doorway interior
    drawRoundRect(
        color = OpeningPalette.BusInterior.copy(alpha = 0.92f * doorOpen),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = radius,
    )
    // Soft warm interior step light
    drawRoundRect(
        color = Color(0xFFFFEAB0).copy(alpha = 0.24f * doorOpen),
        topLeft = Offset(left + width * 0.10f, top + height * 0.06f),
        size = Size(width * 0.80f, height * 0.88f),
        cornerRadius = radius,
    )
    // Narrow folded door leaves flanking the open doorway
    val leafW = (width * 0.44f) * (1f - doorOpen * 0.80f)
    if (leafW > 1f) {
        drawRoundRect(OpeningPalette.BusYellow, Offset(left, top), Size(leafW, height), radius)
        drawRoundRect(OpeningPalette.BusYellow, Offset(left + width - leafW, top), Size(leafW, height), radius)
    }
}
