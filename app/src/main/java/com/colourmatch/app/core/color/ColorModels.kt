package com.colourmatch.app.core.color

import java.util.Locale

/**
 * Immutable sRGB color with channels coerced to `0..255`.
 */
class RgbColor(r: Int, g: Int, b: Int) {
    val r: Int = r.coerceIn(0, 255)
    val g: Int = g.coerceIn(0, 255)
    val b: Int = b.coerceIn(0, 255)

    fun toHex(): String = String.format(Locale.US, "#%02X%02X%02X", r, g, b)

    fun toArgb(): Int = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    fun copy(r: Int = this.r, g: Int = this.g, b: Int = this.b): RgbColor = RgbColor(r, g, b)

    operator fun component1(): Int = r
    operator fun component2(): Int = g
    operator fun component3(): Int = b

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RgbColor) return false
        return r == other.r && g == other.g && b == other.b
    }

    override fun hashCode(): Int {
        var result = r
        result = 31 * result + g
        result = 31 * result + b
        return result
    }

    override fun toString(): String = "RgbColor(r=$r, g=$g, b=$b)"
}

/**
 * HSL color with [h] in `0f..360f` and [s], [l] in `0f..100f`.
 */
class HslColor(h: Float, s: Float, l: Float) {
    val h: Float = h.coerceIn(0f, 360f)
    val s: Float = s.coerceIn(0f, 100f)
    val l: Float = l.coerceIn(0f, 100f)

    fun copy(h: Float = this.h, s: Float = this.s, l: Float = this.l): HslColor = HslColor(h, s, l)

    operator fun component1(): Float = h
    operator fun component2(): Float = s
    operator fun component3(): Float = l

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HslColor) return false
        return h == other.h && s == other.s && l == other.l
    }

    override fun hashCode(): Int {
        var result = h.hashCode()
        result = 31 * result + s.hashCode()
        result = 31 * result + l.hashCode()
        return result
    }

    override fun toString(): String = "HslColor(h=$h, s=$s, l=$l)"
}

/**
 * CMYK color with each channel coerced to `0..100`.
 */
class CmykColor(c: Int, m: Int, y: Int, k: Int) {
    val c: Int = c.coerceIn(0, 100)
    val m: Int = m.coerceIn(0, 100)
    val y: Int = y.coerceIn(0, 100)
    val k: Int = k.coerceIn(0, 100)

    fun copy(
        c: Int = this.c,
        m: Int = this.m,
        y: Int = this.y,
        k: Int = this.k
    ): CmykColor = CmykColor(c, m, y, k)

    operator fun component1(): Int = c
    operator fun component2(): Int = m
    operator fun component3(): Int = y
    operator fun component4(): Int = k

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CmykColor) return false
        return c == other.c && m == other.m && y == other.y && k == other.k
    }

    override fun hashCode(): Int {
        var result = c
        result = 31 * result + m
        result = 31 * result + y
        result = 31 * result + k
        return result
    }

    override fun toString(): String = "CmykColor(c=$c, m=$m, y=$y, k=$k)"
}

/**
 * CIE L*a*b* color (D65 illuminant, 2-degree standard observer).
 */
data class LabColor(
    val l: Double,
    val a: Double,
    val b: Double
)

/**
 * Per-channel white-balance gains derived from a neutral white reference sample.
 */
data class WhiteBalanceCalibration(
    val gainR: Float = 1f,
    val gainG: Float = 1f,
    val gainB: Float = 1f,
    val isCalibrated: Boolean = false
)

enum class LightingPreset(val label: String, val kelvin: Int) {
    WARM_2700K("Warm 2700K", 2700),
    NEUTRAL_4000K("Neutral 4000K", 4000),
    DAYLIGHT_6500K("Daylight 6500K", 6500)
}

enum class PaintSheen(val label: String, val specularity: Float) {
    MATTE("Matte", 0f),
    EGGSHELL("Eggshell", 0.08f),
    SATIN("Satin", 0.16f),
    SEMI_GLOSS("Semi-Gloss", 0.28f)
}

enum class HarmonyType(val label: String) {
    COMPLEMENTARY("Complementary"),
    ANALOGOUS("Analogous"),
    TRIADIC("Triadic"),
    SPLIT_COMPLEMENTARY("Split-Complementary"),
    MONOCHROMATIC("Monochromatic"),
    ROOM_60_30_10("60-30-10 Room Rule")
}

data class HarmonyPalette(
    val type: HarmonyType,
    val colors: List<RgbColor>,
    val roles: List<String> = emptyList()
)
