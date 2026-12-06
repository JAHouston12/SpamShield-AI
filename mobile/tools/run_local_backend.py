"""Run the SpamShield API on port 8417 for the Android emulator (it reaches your PC at http://10.0.2.2:8417).

Usage (from the repository root, using the backend's Python environment):

    cd backend
    python ../mobile/tools/run_local_backend.py

This is the same FastAPI app as `make api`. The only addition: if a committed model can't be loaded on this
machine (the Linux-trained XGBoost file fails on some Windows builds), that one model is retrained in memory
so /predict/compare still returns all ten votes. Nothing is written to backend/artifacts.
"""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "backend"))
sys.path.insert(0, str(Path(__file__).resolve().parent))

import uvicorn  # noqa: E402
from generate_demo_cache import retrain_in_memory  # noqa: E402

from app.services.predictor import get_predictor  # noqa: E402


def warm_models() -> None:
    predictor = get_predictor()
    for key in predictor.catalog():
        try:
            predictor._load(key)
        except Exception as exc:  # noqa: BLE001
            print(f"WARNING: could not load {key} ({exc}); retraining it in memory instead", flush=True)
            retrain_in_memory(predictor, key)
    print("All models ready.", flush=True)


if __name__ == "__main__":
    warm_models()
    uvicorn.run("app.main:app", host="0.0.0.0", port=8417)
