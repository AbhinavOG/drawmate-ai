package com.example.data.local

import android.graphics.Color
import kotlin.math.abs
import kotlin.math.roundToInt

// ============================================================
// SYMMETRY TOOLS
// ============================================================

enum class SymmetryMode(val label: String, val description: String) {
    NONE("None", "No symmetry"),
    VERTICAL("Vertical", "Mirror left-right"),
    HORIZONTAL("Horizontal", "Mirror top-bottom"),
    RADIAL_4("Radial 4", "4-way rotational symmetry"),
    RADIAL_6("Radial 6", "6-way rotational symmetry"),
    RADIAL_8("Radial 8", "8-way rotational symmetry"),
}

data class SymmetryConfig(
    val mode: SymmetryMode = SymmetryMode.NONE,
    val centerX: Float = 0.5f, // normalized 0..1
    val centerY: Float = 0.5f,
    val angleOffset: Float = 0f, // degrees for radial
    val isEnabled: Boolean = false,
) {
    fun withMode(newMode: SymmetryMode): SymmetryConfig = copy(mode = newMode, isEnabled = newMode != SymmetryMode.NONE)
    fun withCenter(x: Float, y: Float): SymmetryConfig = copy(centerX = x.coerceIn(0f, 1f), centerY = y.coerceIn(0f, 1f))
    fun withAngleOffset(degrees: Float): SymmetryConfig = copy(angleOffset = degrees % 360f)
    fun toggle(): SymmetryConfig = copy(isEnabled = !isEnabled)
}

// ============================================================
// ADVANCED BRUSH SYSTEM
// ============================================================

enum class BrushCategory(val label: String) {
    DRY_MEDIA("Dry Media"),
    WET_MEDIA("Wet Media"),
    INK("Ink"),
    SPECIAL("Special"),
}

data class BrushPreset(
    val id: String,
    val name: String,
    val tool: DrawingTool,
    val sizeDp: Float,
    val opacity: Float,
    val hardness: Float, // 0..1 (0 = soft, 1 = hard)
    val texture: Float,
    val colorArgb: Long,
    val category: BrushCategory,
    val isCustom: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun toStrokeConfig(): StrokeConfig = StrokeConfig(
        tool = tool,
        sizeDp = sizeDp,
        opacity = opacity,
        hardness = hardness,
        texture = texture,
        colorArgb = colorArgb,
    )
}

data class StrokeConfig(
    val tool: DrawingTool = DrawingTool.PENCIL,
    val sizeDp: Float = DrawingTool.PENCIL.defaultSize,
    val opacity: Float = DrawingTool.PENCIL.defaultOpacity,
    val hardness: Float = 0.5f,
    val texture: Float = DrawingTool.PENCIL.defaultTexture,
    val colorArgb: Long = 0xFF1C1B19,
) {
    fun withTool(t: DrawingTool): StrokeConfig {
        val base = copy(tool = t)
        // Apply tool defaults when switching
        if (t != tool) {
            return base.copy(
                sizeDp = t.defaultSize,
                opacity = t.defaultOpacity,
                texture = t.defaultTexture,
                hardness = if (t == DrawingTool.CHARCOAL || t == DrawingTool.SOFT_PENCIL) 0.3f else 0.5f
            )
        }
        return base
    }
}

