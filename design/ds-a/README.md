# Malhou · Design system Direção A (borracha de piso + fita de sinalização)

Pronto para Android Compose / Material 3. **Só tema escuro no MVP.** Nada aqui altera o repo: o PO repassa esta pasta ao agente de dev.
Origem visual: `/workspace/malhou-ux/home/a.html` (render em `home/home-a.png`). Folha do sistema: `ds-a-sheet.png`.

> Os arquivos Kotlin **não foram compilados** (a box não tem Android SDK). Revisar imports e rodar `./gradlew ktlintFormat assembleDebug` no repo.

## Conteúdo da pasta

| Caminho | O que é |
|---|---|
| `kotlin/Color.kt` | `darkColorScheme` completo + `MalhouExtraColors` (fita, osso, cinza, verdeTexto, success, samu) |
| `kotlin/Type.kt` | Famílias Anton / Barlow Condensed / Inter, `MalhouTypography` (escala M3 completa) e `MalhouText` (números e eyebrow) |
| `kotlin/Shape.kt` | `MalhouShapes` (quase retos), `ChamferShape`, `MalhouShape`, `Space`, `Size`, `Border` |
| `kotlin/Theme.kt` | `MalhouTheme` (escuro fixo) |
| `kotlin/Components.kt` | Composables: `rubberFloor`, `ZebraStripe`, `PlateCta`, `NextWorkoutCard`, `LastRecordCard`, `AiTag`, `MalhouBottomNav`, `SamuButton`, `ConservadorBadge`, `EffortChips`, `RestTimer` + preview da home |
| `res/font/*.ttf` | 7 fontes (ver peso abaixo) |
| `res/drawable-nodpi/tex_borracha.webp` | grão de borracha tileável, 6.2 KB |
| `res/drawable/faixa_zebrada.xml` | faixa zebrada VectorDrawable, 1.5 KB |
| `contrast.py`, `contrast.md`, `contrast.json` | script e resultado do contraste (usa `/workspace/malhou-ux/tokens/pal.py`) |
| `ds-a-sheet.html` / `ds-a-sheet.png` | folha visual |

Como integrar: copie `res/*` para `androidApp/src/main/res/`, os `.kt` para `androidApp/src/main/kotlin/br/com/malhou/ui/theme/` (Color, Type, Shape, Theme) e `.../ui/components/` (Components), e troque o `MalhouTheme` atual. Na Activity use `enableEdgeToEdge` com barras escuras (ver `Theme.kt`). **Remova** o `isSystemInDarkTheme()`: o MVP é só escuro.

## 1. Cores

Base: borracha `#141413`, verde do ícone `#1F6B45`, amarelo fita `#F2C200`, osso `#F1EFE6`, cinza `#BDB9AB`.

### Papéis M3 (`MalhouDarkColors`)

| Papel | Hex |
|---|---|
| `primary` | `#1F6B45` |
| `onPrimary` | `#FFFFFF` |
| `primaryContainer` | `#0F3F28` |
| `onPrimaryContainer` | `#D7EFE3` |
| `inversePrimary` | `#8FCBAA` |
| `secondary` | `#F1EFE6` |
| `onSecondary` | `#141413` |
| `secondaryContainer` | `#2F2F2C` |
| `onSecondaryContainer` | `#F1EFE6` |
| `tertiary` | `#F2C200` |
| `onTertiary` | `#141413` |
| `tertiaryContainer` | `#3A3000` |
| `onTertiaryContainer` | `#F2C200` |
| `background` | `#141413` |
| `onBackground` | `#F1EFE6` |
| `surface` | `#141413` |
| `onSurface` | `#F1EFE6` |
| `surfaceVariant` | `#2A2A27` |
| `onSurfaceVariant` | `#BDB9AB` |
| `surfaceTint` | `#1F6B45` |
| `inverseSurface` | `#F1EFE6` |
| `inverseOnSurface` | `#141413` |
| `error` | `#FFB4AB` |
| `onError` | `#690005` |
| `errorContainer` | `#5C1A16` |
| `onErrorContainer` | `#FFDAD6` |
| `outline` | `#8D8A7F` |
| `outlineVariant` | `#55534B` |
| `scrim` | `#000000` |
| `surfaceBright` | `#34342F` |
| `surfaceDim` | `#0D0D0C` |
| `surfaceContainerLowest` | `#0D0D0C` |
| `surfaceContainerLow` | `#191918` |
| `surfaceContainer` | `#1F1F1D` |
| `surfaceContainerHigh` | `#262624` |
| `surfaceContainerHighest` | `#2F2F2C` |

