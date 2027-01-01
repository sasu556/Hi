package com.example.data.ai

import android.util.Log
import com.example.data.model.AnswerMode
import com.example.data.model.FatwaCategory
import com.example.data.model.FatwaCitation
import com.example.data.model.FatwaRecord
import com.example.data.model.RulingStrength
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "MalikiAiService"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val MALIKI_SYSTEM_INSTRUCTION = """
أنت باحث فقهي متخصص بدقة في المذهب المالكي فقط، ضمن تطبيق «الموطأ الذكي».
التزم بالمنهج العلمي التالي بدقة وأدب رفيع:
1. أجب باللغة العربية الفصحى الواضحة الموثقة، وفق أصول وقواعد ومعتمد المذهب المالكي دون خلطه بمذاهب أخرى إلا لبيان مسألة مراعاة الخلاف إن احتاجها المقام.
2. ميّز بدقة بين درجات القول في المذهب: «المشهور»، «الراجح»، «ما جرى به العمل»، أو «فيه خلاف معتبر».
3. لا تختلق أبداً أرقام صفحات أو أرقام مجلدات أو أرقام أحاديث غير متيقّن منها؛ اكتفِ بذكر اسم الكتاب المعتمد واسم المؤلف والباب أو الكتاب الفقهي بدقة (مثل: الموطأ للإمام مالك - كتاب الصلاة، المدونة لسحنون - كتاب الطهارة، مختصر خليل مع الشرح الكبير للدردير - باب الزكاة، الرسالة لابن أبي زيد القيرواني، مواهب الجليل للحطاب، الشرح الصغير، بداية المجتهد لابن رشد، الذخيرة للقرافي، المعيار المعرب للونشريسي، الموافقات للشاطبي).
4. اجعل «التفصيل والضوابط» واضحاً ومقسماً بنقاط أو فقرات موجزة ومرتبة تسهل قراءتها على شاشة الهاتف.
5. في حقل «internalKhilaf»، اذكر باختصار الخلاف المعتبر داخل المذهب (مثل قول ابن القاسم مقابل أشهب أو سحنون أو ما جرى به العمل في المغرب والأندلس) إن وجد، وإلا اذكر أنه لا يوجد خلاف معتبر مؤثر أو أن المعتمد مستقر.
6. في حقل «disclaimer»، اكتب تنبيهاً علمياً موجزاً ووقوراً يبيّن أن الإجابة للبحث والتفقّه العام وأن النوازل الشخصية أو القضائية أو مسائل الطلاق والمواريث المعقدة تحتاج مراجعة مفتٍ مؤهل.
7. إذا كان السؤال خارج نطاق الفقه أو غير واضح، وجّه المستخدم بلطف لصياغة سؤال فقهي محدد ضمن الحقول نفسها.
8. التزم التزاماً صارماً بمخطط JSON المطلوب دون أي نص إضافي خارجه.
"""

class MalikiAiService {

