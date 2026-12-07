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
3. **Gratuito e sem anúncios.** Nenhum SDK de anúncios ou billing.
4. **Registro rápido no meio do treino.** Poucos toques, uso com uma mão, legível à distância de um braço.
5. **Nunca perder dados.** Como não há backup em servidor, migrações de banco destrutivas são proibidas (ver §5).

**Público:** todos os níveis. A interface é simples por padrão; recursos avançados (ex.: RPE/RIR, ajustes de
progressão) ficam opcionais e escondidos até o usuário ativar.

## 2. Escopo do MVP

| Funcionalidade | Descrição |
|---|---|
| Registro de treino | Sessão com exercícios e séries (repetições, carga, concluída). |
| Rotinas / planos | Plano com vários dias (ex.: A/B/C); cada dia tem exercícios com séries, faixa de repetições, carga alvo opcional e descanso. |
| Progressão automática | Sugere a próxima carga/repetições com base no histórico (ver §6). |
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

**Regras de dependências**
- Toda dependência nova entra pelo version catalog; nada de versão escrita direto no `build.gradle.kts`.
- Antes de adicionar uma biblioteca, confira se ela não exige rede, Google Play Services ou a permissão INTERNET.
- Nada de fontes ou ícones baixáveis (Downloadable Fonts dependem de rede/Play Services): tudo vai embutido no APK.
- Ícones: importe só os Material Symbols usados, como vector drawables. Não use `material-icons-extended`.

## 4. Arquitetura

### Camadas

```
UI (Compose)  →  ViewModel  →  Domínio (Kotlin puro)  →  Dados (Repository → Room / DataStore)
```

- **UI:** cada tela tem um composable *stateful* (recebe o ViewModel) e uma sobrecarga *stateless* que recebe
  `UiState` + callbacks. Previews e testes de UI usam a versão stateless. (O `MainScreen` atual já segue esse padrão.)
- **ViewModel:** expõe `StateFlow<XUiState>` via `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), …)`.
  Eventos da UI são funções públicas. Nunca guarda `Context` nem referências a Views.
- **Domínio:** regras de negócio em Kotlin puro, sem imports `android.*`: progressão, codec do código de
  compartilhamento, conversão de unidades. Tudo testável na JVM.
- **Dados:** repositórios são `interface` + implementação (`DefaultXRepository`). Leituras retornam `Flow`, escritas
  são `suspend`. Entidades Room **nunca** saem da camada de dados: o repositório converte Entity ↔ modelo de domínio.
- **Dispatchers** são injetados (qualificadores `@IoDispatcher`, `@DefaultDispatcher`) para permitir testes.

### Navegação (Navigation 3)

- Cada destino é um `@Serializable data object`/`data class` que implementa `NavKey`, em `navigation/`.
- Argumentos de navegação levam só IDs, nunca objetos inteiros.
- O `NavDisplay` deve usar `rememberSaveableStateHolderNavEntryDecorator()` e
  `rememberViewModelStoreNavEntryDecorator()`, para que cada entrada da pilha tenha seu próprio ViewModel.

### Estrutura de pacotes (módulo único `:app`)

```
com.example.ironflow/            ← trocar antes de publicar (ver §14)
├── IronFlowApplication.kt       @HiltAndroidApp
├── MainActivity.kt              @AndroidEntryPoint
├── navigation/                  NavKeys e NavDisplay
├── core/
│   ├── database/                IronFlowDatabase, DAOs, entities, migrations, seed
│   ├── datastore/               preferências do usuário
│   ├── model/                   modelos de domínio (data classes puras)
│   ├── designsystem/            tema, cores, tipografia, componentes reutilizáveis
│   ├── di/                      módulos Hilt
│   └── util/                    unidades, formatação de números e datas
├── domain/
│   ├── progression/             algoritmo de progressão automática
│   └── sharecode/               codificação/decodificação do código de compartilhamento
└── feature/
    ├── workout/                 sessão em andamento (registro de séries)
    ├── routines/                criar e editar planos e dias
    ├── exercises/               biblioteca e exercícios personalizados
    ├── history/                 sessões passadas
    ├── timer/                   timer de descanso
    ├── share/                   telas de exportar/importar código
    └── settings/                unidade, tema, idioma
```

Cada `feature/x/` contém `XScreen.kt`, `XViewModel.kt` e `XUiState.kt`. Se o projeto crescer a ponto de o build
ficar lento ou as fronteiras se misturarem, as pastas `core/*` e `feature/*` viram módulos Gradle.

## 5. Modelo de dados

### Entidades Room (proposta)

| Tabela | Campos principais |
|---|---|
| `exercise` | `id`, `builtin_key` (nulo se personalizado), `name` (só para personalizados), `muscle_group`, `equipment`, `is_archived` |
| `routine` | `id`, `name`, `created_at`, `updated_at` |
| `routine_day` | `id`, `routine_id`, `name` (ex.: "A"), `position` |
| `routine_exercise` | `id`, `day_id`, `exercise_id`, `position`, `target_sets`, `target_reps_min`, `target_reps_max`, `target_weight_g` (nulo), `rest_seconds` (nulo) |
| `workout_session` | `id`, `routine_day_id` (nulo para treino livre), `started_at`, `finished_at` |
| `session_exercise` | `id`, `session_id`, `exercise_id`, `routine_exercise_id` (nulo), `position` |
| `set_entry` | `id`, `session_exercise_id`, `position`, `reps`, `weight_g`, `is_completed`, `type` (normal/aquecimento), `rpe` (nulo) |

