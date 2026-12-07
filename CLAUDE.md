# Notas para agentes

- Contexto e roadmap do produto: `docs/PRODUCT.md`. Mockups pendentes: `docs/MOCKUPS.md`.
- Build/test: ver `README.md` (`./gradlew check test assembleDebug`; o CI roda isso em todo push).
- Código em inglês, textos de UI em pt-BR. `CopyGuardTest` barra algumas palavras no código de UI.
- Conteúdo vem de `content-src/*.csv` → `tools/build_content_set.py`.
- Manifesto de mockups: `python3 tools/build_mockup_manifest.py` (rodar depois de mexer nos CSVs).

## Testar localmente (sem gastar CI)
- Android SDK em `/opt/android-sdk` (`local.properties`, fora do git). Sem KVM aqui: nada de emulador.
- Prints das telas (Robolectric + Roborazzi, com barra de status e de gestos simuladas, fonte 1.0 e 1.3):
  `./gradlew :androidApp:testDebugUnitTest -Pshots --tests '*GalleryShotsTest*'` → `androidApp/build/shots/`.
  As telas vêm da `GalleryActivity` (debug); exemplo de treino em `GallerySamples`.
- Fluxo real (banco + navegação de verdade, sem dados de exemplo): `--tests '*RealFlowShotsTest*'` → `androidApp/build/shots/real/`.
- O workflow `Screenshots` do CI (emulador real) é só manual.
