
package com.example.finditcampus.data.model

data class AIMatchResult(
    val candidateId: String = "",
    val confidence: Int = 0,
    val reason: String = ""
)

data class AIMatchResponse(
    val matches: List<AIMatchResult> = emptyList()
)
