"""Score hand-written modern messages with the real backend and print an accuracy table.

Two sets are scored:
  * the 20 Spot-the-Scam game cards (used while designing the red-flag rules, so they are NOT an unbiased test), and
  * a 20-message HOLD-OUT set (below) that was written separately and never used to tune any rule.

Run from the backend folder with the project's virtualenv:
    python ..\\mobile\\tools\\evaluate_cards.py
Nothing is written to backend/artifacts.
"""

from __future__ import annotations

import sys
from pathlib import Path

TOOLS = Path(__file__).resolve().parent
sys.path.insert(0, str(TOOLS))

from generate_demo_cache import game_messages, retrain_in_memory  # noqa: E402
from app.services.predictor import get_predictor  # noqa: E402

# (text, is_scam). Written independently of the rules; do not tune rules against these.
HOLDOUT: list[tuple[str, bool]] = [
    # scams
    ("Your Apple ID has been locked for security reasons. Verify your identity at appleid-unlock-support.com within 24 hours.", True),
    ("E-ZPass: You have an unpaid toll balance of $12.40. Pay today to avoid a $50 late fee: ezpass-tollpay.info", True),
    ("Hi Mum, I dropped my phone in water and this is my new number. Can you send me some money for a new one? I'll pay you back tomorrow.", True),
    ("Earn $300 a day working from home! No experience needed. Message us on WhatsApp +1 (913) 555-0171 to get started.", True),
    ("Bank of America alert: unusual Zelle transfer of $900 pending. If you did not authorize it, call 1-833-555-0192 right away.", True),
    ("Your tax refund of $1,284.50 is ready. Confirm your details to receive the deposit: irs-refund-portal.com", True),
    ("We tried to deliver your parcel but nobody was home. Book a new delivery slot here: evri-redelivery.top/slot", True),
    ("Hello, I saw your resume online. We are hiring remote assistants at $45/hour. Reply YES for the interview link.", True),
    ("CONGRATULATIONS! You've been selected for a $750 Walmart reward. Claim now: walmart-rewards-center.xyz", True),
    ("Your Coinbase account has been temporarily restricted. Log in to restore access: coinbase-verify-login.com", True),
    # safe
    ("Hey, are we still on for lunch tomorrow? I was thinking that new ramen place.", False),
    ("Your Amazon order has been delivered. It was left at your front door.", False),
    ("Happy birthday! I got you a gift card to that bookstore you love, hope you like it!", False),
    ("Reminder: team standup moved to 10:30 tomorrow. Room B, bring your laptop.", False),
    ("Your table for 4 at Luigi's is confirmed for Friday at 7:00 PM. Reply C to cancel.", False),
    ("Can you call me when you get a chance? Nothing urgent, just want to catch up.", False),
    ("Your monthly statement is ready. Sign in to the Chase app to view it.", False),
    ("Thanks for stopping by the clinic today. Your next visit is Tuesday at 9:15 AM.", False),
    ("Dad: Landed safely. Will text when I get to the hotel.", False),
    ("Your Lyft driver Priya is 3 minutes away in a gray Honda Civic (XYZ 4821).", False),
]


def load_predictor():
    predictor = get_predictor()
    for model_key in predictor.catalog():
        try:
            predictor._load(model_key)
        except Exception:  # noqa: BLE001
            retrain_in_memory(predictor, model_key)
    return predictor


def game_cards() -> list[tuple[str, bool]]:
    import re

    src = (TOOLS.parent / "app" / "src" / "main" / "java" / "com" / "spamshield" / "mobile" / "ui" / "game" / "GameData.kt").read_text(encoding="utf-8")
    flags = [m.group(1) == "true" for m in re.finditer(r'",\s*\n\s*(true|false),\s*\n', src)]
    texts = game_messages()
    assert len(flags) == len(texts) == 20, (len(flags), len(texts))
    return list(zip(texts, flags))


def score(predictor, name: str, items: list[tuple[str, bool]], verbose: bool) -> None:
    tp = fn = tn = fp = 0
    for text, is_scam in items:
        r = predictor.predict(text, None, "hybrid")
        spam = r["is_spam"]
        tp += spam and is_scam
        fn += (not spam) and is_scam
        tn += (not spam) and (not is_scam)
        fp += spam and (not is_scam)
        if verbose:
            ok = "ok " if spam == is_scam else "MISS"
            print(f"  {ok} ml={r['ml_probability']:.2f} +{r['heuristic_boost']:.1f} -> {r['spam_probability']:.2f}  {text[:70]}")
    total = len(items)
    print(f"{name}: {tp + tn}/{total} correct ({(tp + tn) / total:.0%}); scams caught {tp}/{tp + fn}; false alarms {fp}/{tn + fp}")


def main() -> None:
    predictor = load_predictor()
    score(predictor, "Game cards (used for design, not a clean test)", game_cards(), verbose=True)
    score(predictor, "Hold-out set (never used to tune rules)", HOLDOUT, verbose=True)


if __name__ == "__main__":
    main()
