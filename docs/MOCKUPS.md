# Mockups de máquinas e exercícios

Objetivo: o usuário reconhecer no app **a mesma máquina que está na frente dele** na academia, e ver
como se executa cada exercício.

## Onde ficam
| O quê | Lista (status) | Arquivo final no app |
|---|---|---|
| Máquinas | `design/mockups/machines.csv` | `androidApp/src/main/res/drawable-nodpi/machine_<id>.webp` |
| Exercícios | `design/mockups/exercises.csv` | `androidApp/src/main/res/drawable-nodpi/exercise_<id>.webp` |

`<id>` é o id do catálogo em minúsculas, com `-` trocado por `_` (Android não aceita `-` em nome de recurso).
Ex.: `LEG-PRESS45-PL` → `machine_leg_press45_pl.webp`.

Os CSVs são gerados por `python3 tools/build_mockup_manifest.py`. O script **preserva** a coluna `status`
e `notas` que já estiverem preenchidas e marca `done` sozinho quando encontra o arquivo no drawable.

## Como o app usa
`MachineArt` (androidApp, `ui/components`) procura `machine_<id>`; se não existir, desenha o `MachineGlyph`
atual. Ou seja: basta soltar o `.webp` com o nome certo, sem mexer em código. `res/raw/mockup_keep.xml`
impede o R8 de apagar essas imagens no release (são buscadas por nome).

## Especificação sugerida
- Quadrado 1024×1024 exportado em WebP, fundo transparente ou neutro do design system (`design/ds-a`).
- Máquina inteira em vista 3/4, sem marca de fabricante visível (evitar problema de marca registrada).
- Exercício: posição inicial e final (2 quadros ou um quadro com fantasma), músculo primário destacado.
- Ordem de produção: prioridade `P0` primeiro (coluna `prioridade`).
