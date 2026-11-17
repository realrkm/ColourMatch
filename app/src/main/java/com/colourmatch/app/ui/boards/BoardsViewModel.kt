package com.colourmatch.app.ui.boards

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.colourmatch.app.core.color.ColorConverter
import com.colourmatch.app.core.color.RgbColor
import com.colourmatch.app.core.export.PaletteExporter
import com.colourmatch.app.data.catalog.PaintCatalogRepository
import com.colourmatch.app.data.local.MoodBoardRepository
import com.colourmatch.app.data.local.MoodBoardWithSwatches
import com.colourmatch.app.data.local.SavedSwatchEntity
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

data class BoardsUiState(
    val showCreateDialog: Boolean = false,
    val selectedSwatch: SavedSwatchEntity? = null,
    val selectedSwatchMatches: List<PaintMatch> = emptyList()
)

@HiltViewModel
class BoardsViewModel @Inject constructor(
    private val moodBoardRepository: MoodBoardRepository,
    private val paintCatalogRepository: PaintCatalogRepository,
    private val paletteExporter: PaletteExporter
) : ViewModel() {

    val boards: StateFlow<List<MoodBoardWithSwatches>> = moodBoardRepository
        .observeBoards()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _uiState = MutableStateFlow(BoardsUiState())
    val uiState: StateFlow<BoardsUiState> = _uiState.asStateFlow()

    fun openCreateDialog() {
        _uiState.update { it.copy(showCreateDialog = true) }
    }

    fun dismissCreateDialog() {
        _uiState.update { it.copy(showCreateDialog = false) }
    }

    fun createBoard(name: String, roomType: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            moodBoardRepository.createBoard(trimmed, roomType)
            _uiState.update { it.copy(showCreateDialog = false) }
        }
    }

    fun deleteBoard(boardId: Long) {
        viewModelScope.launch {
            moodBoardRepository.deleteBoard(boardId)
        }
    }

    fun deleteSwatch(swatchId: Long) {
        viewModelScope.launch {
            moodBoardRepository.removeSwatch(swatchId)
        }
    }

    fun onSavedSwatchClick(swatch: SavedSwatchEntity) {
        val rgb = ColorConverter.hexToRgb(swatch.hex) ?: RgbColor(128, 128, 128)
        _uiState.update { it.copy(selectedSwatch = swatch, selectedSwatchMatches = emptyList()) }
        viewModelScope.launch {
            val matches = withContext(Dispatchers.Default) {
                paintCatalogRepository.findClosestMatches(rgb, 5)
            }
            _uiState.update { it.copy(selectedSwatchMatches = matches) }
        }
    }

    fun dismissDetailSheet() {
        _uiState.update { it.copy(selectedSwatch = null, selectedSwatchMatches = emptyList()) }
    }

    fun saveSelectedToBoard(boardId: Long, role: String?) {
        val saved = _uiState.value.selectedSwatch ?: return
        viewModelScope.launch {
            moodBoardRepository.addSwatch(
                boardId = boardId,
                hex = saved.hex,
                name = saved.name,
                brand = saved.brand,
                code = saved.code,
                role = role
            )
        }
    }

    fun createBoardAndSaveSelected(boardName: String, roomType: String) {
        val saved = _uiState.value.selectedSwatch ?: return
        viewModelScope.launch {
            val boardId = moodBoardRepository.createBoard(boardName, roomType)
            moodBoardRepository.addSwatch(
                boardId = boardId,
                hex = saved.hex,
                name = saved.name,
                brand = saved.brand,
                code = saved.code,
                role = "60%"
            )
        }
    }

    fun exportBoardPng(context: Context, boardWithSwatches: MoodBoardWithSwatches) {
        if (boardWithSwatches.swatches.isEmpty()) return
        val colors = boardWithSwatches.swatches.map { swatch ->
            swatch.name to (ColorConverter.hexToRgb(swatch.hex) ?: RgbColor(128, 128, 128))
        }
        exportPng(context, boardWithSwatches.board.name, colors)
    }

    fun exportBoardPdf(context: Context, boardWithSwatches: MoodBoardWithSwatches) {
        if (boardWithSwatches.swatches.isEmpty()) return
        val colors = boardWithSwatches.swatches.map { swatch ->
            swatch.name to (ColorConverter.hexToRgb(swatch.hex) ?: RgbColor(128, 128, 128))
        }
        val paintSwatches = boardWithSwatches.swatches.map { saved ->
            val rgb = ColorConverter.hexToRgb(saved.hex) ?: RgbColor(128, 128, 128)
            paintCatalogRepository.findClosestMatches(rgb, 1).firstOrNull()?.swatch
                ?: PaintSwatch(
                    id = "${saved.brand ?: "CUSTOM"}_${saved.code ?: saved.hex}",
                    brand = saved.brand ?: "Custom",
                    code = saved.code ?: saved.hex,
                    name = saved.name,
                    hex = saved.hex,
                    family = "Saved",
                    lrv = (ColorConverter.relativeLuminance(rgb) * 100).toInt()
                )
        }
        exportPdf(context, boardWithSwatches.board.name, paintSwatches, colors)
    }

    fun exportBoardAse(context: Context, boardWithSwatches: MoodBoardWithSwatches) {
        if (boardWithSwatches.swatches.isEmpty()) return
        val colors = boardWithSwatches.swatches.map { swatch ->
            swatch.name to (ColorConverter.hexToRgb(swatch.hex) ?: RgbColor(128, 128, 128))
        }
        exportAse(context, boardWithSwatches.board.name, colors)
    }

    fun exportPng(context: Context, title: String, colors: List<Pair<String, RgbColor>>) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                paletteExporter.exportPngPaletteCard(title, colors)
            }
            paletteExporter.shareFile(file, "image/png", "Share Palette Card")
        }
    }

    fun exportPdf(
        context: Context,
        title: String,
        swatches: List<PaintSwatch>,
        colors: List<Pair<String, RgbColor>>
    ) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                paletteExporter.exportPdfSpecSheet(title, swatches, colors)
            }
            paletteExporter.shareFile(file, "application/pdf", "Share Spec Sheet")
        }
    }

    fun exportAse(context: Context, title: String, colors: List<Pair<String, RgbColor>>) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                paletteExporter.exportAseSwatchFile(title, colors)
            }
            paletteExporter.shareFile(file, "application/octet-stream", "Share Adobe .ASE")
        }
    }
}
