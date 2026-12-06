package com.spamshield.mobile.ui.game

/**
 * One card in "Spot the Scam".
 * [tells] are the short clues shown after the player answers; [why] is the one-sentence lesson.
 */
data class GameCard(
    val id: Int,
    val sender: String,
    val text: String,
    val isScam: Boolean,
    val why: String,
    val tells: List<String>,
)

/** A mix of classic premium-rate spam (like the 2011 training data) and modern smishing, plus real-looking safe texts. */
object GameData {
    val cards: List<GameCard> = listOf(
        // ---- Scams -------------------------------------------------------------------------------------
        GameCard(
            1, "+1 (844) 555-0187",
            "USPS: Your package is on hold because of an unpaid $1.99 shipping fee. Pay now at usps-delivery-fee.top to release it.",
            true,
            "The post office doesn't text you a link to collect fees, and a .top address is not usps.com.",
            listOf("Surprise fee", "Odd link ending", "Courier impersonation"),
        ),
        GameCard(
            2, "24-9981",
            "Chase: A $849.00 charge was attempted on your card. If this wasn't you, log in at chase-secure-login.net to cancel it.",
            true,
            "Scammers scare you with a big charge, then send you to a lookalike site that steals your login.",
            listOf("Fear of a charge", "Lookalike domain", "Log-in link"),
        ),
        GameCard(
            3, "+44 7700 900123",
            "Congratulations! You have WON a 1000 pound Tesco gift card. Call 09061701461 to claim. Claim code KL341. Valid 12 hours only!",
            true,
            "You can't win a contest you never entered. The 09 number is a premium-rate line that bills you per minute.",
            listOf("Prize you never entered", "Premium-rate number", "12-hour deadline"),
        ),
        GameCard(
            4, "Unknown number",
            "Hi, it's your manager. I'm stuck in a meeting and need 4 Apple gift cards for a client today. Text me back and I'll explain.",
            true,
            "Bosses don't ask for gift cards by text. Gift cards are scammers' favorite payment because they can't be traced.",
            listOf("Boss impersonation", "Gift cards", "Secrecy and rush"),
        ),
        GameCard(
            5, "Netflix",
            "Your Netflix payment was declined. Update your billing info within 24 hours or your account will be cancelled: netflix-billing-update.co",
            true,
            "The real Netflix never asks you to fix billing through a texted link. Check the app directly instead.",
            listOf("Account threat", "24-hour deadline", "Fake billing link"),
        ),
        GameCard(
            6, "IRS Notice",
            "FINAL NOTICE: You owe back taxes. A warrant will be issued for your arrest unless you call 1-866-555-0133 immediately.",
            true,
            "The IRS contacts people by mail first and never threatens arrest over text.",
            listOf("Threat of arrest", "Government impersonation", "Call right now"),
        ),
        GameCard(
            7, "+1 (469) 555-0142",
            "Hey, sorry wrong number! I'm Lisa, we met at the gym last week. Here's a pic of us :) bit.ly/3xYz9Qa",
            true,
            "The 'wrong number' opener starts a scam conversation. The shortened link hides where it really goes.",
            listOf("Wrong-number opener", "Shortened link", "Too friendly"),
        ),
        GameCard(
            8, "Amazon",
            "Amazon: Someone just tried to sign in to your account from Russia. Tap to secure your account: amzn-security-check.xyz",
            true,
            "A real security alert would send you to amazon.com. The .xyz lookalike is built to harvest your password.",
            listOf("Scary location", "Lookalike domain", "Tap-now link"),
        ),
        GameCard(
            9, "FreeMsg",
            "FreeMsg: Txt WIN to 80086 now to claim your FREE ringtone! 18+ only. GBP 1.50 per msg until you reply STOP.",
            true,
            "'Free' offers like this quietly sign you up for a paid subscription. This style fills the dataset SpamShield learned from.",
            listOf("Free offer with a cost", "Short code", "ALL-CAPS hype"),
        ),
        GameCard(
            10, "Unknown number",
            "Your Social Security number has been suspended due to suspicious activity. Reply YES to speak with a federal officer.",
            true,
            "Your SSN can't be 'suspended'. Anyone asking you to reply YES is fishing for your personal details.",
            listOf("Impossible claim", "Authority pressure", "Reply bait"),
        ),
        GameCard(
            11, "Venmo",
            "You received $250 from a Venmo user. Accept within 30 minutes or it will be returned: venmo-payments-claim.com",
            true,
            "Real payment apps show money inside the app. The countdown and odd domain are there to rush you.",
            listOf("Surprise money", "Countdown", "Lookalike domain"),
        ),

        // ---- Safe --------------------------------------------------------------------------------------
        GameCard(
            12, "Mom",
            "Don't forget Grandma's birthday dinner on Sunday at 5. Can you pick up a cake on the way?",
            false,
            "A known contact, an ordinary request, no link, no money, no pressure.",
            listOf("Known sender", "Normal request", "No link"),
        ),
        GameCard(
            13, "CVS Pharmacy",
            "CVS: Your prescription is ready for pickup at 1200 Main St. Reply STOP to opt out of text alerts.",
            false,
            "You signed up for these alerts. There is no link, no payment request and no pressure.",
            listOf("You opted in", "No link", "Opt-out offered"),
        ),
        GameCard(
            14, "Alex",
            "Running 10 min late, can you grab us a table?",
            false,
            "Short, casual and specific to a plan you made. Nothing to click and nothing asked of you but a table.",
            listOf("Known sender", "Context fits", "Nothing to click"),
        ),
        GameCard(
            15, "Dr. Patel's Office",
            "Reminder: you have an appointment tomorrow at 2:30 PM. Reply C to confirm or call the number on your card.",
            false,
            "You expected this appointment, and it points you to the number you already have, not a new link.",
            listOf("Expected appointment", "No link", "Uses a number you know"),
        ),
        GameCard(
            16, "Prof. Nguyen",
            "Class is moved to Room 204 tomorrow. Please bring your laptop for the lab.",
            false,
            "A known sender with a routine update. It asks for nothing sensitive.",
            listOf("Known sender", "Routine update", "No pressure"),
        ),
        GameCard(
            17, "48271",
            "Your verification code is 482915. Don't share this code with anyone. It expires in 10 minutes.",
            false,
            "Safe only if YOU just requested a code. Never read a code back to someone who contacts you first.",
            listOf("You asked for it", "No link", "Warns not to share"),
        ),
        GameCard(
            18, "Sam",
            "Did you see the game last night?! That ending was insane",
            false,
            "Casual chat from a friend. The enthusiasm is not a red flag when nothing is being asked of you.",
            listOf("Known sender", "No ask", "Casual tone"),
        ),
        GameCard(
            19, "Uber",
            "Your driver Marcus is arriving in 2 minutes in a white Toyota Camry (ABC 1234).",
            false,
            "You just requested a ride, so the timing matches. It has a plate number you can verify and no link.",
            listOf("You just ordered", "Verifiable details", "No link"),
        ),
        GameCard(
            20, "Roommate",
            "I'll send you the $40 for groceries tonight, thanks for covering me!",
            false,
            "Money is mentioned, but it's going TO you, from someone you know, and nothing is asked of you.",
            listOf("Known sender", "Matches real life", "Nothing asked of you"),
        ),
    )
}
