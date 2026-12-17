"""Major-revision protocol: fold-wise feature fitting on the SMS Spam Collection.

Writes paper/revision_results.json. Does not change the deployed models.
"""

from __future__ import annotations

import json
import platform
import time
from pathlib import Path

import numpy as np
import pandas as pd
import sklearn
import xgboost
from scipy import stats
from scipy.sparse import csr_matrix, hstack
from sklearn.feature_selection import SelectKBest, chi2
from sklearn.metrics import average_precision_score, precision_recall_curve, roc_auc_score
from sklearn.model_selection import StratifiedKFold, train_test_split
from sklearn.preprocessing import MinMaxScaler

from ml.data import load_raw, to_canonical
from ml.evaluate import tune_threshold
from ml.preprocessing import (
    META_FEATURES,
    RANDOM_STATE,
    SELECT_K,
    TEST_SIZE,
    clean_text,
    make_vectorizer,
    meta_features,
)
from ml.registry import MODEL_REGISTRY

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "paper" / "revision_results.json"
FPR_CAP = 0.01
GRID = np.round(np.arange(0.10, 0.91, 0.01), 2)
REPEAT_KEYS = ("logistic_regression", "naive_bayes", "random_forest", "xgboost")
ABLATION_KEYS = REPEAT_KEYS
SEEDS = list(range(42, 52))


def log(msg: str) -> None:
    print(f"[revision] {msg}", flush=True)


def plain_clean(text: str) -> str:
    """Lowercase lexical cleanup without security placeholder tokens."""
    import html
    import re

    from ml.preprocessing import NON_ALPHA_RE, STOP_WORDS, WS_RE

    text = html.unescape(text).lower()
    text = NON_ALPHA_RE.sub(" ", text)
    tokens = [t for t in WS_RE.split(text) if len(t) > 1 and t not in STOP_WORDS]
    return " ".join(tokens)


def frames(messages: pd.Series, tokenize: bool) -> pd.DataFrame:
    cleaner = clean_text if tokenize else plain_clean
    msgs = [str(m) for m in messages]
    frame = pd.DataFrame([meta_features(m) for m in msgs])
    frame.insert(0, "clean_text", [cleaner(m) for m in msgs])
    return frame


def fit_transform(x_tr: pd.Series, y_tr: np.ndarray, x_out: pd.Series, variant: str):
    tokenize = variant != "no_token"
    use_meta = variant != "no_meta"
    use_chi2 = variant != "no_chi2"
    tr = frames(x_tr, tokenize)
    out = frames(x_out, tokenize)
    vec = make_vectorizer()
    z_tr = vec.fit_transform(tr["clean_text"])
    z_out = vec.transform(out["clean_text"])
    if use_meta:
        scaler = MinMaxScaler(clip=True)
        m_tr = scaler.fit_transform(tr[list(META_FEATURES)])
        m_out = scaler.transform(out[list(META_FEATURES)])
        z_tr = hstack([z_tr, csr_matrix(m_tr)]).tocsr()
        z_out = hstack([z_out, csr_matrix(m_out)]).tocsr()
    z_tr.data = np.maximum(z_tr.data, 0)
    z_out.data = np.maximum(z_out.data, 0)
    if use_chi2 and z_tr.shape[1] > 1:
        k = min(SELECT_K, z_tr.shape[1])
        sel = SelectKBest(chi2, k=k)
        z_tr = sel.fit_transform(z_tr, y_tr)
        z_out = sel.transform(z_out)
    return z_tr, z_out


