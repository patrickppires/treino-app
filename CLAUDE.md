# Notas para agentes

- Contexto e roadmap do produto: `docs/PRODUCT.md`. Mockups pendentes: `docs/MOCKUPS.md`.
- Build/test: ver `README.md` (`./gradlew check test assembleDebug`; o CI roda isso em todo push).
- Código em inglês, textos de UI em pt-BR. `CopyGuardTest` barra algumas palavras no código de UI.
- Conteúdo vem de `content-src/*.csv` → `tools/build_content_set.py`.
- Manifesto de mockups: `python3 tools/build_mockup_manifest.py` (rodar depois de mexer nos CSVs).
