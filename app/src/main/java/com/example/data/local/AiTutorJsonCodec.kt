package com.example.data.local

import org.json.JSONArray
import org.json.JSONObject

object AiTutorJsonCodec {
  fun encodeVisionAnalysis(analysis: ReferenceVisionAnalysis): JSONObject =
    JSONObject().apply {
      put("subject", analysis.subject)
      put("complexity", analysis.complexity)
      put("lightDirection", analysis.lightDirection)
      put("lightSourceX", analysis.lightSourceX.toDouble())
      put("lightSourceY", analysis.lightSourceY.toDouble())
      put("lightTargetX", analysis.lightTargetX.toDouble())
      put("lightTargetY", analysis.lightTargetY.toDouble())
      put("shadowSummary", analysis.shadowSummary)
      put("imageAspectRatio", analysis.imageAspectRatio.toDouble())
      put("analyzedAt", analysis.analyzedAt)

      put(
        "shadowRegions",
        JSONArray().apply {
          analysis.shadowRegions.forEach { region ->
            put(
              JSONObject().apply {
                put("label", region.label)
                put("intensity", region.intensity)
                put("points", encodePoints(region.points))
              }
            )
          }
        },
      )

      put(
        "landmarks",
        JSONArray().apply {
          analysis.landmarks.forEach { lm ->
            put(
              JSONObject().apply {
                put("name", lm.name)
                put("x", lm.x.toDouble())
                put("y", lm.y.toDouble())
                put("note", lm.note)
              }
            )
          }
        },
      )

      put("loomisSteps", encodeSteps(analysis.loomisSteps))
      put("blockInSteps", encodeSteps(analysis.blockInSteps))
    }

  fun decodeVisionAnalysis(obj: JSONObject?): ReferenceVisionAnalysis? {
    if (obj == null) return null
    return runCatching {
        val shadowRegions = mutableListOf<VisionShadowRegion>()
        val shadowArr = obj.optJSONArray("shadowRegions")
        if (shadowArr != null) {
          for (i in 0 until shadowArr.length()) {
            val rObj = shadowArr.optJSONObject(i) ?: continue
            shadowRegions.add(
              VisionShadowRegion(
                label = rObj.optString("label", "Shadow"),
                intensity = rObj.optString("intensity", "Core Shadow"),
                points = decodePoints(rObj.optJSONArray("points")),
              )
            )
          }
        }

        val landmarks = mutableListOf<VisionLandmark>()
        val lmArr = obj.optJSONArray("landmarks")
        if (lmArr != null) {
          for (i in 0 until lmArr.length()) {
            val lObj = lmArr.optJSONObject(i) ?: continue
            landmarks.add(
              VisionLandmark(
                name = lObj.optString("name", "Landmark"),
                x = lObj.optDouble("x", 0.5).toFloat().coerceIn(0f, 1f),
                y = lObj.optDouble("y", 0.5).toFloat().coerceIn(0f, 1f),
                note = lObj.optString("note", ""),
              )
            )
          }
        }

        ReferenceVisionAnalysis(
          subject = obj.optString("subject", "Study Subject"),
          complexity = obj.optString("complexity", "Moderate"),
          lightDirection = obj.optString("lightDirection", "Upper-left key light"),
          lightSourceX = obj.optDouble("lightSourceX", 0.18).toFloat().coerceIn(0f, 1f),
          lightSourceY = obj.optDouble("lightSourceY", 0.15).toFloat().coerceIn(0f, 1f),
          lightTargetX = obj.optDouble("lightTargetX", 0.55).toFloat().coerceIn(0f, 1f),
          lightTargetY = obj.optDouble("lightTargetY", 0.52).toFloat().coerceIn(0f, 1f),
          shadowSummary = obj.optString("shadowSummary", ""),
          shadowRegions = shadowRegions,
          landmarks = landmarks,
          loomisSteps = decodeSteps(obj.optJSONArray("loomisSteps")),
          blockInSteps = decodeSteps(obj.optJSONArray("blockInSteps")),
          imageAspectRatio = obj.optDouble("imageAspectRatio", 0.75).toFloat().coerceIn(0.2f, 5f),
          analyzedAt = obj.optLong("analyzedAt", System.currentTimeMillis()),
        )
      }
      .getOrNull()
  }

  fun encodeSmartLayers(layers: List<SmartLayerState>): JSONArray =
    JSONArray().apply {
      layers.forEach { layer ->
        put(
          JSONObject().apply {
            put("type", layer.type.name)
            put("isVisible", layer.isVisible)
            put("isLocked", layer.isLocked)
            put("opacity", layer.opacity.toDouble())
            put(
              "primitives",
              JSONArray().apply {
                layer.primitives.forEach { prim ->
                  put(
                    JSONObject().apply {
                      put("kind", prim.kind.name)
                      put("points", encodePoints(prim.points))
                      put("cx", prim.cx.toDouble())
                      put("cy", prim.cy.toDouble())
                      put("rx", prim.rx.toDouble())
                      put("ry", prim.ry.toDouble())
                      put("rotationDegrees", prim.rotationDegrees.toDouble())
                      put("dashed", prim.dashed)
                      put("filled", prim.filled)
                      put("label", prim.label)
                    }
                  )
                }
              },
            )
          }
        )
      }
    }

