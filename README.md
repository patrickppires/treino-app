# Malhou

Android app (Kotlin, Jetpack Compose) with a Kotlin Multiplatform `shared` module for the domain and the rules engine. UI copy is pt-BR. The display name lives only in `androidApp/src/main/res/values/strings.xml` (`app_name`). Package: `br.com.malhou`.

```bash
python3 tools/build_content_set.py   # rebuild seed JSON from content-src/*.csv
./gradlew check test assembleDebug
```

The application id is `br.com.malhou`, set only in `app-application-id` in `gradle/libs.versions.toml`. It is permanent after the first Play upload. Debug builds append `.debug` (`br.com.malhou.debug`). Release signing, the Play internal track, and the debug APK artifact are described in `docs/RELEASE.md`.

The bundled content set is `shared/src/commonMain/resources/content_sets/0.1.0.json`. `signature_status` is `placeholder` and every exercise is `rt_review_status = pending` until a licensed trainer signs it. `ContentValidator` is the schema check; `content_set.schema.json` documents the same contract.

There is no backend, account, billing, analytics, or model call in this tree.

Contexto do produto e roadmap (assinatura com IA, inventário de máquinas por academia, mockups): `docs/PRODUCT.md`.
