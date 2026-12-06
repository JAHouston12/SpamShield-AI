"""Generate app/src/main/assets/demo_cache.json from the real SpamShield backend.

The Android app uses this file as a safety net: if the server can't be reached (or "Offline demo mode" is on),
the sample messages and the Spot the Scam cards still get genuine model output instead of nothing.

Usage (from the repository root, using the backend's Python environment):

    cd backend
    python ../mobile/tools/generate_demo_cache.py

The message texts are read straight from the Kotlin sources (DemoMessages.kt and GameData.kt), so those
files stay the single source of truth. Re-run this script whenever you add or edit a message or retrain the models.
"""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
KOTLIN = ROOT / "mobile" / "app" / "src" / "main" / "java" / "com" / "spamshield" / "mobile"
OUT = ROOT / "mobile" / "app" / "src" / "main" / "assets" / "demo_cache.json"

sys.path.insert(0, str(ROOT / "backend"))

from app.services.predictor import get_predictor  # noqa: E402

STRING = r'"((?:[^"\\]|\\.)*)"'


def key(text: str) -> str:
    """Must match DemoCache.key() in Kotlin: trim, collapse whitespace, lowercase."""
    return re.sub(r"\s+", " ", text.strip()).lower()


def unescape(s: str) -> str:
    return s.replace('\\"', '"').replace("\\\\", "\\")


def demo_messages() -> list[str]:
    src = (KOTLIN / "data" / "DemoMessages.kt").read_text(encoding="utf-8")
    out = []
    for m in re.finditer(r"const val \w+ = ((?:" + STRING + r"\s*\+?\s*)+)", src):
        out.append("".join(unescape(s) for s in re.findall(STRING, m.group(1))))
    return out


def game_messages() -> list[str]:
    src = (KOTLIN / "ui" / "game" / "GameData.kt").read_text(encoding="utf-8")
    return [unescape(m.group(2)) for m in re.finditer(r"GameCard\(\s*\d+,\s*" + STRING + r",\s*" + STRING, src)]


def retrain_in_memory(predictor, model_key: str) -> None:
    """Rebuild one model exactly as ml/train.py does (same split, seed and hyper-parameters).

    Needed on machines where a committed .joblib can't be read, e.g. the Linux-trained XGBoost model fails to
    unpickle with some Windows xgboost builds. The decision threshold still comes from models.json.
    Nothing is written to backend/artifacts.
    """
    from sklearn.pipeline import Pipeline

    from ml.data import load_raw, to_canonical
    from ml.preprocessing import make_feature_pipeline, split
    from ml.registry import MODEL_REGISTRY

    spec = next(s for s in MODEL_REGISTRY if s.key == model_key)
    deduped = to_canonical(load_raw()).drop_duplicates(subset=["message"]).reset_index(drop=True)
    x_train_raw, _, y_train, _ = split(deduped)
    ratio = float((y_train == 0).sum() / (y_train == 1).sum())
    feats = make_feature_pipeline()
    x_train = feats.fit_transform(x_train_raw, y_train)
    clf = spec.build(ratio)
    clf.fit(x_train, y_train.values)
    predictor._models[model_key] = Pipeline([*feats.steps, ("clf", clf)])


def main() -> None:
    texts = demo_messages() + game_messages()
    assert len(texts) >= 24, f"expected 24 messages, found {len(texts)}"
    predictor = get_predictor()

    for model_key in predictor.catalog():
        try:
            predictor._load(model_key)
        except Exception as exc:  # noqa: BLE001
            print(f"WARNING: could not load {model_key} ({exc}); retraining it in memory instead")
            retrain_in_memory(predictor, model_key)

    cache: dict[str, dict] = {}
    for text in texts:
        prediction = predictor.predict(text, None, "hybrid")
        votes = predictor.compare(text, "hybrid")
        spam_votes = sum(v["label"] == "spam" for v in votes)
        cache[key(text)] = {
            "predict": prediction,
            "compare": {
                "votes": votes,
                "spam_votes": spam_votes,
                "total": len(votes),
                "consensus": "spam" if spam_votes > len(votes) / 2 else "ham",
            },
        }

    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps(cache, indent=1, ensure_ascii=False), encoding="utf-8")
    print(f"Wrote {len(cache)} entries to {OUT}")


if __name__ == "__main__":
    main()
