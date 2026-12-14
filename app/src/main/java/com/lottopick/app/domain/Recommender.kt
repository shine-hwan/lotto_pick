package com.lottopick.app.domain

/**
 * 추천 규칙
 * 1. 1회부터 최신 회차까지 각 번호가 당첨번호(보너스 제외)로 나온 횟수를 셉니다.
 * 2. 횟수가 많은 순서로 정렬해 상(1~15위), 중(16~30위), 하(31~45위)로 나눕니다.
 *    횟수가 같으면 작은 번호가 앞에 옵니다.
 * 3. 각 구간에서 마지막으로 나온 지 가장 오래된 번호 순으로 줄을 세웁니다.
 *    (마지막 출현 회차가 같으면 작은 번호가 앞에 옵니다.)
 * 4. 1세트 = 각 구간의 1·2번째, 2세트 = 3·4번째, 3세트 = 5·6번째 번호.
 */
object Recommender {

    const val SETS = 3
    private const val PER_TIER = 2

    fun recommend(draws: List<Draw>): List<List<PickedNumber>> {
        require(draws.isNotEmpty()) { "당첨번호 데이터가 없습니다." }
        val latest = draws.maxOf { it.drawNo }

        val count = IntArray(46)
        val lastSeen = IntArray(46) // 0 = 한 번도 안 나옴
        for (d in draws.sortedBy { it.drawNo }) {
            for (n in d.numbers) {
                count[n]++
                lastSeen[n] = d.drawNo
            }
        }

        val byFrequency = (1..45).sortedWith(compareBy<Int>({ -count[it] }, { it }))
        val tiers = listOf(
            Tier.HIGH to byFrequency.subList(0, 15),
            Tier.MID to byFrequency.subList(15, 30),
            Tier.LOW to byFrequency.subList(30, 45),
        )

        val ordered = tiers.map { (tier, nums) ->
            tier to nums.sortedWith(compareBy<Int>({ lastSeen[it] }, { it }))
        }

        return (0 until SETS).map { setIndex ->
            ordered.flatMap { (tier, nums) ->
                nums.subList(setIndex * PER_TIER, setIndex * PER_TIER + PER_TIER).map { n ->
                    PickedNumber(n, tier, count[n], latest - lastSeen[n])
                }
            }.sortedBy { it.number }
        }
    }
}
