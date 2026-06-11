import json
from pathlib import Path

from django.http import JsonResponse
from django.shortcuts import render


SNAPSHOT_PATH = Path(__file__).resolve().parent / "data" / "results_snapshot.json"


def _load_snapshot():
    if not SNAPSHOT_PATH.exists():
        return {
            "title": "Resultados de Testes",
            "updated_at": None,
            "notes": ["Snapshot de resultados ainda nao foi criado."],
            "summary": [],
            "tables": [],
            "runs": [],
        }
    with SNAPSHOT_PATH.open("r", encoding="utf-8-sig") as f:
        return json.load(f)


def results_page(request):
    snapshot = _load_snapshot()
    return render(request, "results/index.html", {"snapshot": snapshot})


def results_api(request):
    snapshot = _load_snapshot()
    return JsonResponse(snapshot)
