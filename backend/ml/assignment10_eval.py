"""Compute Assignment 10 visualization artifacts from the trained SpamShield models.

Writes backend/artifacts/assignment10.json with:
  - per-model train vs test metrics
  - precision-recall curves (test set)
  - learning curves for baseline, proposed, and best models
  - best-model confusion matrix highlight

Usage (from backend/):  python -m ml.assignment10_eval
"""

from __future__ import annotations

import json
import time
from pathlib import Path

import numpy as np
from sklearn.metrics import (
    accuracy_score,
    average_precision_score,
    confusion_matrix,
    f1_score,
    precision_recall_curve,
    precision_score,
    recall_score,
    roc_auc_score,
)
from sklearn.model_selection import StratifiedKFold, cross_val_predict, learning_curve
from sklearn.pipeline import Pipeline

from app.core.config import get_settings
from ml.data import load_raw, to_canonical
from ml.evaluate import tune_threshold
from ml.preprocessing import RANDOM_STATE, make_feature_pipeline, split
from ml.registry import MODEL_REGISTRY

FOCUS = ("logistic_regression", "random_forest", "xgboost")
LEARNING_KEYS = FOCUS
CURVE_POINTS = 40


def log(msg: str) -> None:
    print(f"[a10] {msg}", flush=True)


def downsample_curve(xs: np.ndarray, ys: np.ndarray, points: int = CURVE_POINTS) -> list[dict[str, float]]:
    if len(xs) == 0:
        return []
    order = np.argsort(xs)
    xs, ys = xs[order], ys[order]
    grid = np.linspace(float(xs.min()), float(xs.max()), points)
    # step-like PR: take max y for x <= grid (interpolation is fine for display)
    yi = np.interp(grid, xs, ys)
    return [{"x": round(float(a), 4), "y": round(float(b), 4)} for a, b in zip(grid, yi, strict=True)]


def metrics_at(y_true: np.ndarray, y_score: np.ndarray, threshold: float) -> dict:
    pred = (y_score >= threshold).astype(int)
    tn, fp, fn, tp = confusion_matrix(y_true, pred, labels=[0, 1]).ravel()
    return {
        "accuracy": float(accuracy_score(y_true, pred)),
        "precision": float(precision_score(y_true, pred, zero_division=0)),
        "recall": float(recall_score(y_true, pred, zero_division=0)),
        "f1": float(f1_score(y_true, pred, zero_division=0)),
        "roc_auc": float(roc_auc_score(y_true, y_score)),
        "average_precision": float(average_precision_score(y_true, y_score)),
        "confusion_matrix": {"tn": int(tn), "fp": int(fp), "fn": int(fn), "tp": int(tp)},
    }


