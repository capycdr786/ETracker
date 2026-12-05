package com.capycdr678.expensetracker

import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.runtime.MonotonicFrameClock
import com.capycdr678.expensetracker.ui.components.InertialWheelFlingBehavior
import com.capycdr678.expensetracker.ui.components.computeSettleOffset
import com.capycdr678.expensetracker.ui.components.computeWeightedVelocity
import com.capycdr678.expensetracker.ui.components.formatAmountForInput
import com.capycdr678.expensetracker.ui.components.parseStrictAmount
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

@OptIn(ExperimentalCoroutinesApi::class)
class ScrollPhysicsTest {

    private class TestMonotonicFrameClock(
        private val frameStepNanos: Long = 11_111_111L,
    ) : MonotonicFrameClock {
        private var frameTimeNanos = 0L
        private val waiters = mutableListOf<(Long) -> Unit>()

        val hasWaiters: Boolean get() = waiters.isNotEmpty()

        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R =
            suspendCancellableCoroutine { cont ->
                val callback: (Long) -> Unit = { nanos ->
                    if (cont.isActive) {
                        cont.resumeWith(runCatching { onFrame(nanos) })
                    }
                }
                waiters.add(callback)
                cont.invokeOnCancellation { waiters.remove(callback) }
            }

        fun advanceFrame() {
            frameTimeNanos += frameStepNanos
            val current = waiters.toList()
            waiters.clear()
            for (cb in current) {
                cb(frameTimeNanos)
            }
        }
    }

    private class BoundedScrollScope(
        initialOffset: Float = 0f,
        private val minOffset: Float = -50_000f,
        private val maxOffset: Float = 50_000f,
    ) : ScrollScope {
        var offset: Float = initialOffset
            private set

        override fun scrollBy(pixels: Float): Float {
            val target = (offset + pixels).coerceIn(minOffset, maxOffset)
            val consumed = target - offset
            offset = target
            return consumed
        }
    }

    @Test
    fun weightedVelocityRampsSmoothlyWithoutStepJump() {
        val multiplier = 1.18f
        assertEquals(0f, computeWeightedVelocity(0f, multiplier), 0.0001f)
        assertEquals(80f, computeWeightedVelocity(80f, multiplier), 0.0001f)
        assertEquals(100f, computeWeightedVelocity(100f, multiplier), 0.0001f)
        assertEquals(-100f, computeWeightedVelocity(-100f, multiplier), 0.0001f)

        val justAbove = computeWeightedVelocity(105f, multiplier)
        assertTrue(justAbove > 105f && justAbove < 105.5f)

        assertEquals(400f * 1.09f, computeWeightedVelocity(400f, multiplier), 0.01f)

        assertEquals(700f * multiplier, computeWeightedVelocity(700f, multiplier), 0.01f)
        assertEquals(-1500f * multiplier, computeWeightedVelocity(-1500f, multiplier), 0.01f)
    }

    @Test
    fun computeSettleOffsetDoesNotBounceBackwardAtRightEdge() {
        val delta = computeSettleOffset(
            visibleItemOffsets = listOf(-45, 35),
            velocity = 250f,
            canScrollForward = false,
            canScrollBackward = true,
        )
        assertEquals(0f, delta, 0.001f)
    }

    @Test
    fun computeSettleOffsetDoesNotBounceForwardAtLeftEdge() {
        val delta = computeSettleOffset(
            visibleItemOffsets = listOf(40, 120),
            velocity = -250f,
            canScrollForward = true,
            canScrollBackward = false,
        )
        assertEquals(0f, delta, 0.001f)
    }

    @Test
    fun computeSettleOffsetSnapsInFlingDirectionMidList() {
        val forwardDelta = computeSettleOffset(
            visibleItemOffsets = listOf(-40, 32, 104),
            velocity = 120f,
            canScrollForward = true,
            canScrollBackward = true,
        )
        assertEquals(32f, forwardDelta, 0.001f)

        val backwardDelta = computeSettleOffset(
            visibleItemOffsets = listOf(-40, 32, 104),
            velocity = -120f,
            canScrollForward = true,
            canScrollBackward = true,
        )
        assertEquals(-40f, backwardDelta, 0.001f)

        val slowReleaseDelta = computeSettleOffset(
            visibleItemOffsets = listOf(-40, 22, 94),
            velocity = 10f,
            canScrollForward = true,
            canScrollBackward = true,
        )
        assertEquals(22f, slowReleaseDelta, 0.001f)

        assertEquals(0f, computeSettleOffset(emptyList(), 200f, canScrollForward = true, canScrollBackward = true), 0.001f)
    }