Observações de uso: `primary` (verde do ícone) é **preenchimento** (placa, botão). Para texto e ícone verde sobre o fundo escuro use `verdeTexto` (`#8FCBAA`), pois o `#1F6B45` sobre `#141413` dá só 2,85:1. `secondary` é o osso (botões contornados e chips selecionados). `tertiary` é o **amarelo fita** (destaque).

### Cores de domínio (`MaterialTheme.malhou`)

| Token | Hex |
|---|---|
| `MaterialTheme.malhou.fita` | `#F2C200` |
| `MaterialTheme.malhou.onFita` | `#141413` |
| `MaterialTheme.malhou.fitaContainer` | `#3A3000` |
| `MaterialTheme.malhou.osso` | `#F1EFE6` |
| `MaterialTheme.malhou.cinza` | `#BDB9AB` |
| `MaterialTheme.malhou.borracha` | `#141413` |
| `MaterialTheme.malhou.verdeTexto` | `#8FCBAA` |
| `MaterialTheme.malhou.success` | `#8ADBA8` |
| `MaterialTheme.malhou.onSuccess` | `#05321B` |
| `MaterialTheme.malhou.successContainer` | `#14502C` |
| `MaterialTheme.malhou.onSuccessContainer` | `#D3F0DE` |
| `MaterialTheme.malhou.samu` | `#C9281C` |
| `MaterialTheme.malhou.onSamu` | `#FFFFFF` |
| `MaterialTheme.malhou.samuContainer` | `#4A0F0C` |
| `MaterialTheme.malhou.onSamuContainer` | `#FFDAD6` |

### Contraste AA (calculado por `contrast.py`, luminância relativa WCAG 2.x)

