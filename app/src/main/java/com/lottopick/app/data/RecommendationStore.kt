package com.lottopick.app.data

import android.content.Context
import com.lottopick.app.domain.Recommendation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/** 회차별 추천번호를 기기에 저장합니다. 회차당 하나만 저장됩니다. */
class RecommendationStore(context: Context) {

    private val file = File(context.filesDir, "recommendations.json")
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun loadAll(): List<Recommendation> = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext emptyList()
        runCatching { json.decodeFromString<List<Recommendation>>(file.readText()) }
            .getOrDefault(emptyList())
            .sortedByDescending { it.targetDraw }
    }

    /** 같은 회차 추천이 이미 있으면 저장하지 않고 기존 것을 돌려줍니다. */
    suspend fun saveIfAbsent(rec: Recommendation): Recommendation = withContext(Dispatchers.IO) {
        val all = loadAll()
        all.firstOrNull { it.targetDraw == rec.targetDraw }?.let { return@withContext it }
        write(listOf(rec) + all)
        rec
    }

    /** 같은 회차의 추천을 새 내용(예: 당첨 확인 결과)으로 바꿔 저장합니다. */
    suspend fun update(changed: List<Recommendation>) = withContext(Dispatchers.IO) {
        if (changed.isEmpty()) return@withContext
        val byDraw = changed.associateBy { it.targetDraw }
        write(loadAll().map { byDraw[it.targetDraw] ?: it })
    }

    private fun write(list: List<Recommendation>) {
        val tmp = File(file.parentFile, "recommendations.json.tmp")
        tmp.writeText(json.encodeToString(list))
        tmp.renameTo(file)
    }
}
