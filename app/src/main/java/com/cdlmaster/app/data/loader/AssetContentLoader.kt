package com.cdlmaster.app.data.loader

import android.content.res.AssetManager
import com.cdlmaster.app.data.model.SectionContentBundle
import com.cdlmaster.app.data.model.ServiceMatrixBundle
import kotlinx.serialization.json.Json
import java.io.FileNotFoundException

class AssetContentLoader(
    private val assets: AssetManager,
    private val json: Json = defaultJson
) {
    fun loadAllBundles(): List<SectionContentBundle> {
        val bundles = mutableListOf<SectionContentBundle>()
        for (sectionNumber in EXPECTED_SECTION_RANGE) {
            val path = "$CONTENT_DIR/section_$sectionNumber.json"
            val rawJson = try {
                assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
            } catch (_: FileNotFoundException) {
                // Gracefully skip missing section bundles during incremental builds.
                continue
            }
            val parsed = parseBundle(rawJson)
            bundles.add(
                parsed.copy(
                    lessons = parsed.lessons.sortedBy { it.order }
                )
            )
        }
        return bundles.sortedBy { it.section.number }
    }

    fun parseBundle(rawJson: String): SectionContentBundle {
        return json.decodeFromString(SectionContentBundle.serializer(), rawJson)
    }

    fun loadServiceMatrix(): ServiceMatrixBundle {
        val path = "$CONTENT_DIR/service_matrix.json"
        val rawJson = try {
            assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: FileNotFoundException) {
            return ServiceMatrixBundle(emptyList())
        }
        return parseServiceMatrix(rawJson)
    }

    fun parseServiceMatrix(rawJson: String): ServiceMatrixBundle {
        return json.decodeFromString(ServiceMatrixBundle.serializer(), rawJson)
    }

    companion object {
        const val CONTENT_DIR = "content"
        val EXPECTED_SECTION_RANGE: IntRange = 1..6

        val defaultJson: Json = Json {
            ignoreUnknownKeys = true
        }
    }
}
