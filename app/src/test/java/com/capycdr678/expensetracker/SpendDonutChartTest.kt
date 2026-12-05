package com.capycdr678.expensetracker

import androidx.compose.ui.graphics.Color
import com.capycdr678.expensetracker.ui.components.DonutSlice
import com.capycdr678.expensetracker.ui.components.DonutTapResult
import com.capycdr678.expensetracker.ui.components.computeDonutSliceArcs
import com.capycdr678.expensetracker.ui.components.hitTestDonutTap
import com.capycdr678.expensetracker.ui.components.pickDistinctSliceColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpendDonutChartTest {

    private fun slice(id: Int, amount: Double): DonutSlice =
        DonutSlice(
            id = id,
            label = "Slice $id",
            amount = amount,
            percentage = 0f,
            expenseCount = 1,
            color = Color.Blue,
        )

    @Test
    fun singleSliceCoversFullCircle() {
        val arcs = computeDonutSliceArcs(listOf(slice(1, 500.0)))
        assertEquals(1, arcs.size)
        assertEquals(0f, arcs[0].startFromTopDeg, 0.001f)
        assertEquals(360f, arcs[0].sweepDeg, 0.001f)
    }

    @Test
    fun multipleSlicesEnforceMinSweepAndNonOverlappingGaps() {
        val slices = listOf(
            slice(1, 999.0),
            slice(2, 1.0),
        )
        val arcs = computeDonutSliceArcs(slices, gapDeg = 3f, minSweepDeg = 6f)
        assertEquals(2, arcs.size)
        assertTrue(arcs[1].sweepDeg >= 5.99f)
        assertTrue(arcs[0].startFromTopDeg + arcs[0].sweepDeg < arcs[1].startFromTopDeg)
        val totalSpan = arcs[1].startFromTopDeg + arcs[1].sweepDeg + 3f
        assertEquals(360f, totalSpan, 0.01f)
    }

    @Test
    fun hitTestDetectsCenterSlicesAndOutsideAccurately() {
        val arcs = computeDonutSliceArcs(
            listOf(
                slice(10, 50.0),
                slice(20, 50.0),
            ),
            gapDeg = 2f,
        )
        assertEquals(
            DonutTapResult.Center,
            hitTestDonutTap(dx = 5f, dy = -5f, innerTapRadius = 40f, outerTapRadius = 100f, arcs = arcs),
        )
        assertEquals(
            DonutTapResult.Outside,
            hitTestDonutTap(dx = 120f, dy = 0f, innerTapRadius = 40f, outerTapRadius = 100f, arcs = arcs),
        )
        assertEquals(
            DonutTapResult.Slice(10),
            hitTestDonutTap(dx = 70f, dy = 0f, innerTapRadius = 40f, outerTapRadius = 100f, arcs = arcs),
        )
        assertEquals(
            DonutTapResult.Slice(20),
            hitTestDonutTap(dx = -70f, dy = 0f, innerTapRadius = 40f, outerTapRadius = 100f, arcs = arcs),
        )
    }

    @Test
    fun pickDistinctSliceColorAvoidsCollisions() {
        val used = HashSet<Color>()
        val first = pickDistinctSliceColor(Color.Gray, used, index = 0, isDark = false)
        val second = pickDistinctSliceColor(Color.Gray, used, index = 1, isDark = false)
        assertEquals(Color.Gray, first)
        assertNotEquals(first, second)
    }

    @Test
    fun emptyProducesNoArcsZeroWeightsGetEqualSweepsAndCenterTapReturnsCenter() {
        assertTrue(computeDonutSliceArcs(emptyList()).isEmpty())
        val zeroArcs = computeDonutSliceArcs(listOf(slice(1, 0.0), slice(2, -5.0)), gapDeg = 2f)
        assertEquals(2, zeroArcs.size)
        assertEquals(zeroArcs[0].sweepDeg, zeroArcs[1].sweepDeg, 0.001f)
        assertEquals(178f, zeroArcs[0].sweepDeg, 0.01f)
        assertEquals(
            DonutTapResult.Center,
            hitTestDonutTap(dx = 0f, dy = 0f, innerTapRadius = 30f, outerTapRadius = 90f, arcs = emptyList()),
        )
        assertEquals(
            DonutTapResult.Outside,
            hitTestDonutTap(dx = 60f, dy = 0f, innerTapRadius = 30f, outerTapRadius = 90f, arcs = emptyList()),
        )
    }
}
