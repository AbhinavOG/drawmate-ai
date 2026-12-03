package com.example.data.local

import androidx.room.TypeConverter

class StudioConverters {
  @TypeConverter
  fun fromPracticeStatus(status: PracticeStatus): String = status.name

  @TypeConverter
  fun toPracticeStatus(value: String): PracticeStatus =
    runCatching { PracticeStatus.valueOf(value) }.getOrDefault(PracticeStatus.NOT_STARTED)

  @TypeConverter
  fun fromReferenceCategory(category: ReferenceCategory): String = category.name

  @TypeConverter
  fun toReferenceCategory(value: String): ReferenceCategory =
    runCatching { ReferenceCategory.valueOf(value) }.getOrDefault(ReferenceCategory.SKETCH)

  @TypeConverter
  fun fromSortOption(option: SortOption): String = option.name

  @TypeConverter
  fun toSortOption(value: String): SortOption =
    runCatching { SortOption.valueOf(value) }.getOrDefault(SortOption.NEWEST)

  @TypeConverter
  fun fromGalleryViewMode(mode: GalleryViewMode): String = mode.name

  @TypeConverter
  fun toGalleryViewMode(value: String): GalleryViewMode =
    runCatching { GalleryViewMode.valueOf(value) }.getOrDefault(GalleryViewMode.GRID)

  @TypeConverter
  fun fromThemeMode(mode: ThemeMode): String = mode.name

  @TypeConverter
  fun toThemeMode(value: String): ThemeMode =
    runCatching { ThemeMode.valueOf(value) }.getOrDefault(ThemeMode.SYSTEM)

  @TypeConverter
  fun fromGridOverlayMode(mode: GridOverlayMode): String = mode.name

  @TypeConverter
  fun toGridOverlayMode(value: String): GridOverlayMode =
    runCatching { GridOverlayMode.valueOf(value) }.getOrDefault(GridOverlayMode.NONE)

  @TypeConverter
  fun fromFolderAccent(accent: FolderAccent): String = accent.name

  @TypeConverter
  fun toFolderAccent(value: String): FolderAccent =
    runCatching { FolderAccent.valueOf(value) }.getOrDefault(FolderAccent.TERRACOTTA)

  @TypeConverter
  fun fromDrawingTool(tool: DrawingTool): String = tool.name

  @TypeConverter
  fun toDrawingTool(value: String): DrawingTool =
    runCatching { DrawingTool.valueOf(value) }.getOrDefault(DrawingTool.PENCIL)

  @TypeConverter
  fun fromDrawingLayerType(type: DrawingLayerType): String = type.name

  @TypeConverter
  fun toDrawingLayerType(value: String): DrawingLayerType =
    runCatching { DrawingLayerType.valueOf(value) }.getOrDefault(DrawingLayerType.CONSTRUCTION)

  @TypeConverter
  fun fromCanvasBackgroundPreset(preset: CanvasBackgroundPreset): String = preset.name

  @TypeConverter
  fun toCanvasBackgroundPreset(value: String): CanvasBackgroundPreset =
    runCatching { CanvasBackgroundPreset.valueOf(value) }.getOrDefault(CanvasBackgroundPreset.WARM_RAG)

  @TypeConverter
  fun fromPracticeMode(mode: PracticeMode): String = mode.name

  @TypeConverter
  fun toPracticeMode(value: String): PracticeMode =
    runCatching { PracticeMode.valueOf(value) }.getOrDefault(PracticeMode.ACCURATE_COPY)

  @TypeConverter
  fun fromLearningGuideStage(stage: LearningGuideStage): String = stage.name

  @TypeConverter
  fun toLearningGuideStage(value: String): LearningGuideStage =
    runCatching { LearningGuideStage.valueOf(value) }.getOrDefault(LearningGuideStage.FULL_GUIDES)

  @TypeConverter
  fun fromTutorMethod(method: TutorMethod): String = method.name

  @TypeConverter
  fun toTutorMethod(value: String): TutorMethod =
    runCatching { TutorMethod.valueOf(value) }.getOrDefault(TutorMethod.LOOMIS)

  @TypeConverter
  fun fromSmartLayerType(type: SmartLayerType): String = type.name

  @TypeConverter
  fun toSmartLayerType(value: String): SmartLayerType =
    runCatching { SmartLayerType.valueOf(value) }.getOrDefault(SmartLayerType.BOUNDING_BOX)

  @TypeConverter
  fun fromSmartPrimitiveKind(kind: SmartPrimitiveKind): String = kind.name

  @TypeConverter
  fun toSmartPrimitiveKind(value: String): SmartPrimitiveKind =
    runCatching { SmartPrimitiveKind.valueOf(value) }.getOrDefault(SmartPrimitiveKind.LINE)

  @TypeConverter
  fun fromTutorAnalysisStatus(status: TutorAnalysisStatus): String = when (status) {
    is TutorAnalysisStatus.Idle -> "IDLE"
    is TutorAnalysisStatus.Analyzing -> "ANALYZING"
    is TutorAnalysisStatus.Ready -> "READY"
    is TutorAnalysisStatus.Error -> "ERROR"
  }

  @TypeConverter
  fun toTutorAnalysisStatus(value: String): TutorAnalysisStatus = when (value) {
    "IDLE" -> TutorAnalysisStatus.Idle
    "ANALYZING" -> TutorAnalysisStatus.Analyzing
    "READY" -> TutorAnalysisStatus.Ready(ReferenceVisionAnalysis(subject = "", complexity = "", lightDirection = "", shadowSummary = ""))
    "ERROR" -> TutorAnalysisStatus.Error("")
    else -> TutorAnalysisStatus.Idle
  }

