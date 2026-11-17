package com.colourmatch.app.data.catalog

import android.content.Context
import com.colourmatch.app.core.color.ColorConverter
import com.colourmatch.app.core.color.DeltaE
import com.colourmatch.app.core.color.RgbColor
import com.colourmatch.app.data.model.PaintMatch
import com.colourmatch.app.data.model.PaintSwatch
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Provides access to the bundled paint catalog and perceptual CIEDE2000 color matching.
 */
@Singleton
class PaintCatalogRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val swatches: List<PaintSwatch> by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        loadCatalog()
    }

    private fun loadCatalog(): List<PaintSwatch> {
        val raw = context.assets.open(CATALOG_ASSET_NAME)
            .bufferedReader()
            .use { it.readText() }
        return json.decodeFromString<List<PaintSwatch>>(raw)
    }

    fun getAllSwatches(): List<PaintSwatch> = swatches

    fun getBrands(): List<String> = swatches.map { it.brand }.distinct()

    fun findClosestMatches(rgb: RgbColor, limit: Int = 5): List<PaintMatch> {
        if (limit <= 0) return emptyList()
        val targetLab = ColorConverter.rgbToLab(rgb)
        return swatches
            .map { swatch ->
                PaintMatch(
                    swatch = swatch,
                    deltaE = DeltaE.ciede2000(targetLab, swatch.lab)
                )
            }
            .sortedBy { it.deltaE }
            .take(limit)
    }

    fun search(query: String, brandFilter: String? = null): List<PaintSwatch> {
        val brandFiltered = if (brandFilter.isNullOrBlank()) {
            swatches
        } else {
            swatches.filter { it.brand.equals(brandFilter, ignoreCase = true) }
        }

        val trimmedQuery = query.trim()
        if (trimmedQuery.isEmpty()) return brandFiltered

        return brandFiltered.filter { swatch ->
            swatch.name.contains(trimmedQuery, ignoreCase = true) ||
                swatch.code.contains(trimmedQuery, ignoreCase = true) ||
                swatch.hex.contains(trimmedQuery, ignoreCase = true) ||
                swatch.brand.contains(trimmedQuery, ignoreCase = true) ||
                swatch.family.contains(trimmedQuery, ignoreCase = true)
        }
    }

    private companion object {
        const val CATALOG_ASSET_NAME = "paint_catalog.json"
    }
}
