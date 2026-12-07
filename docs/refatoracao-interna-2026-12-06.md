# Refatoração interna — 6 de dezembro de 2026

## Escopo e linha de base

O repositório foi analisado antes das edições: Git, documentação, módulos, catálogo de versões, convenções, testes, navegação, DI e persistência. Não foi encontrado AGENTS.md no projeto ou nos diretórios ancestrais consultados.

Havia alterações locais extensas em navegação, ferramentas PDF, documentos e recursos. Esta rodada editou código somente em `:feature:backup`, `:feature:settings` e `:data:signatures`, que estavam limpos na verificação inicial, além desta documentação. As alterações anteriores não foram descartadas nem incorporadas como trabalho desta rodada.

A linha de base executou 207 testes locais: backup (89), configurações (8), assinaturas (34) e app (76), todos sem falhas. `checkModuleBoundaries` também passou. Quatro previews foram renderizados antes da extração.

## Problemas encontrados e correções

| Área | Problema concreto | Correção |
| --- | --- | --- |
| Backup | Screen reunia coordenação, seis diálogos, conta, operação, histórico, formatação e previews. | Coordenação preservada na Screen; conteúdo separado por responsabilidade. Arquivo principal passou de aproximadamente 1.393 para 308 linhas. |
| Configurações | Route, três seções, componentes, rótulos e previews estavam juntos. | Route em arquivo próprio; três extensões de LazyListScope para seções; componentes locais compartilhados. Screen passou de aproximadamente 1.067 para 157 linhas. |
| Assinaturas | Remoção de fundo combinava coordenação, busca de candidatos, matting e estimativa de iluminação. | Extraídos SignaturePaperBackground, findStrokeCandidates e applyStrokeMatting; ajuste do plano continua privado. |
| Documentação | Arquitetura declarava 22 módulos e omitia billing/premium. | Documentados os 24 módulos reais e as responsabilidades atuais; explicitada a limitação do verificador de fronteiras. |

Nenhuma alteração de funcionalidade ou aparência foi intencionalmente introduzida. Não foram alterados textos, recursos visuais, bibliotecas, parâmetros de processamento, contratos públicos de entrada das telas ou configurações Gradle.

## Organização final e componentes extraídos

Os 24 módulos foram mantidos, além do build incluído `build-logic`. A direção continua `app → feature/data/core`, com domínio independente de Android. A análise estática dos scripts encontrou 109 referências de projeto, incluindo testes, e nenhum ciclo. Não houve alteração de dependência nesta rodada.

- [Backup](../feature/backup/src/main/java/com/joseleandro/scaniqo/ui/backup): `DriveBackupScreen` mantém os sete estados saveable e a coordenação. Foram extraídos `BackupAccountContent`, `BackupAutomaticSettings`, `BackupOperationStatus`, `BackupHistoryContent`, `BackupDialogs` e `BackupPresentation`.
- [Configurações](../feature/settings/src/main/java/com/joseleandro/scaniqo/ui/settings): `SettingsRoute`, `SettingsScreen`, `SettingsHomeContent`, `PersonalizationSettingsContent`, `PdfSettingsContent` e `SettingsLabels`. O pacote `component` contém os componentes compartilhados exclusivamente pelas seções de configurações.
- [Assinaturas](../data/signatures/src/main/java/com/joseleandro/scaniqo/data/signatures): `SignatureBackgroundRemover` coordena as etapas; `SignaturePaperBackground` concentra ruído, iluminação e ajuste de plano. `StrokeCandidates` agrupa os três buffers relacionados sem copiá-los.

As extrações usam private/internal conforme os consumidores. Não foram criados módulos, repositórios, interfaces ou casos de uso artificiais.

## Reutilização e limpeza comprovada

O bloco idêntico de título/resumo de SettingsDestination e SettingsToggle passou a `SettingsDescription`. As diferenças de altura, espaçamento, clique e semântica dos dois componentes foram mantidas.

As definições antigas dos componentes extraídos foram removidas dos arquivos de tela após redirecionar todos os consumidores. Imports excedentes foram removidos por arquivo, incluindo RadioButton em personalização, onde apenas Role.RadioButton era usado. Compilação e inspeções confirmaram as referências.

Os previews e fixtures foram movidos para `src/debug`; não foram apagados. Nenhum recurso, tradução, dependência, schema, migração, workaround ou configuração foi removido por ausência de referência textual.

## Previews

Todos usam ScaniqoTheme, dados demonstrativos e callbacks inertes; nenhum cria ViewModel, consulta banco, inicia anúncios, câmera, cobrança ou Drive.

| Módulo | Configurações existentes preservadas | Novas configurações | Renderizadas depois |
| --- | ---: | ---: | ---: |
| Backup | 16 | 11 | 13 |
| Configurações | 9 | 3 | 5 |

Os 14 novos casos incluem progresso, cancelamento, execução automática, preferências automáticas, controles desabilitados com fonte ampliada, seis diálogos de backup, entitlement desconhecido/ativo e privacidade desabilitada. Os previews existentes incluem conteúdo, vazio, erro, temas, texto longo, larguras e escala de fonte.

Os 39 casos foram compilados como parte do source set debug; 18 configurações foram efetivamente renderizadas. Tela conectada de backup, histórico vazio, personalização e opções PDF produziram PNG e hierarquia semântica idênticos aos respectivos baselines. Isso não comprova todos os estados nem todas as interações.

Um render de backup encontrou classe antiga no cache do IDE; a única repetição passou sem qualquer mudança de código.

## Verificações

