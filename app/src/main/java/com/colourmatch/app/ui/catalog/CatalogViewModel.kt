package com.colourmatch.app.ui.catalog

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.colourmatch.app.core.color.RgbColor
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

data class CatalogUiState(
    val query: String = "",
    val selectedBrand: String = "All",
    val brands: List<String> = DEFAULT_BRANDS,
    val swatches: List<PaintSwatch> = emptyList(),
    val selectedSwatch: PaintSwatch? = null,
    val selectedSwatchMatches: List<PaintMatch> = emptyList()
) {
    companion object {
        val DEFAULT_BRANDS = listOf(
            "All",
            "Sherwin-Williams",
            "Benjamin Moore",
            "Behr",
            "RAL Classic",
            "Standard"
        )
    }
}

@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val paintCatalogRepository: PaintCatalogRepository,
    private val moodBoardRepository: MoodBoardRepository,
    private val paletteExporter: PaletteExporter
) : ViewModel() {

    private val _uiState = MutableStateFlow(CatalogUiState())
    val uiState: StateFlow<CatalogUiState> = _uiState.asStateFlow()

    val boards: StateFlow<List<MoodBoardWithSwatches>> = moodBoardRepository
        .observeBoards()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        loadCatalog()
    }

    private fun loadCatalog() {
        val repoBrands = paintCatalogRepository.getBrands()
        val combinedBrands = (CatalogUiState.DEFAULT_BRANDS + repoBrands).distinct()
        val allSwatches = paintCatalogRepository.getAllSwatches()
        _uiState.update {
            it.copy(
                brands = combinedBrands,
                swatches = allSwatches
            )
        }
    }

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query) }
        applyFilters()
    }

    fun onBrandSelected(brand: String) {
        _uiState.update { it.copy(selectedBrand = brand) }
        applyFilters()
    }

    fun clearFilters() {
        _uiState.update { it.copy(query = "", selectedBrand = "All") }
        applyFilters()
    }

    private fun applyFilters() {
        val state = _uiState.value
        val brandFilter = state.selectedBrand.takeUnless { it == "All" }
        val trimmedQuery = state.query.trim()

        val results = paintCatalogRepository.search(trimmedQuery, brandFilter).let { baseResults ->
            if (trimmedQuery.isEmpty() || baseResults.isNotEmpty()) {
                baseResults
            } else {
                // Fallback HEX matching in case repository.search only checks name & code
                val normalizedHex = trimmedQuery.removePrefix("#").lowercase()
                paintCatalogRepository.getAllSwatches().filter { swatch ->
                    val brandOk = brandFilter == null || swatch.brand.equals(brandFilter, ignoreCase = true)
                    val hexOk = swatch.hex.removePrefix("#").lowercase().contains(normalizedHex)
                    brandOk && hexOk
                }
            }
        }
        _uiState.update { it.copy(swatches = results) }
    }

    fun onSwatchClick(swatch: PaintSwatch) {
        _uiState.update { it.copy(selectedSwatch = swatch, selectedSwatchMatches = emptyList()) }
        viewModelScope.launch {
            val matches = withContext(Dispatchers.Default) {
                paintCatalogRepository.findClosestMatches(swatch.rgb, 5)
            }
            _uiState.update { it.copy(selectedSwatchMatches = matches) }
        }
    }

    fun dismissDetailSheet() {
        _uiState.update { it.copy(selectedSwatch = null, selectedSwatchMatches = emptyList()) }
    }

    fun saveSelectedToBoard(boardId: Long, role: String?) {
        val swatch = _uiState.value.selectedSwatch ?: return
        viewModelScope.launch {
            moodBoardRepository.addSwatch(
                boardId = boardId,
                hex = swatch.hex,
                name = swatch.name,
                brand = swatch.brand,
                code = swatch.code,
                role = role
            )
        }
    }

    fun createBoardAndSaveSelected(boardName: String, roomType: String) {
        val swatch = _uiState.value.selectedSwatch ?: return
        viewModelScope.launch {
            val boardId = moodBoardRepository.createBoard(boardName, roomType)
            moodBoardRepository.addSwatch(
                boardId = boardId,
                hex = swatch.hex,
                name = swatch.name,
                brand = swatch.brand,
                code = swatch.code,
                role = "60%"
            )
        }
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
