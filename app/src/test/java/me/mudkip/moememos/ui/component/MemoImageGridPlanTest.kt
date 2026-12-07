package me.mudkip.moememos.ui.component

import org.junit.Assert.assertEquals
import org.junit.Test

class MemoImageGridPlanTest {
    @Test
    fun returnsZeroForEmptyOrNegativeCount() {
        assertEquals(0, computeMemoImageGridPlan(0, previewMode = true).visibleCount)
        assertEquals(0, computeMemoImageGridPlan(-3, previewMode = false).visibleCount)
    }

    @Test
    fun laysOutOneTwoThreeFourFiveSixImagesCleanly() {
        val one = computeMemoImageGridPlan(1, previewMode = true)
        assertEquals(MemoImageGridPlan(1, 0, 1, 16f / 10f), one)

        val two = computeMemoImageGridPlan(2, previewMode = true)
        assertEquals(MemoImageGridPlan(2, 0, 2, 1.15f), two)

        val three = computeMemoImageGridPlan(3, previewMode = true)
        assertEquals(MemoImageGridPlan(3, 0, 3, 1f), three)

        val four = computeMemoImageGridPlan(4, previewMode = true)
        assertEquals(MemoImageGridPlan(4, 0, 2, 1f), four)

        val five = computeMemoImageGridPlan(5, previewMode = true)
        assertEquals(MemoImageGridPlan(5, 0, 3, 1f), five)

        val six = computeMemoImageGridPlan(6, previewMode = true)
        assertEquals(MemoImageGridPlan(6, 0, 3, 1f), six)
    }

    @Test
    fun capsPreviewAtSixWithOverflowBadgeCount() {
        val seven = computeMemoImageGridPlan(7, previewMode = true)
        assertEquals(MemoImageGridPlan(6, 1, 3, 1f), seven)

        val twelve = computeMemoImageGridPlan(12, previewMode = true)
        assertEquals(MemoImageGridPlan(6, 6, 3, 1f), twelve)

        val hundred = computeMemoImageGridPlan(100, previewMode = true)
        assertEquals(MemoImageGridPlan(6, 94, 3, 1f), hundred)
    }

    @Test
    fun showsAllImagesInDetailModeWithoutCap() {
        val twelveDetail = computeMemoImageGridPlan(12, previewMode = false)
        assertEquals(MemoImageGridPlan(12, 0, 3, 1f), twelveDetail)

        val fourDetail = computeMemoImageGridPlan(4, previewMode = false)
        assertEquals(MemoImageGridPlan(4, 0, 2, 1f), fourDetail)
    }
}
