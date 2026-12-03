
package com.example.finditcampus.data.repository

import com.example.finditcampus.data.model.AIMatchResponse
import com.example.finditcampus.data.model.AIMatchResult
import com.example.finditcampus.data.model.CloudItemReport
import org.json.JSONObject

object AIMatchParser {

    fun parse(
        rawResponse: String,
        validCandidates: List<CloudItemReport>
    ): AIMatchResponse {

        return try {

            val jsonText = extractJson(rawResponse)

            val json = JSONObject(jsonText)

            val matchesArray = json.optJSONArray("matches")
                ?: return AIMatchResponse()

            // Only IDs belonging to the supplied candidate reports are accepted.
            // Do not hardcode FOUND here because image search supports LOST too.
            val validIds = validCandidates
                .filter { it.id.isNotBlank() }
                .map { it.id }
                .toSet()

            val results = mutableListOf<AIMatchResult>()

            for (i in 0 until matchesArray.length()) {

                val item = matchesArray.optJSONObject(i)
                    ?: continue

                val candidateId = item.optString("candidateId", "")

                if (candidateId !in validIds) {
                    continue
                }

                val confidence = item.optInt("confidence", -1)

                if (confidence !in 0..100) {
                    continue
                }

                val reason = item.optString(
                    "reason",
                    "Potential visual match"
                )

                results.add(
                    AIMatchResult(
                        candidateId = candidateId,
                        confidence = confidence,
                        reason = reason
                    )
                )
            }

            AIMatchResponse(
                matches = results
                    .distinctBy { it.candidateId }
                    .sortedByDescending { it.confidence }
            )

        } catch (exception: Exception) {
            AIMatchResponse()
        }
    }

    private fun extractJson(response: String): String {

        val cleaned = response
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val startIndex = cleaned.indexOf('{')
        val endIndex = cleaned.lastIndexOf('}')

        if (startIndex == -1 || endIndex == -1 || endIndex < startIndex) {
            throw IllegalArgumentException(
                "Gemini did not return valid JSON."
            )
        }

        return cleaned.substring(
            startIndex,
            endIndex + 1
        )
    }
}
