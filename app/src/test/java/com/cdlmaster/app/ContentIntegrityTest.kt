package com.cdlmaster.app

import com.cdlmaster.app.data.loader.AssetContentLoader
import com.cdlmaster.app.data.model.SectionContentBundle
import com.cdlmaster.app.data.model.ServiceMatrixBundle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

class ContentIntegrityTest {

    companion object {
        private lateinit var contentDir: File
        private lateinit var bundles: List<SectionContentBundle>
        private lateinit var serviceMatrix: ServiceMatrixBundle

        fun locateContentDir(): File {
            val candidates = listOf(
                File("src/main/assets/content"),
                File("app/src/main/assets/content")
            )
            return candidates.firstOrNull { it.isDirectory }
                ?: error("Could not locate assets/content directory from ${File(".").absolutePath}")
        }

        fun loadBundlesFromAssets(): List<SectionContentBundle> {
            val dir = locateContentDir()
            return (1..6).map { number ->
                val file = File(dir, "section_$number.json")
                check(file.exists()) { "Missing content file: ${file.absolutePath}" }
                AssetContentLoader.defaultJson.decodeFromString(
                    SectionContentBundle.serializer(),
                    file.readText(Charsets.UTF_8)
                )
            }
        }

        fun loadServiceMatrixFromAssets(): ServiceMatrixBundle {
            val dir = locateContentDir()
            val file = File(dir, "service_matrix.json")
            check(file.exists()) { "Missing content file: ${file.absolutePath}" }
            return AssetContentLoader.defaultJson.decodeFromString(
                ServiceMatrixBundle.serializer(),
                file.readText(Charsets.UTF_8)
            )
        }

        @JvmStatic
        @BeforeClass
        fun setUpClass() {
            contentDir = locateContentDir()
            bundles = loadBundlesFromAssets()
            serviceMatrix = loadServiceMatrixFromAssets()
        }
    }

    @Test
    fun contentDirectoryContainsExpectedJsonFiles() {
        val jsonFiles = contentDir.listFiles { file -> file.extension == "json" }
            ?.map { it.name }
            ?.sorted()
            .orEmpty()
        assertEquals(
            listOf(
                "section_1.json",
                "section_2.json",
                "section_3.json",
                "section_4.json",
                "section_5.json",
                "section_6.json",
                "service_matrix.json"
            ),
            jsonFiles
        )
    }

    @Test
    fun sectionsMatchExamBlueprintWeightsAndCounts() {
        assertEquals(6, bundles.size)
        val sections = bundles.map { it.section }
        assertEquals(listOf("S1", "S2", "S3", "S4", "S5", "S6"), sections.map { it.id })
        assertEquals(listOf(1, 2, 3, 4, 5, 6), sections.map { it.number })
        assertEquals(100, sections.sumOf { it.weightPercent })
        assertEquals(50, sections.sumOf { it.mockQuestionCount })
        assertEquals(listOf(9, 9, 9, 9, 9, 5), sections.map { it.mockQuestionCount })

        val hexPattern = Regex("^#[0-9A-Fa-f]{6}$")
        sections.forEach { section ->
            assertTrue(
                "${section.id} invalid colorHex: ${section.colorHex}",
                hexPattern.matches(section.colorHex)
            )
        }
    }

    @Test
    fun lessonsAndAllEighteenComparisonTablesAreValidAndAligned() {
        var totalLessons = 0
        var totalTables = 0

        bundles.forEach { bundle ->
            val sectionId = bundle.section.id
            assertEquals("$sectionId should have 3 lessons", 3, bundle.lessons.size)
            assertEquals(
                "$sectionId lesson order should be 1..3",
                listOf(1, 2, 3),
                bundle.lessons.map { it.order }.sorted()
            )
            totalLessons += bundle.lessons.size

            bundle.lessons.forEach { lesson ->
                assertEquals(sectionId, lesson.sectionId)
                assertTrue("${lesson.id} estimatedMinutes must be > 0", lesson.estimatedMinutes > 0)
                assertTrue("${lesson.id} keyPoints must not be empty", lesson.keyPoints.isNotEmpty())
                assertTrue("${lesson.id} examTips must not be empty", lesson.examTips.isNotEmpty())
                assertTrue("${lesson.id} keyTerms must not be empty", lesson.keyTerms.isNotEmpty())

                val table = lesson.comparisonTable
                assertNotNull("${lesson.id} comparisonTable must not be null", table)
                table!!
                totalTables++
                assertTrue("${lesson.id} table headers must not be empty", table.headers.isNotEmpty())
                assertTrue("${lesson.id} table rows must not be empty", table.rows.isNotEmpty())
                table.rows.forEachIndexed { rowIdx, row ->
                    assertEquals(
                        "${lesson.id} table row $rowIdx length mismatch",
                        table.headers.size,
                        row.size
                    )
                }
            }
        }

        assertEquals(18, totalLessons)
        assertEquals(18, totalTables)
        println("CONTENT_SUMMARY lessons=$totalLessons tables=$totalTables")
    }

