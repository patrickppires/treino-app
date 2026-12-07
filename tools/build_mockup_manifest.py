#!/usr/bin/env python3
"""Build the mockup manifests (design/mockups/*.csv) from content-src.

Keeps any status/notes already filled in, and marks a row "done" when the
matching drawable exists in androidApp/src/main/res/drawable-nodpi.
"""

from __future__ import annotations

import csv
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "content-src"
OUT = ROOT / "design" / "mockups"
DRAWABLE = ROOT / "androidApp" / "src" / "main" / "res" / "drawable-nodpi"
FIELDS = ["id", "nome", "grupo", "prioridade", "arquivo", "status", "notas"]


def resource_name(prefix: str, item_id: str) -> str:
    return f"{prefix}_{item_id.lower().replace('-', '_')}"


def read_csv(name: str) -> list[dict[str, str]]:
    with open(SRC / name, encoding="utf-8-sig", newline="") as f:
        return list(csv.DictReader(f))


def previous(path: Path) -> dict[str, dict[str, str]]:
    if not path.exists():
        return {}
    with open(path, encoding="utf-8", newline="") as f:
        return {row["id"]: row for row in csv.DictReader(f)}


def write(path: Path, rows: list[dict[str, str]]) -> None:
    old = previous(path)
    for row in rows:
        prior = old.get(row["id"], {})
        row["status"] = prior.get("status") or "pending"
        row["notas"] = prior.get("notas", "")
        if (DRAWABLE / f"{row['arquivo']}.webp").exists():
            row["status"] = "done"
        row["arquivo"] = f"{row['arquivo']}.webp"
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=FIELDS)
        writer.writeheader()
        writer.writerows(rows)
    done = sum(r["status"] == "done" for r in rows)
    print(f"{path.relative_to(ROOT)}: {done}/{len(rows)} done")


def main() -> None:
    machines = read_csv("catalogo_maquinas.csv")
    priority = {m["id"]: m["prioridade_seletor"] for m in machines}
    write(
        OUT / "machines.csv",
        [
            {
                "id": m["id"],
                "nome": m["nome_padrao"],
                "grupo": m["grupo_seletor"],
                "prioridade": m["prioridade_seletor"],
                "arquivo": resource_name("machine", m["id"]),
            }
            for m in sorted(machines, key=lambda m: (m["prioridade_seletor"], m["nome_padrao"]))
        ],
    )
    exercises = read_csv("exercicios.csv")

    def best_priority(ex: dict[str, str]) -> str:
        ids = [i for i in ex["equipamento_ids"].split("|") if i]
        return min((priority.get(i, "P9") for i in ids), default="P0")

    write(
        OUT / "exercises.csv",
        [
            {
                "id": e["exercicio_id"],
                "nome": e["nome_pt"],
                "grupo": e["padrao_id"],
                "prioridade": best_priority(e),
                "arquivo": resource_name("exercise", e["exercicio_id"]),
            }
            for e in sorted(exercises, key=lambda e: (best_priority(e), e["nome_pt"]))
        ],
    )


if __name__ == "__main__":
    main()
