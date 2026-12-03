#!/usr/bin/env python3
"""Build the bundled content set from the seed CSVs.

Reads content-src/*.csv and writes
shared/src/commonMain/resources/content_sets/0.1.0.json.

The signature block is a placeholder. A licensed trainer (RT, CREF) signs a
later version; this script does not invent a cryptographic signature.
"""

from __future__ import annotations

import csv
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "content-src"
OUT = ROOT / "shared" / "src" / "commonMain" / "resources" / "content_sets" / "0.1.0.json"

CONTENT_VERSION = "0.1.0"
SCHEMA_VERSION = 1

# Inference from the exercise README, pending RT review: the two adjustable
# cable stations unlock the same cable exercises. The rules engine treats the
# link as bidirectional.
EQUIPMENT_ALIASES = [
    {
        "id": "CHEST-CROSS-CABLE",
        "alias_of": "ARM-PULLEY-CABLE",
        "note": (
            "Inferência pendente de RT: as duas polias ajustáveis liberam os "
            "mesmos exercícios de cabo na checagem de disponibilidade."
        ),
    }
]


def load_csv(name: str) -> list[dict[str, str]]:
    path = SRC / name
    with path.open(encoding="utf-8-sig", newline="") as handle:
        return list(csv.DictReader(handle))


def split_list(value: str) -> list[str]:
    return [part for part in (value or "").split("|") if part]


def yn(value: str) -> bool:
    if value == "s":
        return True
    if value == "n":
        return False
    raise ValueError(f"esperado s/n, recebi {value!r}")


def blank_to_none(value: str) -> str | None:
    text = (value or "").strip()
    return text or None


def main() -> None:
    machines = load_csv("catalogo_maquinas.csv")
    patterns = load_csv("padroes_movimento.csv")
    links = load_csv("equipamento_padroes_derivado.csv")
    exercises = load_csv("exercicios.csv")
    substitutes = load_csv("exercicio_substitutos.csv")

    patterns_by_machine = {
        row["equipamento_id"]: split_list(row["padroes_derivados"]) for row in links
    }

    machine_rows = []
    for row in sorted(machines, key=lambda item: item["id"]):
        machine_rows.append(
            {
                "id": row["id"],
                "nome": row["nome_padrao"],
                "categoria": row["categoria"],
                "familia": row["familia"],
                "grupo_seletor": row["grupo_seletor"],
                "prioridade_seletor": row["prioridade_seletor"],
                "padrao_origem_csv": row["padrao_movimento"],
                "padrao_ids": patterns_by_machine[row["id"]],
            }
        )

    pattern_rows = [
        {
            "id": row["id"],
            "nome": row["nome"],
            "descricao": row["descricao"],
            "exemplos": split_list(row["exemplos"]),
            "articulacoes": split_list(row["articulacoes"]),
        }
        for row in patterns
    ]

    exercise_rows = []
    for row in sorted(exercises, key=lambda item: item["exercicio_id"]):
        exercise_rows.append(
            {
                "exercicio_id": row["exercicio_id"],
                "nome_pt": row["nome_pt"],
                "sinonimos": split_list(row["sinonimos"]),
                "familia_id": row["familia_id"],
                "padrao_id": row["padrao_id"],
                "musculos_primarios": split_list(row["musculos_primarios"]),
                "musculos_secundarios": split_list(row["musculos_secundarios"]),
                "equipamento_ids": split_list(row["equipamento_ids"]),
                "tipo_resistencia": row["tipo_resistencia"],
                "unilateral": yn(row["unilateral"]),
                "nivel": row["nivel"],
                "conservador_flag": row["conservador_flag"],
                "motivo_flag": row["motivo_flag"],
                "precisa_rt": yn(row["precisa_rt"]),
                "observacao_rt": blank_to_none(row["observacao_rt"]),
                "fonte": split_list(row["fonte"]),
                "inferencia": yn(row["inferencia"]),
                "papel": row["papel"],
                "guiada": yn(row["guiada"]),
                "perfil_torque": row["perfil_torque"],
                "resumo_execucao": row["resumo_execucao"],
                "rt_review_status": "pending",
            }
        )

    substitute_rows = [
        {
            "exercicio_id": row["exercicio_id"],
            "substituto_id": row["substituto_id"],
            "score": float(row["score"]),
            "motivo": row["motivo"],
            "tier": row["tier"],
            "mesmo_equipamento": yn(row["mesmo_equipamento"]),
        }
        for row in sorted(
            substitutes, key=lambda item: (item["exercicio_id"], item["substituto_id"])
        )
    ]

    document = {
        "schema_version": SCHEMA_VERSION,
        "content_version": CONTENT_VERSION,
        "signature": "unsigned-placeholder",
        "signature_status": "placeholder",
        "signed_by": None,
        "signed_at": None,
        "notes": (
            "Seed gerado dos CSVs de catálogo. Nenhum exercício foi revisado "
            "por RT (CREF): rt_review_status=pending em todos. A assinatura é "
            "placeholder; a verificação criptográfica entra quando houver chave do RT."
        ),
        "equipment_aliases": EQUIPMENT_ALIASES,
        "movement_patterns": pattern_rows,
        "machines": machine_rows,
        "exercises": exercise_rows,
        "substitutes": substitute_rows,
    }

    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(
        json.dumps(document, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    print(
        f"wrote {OUT} machines={len(machine_rows)} exercises={len(exercise_rows)} "
        f"patterns={len(pattern_rows)} substitutes={len(substitute_rows)}"
    )


if __name__ == "__main__":
    main()