// Default brush presets
object DefaultBrushPresets {
    val presets: List<BrushPreset> = listOf(
        // Dry Media
        BrushPreset("pencil_hb", "HB Pencil", DrawingTool.PENCIL, 6f, 0.85f, 0.5f, 0.45f, 0xFF1C1B19, BrushCategory.DRY_MEDIA),
        BrushPreset("pencil_2b", "2B Pencil", DrawingTool.SOFT_PENCIL, 10f, 0.8f, 0.3f, 0.6f, 0xFF1C1B19, BrushCategory.DRY_MEDIA),
        BrushPreset("pencil_4h", "4H Pencil", DrawingTool.HARD_PENCIL, 3f, 0.7f, 0.8f, 0.2f, 0xFF1C1B19, BrushCategory.DRY_MEDIA),
        BrushPreset("charcoal_soft", "Soft Charcoal", DrawingTool.CHARCOAL, 20f, 0.75f, 0.2f, 0.85f, 0xFF1C1B19, BrushCategory.DRY_MEDIA),
        BrushPreset("charcoal_hard", "Hard Charcoal", DrawingTool.CHARCOAL, 12f, 0.7f, 0.5f, 0.6f, 0xFF1C1B19, BrushCategory.DRY_MEDIA),

        // Wet Media
        BrushPreset("watercolor_wash", "Watercolor Wash", DrawingTool.BRUSH, 28f, 0.4f, 0.1f, 0.3f, 0xFF3E5C58, BrushCategory.WET_MEDIA),
        BrushPreset("watercolor_detail", "Watercolor Detail", DrawingTool.BRUSH, 8f, 0.6f, 0.4f, 0.2f, 0xFF3E5C58, BrushCategory.WET_MEDIA),
        BrushPreset("gouache", "Gouache", DrawingTool.BRUSH, 18f, 0.85f, 0.6f, 0.15f, 0xFFB85D3B, BrushCategory.WET_MEDIA),
        BrushPreset("acrylic", "Acrylic", DrawingTool.BRUSH, 22f, 0.9f, 0.7f, 0.2f, 0xFFB85D3B, BrushCategory.WET_MEDIA),

        // Ink
        BrushPreset("ink_pen", "Ink Pen", DrawingTool.PEN, 3f, 1.0f, 0.9f, 0.05f, 0xFF1C1B19, BrushCategory.INK),
        BrushPreset("ballpoint", "Ballpoint", DrawingTool.BALLPOINT, 3f, 0.8f, 0.6f, 0.15f, 0xFF1C1B19, BrushCategory.INK),
        BrushPreset("marker_chisel", "Chisel Marker", DrawingTool.MARKER, 24f, 0.45f, 0.5f, 0.1f, 0xFFB85D3B, BrushCategory.INK),
        BrushPreset("marker_fine", "Fine Marker", DrawingTool.MARKER, 6f, 0.6f, 0.7f, 0.05f, 0xFF1C1B19, BrushCategory.INK),

        // Special
        BrushPreset("eraser_soft", "Soft Eraser", DrawingTool.ERASER, 30f, 1.0f, 0.2f, 0f, 0, BrushCategory.SPECIAL),
        BrushPreset("eraser_hard", "Hard Eraser", DrawingTool.ERASER, 12f, 1.0f, 0.9f, 0f, 0, BrushCategory.SPECIAL),
        BrushPreset("blender", "Blender", DrawingTool.BRUSH, 20f, 0.3f, 0.1f, 0.4f, 0, BrushCategory.SPECIAL),
    )
}

// ============================================================
// COLOR STUDIO
// ============================================================

data class ColorSwatch(
    val id: String,
    val name: String,
    val colorArgb: Long,
    val paletteId: String? = null,
    val order: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val red: Int get() = Color.red(colorArgb.toInt())
    val green: Int get() = Color.green(colorArgb.toInt())
    val blue: Int get() = Color.blue(colorArgb.toInt())
    val alpha: Int get() = Color.alpha(colorArgb.toInt())

    val hex: String get() = String.format("#%06X", (0xFFFFFF and colorArgb.toInt()))
    val rgb: String get() = "rgb($red, $green, $blue)"
    val rgba: String get() = "rgba($red, $green, $blue, ${String.format("%.2f", alpha / 255f)})"

    val hsl: Triple<Float, Float, Float> get() = rgbToHsl(red, green, blue)
    val hslString: String get() = {
        val (h: Float, s: Float, l: Float) = hsl
        "hsl(${h.roundToInt()}, ${(s * 100).roundToInt()}%, ${(l * 100).roundToInt()}%)"
    }()

    companion object {
        fun fromHex(hex: String): ColorSwatch {
            val clean = hex.replace("#", "")
            val argb = if (clean.length == 6) "FF$clean" else clean
            return ColorSwatch(id = "hex_${System.nanoTime()}", name = "Custom", colorArgb = argb.toLong(16))
        }

        fun fromRgb(r: Int, g: Int, b: Int, a: Int = 255): ColorSwatch =
            ColorSwatch(id = "rgb_${System.nanoTime()}", name = "Custom", colorArgb = Color.argb(a, r, g, b).toLong())

        fun fromHsl(h: Float, s: Float, l: Float, a: Int = 255): ColorSwatch {
            val (r, g, b) = hslToRgb(h, s, l)
            return ColorSwatch(id = "hsl_${System.nanoTime()}", name = "Custom", colorArgb = Color.argb(a, r, g, b).toLong())
        }
    }
}

