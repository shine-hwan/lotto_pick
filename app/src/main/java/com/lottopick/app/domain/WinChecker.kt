package com.lottopick.app.domain

/**
 * 로또 6/45 등수 기준
 * 1등: 6개 일치 / 2등: 5개 + 보너스 / 3등: 5개 / 4등: 4개 / 5등: 3개
 */
object WinChecker {

    fun rank(matchCount: Int, bonusMatched: Boolean): Int = when {
        matchCount == 6 -> 1
        matchCount == 5 && bonusMatched -> 2
        matchCount == 5 -> 3
        matchCount == 4 -> 4
        matchCount == 3 -> 5
        else -> 0
    }

    fun checkSet(set: List<Int>, draw: Draw): SetResult {
        val matched = set.filter { it in draw.numbers }.sorted()
        val bonus = draw.bonusNo in set
        return SetResult(matched, bonus, rank(matched.size, bonus))
    }

    fun check(rec: Recommendation, draw: Draw, checkedAt: String): DrawCheck {
        require(rec.targetDraw == draw.drawNo) { "회차가 다릅니다." }
        return DrawCheck(
            winning = draw.numbers.sorted(),
            bonus = draw.bonusNo,
            sets = rec.sets.map { set -> checkSet(set.map { it.number }, draw) },
            checkedAt = checkedAt,
        )
    }
}