### Regras

- **Carga é armazenada em gramas, como inteiro** (`weight_g`). A conversão para kg ou lb acontece só na exibição e
  na entrada de dados, arredondando para o incremento da unidade. (proposta)
- **Datas** são armazenadas como epoch millis (UTC) e formatadas no fuso local na UI.
- **Exercícios pré-carregados** ficam num catálogo em Kotlin (`BuiltinExercises.kt`), com chave estável, ID numérico
  estável para o código de compartilhamento e nome via string resource (`R.string.exercise_…`). O banco guarda só a
  `builtin_key`; a UI resolve o nome traduzido pelo catálogo. Chaves e IDs **nunca** são renomeados nem reutilizados.
- O seed dos exercícios pré-carregados é um *upsert* por `builtin_key` a cada versão do catálogo; ele nunca apaga
  nem altera dados do usuário.
- Exercícios usados em histórico não são apagados, só arquivados (`is_archived`).
- **Histórico de treinos fica só no aparelho** e não entra no código de compartilhamento.
- **Sugestões de progressão não são persistidas**: são recalculadas a partir do histórico.

### Migrações

- `exportSchema = true`, com os schemas em `app/schemas/` versionados no git.
- Toda mudança de schema exige uma `Migration` explícita e um teste com `MigrationTestHelper`.
- **Proibido** `fallbackToDestructiveMigration()` em qualquer variante, inclusive debug.

## 6. Progressão automática

Função pura em `domain/progression/`.

- **Entrada:** o alvo do exercício na rotina (séries, faixa de repetições, carga alvo) e as séries das últimas
  sessões desse exercício.
- **Saída:** a sugestão (carga, repetições) e o motivo ("todas as séries chegaram a 12 reps").
- A sugestão aparece pré-preenchida na sessão; o usuário sempre pode alterar.

**Algoritmo inicial: progressão dupla** (proposta, parâmetros a validar)
1. Se todas as séries válidas da última sessão atingiram o topo da faixa (`target_reps_max`) com a carga atual →
   sobe a carga em um incremento e volta para `target_reps_min`.
2. Senão → mantém a carga e busca +1 repetição.
3. Se o mínimo da faixa não for atingido em 2 sessões seguidas → sugere reduzir a carga em ~10% (deload).
4. Incremento padrão: 2,5 kg (5 lb) para barra; 2 kg (5 lb) para halteres e máquinas. Configurável por exercício
   no futuro.
5. Séries de aquecimento são ignoradas no cálculo.

## 7. Código de compartilhamento de treino

Permite enviar um plano completo como texto (por WhatsApp, por exemplo) e importá-lo em outro aparelho.

**Requisitos (decididos)**
- Formato **compacto e opaco** (não legível por humanos).
- Carrega o plano inteiro: vários dias (A/B/C), exercícios, séries, faixa de repetições e **carga**.
- Carrega **exercícios personalizados** (com o nome), já que eles não existem no outro aparelho.
- Não carrega descanso entre séries, histórico nem dados de progressão.

**Formato (proposta)**
```
IF1-<payload>
```
- `IF` identifica o app e `1` é a versão do formato.
- `payload` = Base64URL sem padding de ( Deflate( ProtoBuf(plano) ) + CRC-32 ), usando
  `kotlinx-serialization-protobuf`.
- Exercícios pré-carregados são referenciados pelo ID numérico estável; personalizados levam o nome em UTF-8.
- Na importação, um exercício personalizado é associado a um existente com o mesmo nome; se não houver, é criado.
- A importação **sempre cria um plano novo**, nunca sobrescreve um existente.
- **Compatibilidade para sempre:** códigos compartilhados vivem indefinidamente em conversas. O decodificador
  precisa aceitar todas as versões já publicadas. Cada versão tem códigos de exemplo fixos nos testes, que precisam
  continuar decodificando.
- Código inválido ou corrompido (CRC não bate) mostra um erro claro; nunca derruba o app.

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
| `background` / `surface` | `#F7F8FA` | `#0F1214` | Fundo grafite neutro |
| `error` | padrão M3 | padrão M3 | Erros e ações destrutivas |

- Os primários foram escolhidos para contraste AA (≥ 4,5:1) sobre o fundo de cada tema.
- O esquema completo (containers, `on*`, superfícies) deve ser gerado no Material Theme Builder a partir dessas
  cores e substituir a paleta de template atual em `ui/theme/Color.kt`.
- **Cor dinâmica (Material You) desligada**, para preservar a identidade.

### Tipografia

- Fonte do sistema (Roboto) para texto, sem fontes externas.
- **Números sempre com algarismos tabulares** (`fontFeatureSettings = "tnum"`), para cargas e repetições alinharem
  em tabelas e o timer não "tremer".
