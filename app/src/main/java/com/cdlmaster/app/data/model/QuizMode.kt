package com.cdlmaster.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class QuizMode(
    val displayNameJa: String,
    val subtitleJa: String,
    val isMockExam: Boolean,
    val defaultQuestionCount: Int?,
    val timeLimitSeconds: Int?,
    val immediateFeedback: Boolean
) {
    FULL_MOCK(
        displayNameJa = "本番模擬試験（50問）",
        subtitleJa = "90分・配点比どおりに出題・一括採点",
        isMockExam = true,
        defaultQuestionCount = 50,
        timeLimitSeconds = 90 * 60,
        immediateFeedback = false
    ),
    HALF_MOCK(
        displayNameJa = "ハーフ模試（25問）",
        subtitleJa = "45分・配点比を保った短縮模試・一括採点",
        isMockExam = true,
        defaultQuestionCount = 25,
        timeLimitSeconds = 45 * 60,
        immediateFeedback = false
    ),
    QUICK_10(
        displayNameJa = "クイック10問",
        subtitleJa = "スキマ時間に全分野から10問・即時解説",
        isMockExam = false,
        defaultQuestionCount = 10,
        timeLimitSeconds = null,
        immediateFeedback = true
    ),
    SECTION_DRILL(
        displayNameJa = "分野別演習",
        subtitleJa = "選んだ分野を集中演習・即時解説",
        isMockExam = false,
        defaultQuestionCount = null,
        timeLimitSeconds = null,
        immediateFeedback = true
    ),
    WEAK_REVIEW(
        displayNameJa = "苦手克服",
        subtitleJa = "正答率の低い問題を優先出題・即時解説",
        isMockExam = false,
        defaultQuestionCount = 15,
        timeLimitSeconds = null,
        immediateFeedback = true
    ),
    BOOKMARK_REVIEW(
        displayNameJa = "ブックマーク復習",
        subtitleJa = "保存した問題を集中復習・即時解説",
        isMockExam = false,
        defaultQuestionCount = null,
        timeLimitSeconds = null,
        immediateFeedback = true
    ),
    RETRY_WRONG(
        displayNameJa = "間違い解き直し",
        subtitleJa = "直近で間違えた問題に再挑戦・即時解説",
        isMockExam = false,
        defaultQuestionCount = null,
        timeLimitSeconds = null,
        immediateFeedback = true
    ),
    UNSEEN_DRILL(
        displayNameJa = "未解答集中演習",
        subtitleJa = "まだ解いていない問題だけを優先出題・即時解説",
        isMockExam = false,
        defaultQuestionCount = 15,
        timeLimitSeconds = null,
        immediateFeedback = true
    ),
    CUSTOM_DRILL(
        displayNameJa = "カスタム演習",
        subtitleJa = "問題ブラウザで絞り込んだ問題セット・即時解説",
        isMockExam = false,
        defaultQuestionCount = null,
        timeLimitSeconds = null,
        immediateFeedback = true
    )
}
