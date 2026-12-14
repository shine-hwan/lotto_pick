package com.lottopick.app.domain

/** 당첨번호 통계 계산 (보너스 번호 제외) */
object Stats {

    /** 번호별 출현 횟수. 많이 나온 순, 같으면 작은 번호 먼저. */
    fun frequency(draws: List<Draw>): List<Pair<Int, Int>> {
        val count = IntArray(46)
        draws.forEach { d -> d.numbers.forEach { count[it]++ } }
        return (1..45).map { it to count[it] }
            .sortedWith(compareBy<Pair<Int, Int>>({ -it.second }, { it.first }))
    }

    /**
     * 연속번호 묶음. 예) [3, 4, 5, 20, 21, 40] → [[3, 4, 5], [20, 21]]
     * 2개 이상 이어진 번호만 묶음으로 돌려줍니다.
     */
    fun consecutiveRuns(numbers: List<Int>): List<List<Int>> {
        val sorted = numbers.sorted()
        val runs = mutableListOf<List<Int>>()
        var current = mutableListOf<Int>()
        for (n in sorted) {
            if (current.isNotEmpty() && n == current.last() + 1) {
                current.add(n)
            } else {
                if (current.size >= 2) runs.add(current)
                current = mutableListOf(n)
            }
        }
        if (current.size >= 2) runs.add(current)
        return runs
    }

    /** 무작위 6개 번호에 연속번호가 하나 이상 있을 이론 확률: 1 - C(40,6)/C(45,6) */
    const val THEORY_CONSECUTIVE = 1 - 3_838_380.0 / 8_145_060.0
}