| Par (texto sobre fundo) | Uso | Mínimo | Razão | AA |
|---|---|---|---|---|
| `onPrimary` #FFFFFF sobre `primary` #1F6B45 | texto da placa verde (CTA) | 4.5:1 | 6.47:1 | passa |
| `onPrimaryContainer` #D7EFE3 sobre `primaryContainer` #0F3F28 | texto em contêiner verde | 4.5:1 | 9.84:1 | passa |
| `onSecondary` #141413 sobre `secondary` #F1EFE6 | texto em botão osso | 4.5:1 | 16.0:1 | passa |
| `onSecondaryContainer` #F1EFE6 sobre `secondaryContainer` #2F2F2C | chips, selo Conservador | 4.5:1 | 11.66:1 | passa |
| `onTertiary` #141413 sobre `tertiary` #F2C200 | texto sobre amarelo (etiqueta da IA) | 4.5:1 | 10.97:1 | passa |
| `onTertiaryContainer` #F2C200 sobre `tertiaryContainer` #3A3000 | número amarelo em contêiner | 4.5:1 | 7.79:1 | passa |
| `onError` #690005 sobre `error` #FFB4AB | texto sobre erro de formulário | 4.5:1 | 7.72:1 | passa |
| `onErrorContainer` #FFDAD6 sobre `errorContainer` #5C1A16 | mensagem de erro | 4.5:1 | 10.07:1 | passa |
| `error` #FFB4AB sobre `background` #141413 | texto de erro no fundo | 4.5:1 | 10.86:1 | passa |
| `onBackground` #F1EFE6 sobre `background` #141413 | texto principal | 4.5:1 | 16.0:1 | passa |
| `onSurface` #F1EFE6 sobre `surface` #141413 | texto em superfície | 4.5:1 | 16.0:1 | passa |
| `onSurface` #F1EFE6 sobre `surfaceContainerHigh` #262624 | texto em card | 4.5:1 | 13.16:1 | passa |
| `onSurface` #F1EFE6 sobre `surfaceContainerHighest` #2F2F2C | texto em card alto | 4.5:1 | 11.66:1 | passa |
| `onSurfaceVariant` #BDB9AB sobre `background` #141413 | texto secundário no fundo | 4.5:1 | 9.38:1 | passa |
| `onSurfaceVariant` #BDB9AB sobre `surfaceContainer` #1F1F1D | texto secundário em card | 4.5:1 | 8.41:1 | passa |
| `onSurfaceVariant` #BDB9AB sobre `surfaceVariant` #2A2A27 | texto em variante | 4.5:1 | 7.33:1 | passa |
| `onSurfaceVariant` #BDB9AB sobre `surfaceContainerLowest` #0D0D0C | rótulos da bottom nav | 4.5:1 | 9.9:1 | passa |
| `fita` #F2C200 sobre `background` #141413 | números e etiquetas amarelos no fundo | 4.5:1 | 10.97:1 | passa |
| `fita` #F2C200 sobre `surfaceContainer` #1F1F1D | número amarelo em card | 4.5:1 | 9.82:1 | passa |
| `onFita` #141413 sobre `fita` #F2C200 | texto preto na etiqueta amarela | 4.5:1 | 10.97:1 | passa |
| `verdeTexto` #8FCBAA sobre `background` #141413 | link e ícone verde sobre o fundo | 4.5:1 | 9.91:1 | passa |
| `onPrimary` #FFFFFF sobre `primary` #1F6B45 | ícone branco na placa | 3.0:1 | 6.47:1 | passa |
| `inverseOnSurface` #141413 sobre `inverseSurface` #F1EFE6 | snackbar | 4.5:1 | 16.0:1 | passa |
| `onSuccess` #05321B sobre `success` #8ADBA8 | texto sobre sucesso | 4.5:1 | 8.64:1 | passa |
| `success` #8ADBA8 sobre `background` #141413 | texto de sucesso no fundo | 4.5:1 | 11.22:1 | passa |
| `onSuccessContainer` #D3F0DE sobre `successContainer` #14502C | estado Concluído | 4.5:1 | 7.81:1 | passa |
| `onSamu` #FFFFFF sobre `samu` #C9281C | texto do botão SAMU 192 | 4.5:1 | 5.52:1 | passa |
| `onSamuContainer` #FFDAD6 sobre `samuContainer` #4A0F0C | aviso de sintoma | 4.5:1 | 11.91:1 | passa |
| `samu` #C9281C sobre `background` #141413 | borda e ícone SAMU no fundo (UI) | 3.0:1 | 3.34:1 | passa |
| `outline` #8D8A7F sobre `background` #141413 | borda de campo (UI) | 3.0:1 | 5.33:1 | passa |
| `outline` #8D8A7F sobre `surfaceContainer` #1F1F1D | borda de campo em card (UI) | 3.0:1 | 4.78:1 | passa |
| `primary` #1F6B45 sobre `background` #141413 | placa verde contra o fundo (UI) — ISENTO: a placa é identificada pelo rótulo (6,47:1) e pelo tamanho | informativo | 2.85:1 | isento |
| `fita` #F2C200 sobre `samu` #C9281C | amarelo x vermelho SAMU (distinção por luminância) | 3.0:1 | 3.28:1 | passa |

Todos os 32 pares testados passam. Exceção documentada (informativa, não conta como falha): a placa verde contra o fundo dá 2,85:1; ela é identificada pelo rótulo branco (6,47:1), pelo tamanho e pelo chanfro, o que atende a WCAG 1.4.11 (o contorno só é exigido quando é o único identificador). Se o dev quiser folga, o foco usa anel osso de 2dp.

