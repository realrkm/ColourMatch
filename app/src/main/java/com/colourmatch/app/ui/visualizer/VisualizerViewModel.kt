package com.colourmatch.app.ui.visualizer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.colourmatch.app.core.color.RgbColor
import com.colourmatch.app.core.color.WallVisualizerEngine
import com.colourmatch.app.core.export.PaletteExporter
import com.colourmatch.app.data.catalog.PaintCatalogRepository
import com.colourmatch.app.data.model.PaintSwatch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import kotlin.math.max

data class VisualizerUiState(
    val originalBitmap: Bitmap? = null,
    val currentBitmap: Bitmap? = null,
    val undoStack: List<Bitmap> = emptyList(),
    val selectedColor: RgbColor = RgbColor(156, 175, 169),
    val selectedColorName: String = "Sea Salt",
    val selectedColorCode: String = "SW 6204",
    val tolerance: Float = 26f,
    val isProcessing: Boolean = false,
    val isComparingOriginal: Boolean = false,
    val usingSampleRoom: Boolean = true,
    val lastTapNormalized: Offset? = null,
    val quickPickSwatches: List<PaintSwatch> = emptyList(),
    val customInitialColor: RgbColor? = null,
    val statusMessage: String? = null
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canReset: Boolean get() = originalBitmap != null && currentBitmap != null && currentBitmap !== originalBitmap
}

