.PHONY: install install-backend install-frontend train ddos seclog kb a10 snapshot api web dev test lint build

BACKEND_PORT ?= 8417
FRONTEND_PORT ?= 3417

install: install-backend install-frontend

install-backend:
	cd backend && uv sync

install-frontend:
	cd frontend && npm install

## Train all models and write artifacts, then copy the JSON snapshot into the frontend.
train:
	cd backend && uv run python -m ml.train
	$(MAKE) snapshot

## Assignment 7: download CIC-IDS2017 (Friday DDoS), analyse it, and refresh the frontend snapshot.
ddos:
	cd backend && uv run python -m ml.ddos
	$(MAKE) snapshot

## Assignment 8: generate and analyse the synthetic security log for the /monitor dashboard.
seclog:
	cd backend && uv run python -m ml.seclog
	$(MAKE) snapshot

## Export the assistant knowledge base (built from the artifacts above) for the Next.js /api/v1/assistant route.
kb:
	cd backend && uv run python -m ml.export_kb
	$(MAKE) snapshot

## Assignment 10: PR curves, train/test gaps, learning curves → artifacts/assignment10.json
a10:
	cd backend && uv run python -m ml.assignment10_eval
	$(MAKE) snapshot

snapshot:
	mkdir -p frontend/src/data/generated
	cp backend/artifacts/*.json frontend/src/data/generated/

api:
	cd backend && uv run uvicorn app.main:app --reload --host 0.0.0.0 --port $(BACKEND_PORT)

web:
	cd frontend && npm run dev -- --hostname 0.0.0.0 --port $(FRONTEND_PORT)

dev:
	$(MAKE) -j2 api web

test:
	cd backend && uv run pytest -q

lint:
	cd backend && uv run ruff check .
	cd frontend && npm run lint

build:
	cd frontend && npm run build
