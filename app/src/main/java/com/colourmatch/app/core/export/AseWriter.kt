package com.colourmatch.app.core.export

import com.colourmatch.app.core.color.RgbColor
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

/**
 * Pure-Kotlin serializer for Adobe Swatch Exchange (.ase) v1.0 binary files.
 */
object AseWriter {

    private const val SIGNATURE = "ASEF"
    private const val VERSION_MAJOR: Short = 1
    private const val VERSION_MINOR: Short = 0

    private const val BLOCK_COLOR_ENTRY: Short = 0x0001
    private const val BLOCK_GROUP_START: Short = 0xC001.toShort()
    private const val BLOCK_GROUP_END: Short = 0xC002.toShort()

    private const val COLOR_MODEL_RGB = "RGB "
    private const val COLOR_TYPE_NORMAL: Short = 2

    fun write(title: String, colors: List<Pair<String, RgbColor>>): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            // Header: "ASEF", version 1.0, block count (group start + colors + group end)
            out.writeBytes(SIGNATURE)
            out.writeShort(VERSION_MAJOR.toInt())
            out.writeShort(VERSION_MINOR.toInt())
            out.writeInt(colors.size + 2)

            // Group Start
            val groupNameBytes = encodeUtf16BeNullTerminated(title.ifBlank { "ColourMatch Palette" })
            val groupNameChars = groupNameBytes.size / 2
            out.writeShort(BLOCK_GROUP_START.toInt())
            out.writeInt(2 + groupNameBytes.size)
            out.writeShort(groupNameChars)
            out.write(groupNameBytes)

            // Color Entries
            for ((name, rgb) in colors) {
                val nameBytes = encodeUtf16BeNullTerminated(name.ifBlank { "Swatch" })
                val nameChars = nameBytes.size / 2
                val blockLength = 2 + nameBytes.size + 4 + 12 + 2

                out.writeShort(BLOCK_COLOR_ENTRY.toInt())
                out.writeInt(blockLength)
                out.writeShort(nameChars)
                out.write(nameBytes)
                out.writeBytes(COLOR_MODEL_RGB)
                out.writeFloat((rgb.r / 255f).coerceIn(0f, 1f))
                out.writeFloat((rgb.g / 255f).coerceIn(0f, 1f))
                out.writeFloat((rgb.b / 255f).coerceIn(0f, 1f))
                out.writeShort(COLOR_TYPE_NORMAL.toInt())
            }

            // Group End
            out.writeShort(BLOCK_GROUP_END.toInt())
            out.writeInt(0)
            out.flush()
        }
        return baos.toByteArray()
    }

    private fun encodeUtf16BeNullTerminated(text: String): ByteArray =
        (text + "\u0000").toByteArray(Charsets.UTF_16BE)
}
