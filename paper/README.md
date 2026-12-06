# SpamShield IEEE Conference Paper

Six-page IEEE conference manuscript for SpamShield AI (SMS spam detection).

## Files

| File | Purpose |
| --- | --- |
| `main.tex` | Full paper (IEEEtran conference class) |
| `refs.bib` | BibTeX references |
| `main.pdf` | Compiled PDF (exactly 6 pages) |
| `bin/tectonic.exe` | Local TeX engine used to build the PDF (optional) |

## Compile

With [Tectonic](https://tectonic-typesetting.github.io/):

```bash
cd paper
tectonic -X compile main.tex
```

Or upload `main.tex` and `refs.bib` to Overleaf and select the **IEEE Conference Template** / IEEEtran conference mode.

## Notes

- Metrics and confusion counts match `backend/artifacts/evaluation.json`.
- Figures 1–5 are drawn with TikZ/PGFPlots (no external image files).
- Tables I–III appear in citation order in the manuscript.
- Edit the author block in `main.tex` if your name or email should differ.
