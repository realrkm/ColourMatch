package com.colourmatch.app.data.presets

import com.colourmatch.app.core.color.ColorConverter
import com.colourmatch.app.core.color.RgbColor

data class PresetSwatch(
    val name: String,
    val brand: String,
    val code: String,
    val hex: String,
    val role: String
) {
    val rgb: RgbColor
        get() = ColorConverter.hexToRgb(hex) ?: RgbColor(128, 128, 128)
}

enum class PresetTargetWorkflow {
    SCAN,
    VISUALIZER,
    CATALOG,
    BOARDS
}

data class UseCasePreset(
    val id: String,
    val title: String,
    val category: String,
    val summary: String,
    val workflowSteps: List<String>,
    val roomType: String,
    val targetWorkflow: PresetTargetWorkflow,
    val wallColorIndex: Int = 0,
    val swatches: List<PresetSwatch>
)

object StudioPresets {

    val categories: List<String> = listOf(
        "All",
        "Room Palette",
        "Wall Preview",
        "Lighting Check",
        "Camera Match",
        "Client Handoff"
    )

    val all: List<UseCasePreset> = listOf(
        UseCasePreset(
            id = "living_60_30_10",
            title = "Organic Living Room (60-30-10)",
            category = "Room Palette",
            summary = "Balanced warm greige walls (60%), muted sage cabinetry or drapery (30%), and warm terracotta accents (10%).",
            workflowSteps = listOf(
                "Apply Agreeable Gray to main walls in Visualizer",
                "Pair with Sea Salt textiles & shelving",
                "Use Cavern Clay for throw pillows or accent art"
            ),
            roomType = "Living Room",
            targetWorkflow = PresetTargetWorkflow.VISUALIZER,
            wallColorIndex = 0,
            swatches = listOf(
                PresetSwatch("Agreeable Gray", "Sherwin-Williams", "SW 7029", "#D1CBC1", "60% Dominant"),
                PresetSwatch("Sea Salt", "Sherwin-Williams", "SW 6204", "#9CAFA9", "30% Secondary"),
                PresetSwatch("Cavern Clay", "Sherwin-Williams", "SW 7701", "#AA6F59", "10% Accent")
            )
        ),
        UseCasePreset(
            id = "north_room_warmth",
            title = "North-Facing Room Warmth Check",
            category = "Lighting Check",
            summary = "Counteract cool north daylight by comparing creamy whites under Warm 2700K, Neutral 4000K, and Daylight 6500K.",
            workflowSteps = listOf(
                "Inspect Alabaster or Swiss Coffee in Detail Sheet",
                "Toggle 2700K vs 6500K in the Lighting Simulator",
                "Compare Matte vs Eggshell sheen before buying"
            ),
            roomType = "Bedroom",
            targetWorkflow = PresetTargetWorkflow.VISUALIZER,
            wallColorIndex = 0,
            swatches = listOf(
                PresetSwatch("Alabaster", "Sherwin-Williams", "SW 7008", "#EDEAE0", "60% Dominant"),
                PresetSwatch("Swiss Coffee", "Benjamin Moore", "OC-45", "#EAE6DC", "30% Secondary"),
                PresetSwatch("Revere Pewter", "Benjamin Moore", "HC-172", "#CCC7BC", "10% Accent")
            )
        ),
        UseCasePreset(
            id = "accent_wall_trim",
            title = "Dramatic Accent Wall & Crisp Trim",
            category = "Wall Preview",
            summary = "Test a bold Hale Navy feature wall against crisp Chantilly Lace trim without lifting a paintbrush.",
            workflowSteps = listOf(
                "Tap the main wall in Visualizer with Hale Navy",
                "Use Hold-to-Compare to check room contrast",
                "Adjust Edge Tolerance around windows & baseboards"
            ),
            roomType = "Studio",
            targetWorkflow = PresetTargetWorkflow.VISUALIZER,
            wallColorIndex = 0,
            swatches = listOf(
                PresetSwatch("Hale Navy", "Benjamin Moore", "HC-154", "#3E4A59", "60% Dominant"),
                PresetSwatch("Chantilly Lace", "Benjamin Moore", "OC-65", "#F5F6F2", "30% Secondary"),
                PresetSwatch("Brass Ochre", "Standard", "STD-042", "#C29243", "10% Accent")
            )
        ),
        UseCasePreset(
            id = "fabric_rug_match",
            title = "Fabric, Rug & Sofa Color Match",
            category = "Camera Match",
            summary = "Turn your camera into a calibrated spectrophotometer to match upholstery or rug tones to real paint codes.",
            workflowSteps = listOf(
                "Point a white sheet of paper at the reticle & tap Calibrate",
                "Aim the reticle at your fabric or wood sample",
                "Freeze the reading to view top CIEDE2000 paint matches"
            ),
            roomType = "Living Room",
            targetWorkflow = PresetTargetWorkflow.SCAN,
            wallColorIndex = 1,
            swatches = listOf(
                PresetSwatch("Aegean Teal", "Benjamin Moore", "2136-40", "#6B8E92", "60% Dominant"),
                PresetSwatch("Edgecomb Gray", "Benjamin Moore", "HC-173", "#D7D2C7", "30% Secondary"),
                PresetSwatch("Wrought Iron", "Benjamin Moore", "2124-10", "#3B3D3F", "10% Accent")
            )
        ),
        UseCasePreset(
            id = "kitchen_cabinet_balance",
            title = "Kitchen Cabinetry & Linen Balance",
            category = "Wall Preview",
            summary = "Preview eucalyptus green lower cabinets paired with warm linen walls and matte charcoal hardware.",
            workflowSteps = listOf(
                "Save this 3-swatch board for your kitchen remodel",
                "Preview Evergreen Fog or Backwoods on wall/cabinet areas",
                "Verify LRV values in the Catalog tab"
            ),
            roomType = "Kitchen",
            targetWorkflow = PresetTargetWorkflow.VISUALIZER,
            wallColorIndex = 0,
            swatches = listOf(
                PresetSwatch("Evergreen Fog", "Sherwin-Williams", "SW 9130", "#8D968A", "60% Dominant"),
                PresetSwatch("Pure White", "Sherwin-Williams", "SW 7005", "#EFEFE9", "30% Secondary"),
                PresetSwatch("Iron Ore", "Sherwin-Williams", "SW 7069", "#434341", "10% Accent")
            )
        ),
        UseCasePreset(
            id = "contractor_spec_handoff",
            title = "Designer & Contractor Spec Handoff",
            category = "Client Handoff",
            summary = "Create a ready-to-share room palette and export PNG mood cards, PDF spec sheets, or Adobe .ASE swatches.",
            workflowSteps = listOf(
                "Save this preset to create a structured Room Board",
                "Open Boards and tap Share / Export",
                "Send PNG card to clients or PDF / .ASE to contractors"
            ),
            roomType = "Dining Room",
            targetWorkflow = PresetTargetWorkflow.BOARDS,
            wallColorIndex = 0,
            swatches = listOf(
                PresetSwatch("Accessible Beige", "Sherwin-Williams", "SW 7036", "#CFC7B8", "60% Dominant"),
                PresetSwatch("Urbane Bronze", "Sherwin-Williams", "SW 7048", "#54504A", "30% Secondary"),
                PresetSwatch("Naval", "Sherwin-Williams", "SW 6244", "#2F3D4C", "10% Accent")
            )
        )
    )
}
