# Assignment 10 — Visualization-Based Evaluation

## Deliverables

| File | Description |
| --- | --- |
| `assignment10.pdf` | Full Assignment 10 report (tables + required charts + analysis) |
| `assignment10.tex` | LaTeX source |
| `a10_data.tex` | Auto-generated metric macros (`python _dump_stats.py`) |
| `../../backend/artifacts/assignment10.json` | PR curves, train/test gaps, learning curves |
| `../../frontend/public/assignments/assignment-10.pdf` | Copy linked from the Assignments tab |

## Reproduce experiments

```bash
# from repo root
make a10          # runs backend/ml/assignment10_eval.py + snapshot
# or:
cd backend && python -m ml.assignment10_eval
```

Then regenerate TeX macros (optional):

```bash
python paper/assignment10/_dump_stats.py
```

Compile:

```bash
cd paper/assignment10
tectonic -X compile assignment10.tex
```

## Website dashboard

Open `/evaluation` for interactive ranking, ROC, Precision–Recall, train/test F1 gaps, and confusion matrices (including the best overall model).
