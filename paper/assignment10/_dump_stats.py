import json
from pathlib import Path

root = Path(__file__).resolve().parents[2]
a10 = json.loads((root / "backend/artifacts/assignment10.json").read_text(encoding="utf-8"))
ev = json.loads((root / "backend/artifacts/evaluation.json").read_text(encoding="utf-8"))

print("FINDINGS", a10["findings"])
print("BEST_CM", a10["best_confusion"])
for r in a10["train_vs_test"]:
    print(
        r["key"],
        "F1",
        round(r["train"]["f1"], 4),
        round(r["test"]["f1"], 4),
        "gap",
        round(r["gap"]["f1"], 4),
    )
for c in a10["pr_curves"]:
    if c["key"] in ("logistic_regression", "random_forest", "xgboost"):
        print("AP", c["key"], round(c["average_precision"], 4), "pts", len(c["points"]))
for lc in a10["learning_curves"]:
    print("LC", lc["key"], lc["train_sizes"], lc["train_mean"], lc["cv_mean"])

# Write compact TeX data file for pgfplots
out = Path(__file__).with_name("a10_data.tex")
lines = ["% Auto-generated — do not edit by hand"]
# metric bars from committed evaluation (match IEEE paper)
for r in ev["results"]:
    m = r["metrics"]
    lines.append(
        rf"\aTenMetric{{{r['key']}}}{{{r['name']}}}{{{m['accuracy']:.4f}}}{{{m['precision']:.4f}}}{{{m['recall']:.4f}}}{{{m['f1']:.4f}}}"
    )
# train-test F1
for r in a10["train_vs_test"]:
    lines.append(rf"\aTenGap{{{r['key']}}}{{{r['train']['f1']:.4f}}}{{{r['test']['f1']:.4f}}}{{{r['gap']['f1']:.4f}}}")
# AP
for c in a10["pr_curves"]:
    lines.append(rf"\aTenAP{{{c['key']}}}{{{c['average_precision']:.4f}}}")
# learning curve coords
for lc in a10["learning_curves"]:
    tr = " ".join(f"({n},{v})" for n, v in zip(lc["train_sizes"], lc["train_mean"], strict=True))
    cv = " ".join(f"({n},{v})" for n, v in zip(lc["train_sizes"], lc["cv_mean"], strict=True))
    lines.append(rf"\aTenLearnTrain{{{lc['key']}}}{{{tr}}}")
    lines.append(rf"\aTenLearnCV{{{lc['key']}}}{{{cv}}}")
# PR points for focus models (recall, precision)
for c in a10["pr_curves"]:
    if c["key"] not in ("logistic_regression", "random_forest", "xgboost"):
        continue
    coords = " ".join(f"({p['x']},{p['y']})" for p in c["points"])
    lines.append(rf"\aTenPR{{{c['key']}}}{{{coords}}}")
# ROC points (fpr,tpr) from evaluation
for r in ev["results"]:
    if r["key"] not in ("logistic_regression", "random_forest", "xgboost"):
        continue
    # take every 3rd point to keep TeX light
    pts = r["roc_curve"][::3]
    if r["roc_curve"][-1] not in pts:
        pts = list(pts) + [r["roc_curve"][-1]]
    coords = " ".join(f"({p['fpr']},{p['tpr']})" for p in pts)
    lines.append(rf"\aTenROC{{{r['key']}}}{{{coords}}}")
    lines.append(rf"\aTenAUC{{{r['key']}}}{{{r['metrics']['roc_auc']:.4f}}}")

xgb = next(r for r in ev["results"] if r["key"] == "xgboost")
cm = xgb["confusion_matrix"]
lines.append(rf"\aTenBestCM{{{cm['tn']}}}{{{cm['fp']}}}{{{cm['fn']}}}{{{cm['tp']}}}")

out.write_text("\n".join(lines) + "\n", encoding="utf-8")
print("wrote", out)