  fun decodeSmartLayers(arr: JSONArray?): List<SmartLayerState> {
    if (arr == null || arr.length() == 0) {
      return SmartLayerType.entries.map { SmartLayerState(it) }
    }
    val byType = mutableMapOf<SmartLayerType, SmartLayerState>()
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      val type =
        runCatching { SmartLayerType.valueOf(obj.optString("type")) }.getOrNull() ?: continue
      val primsArr = obj.optJSONArray("primitives")
      val primitives = mutableListOf<SmartLayerPrimitive>()
      if (primsArr != null) {
        for (j in 0 until primsArr.length()) {
          val pObj = primsArr.optJSONObject(j) ?: continue
          val kind =
            runCatching { SmartPrimitiveKind.valueOf(pObj.optString("kind")) }
              .getOrDefault(SmartPrimitiveKind.LINE)
          primitives.add(
            SmartLayerPrimitive(
              kind = kind,
              points = decodePoints(pObj.optJSONArray("points")),
              cx = pObj.optDouble("cx", 0.5).toFloat().coerceIn(0f, 1f),
              cy = pObj.optDouble("cy", 0.5).toFloat().coerceIn(0f, 1f),
              rx = pObj.optDouble("rx", 0.2).toFloat().coerceIn(0.01f, 1f),
              ry = pObj.optDouble("ry", 0.2).toFloat().coerceIn(0.01f, 1f),
              rotationDegrees = pObj.optDouble("rotationDegrees", 0.0).toFloat(),
              dashed = pObj.optBoolean("dashed", false),
              filled = pObj.optBoolean("filled", false),
              label = pObj.optString("label", ""),
            )
          )
        }
      }
      byType[type] =
        SmartLayerState(
          type = type,
          isVisible = obj.optBoolean("isVisible", true),
          isLocked = obj.optBoolean("isLocked", false),
          opacity = obj.optDouble("opacity", type.defaultOpacity.toDouble()).toFloat().coerceIn(0.05f, 1f),
          primitives = primitives,
        )
    }
    return SmartLayerType.entries.map { type -> byType[type] ?: SmartLayerState(type) }
  }

  private fun encodeSteps(steps: List<TutorStep>): JSONArray =
    JSONArray().apply {
      steps.forEach { step ->
        put(
          JSONObject().apply {
            put("stepNumber", step.stepNumber)
            put("title", step.title)
            put(
              "focusLayers",
              JSONArray().apply { step.focusLayers.forEach { put(it.name) } },
            )
            put("visualDemoCaption", step.visualDemoCaption)
            put("action", step.action)
            put("explanation", step.explanation)
            put("hint", step.hint)
            put("commonMistake", step.commonMistake)
            put("accuracyCheck", step.accuracyCheck)
          }
        )
      }
    }

  private fun decodeSteps(arr: JSONArray?): List<TutorStep> {
    if (arr == null) return emptyList()
    val list = mutableListOf<TutorStep>()
    for (i in 0 until arr.length()) {
      val sObj = arr.optJSONObject(i) ?: continue
      val focusArr = sObj.optJSONArray("focusLayers")
      val focusLayers = mutableListOf<SmartLayerType>()
      if (focusArr != null) {
        for (j in 0 until focusArr.length()) {
          runCatching { SmartLayerType.valueOf(focusArr.optString(j)) }
            .getOrNull()
            ?.let { focusLayers.add(it) }
        }
      }
      list.add(
        TutorStep(
          stepNumber = sObj.optInt("stepNumber", i + 1),
          title = sObj.optString("title", "Step ${i + 1}"),
          focusLayers = focusLayers,
          visualDemoCaption = sObj.optString("visualDemoCaption", ""),
          action = sObj.optString("action", ""),
          explanation = sObj.optString("explanation", ""),
          hint = sObj.optString("hint", ""),
          commonMistake = sObj.optString("commonMistake", ""),
          accuracyCheck = sObj.optString("accuracyCheck", ""),
        )
      )
    }
    return list
  }

  private fun encodePoints(points: List<NormalizedPoint>): JSONArray =
    JSONArray().apply {
      points.forEach { pt ->
        put(
          JSONObject().apply {
            put("x", pt.x.toDouble())
            put("y", pt.y.toDouble())
          }
        )
      }
    }

  private fun decodePoints(arr: JSONArray?): List<NormalizedPoint> {
    if (arr == null) return emptyList()
    val pts = ArrayList<NormalizedPoint>(arr.length())
    for (i in 0 until arr.length()) {
      val pObj = arr.optJSONObject(i) ?: continue
      pts.add(
        NormalizedPoint(
          x = pObj.optDouble("x", 0.5).toFloat().coerceIn(0f, 1f),
          y = pObj.optDouble("y", 0.5).toFloat().coerceIn(0f, 1f),
        )
      )
    }
    return pts
  }
}
