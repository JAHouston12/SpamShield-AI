package com.spamshield.mobile.data

import kotlin.math.exp
import kotlin.math.min

/**
 * "On-device lite": a small Kotlin port of the backend's threat-signal heuristics
 * (backend/app/services/signals.py). It is used only when the server can't be reached and there is no
 * saved demo answer for the message. It is far less accurate than the 10-model backend, and the UI says so.
 */
object OnDeviceLite {

    private val LINK = Regex(
        "(https?://\\S+|www\\.\\S+|\\b[a-z0-9-]+\\.(?:ly|com|net|org|io|co|me|xyz|info|biz|link|top|uk|app|site|club)(?:/\\S*)?)",
        RegexOption.IGNORE_CASE,
    )
    private val URGENCY = Regex(
        "\\b(urgent|immediately|now|today only|expires?|limited|act fast|last chance|asap|final notice)\\b",
        RegexOption.IGNORE_CASE,
    )
    private val PRIZE = Regex(
        "\\b(won|winner|win|prize|award|free|bonus|claim|reward|selected|congratulations?)\\b",
        RegexOption.IGNORE_CASE,
    )
    private val CTA = Regex("\\b(click|call|text|reply|txt|send|visit|tap|subscribe|redeem)\\b", RegexOption.IGNORE_CASE)
    private val CREDENTIALS = Regex(
        "\\b(password|verify|verification|account|bank|login|pin|ssn|security code|suspend(?:ed)?|locked)\\b",
        RegexOption.IGNORE_CASE,
    )
    private val DELIVERY = Regex(
        "\\b(parcel|package|courier|shipment|undelivered|delivery|redeliver|reschedule|tracking|customs fee" +
            "|dhl|ups|usps|fedex|royal mail|evri|hermes)\\b",
        RegexOption.IGNORE_CASE,
    )
    // Social-engineering patterns (same regexes as the backend's signals.py).
    private val GIFTCARD = Regex(
        """\b(?:(?:buy|get|purchase|need|send|pick up|grab|order)\w*\s+(?:me\s+|us\s+)?""" +
            """(?:\d+|a|an|some|two|three|four|five|several)\s+(?:[a-z]+\s+){0,2}gift\s*cards?""" +
            """|gift\s*cards?\s+(?:codes?|numbers?|pins?)""" +
            """|(?:itunes|google play|steam) cards?|western union|moneygram|bitcoin|wire (?:the )?money)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val AUTHORITY = Regex(
        """\b(?:(?:it['\u2019]?s|this is)\s+(?:your|the)\s+(?:boss|manager|supervisor|ceo|director|principal|landlord)""" +
            """|irs|fbi|warrant|arrest|federal officer|sheriff)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val PRESSURE = Regex(
        """\b(?:stuck in a (?:meeting|class)|can['\u2019]?t (?:talk|call)(?: right now)?|text me back|i['\u2019]?ll explain""" +
            """|i will explain|don['\u2019]?t tell|do not tell|keep (?:this|it) (?:between us|secret|quiet|confidential)""" +
            """|don['\u2019]?t call|do not call)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val WRONG_NUMBER = Regex("""\b(?:wrong number|we met (?:at|last|on|through)|remember me\?)""", RegexOption.IGNORE_CASE)
    private val PHONE = Regex("\\b\\d{5,}\\b")
    private val CURRENCY = Regex("[\u00A3\$\u20AC]|\\b(?:gbp|usd|pounds?|dollars?)\\b", RegexOption.IGNORE_CASE)

    private const val MAX_BOOST = 4.5
    private const val BIAS = -2.5
    private const val SLOPE = 1.25

    private fun found(rx: Regex, text: String): List<String> =
        rx.findAll(text).map { it.value.lowercase() }.toSortedSet().toList()

    private fun signal(id: String, label: String, terms: List<String>, severity: String, hit: Boolean = terms.isNotEmpty(), detail: String? = null): ThreatSignal {
        val weight = if (!hit) 0.0 else when (severity) { "high" -> 1.5; "medium" -> 0.9; else -> 0.5 }
        return ThreatSignal(
            id = id,
            label = label,
            detected = hit,
            detail = detail ?: terms.take(4).joinToString(", ").ifEmpty { "None" },
            severity = severity,
            weight = weight,
        )
    }

    fun analyze(text: String): PredictResponse {
        val letters = text.filter { it.isLetter() }
        val upperRatio = if (letters.isEmpty()) 0.0 else letters.count { it.isUpperCase() }.toDouble() / letters.length

        val signals = listOf(
            signal("link", "Embedded link", found(LINK, text), "high"),
            signal("credentials", "Account / credential lure", found(CREDENTIALS, text), "high"),
            signal("delivery", "Courier impersonation", found(DELIVERY, text), "medium"),
            signal("prize", "Prize or reward language", found(PRIZE, text), "medium"),
            signal("urgency", "Urgency pressure", found(URGENCY, text), "medium"),
            signal("money", "Money or currency", found(CURRENCY, text), "medium"),
            signal("shortcode", "Premium number / short code", found(PHONE, text), "medium"),
            signal("giftcard", "Gift card / untraceable payment", found(GIFTCARD, text), "high"),
            signal("authority", "Boss or authority impersonation", found(AUTHORITY, text), "medium"),
            signal("pressure", "Secrecy or pressure to reply", found(PRESSURE, text), "medium"),
            signal("wrongnumber", "Wrong-number opener", found(WRONG_NUMBER, text), "medium"),
            signal("cta", "Call to action", found(CTA, text), "low"),
            signal(
                "shouting", "Excessive capitals", emptyList(), "low",
                hit = upperRatio > 0.3 && letters.length > 10,
                detail = "${(upperRatio * 100).toInt()}% of letters uppercase",
            ),
        )

        val boost = min(signals.sumOf { it.weight }, MAX_BOOST)
        val p = 1.0 / (1.0 + exp(-(BIAS + SLOPE * boost)))
        val isSpam = p >= 0.5
        val risk = when {
            p >= 0.9 -> "critical"
            p >= 0.6 -> "high"
            p >= 0.3 -> "elevated"
            else -> "low"
        }

        // Turn each detected term into a "contribution" so the message can still be marked up.
        val contributions = signals.filter { it.detected }.flatMap { s ->
            val terms = s.detail.split(",").map { it.trim() }.filter { it.isNotEmpty() && !it.endsWith("uppercase") }
            terms.map { term ->
                Contribution(feature = term, kind = "token", value = 1.0, contribution = s.weight / terms.size.coerceAtLeast(1), direction = "spam")
            }
        }

        val hits = signals.filter { it.detected }
        val explanation = if (hits.isEmpty()) {
            "On-device check found no common spam red flags. This is a lightweight estimate made without the server's machine-learning models."
        } else {
            "On-device check found ${hits.size} red flag${if (hits.size == 1) "" else "s"}: " +
                hits.joinToString(", ") { it.label.lowercase() } +
                ". This is a lightweight estimate made without the server's machine-learning models."
        }

        return PredictResponse(
            label = if (isSpam) "spam" else "ham",
            isSpam = isSpam,
            spamProbability = p,
            mlProbability = 0.0,
            heuristicBoost = boost,
            mode = "on-device",
            confidence = if (isSpam) p else 1 - p,
            threshold = 0.5,
            riskLevel = risk,
            model = ModelRef("on_device_lite", "On-device heuristics", "rules"),
            cleanedText = text.lowercase(),
            contributions = contributions,
            signals = signals,
            explanation = explanation,
            latencyMs = 0.0,
        )
    }
}