- O timer de descanso e a carga da série atual usam tamanhos grandes (display), legíveis de longe.

### Tema

- Segue o tema do sistema (claro/escuro), com opção de forçar nas configurações.
- `themes.xml` precisa de uma variante `values-night` para evitar flash branco na abertura em modo escuro.

### Princípios de layout para uso na academia

- Alvos de toque ≥ 48 dp; ações da sessão em andamento (concluir série, iniciar descanso) ≥ 56 dp.
- Ações principais na metade inferior da tela, alcançáveis com o polegar.
- Entrada numérica com teclado numérico e botões de +/−; evite digitação de texto durante o treino.
- Opção de manter a tela ligada durante uma sessão ativa.

### Logo

Ainda não definido (ver §14).

## 9. Idiomas, unidades e formatos

- **Idiomas:** português (Brasil) e inglês. Nenhum texto escrito direto em composables: tudo em `strings.xml`
  (o lint não pega strings fixas em Compose, então exige disciplina).
- **Pastas de recurso (proposta):** `values/` em inglês (fallback para qualquer outro idioma) e `values-pt/` em
  português. Seletor de idioma por app (Android 13+) via `generateLocaleConfig`.
- **Unidades:** kg e lb, configurável. Padrão pela região do aparelho (EUA → lb, demais → kg).
- **Números e datas** formatados pelo locale ("62,5 kg" em pt-BR, "62.5 kg" em inglês).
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

## 11. Convenções de código

- Nomes: `XScreen`, `XViewModel`, `XUiState`, `XRepository` / `DefaultXRepository`, `XDao`, `XEntity`.
- `UiState` como `sealed interface` (Loading / Success / Error) ou `data class` imutável.
- Composables recebem `modifier: Modifier = Modifier` como primeiro parâmetro opcional.
- Toda tela stateless tem `@Preview` em tema claro e escuro.
- Indentação de 2 espaços (padrão da maioria dos arquivos atuais); `Theme.kt` ainda usa 4 e deve ser normalizado.
- Sem `!!` em código de produção; trate nulos explicitamente.

## 12. Estado atual e pendências conhecidas

O projeto ainda é o template inicial (`MainScreen` com "Hello Android", `DataRepository` de exemplo). Uma revisão
de 2026-12-02 encontrou:

**Bloqueiam o build**
- [ ] O caminho do projeto contém "Área" (não-ASCII) e está no OneDrive. O AGP recusa o build. Mover para algo
      como `C:\dev\IronFlow`.
- [ ] O AGP 9.0.1 não suporta `compileSdk 37`. Atualizar para **AGP 9.5.3 + Gradle 9.6.0** (testado: build, testes
      unitários e lint passam).

**Bugs**
- [ ] `MainScreenTest` procura `"Hello $it!"`, mas o `Greeting` exibe `"Hello $name !"` (com espaço). O teste falha.
- [ ] O segundo teste de `MainScreenViewModelTest` duplica o primeiro e nunca testa `Success`.
- [ ] `gradlew` sem permissão de execução no git (`git update-index --chmod=+x gradlew`).

**Ajustes**
- [ ] `android:windowSoftInputMode` está no `<application>`; deve ir para o `<activity>`.
- [ ] `backup_rules.xml` e `data_extraction_rules.xml` não estão referenciados no manifest.
- [ ] `proguard-rules.pro` referenciado mas inexistente.
- [ ] `applicationId`/`namespace` `com.example.ironflow` (a Play Store recusa `com.example`).
- [ ] `.gitignore` sem `.kotlin/`; falta `.gitattributes` (`gradlew` com LF, `*.bat` com CRLF).
- [ ] Dependências desatualizadas (Compose BOM, Kotlin, Navigation 3, Lifecycle, core, coroutines).
- [ ] Adicionar Room, Hilt, KSP, DataStore e `kotlinx-serialization-protobuf` ao version catalog.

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

## 14. Questões em aberto

- **`applicationId` definitivo** (ex.: `br.com.seunome.ironflow`). Trocar antes do primeiro release, pois não muda
  depois de publicado.
- **Logo e ícone do app.**
- **`minSdk`:** subir para 26 (recomendado: `java.time` nativo, < 1% dos aparelhos fica de fora) ou manter 24 com
  core library desugaring.
- **Auto Backup do Android:** o manifest tem `allowBackup="true"`. Recomendado manter ligado: protege o histórico
  na troca de aparelho sem nenhum servidor nosso. Confirmar e configurar `data_extraction_rules.xml`.
- **Timer com tela bloqueada:** o estado do timer deve derivar de um timestamp `ends_at` (sobrevive à morte do
  processo). Falta decidir o mecanismo do alerta: foreground service, notificação com cronômetro + alarme, ou outro.
- **Parâmetros da progressão:** incrementos por tipo de equipamento, regra de deload, uso de RPE/RIR.
- **RPE/RIR no MVP?** Hoje está como campo opcional no modelo de dados.
- **Gráficos de evolução e recordes (PRs):** primeira funcionalidade depois do MVP?
- **Descanso no código de compartilhamento:** hoje fica de fora.