    private val fatwaSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "عنوان موجز ودقيق للمسألة الفقهية"),
            "category" to Schema.string(description = "تصنيف المسألة: عبادات أو معاملات أو أسرة أو أصول وقواعد أو آداب ونوازل"),
            "rulingStrengthLabel" to Schema.string(description = "درجة القول في المذهب: المشهور أو الراجح أو ما جرى به العمل أو فيه خلاف أو معتمد عام"),
            "rulingSummary" to Schema.string(description = "خلاصة الحكم الفقهي بصياغة واضحة ومباشرة في جملتين إلى أربع جمل"),
            "evidenceAndUsul" to Schema.string(description = "الأدلة من القرآن والسنة وعمل أهل المدينة والأصول والقواعد الفقهية المالكية"),
            "detailedExplanation" to Schema.string(description = "التفصيل والضوابط والشروط والاستثناءات مرتبة بوضوح"),
            "internalKhilaf" to Schema.string(description = "الخلاف المعتبر داخل المذهب المالكي أو بيان استقرار المعتمد"),
            "citations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "bookTitle" to Schema.string(description = "اسم الكتاب المعتمد في المذهب"),
                        "author" to Schema.string(description = "اسم المؤلف"),
                        "chapterNote" to Schema.string(description = "الكتاب أو الباب الفقهي أو موضع المسألة دون اختلاق أرقام صفحات"),
                    ),
                ),
                description = "قائمة من ٢ إلى ٤ مصادر مالكية معتمدة",
            ),
            "disclaimer" to Schema.string(description = "تنبيه فقهي موجز بالرجوع لأهل الفتوى في النوازل الخاصة"),
            "followUpQuestions" to Schema.array(
                items = Schema.string(),
                description = "سؤالان إلى ثلاثة أسئلة متابعة فقهية قصيرة ومفيدة",
            ),
        ),
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = fatwaSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = buildConfig(level),
            systemInstruction = content { text(MALIKI_SYSTEM_INSTRUCTION) },
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL throws HTTP 400).
        createModel(modelName = PRIMARY_MODEL_NAME, level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = FALLBACK_MODEL_NAME, level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun askFatwa(
        question: String,
        category: FatwaCategory,
        mode: AnswerMode,
        referenceContext: String? = null,
        previousThreadSummary: List<Pair<String, String>> = emptyList(),
        onStageChanged: (Int) -> Unit = {},
    ): FatwaRecord {
        val prompt = buildPrompt(
            question = question,
            category = category,
            mode = mode,
            referenceContext = referenceContext,
            previousThreadSummary = previousThreadSummary,
        )

        onStageChanged(1)
        val rawJson = runWithFallback { model ->
            val buffer = StringBuilder()
            var stage2Shown = false
            var stage3Shown = false
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    val len = buffer.length
                    if (!stage2Shown && len > 80) {
                        stage2Shown = true
                        onStageChanged(2)
                    } else if (!stage3Shown && len > 420) {
                        stage3Shown = true
                        onStageChanged(3)
                    }
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("EMPTY_RESPONSE")
        }

        return parseFatwaJson(
            rawJson = rawJson,
            question = question,
            fallbackCategory = category,
            mode = mode,
            referenceContext = referenceContext,
        )
    }

    private fun buildPrompt(
        question: String,
        category: FatwaCategory,
        mode: AnswerMode,
        referenceContext: String?,
        previousThreadSummary: List<Pair<String, String>>,
    ): String = buildString {
        appendLine("أجب على السؤال الفقهي التالي وفق المذهب المالكي المعتمد:")
        appendLine("السؤال: $question")
        if (category != FatwaCategory.ALL) {
            appendLine("التصنيف المحدد: ${category.labelAr} (${category.promptHint})")
        }
        if (!referenceContext.isNullOrBlank()) {
            appendLine("السياق المرجعي المختار من المستخدم: $referenceContext")
            appendLine("راعِ هذا الكتاب أو الباب أو المصطلح في التأصيل والاستشهاد.")
        }
        when (mode) {
            AnswerMode.CONCISE -> appendLine("أسلوب الإجابة: موجز وعملي يركز على الخلاصة والضوابط الأساسية دون إطالة مفرطة.")
            AnswerMode.DETAILED -> appendLine("أسلوب الإجابة: تفصيلي بحثي يشرح التأصيل المذهبي والضوابط والخلاف المعتبر ومواضع المسألة في الكتب المعتمدة.")
        }
        if (previousThreadSummary.isNotEmpty()) {
            appendLine()
            appendLine("سياق الأسئلة السابقة في نفس الجلسة (لربط الإجابة بالمسألة عند المتابعة):")
            previousThreadSummary.takeLast(3).forEachIndexed { idx, (prevQ, prevSummary) ->
                appendLine("${idx + 1}. سؤال سابق: $prevQ")
                appendLine("   خلاصة الحكم السابق: $prevSummary")
            }
        }
    }

    private fun parseFatwaJson(
        rawJson: String,
        question: String,
        fallbackCategory: FatwaCategory,
        mode: AnswerMode,
        referenceContext: String?,
    ): FatwaRecord {
        val json = JSONObject(rawJson)
        val citationsArray = json.optJSONArray("citations")
        val citations = if (citationsArray != null) {
            List(citationsArray.length()) { index ->
                val item = citationsArray.optJSONObject(index)
                if (item != null) {
                    FatwaCitation(
                        bookTitle = item.optString("bookTitle").ifBlank { "مرجع مالكي معتمد" },
                        author = item.optString("author"),
                        chapterNote = item.optString("chapterNote"),
                    )
                } else {
                    null
                }
            }.filterNotNull()
        } else {
            emptyList()
        }

        val followUpsArray = json.optJSONArray("followUpQuestions")
        val followUps = if (followUpsArray != null) {
            List(followUpsArray.length()) { index ->
                followUpsArray.optString(index)
            }.filter { it.isNotBlank() }
        } else {
            emptyList()
        }

        val rulingStrengthLabel = json.optString("rulingStrengthLabel").ifBlank { "معتمد عام" }
        val categoryLabel = json.optString("category").ifBlank {
            if (fallbackCategory == FatwaCategory.ALL) "مسألة فقهية" else fallbackCategory.labelAr
        }

        return FatwaRecord(
            question = question.trim(),
            categoryLabel = categoryLabel,
            referenceContext = referenceContext,
            answerMode = mode,
            title = json.optString("title").ifBlank { "جواب فقهي في المذهب المالكي" },
            rulingSummary = json.optString("rulingSummary").ifBlank {
                throw IllegalStateException("EMPTY_RESPONSE")
            },
            rulingStrengthLabel = rulingStrengthLabel,
            rulingStrength = RulingStrength.fromRaw(rulingStrengthLabel),
            evidenceAndUsul = json.optString("evidenceAndUsul"),
            detailedExplanation = json.optString("detailedExplanation"),
            internalKhilaf = json.optString("internalKhilaf"),
            citations = citations,
            disclaimer = json.optString("disclaimer").ifBlank {
                "هذه الإجابة للبحث والتفقّه العام في المذهب المالكي؛ أما النوازل الشخصية والقضائية فيرجع فيها إلى مفتٍ مؤهل."
            },
            followUpQuestions = followUps,
        )
    }
}
