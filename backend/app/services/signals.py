"""Threat-intelligence heuristics that complement the ML model.

The SMS Spam Collection (2011) is dominated by premium-rate SMS spam, so modern smishing patterns such as
URL-shortener links and account-verification lures are under-represented. These weighted signals are
explainable on their own and, in hybrid mode, shift the model's log-odds by a capped amount.
"""

from __future__ import annotations

import re
from dataclasses import asdict, dataclass

from ml.preprocessing import CURRENCY_RE, PHONE_RE

LINK_RE = re.compile(
    r"(https?://\S+|www\.\S+|\b[a-z0-9-]+\.(?:ly|com|net|org|io|co|me|xyz|info|biz|link|top|uk|app|site|club)(?:/\S*)?)",
    re.I,
)
URGENCY_RE = re.compile(
    r"\b(urgent|immediately|now|today only|expires?|limited|act fast|last chance|asap|final notice)\b", re.I
)
PRIZE_RE = re.compile(r"\b(won|winner|win|prize|award|free|bonus|claim|reward|selected|congratulations?)\b", re.I)
CTA_RE = re.compile(r"\b(click|call|text|reply|txt|send|visit|tap|subscribe|redeem)\b", re.I)
CREDENTIAL_RE = re.compile(
    r"\b(password|verify|verification|account|bank|login|pin|ssn|security code|suspend(ed)?|locked)\b", re.I
)
DELIVERY_RE = re.compile(
    r"\b(parcel|package|courier|shipment|undelivered|delivery|redeliver|reschedule|tracking|customs fee"
    r"|dhl|ups|usps|fedex|royal mail|evri|hermes)\b",
    re.I,
)

# Social-engineering patterns that carry no link and no keywords from the 2011 training data:
# gift-card / untraceable-payment requests, "it's your boss" impersonation, secrecy or "text me back"
# pressure, and the "wrong number" conversation opener.
GIFTCARD_RE = re.compile(
    r"\b(?:(?:buy|get|purchase|need|send|pick up|grab|order)\w*\s+(?:me\s+|us\s+)?"
    r"(?:\d+|a|an|some|two|three|four|five|several)\s+(?:[a-z]+\s+){0,2}gift\s*cards?"
    r"|gift\s*cards?\s+(?:codes?|numbers?|pins?)"
    r"|(?:itunes|google play|steam) cards?|western union|moneygram|bitcoin|wire (?:the )?money)\b",
    re.I,
)
AUTHORITY_RE = re.compile(
    r"\b(?:(?:it['’]?s|this is)\s+(?:your|the)\s+(?:boss|manager|supervisor|ceo|director|principal|landlord)"
    r"|irs|fbi|warrant|arrest|federal officer|sheriff)\b",
    re.I,
)
PRESSURE_RE = re.compile(
    r"\b(?:stuck in a (?:meeting|class)|can['’]?t (?:talk|call)(?: right now)?|text me back|i['’]?ll explain"
    r"|i will explain|don['’]?t tell|do not tell|keep (?:this|it) (?:between us|secret|quiet|confidential)"
    r"|don['’]?t call|do not call)\b",
    re.I,
)
WRONG_NUMBER_RE = re.compile(r"\b(?:wrong number|we met (?:at|last|on|through)|remember me\?)", re.I)

SEVERITY_WEIGHT = {"high": 1.5, "medium": 0.9, "low": 0.5}
MAX_HEURISTIC_LOGIT = 3.5


@dataclass
class Signal:
    id: str
    label: str
    detected: bool
    detail: str
    severity: str
    weight: float


def extract_signals(text: str) -> list[dict]:
    letters = [c for c in text if c.isalpha()]
    upper_ratio = sum(c.isupper() for c in letters) / len(letters) if letters else 0.0

    def found(rx: re.Pattern) -> list[str]:
        return sorted({m.group(0).lower() for m in rx.finditer(text)})

    links, phones, money = found(LINK_RE), found(PHONE_RE), found(CURRENCY_RE)
    urgency, prize, cta, creds = found(URGENCY_RE), found(PRIZE_RE), found(CTA_RE), found(CREDENTIAL_RE)
    delivery = found(DELIVERY_RE)
    giftcard, authority = found(GIFTCARD_RE), found(AUTHORITY_RE)
    pressure, wrong_number = found(PRESSURE_RE), found(WRONG_NUMBER_RE)

    def sig(id_: str, label: str, hit: bool, detail: str, severity: str) -> Signal:
        return Signal(id_, label, hit, detail, severity, SEVERITY_WEIGHT[severity] if hit else 0.0)

    signals = [
        sig("link", "Embedded link", bool(links), ", ".join(links[:3]) or "No links found", "high"),
        sig("credentials", "Account / credential lure", bool(creds), ", ".join(creds[:4]) or "None", "high"),
        sig("delivery", "Courier impersonation", bool(delivery), ", ".join(delivery[:4]) or "None", "medium"),
        sig("prize", "Prize or reward language", bool(prize), ", ".join(prize[:4]) or "None", "medium"),
        sig("urgency", "Urgency pressure", bool(urgency), ", ".join(urgency[:4]) or "None", "medium"),
        sig("money", "Money or currency", bool(money), ", ".join(money[:3]) or "None", "medium"),
        sig("shortcode", "Premium number / short code", bool(phones), ", ".join(phones[:2]) or "None", "medium"),
        sig("giftcard", "Gift card / untraceable payment", bool(giftcard), ", ".join(giftcard[:3]) or "None", "high"),
        sig("authority", "Boss or authority impersonation", bool(authority), ", ".join(authority[:3]) or "None", "medium"),
        sig("pressure", "Secrecy or pressure to reply", bool(pressure), ", ".join(pressure[:3]) or "None", "medium"),
        sig("wrongnumber", "Wrong-number opener", bool(wrong_number), ", ".join(wrong_number[:2]) or "None", "medium"),
        sig("cta", "Call to action", bool(cta), ", ".join(cta[:4]) or "None", "low"),
        sig(
            "shouting",
            "Excessive capitals",
            upper_ratio > 0.3 and len(letters) > 10,
            f"{upper_ratio:.0%} of letters uppercase",
            "low",
        ),
    ]
    return [asdict(s) for s in signals]


def heuristic_logit(signals: list[dict]) -> float:
    return min(sum(s["weight"] for s in signals), MAX_HEURISTIC_LOGIT)