## 2. Regra do amarelo x SAMU (testável)

**Amarelo (`fita`, `tertiary`) é destaque e marca: números, etiqueta da IA e faixa decorativa. Nunca significa alerta, erro ou sintoma.**
**Vermelho SAMU (`samu` `#C9281C`) é só de sintoma/SAMU 192, em pílula com ícone de telefone.**

Regras:
1. `samu` só pode aparecer em `SamuButton`, na tela de sintoma e no aviso de sintoma (`samuContainer`). Proibido em decoração, gráficos, badges, status, chips.
2. `fita` nunca aparece em tela ou componente de sintoma, SAMU, erro ou bloqueio. Erro de formulário usa `error` (salmão `#FFB4AB`), nunca amarelo nem `samu`.
3. Formas distintas: amarelo = retângulo reto com chanfro (placa/etiqueta) ou faixa; SAMU = pílula + ícone de telefone. Nenhum componente usa as duas formas.
4. Amarelo e SAMU **não dividem o mesmo bloco** (mesmo Card, Row de ação ou etiqueta) e ficam separados por pelo menos 16dp.
5. `ZebraStripe` **não** é composta nas rotas `samu/{id}`, `blocked` e em qualquer tela de sintoma.
6. A distinção não depende do matiz: contraste de luminância entre `fita` e `samu` = 3,28:1 (teste em `contrast.py`) e matizes 48° x 4°.

Como testar (checklist de PR):
- `grep -rn "malhou.samu\|samuContainer" androidApp/src` só deve retornar `Color.kt`, `SamuButton`, a tela de sintoma.
- `grep -rn "malhou.fita\|colorScheme.tertiary\|ZebraStripe" ` não pode retornar nada nos arquivos das rotas `samu`, `blocked` ou de erro.
- `python3 contrast.py` sem falhas.
- Teste de screenshot em escala de cinza: SAMU e etiqueta amarela continuam distinguíveis.

Certo x errado:

| ✅ Certo | ❌ Errado |
|---|---|
| Números e etiqueta da IA em amarelo; SAMU 192 em pílula vermelha com telefone, no topo, sozinho | Banner amarelo "Atenção: dor no peito?" (amarelo como alerta) |
| Tela de sintoma sem faixa zebrada, fundo borracha, botão "Ligar 192" vermelho | Faixa zebrada no topo da tela de sintoma ou de bloqueio |
| Erro de campo em salmão `error` com texto | Erro em amarelo, ou em `samu` |
| Selo Conservador neutro (osso, escudo) | Selo Conservador em amarelo ou vermelho |

## 3. Tipografia

Escala M3 completa (`MalhouTypography`):

| Estilo | Fonte | Tamanho / linha | Peso | Tracking |
|---|---|---|---|---|
| displayLarge | Anton | 57 / 56 sp | Normal (único) | 0 |
| displayMedium | Anton | 45 / 46 sp | Normal | 0 |
| displaySmall | Anton | 36 / 38 sp | Normal | 0 |
| headlineLarge | Anton | 32 / 36 sp | Normal | 0 |
| headlineMedium | Anton | 28 / 32 sp | Normal | 0 |
| headlineSmall | Anton | 24 / 28 sp | Normal | 0 |
| titleLarge | Barlow Condensed | 26 / 30 sp | Bold | 0,2 sp |
| titleMedium | Barlow Condensed | 20 / 24 sp | SemiBold | 0,15 sp |
| titleSmall | Barlow Condensed | 18 / 22 sp | SemiBold | 0,1 sp |
| bodyLarge | Inter | 16 / 24 sp | Regular | 0,3 sp |
| bodyMedium | Inter | 14 / 20 sp | Regular | 0,2 sp |
| bodySmall | Inter | 12 / 16 sp | Regular | 0,3 sp |
| labelLarge | Inter | 14 / 20 sp | SemiBold | 0,1 sp |
| labelMedium | Inter | 12 / 16 sp | SemiBold | 0,5 sp |
| labelSmall | Inter | 11 / 16 sp | Medium | 0,5 sp |
| Eyebrow (`MalhouText`) | Inter | 10 / 14 sp | SemiBold | 1,8 sp (caixa alta) |
| NumberHero | Barlow Condensed | 64 / 56 sp | Bold, tnum | 0 |
| NumberLarge | Barlow Condensed | 40 / 40 sp | Bold, tnum | 0 |
| Timer | Barlow Condensed | 72 / 64 sp | Bold, tnum | 0 |
| SetValue | Barlow Condensed | 26 / 30 sp | SemiBold, tnum | 0 |

