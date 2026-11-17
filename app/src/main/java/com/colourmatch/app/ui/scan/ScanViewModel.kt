package com.colourmatch.app.ui.scan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.colourmatch.app.core.color.ColorConverter
import com.colourmatch.app.core.color.LabColor
import com.colourmatch.app.core.color.RgbColor
import com.colourmatch.app.core.color.WhiteBalanceCalibration
import com.colourmatch.app.core.export.PaletteExporter
import com.colourmatch.app.data.catalog.PaintCatalogRepository
import com.colourmatch.app.data.local.MoodBoardRepository
import com.colourmatch.app.data.local.MoodBoardWithSwatches
import com.colourmatch.app.data.model.PaintMatch
import com.colourmatch.app.data.model.PaintSwatch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class ScanUiState(
    val sampledColor: RgbColor = RgbColor(128, 128, 128),
    val labColor: LabColor = ColorConverter.rgbToLab(RgbColor(128, 128, 128)),
    val topMatches: List<PaintMatch> = emptyList(),
    val calibration: WhiteBalanceCalibration = WhiteBalanceCalibration(),
    val isFrozen: Boolean = false,
    val isTorchEnabled: Boolean = false
)

@HiltViewModel
class ScanViewModel @Inject constructor(
    private val paintCatalogRepository: PaintCatalogRepository,
    private val moodBoardRepository: MoodBoardRepository,
    private val paletteExporter: PaletteExporter
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScanUiState())
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    val moodBoards: StateFlow<List<MoodBoardWithSwatches>> = moodBoardRepository
        .observeBoards()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    @Volatile
    private var lastRawColor: RgbColor = RgbColor(128, 128, 128)

    @Volatile
    private var lastMatchUpdateMs: Long = 0L

    init {
        refreshMatchesForColor(_uiState.value.sampledColor)
    }

    fun onFrameRgbSampled(r: Int, g: Int, b: Int) {
        val raw = RgbColor(r, g, b)
        lastRawColor = raw

        val currentState = _uiState.value
        if (currentState.isFrozen) return

        val calibrated = ColorConverter.applyWhiteBalance(raw, currentState.calibration)
        val lab = ColorConverter.rgbToLab(calibrated)

        _uiState.update { state ->
            state.copy(
                sampledColor = calibrated,
                labColor = lab
            )
        }

        // Throttle paint catalog ΔE00 matching slightly (~10Hz) while keeping color ring at 30fps
        val now = System.currentTimeMillis()
        if (now - lastMatchUpdateMs >= 100L) {
            lastMatchUpdateMs = now
            refreshMatchesForColor(calibrated)
        }
    }

    fun calibrateWhitePaper() {
        val newCalibration = ColorConverter.computeWhiteBalanceCalibration(lastRawColor)
        val calibrated = ColorConverter.applyWhiteBalance(lastRawColor, newCalibration)
        val lab = ColorConverter.rgbToLab(calibrated)
        _uiState.update { state ->
            state.copy(
                calibration = newCalibration,
                sampledColor = calibrated,
                labColor = lab
            )
        }
        refreshMatchesForColor(calibrated)
    }

    fun resetCalibration() {
        val reset = WhiteBalanceCalibration()
        val raw = lastRawColor
        val lab = ColorConverter.rgbToLab(raw)
        _uiState.update { state ->
            state.copy(
                calibration = reset,
                sampledColor = raw,
                labColor = lab
            )
        }
        refreshMatchesForColor(raw)
    }

    fun toggleFreeze() {
        _uiState.update { it.copy(isFrozen = !it.isFrozen) }
    }

    fun toggleTorch() {
        _uiState.update { it.copy(isTorchEnabled = !it.isTorchEnabled) }
    }

    fun saveCurrentToBoard(boardId: Long, role: String? = null) {
        val state = _uiState.value
        val topMatch = state.topMatches.firstOrNull()
        val color = state.sampledColor
        viewModelScope.launch {
            moodBoardRepository.addSwatch(
                boardId = boardId,
                hex = color.toHex(),
                name = topMatch?.swatch?.name ?: "Sampled ${color.toHex()}",
                brand = topMatch?.swatch?.brand,
                code = topMatch?.swatch?.code,
                role = role
            )
        }
    }

    fun createBoardAndSaveCurrent(boardName: String, roomType: String) {
        val state = _uiState.value
        val topMatch = state.topMatches.firstOrNull()
        val color = state.sampledColor
        viewModelScope.launch {
            val boardId = moodBoardRepository.createBoard(boardName, roomType)
            moodBoardRepository.addSwatch(
                boardId = boardId,
                hex = color.toHex(),
                name = topMatch?.swatch?.name ?: "Sampled ${color.toHex()}",
                brand = topMatch?.swatch?.brand,
                code = topMatch?.swatch?.code,
                role = null
            )
        }
    }

    fun exportPng(title: String, colors: List<Pair<String, RgbColor>>) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                paletteExporter.exportPngPaletteCard(title = title, colors = colors)
            }
            paletteExporter.shareFile(file, "image/png", "Share Palette Card")
        }
    }

    fun exportPdf(
        title: String,
        swatches: List<PaintSwatch>,
        colors: List<Pair<String, RgbColor>>
    ) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                paletteExporter.exportPdfSpecSheet(
                    title = title,
                    swatches = swatches,
                    customColors = colors
                )
            }
            paletteExporter.shareFile(file, "application/pdf", "Share Spec Sheet")
        }
    }

    fun exportAse(title: String, colors: List<Pair<String, RgbColor>>) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                paletteExporter.exportAseSwatchFile(title = title, colors = colors)
            }
            paletteExporter.shareFile(file, "application/octet-stream", "Share Adobe .ASE")
        }
    }

    private fun refreshMatchesForColor(color: RgbColor) {
        viewModelScope.launch {
            val matches = withContext(Dispatchers.Default) {
                paintCatalogRepository.findClosestMatches(color, limit = 5)
            }
            _uiState.update { it.copy(topMatches = matches) }
        }
    }
}
