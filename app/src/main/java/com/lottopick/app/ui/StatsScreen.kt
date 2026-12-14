package com.lottopick.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lottopick.app.domain.Draw
import com.lottopick.app.domain.Stats
import java.util.Locale

private const val RECENT = 100

/** 통계 탭: 가장 많이 나온 번호, 회차별 연속번호 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(s: UiState, modifier: Modifier = Modifier) {
    var recentOnly by rememberSaveable { mutableStateOf(false) }
    var showAll by rememberSaveable { mutableStateOf(false) }
    var section by rememberSaveable { mutableIntStateOf(0) } // 0 = 많이 나온 번호, 1 = 연속번호

    val all = remember(s.results) { s.results.values.sortedByDescending { it.drawNo } }
    val draws = if (recentOnly) all.take(RECENT) else all
    val freq = remember(draws) { Stats.frequency(draws) }
    val runs = remember(draws) { draws.map { it to Stats.consecutiveRuns(it.numbers) } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column {
                Text("통계", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (draws.isNotEmpty()) {
                    Text(
                        "${draws.last().drawNo}회 ~ ${draws.first().drawNo}회 (${draws.size}회) · 보너스 번호 제외",
                        fontSize = 12.sp,
                        color = Color.Gray,
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !recentOnly, onClick = { recentOnly = false }, label = { Text("전체 회차") })
                FilterChip(selected = recentOnly, onClick = { recentOnly = true }, label = { Text("최근 ${RECENT}회") })
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = section == 0, onClick = { section = 0 }, label = { Text("많이 나온 번호") })
                FilterChip(selected = section == 1, onClick = { section = 1 }, label = { Text("회차별 연속번호") })
            }
        }

        if (draws.isEmpty()) {
            item { Text("당첨번호 데이터가 없어요. 추천 탭에서 새로고침해 주세요.", color = Color.Gray) }
            return@LazyColumn
        }

        if (section == 0) {
            val max = freq.first().second.coerceAtLeast(1)
            val shown = if (showAll) freq else freq.take(10)
            item {
                Text(
                    "번호 하나가 한 회차에 나올 이론 확률은 6/45 ≈ 13.3%예요. 평균 ${
                        String.format(Locale.US, "%.1f", draws.size * 6 / 45.0)
                    }회 나오는 게 정상이에요.",
                    fontSize = 12.sp,
                    color = Color.Gray,
                )
            }
            items(shown.size) { i ->
                val (n, c) = shown[i]
                FrequencyRow(rank = i + 1, number = n, count = c, max = max, total = draws.size)
            }
            item {
                TextButton(onClick = { showAll = !showAll }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (showAll) "상위 10개만 보기" else "45개 번호 모두 보기")
                }
            }
        } else {
            item { ConsecutiveSummary(runs.map { it.second }) }
            items(runs, key = { it.first.drawNo }) { (draw, r) -> ConsecutiveRow(draw, r) }
        }
    }
}

@Composable
private fun FrequencyRow(rank: Int, number: Int, count: Int, max: Int, total: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("${rank}위", fontSize = 13.sp, color = Color.Gray, modifier = Modifier.width(36.dp))
        Ball(number, size = 32)
        Box(
            Modifier
                .padding(horizontal = 10.dp)
                .weight(1f)
                .height(14.dp),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(count.toFloat() / max)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(7.dp)),
            )
        }
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.width(72.dp)) {
            Text("${count}회", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(
                String.format(Locale.US, "%.1f%%", count * 100.0 / total),
                fontSize = 11.sp,
                color = Color.Gray,
            )
        }
    }
}

@Composable
private fun ConsecutiveSummary(allRuns: List<List<List<Int>>>) {
    val total = allRuns.size
    val withRun = allRuns.count { it.isNotEmpty() }
    val longest = allRuns.flatten().maxOfOrNull { it.size } ?: 0
    // 회차별로 가장 긴 연속 묶음 길이 기준 분포 (2연속, 3연속, 4연속 이상)
    val byLength = allRuns.filter { it.isNotEmpty() }
        .groupingBy { runs -> runs.maxOf { it.size }.coerceAtMost(4) }
        .eachCount()

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "연속번호가 나온 회차: $withRun / ${total}회 (${pct1(withRun, total)})",
                fontWeight = FontWeight.Bold,
            )
            Text(
                "이론 확률 ${String.format(Locale.US, "%.1f%%", Stats.THEORY_CONSECUTIVE * 100)} · 가장 긴 연속: ${longest}개",
                fontSize = 12.sp,
                color = Color.Gray,
            )
            HorizontalDivider()
            Row(Modifier.fillMaxWidth()) {
                listOf(2 to "2연속", 3 to "3연속", 4 to "4연속 이상").forEach { (len, label) ->
                    val c = byLength[len] ?: 0
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${c}회", fontWeight = FontWeight.Bold)
                        Text("$label (${pct1(c, total)})", fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }
            Text("회차마다 가장 긴 연속 묶음을 기준으로 셌어요.", fontSize = 11.sp, color = Color.Gray)
        }
    }
}

private fun pct1(n: Int, total: Int) =
    if (total == 0) "-" else String.format(Locale.US, "%.1f%%", n * 100.0 / total)

/** 한 회차의 당첨번호. 연속번호는 진하게, 나머지는 흐리게 보여 줍니다. */
@Composable
private fun ConsecutiveRow(draw: Draw, runs: List<List<Int>>) {
    val inRun = runs.flatten().toSet()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${draw.drawNo}회", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Text(
                if (runs.isEmpty()) "연속 없음" else runs.joinToString(" · ") { it.joinToString("-") },
                fontSize = 13.sp,
                fontWeight = if (runs.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                color = if (runs.isEmpty()) Color.Gray else Color(0xFFE53935),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            draw.numbers.sorted().forEach { n ->
                Ball(n, Modifier.alpha(if (runs.isEmpty() || n in inRun) 1f else 0.3f), size = 30)
            }
        }
        HorizontalDivider(Modifier.padding(top = 6.dp))
    }
}