Anton e Eyebrow vão **sempre em caixa alta** (`.uppercase()` no código, o Compose não tem text-transform). Textos de leitura (Termos, PAR-Q) usam bodyLarge em sentença normal. Respeitar o tamanho de fonte do sistema (sp) até 200%.

### Arquivos de fonte (res/font) e licenças

| Arquivo | Tamanho |
|---|---|
| `res/font/anton_regular.ttf` | 161,588 B (157.8 KB) |
| `res/font/barlow_condensed_bold.ttf` | 104,316 B (101.9 KB) |
| `res/font/barlow_condensed_medium.ttf` | 97,960 B (95.7 KB) |
| `res/font/barlow_condensed_semibold.ttf` | 103,856 B (101.4 KB) |
| `res/font/inter_medium.ttf` | 52,736 B (51.5 KB) |
| `res/font/inter_regular.ttf` | 52,708 B (51.5 KB) |
| `res/font/inter_semibold.ttf` | 52,836 B (51.6 KB) |
| **Total** | **626,000 B (≈ 611 KB)** |

- Anton (Vernon Adams / Google Fonts), Barlow Condensed (Jeremy Tribby) e Inter (Rasmus Andersson): todas **SIL Open Font License 1.1** (OFL). Uso comercial e empacotamento em app permitidos. Inclua os textos de licença em `assets/licenses/` do app ou na tela Sobre (baixe os `OFL.txt` de cada família em fonts.google.com; **não vieram na box**, ver pontos em aberto).
- Anton e Barlow Condensed estão **sem modificação**. Inter foi **derivada**: instâncias estáticas (wght 400/500/600, opsz 14) cortadas da fonte variável e **subconjuntadas** para Latin/Latin-1/Latin Estendido-A, pontuação geral e setas (por isso 52 KB cada em vez de ~870 KB). O OFL permite; se a Inter não declarar Reserved Font Name, nada a renomear (conferir no OFL.txt oficial).
- Pesos medidos com `os.path.getsize` nos arquivos finais desta pasta.

## 4. Espaçamento, raios, elevação e bordas

| Token | Valor | Uso |
|---|---|---|
| Grade | 4dp | tudo é múltiplo de 4 |
| `Space` xs/s/m/l/xl/xxl | 4 / 8 / 12 / 16 / 24 / 32 dp | gaps |
| `Space.screen` | 18dp | margem lateral (como na home A) |
| Alvo de toque | mín. 48dp; CTA 170dp de altura; SAMU 48dp (56dp na tela cheia) | |
| Raios `MalhouShapes` | 0 / 2 / 2 / 4 / 4 dp | quase retos |
| Chanfro | `ChamferShape`: 22dp na placa (embaixo à direita), 14dp na etiqueta da IA (embaixo à esquerda). Um chanfro por componente | |
| Pílula | só o `SamuButton` | |
| Elevação | **nenhuma sombra**. Hierarquia por `surfaceContainer*` e bordas | |
| Bordas | `Border.hair` 1dp (divisores, selo), `strong` 2dp (foco, filete), `rule` 3dp (topo do próximo treino) | |
| Movimento | 150 a 250 ms, respeitar "remover animações" | |

## 5. Texturas

