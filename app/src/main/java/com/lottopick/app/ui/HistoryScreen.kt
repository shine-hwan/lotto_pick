package com.lottopick.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lottopick.app.domain.DrawSchedule
import com.lottopick.app.domain.Recommendation
import com.lottopick.app.domain.SetResult
import java.time.format.DateTimeFormatter

/** 매주 추천번호와 당첨 여부·등수를 회차별로 보여 주는 화면 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(s: UiState, modifier: Modifier = Modifier) {
    var winsOnly by rememberSaveable { mutableStateOf(false) }
    val shown = if (winsOnly) s.records.filter { (it.check?.bestRank ?: 0) > 0 } else s.records

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("당첨 기록", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        item { SummaryCard(s.records) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !winsOnly, onClick = { winsOnly = false }, label = { Text("전체") })
                FilterChip(selected = winsOnly, onClick = { winsOnly = true }, label = { Text("당첨된 주만") })
            }
        }
        if (shown.isEmpty()) {
            item {
                Text(
                    if (winsOnly) "아직 당첨된 주가 없어요." else "아직 추천 기록이 없어요.",
                    color = Color.Gray,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        }
        items(shown, key = { it.targetDraw }) { rec -> WeekCard(rec) }
    }
}

/** 등수별 이론 확률 (한 세트 기준, 전체 8,145,060가지 조합 중 해당 등수 조합 수) */
private val THEORY = mapOf(
    1 to 1L,
    2 to 6L,
    3 to 228L,
    4 to 11_115L,
    5 to 182_780L,
)
private const val ALL_COMBOS = 8_145_060L

private fun pct(n: Long, total: Long): String =
    if (total == 0L) "-" else String.format(java.util.Locale.US, "%.2f%%", n * 100.0 / total)

/** rank가 0이면 1~5등 전체(당첨 합계)의 이론 확률 */
private fun theoryText(rank: Int): String {
    val ways = if (rank == 0) THEORY.values.sum() else THEORY.getValue(rank)
    val oneIn = ALL_COMBOS.toDouble() / ways
    val percent = ways * 100.0 / ALL_COMBOS
    val p = if (percent >= 0.01) String.format(java.util.Locale.US, "%.2f%%", percent)
    else String.format(java.util.Locale.US, "%.5f%%", percent)
    return "$p (1/${String.format(java.util.Locale.US, "%,d", Math.round(oneIn))})"
}

/** 전체 기간 요약: 추천한 주, 결과 확인한 주, 당첨된 주와 등수별 누적 확률 */
@Composable
private fun SummaryCard(records: List<Recommendation>) {
    val checked = records.mapNotNull { it.check }
    val winWeeks = checked.count { it.bestRank > 0 }
    val allSets = checked.flatMap { it.sets }
    val totalSets = allSets.size.toLong()
    val rankCounts = allSets.filter { it.rank > 0 }.groupingBy { it.rank }.eachCount()
    val winSets = rankCounts.values.sum().toLong()

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Stat("추천", "${records.size}주", Modifier.weight(1f))
                Stat("결과 확인", "${checked.size}주", Modifier.weight(1f))
                Stat("당첨", "${winWeeks}주", Modifier.weight(1f))
            }
            HorizontalDivider()
            Text("등수별 누적 확률 (결과 확인한 ${totalSets}세트 기준)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            ProbRow("등수", "당첨 세트", "누적 확률", "이론 확률", header = true)
            (1..5).forEach { rank ->
                val n = (rankCounts[rank] ?: 0).toLong()
                ProbRow("${rank}등", "$n", pct(n, totalSets), theoryText(rank))
            }
            HorizontalDivider()
            ProbRow(
                "합계",
                "$winSets",
                pct(winSets, totalSets),
                theoryText(0),
                bold = true,
            )
            Text(
                "누적 확률 = 등수별 당첨 세트 ÷ 결과 확인한 전체 세트(한 주 3세트). " +
                    "이론 확률은 아무 번호나 한 세트를 샀을 때의 확률이에요.",
                fontSize = 11.sp,
                color = Color.Gray,
            )
        }
    }
}

@Composable
private fun ProbRow(
    rank: String,
    count: String,
    actual: String,
    theory: String,
    header: Boolean = false,
    bold: Boolean = false,
) {
    val color = if (header) Color.Gray else Color.Unspecified
    val weight = if (header || bold) FontWeight.Bold else FontWeight.Normal
    val size = if (header) 11.sp else 13.sp
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(rank, Modifier.weight(0.8f), color = color, fontWeight = weight, fontSize = size)
        Text(count, Modifier.weight(1f), color = color, fontWeight = weight, fontSize = size)
        Text(actual, Modifier.weight(1.1f), color = color, fontWeight = weight, fontSize = size)
        Text(theory, Modifier.weight(2.2f), color = color, fontWeight = weight, fontSize = size)
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier, small: Boolean = false) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = if (small) 16.sp else 20.sp)
        Text(label, fontSize = 12.sp, color = Color.Gray)
    }
}

private val DATE = DateTimeFormatter.ofPattern("yyyy.MM.dd")

/** 한 회차(한 주)의 추천 3세트와 결과 */
@Composable
private fun WeekCard(rec: Recommendation) {
    val check = rec.check
    val best = check?.bestRank ?: 0
    val container = when {
        check == null -> MaterialTheme.colorScheme.surface
        best > 0 -> Color(0xFFFFEBEE)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = container),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${rec.targetDraw}회", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(
                        "${DrawSchedule.drawTime(rec.targetDraw).format(DATE)} 추첨",
                        fontSize = 12.sp,
                        color = Color.Gray,
                    )
                }
                StatusLabel(
                    when {
                        check == null -> "결과 대기 중"
                        best > 0 -> "최고 ${best}등 당첨"
                        else -> "낙첨"
                    },
                    color = when {
                        check == null -> Color(0xFF757575)
                        best > 0 -> Color(0xFFE53935)
                        else -> Color(0xFF9E9E9E)
                    },
                )
            }

            check?.let {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("당첨번호", fontSize = 12.sp, color = Color.Gray)
                    BallRow(it.winning, bonus = it.bonus)
                }
                HorizontalDivider()
            }

            rec.sets.forEachIndexed { i, set ->
                SetRow(i + 1, set.map { it.number }, check?.sets?.getOrNull(i))
            }
        }
    }
}

@Composable
private fun SetRow(index: Int, numbers: List<Int>, result: SetResult?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("${index}세트", fontSize = 13.sp, modifier = Modifier.padding(end = 8.dp))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            numbers.forEach { n ->
                val hit = result == null || n in result.matched
                Ball(n, Modifier.alpha(if (hit) 1f else 0.3f), size = 28)
            }
        }
        if (result != null) {
            Column(horizontalAlignment = Alignment.End) {
                RankBadge(result)
                Text(
                    "${result.matched.size}개${if (result.bonusMatched) "+보너스" else ""}",
                    fontSize = 11.sp,
                    color = Color.Gray,
                )
            }
        }
    }
}

@Composable
private fun StatusLabel(text: String, color: Color) {
    Text(text, color = color, fontWeight = FontWeight.Bold, fontSize = 14.sp)
}
