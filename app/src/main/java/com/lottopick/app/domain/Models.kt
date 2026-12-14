package com.lottopick.app.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 한 회차의 추첨 결과. smok95/lotto JSON 형식과 같은 필드 이름을 씁니다. */
@Serializable
data class Draw(
    @SerialName("draw_no") val drawNo: Int,
    val numbers: List<Int>,
    @SerialName("bonus_no") val bonusNo: Int,
    val date: String,
)

enum class Tier(val label: String) { HIGH("상"), MID("중"), LOW("하") }

/** 추천 세트 안의 번호 하나와, 계산에 쓴 근거. */
@Serializable
data class PickedNumber(
    val number: Int,
    val tier: Tier,
    /** 1회부터 기준 회차까지 당첨번호(보너스 제외)로 나온 횟수 */
    val count: Int,
    /** 기준 회차 이후 몇 회째 안 나왔는지 (0 = 기준 회차에 나옴) */
    val absent: Int,
)

@Serializable
data class Recommendation(
    /** 이 추천이 겨냥한 회차 (다음 추첨 회차) */
    val targetDraw: Int,
    /** 계산에 쓴 마지막 회차 */
    val basedOnDraw: Int,
    /** 만든 시각 (ISO-8601, 한국 시간) */
    val createdAt: String,
    val sets: List<List<PickedNumber>>,
    /** 해당 회차 결과가 나온 뒤 저장되는 당첨 확인 결과 (결과 전에는 null) */
    val check: DrawCheck? = null,
)

/** 세트 하나의 당첨 확인 결과 */
@Serializable
data class SetResult(
    val matched: List<Int>,
    val bonusMatched: Boolean,
    /** 1~5등, 0 = 낙첨 */
    val rank: Int,
) {
    val label: String get() = if (rank == 0) "낙첨" else "${rank}등"
}

/** 한 회차 추천 전체의 당첨 확인 결과 */
@Serializable
data class DrawCheck(
    val winning: List<Int>,
    val bonus: Int,
    val sets: List<SetResult>,
    /** 확인한 시각 (ISO-8601, 한국 시간) */
    val checkedAt: String,
) {
    /** 가장 좋은 등수 (0 = 전부 낙첨) */
    val bestRank: Int get() = sets.map { it.rank }.filter { it > 0 }.minOrNull() ?: 0
}