- Linha de base: 207 testes locais, sem falhas, e checkModuleBoundaries.
- Assinaturas após extração: 38 testes locais, sem falhas, incluindo quatro testes novos.
- Backup e configurações após extração: 97 testes locais, sem falhas.
- Lint debug dos três módulos: passou sem erros; 16 avisos em arquivos não alterados nesta rodada (EmptySuperCall, PluralsCandidate, ExifInterface e UseKtx).
- Inspeções IDE: nenhum erro encontrado nos arquivos extraídos; algumas inspeções fracas expiraram. Compilação e lint foram executados separadamente.
- Diff: revisão das extrações e git diff --check sem problemas.
- Backup no emulador Pixel 10 Pro / Android 17: sete testes instrumentados passaram (BackupTimelineInteractionTest e DriveAuthorizationFeedbackTest).
- Configurações no mesmo emulador: seis testes instrumentados passaram (AdvancedProcessingSettingsInteractionTest, LanguageSettingsInteractionTest e SettingsRestoreInteractionTest), incluindo restauração de estado.
- Consumidor PDF: dois testes de PdfSignatureTransparencyTest passaram, verificando alpha real no PNG recarregado e nos streams de máscara PDF, incluindo recorte, movimentação, escala e rotação.
- App após as extrações: 76 testes locais passaram, incluindo a composição das dependências; checkModuleBoundaries passou novamente.
- Builds completos: :app:assembleDebug e :app:assembleRelease passaram, incluindo R8, otimização de recursos e lintVitalRelease. Nenhuma verificação foi desativada.
- Total final das suítes selecionadas: 213 testes locais e 13 instrumentados, sem falhas ou testes ignorados.

[SignatureMattingCharacterizationTest](../data/signatures/src/test/java/com/joseleandro/scaniqo/data/signatures/SignatureMattingCharacterizationTest.kt) registra hashes SHA-256 obtidos da implementação original e verificados antes da extração. Protege pixels completos da saída e da entrada modificada, dimensões e coordenadas para tinta sombreada com antialiasing, tinta clara e imagem transparente. Também verifica que o cancelamento propagado conserva a instância original da exceção.

[SettingsRestoreInteractionTest](../feature/settings/src/androidTest/java/com/joseleandro/scaniqo/ui/settings/SettingsRestoreInteractionTest.kt) cobre cancelamento sem alteração, reabertura, restauração do estado do diálogo e confirmação única de RestoreDefaults.

Uma revisão independente comparou os cálculos de assinatura com HEAD: loops, limites, ordem matemática, buffers, mensagens e checkpoints de cancelamento foram preservados. A reconstrução dos blocos extraídos de backup e a comparação das seções de configurações também confirmaram equivalência textual dos corpos.

## Comandos de validação

Executados na raiz com o Gradle Wrapper e as versões já configuradas:

```powershell
.\gradlew.bat :feature:backup:testDebugUnitTest :feature:settings:testDebugUnitTest :data:signatures:testDebugUnitTest :app:testDebugUnitTest checkModuleBoundaries
.\gradlew.bat :data:signatures:testDebugUnitTest --tests '*SignatureMattingCharacterizationTest'
.\gradlew.bat :feature:backup:lintDebug :feature:settings:lintDebug :data:signatures:lintDebug
.\gradlew.bat :data:pdf:testDebugUnitTest --tests '*PdfSignatureTransparencyTest'
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease checkModuleBoundaries
```

As duas execuções `connectedDebugAndroidTest` utilizaram filtros `android.testInstrumentationRunnerArguments.class`: BackupTimelineInteractionTest e DriveAuthorizationFeedbackTest em backup; AdvancedProcessingSettingsInteractionTest, LanguageSettingsInteractionTest e SettingsRestoreInteractionTest em configurações. Os relatórios XML/HTML ficam nos diretórios `build/test-results`, `build/reports` e `build/outputs/androidTest-results` dos respectivos módulos.

A seleção cobre as áreas refatoradas e consumidores pertinentes; não equivale à suíte inteira do repositório.

## Compatibilidade e limites

Nesta rodada, permaneceram inalterados applicationId, provider, banco `scaniqo.db` versão 8, schemas e migrações 1–8, arquivos/chaves/defaults de preferências, formatos serializados, caminhos de arquivos, navegação e DI. O Worker `AutomaticBackupWorker`, trabalho único `automatic_document_backup`, canal `document_backup` e notificação 2401 não foram movidos ou renomeados.

As versões permanecem: Gradle 9.8.2, AGP 9.6.0-alpha08, Kotlin 2.4.21, Compose BOM 2026.09.00, Material 3 1.5.0, Koin 4.2.2, Room 2.8.5, Navigation 3 1.2.0, SDK mínimo 24 e compile/target 37.

Não foram exercitados serviços reais de Drive, compras, anúncios ou câmera, nem atualização de uma instalação real com dados antigos. A compatibilidade persistida foi revisada pelo código e pela ausência de mudanças nos contratos; não é uma garantia universal de ausência de bugs.

Permanecem como investigações futuras:

- ViewModels extensos de editor/backup e processamento PDF; não se ampliou a alteração para áreas complexas ou já modificadas localmente.
- Duplicação da configuração de testes entre app/build.gradle.kts e TestConventions.kt; centralização adiada para não misturar infraestrutura de build nesta rodada.
- Callback onPasswords recebido, mas não utilizado pela SettingsScreen; comportamento preexistente mantido, sem presumir ou implementar um fluxo novo.
- Repositórios SharedPreferences semelhantes têm defaults e tratamento de erros distintos; não foram consolidados.
- O plugin de fronteiras valida direções por aresta; não detecta ciclos por si só.