def main() -> None:
    t0 = time.perf_counter()
    settings = get_settings()
    out = settings.artifacts_dir / "assignment10.json"

    ev = json.loads((settings.artifacts_dir / "evaluation.json").read_text(encoding="utf-8"))
    thresholds = {r["key"]: float(r["threshold"]) for r in ev["results"]}
    names = {r["key"]: r["name"] for r in ev["results"]}

    raw = load_raw()
    deduped = to_canonical(raw).drop_duplicates(subset=["message"]).reset_index(drop=True)
    x_train_raw, x_test_raw, y_train, y_test = split(deduped)
    y_tr = y_train.values
    y_te = y_test.values
    ratio = float((y_tr == 0).sum() / max((y_tr == 1).sum(), 1))
    log(f"split train={len(y_tr)} test={len(y_te)} ham:spam={ratio:.2f}")

    # Refit on the same split (avoids joblib/xgboost version skew on saved models).
    feats = make_feature_pipeline()
    x_tr = feats.fit_transform(x_train_raw, y_tr)
    x_te = feats.transform(x_test_raw)
    skf = StratifiedKFold(n_splits=5, shuffle=True, random_state=RANDOM_STATE)

    train_test_rows = []
    pr_curves = []

    for spec in MODEL_REGISTRY:
        # Prefer thresholds from the committed evaluation when present; else retune.
        if spec.key in thresholds:
            thr = thresholds[spec.key]
        else:
            oof = cross_val_predict(spec.build(ratio), x_tr, y_tr, cv=skf, method="predict_proba")[:, 1]
            thr = tune_threshold(y_tr, oof)

        clf = spec.build(ratio)
        clf.fit(x_tr, y_tr)
        s_tr = clf.predict_proba(x_tr)[:, 1]
        s_te = clf.predict_proba(x_te)[:, 1]
        tr = metrics_at(y_tr, s_tr, thr)
        te = metrics_at(y_te, s_te, thr)

        prec, rec, _ = precision_recall_curve(y_te, s_te)
        pr_pts = downsample_curve(rec, prec)
        ap = float(average_precision_score(y_te, s_te))

        train_test_rows.append(
            {
                "key": spec.key,
                "name": names.get(spec.key, spec.name),
                "role": spec.role,
                "threshold": thr,
                "train": tr,
                "test": te,
                "gap": {
                    "accuracy": tr["accuracy"] - te["accuracy"],
                    "precision": tr["precision"] - te["precision"],
                    "recall": tr["recall"] - te["recall"],
                    "f1": tr["f1"] - te["f1"],
                    "roc_auc": tr["roc_auc"] - te["roc_auc"],
                },
            }
        )
        pr_curves.append(
            {
                "key": spec.key,
                "name": names.get(spec.key, spec.name),
                "average_precision": ap,
                "points": pr_pts,
            }
        )
        log(f"{spec.key}: test F1={te['f1']:.4f} AP={ap:.4f} train-test F1 gap={tr['f1']-te['f1']:+.4f}")

    # Learning curves on raw text with fresh pipelines (same preprocessing + classifier).
    learning = []
    sizes = np.linspace(0.2, 1.0, 5)
    for key in LEARNING_KEYS:
        spec = next(s for s in MODEL_REGISTRY if s.key == key)
        pipe = Pipeline([*make_feature_pipeline().steps, ("clf", spec.build(ratio))])
        train_sizes_abs, train_scores, test_scores = learning_curve(
            pipe,
            x_train_raw,
            y_tr,
            train_sizes=sizes,
            cv=StratifiedKFold(n_splits=3, shuffle=True, random_state=RANDOM_STATE),
            scoring="f1",
            n_jobs=-1,
            shuffle=True,
            random_state=RANDOM_STATE,
        )
        learning.append(
            {
                "key": key,
                "name": names[key],
                "metric": "f1",
                "train_sizes": [int(x) for x in train_sizes_abs],
                "train_mean": [round(float(x), 4) for x in train_scores.mean(axis=1)],
                "train_std": [round(float(x), 4) for x in train_scores.std(axis=1)],
                "cv_mean": [round(float(x), 4) for x in test_scores.mean(axis=1)],
                "cv_std": [round(float(x), 4) for x in test_scores.std(axis=1)],
            }
        )
        log(f"learning curve {key}: sizes={list(map(int, train_sizes_abs))}")

    best_key = ev["best_model"]
    best_row = next(r for r in train_test_rows if r["key"] == best_key)
    proposed = next(r for r in train_test_rows if r["key"] == "random_forest")
    baseline = next(r for r in train_test_rows if r["key"] == "logistic_regression")

    # Compact metric matrix for bar charts (test set, tuned threshold)
    metric_bars = [
        {
            "key": r["key"],
            "name": r["name"],
            "accuracy": r["test"]["accuracy"],
            "precision": r["test"]["precision"],
            "recall": r["test"]["recall"],
            "f1": r["test"]["f1"],
        }
        for r in train_test_rows
    ]

    # ROC excerpts for focus models (from existing evaluation artifact)
    roc_focus = []
    for r in ev["results"]:
        if r["key"] in FOCUS:
            roc_focus.append(
                {
                    "key": r["key"],
                    "name": r["name"],
                    "auc": r["metrics"]["roc_auc"],
                    "points": r["roc_curve"],
                }
            )

    payload = {
        "generated_at": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
        "task": "binary_classification",
        "dataset": "SMS Spam Collection",
        "split": {"train": int(len(y_tr)), "test": int(len(y_te)), "strategy": "stratified_80_20", "seed": RANDOM_STATE},
        "n_models": len(train_test_rows),
        "best_model": best_key,
        "proposed_model": "random_forest",
        "baseline_model": "logistic_regression",
        "metric_bars": metric_bars,
        "train_vs_test": train_test_rows,
        "pr_curves": pr_curves,
        "roc_focus": roc_focus,
        "learning_curves": learning,
        "best_confusion": best_row["test"]["confusion_matrix"],
        "proposed_confusion": proposed["test"]["confusion_matrix"],
        "baseline_confusion": baseline["test"]["confusion_matrix"],
        "findings": {
            "best_by_f1": max(train_test_rows, key=lambda r: r["test"]["f1"])["key"],
            "best_by_precision": max(train_test_rows, key=lambda r: r["test"]["precision"])["key"],
            "best_by_recall": max(train_test_rows, key=lambda r: r["test"]["recall"])["key"],
            "best_by_roc_auc": max(train_test_rows, key=lambda r: r["test"]["roc_auc"])["key"],
            "largest_f1_gap": max(train_test_rows, key=lambda r: r["gap"]["f1"])["key"],
        },
        "elapsed_s": round(time.perf_counter() - t0, 2),
    }
    out.write_text(json.dumps(payload, indent=2), encoding="utf-8")
    log(f"wrote {out} in {payload['elapsed_s']}s")


if __name__ == "__main__":
    main()