def counts(y: np.ndarray, score: np.ndarray, threshold: float) -> dict:
    pred = score >= threshold
    y = y.astype(bool)
    tp = int((pred & y).sum())
    fp = int((pred & ~y).sum())
    fn = int((~pred & y).sum())
    tn = int((~pred & ~y).sum())
    prec = tp / (tp + fp) if tp + fp else 0.0
    rec = tp / (tp + fn) if tp + fn else 0.0
    f1 = 2 * prec * rec / (prec + rec) if prec + rec else 0.0
    fpr = fp / (fp + tn) if fp + tn else 0.0
    acc = (tp + tn) / len(y)
    return {
        "accuracy": acc,
        "precision": prec,
        "recall": rec,
        "f1": f1,
        "fpr": fpr,
        "tn": tn,
        "fp": fp,
        "fn": fn,
        "tp": tp,
    }


def choose_f1(y: np.ndarray, score: np.ndarray) -> float:
    return tune_threshold(y, score)


def choose_fpr(y: np.ndarray, score: np.ndarray, cap: float = FPR_CAP) -> float:
    rows = []
    for t in GRID:
        row = counts(y, score, float(t))
        rows.append((row["fpr"], row["f1"], abs(float(t) - 0.5), float(t)))
    feasible = [r for r in rows if r[0] <= cap + 1e-12]
    pool = feasible or rows
    # Prefer higher F1, then a threshold closer to 0.5.
    pool.sort(key=lambda r: (-r[1], r[2]))
    return pool[0][3]


def pack(row: dict) -> dict:
    out = {k: round(float(row[k]), 4) for k in ("accuracy", "precision", "recall", "f1", "fpr")}
    out.update({k: int(row[k]) for k in ("tn", "fp", "fn", "tp")})
    return out