  @TypeConverter
  fun fromGridPreset(preset: GridPreset): String = preset.name

  @TypeConverter
  fun toGridPreset(value: String): GridPreset =
    runCatching { GridPreset.valueOf(value) }.getOrDefault(GridPreset.GRID_3X3)

  @TypeConverter
  fun fromGridDiagonalMode(mode: GridDiagonalMode): String = mode.name

  @TypeConverter
  fun toGridDiagonalMode(value: String): GridDiagonalMode =
    runCatching { GridDiagonalMode.valueOf(value) }.getOrDefault(GridDiagonalMode.NONE)

  @TypeConverter
  fun fromGridLabelMode(mode: GridLabelMode): String = mode.name

  @TypeConverter
  fun toGridLabelMode(value: String): GridLabelMode =
    runCatching { GridLabelMode.valueOf(value) }.getOrDefault(GridLabelMode.OFF)

  @TypeConverter
  fun fromGridDisplayTarget(target: GridDisplayTarget): String = target.name

  @TypeConverter
  fun toGridDisplayTarget(value: String): GridDisplayTarget =
    runCatching { GridDisplayTarget.valueOf(value) }.getOrDefault(GridDisplayTarget.BOTH_SYNCED)

  @TypeConverter
  fun fromGridLineStyle(style: GridLineStyle): String = style.name

  @TypeConverter
  fun toGridLineStyle(value: String): GridLineStyle =
    runCatching { GridLineStyle.valueOf(value) }.getOrDefault(GridLineStyle.SOLID)

  @TypeConverter
  fun fromGridLearningStage(stage: GridLearningStage): String = stage.name

  @TypeConverter
  fun toGridLearningStage(value: String): GridLearningStage =
    runCatching { GridLearningStage.valueOf(value) }.getOrDefault(GridLearningStage.FULL)

  @TypeConverter
  fun fromCropAspectPreset(preset: CropAspectPreset): String = preset.name

  @TypeConverter
  fun toCropAspectPreset(value: String): CropAspectPreset =
    runCatching { CropAspectPreset.valueOf(value) }.getOrDefault(CropAspectPreset.FREE)

  // New enums
  @TypeConverter
  fun fromLanguage(lang: Language): String = lang.name

  @TypeConverter
  fun toLanguage(value: String): Language =
    runCatching { Language.valueOf(value) }.getOrDefault(Language.ENGLISH)

  @TypeConverter
  fun fromDifficultyLevel(level: DifficultyLevel): String = level.name

  @TypeConverter
  fun toDifficultyLevel(value: String): DifficultyLevel =
    runCatching { DifficultyLevel.valueOf(value) }.getOrDefault(DifficultyLevel.INTERMEDIATE)

  @TypeConverter
  fun fromAiHintFrequency(freq: AiHintFrequency): String = freq.name

  @TypeConverter
  fun toAiHintFrequency(value: String): AiHintFrequency =
    runCatching { AiHintFrequency.valueOf(value) }.getOrDefault(AiHintFrequency.MEDIUM)

  @TypeConverter
  fun fromExportResolution(res: ExportResolution): String = res.name

  @TypeConverter
  fun toExportResolution(value: String): ExportResolution =
    runCatching { ExportResolution.valueOf(value) }.getOrDefault(ExportResolution.HIGH)

  @TypeConverter
  fun fromSymmetryMode(mode: SymmetryMode): String = mode.name

  @TypeConverter
  fun toSymmetryMode(value: String): SymmetryMode =
    runCatching { SymmetryMode.valueOf(value) }.getOrDefault(SymmetryMode.NONE)

  @TypeConverter
  fun fromBrushCategory(cat: BrushCategory): String = cat.name

  @TypeConverter
  fun toBrushCategory(value: String): BrushCategory =
    runCatching { BrushCategory.valueOf(value) }.getOrDefault(BrushCategory.DRY_MEDIA)

  @TypeConverter
  fun fromBlendMode(mode: BlendMode): String = mode.name

  @TypeConverter
  fun toBlendMode(value: String): BlendMode =
    runCatching { BlendMode.valueOf(value) }.getOrDefault(BlendMode.NORMAL)

  @TypeConverter
  fun fromCanvasPreset(preset: CanvasPreset): String = preset.name

  @TypeConverter
  fun toCanvasPreset(value: String): CanvasPreset =
    runCatching { CanvasPreset.valueOf(value) }.getOrDefault(CanvasPreset.A4_PORTRAIT)

  @TypeConverter
  fun fromRulerUnit(unit: RulerUnit): String = unit.name

  @TypeConverter
  fun toRulerUnit(value: String): RulerUnit =
    runCatching { RulerUnit.valueOf(value) }.getOrDefault(RulerUnit.MM)

  @TypeConverter
  fun fromSelectionMode(mode: SelectionMode): String = mode.name

  @TypeConverter
  fun toSelectionMode(value: String): SelectionMode =
    runCatching { SelectionMode.valueOf(value) }.getOrDefault(SelectionMode.RECTANGLE)

  @TypeConverter
  fun fromShapeType(type: ShapeType): String = type.name

  @TypeConverter
  fun toShapeType(value: String): ShapeType =
    runCatching { ShapeType.valueOf(value) }.getOrDefault(ShapeType.RECTANGLE)
}
