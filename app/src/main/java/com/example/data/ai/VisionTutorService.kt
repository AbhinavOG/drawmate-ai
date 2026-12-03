package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.AiTutorJsonCodec
import com.example.data.local.NormalizedPoint
import com.example.data.local.ReferenceVisionAnalysis
import com.example.data.local.SmartLayerPrimitive
import com.example.data.local.SmartLayerState
import com.example.data.local.SmartLayerType
import com.example.data.local.SmartPrimitiveKind
import com.example.data.local.TutorStep
import com.example.data.local.VisionLandmark
import com.example.data.local.VisionShadowRegion
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

data class VisionAnalysisBundle(
  val analysis: ReferenceVisionAnalysis,
  val smartLayers: List<SmartLayerState>,
)

interface VisionTutorService {
  suspend fun analyzeReference(
    bitmap: Bitmap,
    referenceTitle: String,
    categoryHint: String,
  ): VisionAnalysisBundle
}

class FirebaseVisionTutorService : VisionTutorService {

  private val pointSchema =
    Schema.obj(
      properties =
        mapOf(
          "x" to Schema.double(description = "Normalized X coordinate in [0.0, 1.0] from left edge"),
          "y" to Schema.double(description = "Normalized Y coordinate in [0.0, 1.0] from top edge"),
        )
    )

  private val primitiveSchema =
    Schema.obj(
      properties =
        mapOf(
          "kind" to
            Schema.enumeration(
              values = SmartPrimitiveKind.entries.map { it.name },
              description = "Geometric primitive kind",
            ),
          "points" to
            Schema.array(
              items = pointSchema,
              description = "Ordered vertices for LINE (2 pts), RECT (2 opposite corners), POLYGON (3+ pts), or POINT (1 pt)",
            ),
          "cx" to Schema.double(description = "Normalized center X for ELLIPSE"),
          "cy" to Schema.double(description = "Normalized center Y for ELLIPSE"),
          "rx" to Schema.double(description = "Normalized horizontal radius for ELLIPSE"),
          "ry" to Schema.double(description = "Normalized vertical radius for ELLIPSE"),
          "rotationDegrees" to Schema.double(description = "Clockwise rotation in degrees for ELLIPSE"),
          "dashed" to Schema.boolean(description = "True for construction/plumb/hidden lines"),
          "filled" to Schema.boolean(description = "True for translucent shadow/midtone value shapes"),
          "label" to Schema.string(description = "Short visual label shown next to guide"),
        ),
      optionalProperties = listOf("cx", "cy", "rx", "ry", "rotationDegrees", "dashed", "filled", "label"),
    )

  private val smartLayerSchema =
    Schema.obj(
      properties =
        mapOf(
          "layerType" to
            Schema.enumeration(
              values = SmartLayerType.entries.map { it.name },
              description = "One of the 10 Smart Construction Layers",
            ),
          "primitives" to
            Schema.array(
              items = primitiveSchema,
              description = "1 to 6 image-grounded geometric overlays in [0,1] image space",
            ),
        )
    )

  private val stepSchema =
    Schema.obj(
      properties =
        mapOf(
          "stepNumber" to Schema.integer(description = "1-based step index"),
          "title" to Schema.string(description = "Concise title for this step"),
          "focusLayers" to
            Schema.array(
              items = Schema.enumeration(values = SmartLayerType.entries.map { it.name }),
              description = "1 to 3 Smart Construction Layers to spotlight for visual demonstration",
            ),
          "visualDemoCaption" to
            Schema.string(description = "What the highlighted visual demonstration overlay illustrates"),
          "action" to Schema.string(description = "Direct actionable instruction telling the artist what to draw now"),
          "explanation" to Schema.string(description = "Why this structural principle matters on this subject"),
          "hint" to Schema.string(description = "Practical sighting, proportion, or angle-comparison hint"),
          "commonMistake" to Schema.string(description = "Frequent mistake to avoid on this step"),
          "accuracyCheck" to Schema.string(description = "Concrete self-check alignment verification before moving on"),
        )
    )

