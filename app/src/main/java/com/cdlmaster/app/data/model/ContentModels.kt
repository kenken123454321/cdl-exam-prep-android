package com.cdlmaster.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class SectionContentBundle(
    val section: ExamSection,
    val lessons: List<Lesson>,
    val flashcards: List<Flashcard>,
    val questions: List<Question>
)

@Serializable
data class ExamSection(
    val id: String,
    val number: Int,
    val titleJa: String,
    val titleEn: String,
    val shortTitleJa: String,
    val weightPercent: Int,
    val mockQuestionCount: Int,
    val summaryJa: String,
    val colorHex: String
)

@Serializable
data class Lesson(
    val id: String,
    val sectionId: String,
    val order: Int,
    val title: String,
    val estimatedMinutes: Int,
    val overview: String,
    val keyPoints: List<KeyPoint>,
    val comparisonTable: ComparisonTable? = null,
    val examTips: List<String>,
    val keyTerms: List<String>
)

@Serializable
data class KeyPoint(
    val heading: String,
    val body: String
)

@Serializable
data class ComparisonTable(
    val title: String,
    val headers: List<String>,
    val rows: List<List<String>>
)

@Serializable
data class Flashcard(
    val id: String,
    val sectionId: String,
    val category: String,
    val front: String,
    val subtitle: String,
    val back: String,
    val examHint: String
)

@Serializable
enum class QuestionDifficulty(val labelJa: String) {
    BASIC("基礎"),
    STANDARD("標準"),
    EXAM("本番レベル")
}

@Serializable
data class Question(
    val id: String,
    val sectionId: String,
    val topicTag: String,
    val difficulty: QuestionDifficulty,
    val isMultiSelect: Boolean,
    val selectCount: Int,
    val questionText: String,
    val options: List<String>,
    val correctIndices: List<Int>,
    val explanation: String,
    val optionExplanations: List<String>,
    val relatedLessonId: String
)

@Serializable
data class ServiceMatrixBundle(
    val categories: List<ServiceMatrixCategory>
)

@Serializable
data class ServiceMatrixCategory(
    val id: String,
    val sectionId: String,
    val titleJa: String,
    val subtitleJa: String,
    val colorHex: String,
    val decisionRules: List<ServiceDecisionRow>,
    val comparisonTable: ComparisonTable
)

@Serializable
data class ServiceDecisionRow(
    val scenarioKeyword: String,
    val recommendedService: String,
    val reasonJa: String,
    val examTrapJa: String
)

