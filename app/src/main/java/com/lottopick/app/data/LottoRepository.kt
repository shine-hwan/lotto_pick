package com.lottopick.app.data

import android.content.Context
import com.lottopick.app.domain.Draw
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * 당첨번호를 온라인에서 받아 기기에 저장합니다.
 * 출처: https://github.com/smok95/lotto (동행복권 결과를 JSON으로 공개하는 저장소)
 */
class LottoRepository(context: Context) {

    private val file = File(context.filesDir, "draws.json")
    private val json = Json { ignoreUnknownKeys = true }

    /** 기기에 저장된 당첨번호 (없으면 빈 목록) */
    suspend fun loadLocal(): List<Draw> = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext emptyList()
        runCatching { json.decodeFromString<List<Draw>>(file.readText()) }
            .getOrDefault(emptyList())
            .sortedBy { it.drawNo }
    }

    /**
     * 온라인에서 새 회차를 받아 저장하고 전체 목록을 돌려줍니다.
     * 처음이면 전체를, 이후에는 빠진 회차만 받습니다.
     */
    suspend fun refresh(): List<Draw> = withContext(Dispatchers.IO) {
        val local = loadLocal()
        val localLatest = local.lastOrNull()?.drawNo ?: 0

        val merged: List<Draw> = if (localLatest == 0) {
            json.decodeFromString<List<Draw>>(get("$BASE/all.json"))
        } else {
            val latest = json.decodeFromString<Draw>(get("$BASE/latest.json"))
            val missing = latest.drawNo - localLatest
            when {
                missing <= 0 -> local
                missing > 20 -> json.decodeFromString<List<Draw>>(get("$BASE/all.json"))
                else -> {
                    val added = ((localLatest + 1) until latest.drawNo).map { n ->
                        json.decodeFromString<Draw>(get("$BASE/$n.json"))
                    } + latest
                    local + added
                }
            }
        }

        val clean = merged
            .filter { d -> d.numbers.size == 6 && d.numbers.all { it in 1..45 } }
            .distinctBy { it.drawNo }
            .sortedBy { it.drawNo }

        if (clean.size != local.size) {
            val tmp = File(file.parentFile, "draws.json.tmp")
            tmp.writeText(json.encodeToString(clean))
            tmp.renameTo(file)
        }
        clean
    }

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 20_000
        conn.setRequestProperty("Cache-Control", "no-cache")
        try {
            val code = conn.responseCode
            if (code != 200) error("서버 응답 오류 ($code)")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val BASE = "https://smok95.github.io/lotto/results"
    }
}