data class ColorPalette(
    val id: String,
    val name: String,
    val swatches: List<ColorSwatch> = emptyList(),
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    fun addSwatch(swatch: ColorSwatch): ColorPalette = copy(
        swatches = swatches + swatch.copy(paletteId = id, order = swatches.size),
        updatedAt = System.currentTimeMillis()
    )

    fun removeSwatch(swatchId: String): ColorPalette = copy(
        swatches = swatches.filterNot { it.id == swatchId },
        updatedAt = System.currentTimeMillis()
    )

    fun reorderSwatches(newOrder: List<String>): ColorPalette = copy(
        swatches = newOrder.mapNotNull { oid -> swatches.find { it.id == oid } },
        updatedAt = System.currentTimeMillis()
    )
}

// Default palettes
object DefaultColorPalettes {
    val studioGrays = ColorPalette(
        id = "studio_grays",
        name = "Studio Grays",
        swatches = listOf(
            "Charcoal" to 0xFF1C1B19,
            "Dark Graphite" to 0xFF3D3A36,
            "Graphite" to 0xFF55524C,
            "Mid Graphite" to 0xFF7A7670,
            "Light Graphite" to 0xFFA8A49E,
            "Silverpoint" to 0xFFD4D0C8,
            "Chalk" to 0xFFFAF8F5,
        ).mapIndexed { i, (name, color) -> ColorSwatch(id = "gray_$i", name = name, colorArgb = color.toLong(), paletteId = "studio_grays", order = i) },
        isDefault = true
    )

    val studioEarth = ColorPalette(
        id = "studio_earth",
        name = "Studio Earth",
        swatches = listOf(
            "Sanguine" to 0xFFA8442A,
            "Burnt Sienna" to 0xFFB85D3B,
            "Raw Sienna" to 0xFFC68A24,
            "Yellow Ochre" to 0xFFB8832E,
            "Raw Umber" to 0xFF8B6B45,
            "Burnt Umber" to 0xFF5E402D,
            "Sepia" to 0xFF704214,
        ).mapIndexed { i, (name, color) -> ColorSwatch(id = "earth_$i", name = name, colorArgb = color.toLong(), paletteId = "studio_earth", order = i) },
    )

    val studioCool = ColorPalette(
        id = "studio_cool",
        name = "Studio Cool",
        swatches = listOf(
            "Indigo" to 0xFF284366,
            "Prussian Blue" to 0xFF1B3A5C,
            "Payne's Gray" to 0xFF334155,
            "Viridian" to 0xFF2E5751,
            "Teal" to 0xFF3E5C58,
            "Cerulean" to 0xFF4A90D9,
            "Ultramarine" to 0xFF2B5288,
        ).mapIndexed { i, (name, color) -> ColorSwatch(id = "cool_$i", name = name, colorArgb = color.toLong(), paletteId = "studio_cool", order = i) },
    )

