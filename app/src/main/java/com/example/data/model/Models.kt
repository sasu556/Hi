package com.example.data.model

enum class AppDestination(val route: String) {
    FATWA("fatwa"),
    LIBRARY("library"),
    REFERENCES("references"),
    SAVED("saved"),
}

enum class FatwaCategory(val labelAr: String, val promptHint: String) {
    ALL("الكل", ""),
    WORSHIP("عبادات", "الطهارة والصلاة والزكاة والصيام والحج"),
    TRANSACTIONS("معاملات", "البيوع والديون والوكالة والمشاركات والمعاملات المعاصرة"),
    FAMILY("أسرة", "النكاح والطلاق والعدة والنفقة والحضانة والمواريث"),
    USUL("أصول وقواعد", "أصول الفقه المالكي وقواعد الترجيح والمقاصد"),
    ETHICS("آداب ونوازل", "الآداب الشرعية والنوازل العامة"),
}

enum class AnswerMode(val labelAr: String) {
    CONCISE("موجز"),
    DETAILED("تفصيلي"),
}

enum class RulingStrength(val labelAr: String) {
    MASHHUR("المشهور"),
    RAJIH("الراجح"),
    AMAL("ما جرى به العمل"),
    KHILAF("فيه خلاف"),
    GENERAL("معتمد عام"),
    ;

    companion object {
        fun fromRaw(value: String): RulingStrength {
            val normalized = value.trim()
            return when {
                "جرى" in normalized || "العمل" in normalized -> AMAL
                "مشهور" in normalized -> MASHHUR
                "راجح" in normalized || "أظهر" in normalized || "معتمد" in normalized -> RAJIH
                "خلاف" in normalized || "تردد" in normalized || "أقوال" in normalized -> KHILAF
                else -> GENERAL
            }
        }
    }
}

data class FatwaCitation(
    val bookTitle: String,
    val author: String,
    val chapterNote: String,
)

data class FatwaRecord(
    val id: Long = 0L,
    val question: String,
    val categoryLabel: String,
    val referenceContext: String? = null,
    val answerMode: AnswerMode = AnswerMode.DETAILED,
    val title: String,
    val rulingSummary: String,
    val rulingStrengthLabel: String,
    val rulingStrength: RulingStrength,
    val evidenceAndUsul: String,
    val detailedExplanation: String,
    val internalKhilaf: String,
    val citations: List<FatwaCitation>,
    val disclaimer: String,
    val followUpQuestions: List<String>,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun toShareableText(): String = buildString {
        appendLine("【$title】")
        appendLine("السؤال: $question")
        if (!referenceContext.isNullOrBlank()) {
            appendLine("السياق المرجعي: $referenceContext")
        }
        appendLine()
        appendLine("خلاصة الحكم ($rulingStrengthLabel):")
        appendLine(rulingSummary)
        appendLine()
        if (evidenceAndUsul.isNotBlank()) {
            appendLine("الأدلة والتأصيل المذهبي:")
            appendLine(evidenceAndUsul)
            appendLine()
        }
        if (detailedExplanation.isNotBlank()) {
            appendLine("التفصيل والضوابط:")
            appendLine(detailedExplanation)
            appendLine()
        }
        if (internalKhilaf.isNotBlank()) {
            appendLine("الخلاف المعتبر داخل المذهب:")
            appendLine(internalKhilaf)
            appendLine()
        }
        if (citations.isNotEmpty()) {
            appendLine("المراجع والمصادر المعتمدة:")
            citations.forEach { citation ->
                appendLine("- ${citation.bookTitle} (${citation.author}) — ${citation.chapterNote}")
            }
            appendLine()
        }
        appendLine("تنبيه فقهي: $disclaimer")
        append("— الموطأ الذكي")
    }
}

enum class MalikiBookTier(val labelAr: String) {
    ALL("الكل"),
    FOUNDATIONS("الأصول والأمهات"),
    MUKHTASARS("المتون والمختصرات"),
    COMMENTARIES("الشروح المعتمدة"),
    FATAWA_USUL("النوازل وأصول الفقه"),
}

data class BookChapter(
    val id: String,
    val title: String,
    val summary: String,
    val keyRulings: List<String>,
    val suggestedQuestion: String,
)

data class MalikiBook(
    val id: String,
    val title: String,
    val author: String,
    val eraHijri: String,
    val tier: MalikiBookTier,
    val authorityRank: String,
    val description: String,
    val methodologyNote: String,
    val chapters: List<BookChapter>,
)

enum class GlossaryCategory(val labelAr: String) {
    ALL("الكل"),
    TARJIH("الترجيح والفتوى"),
    USUL("أصول المذهب"),
    BOOK_SYMBOLS("رموز واصطلاحات الكتب"),
}

data class GlossaryTerm(
    val id: String,
    val term: String,
    val category: GlossaryCategory,
    val shortDefinition: String,
    val detailedDefinition: String,
    val example: String,
    val sourceBook: String,
    val suggestedQuestion: String,
)

data class AuthorityLevel(
    val rank: Int,
    val title: String,
    val subtitle: String,
    val explanation: String,
    val keyRule: String,
)

data class QuickQuestionSuggestion(
    val label: String,
    val question: String,
    val category: FatwaCategory,
)
