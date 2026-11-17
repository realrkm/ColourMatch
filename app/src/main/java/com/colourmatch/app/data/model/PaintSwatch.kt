package com.colourmatch.app.data.model

import com.colourmatch.app.core.color.ColorConverter
import com.colourmatch.app.core.color.LabColor
import com.colourmatch.app.core.color.RgbColor
import kotlinx.serialization.Serializable

/**
 * Represents a curated paint swatch from the bundled catalog.
 */
@Serializable
data class PaintSwatch(
    val id: String,
    val brand: String,
    val code: String,
    val name: String,
    val hex: String,
    val family: String,
    val lrv: Int
) {
    val rgb: RgbColor by lazy(LazyThreadSafetyMode.PUBLICATION) {
        ColorConverter.hexToRgb(hex) ?: RgbColor(0, 0, 0)
    }

    val lab: LabColor by lazy(LazyThreadSafetyMode.PUBLICATION) {
        ColorConverter.rgbToLab(rgb)
    }
}

/**
 * Represents a paint catalog match paired with its perceptual CIEDE2000 color difference.
 */
data class PaintMatch(
    val swatch: PaintSwatch,
    val deltaE: Double
)
