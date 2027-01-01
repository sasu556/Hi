package com.example.data.local

import com.example.data.model.AnswerMode
import com.example.data.model.FatwaCitation
import com.example.data.model.FatwaRecord
import com.example.data.model.RulingStrength
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class FatwaRepository(private val fatwaDao: FatwaDao) {

    fun observeAll(): Flow<List<FatwaRecord>> =
        fatwaDao.observeAll().map { entities -> entities.map { it.toModel() } }

    fun observeFavorites(): Flow<List<FatwaRecord>> =
        fatwaDao.observeFavorites().map { entities -> entities.map { it.toModel() } }

    fun observeById(id: Long): Flow<FatwaRecord?> =
        fatwaDao.observeById(id).map { it?.toModel() }

    suspend fun save(record: FatwaRecord): Long = fatwaDao.insert(record.toEntity())

    suspend fun setFavorite(id: Long, isFavorite: Boolean) {
        fatwaDao.updateFavorite(id, isFavorite)
    }

    suspend fun deleteById(id: Long) {
        fatwaDao.deleteById(id)
    }

    suspend fun clearNonFavorites() {
        fatwaDao.deleteNonFavorites()
    }

    suspend fun clearAll() {
        fatwaDao.deleteAll()
    }

    private fun FatwaEntity.toModel(): FatwaRecord = FatwaRecord(
        id = id,
        question = question,
        categoryLabel = categoryLabel,
        referenceContext = referenceContext,
        answerMode = if (answerMode == AnswerMode.CONCISE.name) AnswerMode.CONCISE else AnswerMode.DETAILED,
        title = title,
        rulingSummary = rulingSummary,
        rulingStrengthLabel = rulingStrengthLabel,
        rulingStrength = RulingStrength.fromRaw(rulingStrengthLabel),
        evidenceAndUsul = evidenceAndUsul,
        detailedExplanation = detailedExplanation,
        internalKhilaf = internalKhilaf,
        citations = parseCitations(citationsJson),
        disclaimer = disclaimer,
        followUpQuestions = parseStringList(followUpQuestionsJson),
        isFavorite = isFavorite,
        createdAt = createdAt,
    )

    private fun FatwaRecord.toEntity(): FatwaEntity = FatwaEntity(
        id = id,
        question = question,
        categoryLabel = categoryLabel,
        referenceContext = referenceContext,
        answerMode = answerMode.name,
        title = title,
        rulingSummary = rulingSummary,
        rulingStrengthLabel = rulingStrengthLabel,
        evidenceAndUsul = evidenceAndUsul,
        detailedExplanation = detailedExplanation,
        internalKhilaf = internalKhilaf,
        citationsJson = encodeCitations(citations),
        disclaimer = disclaimer,
        followUpQuestionsJson = encodeStringList(followUpQuestions),
        isFavorite = isFavorite,
        createdAt = createdAt,
    )

    private fun encodeCitations(citations: List<FatwaCitation>): String {
        val array = JSONArray()
        citations.forEach { item ->
            array.put(
                JSONObject()
                    .put("bookTitle", item.bookTitle)
                    .put("author", item.author)
                    .put("chapterNote", item.chapterNote),
            )
        }
        return array.toString()
    }

    private fun parseCitations(raw: String): List<FatwaCitation> = try {
        val array = JSONArray(raw)
        List(array.length()) { index ->
            val obj = array.getJSONObject(index)
            FatwaCitation(
                bookTitle = obj.optString("bookTitle"),
                author = obj.optString("author"),
                chapterNote = obj.optString("chapterNote"),
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun encodeStringList(items: List<String>): String {
        val array = JSONArray()
        items.forEach { array.put(it) }
        return array.toString()
    }

    private fun parseStringList(raw: String): List<String> = try {
        val array = JSONArray(raw)
        List(array.length()) { index -> array.optString(index) }.filter { it.isNotBlank() }
    } catch (_: Exception) {
        emptyList()
    }
}