@HiltViewModel
class VisualizerViewModel @Inject constructor(
    private val paintCatalogRepository: PaintCatalogRepository,
    private val paletteExporter: PaletteExporter
) : ViewModel() {

    private val _uiState = MutableStateFlow(VisualizerUiState())
    val uiState: StateFlow<VisualizerUiState> = _uiState.asStateFlow()

    init {
        loadQuickPickSwatches()
        loadSampleRoom()
    }

    private fun loadQuickPickSwatches() {
        val all = paintCatalogRepository.getAllSwatches()
        val curated = all.take(18)
        val first = curated.firstOrNull()
        _uiState.update { state ->
            state.copy(
                quickPickSwatches = curated,
                selectedColor = state.customInitialColor ?: first?.rgb ?: state.selectedColor,
                selectedColorName = if (state.customInitialColor != null) {
                    state.selectedColorName
                } else {
                    first?.name ?: state.selectedColorName
                },
                selectedColorCode = if (state.customInitialColor != null) {
                    state.selectedColorCode
                } else {
                    first?.let { "${it.brand} ${it.code}" } ?: state.selectedColorCode
                }
            )
        }
    }

    fun applyInitialColor(color: RgbColor?) {
        if (color == null) return
        val closest = paintCatalogRepository.findClosestMatches(color, 1).firstOrNull()
        val hex = String.format("#%02X%02X%02X", color.r, color.g, color.b)
        _uiState.update {
            it.copy(
                customInitialColor = color,
                selectedColor = color,
                selectedColorName = closest?.swatch?.name ?: "Selected Color",
                selectedColorCode = closest?.let { m -> "${m.swatch.brand} • ${m.swatch.code}" } ?: hex
            )
        }
    }

    fun loadSampleRoom() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            val sample = withContext(Dispatchers.Default) {
                generateSampleRoomBitmap(1080, 810)
            }
            _uiState.update {
                it.copy(
                    originalBitmap = sample,
                    currentBitmap = sample,
                    undoStack = emptyList(),
                    isProcessing = false,
                    usingSampleRoom = true,
                    lastTapNormalized = null
                )
            }
        }
    }

    fun selectSwatch(swatch: PaintSwatch) {
        _uiState.update {
            it.copy(
                selectedColor = swatch.rgb,
                selectedColorName = swatch.name,
                selectedColorCode = "${swatch.brand} • ${swatch.code}"
            )
        }
    }

    fun selectCustomColor(color: RgbColor) {
        val hex = String.format("#%02X%02X%02X", color.r, color.g, color.b)
        _uiState.update {
            it.copy(
                selectedColor = color,
                selectedColorName = "Selected Color",
                selectedColorCode = hex
            )
        }
    }

    fun updateTolerance(value: Float) {
        _uiState.update { it.copy(tolerance = value.coerceIn(8f, 60f)) }
    }

    fun setComparingOriginal(comparing: Boolean) {
        _uiState.update { it.copy(isComparingOriginal = comparing) }
    }

    fun onWallTap(normalizedX: Float, normalizedY: Float) {
        val current = _uiState.value.currentBitmap ?: return
        if (_uiState.value.isProcessing) return

        val targetColor = _uiState.value.selectedColor
        val tolerance = _uiState.value.tolerance
        val seedX = (normalizedX * current.width).toInt().coerceIn(0, current.width - 1)
        val seedY = (normalizedY * current.height).toInt().coerceIn(0, current.height - 1)

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessing = true,
                    lastTapNormalized = Offset(normalizedX, normalizedY)
                )
            }
            val recolored = withContext(Dispatchers.Default) {
                WallVisualizerEngine.recolorWall(
                    source = current,
                    seedX = seedX,
                    seedY = seedY,
                    targetColor = targetColor,
                    tolerance = tolerance
                )
            }
            _uiState.update { state ->
                val updatedUndo = (state.undoStack + current).takeLast(MAX_UNDO_STEPS)
                state.copy(
                    currentBitmap = recolored,
                    undoStack = updatedUndo,
                    isProcessing = false
                )
            }
        }
    }

    fun undo() {
        _uiState.update { state ->
            val previous = state.undoStack.lastOrNull() ?: return@update state
            state.copy(
                currentBitmap = previous,
                undoStack = state.undoStack.dropLast(1)
            )
        }
    }

    fun resetToOriginal() {
        _uiState.update { state ->
            val original = state.originalBitmap ?: return@update state
            state.copy(
                currentBitmap = original,
                undoStack = emptyList(),
                lastTapNormalized = null
            )
        }
    }

    fun loadPhotoFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            val decoded = withContext(Dispatchers.IO) {
                decodeScaledBitmap(context, uri, maxDimension = 1440)
            }
            if (decoded != null) {
                _uiState.update {
                    it.copy(
                        originalBitmap = decoded,
                        currentBitmap = decoded,
                        undoStack = emptyList(),
                        isProcessing = false,
                        usingSampleRoom = false,
                        lastTapNormalized = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        statusMessage = "Could not load selected image."
                    )
                }
            }
        }
    }

    fun loadCapturedBitmap(bitmap: Bitmap?) {
        if (bitmap == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            val scaled = withContext(Dispatchers.Default) {
                scaleBitmapIfNeeded(bitmap, maxDimension = 1440)
            }
            _uiState.update {
                it.copy(
                    originalBitmap = scaled,
                    currentBitmap = scaled,
                    undoStack = emptyList(),
                    isProcessing = false,
                    usingSampleRoom = false,
                    lastTapNormalized = null
                )
            }
        }
    }

    fun shareRecoloredPhoto(context: Context) {
        val bitmap = _uiState.value.currentBitmap ?: return
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                val dir = File(context.cacheDir, "shared_rooms").apply { mkdirs() }
                val outFile = File(dir, "colourmatch_room_${System.currentTimeMillis()}.png")
                FileOutputStream(outFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                outFile
            }
            paletteExporter.shareFile(file, "image/png", "Share Room Visualization")
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val largest = max(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (largest / sampleSize > maxDimension) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null
            scaleBitmapIfNeeded(raw, maxDimension)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDimension) {
            return if (bitmap.config == Bitmap.Config.ARGB_8888) bitmap
            else bitmap.copy(Bitmap.Config.ARGB_8888, false)
        }
        val ratio = maxDimension.toFloat() / maxSide.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    /**
     * Generates a realistic architectural living room bitmap with natural lighting gradients,
     * baseboard molding, sunlit window, framed artwork, sofa silhouette, and hardwood floor
     * so users can test wall recoloring immediately on startup.
     */
    private fun generateSampleRoomBitmap(width: Int, height: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = width.toFloat()
        val h = height.toFloat()
        val floorY = h * 0.76f
        val baseboardH = h * 0.042f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Main back wall with soft natural daylight gradient from left window
        paint.shader = LinearGradient(
            0f, 0f, w, floorY,
            intArrayOf(0xFFF0ECE4.toInt(), 0xFFE5E0D6.toInt(), 0xFFD6D0C5.toInt()),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, floorY, paint)
        paint.shader = null

        // Soft ceiling shadow along the top edge
        paint.shader = LinearGradient(
            0f, 0f, 0f, h * 0.08f,
            0x22000000, 0x00000000,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h * 0.08f, paint)
        paint.shader = null

        // Subtle diagonal window light beam across the wall
        val beamPath = Path().apply {
            moveTo(w * 0.24f, h * 0.10f)
            lineTo(w * 0.62f, h * 0.44f)
            lineTo(w * 0.56f, floorY)
            lineTo(w * 0.14f, floorY)
            close()
        }
        paint.shader = LinearGradient(
            w * 0.14f, h * 0.10f, w * 0.60f, floorY,
            0x28FFFFFF, 0x00FFFFFF,
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(beamPath, paint)
        paint.shader = null

        // 2. Hardwood floor with warm oak gradient & plank lines
        paint.shader = LinearGradient(
            0f, floorY, 0f, h,
            intArrayOf(0xFFAF8B67.toInt(), 0xFF96724F.toInt(), 0xFF7E5D3E.toInt()),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, floorY, w, h, paint)
        paint.shader = null

        paint.color = 0x334D341E
        paint.strokeWidth = 2f
        for (i in 1..6) {
            val y = floorY + (h - floorY) * (i / 7f)
            canvas.drawLine(0f, y, w, y, paint)
        }

        // 3. Crisp architectural baseboard molding
        val baseboardTop = floorY - baseboardH
        paint.color = 0xFFF7F5F0.toInt()
        canvas.drawRect(0f, baseboardTop, w, floorY, paint)
        paint.color = 0xFFDFDCD5.toInt()
        canvas.drawRect(0f, baseboardTop, w, baseboardTop + 4f, paint)
        paint.color = 0x26000000
        canvas.drawRect(0f, floorY - 3f, w, floorY, paint)

        // 4. Sunlit architectural window on the left
        val winLeft = w * 0.06f
        val winTop = h * 0.10f
        val winRight = w * 0.25f
        val winBottom = h * 0.56f

        // Window frame outer shadow
        paint.color = 0x28000000
        canvas.drawRoundRect(
            RectF(winLeft + 5f, winTop + 6f, winRight + 6f, winBottom + 8f),
            6f, 6f, paint
        )
        // Window trim
        paint.color = 0xFFFAF9F5.toInt()
        canvas.drawRect(winLeft - 10f, winTop - 10f, winRight + 10f, winBottom + 10f, paint)
        // Window glass sky gradient
        paint.shader = LinearGradient(
            winLeft, winTop, winRight, winBottom,
            intArrayOf(0xFFCFE4F2.toInt(), 0xFFEAF3F9.toInt(), 0xFFFFF8EC.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(winLeft, winTop, winRight, winBottom, paint)
        paint.shader = null

        // Window mullions
        paint.color = 0xFFFAF9F5.toInt()
        val midWinX = (winLeft + winRight) / 2f
        val midWinY = (winTop + winBottom) / 2f
        canvas.drawRect(midWinX - 4f, winTop, midWinX + 4f, winBottom, paint)
        canvas.drawRect(winLeft, midWinY - 4f, winRight, midWinY + 4f, paint)
        // Window sill
        paint.color = 0xFFF0EDE6.toInt()
        canvas.drawRect(winLeft - 16f, winBottom + 6f, winRight + 16f, winBottom + 18f, paint)

        // 5. Framed minimalist artwork centered above sofa
        val artLeft = w * 0.44f
        val artTop = h * 0.14f
        val artRight = w * 0.68f
        val artBottom = h * 0.42f

        // Frame drop shadow
        paint.color = 0x2A000000
        canvas.drawRect(artLeft + 6f, artTop + 8f, artRight + 6f, artBottom + 8f, paint)
        // Oak frame
        paint.color = 0xFF8D6A4A.toInt()
        canvas.drawRect(artLeft, artTop, artRight, artBottom, paint)
        // Cream mat board
        paint.color = 0xFFFAF8F4.toInt()
        canvas.drawRect(artLeft + 10f, artTop + 10f, artRight - 10f, artBottom - 10f, paint)
        // Inner canvas
        val innerL = artLeft + 28f
        val innerT = artTop + 28f
        val innerR = artRight - 28f
        val innerB = artBottom - 28f
        paint.color = 0xFFEFECE6.toInt()
        canvas.drawRect(innerL, innerT, innerR, innerB, paint)

        // Abstract geometric shapes inside artwork
        paint.color = 0xFFC57B57.toInt()
        canvas.drawCircle((innerL + innerR) * 0.54f, (innerT + innerB) * 0.44f, (innerR - innerL) * 0.23f, paint)
        paint.color = 0xFF3E5641.toInt()
        val artArch = RectF(innerL + 16f, (innerT + innerB) * 0.48f, innerR - 36f, innerB + 12f)
        canvas.save()
        canvas.clipRect(innerL, innerT, innerR, innerB)
        canvas.drawArc(artArch, 180f, 180f, true, paint)
        canvas.restore()

        // 6. Modern low-profile sofa silhouette in foreground
        val sofaLeft = w * 0.30f
        val sofaRight = w * 0.84f
        val sofaBottom = floorY + h * 0.05f
        val sofaSeatTop = h * 0.62f
        val sofaBackTop = h * 0.50f

        // Soft floor shadow under sofa
        paint.shader = RadialGradient(
            (sofaLeft + sofaRight) / 2f, sofaBottom + 8f, (sofaRight - sofaLeft) * 0.52f,
            0x44000000, 0x00000000, Shader.TileMode.CLAMP
        )
        canvas.drawOval(RectF(sofaLeft - 20f, sofaBottom - 16f, sofaRight + 20f, sofaBottom + 28f), paint)
        paint.shader = null

        // Tapered wooden legs
        paint.color = 0xFF5D422A.toInt()
        canvas.drawRect(sofaLeft + 28f, sofaBottom - 28f, sofaLeft + 42f, sofaBottom + 8f, paint)
        canvas.drawRect(sofaRight - 42f, sofaBottom - 28f, sofaRight - 28f, sofaBottom + 8f, paint)

        // Sofa backrest
        paint.color = 0xFF474B4E.toInt()
        canvas.drawRoundRect(
            RectF(sofaLeft + 18f, sofaBackTop, sofaRight - 18f, sofaSeatTop + 20f),
            24f, 24f, paint
        )
        // Back cushions
        paint.color = 0xFF54595D.toInt()
        val cushionW = (sofaRight - sofaLeft - 72f) / 3f
        for (i in 0..2) {
            val cl = sofaLeft + 30f + i * (cushionW + 6f)
            canvas.drawRoundRect(
                RectF(cl, sofaBackTop + 8f, cl + cushionW, sofaSeatTop + 12f),
                18f, 18f, paint
            )
        }

        // Accent throw pillow
        paint.color = 0xFFD4A373.toInt()
        canvas.drawRoundRect(
            RectF(sofaLeft + 46f, sofaBackTop + 26f, sofaLeft + 114f, sofaSeatTop + 10f),
            16f, 16f, paint
        )

        // Sofa base & armrests
        paint.color = 0xFF3C4043.toInt()
        canvas.drawRoundRect(
            RectF(sofaLeft, sofaSeatTop - 16f, sofaLeft + 44f, sofaBottom - 18f),
            18f, 18f, paint
        )
        canvas.drawRoundRect(
            RectF(sofaRight - 44f, sofaSeatTop - 16f, sofaRight, sofaBottom - 18f),
            18f, 18f, paint
        )
        canvas.drawRoundRect(
            RectF(sofaLeft + 16f, sofaSeatTop + 16f, sofaRight - 16f, sofaBottom - 18f),
            12f, 12f, paint
        )
        // Seat cushions
        paint.color = 0xFF5E6368.toInt()
        val seatW = (sofaRight - sofaLeft - 92f) / 2f
        canvas.drawRoundRect(
            RectF(sofaLeft + 44f, sofaSeatTop, sofaLeft + 44f + seatW, sofaSeatTop + 34f),
            12f, 12f, paint
        )
        canvas.drawRoundRect(
            RectF(sofaLeft + 48f + seatW, sofaSeatTop, sofaRight - 44f, sofaSeatTop + 34f),
            12f, 12f, paint
        )

        // 7. Side table & ceramic vase on the right
        val tableX = w * 0.90f
        val tableTop = h * 0.63f
        paint.color = 0xFF6B4C32.toInt()
        canvas.drawRect(tableX - 42f, tableTop, tableX + 42f, tableTop + 10f, paint)
        canvas.drawRect(tableX - 6f, tableTop + 10f, tableX + 6f, sofaBottom + 4f, paint)
        canvas.drawRoundRect(RectF(tableX - 24f, sofaBottom - 2f, tableX + 24f, sofaBottom + 6f), 4f, 4f, paint)

        // Ceramic vase
        paint.color = 0xFFEFECE6.toInt()
        canvas.drawRoundRect(RectF(tableX - 16f, tableTop - 38f, tableX + 16f, tableTop), 14f, 14f, paint)
        // Olive branch stem
        paint.color = 0xFF4F6D52.toInt()
        paint.strokeWidth = 3f
        canvas.drawLine(tableX, tableTop - 36f, tableX - 10f, tableTop - 86f, paint)
        canvas.drawLine(tableX, tableTop - 36f, tableX + 12f, tableTop - 78f, paint)
        canvas.drawOval(RectF(tableX - 22f, tableTop - 94f, tableX - 4f, tableTop - 78f), paint)
        canvas.drawOval(RectF(tableX + 4f, tableTop - 84f, tableX + 22f, tableTop - 68f), paint)

        return bitmap
    }

    private companion object {
        const val MAX_UNDO_STEPS = 10
    }
}