    val studioWarm = ColorPalette(
        id = "studio_warm",
        name = "Studio Warm",
        swatches = listOf(
            "Cadmium Red" to 0xFFE03E3E,
            "Vermilion" to 0xFFD97E5C,
            "Cadmium Orange" to 0xFFE87722,
            "Cadmium Yellow" to 0xFFF0C000,
            "Yellow Ochre" to 0xFFB8832E,
            "Venetian Red" to 0xFFB85D3B,
            "Alizarin Crimson" to 0xFFB33A3A,
        ).mapIndexed { i, (name, color) -> ColorSwatch(id = "warm_$i", name = name, colorArgb = color.toLong(), paletteId = "studio_warm", order = i) },
    )

    val allDefault: List<ColorPalette> = listOf(studioGrays, studioEarth, studioCool, studioWarm)
}

// Color space conversions
private fun rgbToHsl(r: Int, g: Int, b: Int): Triple<Float, Float, Float> {
    val rf = r / 255f
    val gf = g / 255f
    val bf = b / 255f
    val max = maxOf(rf, gf, bf)
    val min = minOf(rf, gf, bf)
    val delta = max - min

    var h = 0f
    var s = 0f
    val l = (max + min) / 2f

    if (delta > 0) {
        s = if (l < 0.5f) delta / (max + min) else delta / (2f - max - min)
        h = when (max) {
            rf -> ((gf - bf) / delta) % 6f
            gf -> ((bf - rf) / delta) + 2f
            else -> ((rf - gf) / delta) + 4f
        }
        h *= 60f
        if (h < 0) h += 360f
    }

    return Triple(h, s, l)
}

private fun hslToRgb(h: Float, s: Float, l: Float): Triple<Int, Int, Int> {
    val c = (1f - abs(2f * l - 1f)) * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = l - c / 2f

    val rgb: Triple<Float, Float, Float> = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }

    val r = ((rgb.first + m) * 255).roundToInt().coerceIn(0, 255)
    val g = ((rgb.second + m) * 255).roundToInt().coerceIn(0, 255)
    val b = ((rgb.third + m) * 255).roundToInt().coerceIn(0, 255)

    return Triple(r, g, b)
}

private fun hslToRgbFloat(h: Float, s: Float, l: Float): Triple<Float, Float, Float> {
    val c = (1f - abs(2f * l - 1f)) * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = l - c / 2f

    val (r, g, b) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Triple(r + m, g + m, b + m)
}

// ============================================================
// CANVAS PRESETS & DIMENSIONS
// ============================================================

enum class CanvasPreset(
    val label: String,
    val widthPx: Int,
    val heightPx: Int,
    val description: String,
) {
    A4_PORTRAIT("A4 Portrait", 2480, 3508, "210 × 297 mm @ 300 DPI"),
    A4_LANDSCAPE("A4 Landscape", 3508, 2480, "297 × 210 mm @ 300 DPI"),
    A3_PORTRAIT("A3 Portrait", 3508, 4960, "297 × 420 mm @ 300 DPI"),
    A3_LANDSCAPE("A3 Landscape", 4960, 3508, "420 × 297 mm @ 300 DPI"),
    SQUARE_SMALL("Square Small", 1080, 1080, "1:1 Instagram post"),
    SQUARE_LARGE("Square Large", 2048, 2048, "1:1 High-res"),
    PORTRAIT_PHONE("Phone Portrait", 1080, 1920, "9:16 Mobile wallpaper"),
    PORTRAIT_TABLET("Tablet Portrait", 1620, 2160, "3:4 Tablet"),
    LANDSCAPE_PHONE("Phone Landscape", 1920, 1080, "16:9 Mobile"),
    LANDSCAPE_TABLET("Tablet Landscape", 2560, 1600, "16:10 Tablet"),
    CUSTOM("Custom", -1, -1, "Custom dimensions"),
}

