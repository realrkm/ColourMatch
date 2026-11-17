package com.colourmatch.app.data

import com.colourmatch.app.core.color.RgbColor
import com.colourmatch.app.core.export.AseWriter
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class AseWriterTest {

    @Test
    fun `write produces valid ASEF v1_0 binary header and block count`() {
        val colors = listOf(
            "Alabaster" to RgbColor(237, 234, 224),
            "Naval" to RgbColor(47, 61, 76)
        )

        val bytes = AseWriter.write("Living Room", colors)
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)

        // Signature "ASEF"
        val sig = ByteArray(4)
        buffer.get(sig)
        assertThat(String(sig, Charsets.US_ASCII)).isEqualTo("ASEF")

        // Version 1.0
        val major = buffer.short.toInt() and 0xFFFF
        val minor = buffer.short.toInt() and 0xFFFF
        assertThat(major).isEqualTo(1)
        assertThat(minor).isEqualTo(0)

        // Block count: 1 group start + 2 color entries + 1 group end = 4
        val blockCount = buffer.int
        assertThat(blockCount).isEqualTo(4)

        // Block 1: Group Start (0xC001)
        val groupStartType = buffer.short.toInt() and 0xFFFF
        assertThat(groupStartType).isEqualTo(0xC001)
        val groupStartLen = buffer.int
        val groupNameCharCount = buffer.short.toInt() and 0xFFFF
        assertThat(groupStartLen).isEqualTo(2 + groupNameCharCount * 2)
        val groupNameBytes = ByteArray(groupNameCharCount * 2)
        buffer.get(groupNameBytes)
        val groupName = String(groupNameBytes, Charsets.UTF_16BE).trimEnd('\u0000')
        assertThat(groupName).isEqualTo("Living Room")

        // Block 2: First Color Entry (0x0001)
        val color1Type = buffer.short.toInt() and 0xFFFF
        assertThat(color1Type).isEqualTo(0x0001)
        val color1Len = buffer.int
        val color1NameChars = buffer.short.toInt() and 0xFFFF
        assertThat(color1Len).isEqualTo(2 + color1NameChars * 2 + 4 + 12 + 2)
        val color1NameBytes = ByteArray(color1NameChars * 2)
        buffer.get(color1NameBytes)
        val color1Name = String(color1NameBytes, Charsets.UTF_16BE).trimEnd('\u0000')
        assertThat(color1Name).isEqualTo("Alabaster")

        val modelBytes = ByteArray(4)
        buffer.get(modelBytes)
        assertThat(String(modelBytes, Charsets.US_ASCII)).isEqualTo("RGB ")

        assertThat(buffer.float).isWithin(0.001f).of(237f / 255f)
        assertThat(buffer.float).isWithin(0.001f).of(234f / 255f)
        assertThat(buffer.float).isWithin(0.001f).of(224f / 255f)
        assertThat(buffer.short.toInt()).isEqualTo(2) // Normal color type

        // Skip Block 3 (Naval) and verify Block 4: Group End (0xC002)
        val color2Type = buffer.short.toInt() and 0xFFFF
        assertThat(color2Type).isEqualTo(0x0001)
        val color2Len = buffer.int
        buffer.position(buffer.position() + color2Len)

        val groupEndType = buffer.short.toInt() and 0xFFFF
        assertThat(groupEndType).isEqualTo(0xC002)
        val groupEndLen = buffer.int
        assertThat(groupEndLen).isEqualTo(0)
        assertThat(buffer.remaining()).isEqualTo(0)
    }
}
