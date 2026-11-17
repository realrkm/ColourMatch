package com.colourmatch.app.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.colourmatch.app.data.local.MoodBoardRepository
import com.colourmatch.app.data.presets.UseCasePreset
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PresetsViewModel @Inject constructor(
    private val moodBoardRepository: MoodBoardRepository
) : ViewModel() {

    fun savePresetAsBoard(
        preset: UseCasePreset,
        onSaved: (String) -> Unit
    ) {
        viewModelScope.launch {
            val boardId = moodBoardRepository.createBoard(
                name = preset.title,
                roomType = preset.roomType
            )
            preset.swatches.forEach { swatch ->
                moodBoardRepository.addSwatch(
                    boardId = boardId,
                    hex = swatch.hex,
                    name = swatch.name,
                    brand = swatch.brand,
                    code = swatch.code,
                    role = swatch.role
                )
            }
            onSaved(preset.title)
        }
    }
}
