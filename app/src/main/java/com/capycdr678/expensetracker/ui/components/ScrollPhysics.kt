package com.capycdr678.expensetracker.ui.components

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.math.abs

internal fun computeWeightedVelocity(
    initialVelocity: Float,
    velocityMultiplier: Float,
): Float {
    val absVel = abs(initialVelocity)
    if (absVel <= 100f || velocityMultiplier == 1f) return initialVelocity
    val ramp = ((absVel - 100f) / 600f).coerceIn(0f, 1f)
    val effectiveMultiplier = 1f + (velocityMultiplier - 1f) * ramp
    return initialVelocity * effectiveMultiplier
}

internal fun computeSettleOffset(
    visibleItemOffsets: List<Int>,
    velocity: Float,
    canScrollForward: Boolean,
    canScrollBackward: Boolean,
): Float {
    if (visibleItemOffsets.isEmpty()) return 0f
    if (velocity > 35f && !canScrollForward) return 0f
    if (velocity < -35f && !canScrollBackward) return 0f

    val targetOffset = when {
        velocity > 35f ->
            visibleItemOffsets.firstOrNull { it >= -12 } ?: visibleItemOffsets.minByOrNull { abs(it) }
        velocity < -35f ->
            visibleItemOffsets.lastOrNull { it <= 12 } ?: visibleItemOffsets.minByOrNull { abs(it) }
        else ->
            visibleItemOffsets.minByOrNull { abs(it) }
    } ?: return 0f

    val offset = targetOffset.toFloat()
    if (offset > 0f && !canScrollForward) return 0f
    if (offset < 0f && !canScrollBackward) return 0f
    return offset
}

private fun computeSettleOffsetFromItems(
    visibleItems: List<LazyListItemInfo>,
    velocity: Float,
    canScrollForward: Boolean,
    canScrollBackward: Boolean,
): Float {
    if (visibleItems.isEmpty()) return 0f
    if (velocity > 35f && !canScrollForward) return 0f
    if (velocity < -35f && !canScrollBackward) return 0f

    var targetOffset: Int? = null
    when {
        velocity > 35f -> {
            for (item in visibleItems) {
                if (item.offset >= -12) {
                    targetOffset = item.offset
                    break
                }
            }
        }
        velocity < -35f -> {
            for (i in visibleItems.lastIndex downTo 0) {
                val offset = visibleItems[i].offset
                if (offset <= 12) {
                    targetOffset = offset
                    break
                }
            }
        }
    }
    if (targetOffset == null) {
        var bestAbs = Int.MAX_VALUE
        for (item in visibleItems) {
            val a = abs(item.offset)
            if (a < bestAbs) {
                bestAbs = a
                targetOffset = item.offset
            }
        }
    }
    val offset = (targetOffset ?: return 0f).toFloat()
    if (offset > 0f && !canScrollForward) return 0f
    if (offset < 0f && !canScrollBackward) return 0f
    return offset
}

class InertialWheelFlingBehavior(
    private val lazyListState: LazyListState? = null,
    frictionMultiplier: Float = 0.56f,
    private val velocityMultiplier: Float = 1.15f,
    private val snapAfterDecay: Boolean = false,
    private val handoffVelocityPx: Float = 160f,
) : FlingBehavior {

    private val decaySpec = exponentialDecay<Float>(
        frictionMultiplier = frictionMultiplier,
        absVelocityThreshold = 12f,
    )

    private val settleSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        var velocityLeft = initialVelocity
        val weightedVelocity = computeWeightedVelocity(initialVelocity, velocityMultiplier)
        var hitBoundary = false

        if (abs(weightedVelocity) > 25f) {
            var lastValue = 0f
            AnimationState(
                initialValue = 0f,
                initialVelocity = weightedVelocity,
            ).animateDecay(decaySpec) {
                val delta = value - lastValue
                lastValue = value
                val consumed = scrollBy(delta)
                velocityLeft = velocity
                if (abs(delta - consumed) > 0.5f) {
                    hitBoundary = true
                    cancelAnimation()
                    return@animateDecay
                }
                if (snapAfterDecay && lazyListState != null && abs(velocity) < handoffVelocityPx) {
                    cancelAnimation()
                }
            }
        }

        val maxAbsInitial = abs(initialVelocity)
        val clampedVelocityLeft = velocityLeft.coerceIn(-maxAbsInitial, maxAbsInitial)

        if (snapAfterDecay && lazyListState != null) {
            if (hitBoundary) {
                return clampedVelocityLeft
            }
            val settleDelta = computeSettleOffsetFromItems(
                visibleItems = lazyListState.layoutInfo.visibleItemsInfo,
                velocity = clampedVelocityLeft,
                canScrollForward = lazyListState.canScrollForward,
                canScrollBackward = lazyListState.canScrollBackward,
            )
            if (abs(settleDelta) > 0.5f) {
                var lastValue = 0f
                val initialSettleVelocity = if ((settleDelta > 0f && clampedVelocityLeft > 0f) ||
                    (settleDelta < 0f && clampedVelocityLeft < 0f)
                ) {
                    clampedVelocityLeft.coerceIn(-450f, 450f)
                } else {
                    0f
                }
                AnimationState(
                    initialValue = 0f,
                    initialVelocity = initialSettleVelocity,
                ).animateTo(
                    targetValue = settleDelta,
                    animationSpec = settleSpring,
                ) {
                    val delta = value - lastValue
                    lastValue = value
                    val consumed = scrollBy(delta)
                    if (abs(delta - consumed) > 0.5f) {
                        cancelAnimation()
                    }
                }
                return 0f
            }
            return if ((clampedVelocityLeft > 35f && !lazyListState.canScrollForward) ||
                (clampedVelocityLeft < -35f && !lazyListState.canScrollBackward)
            ) {
                clampedVelocityLeft
            } else {
                0f
            }
        }

        return clampedVelocityLeft
    }
}

@Composable
fun rememberInertialWheelFlingBehavior(
    lazyListState: LazyListState,
    frictionMultiplier: Float = 0.52f,
    velocityMultiplier: Float = 1.18f,
): FlingBehavior = remember(lazyListState, frictionMultiplier, velocityMultiplier) {
    InertialWheelFlingBehavior(
        lazyListState = lazyListState,
        frictionMultiplier = frictionMultiplier,
        velocityMultiplier = velocityMultiplier,
        snapAfterDecay = true,
    )
}

@Composable
fun rememberWeightedFlingBehavior(
    frictionMultiplier: Float = 0.62f,
    velocityMultiplier: Float = 1.12f,
): FlingBehavior = remember(frictionMultiplier, velocityMultiplier) {
    InertialWheelFlingBehavior(
        lazyListState = null,
        frictionMultiplier = frictionMultiplier,
        velocityMultiplier = velocityMultiplier,
        snapAfterDecay = false,
    )
}
