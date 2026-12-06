package com.spamshield.mobile.data

/** One-tap sample messages for the Scan screen. These also have cached answers (see DemoCache). */
data class SampleMessage(val title: String, val text: String)

object DemoMessages {
    const val PACKAGE = "USPS: Your package could not be delivered due to an incorrect address. " +
        "Reschedule within 24 hours to avoid a returns fee: http://usps-redeliver.top/track"

    const val BANK = "URGENT: Your Chase account has been locked after suspicious activity. " +
        "Verify your login immediately at chase-secure-verify.com or your account will be suspended."

    const val PRIZE = "Congratulations! You have been selected to win a FREE iPhone 15. " +
        "Claim your prize now: text WIN to 80082. Limited time only!"

    const val FRIEND = "Hey, are we still on for lunch tomorrow? I can do 12:30 at the usual place."

    val all = listOf(
        SampleMessage("Package scam", PACKAGE),
        SampleMessage("Bank alert", BANK),
        SampleMessage("Free prize", PRIZE),
        SampleMessage("Friend text", FRIEND),
    )
}
