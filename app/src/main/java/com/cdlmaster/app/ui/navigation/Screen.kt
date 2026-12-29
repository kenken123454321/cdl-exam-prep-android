package com.cdlmaster.app.ui.navigation

import android.net.Uri

object Screen {
    const val HOME = "home"
    const val STUDY = "study"
    const val QUIZ = "quiz"
    const val STATS = "stats"

    const val ARG_LESSON_ID = "lessonId"
    const val ARG_SECTION_ID = "sectionId"
    const val ARG_FROM_QUIZ = "fromQuiz"

    const val LESSON_ROUTE = "lesson/{$ARG_LESSON_ID}?$ARG_FROM_QUIZ={$ARG_FROM_QUIZ}"
    const val FLASHCARDS_ROUTE = "flashcards?$ARG_SECTION_ID={$ARG_SECTION_ID}"
    const val GLOSSARY_ROUTE = "glossary?$ARG_SECTION_ID={$ARG_SECTION_ID}"
    const val SERVICE_MATRIX = "service_matrix"
    const val QUESTION_BROWSER = "question_browser"
    const val QUIZ_SESSION = "quiz_session"
    const val QUIZ_RESULT = "quiz_result"

    val bottomBarRoutes: Set<String> = setOf(HOME, STUDY, QUIZ, STATS)

    fun lesson(lessonId: String, fromQuiz: Boolean = false): String =
        "lesson/${Uri.encode(lessonId)}?$ARG_FROM_QUIZ=$fromQuiz"

    fun flashcards(sectionId: String? = null): String =
        if (sectionId.isNullOrBlank()) {
            "flashcards"
        } else {
            "flashcards?$ARG_SECTION_ID=${Uri.encode(sectionId)}"
        }

    fun glossary(sectionId: String? = null): String =
        if (sectionId.isNullOrBlank()) {
            "glossary"
        } else {
            "glossary?$ARG_SECTION_ID=${Uri.encode(sectionId)}"
        }
}