    @Test
    fun flashcardsMeetV2CountsAndSectionOwnership() {
        var totalFlashcards = 0
        bundles.forEach { bundle ->
            val sectionId = bundle.section.id
            assertEquals(
                "$sectionId should have 16 flashcards",
                16,
                bundle.flashcards.size
            )
            bundle.flashcards.forEach { card ->
                assertEquals(sectionId, card.sectionId)
            }
            totalFlashcards += bundle.flashcards.size
        }
        assertEquals(96, totalFlashcards)
        println("CONTENT_SUMMARY flashcards=$totalFlashcards")
    }

    @Test
    fun questionsMeetV2CountsSelectContractsAndLessonCoverage() {
        var totalQuestions = 0
        var totalSingle = 0
        var totalMulti = 0
        val lessonQuestionCounts = mutableMapOf<String, Int>()
        val seenQuestionTexts = mutableSetOf<String>()

        bundles.forEach { bundle ->
            val sectionId = bundle.section.id
            val lessonIdsInSection = bundle.lessons.map { it.id }.toSet()
            lessonIdsInSection.forEach { lessonQuestionCounts.putIfAbsent(it, 0) }
            assertEquals("$sectionId should have 30 questions", 30, bundle.questions.size)

            val sectionSingle = bundle.questions.count { !it.isMultiSelect }
            val sectionMulti = bundle.questions.count { it.isMultiSelect }
            assertEquals("$sectionId single-select count", 24, sectionSingle)
            assertEquals("$sectionId multi-select count", 6, sectionMulti)

            bundle.questions.forEach { q ->
                assertEquals("${q.id} sectionId mismatch", sectionId, q.sectionId)
                assertTrue(
                    "${q.id} relatedLessonId ${q.relatedLessonId} not in $sectionId",
                    q.relatedLessonId in lessonIdsInSection
                )
                lessonQuestionCounts[q.relatedLessonId] =
                    (lessonQuestionCounts[q.relatedLessonId] ?: 0) + 1

                assertTrue(
                    "${q.id} duplicate questionText detected",
                    seenQuestionTexts.add(q.questionText.trim())
                )
                assertEquals(
                    "${q.id} options must be unique within question",
                    q.options.size,
                    q.options.map { it.trim() }.toSet().size
                )
                assertEquals(
                    "${q.id} optionExplanations size mismatch",
                    q.options.size,
                    q.optionExplanations.size
                )
                assertEquals(
                    "${q.id} correctIndices must be unique",
                    q.correctIndices.size,
                    q.correctIndices.toSet().size
                )
                assertEquals(
                    "${q.id} correctIndices must be sorted ascending",
                    q.correctIndices.sorted(),
                    q.correctIndices
                )
                q.correctIndices.forEach { idx ->
                    assertTrue(
                        "${q.id} correctIndex $idx out of bounds for ${q.options.size} options",
                        idx in q.options.indices
                    )
                }

                if (q.isMultiSelect) {
                    totalMulti++
                    assertEquals("${q.id} multi-select selectCount", 2, q.selectCount)
                    assertEquals("${q.id} multi-select correctIndices size", 2, q.correctIndices.size)
                    assertTrue(
                        "${q.id} multi-select options size should be in 4..5, got ${q.options.size}",
                        q.options.size in 4..5
                    )
                    assertTrue(
                        "${q.id} multi-select questionText missing （2つ選択）",
                        q.questionText.contains("（2つ選択）")
                    )
                } else {
                    totalSingle++
                    assertEquals("${q.id} single-select selectCount", 1, q.selectCount)
                    assertEquals("${q.id} single-select correctIndices size", 1, q.correctIndices.size)
                    assertEquals("${q.id} single-select options size", 4, q.options.size)
                    assertFalse(
                        "${q.id} single-select should not contain （2つ選択）",
                        q.questionText.contains("（2つ選択）")
                    )
                }

                q.optionExplanations.forEachIndexed { idx, exp ->
                    val expectedPrefix = if (idx in q.correctIndices) "正解：" else "不正解："
                    assertTrue(
                        "${q.id} optionExplanations[$idx] should start with '$expectedPrefix', got '${exp.take(12)}'",
                        exp.startsWith(expectedPrefix)
                    )
                }
            }

            totalQuestions += bundle.questions.size
        }

        assertEquals(180, totalQuestions)
        assertEquals(144, totalSingle)
        assertEquals(36, totalMulti)
        assertEquals(18, lessonQuestionCounts.size)
        lessonQuestionCounts.forEach { (lessonId, count) ->
            assertTrue(
                "$lessonId should have >= 8 linked questions, got $count",
                count >= 8
            )
        }
        println(
            "CONTENT_SUMMARY questions=$totalQuestions single=$totalSingle multi=$totalMulti " +
                "minPerLesson=${lessonQuestionCounts.values.minOrNull()}"
        )
    }

