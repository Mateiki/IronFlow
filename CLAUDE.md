# IronFlow — Contexto do projeto

> Este arquivo é carregado automaticamente pelo Claude Code em toda sessão. Ele é a fonte de verdade sobre
> produto, arquitetura, marca e convenções do IronFlow.
>
> **Regras para manter este arquivo:**
> - Toda decisão nova de arquitetura, produto ou marca entra no [Registro de decisões](#13-registro-de-decisões).
> - Quando uma [questão em aberto](#14-questões-em-aberto) for resolvida, mova-a para o registro.
> - Itens marcados como **(proposta)** foram sugeridos pelo Claude e ainda podem ser revistos. Os demais foram
>   decididos pelo dono do projeto.

---

## 1. Visão do produto

IronFlow é um app **Android, offline e gratuito** que ajuda pessoas a registrar, acompanhar e evoluir seus treinos
de musculação.

**Princípios inegociáveis**

1. **Offline sempre.** O app não usa rede. O manifest **não declara** `android.permission.INTERNET`; se uma
   dependência adicionar essa permissão via manifest merge, remova com `tools:node="remove"`.
2. **Os dados são do usuário e ficam no aparelho.** Sem conta, servidor, analytics ou rastreamento.
3. **Gratuito e sem anúncios.** Nenhum SDK de anúncios ou billing. Doação voluntária é permitida: "Apoiar o IronFlow"
   nos Ajustes mostra uma chave PIX para copiar e um link aberto no navegador, sem liberar nenhum recurso (decisão 54).
4. **Registro rápido no meio do treino.** Poucos toques, uso com uma mão, legível à distância de um braço.
5. **Nunca perder dados.** Como não há backup em servidor, migrações de banco destrutivas são proibidas (ver §5).

**Público:** todos os níveis. A interface é simples por padrão; recursos avançados (ex.: RPE/RIR, ajustes de
progressão) ficam opcionais e escondidos até o usuário ativar.

## 2. Escopo do MVP

| Funcionalidade | Descrição |
|---|---|
| Registro de treino | Sessão com exercícios e séries (repetições, carga, concluída). |
| Rotinas / planos | Plano com vários dias (ex.: A/B/C); cada dia tem exercícios, cada exercício tem um ou mais grupos de séries (séries, repetições, carga opcional, aquecimento) e descanso. |
| Calendário de treinos | O usuário marca no calendário os dias em que treinou e qual dia da divisão fez. É o histórico que alimenta a progressão. |
| Progressão de carga | Opcional (Ajustes). Modos Normal, Intensa e Customizada; sugere +2 reps e, a cada ciclo, carga +10% (ver §6). |
| Timer de descanso | Contagem entre séries, com notificação, funcionando com a tela bloqueada. |
| Biblioteca de exercícios | Lista pré-carregada no app + exercícios personalizados do usuário. |
| Código de compartilhamento | Exporta/importa um plano como um código de texto compacto (ver §7). |

**Fora do MVP (por enquanto):** gráficos de evolução e recordes (PRs), medidas corporais, backup completo com
histórico, Health Connect, Wear OS, iOS. O modelo de dados já deve permitir gráficos e PRs depois sem migração
complicada.

## 3. Stack técnica

| Área | Escolha |
|---|---|
| Plataforma | Só Android (sem KMP) |
| Linguagem | Kotlin 2.x (Kotlin embutido do AGP 9, sem o plugin `kotlin-android`) |
| UI | Jetpack Compose + Material 3 |
| Navegação | Navigation 3 (`NavKey` + `NavDisplay`) |
| Injeção de dependência | Hilt |
| Banco de dados | Room (SQLite) |
| Preferências | DataStore (Preferences): unidade, tema, idioma, ajustes de progressão |
| Assíncrono | Coroutines + Flow |
| Serialização | kotlinx.serialization (chaves de navegação e payload do código de compartilhamento) |
| Processamento de anotações | KSP (nunca kapt) para Room e Hilt |
| Build | Gradle Kotlin DSL + version catalog (`gradle/libs.versions.toml`), JDK 17 |
| SDK | `minSdk 24`, `compileSdk`/`targetSdk 37` |
| Datas | `java.time` (`LocalDate`, `YearMonth`), com core library desugaring para o Android 7.x |

**Regras de dependências**
- Toda dependência nova entra pelo version catalog; nada de versão escrita direto no `build.gradle.kts`.
- Antes de adicionar uma biblioteca, confira se ela não exige rede, Google Play Services ou a permissão INTERNET.
- Nada de fontes ou ícones baixáveis (Downloadable Fonts dependem de rede/Play Services): tudo vai embutido no APK.
- Ícones: importe só os Material Symbols usados, como vector drawables. Não use `material-icons-extended`.
- **Compose BOM fixado em `2026.09.00`** (Compose 1.12): a partir do `2026.11.01` o Compose exige `compileSdk` 37.1,
  que ainda não está instalado. Subir o BOM junto com o `compileSdk`.
- **Room 2.8.x** (pacote `androidx.room`). O Room 3 (`androidx.room3`) já é estável; migrar é trocar pacote e
  artefatos, sem mudar o schema.
- `kotlinx-coroutines-android` é declarado explicitamente para alinhar a versão do app com a do `coroutines-test`
  (versões diferentes quebram os testes instrumentados com `NoSuchMethodError`).
- `kotlinx-serialization-core` também é explícito: o Navigation 3 traz a 1.7.3, mas o `room-testing` (lê os schemas
  JSON no teste de migração) precisa da 1.8.1. O APK de teste usa as versões do app, e com a 1.7.3 o teste quebra
  com `AbstractMethodError`.
- **Core library desugaring** (`desugar_jdk_libs`) liga o `java.time` no `minSdk 24`. Use `java.time` para datas;
  nunca `java.util.Calendar`/`Date`.
- **Arrastar para reordenar:** `sh.calvin.reorderable` (Compose puro, sem rede). O detector de gesto dela guarda os
  callbacks do primeiro toque e não os atualiza: um `onDragStopped` que lê estado precisa ler por
  `rememberUpdatedState`, ou salva uma ordem velha (ver `DayList` em `RoutineEditorScreen.kt`). O `onSettle` do
  `ReorderableColumn` não tem esse problema, porque o estado é recriado quando a lista muda.

## 4. Arquitetura

### Camadas

```
UI (Compose)  →  ViewModel  →  Domínio (Kotlin puro)  →  Dados (Repository → Room / DataStore)
```

- **UI:** cada tela tem um composable *stateful* (recebe o ViewModel) e uma sobrecarga *stateless* que recebe
  `UiState` + callbacks. Previews e testes de UI usam a versão stateless (ex.: `RoutinesScreen`).
- **ViewModel:** expõe `StateFlow<XUiState>` via `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), …)`.
  Eventos da UI são funções públicas. Nunca guarda `Context` nem referências a Views.
- **Domínio:** regras de negócio em Kotlin puro, sem imports `android.*`: progressão, codec do código de
  compartilhamento, conversão de unidades. Tudo testável na JVM.
- **Dados:** repositórios são `interface` + implementação (`DefaultXRepository`). Leituras retornam `Flow`, escritas
  são `suspend`. Entidades Room **nunca** saem da camada de dados: o repositório converte Entity ↔ modelo de domínio.
- **Dispatchers** são injetados (qualificadores `@IoDispatcher`, `@DefaultDispatcher`) para permitir testes.
  Trabalho que não pertence a uma tela (ex.: seed do catálogo) roda no `@ApplicationScope`.
- **Texto digitado** (ex.: busca) fica num estado local da UI (`rememberSaveable`) e é repassado ao ViewModel; ligar o
  `TextField` direto a um `StateFlow` causa atraso e perda de caracteres.
- **Assisted injection** para ViewModels que recebem o ID da tela:
  `hiltViewModel<XViewModel, XViewModel.Factory> { it.create(id) }` (ex.: `RoutineEditorViewModel`).

### Navegação (Navigation 3)

- Cada destino é um `@Serializable data object`/`data class` que implementa `NavKey`, em `navigation/`.
- Argumentos de navegação levam só IDs, nunca objetos inteiros.
- O `NavDisplay` deve usar `rememberSaveableStateHolderNavEntryDecorator()` e
  `rememberViewModelStoreNavEntryDecorator()`, para que cada entrada da pilha tenha seu próprio ViewModel.
- Barra inferior com três abas: **Divisões**, **Exercícios** e **Ajustes** (`navigation/IronFlowApp.kt`). Divisões
  fica sempre na base da pilha e no máximo uma outra aba por cima; a barra some nas telas internas.
- **Terminologia:** na interface o plano de treino se chama **Divisão** (pt) / **Split** (en); no código, banco e
  pacotes continua `routine` (`RoutineEditorScreen`, tabela `routine`). Não renomeie identificadores por causa disso.
- Editor da divisão: os dias são uma lista expansível (não abas). Tocar em qualquer parte da label do dia abre ou
  fecha, e a seta (^/v) só indica o estado. O primeiro dia abre por padrão e dias novos já abrem. "Adicionar dia"
  é o FAB; "Adicionar exercício" fica dentro de cada dia aberto.
- O que altera a divisão fica no menu ⋮ do topo: "Renomear divisão", "Editar dias" e, separado e em vermelho,
  "Excluir divisão". Renomear e excluir um dia, e a lixeira de cada exercício (com confirmação), só aparecem no
  modo "Editar dias", que termina em "Concluir" ou no voltar (seta ou gesto: o primeiro voltar sai da edição, não
  da tela). O modo é estado da tela (`rememberSaveable`), não do ViewModel.
- Escolher um exercício para a rotina reaproveita a biblioteca (`ExercisePickerKey(dayId)` →
  `ExercisesMode.Picker`): a tela grava a inclusão e volta, sem passar resultado pela navegação.
- Importar código (`ImportCodeKey`) abre por cima de Divisões. Texto recebido de outro app (§7) entra pelo
  `SharedTextInbox`, nunca como argumento de navegação; ao importar, a tela sai da pilha e abre o editor da divisão
  nova.

### Estrutura de pacotes (módulo único `:app`)

```
com.example.ironflow/            ← trocar antes de publicar (ver §14)
├── IronFlowApplication.kt       @HiltAndroidApp; dispara o AppInitializer (seed do catálogo)
├── MainActivity.kt              @AndroidEntryPoint; aplica o tema escolhido nos ajustes
├── navigation/                  NavKeys, NavDisplay e barra inferior (IronFlowApp)
├── core/
│   ├── data/                    repositórios (interface + DefaultX) e ExerciseNameResolver
│   ├── database/                IronFlowDatabase, DAOs, entities, migrations, seed (catálogo)
│   ├── datastore/               preferências do usuário
│   ├── model/                   modelos de domínio (data classes puras)
│   ├── designsystem/            tema, cores, tipografia, componentes reutilizáveis
│   ├── di/                      módulos Hilt
│   ├── ui/                      rótulos de enums e formatação de carga/alvo para Compose
│   └── util/                    unidades, formatação de números, normalização de busca
├── domain/
│   ├── progression/             progressão de carga (LoadProgression: Normal/Intensa)
│   └── sharecode/               codificação/decodificação do código de compartilhamento
└── feature/
    ├── calendar/                calendário de treinos realizados
    ├── workout/                 sessão em andamento (registro de séries)
    ├── routines/                criar e editar planos e dias; sugestão de progressão em cada dia
    ├── exercises/               biblioteca, exercícios personalizados e escolha para a rotina
    ├── history/                 sessões passadas
    ├── timer/                   timer de descanso
    ├── share/                   telas de exportar/importar código
    └── settings/                unidade, tema, idioma, progressão de carga e a tela de ajuda dela
```

Cada `feature/x/` contém `XScreen.kt`, `XViewModel.kt` e `XUiState.kt`. Se o projeto crescer a ponto de o build
ficar lento ou as fronteiras se misturarem, as pastas `core/*` e `feature/*` viram módulos Gradle.

## 5. Modelo de dados

### Entidades Room (schema 3, implementado)

As tabelas de sessão e séries existem desde o schema 1 (`app/schemas/`). O schema 2 acrescentou as colunas de
progressão em `routine_day`; o schema 3 tirou o alvo de `routine_exercise` e criou `routine_set_group`.
`session_exercise` e `set_entry` ainda não têm DAO.

| Tabela | Campos principais |
|---|---|
| `exercise` | `id`, `builtin_key` (nulo se personalizado), `name` (só para personalizados), `muscle_group`, `equipment`, `is_archived` |
| `routine` | `id`, `name`, `created_at`, `updated_at` |
| `routine_day` | `id`, `routine_id`, `name` (ex.: "A"), `position`, `progression_rep_steps`, `progression_baseline` (schema 2) |
| `routine_exercise` | `id`, `day_id`, `exercise_id`, `position`, `rest_seconds` (nulo) |
| `routine_set_group` | `id`, `routine_exercise_id`, `position`, `sets`, `reps_min`, `reps_max`, `weight_g` (nulo), `is_warmup` (schema 3) |
| `workout_session` | `id`, `routine_day_id` (nulo para treino livre), `started_at`, `finished_at`. Hoje guarda os treinos marcados no Calendário |
| `session_exercise` | `id`, `session_id`, `exercise_id`, `routine_exercise_id` (nulo), `position` |
| `set_entry` | `id`, `session_exercise_id`, `position`, `reps`, `weight_g`, `is_completed`, `type` (normal/aquecimento), `rpe` (nulo) |

### Regras

- **Carga é armazenada em gramas, como inteiro** (`weight_g`). A conversão para kg ou lb acontece só na exibição e
  na entrada de dados, arredondando para o incremento da unidade. (proposta)
- **Datas** são armazenadas como epoch millis (UTC) e formatadas no fuso local na UI.
- **Alvo do exercício = grupos de séries.** Um exercício da rotina tem de 1 a 10 grupos em ordem, cada um com
  séries, faixa de reps (mín. = máx. para número fixo), carga opcional e a marca de aquecimento. Ex.: supino com
  1 × 12 · 30 kg de aquecimento e 3 × 8 · 60 kg. O descanso continua por exercício. Salvar um alvo troca todos os
  grupos do exercício (`RoutineDao.replaceTarget`); remover o exercício apaga os grupos em cascata. No domínio:
  `ExerciseTarget(groups, restSeconds)` e `SetGroup`.
- **Treino realizado (Calendário):** uma linha em `workout_session` com `started_at` = `finished_at` = meio-dia
  local da data (`WorkoutDates`). O meio-dia mantém a data certa mesmo se o fuso mudar algumas horas. Não há
  registro em datas futuras. Vários treinos no mesmo dia são permitidos.
- **Exercícios pré-carregados** ficam num catálogo em Kotlin (`core/database/seed/BuiltinExercises.kt`, 52
  exercícios), com chave estável, ID numérico estável para o código de compartilhamento e nome via string resource
  (`R.string.exercise_…`, em `strings_exercises.xml`). O banco guarda só a `builtin_key`; o `ExerciseNameResolver`
  resolve o nome traduzido pelo catálogo (os ViewModels usam o nome para busca e ordenação). Chaves e IDs **nunca**
  são renomeados nem reutilizados; exercício novo entra no fim da lista com o próximo ID.
- O seed dos exercícios pré-carregados é um *upsert* por `builtin_key` que roda na abertura do app quando
  `BuiltinExercises.VERSION` muda (a versão gravada fica no DataStore). Ele nunca apaga nem altera dados do usuário,
  nem desfaz o arquivamento.
- Exercícios usados em histórico não são apagados, só arquivados (`is_archived`). Na UI, só os personalizados podem
  ser editados ou arquivados; arquivar tira o exercício da biblioteca, mas rotinas que já o usam não mudam.
- `muscle_group`, `equipment` e `set_entry.type` guardam o **nome da constante** do enum (`MuscleGroup`,
  `Equipment`, `SetType`): nunca renomeie nem remova constantes. Valor desconhecido vira `OTHER` na leitura.
- `routine.updated_at` é atualizado em toda mudança da rotina (dias, exercícios, alvos); a lista mostra as rotinas
  mais recentes primeiro.
- Apagar rotina ou dia apaga em cascata dias e exercícios da rotina; sessões passadas ficam (`routine_day_id` vira
  nulo).
- **Histórico de treinos fica só no aparelho** e não entra no código de compartilhamento.
- **Sugestões de progressão não são persistidas**: são recalculadas a partir do histórico. Só o ponto do ciclo
  fica salvo em `routine_day`: `progression_rep_steps` (aumentos de reps já aplicados no ciclo) e
  `progression_baseline` (quantos treinos do dia existiam no último passo aplicado ou pulado). Treinos do passo =
  total de treinos do dia − baseline.

### Migrações

- `exportSchema = true`, com os schemas em `app/schemas/` versionados no git.
- Toda mudança de schema exige uma `Migration` explícita (em `core/database/Migrations.kt`, registrada em
  `Migrations.ALL`) e um teste com `MigrationTestHelper` (`MigrationTest`).
- **Proibido** `fallbackToDestructiveMigration()` em qualquer variante, inclusive debug.
- **1 → 2:** `ALTER TABLE routine_day ADD COLUMN progression_rep_steps/progression_baseline INTEGER NOT NULL
  DEFAULT 0`. Nenhum dado muda.
- **2 → 3:** cria `routine_set_group` e copia o alvo de cada exercício como o primeiro grupo (sem aquecimento).
  `routine_exercise` é recriada sem as colunas `target_*` (o SQLite do `minSdk 24` não tem `DROP COLUMN`): cria
  `_new_routine_exercise`, copia, apaga a antiga e renomeia, como as AutoMigrations do Room. Funciona porque o Room
  só liga `foreign_keys` no `onOpen`, depois das migrações; a migração termina com `PRAGMA foreign_key_check`.

## 6. Progressão de carga

Regras do dono (2026-12-12, ajustadas em 2026-12-13). Lógica pura em `domain/progression/LoadProgression.kt`;
substitui a progressão dupla da decisão 16.

- **Liga/desliga nos Ajustes** (desligada por padrão), com um "?" que abre a tela de ajuda (`ProgressionHelpScreen`).
  Ligada, o usuário escolhe o modo; cada modo é um `ProgressionPlan(workoutsPerStep, repStepsPerCycle)`:
  - **Normal:** um passo a cada **3** treinos realizados do mesmo dia; **2** aumentos de reps por ciclo.
  - **Intensa:** um passo a cada **2** treinos; **2** aumentos de reps por ciclo.
  - **Customizada:** o usuário escolhe os dois números nos Ajustes: "Treinos por aumento de reps" (1–12) e
    "Aumentos de reps até a carga" (1–6). Começa igual à Normal.
- **Contagem por dia da divisão** (Treino A conta só os treinos de A), a partir dos treinos marcados no Calendário.
- **Ciclo:** `repStepsPerCycle` passos de repetições, depois 1 de carga, e recomeça. Tabela do dono para a Normal
  (3 × 6 com 10 kg): treinos 1–3: 6 reps · 10 kg; 4–6: 8 · 10; 7–9: 10 · 10; 10–12: 6 · 11. Intensa: 1–2, 3–4,
  5–6 e 7–8 com os mesmos números.
  - Passo de reps: as reps de **todos os grupos de trabalho do dia** sobem 2 (mín. e máx.; 6 → 8, 8–12 → 10–14),
    até 100.
  - Passo de carga: as reps **voltam ao início do ciclo** (descem 2 × os aumentos feitos: 10 → 6) e a carga sobe
    **10%**. A carga sugerida (+10%, arredondada ao grama) vem num diálogo, um campo por grupo de trabalho, para o
    usuário trocar pelo peso que existe (22 kg → 24,2 kg sugeridos → ele põe 24 kg). Campo vazio deixa o grupo sem
    carga.
  - **Grupos de aquecimento nunca mudam** e não aparecem no diálogo de carga.
- **Sugestão + Aplicar:** quando um dia completa os treinos do passo, aparece um aviso em âmbar no dia
  ("Progressão: +2 reps" / "Progressão: carga +10%") com **Aplicar** e **Pular**. A divisão só muda em Aplicar.
  **Pular** recomeça a contagem e mantém o ponto do ciclo (o mesmo passo volta depois).
- O cabeçalho do dia mostra "N/3 treinos" (âmbar quando o passo está pronto). Dia sem exercícios não mostra aviso.
- **Ligar a progressão recomeça a contagem de todos os dias do zero** (baseline = treinos já registrados); desligar,
  trocar de modo e mudar os números da Customizada não mexem na contagem nem no ponto do ciclo.
- Remover um treino do Calendário diminui a contagem do dia. Se o dia fica com menos treinos que o baseline, o
  baseline desce junto (`WorkoutDao.deleteSession`), para os próximos treinos voltarem a contar.
- A tela de ajuda orienta montar a divisão para que **o mesmo dia seja feito 2× por semana** (mais hipertrofia e a
  contagem no ritmo certo) e mostra as tabelas da Normal e da Intensa no formato Treinos · Reps · Carga, calculadas
  pelo próprio `LoadProgression`.

### Repetições mínimas e máximas

Ajuste "Repetições mínimas e máximas" (DataStore `rep_range_enabled`, **desligado por padrão**). Desligado, cada
grupo mostra e edita um número fixo de repetições ("3 × 8"; o editor grava mín. = máx.). Ligado, mostra e edita a
faixa ("3 × 8–12"). Um grupo com faixa gravada mantém a faixa enquanto o ajuste está desligado, até o usuário mexer
nas reps dele.

## 7. Código de compartilhamento de treino

Permite enviar um plano completo como texto (por WhatsApp, por exemplo) e importá-lo em outro aparelho.

**Requisitos (decididos)**
- Formato **compacto e opaco** (não legível por humanos).
- Carrega o plano inteiro: vários dias (A/B/C), exercícios e os grupos de séries de cada um (séries, faixa de
  repetições, **carga** e aquecimento).
- Carrega **exercícios personalizados** (com o nome), já que eles não existem no outro aparelho.
- Não carrega descanso entre séries, histórico nem dados de progressão: a contagem de treinos de cada dia e o passo
  do ciclo (`DayProgression`) ficam com quem enviou, e o modo de progressão é preferência de cada aparelho. A cópia
  importada começa do zero.
- **Só código, sem link nem página web.** Nada passa por servidor; o texto viaja pelo app de mensagens do usuário.

**Formato (implementado, versão 1)**
```
IF1-<payload>
```
- `IF` identifica o app e `1` é a versão do formato.
- `payload` = Base64URL sem padding de ( Deflate( ProtoBuf(plano) ) + CRC-32 ), usando
  `kotlinx-serialization-protobuf`. Deflate cru (`nowrap`, compressão máxima); o CRC-32 é dos bytes comprimidos, em
  4 bytes big-endian. Uma divisão de 2 dias e 5 exercícios dá ~110 caracteres.
- O wire format fica em `domain/sharecode/ShareCodeWire.kt` (`PlanV1`, `DayV1`, `DayExerciseV1`, `SetGroupV1`,
  `CustomExerciseV1`). **Números de campo e IDs de enum nunca mudam nem são reutilizados**; campo novo entra com
  número novo e valor padrão (o decodificador ignora campos que não conhece). Grupo muscular e equipamento viajam
  como IDs fixos (`wireId()`); um ID desconhecido vira `OTHER`.
- Exercícios pré-carregados são referenciados pelo ID numérico estável (`BuiltinExercise.shareId`); personalizados
  vão numa lista à parte, uma vez cada, com nome em UTF-8, grupo muscular e equipamento, e os dias apontam para eles
  pelo índice (base 1).
- O código é achado dentro de qualquer texto (a mensagem inteira serve): `IF<versão>-<base64url>`, sem letra ou
  dígito colado antes. Versão maior que a suportada → "atualize o app"; qualquer outra falha → "código inválido".
- Limites contra códigos malformados: 64 mil caracteres, 256 KiB descomprimidos, 100 dias, 200 exercícios por dia,
  1.000 personalizados, nomes de até 500 caracteres, 1 a 10 grupos por exercício, carga até `Weight.MAX_GRAMS`.
- **Compatibilidade para sempre:** códigos compartilhados vivem indefinidamente em conversas. O decodificador
  precisa aceitar todas as versões já publicadas. Cada versão tem códigos de exemplo fixos nos testes
  (`ShareCodeCodecTest.decode_v1SampleCode_staysReadable`), que precisam continuar decodificando: nunca altere um
  código fixo.
- Código inválido ou corrompido (CRC não bate) mostra um erro claro; nunca derruba o app (`decode` não lança).

**Importação**
- **Sempre cria uma divisão nova**, nunca sobrescreve uma existente; importar duas vezes cria duas.
- Pré-carregado: ID → `builtin_key` pelo catálogo. Se o ID não existe nesta versão do app, a importação é recusada
  ("atualize o app") e nada é gravado.
- Personalizado: associado a um personalizado ativo com o mesmo nome, ignorando acentos e maiúsculas (o mais antigo,
  se houver mais de um); se não houver, é criado uma vez, mesmo que apareça em vários dias.
- Descanso fica nulo (padrão do app) e a progressão de cada dia começa em 0/0. Tudo numa transação.
- A tela mostra uma prévia (nome, dias, exercícios com o alvo, personalizados que entram na biblioteca) antes de
  importar e, ao importar, abre o editor da divisão nova.

**Onde fica na interface**
- Exportar: menu ⋮ do editor da divisão → "Compartilhar". O diálogo mostra o código, "Copiar código" e "Enviar"
  (folha de compartilhamento do Android, com uma mensagem que explica como importar).
- Importar: menu ⋮ da tela Divisões → "Importar código" (também no estado vazio). Campo para colar, botão "Colar"
  e "Importar divisão" na metade inferior.
- Receber: o IronFlow aparece em "Compartilhar" para texto (`ACTION_SEND`, `text/plain`). A `MainActivity` põe o
  texto no `SharedTextInbox` (`@ActivityRetainedScoped`) e abre a importação; o texto não vai na chave de navegação.

## 8. Guia de marca

### Personalidade: técnica e analítica

IronFlow é um instrumento de precisão para o treino. Números em primeiro lugar, linguagem objetiva, zero exagero.

### Tom de voz

- Direto e preciso. Frases curtas. Trata o usuário por "você".
- Números são protagonistas: "Próxima série: 62,5 kg × 8".
- Sem gírias motivacionais, sem excesso de exclamações, sem emojis na interface.
- Explica o porquê das sugestões: "Carga +2,5 kg: você completou 3 × 12 na última sessão."
- Mensagens de erro dizem o que aconteceu e o que fazer: "Código inválido. Confira se ele foi copiado inteiro."

| Evite | Prefira |
|---|---|
| "Bora esmagar esse treino!!! 💪" | "Treino A · 6 exercícios · ~55 min" |
| "Ops, algo deu errado :(" | "Não foi possível importar: o código está incompleto." |
| "Parabéns, campeão!" | "Novo recorde: supino reto, 80 kg × 5." |

### Paleta (proposta)

Base grafite neutra, um destaque frio de precisão ("Flow") e âmbar para sugestões e destaques de dados.

| Papel (Material 3) | Claro | Escuro | Uso |
|---|---|---|---|
| `primary` | `#0E7C86` | `#5FD4DC` | Ações principais, série concluída, elementos ativos |
| `tertiary` | `#9A5B00` | `#FFB95C` | Sugestões de progressão, recordes, destaques de dados |
| `background` / `surface` ("chassi") | `#ECF0F1` | `#0E1214` | Fundo das telas: névoa fria / grafite |
| Painel (`IronFlowTheme.surfaces.card`) | `#FFFFFF` | `#151C1F` | Cartões, com borda de 1 dp (`#D9E1E4` / `#243034`) |
| `error` | padrão M3 | padrão M3 | Erros e ações destrutivas |

- Os primários foram escolhidos para contraste AA (≥ 4,5:1) sobre o fundo de cada tema.
- O esquema completo (containers, `on*`, superfícies) está em `core/designsystem/theme/Color.kt`, derivado à mão
  dessas cores. Pendente: regenerar no Material Theme Builder e conferir o contraste dos containers.
- **Cor dinâmica (Material You) desligada**, para preservar a identidade.
- **Painéis claros sobre o chassi:** conteúdo vai em `IronFlowCard` (claro, borda fina, sem sombra), nunca no
  `Card` padrão, que pinta cinza sobre cinza. No tema claro os `surfaceContainer*` ficam mais claros que o fundo,
  para diálogos e menus também parecerem painéis.
- **Teal sólido = ativo.** Ação principal da tela (`PrimaryActionButton`), aba selecionada, filtro e opção
  escolhida usam `primary` cheio com texto `onPrimary`, nunca o container pastel do Material.
- **Cartão mostra o treino, não ferramentas.** Ações de edição (renomear, excluir) ficam escondidas até o usuário
  pedir (menu ⋮ → modo de edição); fora dele, o cabeçalho do dia tem só nome, contagem, seta e alça. Quando
  aparecem, os ícones ficam em `onSurfaceVariant` e o de excluir em `error`.
- Cantos mais retos que o padrão: 4/6/10/14/24 dp (`IronFlowShapes`).

### Tipografia

- Fonte do sistema, sem fontes externas: **Roboto Condensed** (`sans-serif-condensed`, que já vem no Android) em
  `display*`, `headline*`, `titleLarge` (bold) e `titleMedium` (semibold); **Roboto** no texto corrido e nos
  rótulos. Títulos de tela, nomes de divisão, de dia e de exercício são condensados.
- **Números sempre com algarismos tabulares** (`fontFeatureSettings = "tnum"`), para cargas e repetições alinharem
  em tabelas e o timer não "tremer".
- **Números em destaque nas frases de resumo:** `MetricsText` desenha "3 dias   15 exercícios" com o número na
  fonte condensada e o rótulo discreto.
- O timer de descanso e a carga da série atual usam tamanhos grandes (display), legíveis de longe.

### Tema

- Segue o tema do sistema (claro/escuro), com opção de forçar nas configurações.
- `themes.xml` precisa de uma variante `values-night` para evitar flash branco na abertura em modo escuro.

### Princípios de layout para uso na academia

- Alvos de toque ≥ 48 dp; ações da sessão em andamento (concluir série, iniciar descanso) ≥ 56 dp.
- Ações principais na metade inferior da tela, alcançáveis com o polegar.
- Entrada numérica com teclado numérico e botões de +/−; evite digitação de texto durante o treino.
- Opção de manter a tela ligada durante uma sessão ativa.
- **Reordenar é segurar e arrastar**, sem setas. Dias e exercícios têm a mesma alça de duas linhas à direita,
  na mesma coluna, que arrasta na hora; segurar o nome do item também arrasta. Alça e "segurar" ficam em áreas
  separadas: no mesmo lugar, os dois gestos disparam juntos e se cancelam. O item levantado ganha sombra e borda
  teal, com vibração ao pegar, a cada troca de lugar e ao soltar. Um dia arrastado recolhe os exercícios, para
  só o cabeçalho viajar. A ordem vai para o banco só ao soltar. Para leitor de tela, o mesmo item oferece as
  ações "Mover para cima/baixo".

### Logo

Uma barra clássica vista de frente, simétrica (escolhida pelo dono). De cada lado: anilha grande em teal na ponta,
anilha menor em âmbar e a trava. Barra e travas são cinza-aço. No ícone, o desenho ocupa x 22–86 e y 35–73 da
grade de 108 e cabe no círculo seguro de 66 dp.

- Ícone do app: adaptativo (`mipmap-anydpi-v26`) com fundo grafite `#11171A`, marca em `ic_launcher_foreground.xml`
  e camada monocromática para ícones temáticos (Android 13+). No Android 7.x (sem ícone adaptativo) vale o vetor
  em `mipmap-anydpi/`. Não há mais bitmaps de ícone.
- Dentro do app, a marca é desenhada por `IronFlowMark` com as cores do tema (estado vazio de Divisões, rodapé
  de Ajustes). Mudou o desenho? Mude nos dois lugares.

## 9. Idiomas, unidades e formatos

- **Idiomas:** português (Brasil) e inglês. Nenhum texto escrito direto em composables: tudo em `strings.xml`
  (o lint não pega strings fixas em Compose, então exige disciplina).
- **Pastas de recurso (proposta):** `values/` em inglês (fallback para qualquer outro idioma) e `values-pt/` em
  português. Seletor de idioma por app (Android 13+) via `generateLocaleConfig`.
- **Unidades:** kg e lb, configurável. Padrão pela região do aparelho (EUA → lb, demais → kg).
- **Números e datas** formatados pelo locale ("62,5 kg" em pt-BR, "62.5 kg" em inglês). Em composables, use
  `currentLocale()` (`core/ui`), que lê `LocalLocale`; `Locale.getDefault()` não acompanha a troca de idioma e o lint
  barra. Entre número e unidade use espaço inseparável (` `) nos strings.
- **Plural com zero:** a regra de plural do português trata 0 como singular ("0 exercício"). Para contagens que podem
  ser zero, use um texto próprio (ex.: `routine_exercises_none`, "Nenhum exercício").
- Código, identificadores e nomes de arquivos em inglês; documentação do projeto em português.

## 10. Testes e qualidade

| O quê | Como | Obrigatório |
|---|---|---|
| Domínio (progressão, codec, unidades) | Testes unitários JVM | Sim |
| Codec do código de compartilhamento | Ida e volta + códigos de exemplo fixos por versão | Sim |
| ViewModels | Testes unitários com repositórios fake e `Dispatchers.setMain` | Sim |
| DAOs e migrações Room | Testes instrumentados com banco em memória e `MigrationTestHelper` | Sim |
| Fluxos críticos de UI | Testes Compose (registrar série, importar código) | Recomendado |

**Comandos** (no Windows use `.\gradlew.bat`):
```
./gradlew testDebugUnitTest          # testes unitários
./gradlew lintDebug                  # lint
./gradlew connectedDebugAndroidTest  # testes instrumentados (precisa de emulador/aparelho)
./gradlew assembleDebug              # APK de debug
```

- Testes de ViewModel: crie o ViewModel **depois** do `MainDispatcherRule` (ex.: `by lazy`). Criado antes, o
  `viewModelScope` cai no `Dispatchers.Default` e os testes ficam instáveis.
- Fakes compartilhados ficam em `app/src/test/.../testing/` (`FakeRoutineRepository`, `FakeExerciseRepository`…).
- O CI roda build, testes unitários e lint; os testes instrumentados rodam só localmente (emulador `Small_Phone`).
- `connectedDebugAndroidTest` desinstala o app no fim e apaga os dados do dono no emulador: faça a cópia antes e
  restaure depois (`docs/new-machine-setup.md` §4).
- Configurar outra máquina e ver o trabalho em andamento: `docs/new-machine-setup.md`.

## 11. Convenções de código

- Nomes: `XScreen`, `XViewModel`, `XUiState`, `XRepository` / `DefaultXRepository`, `XDao`, `XEntity`.
- `UiState` como `sealed interface` (Loading / Success / Error) ou `data class` imutável.
- Composables recebem `modifier: Modifier = Modifier` como primeiro parâmetro opcional.
- Toda tela stateless tem `@Preview` em tema claro e escuro.
- Indentação de 2 espaços.
- Sem `!!` em código de produção; trate nulos explicitamente.

## 12. Estado atual e pendências conhecidas

**Pronto (2026-12-07)**
- Fundação: Hilt, Room (schema 1 completo), DataStore, tema da marca (claro/escuro), tipografia tabular, ícones
  embutidos, pt-BR + inglês com seletor de idioma por app, CI (build, testes unitários e lint).
- **Biblioteca de exercícios:** 52 pré-carregados, busca sem acento, filtro por grupo muscular, exercícios
  personalizados (criar, editar, arquivar).
- **Divisões de treino** (`routine` no código): lista, criação, renomear/excluir, dias em lista expansível
  (adicionar, renomear, excluir), exercícios por dia com alvo (séries, faixa de repetições, carga opcional,
  descanso). Dias e exercícios mudam de ordem ao segurar e arrastar.
- **Ajustes:** unidade (kg/lb) e tema (sistema/claro/escuro) em botões segmentados, atalho para o idioma do app
  (Android 13+) e rodapé com a marca, a versão e o aviso de que os dados ficam no aparelho.
- **Identidade visual (2026-12-09):** ícone e marca próprios, Roboto Condensed nos títulos, painéis claros sobre o
  fundo "chassi", teal sólido para o que está ativo (§8).
- **Calendário e progressão de carga (2026-12-12):** aba Calendário (marcar o dia da divisão feito em cada data,
  remover com confirmação) e progressão Normal/Intensa com aviso Aplicar/Pular em cada dia e tela de ajuda (§6).
  Schema 2 com migração testada.
- **Grupos de séries e progressão ajustada (2026-12-13):** cada exercício tem grupos de séries (aquecimento +
  séries de trabalho com reps e carga próprias), schema 3 com migração testada. Normal passa a 3 treinos por passo e
  2 aumentos por ciclo, com as reps voltando ao início no passo de carga; modo Customizada; ajuste "Repetições
  mínimas e máximas"; tela de ajuda com as tabelas da Normal e da Intensa.
- **Código de compartilhamento (2026-12-17):** "Compartilhar" no editor da divisão (copiar ou enviar) e "Importar
  código" na tela Divisões, com prévia antes de importar; o app aparece em "Compartilhar" para texto e acha o código
  dentro da mensagem. Formato `IF1-` com código de exemplo fixo nos testes (§7).
- **Apoiar o IronFlow (2026-12-18):** item discreto no fim dos Ajustes, com chave PIX para copiar e link de doação.
  Chave aleatória e página do Ko-fi (`ko-fi.com/ironflow`) preenchidas em `DonationConfig`
  (`feature/settings/Donation.kt`, 2026-12-23); vazio esconde a opção.

**Próximas funcionalidades do MVP**
1. Registro de treino com séries (sessão a partir de um dia da rotina ou livre; DAOs de `session_exercise` e
   `set_entry`). O treino marcado no Calendário vira a forma rápida desse registro.
2. Timer de descanso (depende da decisão em §14).

**Pendências**
- [ ] O caminho do projeto contém "Área" (não-ASCII) e está no OneDrive. O AGP recusa o build local. Mover para algo
      como `C:\dev\IronFlow`.
- [ ] `applicationId`/`namespace` `com.example.ironflow` (a Play Store recusa `com.example`).
- [ ] Regenerar o esquema de cores no Material Theme Builder (§8).

Resolvidos na fundação: AGP 9.5.3 + Gradle 9.6.0, `gradlew` executável, testes quebrados do template (removidos),
`windowSoftInputMode` no `<activity>`, regras de backup referenciadas, `proguard-rules.pro`, `.gitignore` e
`.gitattributes`, dependências atualizadas (exceto o Compose BOM, ver §3).

## 13. Registro de decisões

| # | Data | Decisão | Motivo | Origem |
|---|---|---|---|---|
| 1 | 2026-12-06 | App 100% offline, sem permissão INTERNET | Proposta central do produto | Dono |
| 2 | 2026-12-06 | Gratuito, sem anúncios | Anúncios exigiriam rede | Dono |
| 3 | 2026-12-06 | Só Android | Simplicidade; stack Jetpack completa | Dono |
| 4 | 2026-12-06 | Room para persistência | Consultas relacionais de histórico, migrações, Flow | Dono |
| 5 | 2026-12-06 | Hilt para DI | Padrão oficial, checagem em compilação | Dono |
| 6 | 2026-12-06 | Módulo único com pacotes por feature | Começar rápido; extrair módulos depois | Dono |
| 7 | 2026-12-06 | MVP: registro, rotinas, progressão automática, timer | Núcleo do valor do app | Dono |
| 8 | 2026-12-06 | Biblioteca pré-carregada + exercícios personalizados | Boa primeira experiência sem limitar o usuário | Dono |
| 9 | 2026-12-06 | Histórico só no aparelho; não exportado | Simplicidade e privacidade | Dono |
| 10 | 2026-12-06 | Código de compartilhamento compacto/opaco com carga, vários dias e exercícios personalizados | Compartilhar planos sem servidor | Dono |
| 11 | 2026-12-06 | pt-BR + inglês | Público brasileiro + alcance na Play Store | Dono |
| 12 | 2026-12-06 | Público: todos os níveis, avançado opcional | Não afastar iniciantes nem avançados | Dono |
| 13 | 2026-12-06 | Marca técnica e analítica | Posicionamento do produto | Dono |
| 14 | 2026-12-06 | Tema segue o sistema | Padrão do Android | Dono |
| 15 | 2026-12-06 | Carga em gramas (inteiro) no banco | Evita erro de ponto flutuante; kg/lb só na exibição | Proposta |
| 16 | 2026-12-06 | Progressão dupla como algoritmo inicial | Simples, conhecido, explicável ao usuário | Proposta |
| 17 | 2026-12-06 | Código: `IF1-` + Base64URL(Deflate(ProtoBuf) + CRC-32) | Compacto, versionado, detecta corrupção | Proposta |
| 18 | 2026-12-06 | Paleta grafite + teal + âmbar; sem cor dinâmica | Coerente com a marca técnica | Proposta |
| 19 | 2026-12-07 | Room 2.8 em vez do Room 3 | Room 3 é recente; migrar depois é só trocar o pacote | Proposta |
| 20 | 2026-12-07 | Compose BOM fixado em 2026.09.00 | BOMs mais novos exigem `compileSdk` 37.1 | Proposta |
| 21 | 2026-12-07 | Schema 1 já inclui sessão e séries | O registro de treino chega sem migração | Proposta |
| 22 | 2026-12-07 | Barra inferior: Rotinas, Exercícios, Ajustes | Acesso direto com o polegar às três áreas do MVP | Proposta |
| 23 | 2026-12-07 | Nome de exercício resolvido no ViewModel (`ExerciseNameResolver`) | Busca e ordenação pelo nome traduzido | Proposta |
| 24 | 2026-12-07 | Só exercícios personalizados são editáveis/arquiváveis | Catálogo estável; chaves usadas no código de compartilhamento | Proposta |
| 25 | 2026-12-07 | Alvo padrão ao adicionar exercício: 3 × 8–12, sem carga, descanso padrão | Ponto de partida comum de hipertrofia | Proposta |
| 26 | 2026-12-07 | Novo dia sugere a próxima letra (A, B, C…) | Convenção de treinos A/B/C | Proposta |
| 27 | 2026-12-08 | Na interface, "rotina" vira "Divisão" (aba "Divisões", título "Divisões de treino", botão "Nova Divisão"); em inglês, "Split" | Termo usado na academia | Dono (en: proposta) |
| 28 | 2026-12-08 | Dias da divisão em lista expansível, com renomear/excluir na label e toque em qualquer parte da label para abrir/fechar | Ver todos os dias de uma vez, em vez de abas | Dono |
| 29 | 2026-12-09 | Logo: barra com anilhas crescentes (teal, a maior em âmbar) sobre grafite; ícone só em vetor | Ferro + progressão num desenho simples; resolve a questão do logo em §14 | Proposta |
| 30 | 2026-12-09 | Roboto Condensed do sistema (`sans-serif-condensed`) nos títulos e números grandes | Cara de instrumento e nomes longos cabem, sem embutir fonte | Proposta |
| 31 | 2026-12-09 | Painéis claros com borda sobre fundo "chassi"; teal sólido marca o que está ativo | Pedido do dono: o Material padrão ficava cinza sobre cinza, "sem vida" | Proposta |
| 32 | 2026-12-09 | Dias e exercícios mudam de ordem ao segurar e arrastar (biblioteca `sh.calvin.reorderable`); as setas saem | Mais direto que tocar várias vezes numa seta | Dono (biblioteca: proposta) |
| 33 | 2026-12-10 | Menu ⋮ da divisão (renomear, editar dias, excluir); renomear/excluir dia só no modo "Editar dias". Substitui o "renomear/excluir na label" da decisão 28 | Lápis e lixeira em todo dia poluíam a tela | Dono (formato do menu e do modo: proposta) |
| 34 | 2026-12-11 | Logo: barra clássica simétrica (anilhas grandes teal, menores âmbar) sobre grafite. Substitui o desenho da decisão 29; o ícone continua só em vetor | O dono achou o ícone anterior feio e escolheu entre três opções | Dono |
| 35 | 2026-12-12 | Treinos realizados marcados num calendário: toca no dia, escolhe a divisão e o dia de treino | Base para a progressão sem exigir o registro série a série | Dono |
| 36 | 2026-12-12 | Calendário como aba da barra inferior (Divisões, Calendário, Exercícios, Ajustes); datas futuras não aceitam registro; o diálogo pré-seleciona o dia seguinte ao último treinado; remover pede confirmação. Amplia a decisão 22 | Acesso com o polegar; evita registro por engano | Proposta |
| 37 | 2026-12-12 | Progressão de carga Normal (passo a cada 4 treinos) e Intensa (a cada 2): +2 reps por passo; após 3 aumentos, reps −6 e carga +10%. Substitui a progressão dupla da decisão 16 | Regra definida pelo dono | Dono |
| 38 | 2026-12-12 | Progressão liga/desliga nos Ajustes, com "?" que abre uma tela explicando os modos e orientando fazer cada dia 2× por semana | Pedido do dono | Dono |
| 39 | 2026-12-12 | A sugestão só muda a divisão em "Aplicar"; "Pular" recomeça a contagem e mantém o ponto do ciclo | O usuário decide; nada muda sozinho | Dono (Pular: proposta) |
| 40 | 2026-12-12 | Carga +10% sugerida num diálogo editável por exercício, para o usuário pôr o peso que existe | 10% raramente cai num peso real (24,2 kg → 24 kg) | Dono |
| 41 | 2026-12-12 | Contagem por dia da divisão; o passo de reps desloca a faixa inteira (mín. e máx. +2); o de carga desce mín. e máx. 6; ligar a progressão zera a contagem de todos os dias | Cada dia evolui no seu ritmo; treinos antigos não disparam passos ao ligar | Proposta |
| 42 | 2026-12-12 | `minSdk 24` mantido, com core library desugaring para `java.time`. Resolve a questão do `minSdk` em §14 | Calendário precisa de `java.time` sem cortar aparelhos | Proposta |
| 43 | 2026-12-12 | "Registrar treino" é um botão no cartão do dia selecionado, não um FAB; tocar num dia rola o cartão para a tela | Em telas baixas o FAB cobria a data e os treinos do dia | Proposta |
| 44 | 2026-12-13 | Normal: passo a cada 3 treinos; Normal e Intensa com 2 aumentos de +2 reps por ciclo; no passo de carga as reps voltam ao início do ciclo (10 → 6) e a carga sobe 10%. Ajusta as decisões 37 e 41 | Tabelas do dono (1–3: 6, 4–6: 8, 7–9: 10, 10–12: 6 com mais carga) | Dono |
| 45 | 2026-12-13 | Modo Customizada: o usuário escolhe treinos por aumento de reps (1–12) e aumentos de reps até a carga (1–6); começa igual à Normal | Pedido do dono | Dono (limites e padrão: proposta) |
| 46 | 2026-12-13 | Ajuste "Repetições mínimas e máximas": desligado (padrão) mostra e edita um número fixo de reps; ligado, a faixa | Pedido do dono; o exemplo dele usa reps fixas | Dono (padrão desligado: proposta) |
| 47 | 2026-12-13 | Alvo do exercício como grupos de séries (`routine_set_group`), com marca de aquecimento; a progressão ignora o aquecimento; schema 3 | Um exercício pode ter séries diferentes (1 × 12 · 30 kg + 3 × 8 · 60 kg) | Dono (modelo: proposta) |
| 48 | 2026-12-14 | Lixeira em cada exercício no modo "Editar dias", com confirmação; o histórico é mantido | Remover um exercício sem abrir o alvo dele | Dono (confirmação: proposta) |
| 49 | 2026-12-17 | Compartilhar divisão só por código copia e cola, sem link nem página web | Nada de servidor; mantém o app offline (decisão 1) | Dono |
| 50 | 2026-12-17 | O código não leva progressão (contagem de treinos e passo do ciclo de cada dia), modo de progressão, descanso nem histórico; a cópia começa do zero | Progressão é de quem treinou; para quem recebe não faz sentido | Dono |
| 51 | 2026-12-17 | Formato `IF1-` implementado como na decisão 17, com grupos de séries e aquecimento, IDs fixos de grupo muscular e equipamento, limites de tamanho e código de exemplo fixo nos testes | Compatível para sempre e seguro contra códigos malformados | Proposta |
| 52 | 2026-12-17 | Importação: sempre uma divisão nova, com prévia; personalizado reaproveita o de mesmo nome (sem acento/maiúsculas) ou é criado uma vez; pré-carregado desconhecido recusa o código com "atualize o app" | Nunca duplicar a biblioteca nem gravar uma divisão pela metade | Proposta |
| 53 | 2026-12-17 | O IronFlow recebe texto por "Compartilhar" (`ACTION_SEND` `text/plain`) e acha o código no meio da mensagem; "Enviar" usa a folha de compartilhamento do Android | Importar direto do WhatsApp sem copiar e colar | Proposta |
| 54 | 2026-12-18 | Doação voluntária: "Apoiar o IronFlow" nos Ajustes com chave PIX para copiar e link de doação aberto no navegador. Não libera nenhum recurso, não tem lembrete nem pop-up, não usa SDK de billing; vazio esconde a opção | A política do Google Play dispensa o faturamento do Play para contribuições diretas ao criador que não dão acesso a conteúdo digital; abrir o navegador não exige a permissão INTERNET | Dono (PIX e link; texto e local: proposta) |
| 55 | 2026-12-18 | O nome continua IronFlow. Prumo, Meso, Fulcro, Lastro, Têmpera, Pondera, Ferza, Brakko e outros foram avaliados; Ferza ficou como reserva | Vários candidatos já eram usados por apps de treino; os livres não superaram o nome atual | Dono |

## 14. Questões em aberto

- **`applicationId` definitivo** (ex.: `br.com.seunome.ironflow`). Trocar antes do primeiro release, pois não muda
  depois de publicado.
- **Auto Backup do Android:** o manifest tem `allowBackup="true"` e as regras (`backup_rules.xml`,
  `data_extraction_rules.xml`) incluem tudo: banco e preferências. Recomendado manter: protege o histórico na troca
  de aparelho sem nenhum servidor nosso. Falta a confirmação do dono.
- **Descanso padrão:** `rest_seconds` nulo significa "usar o padrão do app". Falta definir o valor (ex.: 90 s) e se
  ele fica configurável nos ajustes.
- **Timer com tela bloqueada:** o estado do timer deve derivar de um timestamp `ends_at` (sobrevive à morte do
  processo). Falta decidir o mecanismo do alerta: foreground service, notificação com cronômetro + alarme, ou outro.
- **Parâmetros da progressão:** as regras de §6 estão decididas. Faltam: deload (o ciclo hoje não tem semana de
  descarga), ritmo por exercício em vez do dia inteiro, e uso de RPE/RIR quando houver registro de séries.
- **RPE/RIR no MVP?** Hoje está como campo opcional no modelo de dados.
- **Gráficos de evolução e recordes (PRs):** primeira funcionalidade depois do MVP?
- **Descanso no código de compartilhamento:** hoje fica de fora.
