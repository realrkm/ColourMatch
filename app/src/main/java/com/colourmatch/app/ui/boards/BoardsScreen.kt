package com.colourmatch.app.ui.boards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.colourmatch.app.core.color.RgbColor
import com.colourmatch.app.data.local.MoodBoardWithSwatches
import com.colourmatch.app.data.local.SavedSwatchEntity
import com.colourmatch.app.data.model.PaintMatch
import com.colourmatch.app.data.model.PaintSwatch
import com.colourmatch.app.ui.components.ColorDetailBottomSheet

private val ROOM_TYPES = listOf(
    "Living Room",
    "Bedroom",
    "Kitchen",
    "Exterior",
    "Studio",
    "Dining Room"
)

@Composable
fun BoardsScreen(
    onVisualizeColor: (RgbColor) -> Unit,
    viewModel: BoardsViewModel = hiltViewModel()
) {
    val boards by viewModel.boards.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Room Mood Boards",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Curate 60-30-10 palettes by space",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FilledTonalButton(
                onClick = viewModel::openCreateDialog,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "New Room Board",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (boards.isEmpty()) {
            EmptyBoardsState(
                onCreateClick = viewModel::openCreateDialog,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(boards, key = { it.board.id }) { boardWithSwatches ->
                    MoodBoardCard(
                        boardWithSwatches = boardWithSwatches,
                        onSwatchClick = viewModel::onSavedSwatchClick,
                        onDeleteSwatch = viewModel::deleteSwatch,
                        onDeleteBoard = { viewModel.deleteBoard(boardWithSwatches.board.id) },
                        onExportPng = { viewModel.exportBoardPng(context, boardWithSwatches) },
                        onExportPdf = { viewModel.exportBoardPdf(context, boardWithSwatches) },
                        onExportAse = { viewModel.exportBoardAse(context, boardWithSwatches) }
                    )
                }
            }
        }
    }

    if (uiState.showCreateDialog) {
        CreateBoardDialog(
            onDismiss = viewModel::dismissCreateDialog,
            onConfirm = viewModel::createBoard
        )
    }

    val selectedSaved = uiState.selectedSwatch
    if (selectedSaved != null) {
        val rgb = com.colourmatch.app.core.color.ColorConverter.hexToRgb(selectedSaved.hex) ?: RgbColor(128, 128, 128)
        val initialMatch = uiState.selectedSwatchMatches.firstOrNull() ?: PaintMatch(
            swatch = PaintSwatch(
                id = "${selectedSaved.brand ?: "CUSTOM"}_${selectedSaved.code ?: selectedSaved.hex}",
                brand = selectedSaved.brand ?: "Custom",
                code = selectedSaved.code ?: selectedSaved.hex,
                name = selectedSaved.name,
                hex = selectedSaved.hex,
                family = "Saved",
                lrv = (com.colourmatch.app.core.color.ColorConverter.relativeLuminance(rgb) * 100).toInt()
            ),
            deltaE = 0.0
        )

        ColorDetailBottomSheet(
            rgb = rgb,
            initialMatch = initialMatch,
            matches = uiState.selectedSwatchMatches,
            boards = boards,
            onDismiss = viewModel::dismissDetailSheet,
            onSaveToBoard = { boardId, role ->
                viewModel.saveSelectedToBoard(boardId, role)
            },
            onCreateBoardAndSave = { boardName, roomType ->
                viewModel.createBoardAndSaveSelected(boardName, roomType)
            },
            onExportPng = { title, colors ->
                viewModel.exportPng(context, title, colors)
            },
            onExportPdf = { title, swatches, colors ->
                viewModel.exportPdf(context, title, swatches, colors)
            },
            onExportAse = { title, colors ->
                viewModel.exportAse(context, title, colors)
            },
            onVisualizeColor = { color ->
                viewModel.dismissDetailSheet()
                onVisualizeColor(color)
            }
        )
    }
}

