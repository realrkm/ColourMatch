package com.colourmatch.app.core.color

import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Exact sRGB <-> Linear RGB <-> CIE XYZ (D65) <-> CIELAB conversions,
 * HEX / HSL / CMYK helpers, white-balance calibration, and lighting/sheen simulation.
 */
object ColorConverter {

    // CIE D65 2-degree standard observer reference white
    private const val D65_XN = 0.95047
    private const val D65_YN = 1.00000
    private const val D65_ZN = 1.08883

    // CIE Lab constants (216/24389 and 24389/27)
    private const val LAB_EPSILON = 216.0 / 24389.0
    private const val LAB_KAPPA = 24389.0 / 27.0

    fun srgbChannelToLinear(channel: Int): Double {
        val c = channel.coerceIn(0, 255) / 255.0
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    fun linearChannelToSrgb(linear: Double): Int {
        val c = linear.coerceIn(0.0, 1.0)
        val srgb = if (c <= 0.0031308) 12.92 * c else 1.055 * c.pow(1.0 / 2.4) - 0.055
        return (srgb.coerceIn(0.0, 1.0) * 255.0).roundToInt().coerceIn(0, 255)
    }

    fun rgbToLab(rgb: RgbColor): LabColor {
        val r = srgbChannelToLinear(rgb.r)
        val g = srgbChannelToLinear(rgb.g)
        val b = srgbChannelToLinear(rgb.b)

        val x = 0.4124564 * r + 0.3575761 * g + 0.1804375 * b
        val y = 0.2126729 * r + 0.7151522 * g + 0.0721750 * b
        val z = 0.0193339 * r + 0.1191920 * g + 0.9503041 * b

        val fx = labF(x / D65_XN)
        val fy = labF(y / D65_YN)
        val fz = labF(z / D65_ZN)

        val l = 116.0 * fy - 16.0
        val a = 500.0 * (fx - fy)
        val bLab = 200.0 * (fy - fz)
        return LabColor(l = l, a = a, b = bLab)
    }

    fun labToRgb(lab: LabColor): RgbColor {
        val fy = (lab.l + 16.0) / 116.0
        val fx = lab.a / 500.0 + fy
        val fz = fy - lab.b / 200.0

        val fx3 = fx * fx * fx
        val fy3 = fy * fy * fy
        val fz3 = fz * fz * fz

        val xr = if (fx3 > LAB_EPSILON) fx3 else (116.0 * fx - 16.0) / LAB_KAPPA
        val yr = if (lab.l > LAB_KAPPA * LAB_EPSILON) fy3 else lab.l / LAB_KAPPA
        val zr = if (fz3 > LAB_EPSILON) fz3 else (116.0 * fz - 16.0) / LAB_KAPPA

        val x = xr * D65_XN
        val y = yr * D65_YN
        val z = zr * D65_ZN

        val rLin = 3.2404542 * x - 1.5371385 * y - 0.4985314 * z
        val gLin = -0.9692660 * x + 1.8760108 * y + 0.0415560 * z
        val bLin = 0.0556434 * x - 0.2040259 * y + 1.0572252 * z

        return RgbColor(
            r = linearChannelToSrgb(rLin),
            g = linearChannelToSrgb(gLin),
            b = linearChannelToSrgb(bLin)
        )
    }

    private fun labF(t: Double): Double {
        return if (t > LAB_EPSILON) cbrt(t) else (LAB_KAPPA * t + 16.0) / 116.0
    }

    fun rgbToHex(rgb: RgbColor): String = rgb.toHex()

    fun hexToRgb(hex: String): RgbColor? {
        val clean = hex.trim().removePrefix("#")
        val rgbPart = when (clean.length) {
            6 -> clean
            8 -> clean.substring(2) // Strip AA from AARRGGBB
            else -> return null
        }
        val value = rgbPart.toIntOrNull(16) ?: return null
        return RgbColor(
            r = (value shr 16) and 0xFF,
            g = (value shr 8) and 0xFF,
            b = value and 0xFF
        )
    }

    fun rgbToHsl(rgb: RgbColor): HslColor {
        val r = rgb.r / 255f
        val g = rgb.g / 255f
        val b = rgb.b / 255f

        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC

        val l = (maxC + minC) / 2f
        val s: Float
        var h: Float

        if (delta == 0f) {
            h = 0f
            s = 0f
        } else {
            s = delta / (1f - abs(2f * l - 1f))
            h = when (maxC) {
                r -> 60f * (((g - b) / delta) % 6f)
                g -> 60f * (((b - r) / delta) + 2f)
                else -> 60f * (((r - g) / delta) + 4f)
            }
            if (h < 0f) h += 360f
        }

        return HslColor(
            h = h.coerceIn(0f, 360f),
            s = (s * 100f).coerceIn(0f, 100f),
            l = (l * 100f).coerceIn(0f, 100f)
        )
    }

    fun hslToRgb(hsl: HslColor): RgbColor {
        val h = ((hsl.h % 360f) + 360f) % 360f
        val s = (hsl.s / 100f).coerceIn(0f, 1f)
        val l = (hsl.l / 100f).coerceIn(0f, 1f)

        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs(((h / 60f) % 2f) - 1f))
        val m = l - c / 2f

        val (rPrime, gPrime, bPrime) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

        return RgbColor(
            r = ((rPrime + m) * 255f).roundToInt(),
            g = ((gPrime + m) * 255f).roundToInt(),
            b = ((bPrime + m) * 255f).roundToInt()
        )
    }