    @Test
    fun weightedFlingCoversMoreDistanceThanBaselineAndTerminates() = runTest(UnconfinedTestDispatcher()) {
        val weightedClock = TestMonotonicFrameClock()
        val weightedScope = BoundedScrollScope()
        val weightedBehavior = InertialWheelFlingBehavior(
            frictionMultiplier = 0.56f,
            velocityMultiplier = 1.15f,
            snapAfterDecay = false,
        )

        val weightedJob = launch(weightedClock) {
            with(weightedBehavior) {
                weightedScope.performFling(2_000f)
            }
        }
        var weightedFrames = 0
        while (!weightedJob.isCompleted && weightedFrames < 1000) {
            testScheduler.advanceUntilIdle()
            if (weightedClock.hasWaiters) {
                weightedClock.advanceFrame()
                weightedFrames++
            } else {
                break
            }
        }
        assertTrue("Weighted fling should complete cleanly", weightedJob.isCompleted)

        val baselineClock = TestMonotonicFrameClock()
        val baselineScope = BoundedScrollScope()
        val baselineBehavior = InertialWheelFlingBehavior(
            frictionMultiplier = 1.0f,
            velocityMultiplier = 1.0f,
            snapAfterDecay = false,
        )

        val baselineJob = launch(baselineClock) {
            with(baselineBehavior) {
                baselineScope.performFling(2_000f)
            }
        }
        var baselineFrames = 0
        while (!baselineJob.isCompleted && baselineFrames < 1000) {
            testScheduler.advanceUntilIdle()
            if (baselineClock.hasWaiters) {
                baselineClock.advanceFrame()
                baselineFrames++
            } else {
                break
            }
        }
        assertTrue("Baseline fling should complete cleanly", baselineJob.isCompleted)
        assertTrue(
            "Weighted flywheel (${weightedScope.offset}) should coast farther than baseline (${baselineScope.offset})",
            weightedScope.offset > baselineScope.offset * 1.4f,
        )
    }

    @Test
    fun boundaryHitNeverAmplifiesUnconsumedVelocity() = runTest(UnconfinedTestDispatcher()) {
        val clock = TestMonotonicFrameClock()
        val scope = BoundedScrollScope(initialOffset = 0f, minOffset = 0f, maxOffset = 40f)
        val behavior = InertialWheelFlingBehavior(
            frictionMultiplier = 0.52f,
            velocityMultiplier = 1.25f,
            snapAfterDecay = false,
        )

        val initialVelocity = 3_000f
        var remainingVelocity = Float.NaN
        val job = launch(clock) {
            with(behavior) {
                remainingVelocity = scope.performFling(initialVelocity)
            }
        }
        var frames = 0
        while (!job.isCompleted && frames < 100) {
            testScheduler.advanceUntilIdle()
            if (clock.hasWaiters) {
                clock.advanceFrame()
                frames++
            } else {
                break
            }
        }
        assertTrue(job.isCompleted)
        assertEquals(40f, scope.offset, 0.001f)
        assertTrue(
            "Remaining velocity ($remainingVelocity) must not exceed initial velocity ($initialVelocity)",
            abs(remainingVelocity) <= initialVelocity + 0.001f,
        )
    }

    @Test
    fun parseStrictAmountRejectsSuffixesAndNonFiniteValues() {
        assertNull(parseStrictAmount(""))
        assertNull(parseStrictAmount("   "))
        assertNull(parseStrictAmount("12d"))
        assertNull(parseStrictAmount("12f"))
        assertNull(parseStrictAmount("1e4"))
        assertNull(parseStrictAmount("-10"))
        assertNull(parseStrictAmount("NaN"))
        assertNull(parseStrictAmount("Infinity"))
        assertNull(parseStrictAmount("12.3.4"))

        assertEquals(0.0, parseStrictAmount("0")!!, 0.0001)
        assertEquals(125.5, parseStrictAmount(" 125.50 ")!!, 0.0001)
        assertEquals(0.75, parseStrictAmount(".75")!!, 0.0001)
    }

    @Test
    fun formatAmountForInputAvoidsScientificNotationAndTrailingZeros() {
        assertEquals("0", formatAmountForInput(0.0))
        assertEquals("100", formatAmountForInput(100.0))
        assertEquals("12.5", formatAmountForInput(12.50))
        assertEquals("10000000", formatAmountForInput(10_000_000.0))
        assertEquals("12345678.5", formatAmountForInput(12_345_678.5))
        assertEquals("", formatAmountForInput(Double.NaN))
        assertEquals("", formatAmountForInput(Double.POSITIVE_INFINITY))
        assertEquals(12_345_678.5, parseStrictAmount(formatAmountForInput(12_345_678.5))!!, 0.0001)
    }
}