def evaluate_split(x_tr, y_tr, x_te, y_te, keys: tuple[str, ...], seed: int, variant: str = "full") -> dict:
    specs = [s for s in MODEL_REGISTRY if s.key in keys]
    skf = StratifiedKFold(n_splits=5, shuffle=True, random_state=seed)
    ham = int((y_tr == 0).sum())
    spam = int((y_tr == 1).sum())
    ratio = ham / spam
    out = {}
    for spec in specs:
        t0 = time.perf_counter()
        oof = np.zeros(len(y_tr))
        fold_id = np.full(len(y_tr), -1)
        for fold, (tr, va) in enumerate(skf.split(np.zeros(len(y_tr)), y_tr)):
            y_fold = y_tr[tr]
            n_spam = max(int((y_fold == 1).sum()), 1)
            fold_ratio = float((y_fold == 0).sum() / n_spam)
            z_tr, z_va = fit_transform(x_tr.iloc[tr], y_fold, x_tr.iloc[va], variant)
            clf = spec.build(fold_ratio)
            clf.fit(z_tr, y_fold)
            oof[va] = clf.predict_proba(z_va)[:, 1]
            fold_id[va] = fold
        z_tr, z_te = fit_transform(x_tr, y_tr, x_te, variant)
        final = spec.build(ratio)
        final.fit(z_tr, y_tr)
        test = final.predict_proba(z_te)[:, 1]
        train = final.predict_proba(z_tr)[:, 1]
        tau_f1 = choose_f1(y_tr, oof)
        tau_fpr = choose_fpr(y_tr, oof)
        # Threshold for each fold is chosen without that fold's labels.
        fold_f1 = []
        for fold in range(5):
            others = fold_id != fold
            held = fold_id == fold
            tau = choose_f1(y_tr[others], oof[others])
            fold_f1.append(counts(y_tr[held], oof[held], tau)["f1"])
        ap = float(average_precision_score(y_te, test))
        auc = float(roc_auc_score(y_te, test))
        prec, rec, _ = precision_recall_curve(y_te, test)
        step = max(len(rec) // 8, 1)
        pr = [[round(float(r), 4), round(float(p), 4)] for r, p in zip(rec[::step], prec[::step], strict=False)]
        out[spec.key] = {
            "name": spec.name,
            "tau_f1": tau_f1,
            "tau_fpr": tau_fpr,
            "at_0.5": pack(counts(y_te, test, 0.5)),
            "at_f1": pack(counts(y_te, test, tau_f1)),
            "at_fpr": pack(counts(y_te, test, tau_fpr)),
            "train_f1": round(counts(y_tr, train, tau_f1)["f1"], 4),
            "oof_f1_at_tau": round(counts(y_tr, oof, tau_f1)["f1"], 4),
            "fold_f1_mean": round(float(np.mean(fold_f1)), 4),
            "fold_f1_std": round(float(np.std(fold_f1, ddof=1)), 4),
            "average_precision": round(ap, 4),
            "roc_auc": round(auc, 4),
            "pr": pr,
            "seconds": round(time.perf_counter() - t0, 1),
        }
        log(f"  {spec.key} seed={seed} {variant} {out[spec.key]['seconds']}s F1={out[spec.key]['at_f1']['f1']}")
    return out


def prepare(near: bool) -> tuple[pd.DataFrame, dict]:
    raw = to_canonical(load_raw())
    exact = raw.drop_duplicates(subset=["message"]).reset_index(drop=True)
    exact = exact.copy()
    exact["clean"] = exact["message"].map(clean_text)
    conflict_keys = exact.groupby("clean")["label"].nunique()
    conflict_texts = set(conflict_keys[conflict_keys > 1].index)
    grouped = exact[~exact["clean"].isin(conflict_texts)].drop_duplicates(subset=["clean"]).drop(columns=["clean"])
    grouped = grouped.reset_index(drop=True)
    info = {
        "raw": int(len(raw)),
        "exact": int(len(exact)),
        "exact_ham": int((exact.label == "ham").sum()),
        "exact_spam": int((exact.label == "spam").sum()),
        "near_removed": int(len(exact) - len(grouped) - exact["clean"].isin(conflict_texts).sum() + exact["clean"].isin(conflict_texts).sum()),
        "conflict_groups": int(len(conflict_texts)),
        "conflict_rows": int(exact["clean"].isin(conflict_texts).sum()),
        "grouped": int(len(grouped)),
        "grouped_ham": int((grouped.label == "ham").sum()),
        "grouped_spam": int((grouped.label == "spam").sum()),
    }
    # near_removed should be extra rows dropped by keeping one cleaned string, including conflicts.
    info["near_removed"] = int(len(exact) - len(grouped))
    frame = grouped if near else exact.drop(columns=["clean"])
    return frame.reset_index(drop=True), info


def split_frame(frame: pd.DataFrame, seed: int):
    y = (frame["label"] == "spam").astype(int).to_numpy()
    x = frame["message"].reset_index(drop=True)
    x_tr, x_te, y_tr, y_te = train_test_split(x, y, test_size=TEST_SIZE, stratify=y, random_state=seed)
    return x_tr.reset_index(drop=True), y_tr, x_te.reset_index(drop=True), y_te


def summarize_repeats(rows: list[dict]) -> dict:
    def ci(vals: list[float]) -> dict:
        arr = np.array(vals, dtype=float)
        mean = float(arr.mean())
        std = float(arr.std(ddof=1))
        half = 1.96 * std / np.sqrt(len(arr))
        return {
            "mean": round(mean, 4),
            "std": round(std, 4),
            "ci95_low": round(mean - half, 4),
            "ci95_high": round(mean + half, 4),
        }

    by_key: dict[str, list] = {}
    for row in rows:
        by_key.setdefault(row["key"], []).append(row)
    summary = {}
    for key, items in by_key.items():
        summary[key] = {
            "f1": ci([r["f1"] for r in items]),
            "fpr": ci([r["fpr"] for r in items]),
            "precision": ci([r["precision"] for r in items]),
        }
    return summary


def paired(rows: list[dict], a: str, b: str, field: str) -> dict:
    left = [r[field] for r in rows if r["key"] == a]
    right = [r[field] for r in rows if r["key"] == b]
    diff = np.array(left) - np.array(right)
    if np.allclose(diff, 0):
        return {"stat": 0.0, "p": 1.0, "wins": 0, "losses": 0, "ties": int(len(diff))}
    stat, p = stats.wilcoxon(diff, zero_method="wilcox", alternative="two-sided")
    return {
        "stat": round(float(stat), 4),
        "p": round(float(p), 4),
        "wins": int((diff > 0).sum()),
        "losses": int((diff < 0).sum()),
        "ties": int((diff == 0).sum()),
    }


def main() -> None:
    t0 = time.perf_counter()
    grouped, info = prepare(True)
    exact, _ = prepare(False)
    log(f"corpus {info}")
    versions = {
        "python": platform.python_version(),
        "sklearn": sklearn.__version__,
        "xgboost": xgboost.__version__,
        "numpy": np.__version__,
        "pandas": pd.__version__,
        "platform": platform.platform(),
    }
    all_keys = tuple(s.key for s in MODEL_REGISTRY)

    x_tr, y_tr, x_te, y_te = split_frame(grouped, RANDOM_STATE)
    log(f"primary split train={len(y_tr)} test={len(y_te)} spam_test={int(y_te.sum())}")
    primary = evaluate_split(x_tr, y_tr, x_te, y_te, all_keys, RANDOM_STATE, "full")

    log("near-duplicate contrast on exact-only split")
    x_tr_e, y_tr_e, x_te_e, y_te_e = split_frame(exact, RANDOM_STATE)
    exact_only = evaluate_split(x_tr_e, y_tr_e, x_te_e, y_te_e, ABLATION_KEYS, RANDOM_STATE, "full")

    ablations = {"full": {k: primary[k] for k in ABLATION_KEYS}}
    for variant in ("no_token", "no_meta", "no_chi2"):
        log(f"ablation {variant}")
        ablations[variant] = evaluate_split(x_tr, y_tr, x_te, y_te, ABLATION_KEYS, RANDOM_STATE, variant)

    repeats = []
    for seed in SEEDS:
        log(f"repeat seed {seed}")
        xs, ys, xt, yt = split_frame(grouped, seed)
        part = evaluate_split(xs, ys, xt, yt, REPEAT_KEYS, seed, "full")
        for key, row in part.items():
            repeats.append(
                {
                    "seed": seed,
                    "key": key,
                    "f1": row["at_f1"]["f1"],
                    "fpr": row["at_f1"]["fpr"],
                    "precision": row["at_f1"]["precision"],
                    "recall": row["at_f1"]["recall"],
                }
            )

    payload = {
        "versions": versions,
        "fpr_cap": FPR_CAP,
        "seeds": SEEDS,
        "dataset": info,
        "primary_split": {
            "train": int(len(y_tr)),
            "test": int(len(y_te)),
            "train_spam": int(y_tr.sum()),
            "test_spam": int(y_te.sum()),
            "train_ham": int((y_tr == 0).sum()),
            "test_ham": int((y_te == 0).sum()),
        },
        "primary": primary,
        "exact_only": exact_only,
        "ablations": {name: {k: {"at_f1": v["at_f1"], "tau_f1": v["tau_f1"]} for k, v in models.items()} for name, models in ablations.items()},
        "repeats": repeats,
        "repeat_summary": summarize_repeats(repeats),
        "tests": {
            "xgboost_vs_random_forest_f1": paired(repeats, "xgboost", "random_forest", "f1"),
            "naive_bayes_vs_random_forest_f1": paired(repeats, "naive_bayes", "random_forest", "f1"),
            "random_forest_vs_logistic_regression_f1": paired(repeats, "random_forest", "logistic_regression", "f1"),
            "xgboost_vs_random_forest_fpr": paired(repeats, "xgboost", "random_forest", "fpr"),
        },
        "seconds": round(time.perf_counter() - t0, 1),
    }
    OUT.write_text(json.dumps(payload, indent=2))
    log(f"wrote {OUT} in {payload['seconds']}s")


if __name__ == "__main__":
    main()
