package com.example.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
@Immutable
data class StudyNote(
    @DocumentId val id: String = "",
    val classLevel: Int = 10,
    val subjectId: String = "science",
    val bookId: String = "",
    val bookName: String = "",
    val chapterNumber: Int = 1,
    val chapterTitle: String = "",
    val content: String = "",
    val examTip: String = "",
    val published: Boolean = true,
    val authorId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val isStarterFallback: Boolean = false,
)

@Keep
@IgnoreExtraProperties
@Immutable
data class McqQuestion(
    val question: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val explanation: String = "",
)

@Keep
@IgnoreExtraProperties
@Immutable
data class ChapterQuiz(
    @DocumentId val id: String = "",
    val classLevel: Int = 10,
    val subjectId: String = "science",
    val bookId: String = "",
    val bookName: String = "",
    val chapterNumber: Int = 1,
    val chapterTitle: String = "",
    val questions: List<McqQuestion> = emptyList(),
    val published: Boolean = true,
    val authorId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val isStarterFallback: Boolean = false,
)

@Keep
@IgnoreExtraProperties
@Immutable
data class QuizAttempt(
    @DocumentId val id: String = "",
    val quizId: String = "",
    val chapterTitle: String = "",
    val classLevel: Int = 10,
    val subjectId: String = "science",
    val bookId: String = "",
    val score: Int = 0,
    val totalQuestions: Int = 0,
    @ServerTimestamp val completedAt: Timestamp? = null,
)

object McqJsonCodec {

    const val SAMPLE_JSON: String = """[
  {
    "question": "जल का रासायनिक सूत्र क्या है?",
    "options": ["CO2", "H2O", "O2", "NaCl"],
    "correctIndex": 1,
    "explanation": "जल के एक अणु में 2 हाइड्रोजन और 1 ऑक्सीजन परमाणु होते हैं।"
  },
  {
    "question": "सूर्य से पृथ्वी तक प्रकाश किस माध्यम से पहुँचता है?",
    "options": ["चालन", "संवहन", "विकिरण", "घर्षण"],
    "correctIndex": 2,
    "explanation": "विकिरण के लिए किसी भौतिक माध्यम की आवश्यकता नहीं होती।"
  }
]"""

    fun parse(jsonText: String): Result<List<McqQuestion>> {
        return runCatching {
            val trimmed = jsonText.trim()
            require(trimmed.startsWith("[")) { "JSON की शुरुआत '[' से होनी चाहिए।" }
            val array = JSONArray(trimmed)
            require(array.length() in 1..50) { "कम से कम 1 और अधिकतम 50 प्रश्न होने चाहिए।" }

            val parsed = mutableListOf<McqQuestion>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val qText = obj.optString("question", "").trim()
                require(qText.isNotEmpty() && qText.length <= 500) {
                    "प्रश्न ${i + 1}: 'question' खाली या 500 अक्षरों से अधिक नहीं हो सकता।"
                }
                val optionsArr = obj.optJSONArray("options")
                    ?: error("प्रश्न ${i + 1}: 'options' सूची आवश्यक है।")
                require(optionsArr.length() in 2..6) {
                    "प्रश्न ${i + 1}: 2 से 6 विकल्प (options) होने चाहिए।"
                }
                val options = List(optionsArr.length()) { idx ->
                    val opt = optionsArr.optString(idx, "").trim()
                    require(opt.isNotEmpty()) {
                        "प्रश्न ${i + 1}: विकल्प ${idx + 1} खाली है।"
                    }
                    opt
                }
                val correctIndex = obj.optInt("correctIndex", -1)
                require(correctIndex in options.indices) {
                    "प्रश्न ${i + 1}: 'correctIndex' 0 से ${options.lastIndex} के बीच होना चाहिए।"
                }
                val explanation = obj.optString("explanation", "").trim().take(600)
                parsed += McqQuestion(
                    question = qText,
                    options = options,
                    correctIndex = correctIndex,
                    explanation = explanation,
                )
            }
            parsed
        }
    }

    fun toPrettyJson(questions: List<McqQuestion>): String {
        val array = JSONArray()
        for (q in questions) {
            val obj = JSONObject()
            obj.put("question", q.question)
            val opts = JSONArray()
            q.options.forEach { opts.put(it) }
            obj.put("options", opts)
            obj.put("correctIndex", q.correctIndex)
            if (q.explanation.isNotBlank()) {
                obj.put("explanation", q.explanation)
            }
            array.put(obj)
        }
        return array.toString(2)
    }
}
