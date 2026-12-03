
package com.example.finditcampus.data.repository

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.finditcampus.data.model.CloudItemReport
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class AIMatchingRepository {

    private val model = Firebase.ai(
        backend = GenerativeBackend.googleAI()
    ).generativeModel("gemini-3.8-flash")

    suspend fun compareReports(
        lostItem: CloudItemReport,
        foundCandidates: List<CloudItemReport>
    ): String = withContext(Dispatchers.IO) {

        require(lostItem.type == "LOST") {
            "The primary report must be a LOST item."
        }

        val candidates = foundCandidates
            .filter { it.type == "FOUND" }
            .take(5)

        if (candidates.isEmpty()) {
            return@withContext """{"matches":[]}"""
        }

        val lostBitmap = lostItem.imageUrl?.let {
            downloadBitmap(it)
        }

        val candidateBitmaps = candidates.map { candidate ->
            candidate.imageUrl?.let {
                downloadBitmap(it)
            }
        }

        try {
            val prompt = content {
                text(
                    """
                    You are an AI assistant for a university Lost and Found application.

                    Compare the LOST item against the FOUND item candidates.

                    LOST ITEM:
                    ID: ${lostItem.id}
                    Name: ${lostItem.itemName}
                    Category: ${lostItem.category}
                    Description: ${lostItem.description}
                    Location: ${lostItem.location}
                    Date: ${lostItem.date}
                    """.trimIndent()
                )

                if (lostBitmap != null) {
                    text("Photograph of the LOST item:")
                    image(lostBitmap)
                }

                candidates.forEachIndexed { index, candidate ->
                    text(
                        """
                        FOUND CANDIDATE ${index + 1}:
                        Candidate ID: ${candidate.id}
                        Name: ${candidate.itemName}
                        Category: ${candidate.category}
                        Description: ${candidate.description}
                        Location: ${candidate.location}
                        Date: ${candidate.date}
                        """.trimIndent()
                    )

                    val bitmap = candidateBitmaps[index]

                    if (bitmap != null) {
                        text("Photograph of FOUND candidate ${index + 1}:")
                        image(bitmap)
                    }
                }

                text(
                    """
                    Compare:
                    1. Visual similarities and differences.
                    2. Item name and category compatibility.
                    3. Distinctive identifying features.
                    4. Description compatibility.
                    5. Location and date compatibility.

                    Return valid JSON only:

                    {
                      "matches": [
                        {
                          "candidateId": "exact_candidate_id",
                          "confidence": 85,
                          "reason": "Explanation of the potential match"
                        }
                      ]
                    }

                    Rules:
                    - Confidence must be an integer from 0 to 100.
                    - Sort from highest to lowest confidence.
                    - Include only plausible matches.
                    - Never invent candidate IDs.
                    - Return an empty matches array if nothing is plausible.
                    - These results are suggestions, not proof of ownership.
                    """.trimIndent()
                )
            }

            generateWithRetry(prompt)

        } finally {
            lostBitmap?.recycle()

            candidateBitmaps.filterNotNull().forEach {
                it.recycle()
            }
        }
    }

    suspend fun searchByImage(
        searchBitmap: Bitmap,
        targetType: String,
        candidates: List<CloudItemReport>
    ): String = withContext(Dispatchers.IO) {

        require(targetType == "LOST" || targetType == "FOUND") {
            "Target type must be LOST or FOUND."
        }

        val filteredCandidates = candidates
            .filter { it.type == targetType }
            .take(5)

        if (filteredCandidates.isEmpty()) {
            return@withContext """{"matches":[]}"""
        }

        val candidateBitmaps = filteredCandidates.map { candidate ->
            candidate.imageUrl?.let {
                downloadBitmap(it)
            }
        }

        try {
            val prompt = content {
                text(
                    """
                    You are an AI assistant for a university Lost and Found application.

                    The user has provided a QUERY IMAGE.

                    The user wants to find items with report type: $targetType.

                    Analyze the query image and compare it against the supplied candidates.

                    QUERY IMAGE:
                    """.trimIndent()
                )

                image(searchBitmap)

                filteredCandidates.forEachIndexed { index, candidate ->
                    text(
                        """
                        CANDIDATE ${index + 1}:
                        Candidate ID: ${candidate.id}
                        Report type: ${candidate.type}
                        Name: ${candidate.itemName}
                        Category: ${candidate.category}
                        Description: ${candidate.description}
                        Location: ${candidate.location}
                        Date: ${candidate.date}
                        """.trimIndent()
                    )

                    val bitmap = candidateBitmaps[index]

                    if (bitmap != null) {
                        text("Photograph of candidate ${index + 1}:")
                        image(bitmap)
                    } else {
                        text("No candidate photograph is available.")
                    }
                }

                text(
                    """
                    Analyze:
                    1. Overall object appearance.
                    2. Color, shape, size and material.
                    3. Brand, model, logos and distinctive markings.
                    4. Accessories and identifying details.
                    5. Compatibility with the candidate description.

                    Do not assume that two items match merely because
                    they belong to the same general category.

                    Return valid JSON only using this structure:

                    {
                      "matches": [
                        {
                          "candidateId": "exact_candidate_id",
                          "confidence": 85,
                          "reason": "Detailed explanation of visual similarities"
                        }
                      ]
                    }

                    Rules:
                    - Candidate IDs must exactly match supplied IDs.
                    - Confidence must be an integer from 0 to 100.
                    - Sort results from highest to lowest confidence.
                    - Include only plausible matches.
                    - Return an empty matches array if no candidate is plausible.
                    - Never invent a candidate.
                    - These results are suggestions, not proof of ownership.
                    """.trimIndent()
                )
            }

            generateWithRetry(prompt)

        } finally {
            candidateBitmaps.filterNotNull().forEach {
                it.recycle()
            }
        }
    }

    private suspend fun generateWithRetry(
        prompt: Content
    ): String {

        val retryDelays = listOf(
            1500L,
            3000L,
            6000L
        )

        for (attempt in 0..retryDelays.size) {
            try {
                return model.generateContent(prompt).text
                    ?: throw Exception("Gemini returned an empty response.")

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: Exception) {

                val message = exception.message.orEmpty()

                val isTemporaryError =
                    message.contains("high demand", ignoreCase = true) ||
                            message.contains("UNAVAILABLE", ignoreCase = true) ||
                            message.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ||
                            message.contains("429") ||
                            message.contains("503") ||
                            message.contains("try again later", ignoreCase = true)

                if (!isTemporaryError || attempt == retryDelays.size) {
                    throw exception
                }

                delay(retryDelays[attempt])
            }
        }

        throw Exception("Gemini request failed after retries.")
    }

    private fun downloadBitmap(imageUrl: String): Bitmap? {

        val connection = try {
            URL(imageUrl).openConnection() as HttpURLConnection
        } catch (exception: Exception) {
            return null
        }

        connection.connectTimeout = 15000
        connection.readTimeout = 20000
        connection.requestMethod = "GET"

        return try {
            connection.connect()

            if (connection.responseCode !in 200..299) {
                return null
            }

            val bytes = connection.inputStream.use {
                it.readBytes()
            }

            if (bytes.isEmpty() || bytes.size > 5 * 1024 * 1024) {
                return null
            }

            val options = BitmapFactory.Options().apply {
                inSampleSize = 2
            }

            BitmapFactory.decodeByteArray(
                bytes,
                0,
                bytes.size,
                options
            )

        } catch (exception: Exception) {
            null

        } finally {
            connection.disconnect()
        }
    }
}
