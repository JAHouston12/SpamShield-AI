package com.spamshield.mobile.data

import com.google.gson.annotations.SerializedName

/**
 * DTOs mirroring backend/app/schemas/prediction.py.
 * Every field has a default so Gson can build the object even if the API omits something.
 */
data class PredictRequest(
    val text: String,
    val mode: String = "hybrid",
)

data class ModelRef(
    val key: String = "",
    val name: String = "",
    val family: String = "",
)

data class Contribution(
    val feature: String = "",
    val kind: String = "",
    val value: Double = 0.0,
    val contribution: Double = 0.0,
    val direction: String = "ham",
)

data class ThreatSignal(
    val id: String = "",
    val label: String = "",
    val detected: Boolean = false,
    val detail: String = "",
    val severity: String = "low",
    val weight: Double = 0.0,
)

data class PredictResponse(
    val label: String = "ham",
    @SerializedName("is_spam") val isSpam: Boolean = false,
    @SerializedName("spam_probability") val spamProbability: Double = 0.0,
    @SerializedName("ml_probability") val mlProbability: Double = 0.0,
    @SerializedName("heuristic_boost") val heuristicBoost: Double = 0.0,
    val mode: String = "hybrid",
    val confidence: Double = 0.0,
    val threshold: Double = 0.5,
    @SerializedName("risk_level") val riskLevel: String = "low",
    val model: ModelRef = ModelRef(),
    @SerializedName("cleaned_text") val cleanedText: String = "",
    val contributions: List<Contribution> = emptyList(),
    val signals: List<ThreatSignal> = emptyList(),
    val explanation: String = "",
    @SerializedName("latency_ms") val latencyMs: Double = 0.0,
)

data class ModelVote(
    val key: String = "",
    val name: String = "",
    @SerializedName("spam_probability") val spamProbability: Double = 0.0,
    @SerializedName("ml_probability") val mlProbability: Double = 0.0,
    val threshold: Double = 0.5,
    val label: String = "ham",
)

data class CompareResponse(
    val votes: List<ModelVote> = emptyList(),
    @SerializedName("spam_votes") val spamVotes: Int = 0,
    val total: Int = 0,
    val consensus: String = "ham",
)

/** Where a result came from, so the UI can be honest about it. */
enum class Source { LIVE, DEMO_CACHE, ON_DEVICE }

data class ScanResult(
    val text: String,
    val prediction: PredictResponse,
    val source: Source,
)

data class JuryResult(
    val compare: CompareResponse,
    val source: Source,
)