data class CanvasConfig(
    val preset: CanvasPreset = CanvasPreset.A4_PORTRAIT,
    val customWidth: Int = 2480,
    val customHeight: Int = 3508,
    val dpi: Int = 300,
    val backgroundPreset: CanvasBackgroundPreset = CanvasBackgroundPreset.WARM_RAG,
) {
    val widthPx: Int get() = if (preset == CanvasPreset.CUSTOM) customWidth else preset.widthPx
    val heightPx: Int get() = if (preset == CanvasPreset.CUSTOM) customHeight else preset.heightPx
    val aspectRatio: Float get() = widthPx.toFloat() / heightPx.toFloat()
    val mmWidth: Float get() = widthPx * 25.4f / dpi
    val mmHeight: Float get() = heightPx * 25.4f / dpi

    fun withPreset(p: CanvasPreset): CanvasConfig = copy(preset = p)
    fun withCustomDimensions(w: Int, h: Int): CanvasConfig = copy(preset = CanvasPreset.CUSTOM, customWidth = w.coerceIn(100, 8192), customHeight = h.coerceIn(100, 8192))
    fun withDpi(d: Int): CanvasConfig = copy(dpi = d.coerceIn(72, 600))
    fun withBackground(b: CanvasBackgroundPreset): CanvasConfig = copy(backgroundPreset = b)
}

// ============================================================
// LAYER BLENDING MODES
// ============================================================

enum class BlendMode(val label: String, val porterDuffMode: android.graphics.PorterDuff.Mode) {
    NORMAL("Normal", android.graphics.PorterDuff.Mode.SRC_OVER),
    MULTIPLY("Multiply", android.graphics.PorterDuff.Mode.MULTIPLY),
    SCREEN("Screen", android.graphics.PorterDuff.Mode.SCREEN),
    OVERLAY("Overlay", android.graphics.PorterDuff.Mode.OVERLAY),
    DARKEN("Darken", android.graphics.PorterDuff.Mode.DARKEN),
    LIGHTEN("Lighten", android.graphics.PorterDuff.Mode.LIGHTEN),
    COLOR_DODGE("Color Dodge", android.graphics.PorterDuff.Mode.ADD), // Approximation
    COLOR_BURN("Color Burn", android.graphics.PorterDuff.Mode.SRC_ATOP), // Approximation
    SOFT_LIGHT("Soft Light", android.graphics.PorterDuff.Mode.SRC_OVER), // Will need custom shader
    HARD_LIGHT("Hard Light", android.graphics.PorterDuff.Mode.SRC_OVER),
    DIFFERENCE("Difference", android.graphics.PorterDuff.Mode.SRC_OVER),
    EXCLUSION("Exclusion", android.graphics.PorterDuff.Mode.SRC_OVER),
}

// Enhanced LayerState with blending mode
data class LayerStateV2(
    val type: DrawingLayerType,
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String? = null,
    val isVisible: Boolean = true,
    val opacity: Float = 1f,
    val isLocked: Boolean = false,
    val blendMode: BlendMode = BlendMode.NORMAL,
    val order: Int = 0,
) {
    fun copyWith(
        name: String? = this.name,
        isVisible: Boolean = this.isVisible,
        opacity: Float = this.opacity,
        isLocked: Boolean = this.isLocked,
        blendMode: BlendMode = this.blendMode,
        order: Int = this.order,
    ): LayerStateV2 = copy(
        name = name,
        isVisible = isVisible,
        opacity = opacity.coerceIn(0f, 1f),
        isLocked = isLocked,
        blendMode = blendMode,
        order = order,
    )
}

// ============================================================
// RULERS & GUIDES
// ============================================================

data class RulerConfig(
    val isVisible: Boolean = false,
    val unit: RulerUnit = RulerUnit.MM,
    val showGuides: Boolean = true,
    val snapToGuides: Boolean = true,
    val snapThresholdDp: Float = 8f,
    val guideColor: Long = 0xFFB85D3B,
    val guideOpacity: Float = 0.6f,
) {
    fun toggleVisibility(): RulerConfig = copy(isVisible = !isVisible)
    fun withUnit(u: RulerUnit): RulerConfig = copy(unit = u)
}