    @Test
    fun serviceMatrixHasSixValidCategoriesAndAlignedTables() {
        val validSectionIds = bundles.map { it.section.id }.toSet()
        val hexPattern = Regex("^#[0-9A-Fa-f]{6}$")

        assertEquals(6, serviceMatrix.categories.size)
        assertEquals(
            listOf("M1", "M2", "M3", "M4", "M5", "M6"),
            serviceMatrix.categories.map { it.id }
        )

        var totalRules = 0
        var totalRows = 0
        serviceMatrix.categories.forEach { cat ->
            assertTrue(
                "${cat.id} invalid sectionId: ${cat.sectionId}",
                cat.sectionId in validSectionIds
            )
            assertTrue(
                "${cat.id} invalid colorHex: ${cat.colorHex}",
                hexPattern.matches(cat.colorHex)
            )
            assertTrue(
                "${cat.id} decisionRules count should be in 6..8, got ${cat.decisionRules.size}",
                cat.decisionRules.size in 6..8
            )
            totalRules += cat.decisionRules.size

            val table = cat.comparisonTable
            assertTrue("${cat.id} table headers must not be empty", table.headers.isNotEmpty())
            assertTrue("${cat.id} table rows must not be empty", table.rows.isNotEmpty())
            table.rows.forEachIndexed { rowIdx, row ->
                assertEquals(
                    "${cat.id} table row $rowIdx length mismatch",
                    table.headers.size,
                    row.size
                )
            }
            totalRows += table.rows.size
        }
        println("CONTENT_SUMMARY matrixCategories=${serviceMatrix.categories.size} rules=$totalRules tableRows=$totalRows")
    }