    fun rgbToCmyk(rgb: RgbColor): CmykColor {
        val r = rgb.r / 255.0
        val g = rgb.g / 255.0
        val b = rgb.b / 255.0

        val k = 1.0 - max(r, max(g, b))
        if (k >= 1.0 - 1e-9) {
            return CmykColor(0, 0, 0, 100)
        }
        val denom = 1.0 - k
        val c = ((1.0 - r - k) / denom * 100.0).roundToInt()
        val m = ((1.0 - g - k) / denom * 100.0).roundToInt()
        val y = ((1.0 - b - k) / denom * 100.0).roundToInt()
        return CmykColor(c, m, y, (k * 100.0).roundToInt())
    }

    fun applyWhiteBalance(rgb: RgbColor, calibration: WhiteBalanceCalibration): RgbColor {
        if (!calibration.isCalibrated) return rgb
        return RgbColor(
            r = (rgb.r * calibration.gainR).roundToInt(),
            g = (rgb.g * calibration.gainG).roundToInt(),
            b = (rgb.b * calibration.gainB).roundToInt()
        )
    }

    fun computeWhiteBalanceCalibration(
        measuredWhite: RgbColor,
        targetLevel: Int = 240
    ): WhiteBalanceCalibration {
        val target = targetLevel.coerceIn(1, 255).toFloat()
        val gainR = (target / measuredWhite.r.coerceAtLeast(1)).coerceIn(0.25f, 4.0f)
        val gainG = (target / measuredWhite.g.coerceAtLeast(1)).coerceIn(0.25f, 4.0f)
        val gainB = (target / measuredWhite.b.coerceAtLeast(1)).coerceIn(0.25f, 4.0f)
        return WhiteBalanceCalibration(
            gainR = gainR,
            gainG = gainG,
            gainB = gainB,
            isCalibrated = true
        )
    }

    /**
     * Simulates ambient room lighting (Kelvin white-point shift in linear RGB)
     * and paint sheen specular highlight lift.
     */
    fun simulateLightingAndSheen(
        rgb: RgbColor,
        lighting: LightingPreset,
        sheen: PaintSheen
    ): RgbColor {
        val rLin = srgbChannelToLinear(rgb.r)
        val gLin = srgbChannelToLinear(rgb.g)
        val bLin = srgbChannelToLinear(rgb.b)

        val (multR, multG, multB) = when (lighting) {
            LightingPreset.WARM_2700K -> Triple(1.08, 0.96, 0.74)
            LightingPreset.NEUTRAL_4000K -> Triple(1.02, 0.99, 0.91)
            LightingPreset.DAYLIGHT_6500K -> Triple(1.00, 1.00, 1.00)
        }

        // Apply illuminant tint in linear space
        var litR = (rLin * multR).coerceIn(0.0, 1.0)
        var litG = (gLin * multG).coerceIn(0.0, 1.0)
        var litB = (bLin * multB).coerceIn(0.0, 1.0)

        // Add subtle specular reflection weighted by paint sheen
        val sheenMix = (sheen.specularity * 0.35f).toDouble().coerceIn(0.0, 0.25)
        if (sheenMix > 0.0) {
            // Specular highlight takes on the illuminant's white point
            litR = litR + (multR.coerceAtMost(1.0) - litR) * sheenMix
            litG = litG + (multG.coerceAtMost(1.0) - litG) * sheenMix
            litB = litB + (multB.coerceAtMost(1.0) - litB) * sheenMix
        }

        return RgbColor(
            r = linearChannelToSrgb(litR),
            g = linearChannelToSrgb(litG),
            b = linearChannelToSrgb(litB)
        )
    }

    /**
     * WCAG 2.1 relative luminance in `[0.0, 1.0]`.
     */
    fun relativeLuminance(rgb: RgbColor): Double {
        val r = srgbChannelToLinear(rgb.r)
        val g = srgbChannelToLinear(rgb.g)
        val b = srgbChannelToLinear(rgb.b)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun isLightColor(rgb: RgbColor): Boolean = relativeLuminance(rgb) > 0.179
}
