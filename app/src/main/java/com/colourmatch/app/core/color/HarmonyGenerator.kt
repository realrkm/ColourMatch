package com.colourmatch.app.core.color

/**
 * Generates harmonious paint palettes from a base color, including
 * the interior-design 60-30-10 room rule.
 */
object HarmonyGenerator {

    fun generate(base: RgbColor, type: HarmonyType): HarmonyPalette {
        val hsl = ColorConverter.rgbToHsl(base)
        return when (type) {
            HarmonyType.COMPLEMENTARY -> HarmonyPalette(
                type = type,
                colors = listOf(
                    base,
                    rotateHue(hsl, 180f)
                )
            )

            HarmonyType.ANALOGOUS -> HarmonyPalette(
                type = type,
                colors = listOf(
                    rotateHue(hsl, -30f),
                    base,
                    rotateHue(hsl, 30f)
                )
            )

            HarmonyType.TRIADIC -> HarmonyPalette(
                type = type,
                colors = listOf(
                    base,
                    rotateHue(hsl, 120f),
                    rotateHue(hsl, 240f)
                )
            )

            HarmonyType.SPLIT_COMPLEMENTARY -> HarmonyPalette(
                type = type,
                colors = listOf(
                    base,
                    rotateHue(hsl, 150f),
                    rotateHue(hsl, 210f)
                )
            )

            HarmonyType.MONOCHROMATIC -> HarmonyPalette(
                type = type,
                colors = listOf(
                    ColorConverter.hslToRgb(
                        hsl.copy(l = (hsl.l - 22f).coerceIn(10f, 92f))
                    ),
                    ColorConverter.hslToRgb(
                        hsl.copy(l = (hsl.l - 10f).coerceIn(12f, 94f))
                    ),
                    base,
                    ColorConverter.hslToRgb(
                        hsl.copy(
                            s = (hsl.s * 0.85f).coerceIn(0f, 100f),
                            l = (hsl.l + 12f).coerceIn(14f, 95f)
                        )
                    ),
                    ColorConverter.hslToRgb(
                        hsl.copy(
                            s = (hsl.s * 0.70f).coerceIn(0f, 100f),
                            l = (hsl.l + 24f).coerceIn(16f, 96f)
                        )
                    )
                )
            )

            HarmonyType.ROOM_60_30_10 -> {
                val dominant = ColorConverter.hslToRgb(
                    HslColor(
                        h = hsl.h,
                        s = (hsl.s * 0.35f).coerceIn(5f, 35f),
                        l = hsl.l.coerceIn(58f, 88f)
                    )
                )
                val secondary = ColorConverter.hslToRgb(
                    HslColor(
                        h = wrapHue(hsl.h + 30f),
                        s = (hsl.s * 0.65f).coerceIn(15f, 65f),
                        l = (hsl.l - 12f).coerceIn(25f, 70f)
                    )
                )
                val accent = ColorConverter.hslToRgb(
                    HslColor(
                        h = wrapHue(hsl.h + 180f),
                        s = maxOf(hsl.s, 55f).coerceIn(45f, 90f),
                        l = hsl.l.coerceIn(35f, 60f)
                    )
                )
                HarmonyPalette(
                    type = type,
                    colors = listOf(dominant, secondary, accent),
                    roles = listOf("60% Dominant", "30% Secondary", "10% Accent")
                )
            }
        }
    }

    fun generateAll(base: RgbColor): List<HarmonyPalette> {
        return HarmonyType.entries.map { generate(base, it) }
    }

    private fun rotateHue(hsl: HslColor, offsetDegrees: Float): RgbColor {
        return ColorConverter.hslToRgb(hsl.copy(h = wrapHue(hsl.h + offsetDegrees)))
    }

    private fun wrapHue(hue: Float): Float {
        val wrapped = hue % 360f
        return if (wrapped < 0f) wrapped + 360f else wrapped
    }
}