    @Test
    fun allIdsAreGloballyUniqueAndAllTextFieldsAreNonBlank() {
        val seenIds = mutableSetOf<String>()
        fun assertUniqueId(id: String, label: String) {
            assertTrue("$label id must not be blank", id.isNotBlank())
            assertTrue("Duplicate id detected for $label: $id", seenIds.add(id))
        }

        fun assertNonBlank(value: String, label: String) {
            assertTrue("Blank text field: $label", value.isNotBlank())
        }

        bundles.forEach { bundle ->
            val s = bundle.section
            assertUniqueId(s.id, "section")
            assertNonBlank(s.titleJa, "${s.id}.titleJa")
            assertNonBlank(s.titleEn, "${s.id}.titleEn")
            assertNonBlank(s.shortTitleJa, "${s.id}.shortTitleJa")
            assertNonBlank(s.summaryJa, "${s.id}.summaryJa")
            assertNonBlank(s.colorHex, "${s.id}.colorHex")

            bundle.lessons.forEach { l ->
                assertUniqueId(l.id, "lesson")
                assertNonBlank(l.sectionId, "${l.id}.sectionId")
                assertNonBlank(l.title, "${l.id}.title")
                assertNonBlank(l.overview, "${l.id}.overview")
                l.keyPoints.forEachIndexed { i, kp ->
                    assertNonBlank(kp.heading, "${l.id}.keyPoints[$i].heading")
                    assertNonBlank(kp.body, "${l.id}.keyPoints[$i].body")
                }
                l.comparisonTable?.let { t ->
                    assertNonBlank(t.title, "${l.id}.comparisonTable.title")
                    t.headers.forEachIndexed { i, h ->
                        assertNonBlank(h, "${l.id}.comparisonTable.headers[$i]")
                    }
                    t.rows.forEachIndexed { r, row ->
                        row.forEachIndexed { c, cell ->
                            assertNonBlank(cell, "${l.id}.comparisonTable.rows[$r][$c]")
                        }
                    }
                }
                l.examTips.forEachIndexed { i, tip ->
                    assertNonBlank(tip, "${l.id}.examTips[$i]")
                }
                l.keyTerms.forEachIndexed { i, term ->
                    assertNonBlank(term, "${l.id}.keyTerms[$i]")
                }
            }

            bundle.flashcards.forEach { f ->
                assertUniqueId(f.id, "flashcard")
                assertNonBlank(f.sectionId, "${f.id}.sectionId")
                assertNonBlank(f.category, "${f.id}.category")
                assertNonBlank(f.front, "${f.id}.front")
                assertNonBlank(f.subtitle, "${f.id}.subtitle")
                assertNonBlank(f.back, "${f.id}.back")
                assertNonBlank(f.examHint, "${f.id}.examHint")
            }

            bundle.questions.forEach { q ->
                assertUniqueId(q.id, "question")
                assertNonBlank(q.sectionId, "${q.id}.sectionId")
                assertNonBlank(q.topicTag, "${q.id}.topicTag")
                assertNonBlank(q.questionText, "${q.id}.questionText")
                q.options.forEachIndexed { i, opt ->
                    assertNonBlank(opt, "${q.id}.options[$i]")
                }
                assertNonBlank(q.explanation, "${q.id}.explanation")
                q.optionExplanations.forEachIndexed { i, exp ->
                    assertNonBlank(exp, "${q.id}.optionExplanations[$i]")
                }
                assertNonBlank(q.relatedLessonId, "${q.id}.relatedLessonId")
            }
        }

        serviceMatrix.categories.forEach { cat ->
            assertUniqueId(cat.id, "serviceMatrixCategory")
            assertNonBlank(cat.sectionId, "${cat.id}.sectionId")
            assertNonBlank(cat.titleJa, "${cat.id}.titleJa")
            assertNonBlank(cat.subtitleJa, "${cat.id}.subtitleJa")
            assertNonBlank(cat.colorHex, "${cat.id}.colorHex")
            cat.decisionRules.forEachIndexed { i, rule ->
                assertNonBlank(rule.scenarioKeyword, "${cat.id}.decisionRules[$i].scenarioKeyword")
                assertNonBlank(rule.recommendedService, "${cat.id}.decisionRules[$i].recommendedService")
                assertNonBlank(rule.reasonJa, "${cat.id}.decisionRules[$i].reasonJa")
                assertNonBlank(rule.examTrapJa, "${cat.id}.decisionRules[$i].examTrapJa")
            }
            assertNonBlank(cat.comparisonTable.title, "${cat.id}.comparisonTable.title")
            cat.comparisonTable.headers.forEachIndexed { i, h ->
                assertNonBlank(h, "${cat.id}.comparisonTable.headers[$i]")
            }
            cat.comparisonTable.rows.forEachIndexed { r, row ->
                row.forEachIndexed { c, cell ->
                    assertNonBlank(cell, "${cat.id}.comparisonTable.rows[$r][$c]")
                }
            }
        }

        println("CONTENT_SUMMARY uniqueIds=${seenIds.size}")
    }
}
