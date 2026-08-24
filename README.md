# Ohuhu Converter

Aplicativo comunitário e totalmente offline para consultar códigos Ohuhu Honolulu atuais, códigos antigos e referências direcionais Copic. A interface é compartilhada entre Android e iOS com Compose Multiplatform.

O catálogo `1.0.0` inclui:

- 341 cores Ohuhu com HEX, RGB, CMYK e brilho;
- 1.076 identidades de marcador nos três sistemas;
- 648 referências direcionais entre Copic e Ohuhu;
- 15 sets Ohuhu e 1.408 vínculos entre marcadores e sets.

As referências do PDF mantêm a direção da fonte. O app não cria automaticamente uma equivalência inversa nem inventa swatches para marcadores Copic.

## Estrutura

- `androidApp/`: host Android;
- `iosApp/`: host Xcode/iOS;
- `shared/`: UI, domínio, busca e catálogo compartilhados;
- `catalog/generated/`: JSON canônico e relatório de auditoria;
- `tools/catalog/`: importadores e validações determinísticas;
- `catalog/overrides/`: correções explícitas com justificativa.

O JSON é copiado para os recursos do app pela tarefa `:shared:syncCatalog`. Nenhuma permissão de internet é declarada.

## Gerar o catálogo

Instale a dependência do importador de PDF:

```bash
python3 -m pip install -r requirements-catalog.txt
```

Depois execute:

```bash
python3 -m tools.catalog.generate \
  --xlsx "/caminho/Ohuhu_341_Honolulu_OldAndNewCodes_with_sets.xlsx" \
  --pdf "/caminho/854428952-Copic-Ohuhu-Honolulu-Cross-Reference.pdf" \
  --corrections catalog/overrides/corrections.json \
  --output catalog/generated \
  --catalog-version 1.0.0 \
  --generated-at 2026-08-23T00:00:00Z
```

Valide o pipeline isoladamente com:

```bash
python3 -m unittest discover -s tools/catalog/tests -v
```

## Compilar e testar

O projeto requer JDK 21, Android SDK 36 e Xcode para o target iOS. Se o SDK não estiver configurado globalmente, defina `ANDROID_HOME` apenas no ambiente local.

```bash
./gradlew :shared:allTests :androidApp:assembleDebug
```

Para executar no iOS, abra `iosApp/iosApp.xcodeproj` no Xcode. O APK debug é gerado em `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

## Roadmap

O MVP está concluído. As próximas ideias — incluindo o gerador de paletas, favoritos e melhorias na navegação por sets — estão registradas no [roadmap do projeto](ROADMAP.md).

Projeto não oficial, sem vínculo com Ohuhu ou Copic.
