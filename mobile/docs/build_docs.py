"""Builds the TECH 3620 deliverables for SpamShield Mobile from one place.

    SpamShield_Mobile_Final_Report.docx   (paste into / restyle with the Blackboard template)
    SpamShield_Mobile_Presentation.pptx   (10 minute talk + speaker notes)
    architecture.png                      (diagram used by both)

Run from anywhere with a Python that has python-docx, python-pptx and matplotlib:

    pip install python-docx python-pptx matplotlib pillow
    python mobile/docs/build_docs.py

Screenshots come from mobile/docs/screenshots (captured from the Android emulator).
Edit the text below, re-run, and the files are regenerated.
"""

from __future__ import annotations

from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt  # noqa: E402
from docx import Document  # noqa: E402
from docx.enum.table import WD_TABLE_ALIGNMENT  # noqa: E402
from docx.enum.text import WD_ALIGN_PARAGRAPH  # noqa: E402
from docx.shared import Inches, Pt, RGBColor  # noqa: E402
from matplotlib.patches import FancyArrowPatch, FancyBboxPatch  # noqa: E402
from pptx import Presentation  # noqa: E402
from pptx.dml.color import RGBColor as PRGB  # noqa: E402
from pptx.enum.text import PP_ALIGN  # noqa: E402
from pptx.util import Emu, Inches as PIn, Pt as PPt  # noqa: E402

HERE = Path(__file__).resolve().parent
SHOTS = HERE / "screenshots"
ARCH = HERE / "architecture.png"

AUTHOR = "[Your Name]"
TITLE = "SpamShield Mobile"
TAGLINE = "The spam filter that teaches you why."

# ----------------------------------------------------------------------------------------------
# Numbers quoted in the report and slides (all from this repository, nothing invented)
# ----------------------------------------------------------------------------------------------
DATASET_METRICS = [
    # model, accuracy, precision, recall, F1, false positives   (README.md, committed training run, 1,034 hold-out messages)
    ("Logistic Regression (baseline)", "98.55%", "93.23%", "95.38%", "94.30%", "9"),
    ("Random Forest (improved, app default)", "98.74%", "95.35%", "94.62%", "94.98%", "6"),
    ("XGBoost (best overall)", "98.94%", "99.17%", "92.31%", "95.62%", "1"),
]
# Informal check: the 20 hand-written messages in the Spot the Scam game, scored by the backend (hybrid mode).
# Results of mobile/tools/evaluate_cards.py (hybrid mode, Random Forest).
# FIELD_TEST_BEFORE: the 20 game cards before the four new red-flag rules were added (first pass).
# FIELD_TEST: the same cards afterwards. These cards guided the rules, so they are not a clean test.
# HOLDOUT_TEST: 20 separate messages written independently and never used to tune a rule.
FIELD_TEST_BEFORE = {"total": 20, "scams": 11, "safe": 9, "caught": 8, "missed": 3, "false_alarms": 4, "correct": 13}
FIELD_TEST = {"total": 20, "scams": 11, "safe": 9, "caught": 10, "missed": 1, "false_alarms": 4, "correct": 15}
HOLDOUT_TEST = {"total": 20, "scams": 10, "safe": 10, "caught": 9, "missed": 1, "false_alarms": 1, "correct": 18}

# ----------------------------------------------------------------------------------------------
# Architecture diagram
# ----------------------------------------------------------------------------------------------


