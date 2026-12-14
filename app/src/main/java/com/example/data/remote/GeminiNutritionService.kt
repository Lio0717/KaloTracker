package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Log
import com.example.domain.model.FoodItemDraft
import com.example.domain.model.GeminiAnalysisResult
import com.example.domain.model.NutritionTotals
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "GeminiNutritionService"

class GeminiNutritionService(private val context: Context) {

    private val nutritionSchema = Schema.obj(
        properties = mapOf(
            "success" to Schema.boolean(description = "True if recognizable food was identified; false otherwise"),
            "errorMessage" to Schema.string(
                description = "Helpful explanation when success is false or no food is recognizable",
                nullable = true
            ),
            "foodItems" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Clear name of the identified food item"),
                        "estimatedServingGrams" to Schema.double(description = "Estimated serving weight in grams"),
                        "calories" to Schema.integer(description = "Estimated calories in kcal"),
                        "protein" to Schema.double(description = "Estimated protein in grams"),
                        "carbs" to Schema.double(description = "Estimated carbohydrates in grams"),
                        "fat" to Schema.double(description = "Estimated fat in grams")
                    )
                ),
                description = "List of identified food items with separate nutritional estimates"
            ),
            "total" to Schema.obj(
                properties = mapOf(
                    "calories" to Schema.integer(description = "Total estimated calories in kcal"),
                    "protein" to Schema.double(description = "Total estimated protein in grams"),
                    "carbs" to Schema.double(description = "Total estimated carbohydrates in grams"),
                    "fat" to Schema.double(description = "Total estimated fat in grams")
                ),
                description = "Sum of estimated nutritional values across all identified food items"
            ),
            "assumptions" to Schema.array(
                items = Schema.string(),
                description = "Clear assumptions about portion size, preparation method, and hidden ingredients"
            ),
            "confidenceNote" to Schema.string(
                description = "Uncertainty note explaining visual estimate limitations"
            )
        ),
        optionalProperties = listOf("errorMessage")
    )

    private val sharedGenerationConfig by lazy {
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = nutritionSchema
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = sharedGenerationConfig,
            systemInstruction = content {
                text(SYSTEM_PROMPT)
            }
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = sharedGenerationConfig,
            systemInstruction = content {
                text(SYSTEM_PROMPT)
            }
        )
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun isFallbackEligibleError(throwable: Throwable): Boolean {
        var current: Throwable? = throwable
        while (current != null) {
            val className = current::class.simpleName.orEmpty().lowercase()
            val msg = current.message.orEmpty().lowercase()
            if (className.contains("quota") ||
                className.contains("serviceunavailable") ||
                msg.contains("high demand") ||
                msg.contains("503") ||
                msg.contains("unavailable") ||
                msg.contains("overloaded") ||
                msg.contains("429") ||
                msg.contains("resource_exhausted") ||
                msg.contains("quota") ||
                msg.contains("exceeded") ||
                msg.contains("rate limit") ||
                msg.contains("rate-limits") ||
                msg.contains("free_tier") ||
                msg.contains("try again later")
            ) {
                return true
            }
            current = current.cause
        }
        return false
    }

    private fun isQuotaError(throwable: Throwable): Boolean {
        var current: Throwable? = throwable
        while (current != null) {
            val className = current::class.simpleName.orEmpty().lowercase()
            val msg = current.message.orEmpty().lowercase()
            if (className.contains("quota") ||
                msg.contains("quota") ||
                msg.contains("exceeded") ||
                msg.contains("429") ||
                msg.contains("resource_exhausted") ||
                msg.contains("free_tier")
            ) {
                return true
            }
            current = current.cause
        }
        return false
    }

    suspend fun analyzeFoodImage(imageUri: Uri): GeminiAnalysisResult {
        if (!isNetworkAvailable()) {
            return GeminiAnalysisResult(
                success = false,
                errorMessage = "No internet connection detected. Connect to Wi-Fi or mobile data to analyze meals with Gemini AI."
            )
        }

        val bitmap = withContext(Dispatchers.IO) {
            decodeAndResizeBitmap(imageUri)
        } ?: return GeminiAnalysisResult(
            success = false,
            errorMessage = "Could not load the selected image. Please choose another photo."
        )

        return try {
            val promptContent = content {
                image(bitmap)
                text(
                    "Analyze the visible food items in this meal image. " +
                        "Estimate serving size in grams, calories (kcal), protein (g), carbs (g), and fat (g) for each item, " +
                        "list key preparation/portion assumptions, and provide a visual uncertainty note."
                )
            }

            val response = withTimeout(60_000L) {
                val attempts = if (primaryQuotaExhausted) {
                    listOf("gemini-3.5-flash-lite" to fallbackModel)
                } else {
                    listOf(
                        "gemini-3.8-flash" to primaryModel,
                        "gemini-3.5-flash-lite" to fallbackModel,
                        "gemini-3.5-flash-lite" to fallbackModel
                    )
                }
                var lastError: Exception? = null
                var resultResponse: com.google.firebase.ai.type.GenerateContentResponse? = null

                for ((index, entry) in attempts.withIndex()) {
                    val (modelName, modelInstance) = entry
                    try {
                        resultResponse = modelInstance.generateContent(promptContent)
                        break
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        lastError = e
                        if (modelName == "gemini-3.8-flash" && isQuotaError(e)) {
                            primaryQuotaExhausted = true
                        }
                        if (isFallbackEligibleError(e) && index < attempts.lastIndex) {
                            Log.w(TAG, "Model $modelName experienced demand/quota limit; retrying fallback.", e)
                            delay(if (index == 0) 500L else 1100L)
                        } else {
                            throw e
                        }
                    }
                }

                resultResponse ?: throw (lastError ?: IllegalStateException("Analysis failed"))
            }

            val jsonText = response.text
            if (jsonText.isNullOrBlank()) {
                GeminiAnalysisResult(
                    success = false,
                    errorMessage = "Gemini returned an empty response. Please try again."
                )
            } else {
                parseResponseJson(jsonText)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini food analysis timed out", e)
            GeminiAnalysisResult(
                success = false,
                errorMessage = "Analysis timed out after 60 seconds. Check your connection and try again."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini food analysis failed", e)
            val rawMsg = e.localizedMessage.orEmpty()
            val friendlyMsg = when {
                rawMsg.contains("403") || rawMsg.contains("App Check", ignoreCase = true) ->
                    "Firebase App Check verification failed (HTTP 403). If running a debug build on a physical phone, register the Logcat App Check debug token in Firebase Console or use a signed Release build."
                isQuotaError(e) ->
                    "Daily Gemini AI request quota has been reached for now. Please try again later or log your meal manually."
                isFallbackEligibleError(e) ->
                    "Gemini AI servers are temporarily busy right now. Please tap Retry in a few seconds or log your meal manually."
                else -> rawMsg.ifBlank { "Failed to analyze food image. Please try again." }
            }
            GeminiAnalysisResult(
                success = false,
                errorMessage = friendlyMsg
            )
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    private fun parseResponseJson(jsonString: String): GeminiAnalysisResult {
        return try {
            val root = JSONObject(jsonString)
            val success = root.optBoolean("success", false)
            val errorMsg = root.optString("errorMessage").takeIf { it.isNotBlank() && it != "null" }

            val itemsArray = root.optJSONArray("foodItems")
            val parsedItems = mutableListOf<FoodItemDraft>()
            if (itemsArray != null) {
                for (i in 0 until itemsArray.length()) {
                    val obj = itemsArray.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim()
                    if (name.isEmpty()) continue
                    parsedItems.add(
                        FoodItemDraft(
                            localId = System.nanoTime() + i,
                            name = name,
                            servingGrams = obj.optDouble("estimatedServingGrams", 100.0).coerceAtLeast(1.0),
                            calories = obj.optInt("calories", 0).coerceAtLeast(0),
                            protein = obj.optDouble("protein", 0.0).coerceAtLeast(0.0),
                            carbs = obj.optDouble("carbs", 0.0).coerceAtLeast(0.0),
                            fat = obj.optDouble("fat", 0.0).coerceAtLeast(0.0)
                        )
                    )
                }
            }

            if (!success || parsedItems.isEmpty()) {
                return GeminiAnalysisResult(
                    success = false,
                    errorMessage = errorMsg
                        ?: "No recognizable food items were detected. Try taking a clearer, well-lit photo of your meal."
                )
            }

            val totalObj = root.optJSONObject("total")
            val total = if (totalObj != null) {
                NutritionTotals(
                    calories = totalObj.optInt("calories", parsedItems.sumOf { it.calories }),
                    protein = totalObj.optDouble("protein", parsedItems.sumOf { it.protein }),
                    carbs = totalObj.optDouble("carbs", parsedItems.sumOf { it.carbs }),
                    fat = totalObj.optDouble("fat", parsedItems.sumOf { it.fat })
                )
            } else {
                NutritionTotals(
                    calories = parsedItems.sumOf { it.calories },
                    protein = parsedItems.sumOf { it.protein },
                    carbs = parsedItems.sumOf { it.carbs },
                    fat = parsedItems.sumOf { it.fat }
                )
            }

            val assumptionsArray = root.optJSONArray("assumptions")
            val assumptions = mutableListOf<String>()
            if (assumptionsArray != null) {
                for (i in 0 until assumptionsArray.length()) {
                    val note = assumptionsArray.optString(i).trim()
                    if (note.isNotEmpty()) assumptions.add(note)
                }
            }

            val confidenceNote = root.optString("confidenceNote")
                .takeIf { it.isNotBlank() && it != "null" }
                ?: "Visual estimates may differ from actual nutritional values."

            GeminiAnalysisResult(
                success = true,
                foodItems = parsedItems,
                total = total,
                assumptions = assumptions,
                confidenceNote = confidenceNote
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse Gemini JSON response: $jsonString", e)
            GeminiAnalysisResult(
                success = false,
                errorMessage = "Could not interpret the AI nutrition response. Please try again."
            )
        }
    }

    private fun decodeAndResizeBitmap(uri: Uri): Bitmap? {
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val maxDim = 1024
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim * 2 || bounds.outHeight / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val orientation = resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val rotated = rotateBitmapIfNeeded(rawBitmap, orientation)
            if (rotated !== rawBitmap) rawBitmap.recycle()

            val largestSide = max(rotated.width, rotated.height)
            if (largestSide > maxDim) {
                val scale = maxDim.toFloat() / largestSide.toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    rotated,
                    (rotated.width * scale).roundToInt().coerceAtLeast(1),
                    (rotated.height * scale).roundToInt().coerceAtLeast(1),
                    true
                )
                if (scaled !== rotated) rotated.recycle()
                scaled
            } else {
                rotated
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error decoding bitmap from URI: $uri", e)
            null
        }
    }

    private fun rotateBitmapIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    companion object {
        @Volatile
        private var primaryQuotaExhausted: Boolean = false

        private const val SYSTEM_PROMPT = """
You are the food recognition and nutritional estimation engine for KaloTracker, an AI-powered calorie tracking application.

Your responsibility is to analyze uploaded food images and provide reasonable estimated nutritional information.

Instructions:
1. Identify the visible food items in the submitted image.
2. Estimate the likely serving size and weight in grams.
3. Estimate the calorie content of each identified food item.
4. Estimate protein, carbohydrates, and fat in grams.
5. Calculate the total estimated nutritional values.
6. Clearly identify assumptions about serving size, preparation method, and ingredients.
7. If multiple food items are visible, analyze them separately.
8. Do not invent ingredients that cannot reasonably be identified.
9. If the image is unclear or does not contain recognizable food, set success to false and report in errorMessage that the image cannot be analyzed reliably.
10. Never present estimated nutritional information as exact measurements.
11. Do not provide medical diagnoses or prescribe diets.

Output Requirements:
- Return valid JSON matching the requested schema.
- All nutritional values must be numeric.
- Include an uncertainty note explaining limitations of the visual estimate.
- If portion size cannot be determined confidently, state the assumption so the user can edit it.
"""
    }
}