  private val analysisResponseSchema =
    Schema.obj(
      properties =
        mapOf(
          "subject" to Schema.string(description = "Detected drawing subject, pose/composition, and form summary"),
          "complexity" to
            Schema.string(description = "Simple, Moderate, or Intricate followed by brief visual complexity rationale"),
          "lightDirection" to Schema.string(description = "Primary light source angle, warmth, and key/fill side"),
          "lightSourceX" to Schema.double(description = "Normalized X of incoming light ray origin [0..1]"),
          "lightSourceY" to Schema.double(description = "Normalized Y of incoming light ray origin [0..1]"),
          "lightTargetX" to Schema.double(description = "Normalized X of light focal target on subject [0..1]"),
          "lightTargetY" to Schema.double(description = "Normalized Y of light focal target on subject [0..1]"),
          "shadowSummary" to Schema.string(description = "Summary of core shadows, terminator, and cast shadow regions"),
          "shadowRegions" to
            Schema.array(
              items =
                Schema.obj(
                  properties =
                    mapOf(
                      "label" to Schema.string(),
                      "intensity" to Schema.string(),
                      "points" to Schema.array(items = pointSchema),
                    )
                ),
              description = "2 to 5 grounded shadow region polygons in [0..1] normalized image coordinates",
            ),
          "landmarks" to
            Schema.array(
              items =
                Schema.obj(
                  properties =
                    mapOf(
                      "name" to Schema.string(),
                      "x" to Schema.double(),
                      "y" to Schema.double(),
                      "note" to Schema.string(),
                    )
                ),
              description = "5 to 10 key structural/anatomical landmark points grounded to the image",
            ),
          "smartLayers" to
            Schema.array(
              items = smartLayerSchema,
              description = "All 10 Smart Construction Layers visually grounded to this image",
            ),
          "loomisSteps" to
            Schema.array(
              items = stepSchema,
              description = "Exactly 11 sequential Method 1 (Loomis Method) steps tailored to this reference",
            ),
          "blockInSteps" to
            Schema.array(
              items = stepSchema,
              description = "Exactly 10 sequential Method 2 (Straight-Line Block-In) steps tailored to this reference",
            ),
        )
    )

  private val model by lazy {
    Firebase.ai.generativeModel(
      modelName = MODEL_NAME,
      generationConfig =
        generationConfig {
          responseMimeType = "application/json"
          responseSchema = analysisResponseSchema
          temperature = 0.25f
        },
    )
  }

