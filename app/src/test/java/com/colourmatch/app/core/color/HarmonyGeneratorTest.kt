package com.colourmatch.app.core.color

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.math.abs

class HarmonyGeneratorTest {

    private val baseBlue = RgbColor(52, 120, 198)

    @Test
    fun `generateAll returns all six harmony types`() {
        val palettes = HarmonyGenerator.generateAll(baseBlue)
        assertThat(palettes).hasSize(HarmonyType.entries.size)
        assertThat(palettes.map { it.type }).containsExactlyElementsIn(HarmonyType.entries).inOrder()
    }

    @Test
    fun `complementary produces 2 colors separated by 180 degrees`() {
        val palette = HarmonyGenerator.generate(baseBlue, HarmonyType.COMPLEMENTARY)
        assertThat(palette.colors).hasSize(2)
        assertThat(palette.colors[0]).isEqualTo(baseBlue)

        val h0 = ColorConverter.rgbToHsl(palette.colors[0]).h
        val h1 = ColorConverter.rgbToHsl(palette.colors[1]).h
        assertThat(hueDistance(h0, h1)).isWithin(2f).of(180f)
    }

    @Test
    fun `analogous produces 3 colors at minus 30, 0, plus 30 degrees`() {
        val palette = HarmonyGenerator.generate(baseBlue, HarmonyType.ANALOGOUS)
        assertThat(palette.colors).hasSize(3)
        assertThat(palette.colors[1]).isEqualTo(baseBlue)

        val hLeft = ColorConverter.rgbToHsl(palette.colors[0]).h
        val hBase = ColorConverter.rgbToHsl(palette.colors[1]).h
        val hRight = ColorConverter.rgbToHsl(palette.colors[2]).h
        assertThat(hueDistance(hBase, hLeft)).isWithin(2f).of(30f)
        assertThat(hueDistance(hBase, hRight)).isWithin(2f).of(30f)
    }

    @Test
    fun `triadic produces 3 colors separated by 120 degrees`() {
        val palette = HarmonyGenerator.generate(baseBlue, HarmonyType.TRIADIC)
        assertThat(palette.colors).hasSize(3)
        val h0 = ColorConverter.rgbToHsl(palette.colors[0]).h
        val h1 = ColorConverter.rgbToHsl(palette.colors[1]).h
        val h2 = ColorConverter.rgbToHsl(palette.colors[2]).h
        assertThat(hueDistance(h0, h1)).isWithin(2f).of(120f)
        assertThat(hueDistance(h0, h2)).isWithin(2f).of(120f)
    }

    @Test
    fun `split complementary produces 3 colors at 150 and 210 degrees`() {
        val palette = HarmonyGenerator.generate(baseBlue, HarmonyType.SPLIT_COMPLEMENTARY)
        assertThat(palette.colors).hasSize(3)
        val h0 = ColorConverter.rgbToHsl(palette.colors[0]).h
        val h1 = ColorConverter.rgbToHsl(palette.colors[1]).h
        val h2 = ColorConverter.rgbToHsl(palette.colors[2]).h
        assertThat(hueDistance(h0, h1)).isWithin(2f).of(150f)
        assertThat(hueDistance(h0, h2)).isWithin(2f).of(150f)
    }

    @Test
    fun `monochromatic produces 5 shades and tints including base`() {
        val palette = HarmonyGenerator.generate(baseBlue, HarmonyType.MONOCHROMATIC)
        assertThat(palette.colors).hasSize(5)
        assertThat(palette.colors).contains(baseBlue)
        val lightnesses = palette.colors.map { ColorConverter.rgbToHsl(it).l }
        assertThat(lightnesses).isInOrder()
    }

    @Test
    fun `room 60-30-10 returns 3 colors with exact role labels`() {
        val palette = HarmonyGenerator.generate(baseBlue, HarmonyType.ROOM_60_30_10)
        assertThat(palette.colors).hasSize(3)
        assertThat(palette.roles).containsExactly(
            "60% Dominant",
            "30% Secondary",
            "10% Accent"
        ).inOrder()
    }

    private fun hueDistance(a: Float, b: Float): Float {
        val diff = abs(a - b) % 360f
        return if (diff > 180f) 360f - diff else diff
    }
}
