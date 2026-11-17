package com.colourmatch.app.data

import com.colourmatch.app.data.model.PaintSwatch
import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.json.Json
import org.junit.Test
import java.io.File

class PaintCatalogJsonTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun locateCatalogFile(): File {
        val candidates = listOf(
            File("src/main/assets/paint_catalog.json"),
            File("app/src/main/assets/paint_catalog.json")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate paint_catalog.json from ${File(".").absolutePath}")
    }

    @Test
    fun `paint catalog parses cleanly and contains valid curated swatches`() {
        val raw = locateCatalogFile().readText()
        val swatches = json.decodeFromString<List<PaintSwatch>>(raw)

        assertThat(swatches.size).isAtLeast(100)
        assertThat(swatches.map { it.id }.distinct().size).isEqualTo(swatches.size)

        val brands = swatches.map { it.brand }.toSet()
        assertThat(brands).containsExactly(
            "Sherwin-Williams",
            "Benjamin Moore",
            "Behr",
            "RAL Classic",
            "Standard"
        )

        val hexRegex = Regex("^#[0-9A-F]{6}$")
        for (swatch in swatches) {
            assertThat(swatch.name).isNotEmpty()
            assertThat(swatch.code).isNotEmpty()
            assertThat(swatch.family).isNotEmpty()
            assertThat(swatch.hex).matches(hexRegex.pattern)
            assertThat(swatch.lrv).isIn(0..100)
        }
    }
}