enum class RulerUnit(val label: String, val pixelsPerUnit: Float) {
    PX("Pixels", 1f),
    MM("Millimeters", 1f), // Will be calculated from DPI
    CM("Centimeters", 10f),
    IN("Inches", 25.4f),
    PT("Points", 1f / 72f * 25.4f), // Will use 72 DPI base
}

data class GuideLine(
    val id: String = java.util.UUID.randomUUID().toString(),
    val orientation: GuideOrientation,
    val position: Float, // normalized 0..1 or pixel value
    val color: Long = 0xFFB85D3B,
    val isLocked: Boolean = false,
    val label: String? = null,
)

enum class GuideOrientation {
    HORIZONTAL,
    VERTICAL,
}

// ============================================================
// SELECTION TOOLS
// ============================================================

enum class SelectionMode(val label: String) {
    RECTANGLE("Rectangle"),
    ELLIPSE("Ellipse"),
    LASSO("Lasso"),
    POLYGON("Polygon"),
    MAGIC_WAND("Magic Wand"),
}

data class SelectionState(
    val mode: SelectionMode = SelectionMode.RECTANGLE,
    val bounds: RectF? = null, // Normalized 0..1
    val points: List<PointF> = emptyList(),
    val isActive: Boolean = false,
    val featherRadius: Float = 0f, // pixels
    val inverted: Boolean = false,
) {
    fun withMode(m: SelectionMode): SelectionState = copy(mode = m)
    fun withBounds(b: RectF?): SelectionState = copy(bounds = b, isActive = b != null)
    fun withPoints(p: List<PointF>): SelectionState = copy(points = p, isActive = p.isNotEmpty())
    fun clear(): SelectionState = copy(bounds = null, points = emptyList(), isActive = false)
}

data class RectF(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
}

data class PointF(val x: Float, val y: Float)

// ============================================================
// SHAPE TOOLS
// ============================================================

enum class ShapeType(val label: String) {
    LINE("Line"),
    ARROW("Arrow"),
    RECTANGLE("Rectangle"),
    ROUNDED_RECT("Rounded Rectangle"),
    ELLIPSE("Ellipse"),
    POLYGON("Polygon"),
    STAR("Star"),
    TRIANGLE("Triangle"),
}

data class ShapeConfig(
    val type: ShapeType = ShapeType.RECTANGLE,
    val strokeWidth: Float = 2f,
    val strokeColor: Long = 0xFF1C1B19,
    val fillColor: Long? = null,
    val isFilled: Boolean = false,
    val cornerRadius: Float = 0f, // for rounded rect
    val polygonSides: Int = 5,
    val starPoints: Int = 5,
    val starInnerRadiusRatio: Float = 0.4f,
) {
    fun withType(t: ShapeType): ShapeConfig = copy(type = t)
    fun withStroke(w: Float, color: Long): ShapeConfig = copy(strokeWidth = w.coerceIn(0.5f, 50f), strokeColor = color)
    fun withFill(color: Long?): ShapeConfig = copy(fillColor = color, isFilled = color != null)
}

// ============================================================
// REFERENCE WORKSPACE
// ============================================================

data class ReferenceImageState(
    val id: String = java.util.UUID.randomUUID().toString(),
    val imagePath: String,
    val title: String,
    val transform: ReferenceTransform = ReferenceTransform(),
    val opacity: Float = 1f,
    val isVisible: Boolean = true,
    val isLocked: Boolean = false,
    val order: Int = 0,
) {
    fun withTransform(t: ReferenceTransform): ReferenceImageState = copy(transform = t)
    fun withOpacity(o: Float): ReferenceImageState = copy(opacity = o.coerceIn(0f, 1f))
    fun withVisibility(v: Boolean): ReferenceImageState = copy(isVisible = v)
    fun withLock(l: Boolean): ReferenceImageState = copy(isLocked = l)
    fun withOrder(o: Int): ReferenceImageState = copy(order = o)
}