def build_architecture() -> None:
    fig, ax = plt.subplots(figsize=(11, 5.2), dpi=200)
    ax.set_xlim(0, 11)
    ax.set_ylim(0, 5.2)
    ax.axis("off")
    bg = "#070B14"
    fig.patch.set_facecolor(bg)
    ax.set_facecolor(bg)

    cyan, surface, outline, text, muted = "#22D3EE", "#0E1627", "#263552", "#E6EDF7", "#8CA0BD"
    green, amber = "#34D399", "#F5A524"

    def box(x, y, w, h, label, sub=None, edge=outline, fc=surface):
        ax.add_patch(FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.02,rounding_size=0.12", fc=fc, ec=edge, lw=1.6))
        ax.text(x + w / 2, y + h / 2 + (0.14 if sub else 0), label, ha="center", va="center", color=text, fontsize=10.5, fontweight="bold")
        if sub:
            ax.text(x + w / 2, y + h / 2 - 0.2, sub, ha="center", va="center", color=muted, fontsize=7.8)

    def arrow(p1, p2, color=cyan, style="-|>", rad=0.0, ls="-"):
        ax.add_patch(
            FancyArrowPatch(p1, p2, arrowstyle=style, mutation_scale=14, color=color, lw=1.6, connectionstyle=f"arc3,rad={rad}", linestyle=ls)
        )

    # phone container
    ax.add_patch(FancyBboxPatch((0.2, 0.3), 6.1, 4.6, boxstyle="round,pad=0.02,rounding_size=0.2", fc="none", ec=cyan, lw=1.2, ls="--"))
    ax.text(0.4, 4.65, "Android phone  (Kotlin, Jetpack Compose)", color=cyan, fontsize=9.5, fontweight="bold", va="center")

    box(0.5, 3.1, 1.7, 0.95, "Share sheet", "any app > Share", edge=cyan)
    box(0.5, 1.85, 1.7, 0.95, "Paste text", "Scan tab")
    box(2.55, 2.45, 1.55, 1.3, "Compose UI", "Scan, Jury, Game,\nAbout")
    box(4.4, 2.45, 1.7, 1.3, "ViewModel", "StateFlow state")
    box(2.55, 0.55, 3.55, 1.1, "ScanRepository", "chooses where each answer comes from", edge=cyan)
    arrow((2.2, 3.55), (2.55, 3.2))
    arrow((2.2, 2.3), (2.55, 2.85))
    arrow((4.1, 3.1), (4.4, 3.1), style="<|-|>")
    arrow((5.25, 2.45), (4.6, 1.65), style="<|-|>")

    # three sources
    box(7.3, 3.45, 3.4, 1.2, "1. Live SpamShield server", "FastAPI + 10 scikit-learn / XGBoost models\n/predict  /predict/compare", edge=green)
    box(7.3, 1.95, 3.4, 1.1, "2. Saved real answers", "assets/demo_cache.json\n(24 messages, from the real backend)", edge=amber)
    box(7.3, 0.45, 3.4, 1.1, "3. On-device lite", "Kotlin port of the red-flag rules\n(clearly labelled as an estimate)", edge=cyan)
    arrow((6.1, 1.35), (7.3, 4.0), color=green, rad=-0.15)
    arrow((6.1, 1.1), (7.3, 2.5), color=amber, rad=-0.05)
    arrow((6.1, 0.85), (7.3, 1.0), color=cyan, rad=0.0)
    ax.text(6.75, 3.0, "try first", color=green, fontsize=8, rotation=62)
    ax.text(6.55, 1.95, "if offline", color=amber, fontsize=8)
    ax.text(6.3, 0.62, "last resort", color=cyan, fontsize=8)

    fig.savefig(ARCH, facecolor=bg, bbox_inches="tight", pad_inches=0.15)
    plt.close(fig)


# ----------------------------------------------------------------------------------------------
# Report (.docx)
# ----------------------------------------------------------------------------------------------


def set_cell(cell, text, bold=False, size=9):
    cell.text = ""
    p = cell.paragraphs[0]
    run = p.add_run(text)
    run.bold = bold
    run.font.size = Pt(size)


def add_table(doc, header, rows, widths=None, size=9):
    table = doc.add_table(rows=1, cols=len(header))
    table.style = "Light Grid Accent 1"
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    for i, h in enumerate(header):
        set_cell(table.rows[0].cells[i], h, bold=True, size=size)
    for row in rows:
        cells = table.add_row().cells
        for i, value in enumerate(row):
            set_cell(cells[i], value, size=size)
    if widths:
        for row in table.rows:
            for i, w in enumerate(widths):
                row.cells[i].width = Inches(w)
    return table


def add_shots(doc, names, captions, width=1.75):
    table = doc.add_table(rows=2, cols=len(names))
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    for i, name in enumerate(names):
        cell = table.rows[0].cells[i]
        cell.text = ""
        cell.paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.CENTER
        cell.paragraphs[0].add_run().add_picture(str(SHOTS / name), width=Inches(width))
        cap = table.rows[1].cells[i]
        cap.text = ""
        cap.paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = cap.paragraphs[0].add_run(captions[i])
        r.italic = True
        r.font.size = Pt(8.5)


def bullets(doc, items):
    for item in items:
        doc.add_paragraph(item, style="List Bullet")


def build_report() -> Path:
    doc = Document()
    base = doc.styles["Normal"]
    base.font.name = "Calibri"
    base.font.size = Pt(11)

    title = doc.add_paragraph()
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = title.add_run(f"{TITLE}: An Explainable Spam and Smishing Checker for Android")
    r.bold = True
    r.font.size = Pt(20)
    sub = doc.add_paragraph()
    sub.alignment = WD_ALIGN_PARAGRAPH.CENTER
    sub.add_run(f"TECH 3620 Final Project Report\n{AUTHOR}\n{TAGLINE}").italic = True

    # ---------------------------------------------------------------- 1. Introduction
    doc.add_heading("1. Introduction", level=1)
    doc.add_paragraph(
        "Text-message phishing, often called smishing, is now a routine part of owning a phone. The messages pretend to be a "
        "courier with an unpaid fee, a bank reporting a suspicious charge, or a manager who urgently needs gift cards. Most "
        "protection tools handle this by quietly blocking or labeling a message as spam. That helps in the moment, but the "
        "user never learns why the message was suspicious, cannot judge a wrong label, and is no better prepared for the "
        "next message the filter misses."
    )
    doc.add_paragraph(
        "This project turns my earlier web project, SpamShield AI, into a mobile app. The web project trained ten machine-learning "
        "classifiers on the SMS Spam Collection (5,572 labeled messages, Almeida et al., 2011) and compared an improved model "
        "(Random Forest) against a baseline (Logistic Regression), with explainability (SHAP) and a rule-based threat-signal "
        "layer. SpamShield Mobile reuses that backend and adds an Android front end designed around one idea: show the "
        "evidence, and use it to teach."
    )
    doc.add_heading("Objectives", level=2)
    bullets(
        doc,
        [
            "Let a user check a suspicious message in a few taps from any app, without granting access to their inbox.",
            "Explain every verdict: a risk level, the red flags found, and the specific words that moved the score.",
            "Turn the same knowledge into a short training game so users get better at spotting scams themselves.",
            "Keep working when the network or server fails, and say plainly when an answer is an estimate.",
        ],
    )
    doc.add_heading("Scope: what is built and what is not", level=2)
    doc.add_paragraph(
        "Built and tested on an Android emulator: the four screens (Scan, Jury of 10, Spot the Scam, About), the share-sheet and "
        "text-selection entry points, live calls to the backend, the offline fallback tiers, and the 20-card game. Not built: "
        "on-device model inference, screenshot OCR, automatic inbox scanning, user accounts, and a user study. These appear in "
        "Section 5 as suggested improvements."
    )

    # ---------------------------------------------------------------- 2. Related solutions
    doc.add_heading("2. Related Solutions", level=1)
    doc.add_paragraph(
        "Several widely used products address spam calls and texts. The table summarizes how each one works from the "
        "user's point of view, based on each vendor's public descriptions (features change often, so check the references "
        "for current details)."
    )
    add_table(
        doc,
        ["App", "What it does", "Explains why a message is flagged?", "Access it needs", "Teaches the user?"],
        [
            ("Truecaller", "Caller ID and spam labels built from community reports; can also filter SMS", "Mostly a spam label or report count", "Calls, contacts and (for SMS filtering) messages", "No"),
            ("Hiya", "Spam call and text protection, often bundled with carriers and phone makers", "Mostly a label or warning", "Phone and call data", "No"),
            ("Robokiller", "Blocks spam calls and texts; paid subscription", "No detail on individual messages", "Calls and texts", "No"),
            ("Google Messages", "Built-in spam warnings in the default SMS app", "A short warning, little detail", "It is the default SMS app", "No"),
            ("Norton Genie", "AI assistant: you submit a text or screenshot and ask whether it is a scam", "Yes, in plain-language advice from a cloud model", "Only what you submit", "Partly (advice, not practice)"),
            ("SpamShield Mobile (this project)", "Share-sheet scanner with an explainable verdict, a 10-model jury and a training game", "Yes: red flags, highlighted words and word-level SHAP evidence", "None beyond what you share", "Yes: Spot the Scam game"),
        ],
        widths=[1.1, 1.8, 1.6, 1.2, 0.9],
        size=8,
    )
    doc.add_paragraph()
    doc.add_paragraph(
        "The closest competitor is Norton Genie, which also analyzes text you hand it. SpamShield Mobile differs in showing "
        "model-level evidence (which words pushed the score up or down, and how ten different models voted) rather than only "
        "advice, in practicing the skill through a game, and in being fully inspectable because the models, data and code are "
        "all available in my own project. The call-focused apps (Truecaller, Hiya, Robokiller) solve a related but different "
        "problem, since they rely on crowd-sourced reputation for phone numbers while SpamShield judges the content of a message."
    )

    # ---------------------------------------------------------------- 3. Design
    doc.add_heading("3. Design", level=1)
    doc.add_heading("3.1 Users and scenarios", level=2)
    doc.add_paragraph(
        "The target user is anyone who receives a text that looks half-believable, such as a student expecting a package or a "
        "parent unsure about a bank alert. The key scenario is short: a message arrives, the user is unsure, they long-press it, "
        "tap Share, choose SpamShield, and within a few seconds see a verdict with reasons they can check for themselves."
    )
    doc.add_heading("3.2 Design principles", level=2)
    bullets(
        doc,
        [
            "Explain, don't just label. Every verdict shows a risk gauge, red-flag chips and the exact words that mattered.",
            "Respect privacy. The app never asks for SMS or contacts permission; the user chooses what to share.",
            "Be honest about uncertainty. Each result is badged LIVE, DEMO DATA or ON-DEVICE LITE, and the About tab states the limits.",
            "Fail gracefully. If the server is unreachable the app still answers, using saved real results or a small on-device check.",
            "Make learning fun. A swipe game reuses the same clues so the explanations stick.",
        ],
    )
    doc.add_heading("3.3 Screens and user flow", level=2)
    doc.add_paragraph(
        "The app has three bottom tabs (Scan, Spot the Scam, About) and one sub-screen (Jury of 10) reached from a verdict. "
        "Shared text from another app opens the Scan tab and starts a scan automatically."
    )
    add_shots(
        doc,
        ["01-scan-empty.png", "02-verdict-top.png", "03-verdict-middle.png", "07-jury-verdict.png"],
        ["Scan tab with one-tap examples", "Verdict: risk gauge and marked-up message", "Red flags and word-level evidence", "Jury of 10 reaches a verdict"],
    )
    doc.add_paragraph()
    add_shots(
        doc,
        ["08-game-card.png", "09-game-result.png", "12-game-summary.png", "15-about-connection.png"],
        ["Spot the Scam: swipe left for scam, right for safe", "Result with the tells and the lesson", "End-of-round summary", "About tab: server URL and offline mode"],
    )
    doc.add_paragraph()
    doc.add_heading("3.4 Visual language", level=2)
    doc.add_paragraph(
        "The app reuses the dark navy and cyan palette of the SpamShield web dashboard so the two feel like one product. The shield "
        "logo is drawn in code, and its color and mark change with risk (green check for safe, orange or red exclamation for "
        "suspicious). Risk colors are consistent everywhere: green for safe, amber for suspicious, orange for high and red for critical."
    )
    doc.add_heading("3.5 Architecture", level=2)
    doc.add_paragraph(
        "The phone holds the user interface and a small repository that decides where each answer comes from. The heavy "
        "machine-learning work stays on the existing FastAPI backend. If the backend is unavailable, the repository falls back "
        "to saved real answers for known messages, and finally to a lightweight on-device rule check."
    )
    doc.add_picture(str(ARCH), width=Inches(6.4))
    doc.paragraphs[-1].alignment = WD_ALIGN_PARAGRAPH.CENTER

    # ---------------------------------------------------------------- 4. Implementation
    doc.add_heading("4. Implementation", level=1)
    doc.add_heading("4.1 Technology", level=2)
    add_table(
        doc,
        ["Layer", "Choice", "Notes"],
        [
            ("Language and UI", "Kotlin 1.6, Jetpack Compose 1.1, Material (Material 2)", "Single activity, all screens in Compose"),
            ("Navigation and state", "Navigation Compose, ViewModel, StateFlow", "Scan and game state are held in ViewModels"),
            ("Networking", "Retrofit, OkHttp, Gson", "25 s read timeout to tolerate serverless cold starts"),
            ("Backend (reused)", "FastAPI, scikit-learn, XGBoost, SHAP-style explainer", "/predict and /predict/compare"),
            ("Tooling", "Android Studio Bumblebee, Gradle 7.4, Android Gradle Plugin 7.1, JDK 11", "minSdk 23, targetSdk 32"),
            ("Testing", "Android emulator (Android 6.0, x86), manual test of every flow", "No automated UI tests yet"),
        ],
        widths=[1.4, 2.6, 2.6],
        size=9,
    )
    doc.add_paragraph()
    doc.add_heading("4.2 How the main features work", level=2)
    bullets(
        doc,
        [
            "Share-sheet and text-selection entry points. AndroidManifest.xml declares intent filters for ACTION_SEND and ACTION_PROCESS_TEXT "
            "(text/plain). MainActivity.handleIncoming() reads the text and hands it to the ViewModel, which scans it and moves the "
            "UI to the Scan tab. launchMode=singleTop makes a second share reuse the open app. No dangerous permission is requested; "
            "only INTERNET.",
            "Verdict card. The backend response (risk_level, spam_probability, signals, contributions, explanation) is rendered as an animated "
            "half-circle gauge drawn on a Compose Canvas, red-flag chips, and a horizontal bar chart of the strongest contributions. "
            "Feature names such as \"[has URL]\" are translated into plain English (\"contains a link\").",
            "Marked-up message. A function builds an AnnotatedString: words and phrases that the explainer says push toward spam get a red "
            "background, words pushing toward safe get green, and the terms behind each detected red flag (links, \"verify\", \"parcel\") "
            "are underlined in the flag's color. Matching is whole-word and case-insensitive.",
            "Jury of 10. A second request to /predict/compare returns one vote per model. Jurors are revealed one at a time with a spring "
            "animation, then a consensus banner shows how many agreed.",
            "Spot the Scam. Twenty hand-written messages (11 scams, 9 safe) are shuffled and ten are dealt per round. The card follows the "
            "finger using a drag gesture and an Animatable offset; a flick past a threshold decides the answer, and Scam/Safe buttons "
            "provide an accessible alternative. Scoring gives 10 points per correct answer plus a streak bonus of 2 points for each "
            "consecutive correct answer after the first (capped at +10). After answering, the player sees the tells and can ask the live model "
            "what it thinks of the same message.",
            "Report to 7726. For messages judged spam, a button opens the SMS app pre-addressed to 7726, the carrier short code for "
            "reporting spam texts in the United States. The user must press send, so nothing is sent silently.",
            "Three-tier fallback. ScanRepository tries the live server first. On failure, or in Offline demo mode, it looks up a saved "
            "answer in assets/demo_cache.json (24 messages whose answers were generated by running the real backend with "
            "tools/generate_demo_cache.py). For anything else it runs OnDeviceLite, a Kotlin port of the backend's red-flag rules. "
            "The result badge and a note under the gauge always state which tier produced the answer.",
        ],
    )
    doc.add_heading("4.3 Results", level=2)
    doc.add_paragraph(
        "Model quality on the SMS Spam Collection hold-out set (1,034 messages), from the training run committed to the repository:"
    )
    add_table(
        doc,
        ["Model", "Accuracy", "Precision", "Recall", "F1", "False positives"],
        DATASET_METRICS,
        widths=[2.6, 0.8, 0.8, 0.8, 0.8, 0.9],
        size=9,
    )
    doc.add_paragraph()
    doc.add_paragraph(
        "The Random Forest beats the Logistic Regression baseline on accuracy, precision and F1 and cuts false positives from 9 to 6, "
        "while the baseline keeps a slight edge on recall; the differences amount to a handful of messages out of 1,034, so they should not be over-interpreted. "
        "The mobile app uses the Random Forest plus the red-flag layer (hybrid mode) for its headline verdict."
    )
    doc.add_heading("An informal check on modern messages", level=3)
    b, f, h = FIELD_TEST_BEFORE, FIELD_TEST, HOLDOUT_TEST
    doc.add_paragraph(
        f"The dataset dates from 2011, so I also scored the {b['total']} hand-written game messages ({b['scams']} scams, {b['safe']} safe) "
        f"with the same backend. These are small, informal samples, not benchmarks. On the first pass the headline verdict was correct for "
        f"{b['correct']} of {b['total']} ({b['correct'] * 100 // b['total']}%): it caught {b['caught']} of {b['scams']} scams and missed {b['missed']} "
        f"(a \"your manager needs gift cards\" message, a \"wrong number\" opener and an Amazon sign-in alert), and it raised "
        f"{b['false_alarms']} false alarms on legitimate texts. The drop from about 99% on the original data is a clear example of "
        "dataset shift: the training data is dominated by premium-rate SMS spam, while modern smishing relies on brand "
        "impersonation, links and social engineering."
    )
    doc.add_paragraph(
        "The gift-card message is a textbook scam, so I treated the miss as a bug and added four explainable rules to the red-flag "
        "layer: gift-card or untraceable-payment requests, boss or authority impersonation, secrecy or \"text me back\" pressure, and "
        "the wrong-number opener. The same rules are ported to the on-device check. Because those 20 cards guided the fix, their new "
        f"score ({f['correct']} of {f['total']}, {f['correct'] * 100 // f['total']}%; {f['caught']} of {f['scams']} scams caught) is not a clean test. "
        f"For a fair check I wrote {h['total']} further messages ({h['scams']} scams, {h['safe']} safe) separately and never tuned a rule on them. "
        f"The backend scored {h['correct']} of {h['total']} ({h['correct'] * 100 // h['total']}%) on that hold-out set: {h['caught']} of {h['scams']} scams caught and "
        f"{h['false_alarms']} false alarm. The new rules did not change any hold-out result, and a friend's \"I got you a gift card\" "
        "birthday text is not flagged. Remaining misses include the Amazon sign-in alert, which the model rates as almost certainly "
        "safe; the red-flag layer is deliberately capped so rules alone cannot override a very confident model, and a \"Hi Mum, this "
        "is my new number\" message, which no rule covers yet. The app therefore presents evidence and uncertainty rather than a "
        "bare verdict, and retraining on modern data (Section 5) is the proper long-term fix."
    )
    doc.add_heading("4.4 Challenges", level=2)
    bullets(
        doc,
        [
            "Matching library versions to the Android Studio version I have installed (Bumblebee, 2021.1.1). Newer Compose and Gradle versions would not "
            "open in it, so the project uses Android Gradle Plugin 7.1, Kotlin 1.6 and Compose 1.1 with Material 2. Compose 1.1 has no built-in "
            "wrapping row, so the project includes a small custom FlowRow layout for the chips.",
            "OneDrive locking build folders, which breaks Gradle (\"unable to delete directory\"). The build supports a "
            "spamshield.buildRoot property that moves build output outside the synced folder.",
            "A committed XGBoost model file that would not load on Windows (\"input stream corrupted\"). For local testing and for generating "
            "the demo cache, the helper scripts retrain only that one model in memory using the project's own training code. Nothing in "
            "backend/artifacts was changed.",
            "On older Android versions, clearing focus handed focus straight back to the text field and re-opened the keyboard. The Scan screen moves focus to the "
            "header instead.",
        ],
    )
    doc.add_heading("4.5 Use of AI assistance", level=2)
    doc.add_paragraph(
        "The Android front end was developed with substantial help from an AI coding assistant, because I am still learning Android "
        "development and was not sure how to connect my existing machine-learning models to an XML-based layout. Most of the Kotlin and "
        "Jetpack Compose code was generated by the assistant. The assistant also wrote the four extra red-flag rules, the helper scripts and "
        "the first draft of this report and the slides. My own contributions were the project idea and design (explain, teach and respect "
        "privacy), the backend, the ten trained models, the dataset analysis and the explainability work from my earlier SpamShield AI web "
        "project, setting the requirements, running and testing the app, deciding what to fix (for example the missed gift-card scam), "
        "choosing library versions that work with my installed Android Studio, and reviewing and editing the final text. "
        "Because Compose describes screens in Kotlin rather than in XML layout files, the app contains no layout XML; it does use "
        "XML for the manifest, theme, colors, strings and icon. Converting the screens to XML layouts is listed as a possible next step."
    )

    # ---------------------------------------------------------------- 5. Suggested improvements
    doc.add_heading("5. Suggested Improvements", level=1)
    bullets(
        doc,
        [
            "Retrain on modern data. Add a smishing corpus (courier, bank and payment-app lures) and re-evaluate. This directly targets the "
            "dataset-shift problem in Section 4.3 and the false alarm on legitimate verification codes.",
            "On-device inference. Export the TF-IDF vocabulary and the Logistic Regression weights (a small model) and score messages in "
            "Kotlin or TensorFlow Lite. This removes the server dependency and keeps message text on the phone.",
            "Screenshot and photo scanning with ML Kit text recognition, for scams that arrive as images or on paper.",
            "Automatic scanning with a notification listener, with the user's explicit consent, showing a heads-up banner for high-risk texts.",
            "Family Guardian mode. A high-risk message on a relative's phone sends a short alert to a trusted family member.",
            "Feedback loop. \"Not spam\" and \"Report\" buttons feed a labeled queue for periodic retraining; federated learning could keep text on devices.",
            "Safe link unwrapping that expands shortened URLs in a sandbox before the user taps them.",
            "Accessibility and reach: TalkBack testing, larger text support, and translations for Spanish and other common languages.",
            "A small user study to measure whether playing Spot the Scam improves people's accuracy at spotting real scams.",
        ],
    )

    # ---------------------------------------------------------------- 6. References
    doc.add_heading("6. References", level=1)
    refs = [
        "Almeida, T. A., Gomez Hidalgo, J. M., & Yamakami, A. (2011). Contributions to the study of SMS spam filtering: New collection and results. Proceedings of the 11th ACM Symposium on Document Engineering (DocEng '11).",
        "UCI Machine Learning Repository / Kaggle. SMS Spam Collection Dataset. https://www.kaggle.com/datasets/uciml/sms-spam-collection-dataset",
        "Pedregosa, F., et al. (2011). Scikit-learn: Machine learning in Python. Journal of Machine Learning Research, 12, 2825-2830.",
        "Chen, T., & Guestrin, C. (2016). XGBoost: A scalable tree boosting system. Proceedings of the 22nd ACM SIGKDD International Conference on Knowledge Discovery and Data Mining.",
        "Lundberg, S. M., & Lee, S.-I. (2017). A unified approach to interpreting model predictions. Advances in Neural Information Processing Systems 30.",
        "Truecaller. https://www.truecaller.com",
        "Hiya. https://www.hiya.com",
        "Robokiller. https://www.robokiller.com",
        "Google Messages help: spam protection. https://support.google.com/messages",
        "Norton Genie. https://www.norton.com/genie",
        "Federal Trade Commission. Report fraud / how to report spam texts (forward to 7726). https://reportfraud.ftc.gov",
        "Android Developers. Jetpack Compose; Sharing simple data; Process text intents. https://developer.android.com",
        "Square. Retrofit and OkHttp. https://square.github.io/retrofit",
    ]
    for ref in refs:
        doc.add_paragraph(ref, style="List Number")

    # ---------------------------------------------------------------- Appendix
    doc.add_heading("Appendix: running the project", level=1)
    doc.add_paragraph(
        "Source code is in the mobile/ folder of the SpamShield AI repository (see mobile/README.md). Open it in Android Studio Bumblebee or newer, "
        "set the server URL on the About tab (the emulator reaches a local backend at http://10.0.2.2:8417), and run. "
        "mobile/docs/screenshots holds the emulator screenshots used in this report."
    )

    out = HERE / "SpamShield_Mobile_Final_Report.docx"
    doc.save(out)
    return out


# ----------------------------------------------------------------------------------------------
# Presentation (.pptx)
# ----------------------------------------------------------------------------------------------

BG = PRGB(0x07, 0x0B, 0x14)
SURFACE = PRGB(0x0E, 0x16, 0x27)
CYAN = PRGB(0x22, 0xD3, 0xEE)
WHITE = PRGB(0xE6, 0xED, 0xF7)
MUTED = PRGB(0x8C, 0xA0, 0xBD)
RED = PRGB(0xF0, 0x52, 0x52)
GREEN = PRGB(0x34, 0xD3, 0x99)
AMBER = PRGB(0xF5, 0xA5, 0x24)


def new_slide(prs, title=None, notes=""):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    slide.background.fill.solid()
    slide.background.fill.fore_color.rgb = BG
    if title:
        text(slide, title, 0.6, 0.35, 12.1, 0.9, size=32, bold=True, color=WHITE)
        bar = slide.shapes.add_shape(1, PIn(0.6), PIn(1.15), PIn(1.2), PIn(0.06))
        bar.fill.solid()
        bar.fill.fore_color.rgb = CYAN
        bar.line.fill.background()
    slide.notes_slide.notes_text_frame.text = notes
    return slide


def text(slide, content, x, y, w, h, size=18, bold=False, color=WHITE, align=PP_ALIGN.LEFT):
    box = slide.shapes.add_textbox(PIn(x), PIn(y), PIn(w), PIn(h))
    tf = box.text_frame
    tf.word_wrap = True
    lines = content if isinstance(content, list) else [content]
    for i, line in enumerate(lines):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.alignment = align
        run = p.add_run()
        run.text = line
        run.font.size = PPt(size)
        run.font.bold = bold
        run.font.color.rgb = color
        run.font.name = "Calibri"
        p.space_after = PPt(8)
    return box


def bullet_list(slide, items, x, y, w, h, size=20):
    box = slide.shapes.add_textbox(PIn(x), PIn(y), PIn(w), PIn(h))
    tf = box.text_frame
    tf.word_wrap = True
    for i, item in enumerate(items):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        r = p.add_run()
        r.text = "\u2022  " + item
        r.font.size = PPt(size)
        r.font.color.rgb = WHITE
        r.font.name = "Calibri"
        p.space_after = PPt(12)
    return box


def picture(slide, name, x, y, h):
    return slide.shapes.add_picture(str(SHOTS / name), PIn(x), PIn(y), height=PIn(h))


def build_deck() -> Path:
    prs = Presentation()
    prs.slide_width = PIn(13.333)
    prs.slide_height = PIn(7.5)
    f, h = FIELD_TEST, HOLDOUT_TEST

    # 1 Title
    s = new_slide(
        prs,
        notes="(0:20) Introduce yourself and the project in one sentence: 'SpamShield Mobile is an Android app that tells you whether a text is a scam, and shows you why.' Add one honest line: 'The models and backend are mine from an earlier project; I built the Android front end with a lot of help from an AI coding assistant.' Then go straight to the next slide.",
    )
    text(s, "SpamShield Mobile", 0.8, 2.2, 8.5, 1.2, size=54, bold=True, color=CYAN)
    text(s, TAGLINE, 0.8, 3.5, 8.5, 0.8, size=26, color=WHITE)
    text(s, ["TECH 3620 Final Project", AUTHOR], 0.8, 5.2, 8, 1.2, size=18, color=MUTED)
    picture(s, "02-verdict-top.png", 9.6, 0.7, 6.1)

    # 2 Hook
    s = new_slide(
        prs,
        notes="(0:45) Show the message and ask for a show of hands: scam or safe? Take a few votes. Do NOT reveal yet; say 'we'll come back to this'. This is the audience-participation hook.",
    )
    text(s, "A text just arrived.", 0.8, 0.8, 11.5, 0.9, size=36, bold=True)
    text(
        s,
        '"USPS: Your package could not be delivered due to an incorrect address. Reschedule within 24 hours to avoid a returns fee: http://usps-redeliver.top/track"',
        1.2, 2.3, 10.9, 2.2, size=28, color=WHITE,
    )
    text(s, "Scam or safe?  Raise your hand.", 1.2, 5.3, 10.9, 0.9, size=30, bold=True, color=CYAN)

    # 3 Problem
    s = new_slide(
        prs, "The problem",
        notes="(0:45) Smishing = SMS phishing. Key point: today's filters give a verdict but no reasons. So users cannot check a wrong label and do not learn.",
    )
    bullet_list(
        s,
        [
            "Smishing: scam texts pretending to be couriers, banks, bosses and payment apps.",
            "Most tools quietly block or label a message as 'spam'.",
            "The user never learns why, so they cannot judge a wrong label and are not ready for the next scam.",
            "Granting an app access to your whole inbox is a privacy trade-off too.",
        ],
        0.8, 1.8, 11.7, 4.8, size=26,
    )

    # 4 Related solutions
    s = new_slide(
        prs, "Related solutions",
        notes="(1:15) Required by the rubric: related apps and how mine is distinguished. Truecaller, Hiya, Robokiller are mostly about calls and reputation; Google Messages gives a short warning; Norton Genie is the closest because you submit text and get advice. Mine shows model-level evidence, teaches through a game, and needs no inbox access. Say that descriptions come from vendor documentation. Be ready to say 'I have not tested every competitor in depth'.",
    )
    rows = [
        ("App", "Explains why?", "Needs inbox/call access", "Teaches you?"),
        ("Truecaller / Hiya", "Label or report count", "Calls, contacts", "No"),
        ("Robokiller", "No per-message detail", "Calls and texts", "No"),
        ("Google Messages", "Short warning", "Is the SMS app", "No"),
        ("Norton Genie", "Yes (advice)", "Only what you submit", "Partly"),
        ("SpamShield Mobile", "Yes: words, flags, 10-model vote", "None", "Yes: game"),
    ]
    tbl = s.shapes.add_table(len(rows), 4, PIn(0.8), PIn(1.8), PIn(11.7), PIn(4.6)).table
    widths = [3.0, 3.6, 2.9, 2.2]
    for c, w in enumerate(widths):
        tbl.columns[c].width = PIn(w)
    for r, row in enumerate(rows):
        for c, value in enumerate(row):
            cell = tbl.cell(r, c)
            cell.text = value
            para = cell.text_frame.paragraphs[0]
            para.runs[0].font.size = PPt(18 if r else 17)
            para.runs[0].font.bold = r == 0 or r == len(rows) - 1
            para.runs[0].font.color.rgb = CYAN if r == len(rows) - 1 else WHITE
            cell.fill.solid()
            cell.fill.fore_color.rgb = SURFACE if r else PRGB(0x16, 0x21, 0x3A)

    # 5 Idea
    s = new_slide(
        prs, "The idea: teach, don't just block",
        notes="(0:45) Three pillars. Explain: every verdict has evidence. Teach: the game turns the same clues into practice. Respect privacy: share-sheet means no SMS permission.",
    )
    pillars = [
        ("Explain", "Risk gauge, red flags and the exact words that moved the score.", CYAN),
        ("Teach", "Spot the Scam: swipe through real-looking texts and learn the tells.", AMBER),
        ("Respect privacy", "Share a message to scan it. No SMS or contacts permission.", GREEN),
    ]
    for i, (head, body, color) in enumerate(pillars):
        x = 0.8 + i * 4.1
        box = s.shapes.add_shape(5, PIn(x), PIn(2.0), PIn(3.8), PIn(3.8))
        box.fill.solid()
        box.fill.fore_color.rgb = SURFACE
        box.line.color.rgb = color
        box.line.width = PPt(2)
        text(s, head, x + 0.25, 2.3, 3.3, 0.8, size=28, bold=True, color=color)
        text(s, body, x + 0.25, 3.3, 3.3, 2.4, size=20)

    # 6 Architecture
    s = new_slide(
        prs, "How it works",
        notes="(1:00) Walk left to right. Share sheet or paste goes to a Compose UI and ViewModel, then a repository. The repository asks the live FastAPI backend (the ten models from my web project). If that fails, it uses saved real answers, and last a small on-device rule check, always labelled. Mention Kotlin, Jetpack Compose, Retrofit.",
    )
    s.shapes.add_picture(str(ARCH), PIn(0.7), PIn(1.5), width=PIn(11.9))

    # 7 Live demo
    s = new_slide(
        prs, "Live demo",
        notes="(2:00) DEMO. 1) In the Messages app (or the notes app) long-press the USPS text, Share, SpamShield. 2) Point out: gauge, marked-up message, red flags, evidence bars. Tap a red-flag chip. 3) Reveal the answer to the hook: it was a scam. 4) Tap 'Convene the jury' and let the ten models appear. Backup: if Wi-Fi fails, turn on Offline demo mode (About tab) and tap the 'Package scam' example; it is badged DEMO DATA. Volunteer option: ask a classmate to dictate a message and paste it.",
    )
    bullet_list(
        s,
        [
            "Share a text from any app",
            "Verdict with reasons",
            "Tap a red flag",
            "Convene the jury",
        ],
        0.8, 1.8, 5.2, 4.5, size=26,
    )
    picture(s, "02-verdict-top.png", 6.5, 1.5, 5.8)
    picture(s, "03-verdict-middle.png", 10.0, 1.5, 5.8)

    # 8 Jury
    s = new_slide(
        prs, "Jury of 10",
        notes="(0:45) Ten different models (Logistic Regression baseline, Naive Bayes, trees, Random Forest, KNN, SVM, AdaBoost, Gradient Boosting, XGBoost, neural network) each vote. Consensus shows how much agreement there is. Say that models can disagree, which is useful information.",
    )
    bullet_list(
        s,
        [
            "Each of the 10 models votes on its own",
            "Consensus shows how sure we should be",
            "Disagreement is a signal, not a bug",
        ],
        0.8, 1.8, 6.2, 4.5, size=26,
    )
    picture(s, "07-jury-verdict.png", 8.3, 1.4, 5.8)

    # 9 Game
    s = new_slide(
        prs, "Spot the Scam",
        notes="(1:00) Switch to the Spot the Scam tab. Hand the audience the decision: read a card aloud, take a vote, then swipe. Show the tells screen. Tap 'What does SpamShield AI say?' to compare the audience with the model. Mention 20 hand-written messages and streak scoring.",
    )
    picture(s, "08-game-card.png", 0.8, 1.5, 5.6)
    picture(s, "09-game-result.png", 4.4, 1.5, 5.6)
    bullet_list(
        s,
        ["Swipe left = scam, right = safe", "Learn the tells after every card", "Compare your gut with the AI", "Streaks and a ranked score"],
        8.4, 1.9, 4.6, 4.5, size=22,
    )

    # 10 Results and limits
    s = new_slide(
        prs, "How well does it work, honestly?",
        notes=f"(1:15) Be upfront. On the original 2011 dataset the Random Forest gets 98.7% accuracy (XGBoost 98.9%). But my first test on {FIELD_TEST_BEFORE['total']} modern game messages scored only {FIELD_TEST_BEFORE['correct']} correct, and it missed an obvious boss gift-card scam. Explain dataset shift: training data is mostly premium-rate spam; modern scams use brand impersonation and social engineering. I added four explainable rules (gift card, boss impersonation, pressure, wrong-number opener). Those cards guided the fix, so the honest number is the separate hold-out of {h['total']} fresh messages I never tuned on: {h['correct']} of {h['total']} correct, {h['caught']} of {h['scams']} scams caught, {h['false_alarms']} false alarm. Still missed: the Amazon sign-in alert (the model is very sure it is safe and the rules are capped) and a 'Hi Mum new number' text. Small informal samples, not benchmarks. That is why the app shows evidence and uncertainty, and why retraining on modern data is my first improvement.",
    )
    text(s, "98.7%", 0.9, 1.7, 5.5, 1.5, size=72, bold=True, color=GREEN)
    text(s, ["Random Forest accuracy on the", "2011 SMS Spam Collection hold-out set"], 0.9, 3.2, 5.8, 1.2, size=20, color=MUTED)
    text(s, f"{h['correct'] * 100 // h['total']}%", 7.2, 1.7, 5.5, 1.5, size=72, bold=True, color=AMBER)
    text(s, [f"On {h['total']} fresh, hand-written messages", f"(caught {h['caught']}/{h['scams']} scams, {h['false_alarms']} false alarm)"], 7.2, 3.2, 5.8, 1.2, size=20, color=MUTED)
    text(
        s,
        "First pass on my 20 game cards: 65%. I then added gift-card, boss-impersonation, pressure and wrong-number rules (75% on those cards, which guided the fix). The honest test is the separate hold-out above. Small samples, not benchmarks. Retraining on modern data is the real fix.",
        0.9, 5.0, 11.6, 1.6, size=20,
    )

    # 11 Fallback
    s = new_slide(
        prs, "Built to survive a bad demo",
        notes="(0:45) Three tiers: live server, saved real answers (generated from the actual backend), and a small on-device rule check. Every result carries a badge so the app is honest about its source. Offline demo mode forces tiers 2 and 3.",
    )
    picture(s, "16-offline-demo-data.png", 0.8, 1.5, 5.6)
    picture(s, "17-offline-on-device.png", 4.5, 1.5, 5.6)
    bullet_list(
        s,
        ["1. Live server (10 models)", "2. Saved real answers (DEMO DATA)", "3. On-device lite (clearly an estimate)"],
        8.4, 2.2, 4.7, 3.5, size=22,
    )

    # 12 Roadmap
    s = new_slide(
        prs, "Suggested improvements",
        notes="(0:45) Highlight the first two: modern training data and an on-device model. Mention OCR for screenshots, auto-scan with consent, Family Guardian, and a feedback loop. Say a user study on whether the game improves accuracy would be the real evaluation.",
    )
    bullet_list(
        s,
        [
            "Retrain on modern smishing data (fixes the shift problem)",
            "On-device model for offline, private scoring",
            "Screenshot scanning with ML Kit OCR",
            "Auto-scan with consent, Family Guardian alerts",
            "Feedback loop and user study on the game",
        ],
        0.8, 1.8, 11.7, 4.8, size=26,
    )

    # 13 Questions
    s = new_slide(
        prs,
        notes=(
            "(5:00 Q&A) Likely questions and short answers:\n"
            "- Why did it miss modern scams at first (65%)? Dataset shift; training data is 2011 premium-rate spam. I added explainable rules for gift cards, boss impersonation, pressure and wrong-number openers; the real fix is retraining on modern data.\n"
            "- Privacy? Share-sheet means no SMS permission; text goes to my server only when you scan; on-device model is the roadmap.\n"
            "- False positives? Legit verification codes get flagged; that is why the app shows evidence and a jury instead of a bare verdict.\n"
            "- How is this different from Google Messages or Truecaller? They label; mine explains and teaches.\n"
            "- What did you build vs reuse? Backend and ML models are from my earlier web project; the Android app, share-sheet flow, jury, game and fallback tiers are new.\n"
            "- Did you use AI? Yes, openly: an AI coding assistant wrote most of the Android Kotlin/Compose code because I am still learning Android and was not sure how to connect my models to an XML layout. The idea, the models and backend, the testing and the decisions about what to fix are mine. Models run on the server, so they never live in the layout files.\n"
            "- Why no XML layouts? The screens use Jetpack Compose, which describes the UI in Kotlin; XML is still used for the manifest, theme and resources. Converting to XML layouts is a possible next step.\n"
            "- Why Android? Share-sheet and text-selection intents make a no-permission design possible."
        ),
    )
    text(s, "Thank you", 0.8, 2.3, 11.7, 1.4, size=60, bold=True, color=CYAN, align=PP_ALIGN.CENTER)
    text(s, "Questions?", 0.8, 3.9, 11.7, 1.0, size=34, color=WHITE, align=PP_ALIGN.CENTER)
    text(s, f"{TITLE}  |  {TAGLINE}", 0.8, 6.2, 11.7, 0.6, size=16, color=MUTED, align=PP_ALIGN.CENTER)

    out = HERE / "SpamShield_Mobile_Presentation.pptx"
    try:
        prs.save(out)
    except PermissionError:
        # The deck is open in PowerPoint (file locked): save beside it instead of overwriting.
        out = HERE / "SpamShield_Mobile_Presentation_updated.pptx"
        prs.save(out)
        print("NOTE: close PowerPoint to overwrite the original; saved a copy as", out.name)
    return out


if __name__ == "__main__":
    build_architecture()
    print("Wrote", ARCH)
    print("Wrote", build_report())
    print("Wrote", build_deck())
