package com.colourmatch.app.core.color

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.math.abs

class ColorConverterTest {

    @Test
    fun `rgbToLab and labToRgb round-trip preserves sRGB colors`() {
        val samples = listOf(
            RgbColor(0, 0, 0),
            RgbColor(255, 255, 255),
            RgbColor(255, 0, 0),
            RgbColor(0, 255, 0),
            RgbColor(0, 0, 255),
            RgbColor(128, 128, 128),
            RgbColor(45, 110, 175),
            RgbColor(224, 185, 130)
        )

        for (rgb in samples) {
            val lab = ColorConverter.rgbToLab(rgb)
            val roundTrip = ColorConverter.labToRgb(lab)
            assertThat(abs(roundTrip.r - rgb.r)).isAtMost(1)
            assertThat(abs(roundTrip.g - rgb.g)).isAtMost(1)
            assertThat(abs(roundTrip.b - rgb.b)).isAtMost(1)
        }
    }

    @Test
    fun `rgbToLab matches known D65 reference values`() {
        val whiteLab = ColorConverter.rgbToLab(RgbColor(255, 255, 255))
        assertThat(whiteLab.l).isWithin(0.05).of(100.0)
        assertThat(whiteLab.a).isWithin(0.05).of(0.0)
        assertThat(whiteLab.b).isWithin(0.05).of(0.0)

        val blackLab = ColorConverter.rgbToLab(RgbColor(0, 0, 0))
        assertThat(blackLab.l).isWithin(0.05).of(0.0)
        assertThat(blackLab.a).isWithin(0.05).of(0.0)
        assertThat(blackLab.b).isWithin(0.05).of(0.0)
    }

    @Test
    fun `rgbToHsl and hslToRgb round-trip preserves colors`() {
        val samples = listOf(
            RgbColor(255, 0, 0),
            RgbColor(0, 255, 0),
            RgbColor(0, 0, 255),
            RgbColor(255, 255, 0),
            RgbColor(0, 255, 255),
            RgbColor(255, 0, 255),
            RgbColor(120, 120, 120),
            RgbColor(68, 136, 204)
        )

        for (rgb in samples) {
            val hsl = ColorConverter.rgbToHsl(rgb)
            val roundTrip = ColorConverter.hslToRgb(hsl)
            assertThat(abs(roundTrip.r - rgb.r)).isAtMost(1)
            assertThat(abs(roundTrip.g - rgb.g)).isAtMost(1)
            assertThat(abs(roundTrip.b - rgb.b)).isAtMost(1)
        }
    }

    @Test
    fun `hex conversions handle valid and invalid inputs`() {
        val color = RgbColor(18, 52, 86)
        assertThat(color.toHex()).isEqualTo("#123456")
        assertThat(ColorConverter.rgbToHex(color)).isEqualTo("#123456")
        assertThat(ColorConverter.hexToRgb("#123456")).isEqualTo(color)
        assertThat(ColorConverter.hexToRgb("123456")).isEqualTo(color)
        assertThat(ColorConverter.hexToRgb("#FF123456")).isEqualTo(color)
        assertThat(ColorConverter.hexToRgb("invalid")).isNull()
        assertThat(ColorConverter.hexToRgb("#12345")).isNull()
    }

    @Test
    fun `rgbToCmyk converts primaries and black accurately`() {
        assertThat(ColorConverter.rgbToCmyk(RgbColor(0, 0, 0))).isEqualTo(CmykColor(0, 0, 0, 100))
        assertThat(ColorConverter.rgbToCmyk(RgbColor(255, 255, 255))).isEqualTo(CmykColor(0, 0, 0, 0))
        assertThat(ColorConverter.rgbToCmyk(RgbColor(255, 0, 0))).isEqualTo(CmykColor(0, 100, 100, 0))
        assertThat(ColorConverter.rgbToCmyk(RgbColor(0, 255, 255))).isEqualTo(CmykColor(100, 0, 0, 0))
    }

    @Test
    fun `white balance calibration normalizes tinted white reference`() {
        val warmTintedWhite = RgbColor(240, 210, 180)
        val calibration = ColorConverter.computeWhiteBalanceCalibration(warmTintedWhite, targetLevel = 240)

        assertThat(calibration.isCalibrated).isTrue()
        val corrected = ColorConverter.applyWhiteBalance(warmTintedWhite, calibration)
        assertThat(corrected.r).isEqualTo(240)
        assertThat(corrected.g).isEqualTo(240)
        assertThat(corrected.b).isEqualTo(240)

        val uncalibrated = WhiteBalanceCalibration(gainR = 2f, gainG = 2f, gainB = 2f, isCalibrated = false)
        assertThat(ColorConverter.applyWhiteBalance(RgbColor(100, 100, 100), uncalibrated))
            .isEqualTo(RgbColor(100, 100, 100))
    }

    @Test
    fun `lighting and sheen simulation shifts warm and boosts sheen`() {
        val base = RgbColor(180, 180, 180)
        val daylightMatte = ColorConverter.simulateLightingAndSheen(base, LightingPreset.DAYLIGHT_6500K, PaintSheen.MATTE)
        assertThat(daylightMatte).isEqualTo(base)

        val warmMatte = ColorConverter.simulateLightingAndSheen(base, LightingPreset.WARM_2700K, PaintSheen.MATTE)
        assertThat(warmMatte.r).isGreaterThan(warmMatte.b)

        val daylightGloss = ColorConverter.simulateLightingAndSheen(base, LightingPreset.DAYLIGHT_6500K, PaintSheen.SEMI_GLOSS)
        assertThat(daylightGloss.r).isGreaterThan(daylightMatte.r)
    }

    @Test
    fun `relativeLuminance and isLightColor classify light and dark colors`() {
        assertThat(ColorConverter.relativeLuminance(RgbColor(0, 0, 0))).isWithin(1e-6).of(0.0)
        assertThat(ColorConverter.relativeLuminance(RgbColor(255, 255, 255))).isWithin(1e-6).of(1.0)
        assertThat(ColorConverter.isLightColor(RgbColor(240, 240, 240))).isTrue()
        assertThat(ColorConverter.isLightColor(RgbColor(30, 30, 30))).isFalse()
    }

    @Test
    fun `model coercions clamp out-of-range values`() {
        val rgb = RgbColor(300, -10, 128)
        assertThat(rgb).isEqualTo(RgbColor(255, 0, 128))
        assertThat(rgb.toArgb()).isEqualTo(0xFFFF0080.toInt())

        val hsl = HslColor(400f, -5f, 150f)
        assertThat(hsl).isEqualTo(HslColor(360f, 0f, 100f))

        val cmyk = CmykColor(-1, 50, 120, 200)
        assertThat(cmyk).isEqualTo(CmykColor(0, 50, 100, 100))
    }
}
