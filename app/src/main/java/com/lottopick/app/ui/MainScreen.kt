package com.lottopick.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lottopick.app.domain.PickedNumber
import com.lottopick.app.domain.Recommendation
import com.lottopick.app.domain.SetResult

@Composable
fun MainScreen(vm: MainViewModel = viewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()

    s.newResult?.let { rec -> NewResultDialog(rec, onDismiss = vm::dismissNewResult) }

    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Header(s, onRefresh = vm::refresh) }

            s.lastResult?.let { rec -> item { LastResultCard(rec) } }

            s.message?.let { msg ->
                item {
                    Text(msg, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                }
            }

            s.current?.let { rec ->
                item {
                    Column {
                    Text(
                        "${rec.targetDraw}회 추천번호",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "${rec.basedOnDraw}회까지 기준 · ${rec.createdAt.take(16).replace('T', ' ')} 생성 · 이번 주는 이 번호로 고정돼요",
                        fontSize = 12.sp,
                        color = Color.Gray,
                    )
                    }
                }
                items(rec.sets.size) { i -> RecommendationSet(i + 1, rec.sets[i]) }
            }

            if (s.history.isNotEmpty()) {
                item {
                    Text(
                        "지난 추천",
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                items(s.history, key = { it.targetDraw }) { rec -> HistoryItem(rec) }
            }

            item {
                Text(
                    "상·중·하는 1회부터 누적 출현 횟수 순위(15개씩), 각 구간에서 가장 오래 안 나온 번호를 2개씩 골라요. " +
                        "1세트는 구간별 1·2번째, 2세트는 3·4번째, 3세트는 5·6번째 번호예요. " +
                        "추첨은 매번 독립적이라 이 규칙이 당첨 확률을 높이지는 않아요.",
                    fontSize = 12.sp,
                    color = Color.Gray,
                )
            }
        }
    }
}

@Composable
private fun Header(s: UiState, onRefresh: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("로또픽", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            val latest = s.latestDraw
            Text(
                if (latest != null) "최신 ${latest.drawNo}회 (${latest.date.take(10)})" else "데이터 없음",
                fontSize = 13.sp,
                color = Color.Gray,
            )
            latest?.let { Spacer(Modifier.height(6.dp)); BallRow(it.numbers, bonus = it.bonusNo) }
        }
        if (s.loading) {
            CircularProgressIndicator(Modifier.size(28.dp))
        } else {
            Button(onClick = onRefresh) { Text("새로고침") }
        }
    }
}

@Composable
private fun RecommendationSet(index: Int, set: List<PickedNumber>, result: SetResult? = null) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${index}세트", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                result?.let { RankBadge(it) }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                set.forEach { p ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val hit = result == null || p.number in result.matched
                        Ball(p.number, Modifier.alpha(if (hit) 1f else 0.3f))
                        Text(p.tier.label, fontSize = 11.sp, color = Color.Gray)
                        Text("${p.absent}회", fontSize = 10.sp, color = Color.Gray)
                    }
                }
            }
            result?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    "${it.matched.size}개 일치${if (it.bonusMatched) " + 보너스" else ""}",
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun RankBadge(r: SetResult) {
    val bg = if (r.rank == 0) Color(0xFFBDBDBD) else Color(0xFFE53935)
    Box(
        Modifier.background(bg, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        Text(r.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

/** 가장 최근에 결과가 나온 추천의 당첨 확인 요약 */
@Composable
private fun LastResultCard(rec: Recommendation) {
    val check = rec.check ?: return
    val best = check.bestRank
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (best > 0) Color(0xFFFFEBEE) else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${rec.targetDraw}회 추천 결과", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            BallRow(check.winning, bonus = check.bonus)
            check.sets.forEachIndexed { i, r ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${i + 1}세트 · ${r.matched.size}개 일치${if (r.bonusMatched) " + 보너스" else ""}",
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f),
                    )
                    RankBadge(r)
                }
            }
            Text(
                if (best > 0) "최고 ${best}등 당첨이에요!" else "아쉽게도 이번에는 모두 낙첨이에요.",
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun NewResultDialog(rec: Recommendation, onDismiss: () -> Unit) {
    val check = rec.check ?: return
    val best = check.bestRank
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("확인") } },
        title = { Text(if (best > 0) "${rec.targetDraw}회 ${best}등 당첨!" else "${rec.targetDraw}회 결과") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BallRow(check.winning, bonus = check.bonus)
                check.sets.forEachIndexed { i, r ->
                    Text("${i + 1}세트: ${r.matched.size}개 일치${if (r.bonusMatched) " + 보너스" else ""} → ${r.label}")
                }
            }
        },
    )
}

@Composable
private fun HistoryItem(rec: Recommendation) {
    val check = rec.check
    val best = check?.bestRank ?: 0
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            when {
                check == null -> "${rec.targetDraw}회 — 결과 대기 중"
                best > 0 -> "${rec.targetDraw}회 — 최고 ${best}등"
                else -> "${rec.targetDraw}회 — 낙첨"
            },
            fontWeight = FontWeight.SemiBold,
        )
        check?.let { BallRow(it.winning, bonus = it.bonus) }
        rec.sets.forEachIndexed { i, set -> RecommendationSet(i + 1, set, check?.sets?.getOrNull(i)) }
    }
}

@Composable
private fun BallRow(numbers: List<Int>, bonus: Int?) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        numbers.sorted().forEach { Ball(it, size = 30) }
        bonus?.let {
            Text("+", color = Color.Gray)
            Ball(it, size = 30)
        }
    }
}

@Composable
private fun Ball(n: Int, modifier: Modifier = Modifier, size: Int = 40) {
    Box(
        modifier = modifier.size(size.dp).background(ballColor(n), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text("$n", color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size * 0.4).sp)
    }
}

/** 동행복권 공 색상 구간: 1~10 노랑, 11~20 파랑, 21~30 빨강, 31~40 회색, 41~45 초록 */
private fun ballColor(n: Int) = when (n) {
    in 1..10 -> Color(0xFFFBC400)
    in 11..20 -> Color(0xFF69C8F2)
    in 21..30 -> Color(0xFFFF7272)
    in 31..40 -> Color(0xFFAAAAAA)
    else -> Color(0xFFB0D840)
}