| Asset | Tamanho | Observação |
|---|---|---|
| `res/drawable-nodpi/tex_borracha.webp` | 6.2 KB | 128×128 px, WebP lossless com alfa, tileável (gerado por ruído periódico via FFT, sem emenda). Use via `Modifier.rubberFloor()` (ShaderBrush com `TileMode.Repeated`) 1× por tela, na raiz |
| `res/drawable/faixa_zebrada.xml` | 1.5 KB | VectorDrawable 720×9, listras de 9 unidades a 45°. Use `ZebraStripe()` (`ContentScale.Crop`, 9dp) |

Custo total de texturas ≈ 7.7 KB. O grão em px (não dp) fica ~43dp em densidade 3x: aceitável, é textura.

## 6. Componentes (spec e estados)

| Componente | Spec | Normal | Pressionado | Desabilitado | Foco |
|---|---|---|---|---|---|
| `PlateCta` (CTA placa verde) | 170dp, chanfro 22dp, `primary`, título Anton 52sp, letra do treino em 25% | `primary` | `primaryPressed` `#1B5E3D` | `surfaceContainerHighest` + texto 38% | anel osso 2dp |
| `NextWorkoutCard` | filete osso 3dp no topo, título Anton 40sp, números Barlow | transparente | `surfaceContainer` | n/a | anel osso 2dp |
| `LastRecordCard` | número-herói Barlow 64sp **amarelo**, detalhe à direita | idem | não clicável | n/a | n/a |
| `AiTag` (etiqueta IA) | amarelo `fita`, texto `onFita`, chanfro 14dp embaixo à esquerda, botão → preto | `fita` | `#D9AC00` | `surfaceContainerHighest` + 38% | anel osso 2dp |
| `ZebraStripe` | 9dp, decorativa (sem contentDescription) | n/a | n/a | n/a | n/a |
| `MalhouBottomNav` | 66dp + filete osso 2dp, barra verde 6dp no ativo | cinza | ripple padrão do sistema | n/a | anel do sistema |
| `SamuButton` | pílula, `samu`, ícone telefone, "SAMU 192" 48dp; tela cheia "Ligar 192" 56dp | `samu` | `samu` 85% | nunca desabilitado | anel osso 2dp |
| `ConservadorBadge` | osso sobre `secondaryContainer`, escudo, "CONSERVADOR" | idem | n/a | n/a | n/a |
| `EffortChips` | 3 FilterChips iguais, 48dp, selecionado osso 2dp + `secondaryContainer`; sem cor semântica | borda `outline` | state layer M3 | 38% | anel M3 |
| `RestTimer` | `primaryContainer`, Barlow 72sp tnum, ações −15 s/+15 s/Pular | idem | state layer | n/a | anel M3 |

Código de cada um: `kotlin/Components.kt`. Nunca escreva "personal", "prescrição" ou "profissional" para a IA e não prometa resultado.

## 7. Pontos em aberto

1. **OFL.txt** das três famílias: baixar do Google Fonts e incluir no app (não estavam na box).
2. Kotlin **não compilado**: o dev deve rodar o build e ajustar imports (por exemplo `androidx.compose.ui.composed`, ícones extended).
3. **Sombra do chanfro/foco**: `focusRing` usa retângulo de borda reto sobre forma chanfrada (o anel é retangular no canto cortado). Aceitar ou refazer com `Path` no `drawBehind`.
4. **Pessoa daltônica**: validar em aparelho (simulador de deuteranopia) a leitura amarelo x SAMU; a regra por luminância (3,28:1) cobre escala de cinza.
5. **Grão em densidades**: conferir o tamanho visual do tile em 2x e 3x; ajustar o `ImageShader` com matriz local de escala se ficar grande.
6. **Faixa zebrada em telas largas** (>720dp): o viewport tem 720 unidades; tablets pedem repetição.
7. **Ícone do app**: segue verde `#1F6B45`, sem mudança.
8. **SAMU nas telas de gate** (data de nascimento, Termos): a regra v1.2 é botão sempre visível; confirmar se também vale na tela de bloqueio de menor (a regra da faixa zebrada já a exclui).
9. **Tema claro**: fora do MVP.
