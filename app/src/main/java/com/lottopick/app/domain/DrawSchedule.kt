package com.lottopick.app.domain

import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * 로또 6/45는 2002-12-07(토) 1회부터 매주 토요일 20:35(한국 시간)에 추첨합니다.
 * 이 시각을 기준으로 "다음에 추첨할 회차"를 계산합니다.
 */
object DrawSchedule {

    val KST: ZoneId = ZoneId.of("Asia/Seoul")
    private val FIRST_DRAW: ZonedDateTime =
        ZonedDateTime.of(LocalDate.of(2002, 12, 7), LocalTime.of(20, 35), KST)

    fun drawTime(drawNo: Int): ZonedDateTime = FIRST_DRAW.plusWeeks((drawNo - 1).toLong())

    /** now 시점에 아직 추첨하지 않은 가장 가까운 회차 */
    fun upcomingDraw(now: ZonedDateTime = ZonedDateTime.now(KST)): Int {
        if (!now.isAfter(FIRST_DRAW)) return 1
        val weeks = Duration.between(FIRST_DRAW, now).toDays() / 7
        var n = weeks.toInt() + 1
        while (!drawTime(n).isAfter(now)) n++
        return n
    }
}
