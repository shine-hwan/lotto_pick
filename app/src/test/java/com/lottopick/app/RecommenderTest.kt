package com.lottopick.app

import com.lottopick.app.domain.Draw
import com.lottopick.app.domain.DrawSchedule
import com.lottopick.app.domain.Recommender
import com.lottopick.app.domain.Stats
import com.lottopick.app.domain.Tier
import com.lottopick.app.domain.WinChecker
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZonedDateTime

class RecommenderTest {

    @Test
    fun threeSetsOfSixDistinctNumbers_twoPerTier() {
        val draws = (1..200).map { n ->
            val nums = (0 until 6).map { ((n * 7 + it * 11) % 45) + 1 }.distinct()
            Draw(n, (nums + (1..45).filter { it !in nums }).take(6), 1, "2020-01-01")
        }
        val sets = Recommender.recommend(draws)
        assertEquals(3, sets.size)
        sets.forEach { set ->
            assertEquals(6, set.map { it.number }.toSet().size)
            Tier.entries.forEach { t -> assertEquals(2, set.count { it.tier == t }) }
        }
        assertEquals(18, sets.flatten().map { it.number }.toSet().size)
    }

    @Test
    fun upcomingDraw() {
        fun at(s: String) = ZonedDateTime.of(LocalDateTime.parse(s), DrawSchedule.KST)
        assertEquals(1255, DrawSchedule.upcomingDraw(at("2026-12-13T23:00")))
        assertEquals(1255, DrawSchedule.upcomingDraw(at("2026-12-19T20:34")))
        assertEquals(1256, DrawSchedule.upcomingDraw(at("2026-12-19T20:36")))
        assertEquals(1254, DrawSchedule.upcomingDraw(at("2026-12-12T09:00")))
    }

    @Test
    fun winRanks() {
        val draw = Draw(1255, listOf(3, 10, 13, 17, 30, 37), 42, "2026-12-19")
        fun r(vararg n: Int) = WinChecker.checkSet(n.toList(), draw).rank
        assertEquals(1, r(3, 10, 13, 17, 30, 37))
        assertEquals(2, r(3, 10, 13, 17, 30, 42))
        assertEquals(3, r(3, 10, 13, 17, 30, 1))
        assertEquals(4, r(3, 10, 13, 17, 1, 2))
        assertEquals(5, r(3, 10, 13, 1, 2, 4))
        assertEquals(0, r(3, 10, 42, 1, 2, 4)) // 2개 + 보너스는 낙첨
    }

    @Test
    fun consecutiveRuns() {
        assertEquals(listOf(listOf(3, 4, 5), listOf(20, 21)), Stats.consecutiveRuns(listOf(21, 3, 40, 5, 20, 4)))
        assertEquals(emptyList<List<Int>>(), Stats.consecutiveRuns(listOf(1, 3, 5, 7, 9, 11)))
        assertEquals(listOf(listOf(44, 45)), Stats.consecutiveRuns(listOf(1, 10, 20, 30, 44, 45)))
    }
}