@Composable
private fun EmptyBoardsState(
    onCreateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.size(76.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.DashboardCustomize,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No Room Mood Boards Yet",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Organize your wall, trim, and accent shades by room and export studio-ready spec sheets.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(onClick = onCreateClick) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("New Room Board")
            }
        }
    }
}

@Composable
private fun MoodBoardCard(
    boardWithSwatches: MoodBoardWithSwatches,
    onSwatchClick: (SavedSwatchEntity) -> Unit,
    onDeleteSwatch: (Long) -> Unit,
    onDeleteBoard: () -> Unit,
    onExportPng: () -> Unit,
    onExportPdf: () -> Unit,
    onExportAse: () -> Unit
) {
    val board = boardWithSwatches.board
    val swatches = boardWithSwatches.swatches
    var showExportMenu by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = board.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = board.roomType,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (swatches.size == 1) "1 saved shade" else "${swatches.size} saved shades",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        IconButton(
                            onClick = { showExportMenu = true },
                            enabled = swatches.isNotEmpty()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share or export board"
                            )
                        }
                        DropdownMenu(
                            expanded = showExportMenu,
                            onDismissRequest = { showExportMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("PNG Palette Card") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Image, contentDescription = null)
                                },
                                onClick = {
                                    showExportMenu = false
                                    onExportPng()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("PDF Spec Sheet") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Description, contentDescription = null)
                                },
                                onClick = {
                                    showExportMenu = false
                                    onExportPdf()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Adobe .ASE Swatch") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Palette, contentDescription = null)
                                },
                                onClick = {
                                    showExportMenu = false
                                    onExportAse()
                                }
                            )
                        }
                    }

                    IconButton(onClick = onDeleteBoard) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete board",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (swatches.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No swatches saved yet. Tap any paint in Catalog or Camera to add it here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                // Horizontal Proportional Swatch Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            0.5.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    swatches.forEach { swatch ->
                        val weight = when {
                            swatch.role?.contains("60") == true -> 6f
                            swatch.role?.contains("30") == true -> 3f
                            swatch.role?.contains("10") == true -> 1.5f
                            else -> 2f
                        }
                        val stripRgb = com.colourmatch.app.core.color.ColorConverter.hexToRgb(swatch.hex) ?: RgbColor(128, 128, 128)
                        Box(
                            modifier = Modifier
                                .weight(weight)
                                .fillMaxHeight()
                                .background(Color(stripRgb.r, stripRgb.g, stripRgb.b))
                                .clickable { onSwatchClick(swatch) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Detailed Swatch Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(swatches, key = { it.id }) { swatch ->
                        SavedSwatchChip(
                            swatch = swatch,
                            onClick = { onSwatchClick(swatch) },
                            onDelete = { onDeleteSwatch(swatch.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedSwatchChip(
    swatch: SavedSwatchEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val swatchRgb = com.colourmatch.app.core.color.ColorConverter.hexToRgb(swatch.hex) ?: RgbColor(128, 128, 128)
    val chipColor = Color(swatchRgb.r, swatchRgb.g, swatchRgb.b)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .width(136.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .background(chipColor)
                    .padding(6.dp)
            ) {
                if (!swatch.role.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.62f),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = swatch.role,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDelete)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove swatch",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(
                    text = swatch.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${swatch.brand} • ${swatch.code}".trim(' ', '•'),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateBoardDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, roomType: String) -> Unit
) {
    var boardName by remember { mutableStateOf("") }
    var selectedRoomType by remember { mutableStateOf(ROOM_TYPES.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "New Room Mood Board",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = boardName,
                    onValueChange = { boardName = it },
                    label = { Text("Board Name") },
                    placeholder = { Text("e.g. Sunlit Living Room") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Room Type",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ROOM_TYPES.forEach { roomType ->
                        FilterChip(
                            selected = selectedRoomType == roomType,
                            onClick = { selectedRoomType = roomType },
                            label = { Text(roomType) },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(boardName, selectedRoomType) },
                enabled = boardName.trim().isNotEmpty()
            ) {
                Text("Create Board")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
