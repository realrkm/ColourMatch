package com.colourmatch.app.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FormatPaint
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.colourmatch.app.core.color.ColorConverter
import com.colourmatch.app.core.color.HarmonyGenerator
import com.colourmatch.app.core.color.HarmonyPalette
import com.colourmatch.app.core.color.HarmonyType
import com.colourmatch.app.core.color.LightingPreset
import com.colourmatch.app.core.color.PaintSheen
import com.colourmatch.app.core.color.RgbColor
import com.colourmatch.app.data.local.MoodBoardWithSwatches
import com.colourmatch.app.data.model.PaintMatch
import com.colourmatch.app.data.model.PaintSwatch
import com.colourmatch.app.ui.theme.StudioMonoTypography
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Rich studio inspection sheet for a sampled or selected color.
 * Displays color space readouts, closest paint matches, lighting & sheen simulation,
 * color harmony generator (including 60-30-10 room rule), mood-board saving, and exports.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ColorDetailBottomSheet(
    rgb: RgbColor,
    matches: List<PaintMatch>,
    boards: List<MoodBoardWithSwatches>,
    onDismiss: () -> Unit,
    onVisualizeColor: (RgbColor) -> Unit,
    onSaveToBoard: (boardId: Long, role: String?) -> Unit,
    onCreateBoardAndSave: (boardName: String, roomType: String) -> Unit,
    onExportPng: (title: String, colors: List<Pair<String, RgbColor>>) -> Unit,
    onExportPdf: (title: String, swatches: List<PaintSwatch>, colors: List<Pair<String, RgbColor>>) -> Unit,
    onExportAse: (title: String, colors: List<Pair<String, RgbColor>>) -> Unit,
    modifier: Modifier = Modifier,
    initialMatch: PaintMatch? = matches.firstOrNull(),
    title: String? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val hex = remember(rgb) { rgb.toHex() }
    val hsl = remember(rgb) { ColorConverter.rgbToHsl(rgb) }
    val cmyk = remember(rgb) { ColorConverter.rgbToCmyk(rgb) }
    val lab = remember(rgb) { ColorConverter.rgbToLab(rgb) }
    val isLight = remember(rgb) { ColorConverter.isLightColor(rgb) }

    val topMatch = initialMatch ?: matches.firstOrNull()
    val displayTitle = title ?: topMatch?.swatch?.name ?: "Sampled Color"

    var selectedLighting by remember { mutableStateOf(LightingPreset.DAYLIGHT_6500K) }
    var selectedSheen by remember { mutableStateOf(PaintSheen.EGGSHELL) }
    val simulatedColor = remember(rgb, selectedLighting, selectedSheen) {
        ColorConverter.simulateLightingAndSheen(rgb, selectedLighting, selectedSheen)
    }

    var selectedHarmonyType by remember { mutableStateOf(HarmonyType.ROOM_60_30_10) }
    val harmonyPalette = remember(rgb, selectedHarmonyType) {
        HarmonyGenerator.generate(rgb, selectedHarmonyType)
    }

    var showBoardPicker by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }

    fun buildExportColors(): List<Pair<String, RgbColor>> {
        val list = mutableListOf(displayTitle to rgb)
        harmonyPalette.colors.forEachIndexed { idx, c ->
            if (c != rgb) {
                val role = harmonyPalette.roles.getOrNull(idx) ?: "${harmonyPalette.type.label} ${idx + 1}"
                list.add(role to c)
            }
        }
        return list
    }

    fun copyWithFeedback(label: String, value: String) {
        clipboardManager.setText(AnnotatedString(value))
        Toast.makeText(context, "$label copied: $value", Toast.LENGTH_SHORT).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp)
        ) {
            // 1. Color Hero Banner
            val heroComposeColor = Color(rgb.toArgb())
            val heroFg = if (isLight) Color(0xFF111318) else Color(0xFFF3F4F6)
            val heroSubFg = heroFg.copy(alpha = 0.78f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .background(heroComposeColor)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(heroFg.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = heroFg,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (topMatch != null) {
                        Text(
                            text = "${topMatch.swatch.brand} · ${topMatch.swatch.code}",
                            style = MaterialTheme.typography.labelMedium,
                            color = heroSubFg
                        )
                    }
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = heroFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = hex,
                        style = StudioMonoTypography.readoutMedium,
                        color = heroSubFg
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 2. Action Bar: Visualize on Wall, Save to Board, Export
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onVisualizeColor(rgb)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wallpaper,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Visualize", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { showBoardPicker = true },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save", maxLines = 1)
                    }

                    Box {
                        OutlinedButton(
                            onClick = { showExportMenu = true },
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileDownload,
                                contentDescription = "Export",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showExportMenu,
                            onDismissRequest = { showExportMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("PNG Palette Card") },
                                onClick = {
                                    showExportMenu = false
                                    onExportPng(displayTitle, buildExportColors())
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("PDF Spec Sheet") },
                                onClick = {
                                    showExportMenu = false
                                    onExportPdf(
                                        displayTitle,
                                        matches.map { it.swatch },
                                        buildExportColors()
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Adobe .ASE Swatch") },
                                onClick = {
                                    showExportMenu = false
                                    onExportAse(displayTitle, buildExportColors())
                                }
                            )
                        }
                    }
                }

                // 3. Color Space Readout Chips (Tap to copy)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Color Values", subtitle = "Tap any readout to copy")
                    val rgbStr = "rgb(${rgb.r}, ${rgb.g}, ${rgb.b})"
                    val hslStr = "${hsl.h.roundToInt()}°, ${hsl.s.roundToInt()}%, ${hsl.l.roundToInt()}%"
                    val cmykStr = "${cmyk.c}, ${cmyk.m}, ${cmyk.y}, ${cmyk.k}"
                    val labStr = String.format(Locale.US, "%.1f, %.1f, %.1f", lab.l, lab.a, lab.b)

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ColorValueChip(label = "HEX", value = hex) {
                            copyWithFeedback("HEX", hex)
                        }
                        ColorValueChip(label = "RGB", value = "${rgb.r}, ${rgb.g}, ${rgb.b}") {
                            copyWithFeedback("RGB", rgbStr)
                        }
                        ColorValueChip(label = "HSL", value = hslStr) {
                            copyWithFeedback("HSL", "hsl($hslStr)")
                        }
                        ColorValueChip(label = "CMYK", value = cmykStr) {
                            copyWithFeedback("CMYK", "cmyk($cmykStr)")
                        }
                        ColorValueChip(label = "CIELAB", value = labStr) {
                            copyWithFeedback("CIELAB", "lab($labStr)")
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // 4. Closest Paint Matches
                if (matches.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "Closest Paint Matches",
                            subtitle = "CIEDE2000 perceptual ranking"
                        )
                        matches.forEach { match ->
                            PaintMatchRow(
                                match = match,
                                onCopyHex = {
                                    copyWithFeedback(match.swatch.name, match.swatch.hex)
                                }
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                // 5. Lighting & Sheen Simulator
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        SectionHeader(
                            title = "Lighting & Sheen Simulator",
                            subtitle = "Compare under room Kelvin & finish"
                        )
                    }

                    // Side-by-side Original vs Simulated preview
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(76.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(76.dp)
                                .background(Color(rgb.toArgb()))
                                .padding(10.dp)
                        ) {
                            val origFg = if (ColorConverter.isLightColor(rgb)) Color(0xFF111318) else Color(0xFFF3F4F6)
                            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                Text(
                                    text = "Original (D65)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = origFg.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = hex,
                                    style = StudioMonoTypography.readoutSmall,
                                    color = origFg
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(76.dp)
                                .background(Color(simulatedColor.toArgb()))
                                .padding(10.dp)
                        ) {
                            val simFg = if (ColorConverter.isLightColor(simulatedColor)) Color(0xFF111318) else Color(0xFFF3F4F6)
                            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                Text(
                                    text = "${selectedLighting.label} · ${selectedSheen.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = simFg.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = simulatedColor.toHex(),
                                    style = StudioMonoTypography.readoutSmall,
                                    color = simFg
                                )
                            }
                        }
                    }

                    // Lighting temperature chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LightingPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = selectedLighting == preset,
                                onClick = { selectedLighting = preset },
                                label = { Text(preset.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    // Sheen chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaintSheen.entries.forEach { sheen ->
                            FilterChip(
                                selected = selectedSheen == sheen,
                                onClick = { selectedSheen = sheen },
                                label = { Text(sheen.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // 6. Color Harmony Generator
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        SectionHeader(
                            title = "Color Harmonies",
                            subtitle = "Curated schemes & 60-30-10 room rule"
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HarmonyType.entries.forEach { type ->
                            FilterChip(
                                selected = selectedHarmonyType == type,
                                onClick = { selectedHarmonyType = type },
                                label = { Text(type.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        harmonyPalette.colors.forEachIndexed { index, harmonyColor ->
                            val roleLabel = harmonyPalette.roles.getOrNull(index)
                            val harmonyHex = harmonyColor.toHex()
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { copyWithFeedback("Harmony HEX", harmonyHex) },
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .background(Color(harmonyColor.toArgb()))
                                    )
                                    Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (roleLabel != null) {
                                            Text(
                                                text = roleLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = harmonyHex,
                                            style = StudioMonoTypography.readoutSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBoardPicker) {
        SaveToMoodBoardDialog(
            moodBoards = boards,
            onDismiss = { showBoardPicker = false },
            onSelectBoard = { boardId ->
                onSaveToBoard(boardId, null)
                showBoardPicker = false
                Toast.makeText(context, "Saved to mood board", Toast.LENGTH_SHORT).show()
            },
            onCreateBoard = { boardName, roomType ->
                onCreateBoardAndSave(boardName, roomType)
                showBoardPicker = false
                Toast.makeText(context, "Created \"$boardName\" & saved swatch", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ColorValueChip(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = StudioMonoTypography.readoutSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copy $label",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
private fun PaintMatchRow(
    match: PaintMatch,
    onCopyHex: () -> Unit
) {
    val swatch = match.swatch
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onCopyHex),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(swatch.rgb.toArgb()))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = swatch.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${swatch.brand} · ${swatch.code} · LRV ${swatch.lrv}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            DeltaEBadge(deltaE = match.deltaE, compact = true)
        }
    }
}

@Composable
private fun SaveToMoodBoardDialog(
    moodBoards: List<MoodBoardWithSwatches>,
    onDismiss: () -> Unit,
    onSelectBoard: (Long) -> Unit,
    onCreateBoard: (name: String, roomType: String) -> Unit
) {
    var creatingNew by remember { mutableStateOf(moodBoards.isEmpty()) }
    var boardName by remember { mutableStateOf("") }
    var selectedRoom by remember { mutableStateOf("Living Room") }
    val roomTypes = remember {
        listOf("Living Room", "Bedroom", "Kitchen", "Bathroom", "Office", "Exterior")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = {
            Text(
                text = if (creatingNew) "New Mood Board" else "Save to Mood Board",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!creatingNew && moodBoards.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        moodBoards.forEach { item ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onSelectBoard(item.board.id) },
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = item.board.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "${item.board.roomType} · ${item.swatches.size} swatches",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.FormatPaint,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    TextButton(
                        onClick = { creatingNew = true },
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Create new mood board")
                    }
                } else {
                    OutlinedTextField(
                        value = boardName,
                        onValueChange = { boardName = it },
                        label = { Text("Board name") },
                        placeholder = { Text("e.g., Warm Minimalist Den") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Room type",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        roomTypes.forEach { room ->
                            FilterChip(
                                selected = selectedRoom == room,
                                onClick = { selectedRoom = room },
                                label = { Text(room) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (creatingNew) {
                Button(
                    onClick = {
                        val trimmed = boardName.trim()
                        if (trimmed.isNotEmpty()) {
                            onCreateBoard(trimmed, selectedRoom)
                        }
                    },
                    enabled = boardName.trim().isNotEmpty()
                ) {
                    Text("Create & Save")
                }
            }
        },
        dismissButton = {
            Row {
                if (creatingNew && moodBoards.isNotEmpty()) {
                    TextButton(onClick = { creatingNew = false }) {
                        Text("Back")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
