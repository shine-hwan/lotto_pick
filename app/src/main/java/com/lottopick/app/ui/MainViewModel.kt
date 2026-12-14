package com.lottopick.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lottopick.app.data.LottoRepository
import com.lottopick.app.data.RecommendationStore
import com.lottopick.app.domain.Draw
import com.lottopick.app.domain.DrawSchedule
import com.lottopick.app.domain.Recommendation
import com.lottopick.app.domain.Recommender
import com.lottopick.app.domain.WinChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class UiState(
    val loading: Boolean = true,
    val latestDraw: Draw? = null,
    val targetDraw: Int = 0,
    val current: Recommendation? = null,
    /** 지난 추천들 */
    val history: List<Recommendation> = emptyList(),
    /** 이번 주를 포함한 모든 추천 (최신 회차가 먼저) */
    val records: List<Recommendation> = emptyList(),
    /** 회차 번호 → 당첨 결과 (지난 추천과 맞춰 보기용) */
    val results: Map<Int, Draw> = emptyMap(),
    val message: String? = null,
    /** 가장 최근에 결과가 나온 추천 (지난주 추천 결과 카드) */
    val lastResult: Recommendation? = null,
    /** 방금 새 데이터로 처음 확인된 결과 (알림 창으로 한 번 보여 줌) */
    val newResult: Recommendation? = null,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = LottoRepository(app)
    private val store = RecommendationStore(app)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    init {
        viewModelScope.launch {
            // 1) 저장된 데이터로 먼저 화면을 보여 주고
            publish(repo.loadLocal(), message = null)
            // 2) 온라인에서 갱신
            refresh()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val draws = runCatching { repo.refresh() }
            if (draws.isSuccess) {
                publish(draws.getOrThrow(), message = null)
            } else {
                publish(
                    repo.loadLocal(),
                    message = "온라인 갱신에 실패해 저장된 데이터를 보여 드려요. (${draws.exceptionOrNull()?.message})",
                )
            }
        }
    }

    fun dismissNewResult() {
        _state.update { it.copy(newResult = null) }
    }

    /** 이번 주 추천이 없고 데이터가 최신이면 한 번만 만들어 저장합니다. */
    private suspend fun publish(draws: List<Draw>, message: String?) {
        val latest = draws.lastOrNull()
        var target = DrawSchedule.upcomingDraw()
        if (latest != null && latest.drawNo >= target) target = latest.drawNo + 1

        var recs = store.loadAll()

        // 결과가 나온 지난 추천은 당첨 여부와 등수를 확인해 저장
        val byDraw = draws.associateBy { it.drawNo }
        val now = ZonedDateTime.now(DrawSchedule.KST).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        val newlyChecked = recs.mapNotNull { rec ->
            val draw = byDraw[rec.targetDraw]
            if (rec.check == null && draw != null) rec.copy(check = WinChecker.check(rec, draw, now)) else null
        }
        if (newlyChecked.isNotEmpty()) {
            store.update(newlyChecked)
            recs = store.loadAll()
        }

        var current = recs.firstOrNull { it.targetDraw == target }
        var note = message

        if (current == null) {
            when {
                latest == null ->
                    note = note ?: "당첨번호 데이터가 없어요. 인터넷에 연결한 뒤 새로고침해 주세요."
                latest != null && latest.drawNo == target - 1 -> {
                    val rec = Recommendation(
                        targetDraw = target,
                        basedOnDraw = latest.drawNo,
                        createdAt = ZonedDateTime.now(DrawSchedule.KST)
                            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                        sets = Recommender.recommend(draws),
                    )
                    current = store.saveIfAbsent(rec)
                    recs = store.loadAll()
                }
                else ->
                    note = note ?: "${target - 1}회 결과가 아직 반영되지 않아 ${target}회 추천을 만들 수 없어요. 잠시 후 새로고침해 주세요."
            }
        }

        _state.value = UiState(
            loading = false,
            latestDraw = latest,
            targetDraw = target,
            current = current,
            history = recs.filter { it.targetDraw != target },
            records = recs.sortedByDescending { it.targetDraw },
            results = draws.associateBy { it.drawNo },
            message = note,
            lastResult = recs.filter { it.check != null }.maxByOrNull { it.targetDraw },
            newResult = newlyChecked.maxByOrNull { it.targetDraw } ?: _state.value.newResult,
        )
    }
}