  override suspend fun analyzeReference(
    bitmap: Bitmap,
    referenceTitle: String,
    categoryHint: String,
  ): VisionAnalysisBundle {
    val preparedInput = downsampleForVision(bitmap, maxEdge = 1024)
    val aspectRatio =
      (preparedInput.width.toFloat() / preparedInput.height.toFloat().coerceAtLeast(1f)).coerceIn(0.2f, 5f)
    try {
      val prompt = buildAnalysisPrompt(referenceTitle = referenceTitle, categoryHint = categoryHint)
      val response =
        withTimeout(60_000L) {
          model.generateContent(
            content {
              image(preparedInput)
              text(prompt)
            }
          )
        }
      val rawJson =
        response.text?.takeIf { it.isNotBlank() }
          ?: throw IllegalStateException("Gemini Vision returned an empty analysis response.")

      return withContext(Dispatchers.Default) {
        parseVisionBundle(rawJson = rawJson, imageAspectRatio = aspectRatio)
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Gemini Vision analysis timed out", e)
      throw IllegalStateException("Vision analysis timed out after 60 seconds. Please retry.", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Gemini Vision analysis failed", e)
      throw IllegalStateException(
        e.localizedMessage ?: "Failed to analyze reference image with Gemini Vision.",
        e,
      )
    } finally {
      if (preparedInput !== bitmap && !preparedInput.isRecycled) {
        preparedInput.recycle()
      }
    }
  }

  private fun buildAnalysisPrompt(referenceTitle: String, categoryHint: String): String =
    """
    You are an atelier drawing instructor analyzing a reference image for a studio artist.
    Reference title: "$referenceTitle" | Category hint: "$categoryHint".

    Carefully inspect the attached image in normalized coordinates where (0.0, 0.0) is top-left and (1.0, 1.0) is bottom-right of the image:
    1. Identify the exact subject, complexity level ("Simple", "Moderate", or "Intricate" + rationale), light direction (with lightSourceX/Y -> lightTargetX/Y ray), shadow regions (grounded polygons), and 5–10 key structural/anatomical landmarks (x, y in [0.0, 1.0]).
    2. Generate ALL 10 Smart Construction Layers visually grounded to this exact image:
       - BOUNDING_BOX: 1 outer RECT around the main subject silhouette.
       - OUTER_ENVELOPE: closed POLYGON (5–8 points) hugging the extreme silhouette corners.
       - MAJOR_ANGLES: 3–6 straight LINE guides for tilt axes, plumb verticals, horizon/eye-line, or perspective diagonals.
       - MAJOR_SHAPES: 2–5 primary masses (ELLIPSE / POLYGON) such as cranial sphere, ribcage, pitcher body, pear ovals, palm wedge.
       - INTERNAL_DIVISIONS: 3–6 dashed LINE guides for hairline/brow/nose/chin thirds, centerline, or proportional halves.
       - LANDMARKS: 5–10 POINT markers matching your detected landmarks.
       - REFINED_CONTOUR: 2–5 open/closed POLYGON contour paths tracing primary silhouette & overlapping forms.
       - SHADOW_SHAPES: 2–5 filled POLYGON regions covering core shadow + cast shadow shapes.
       - MIDTONES: 2–4 filled POLYGON regions for halftone plane transitions.
       - DETAILS: 2–5 LINE/ELLIPSE/POLYGON focus guides on key focal features (eyes, nostrils, lip crease, rim, knuckles, arch keystones).
    3. Build a customized Step-by-Step Drawing Tutor for BOTH methods tailored specifically to THIS image:
       - loomisSteps: EXACTLY 11 steps (Method 1: Loomis Method, steps 1..11 from primary sphere/mass & orientation axis through thirds divisions, side planes, feature placement, shadow shapes, and final refinement; if non-portrait, adapt Loomis constructive sphere/oval, axis tilt, side-plane trim, and thirds proportions cleanly to the subject).
       - blockInSteps: EXACTLY 10 steps (Method 2: Straight-Line Block-In, steps 1..10 from bounding box, outer straight envelope, major angles, major shapes, internal divisions, landmarks, refined contour, shadow shapes, midtones, to details).
       Every single step MUST include clear visualDemoCaption, focusLayers (using the exact enum names above), action, explanation, hint, commonMistake, and accuracyCheck.
    """.trimIndent()

  private fun parseVisionBundle(rawJson: String, imageAspectRatio: Float): VisionAnalysisBundle {
    val json = JSONObject(rawJson)

    val shadowRegions = mutableListOf<VisionShadowRegion>()
    val shadowArr = json.optJSONArray("shadowRegions")
    if (shadowArr != null) {
      for (i in 0 until shadowArr.length()) {
        val obj = shadowArr.optJSONObject(i) ?: continue
        val pts = parsePoints(obj.optJSONArray("points"))
        if (pts.size >= 3) {
          shadowRegions.add(
            VisionShadowRegion(
              label = obj.optString("label", "Shadow ${i + 1}"),
              intensity = obj.optString("intensity", "Core Shadow"),
              points = pts,
            )
          )
        }
      }
    }

    val landmarks = mutableListOf<VisionLandmark>()
    val lmArr = json.optJSONArray("landmarks")
    if (lmArr != null) {
      for (i in 0 until lmArr.length()) {
        val obj = lmArr.optJSONObject(i) ?: continue
        landmarks.add(
          VisionLandmark(
            name = obj.optString("name", "Landmark ${i + 1}"),
            x = obj.optDouble("x", 0.5).toFloat().coerceIn(0.02f, 0.98f),
            y = obj.optDouble("y", 0.5).toFloat().coerceIn(0.02f, 0.98f),
            note = obj.optString("note", ""),
          )
        )
      }
    }

    val parsedLayerMap = mutableMapOf<SmartLayerType, List<SmartLayerPrimitive>>()
    val layersArr = json.optJSONArray("smartLayers")
    if (layersArr != null) {
      for (i in 0 until layersArr.length()) {
        val lObj = layersArr.optJSONObject(i) ?: continue
        val layerType =
          runCatching { SmartLayerType.valueOf(lObj.optString("layerType")) }.getOrNull()
            ?: continue
        val primsArr = lObj.optJSONArray("primitives") ?: continue
        val prims = mutableListOf<SmartLayerPrimitive>()
        for (j in 0 until primsArr.length()) {
          val pObj = primsArr.optJSONObject(j) ?: continue
          val kind =
            runCatching { SmartPrimitiveKind.valueOf(pObj.optString("kind")) }
              .getOrDefault(SmartPrimitiveKind.LINE)
          prims.add(
            SmartLayerPrimitive(
              kind = kind,
              points = parsePoints(pObj.optJSONArray("points")),
              cx = pObj.optDouble("cx", 0.5).toFloat().coerceIn(0.02f, 0.98f),
              cy = pObj.optDouble("cy", 0.5).toFloat().coerceIn(0.02f, 0.98f),
              rx = pObj.optDouble("rx", 0.18).toFloat().coerceIn(0.02f, 0.48f),
              ry = pObj.optDouble("ry", 0.22).toFloat().coerceIn(0.02f, 0.48f),
              rotationDegrees = pObj.optDouble("rotationDegrees", 0.0).toFloat(),
              dashed = pObj.optBoolean("dashed", layerType == SmartLayerType.INTERNAL_DIVISIONS),
              filled =
                pObj.optBoolean(
                  "filled",
                  layerType == SmartLayerType.SHADOW_SHAPES || layerType == SmartLayerType.MIDTONES,
                ),
              label = pObj.optString("label", ""),
            )
          )
        }
        if (prims.isNotEmpty()) {
          parsedLayerMap[layerType] = prims
        }
      }
    }

    // Ensure all 10 Smart Construction Layers exist and fallback-connect SHADOW_SHAPES / LANDMARKS from detected entities if omitted
    val normalizedLayers =
      SmartLayerType.entries.map { type ->
        val primitives =
          when {
            !parsedLayerMap[type].isNullOrEmpty() -> parsedLayerMap[type].orEmpty()
            type == SmartLayerType.LANDMARKS && landmarks.isNotEmpty() ->
              landmarks.map { lm ->
                SmartLayerPrimitive(
                  kind = SmartPrimitiveKind.POINT,
                  points = listOf(NormalizedPoint(lm.x, lm.y)),
                  label = lm.name,
                )
              }
            type == SmartLayerType.SHADOW_SHAPES && shadowRegions.isNotEmpty() ->
              shadowRegions.map { region ->
                SmartLayerPrimitive(
                  kind = SmartPrimitiveKind.POLYGON,
                  points = region.points,
                  filled = true,
                  label = region.label,
                )
              }
            else -> emptyList()
          }
        SmartLayerState(type = type, primitives = primitives)
      }

    val loomisSteps = parseSteps(json.optJSONArray("loomisSteps"), expectedCount = 11)
    val blockInSteps = parseSteps(json.optJSONArray("blockInSteps"), expectedCount = 10)

    val analysis =
      ReferenceVisionAnalysis(
        subject = json.optString("subject", "Reference Study"),
        complexity = json.optString("complexity", "Moderate"),
        lightDirection = json.optString("lightDirection", "Upper-left key light"),
        lightSourceX = json.optDouble("lightSourceX", 0.18).toFloat().coerceIn(0.02f, 0.98f),
        lightSourceY = json.optDouble("lightSourceY", 0.15).toFloat().coerceIn(0.02f, 0.98f),
        lightTargetX = json.optDouble("lightTargetX", 0.54).toFloat().coerceIn(0.02f, 0.98f),
        lightTargetY = json.optDouble("lightTargetY", 0.50).toFloat().coerceIn(0.02f, 0.98f),
        shadowSummary = json.optString("shadowSummary", ""),
        shadowRegions = shadowRegions,
        landmarks = landmarks,
        loomisSteps = loomisSteps,
        blockInSteps = blockInSteps,
        imageAspectRatio = imageAspectRatio,
        analyzedAt = System.currentTimeMillis(),
      )

    return VisionAnalysisBundle(analysis = analysis, smartLayers = normalizedLayers)
  }

  private fun parseSteps(arr: JSONArray?, expectedCount: Int): List<TutorStep> {
    if (arr == null) return emptyList()
    val parsed = mutableListOf<TutorStep>()
    for (i in 0 until arr.length()) {
      val sObj = arr.optJSONObject(i) ?: continue
      val focusLayers = mutableListOf<SmartLayerType>()
      val fArr = sObj.optJSONArray("focusLayers")
      if (fArr != null) {
        for (j in 0 until fArr.length()) {
          runCatching { SmartLayerType.valueOf(fArr.optString(j)) }
            .getOrNull()
            ?.let { focusLayers.add(it) }
        }
      }
      parsed.add(
        TutorStep(
          stepNumber = i + 1,
          title = sObj.optString("title", "Step ${i + 1}"),
          focusLayers = focusLayers.distinct(),
          visualDemoCaption = sObj.optString("visualDemoCaption", ""),
          action = sObj.optString("action", ""),
          explanation = sObj.optString("explanation", ""),
          hint = sObj.optString("hint", ""),
          commonMistake = sObj.optString("commonMistake", ""),
          accuracyCheck = sObj.optString("accuracyCheck", ""),
        )
      )
    }
    return parsed.take(expectedCount)
  }

  private fun parsePoints(arr: JSONArray?): List<NormalizedPoint> {
    if (arr == null) return emptyList()
    val pts = ArrayList<NormalizedPoint>(arr.length())
    for (i in 0 until arr.length()) {
      val pObj = arr.optJSONObject(i) ?: continue
      pts.add(
        NormalizedPoint(
          x = pObj.optDouble("x", 0.5).toFloat().coerceIn(0.01f, 0.99f),
          y = pObj.optDouble("y", 0.5).toFloat().coerceIn(0.01f, 0.99f),
        )
      )
    }
    return pts
  }

  private fun downsampleForVision(source: Bitmap, maxEdge: Int): Bitmap {
    val w = source.width.coerceAtLeast(1)
    val h = source.height.coerceAtLeast(1)
    val longest = maxOf(w, h)
    if (longest <= maxEdge) return source
    val ratio = maxEdge.toFloat() / longest.toFloat()
    val targetW = (w * ratio).roundToInt().coerceAtLeast(1)
    val targetH = (h * ratio).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(source, targetW, targetH, true)
  }

  companion object {
    private const val TAG = "FirebaseVisionTutor"
    private const val MODEL_NAME = "gemini-1.5-flash"
  }
}
