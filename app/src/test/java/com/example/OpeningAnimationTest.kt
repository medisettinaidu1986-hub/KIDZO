package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.ui.screens.HERO_BUS_ANCHOR_X
import com.example.ui.screens.HERO_BUS_ANCHOR_Y
import com.example.ui.screens.HERO_BUS_FRONT_TIRE_X
import com.example.ui.screens.HERO_BUS_FRONT_TIRE_Y
import com.example.ui.screens.HERO_BUS_HEIGHT_NORM
import com.example.ui.screens.HERO_BUS_REAR_TIRE_X
import com.example.ui.screens.HERO_BUS_REAR_TIRE_Y
import com.example.ui.screens.HERO_BUS_WIDTH_NORM
import com.example.ui.screens.HERO_ROAD_STOP_INDEX
import com.example.ui.screens.HERO_ROAD_WAYPOINTS
import com.example.ui.screens.HERO_SCENE_ASPECT
import com.example.ui.screens.HeroRoadSpline
import com.example.ui.screens.OpeningAnimationOverlay
import com.example.ui.theme.KidzoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OpeningAnimationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `tap skips animation immediately on small screen`() {
        var finished = false
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            KidzoTheme {
                Box(modifier = Modifier.size(width = 320.dp, height = 568.dp)) {
                    OpeningAnimationOverlay(onFinished = { finished = true })
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(300L)
        assertFalse("Animation should still be running at 300ms", finished)
        composeRule.onNodeWithTag("opening_animation_overlay")
            .assertIsDisplayed()
            .performClick()

        assertTrue("Tapping overlay should skip and call onFinished immediately", finished)
    }

    @Test
    fun `completes smoothly in 3 seconds on small phone`() {
        var finished = false
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            KidzoTheme {
                Box(modifier = Modifier.size(width = 320.dp, height = 568.dp)) {
                    OpeningAnimationOverlay(onFinished = { finished = true })
                }
            }
        }

        // 0..1.2s arrival, 1.2..2.0s boarding stop, 2.0..2.8s slow departure
        listOf(100L, 1150L, 450L, 900L).forEach { delta ->
            composeRule.mainClock.advanceTimeBy(delta)
            composeRule.onNodeWithTag("opening_animation_overlay").assertIsDisplayed()
        }
        assertFalse("Should not finish before 3 seconds", finished)

        // Advance past 3000ms fade-out
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()
        assertTrue("Animation should finish after 3 seconds", finished)
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun `completes smoothly in 3 seconds on large tablet landscape`() {
        var finished = false
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            KidzoTheme {
                Box(modifier = Modifier.size(width = 1280.dp, height = 800.dp)) {
                    OpeningAnimationOverlay(onFinished = { finished = true })
                }
            }
        }

        listOf(200L, 1100L, 700L, 700L).forEach { delta ->
            composeRule.mainClock.advanceTimeBy(delta)
            composeRule.onNodeWithTag("opening_animation_overlay").assertIsDisplayed()
        }
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()
        assertTrue("Landscape tablet animation should finish cleanly", finished)
    }

    @Test
    fun `hero road spline stops at exact header position with smooth scale and gentle tilt`() {
        val spline = HeroRoadSpline()
        val expectedStop = HERO_ROAD_WAYPOINTS[HERO_ROAD_STOP_INDEX]

        // Arrival ends exactly on the header image stop spot (scale 1, extraTilt 0)
        val arriveEnd = spline.sampleArrival(1f)
        assertEquals(expectedStop.normX, arriveEnd.normX, 0.0005f)
        assertEquals(expectedStop.normY, arriveEnd.normY, 0.0005f)
        assertEquals(1.0f, arriveEnd.scale, 0.001f)
        assertEquals(0.0f, arriveEnd.extraTiltDeg, 0.01f)

        // Departure starts smoothly at the exact same spot with no jump
        val departStart = spline.sampleDeparture(0f)
        assertEquals(arriveEnd.normX, departStart.normX, 0.0005f)
        assertEquals(arriveEnd.normY, departStart.normY, 0.0005f)
        assertEquals(1.0f, departStart.scale, 0.001f)

        // Scale must grow gently & monotonically without zooming, tilt stays subtle
        var prevScale = 0f
        var prevTilt = spline.sampleArrival(0f).extraTiltDeg
        for (i in 0..50) {
            val pose = spline.sampleArrival(i / 50f)
            assertTrue("Arrival scale must increase smoothly (at $i: ${pose.scale} vs $prevScale)", pose.scale >= prevScale - 0.002f)
            assertTrue("Arrival tilt must stay gentle (${pose.extraTiltDeg})", pose.extraTiltDeg in -4f..4f)
            assertTrue("Arrival tilt must not jump", abs(pose.extraTiltDeg - prevTilt) < 1.5f)
            prevScale = pose.scale
            prevTilt = pose.extraTiltDeg
        }
        for (i in 0..50) {
            val pose = spline.sampleDeparture(i / 50f)
            assertTrue("Departure scale must not zoom aggressively (${pose.scale})", pose.scale in 1.0f..1.15f)
            assertTrue("Departure tilt must stay gentle (${pose.extraTiltDeg})", pose.extraTiltDeg in -4f..2f)
            // Verify tire contact math stays valid and finite across the full exit
            val rad = Math.toRadians(pose.extraTiltDeg.toDouble())
            val frontX = pose.normX + ((HERO_BUS_FRONT_TIRE_X - HERO_BUS_ANCHOR_X) * HERO_BUS_WIDTH_NORM * pose.scale * cos(rad) -
                (HERO_BUS_FRONT_TIRE_Y - HERO_BUS_ANCHOR_Y) * HERO_BUS_HEIGHT_NORM * pose.scale * sin(rad) / HERO_SCENE_ASPECT).toFloat()
            val rearX = pose.normX + ((HERO_BUS_REAR_TIRE_X - HERO_BUS_ANCHOR_X) * HERO_BUS_WIDTH_NORM * pose.scale * cos(rad) -
                (HERO_BUS_REAR_TIRE_Y - HERO_BUS_ANCHOR_Y) * HERO_BUS_HEIGHT_NORM * pose.scale * sin(rad) / HERO_SCENE_ASPECT).toFloat()
            assertTrue("Tire coordinates must stay finite and ordered front < rear", frontX.isFinite() && rearX.isFinite() && frontX < rearX)
        }
    }
}