data class ReferenceTransform(
    val scale: Float = 1f,
    val translationX: Float = 0f,
    val translationY: Float = 0f,
    val rotation: Float = 0f, // degrees
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
) {
    fun scaleBy(factor: Float, pivotX: Float = 0.5f, pivotY: Float = 0.5f): ReferenceTransform {
        val newScale = (scale * factor).coerceIn(0.1f, 10f)
        // Adjust translation to scale around pivot
        val tx = translationX * factor + pivotX * (1f - factor)
        val ty = translationY * factor + pivotY * (1f - factor)
        return copy(scale = newScale, translationX = tx, translationY = ty)
    }

    fun translate(dx: Float, dy: Float): ReferenceTransform = copy(
        translationX = translationX + dx,
        translationY = translationY + dy
    )

    fun rotateBy(degrees: Float): ReferenceTransform = copy(rotation = (rotation + degrees) % 360f)

    fun flipH(): ReferenceTransform = copy(flipHorizontal = !flipHorizontal)
    fun flipV(): ReferenceTransform = copy(flipVertical = !flipVertical)
}

// ============================================================
// GHOST MODE
// ============================================================

data class GhostModeConfig(
    val isEnabled: Boolean = false,
    val referenceOpacity: Float = 0.3f,
    val drawingOpacity: Float = 1f,
    val syncTransforms: Boolean = false, // When true, pan/zoom affects both
    val showDifference: Boolean = false, // Show difference overlay
    val differenceColor: Long = 0xFFB33A3A, // Red for differences
) {
    fun toggle(): GhostModeConfig = copy(isEnabled = !isEnabled)
    fun withReferenceOpacity(o: Float): GhostModeConfig = copy(referenceOpacity = o.coerceIn(0f, 1f))
    fun withDrawingOpacity(o: Float): GhostModeConfig = copy(drawingOpacity = o.coerceIn(0f, 1f))
    fun withSync(s: Boolean): GhostModeConfig = copy(syncTransforms = s)
    fun withDifference(d: Boolean): GhostModeConfig = copy(showDifference = d)
}

// ============================================================
// PROGRESSIVE REVEAL / TUTORIAL STAGES
// ============================================================

data class TutorialStage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val description: String,
    val guideLayers: Set<SmartLayerType> = emptySet(), // Smart layers to show
    val constructionGuides: Boolean = true,
    val referenceOverlay: Boolean = true,
    val referenceOpacity: Float = 0.5f,
    val allowedTools: Set<DrawingTool> = DrawingTool.entries.toSet(),
    val timeLimitSeconds: Int? = null,
    val order: Int = 0,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val userDrawingData: String? = null, // JSON of strokes at completion
)

data class TutorialProgress(
    val tutorialId: String,
    val stages: List<TutorialStage> = emptyList(),
    val currentStageIndex: Int = 0,
    val startedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val totalTimeSeconds: Long = 0,
) {
    val currentStage: TutorialStage? get() = stages.getOrNull(currentStageIndex)
    val isCompleted: Boolean get() = completedAt != null
    val completionPercent: Float get() = if (stages.isEmpty()) 0f else (currentStageIndex.toFloat() / stages.size * 100f).coerceIn(0f, 100f)

    fun advanceStage(): TutorialProgress {
        if (currentStageIndex < stages.lastIndex) {
            return copy(
                currentStageIndex = currentStageIndex + 1,
                stages = stages.mapIndexed { i, s ->
                    if (i == currentStageIndex) s.copy(isCompleted = true, completedAt = System.currentTimeMillis())
                    else s
                }
            )
        } else {
            return copy(
                completedAt = System.currentTimeMillis(),
                totalTimeSeconds = (System.currentTimeMillis() - startedAt) / 1000
            )
        }
    }

    fun previousStage(): TutorialProgress {
        if (currentStageIndex > 0) {
            return copy(currentStageIndex = currentStageIndex - 1)
        }
        return this
    }
}

