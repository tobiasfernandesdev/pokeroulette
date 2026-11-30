# Roleta Kanto
## Documentação técnica do projeto

**Edição:** 30 de novembro de 2026  
**Tecnologias:** Java 25+, Maven, JUnit 4/5, Swing e JavaFX (prévia gráfica)

## 1. Visão geral

Roleta Kanto é uma campanha inspirada na primeira geração de Pokémon. O jogador percorre quatro rotas, recebe Pokémon e itens por sorteio, prepara uma equipe e enfrenta quatro líderes de ginásio. O código separa regras e estado do jogo (`model`), coordenação de operações (`controller`), dados e cálculos (`service`), armazenamento (`persistence`), apresentação gráfica opcional (`view`) e execução pelo console (`app`).

A classe `br.com.roletakanto.app.Main` é o ponto de entrada padrão e encaminha a execução para `MainTerminal`. A campanha principal funciona no console, sem abrir uma janela nem exigir JavaFX em tempo de execução. A prévia Swing/JavaFX continua disponível separadamente para experimentar a interface.

## 2. Requisitos e execução

- JDK 25 ou superior.
- Maven 3.9 ou superior, instalado ou integrado à IDE.
- A primeira execução Maven pode baixar dependências. Para a campanha pelo terminal, o jogo não precisa de conexão à internet depois da compilação.

### Executar a campanha pelo `Main`

Na raiz do repositório:

```powershell
mvn -q package
java -jar target/roleta-kanto-1.0.0.jar
```

Também é possível compilar e chamar a classe diretamente:

```powershell
mvn -q compile
java -cp target/classes br.com.roletakanto.app.Main
```

O menu do console oferece iniciar uma campanha, carregar o salvamento do terminal, retomar a partida em memória ou sair. As opções são numéricas; a opção `0` volta ao menu ou encerra o programa conforme a tela atual. O salvamento do terminal fica em `saves/partida-terminal.dat`.

### Abrir a prévia gráfica

```powershell
mvn -Pprevia-menu javafx:run
```

Esse perfil inicia `TestePainelMenu`, que demonstra a identificação do candidato, o menu, a escolha do Pokémon inicial, as rotas, os eventos e os ginásios. Essa prévia usa Swing para os painéis e JavaFX para reproduzir os fundos em vídeo. O fluxo gráfico salva perfis individuais em `saves/jogadores/`; esse armazenamento é separado do arquivo do terminal.

### Compilar e executar os testes

```powershell
mvn clean test
```

O Surefire executa os testes JUnit 4/5 do modelo, controladores, regras de campanha, persistência, recursos e interface. Os testes gráficos constroem os componentes Swing sem exigir que a campanha de console abra uma janela.

## 3. Arquitetura e fluxo de execução

```text
Main
  └── MainTerminal
      └── ControladorPartida
          ├── CatalogoJogo ── espécies, itens, rotas e líderes
          ├── Partida ─────── fase, rota, equipe, insígnias e batalha
          ├── Batalha
          │   ├── CalculadoraDano
          │   └── SeletorAcaoIA
          └── RepositorioPartidaArquivo ── saves/partida-terminal.dat

TestePainelMenu
  └── FluxoEntrada / FluxoCampanha
      ├── painéis Swing e AudioJogo
      ├── ControladorPartida (mesmas regras da campanha)
      └── SalvamentosJogador ── saves/jogadores/
```

As interfaces enviam ações aos controladores; os controladores aplicam as regras do modelo e chamam serviços ou persistência quando necessário. O modelo não depende dos componentes Swing. As duas apresentações (terminal e prévia gráfica) usam o mesmo domínio e os mesmos controladores.

## 4. Estrutura de pastas

```text
.
├── pom.xml
├── README.md
├── CREDITOS_AUDIO.md
├── docs/
│   ├── Documentacao_Projeto.md
│   └── Documentacao_Projeto.pdf
├── saves/                         # salvamentos locais em execução
└── src/
    ├── main/
    │   ├── java/br/com/roletakanto/
    │   │   ├── app/               # entradas do terminal e da prévia
    │   │   ├── controller/        # comandos da campanha e batalha
    │   │   ├── model/             # entidades, fases, resultados e regras
    │   │   │   └── item/          # efeitos concretos dos itens
    │   │   ├── persistence/       # leitura e gravação de campanhas
    │   │   ├── service/           # catálogo, dano e IA
    │   │   ├── util/              # validação e formatação
    │   │   └── view/              # interface Swing/JavaFX da prévia
    │   └── resources/assets/
    │       ├── audio/music/       # músicas locais em WAV
    │       ├── audio/sfx/         # efeitos locais em WAV
    │       ├── backgrounds/       # fundos em vídeo
    │       ├── icons/             # ícones gerais
    │       ├── items/             # imagens dos itens
    │       ├── leaders/           # retratos e imagens dos líderes
    │       ├── licenses/          # licenças de recursos
    │       ├── pokemon/           # sprites e ícones de Pokémon
    │       └── sounds/            # efeitos legados
    └── test/java/br/com/roletakanto/
        ├── controller/            # testes de regras e persistência
        └── view/                  # testes de fluxo e recursos gráficos
```

`src/main/java` contém as classes Java de produção. `src/main/resources` mantém imagens, vídeos e sons no classpath. `src/test/java` contém os testes automatizados. `target/` é produzido pelo Maven e não faz parte do código-fonte. `saves/` é criado em tempo de execução. A configuração Maven define Java 25 e separa os artefatos do perfil `previa-menu`.

## 5. Classes e responsabilidades

### `br.com.roletakanto.app`

- **`Main`** — entrada executável configurada no manifesto do JAR; delega para a campanha de console.
- **`MainTerminal`** — menus e interações textuais para iniciar/retomar uma partida, girar a roleta, organizar Pokémon, usar itens, batalhar e salvar.
- **`RoletaKantoApp`** — nome de entrada alternativo compatível, encaminhado para `Main`.

### `br.com.roletakanto.controller`

- **`ControladorPartida`** — inicia e continua partidas, aplica os prêmios e eventos da roleta, organiza equipes, controla transições e gravações.
- **`ControladorBatalha`** — traduz comandos de golpe, troca, item e desistência para ações da batalha.
- **`ResultadoGiro`** — resultado estruturado de um giro, com sucesso, prêmio e mensagem de apresentação.

### `br.com.roletakanto.model`

- **`AcaoBatalha`** — ação de batalha e identificador do alvo, sem dependência da interface.
- **`Batalha`** — combatentes ativos, usos de golpes, turnos, efeitos de status, substituições e desfecho.
- **`ContextoUsoItem`** — partida, batalha e Pokémon alvo necessários para aplicar um item.
- **`Equipe`** — coleção de até três Pokémon ativos e operações de movimentação e ordenação.
- **`EscolhaEventoRota`** — opções do evento opcional: descanso ou suprimentos.
- **`EspeciePokemon`** — dados imutáveis da espécie usados para criar instâncias capturadas.
- **`EstadoPokemon`** — estado de atividade do Pokémon.
- **`FasePartida`** — fases e transições da campanha.
- **`Golpe`** — potência, tipo, limite de usos e possível efeito de status.
- **`Insignia`** — identificador, nome e recurso visual de uma insígnia.
- **`Item`** — contrato abstrato de uso, disponibilidade por fase e capacidade de pilha.
- **`Jogador`** — nome, equipe, reserva e mochila do participante.
- **`LiderGinasio`** — dados do líder e criação de uma equipe de batalha independente.
- **`Mochila`** — pilhas de itens, limites de capacidade, validação e consumo bem-sucedido de efeitos.
- **`Partida`** — estado serializável da campanha: jogador, rotas, líderes, insígnias, fase e batalha atual.
- **`PilhaItem`** — quantidade de um tipo de item na mochila.
- **`Pokemon`** — instância com HP e condição próprios, dano, cura, nocaute e recuperação.
- **`Reserva`** — armazenamento de até seis Pokémon que não estão na equipe ativa.
- **`ResultadoBatalha`** — vitória, derrota ou batalha em andamento.
- **`ResultadoRoleta`** — categoria, conteúdo e mensagem do prêmio sorteado.
- **`ResultadoTurno`** — resultado da ação, mensagens e Pokémon ativo atualizado.
- **`ResultadoUsoItem`** — sucesso ou falha da aplicação de um item e sua mensagem.
- **`Roleta`** — sorteio de segmentos conforme seus pesos.
- **`Rota`** — roleta, líder associado, giros e disponibilidade do evento opcional.
- **`SegmentoRoleta`** — categoria de resultado, identificador do conteúdo e peso percentual.
- **`StatusPokemon`** — condições de batalha como envenenamento e paralisia.
- **`TipoAcaoBatalha`** — golpe, item, troca ou desistência.
- **`TipoEvento`** — centro, recompensa ou caminho vazio.
- **`TipoPokemon`** — tipos elementais utilizados por espécies e golpes.
- **`TipoResultadoRoleta`** — Pokémon, item ou evento.

### `br.com.roletakanto.model.item`

- **`CuraStatus`** — remove uma condição de status elegível.
- **`Pocao`** — recupera até 25 HP.
- **`PokebolaDourada`** — concede um giro bônus sujeito ao limite da rota.
- **`Reviver`** — recupera um Pokémon nocauteado com metade do HP máximo.
- **`SuperPocao`** — recupera até 50 HP.

### `br.com.roletakanto.service`

- **`CatalogoJogo`** — constrói as espécies, golpes, itens, pesos das roletas, rotas e equipes dos líderes; verifica consistência do catálogo.
- **`CalculadoraDano`** — calcula dano com atributos, potência, bônus de tipo do atacante e efetividade elemental.
- **`SeletorAcaoIA`** — seleciona golpes e trocas para o líder com base na batalha atual.

### `br.com.roletakanto.persistence`

- **`RepositorioPartida`** — contrato de carregar, salvar, verificar e apagar uma partida.
- **`RepositorioPartidaArquivo`** — serializa partidas em arquivo; grava em temporário e troca o destino atomicamente quando o sistema permite.
- **`SalvamentosJogador`** — associa gravações Swing a nomes normalizados, lê o slot legado do mesmo dono e preserva cópia de uma campanha antes de substituí-la.

### `br.com.roletakanto.util`

- **`FormatadorTexto`** — representação de HP e outros dados de domínio para saída legível.
- **`Validacao`** — validações compartilhadas usadas antes de operações de domínio.

### `br.com.roletakanto.view`

- **`AudioJogo`** — músicas e efeitos WAV para a prévia gráfica, executados fora da thread Swing; os enums internos `Trilha` e `Efeito` catalogam os recursos.
- **`CartaoPokemon`** — cartão visual comum de equipe, reserva e batalha.
- **`CenarioPixel`** — definição de cenários pixelados da arena.
- **`DesenhadorRoleta`** — desenha setores e anima o prêmio escolhido.
- **`EstiloJogo`** — paleta, fontes, bordas, botões e acessibilidade comuns.
- **`FluxoCampanha`** — navega entre rota, equipe, batalha e resultado, encaminhando comandos ao controlador.
- **`FluxoEntrada`** — coordena identificação, seleção de inicial, perfil salvo e início/continuação de campanha.
- **`FundoVideo`** — integra um vídeo JavaFX como fundo de painéis Swing e mantém criação/liberação de mídia na thread JavaFX.
- **`MochilaVisual`** — diálogos gráficos de seleção de itens e Pokémon alvo.
- **`NavegadorTelas`** — registra painéis e alterna-os usando `CardLayout`.
- **`PainelBatalha`** — apresenta combatentes, golpes, itens e trocas; a classe interna `Arena` desenha o campo e os Pokémon.
- **`PainelEquipe`** — organiza equipe ativa, reserva e Pokémon inicial do combate.
- **`PainelEvento`** — apresenta a escolha do evento opcional da rota.
- **`PainelInicial`** — exibe as opções de Pokémon inicial e suas características.
- **`PainelLogin`** — coleta o nome do candidato para a prévia gráfica; não implementa autenticação.
- **`PainelMenu`** — mostra as opções principais e controles de áudio.
- **`PainelResultado`** — apresenta vitória/derrota e insígnias antes de prosseguir.
- **`PainelRota`** — mostra roleta, equipe, mochila, líder, eventos e navegação da rota.
- **`RetratoLider`** — compõe o retrato e o cenário do líder.
- **`TestePainelMenu`** — inicializa a janela e as telas usadas pela prévia visual executável.
- **`VisualPokemon`** — carrega sprites e ícones locais para a interface.

### Testes em `src/test/java`

- **`TesteCenariosBatalha`** — troca de Pokémon, uso de itens, desistência e desfechos.
- **`TesteFluxoBatalha`** — pré-condições de batalha, execução de golpes e vitória.
- **`TesteRoletaTela`** — consistência do resultado estruturado e renderização com estado real.
- **`TesteCampanhaERegrasBatalha`** — limites de golpes e progressão até a vitória final.
- **`TesteFluxoControladorPartida`** — equipe, transições, gravação e retomada.
- **`TesteRoletaCapacidadesEPersistencia`** — capacidades de equipe/reserva/mochila, giros bônus e armazenamento.
- **`TesteStatusEEventosRota`** — envenenamento, paralisia, cura de status e eventos opcionais.
- **`TesteFluxoCampanhaSwing`** — identificação do candidato, navegação e fluxo gráfico pelas rotas e ginásios.
- **`TesteRecursosEDados`** — isolamento de perfis, compatibilidade do slot legado e formato dos arquivos de áudio.

## 6. Regras de jogo e fluxos

### Campanha

A campanha tem quatro pares de rota e líder, na ordem:

1. Rota 1 — Brock.
2. Caverna — Misty.
3. Rota 2 — Lt. Surge.
4. Torre Pokémon — Erika.

Uma vitória concede a insígnia, restaura a equipe e abre a rota seguinte. A vitória contra Erika finaliza a campanha. A derrota encerra o progresso ativo. A equipe começa com um Pokémon inicial e duas Poções.

### Roleta e eventos

Cada rota oferece dois giros regulares e setores com pesos que somam 100: três espécies (15 cada), Poção (15), Super Poção (5), Reviver (5), Pokébola Dourada (10), Cura de Status (5) e evento (15). A Pokébola Dourada concede giro bônus até o limite total de três giros da rota. Pokémon novos vão para a equipe, depois para a reserva; se ambas estiverem cheias, a espécie é convertida em Poção quando houver espaço na mochila.

O evento sorteado pode restaurar a equipe e a reserva (Centro), conceder uma Poção (Recompensa) ou não produzir efeito (Caminho Vazio). Além disso, cada rota permite usar uma vez o evento opcional: descansar para restaurar equipe e reserva ou receber uma Super Poção. Se a mochila não puder receber a recompensa, a opção não é consumida.

### Equipe, reserva e itens

A equipe comporta três Pokémon e a reserva seis. O jogador pode reorganizar os grupos nas fases de rota e preparação; a equipe não pode ficar sem um Pokémon apto antes do combate. A mochila aceita até cinco tipos de item e respeita a capacidade definida por tipo. O consumo de uma unidade só ocorre quando o efeito do item é aplicado com sucesso.

Poções recuperam 25 HP, Super Poções 50 HP, Reviver recupera metade do HP máximo de um Pokémon nocauteado, e Cura de Status remove envenenamento ou paralisia. As regras do modelo determinam em quais fases cada item pode ser utilizado.

### Batalha, golpes e status

Cada turno permite atacar, usar item, trocar ou desistir. A ordem dos golpes depende da velocidade; uma troca do líder acontece antes do golpe do jogador. Quando um Pokémon desmaia, o próximo apto da equipe entra automaticamente. Efetividade elemental e bônus de tipo são aplicados pela `CalculadoraDano`.

Golpes básicos têm potência 12 e usos ilimitados. Golpes especiais têm potência 20 e, para o jogador, até dez usos por Pokémon e por golpe. Os líderes mantêm o limite configurado em cada golpe (três para os especiais do catálogo atual). Os ataques dos líderes causam 65% do dano calculado para manter o combate mais equilibrado.

Golpes de Planta e Elétricos têm 25% de chance de causar envenenamento e paralisia, respectivamente. Pokémon envenenados perdem 5% do HP máximo ao final do turno; Pokémon paralisados podem perder a ação. Recuperação no Centro também remove essas condições.

### Persistência

As duas interfaces usam serialização Java por meio de `RepositorioPartidaArquivo`, mas mantêm destinos independentes: o terminal grava em `saves/partida-terminal.dat`; o fluxo gráfico usa arquivos por perfil em `saves/jogadores/`. Os nomes de perfil são normalizados e transformados em hash para formar o caminho. A leitura valida a partida e o proprietário antes de permitir retomada. O antigo slot Swing `saves/partida.dat` é consultado somente para o mesmo dono e é arquivado antes da substituição. A gravação usa arquivo temporário e substituição atômica quando suportada pelo sistema de arquivos.

## 7. Decisões de manutenção

- `Main` é deliberadamente a entrada do terminal; `TestePainelMenu` é a entrada da demonstração gráfica.
- Regras de campanha e combate ficam fora das classes de interface.
- Mensagens `System.out` em `MainTerminal` são parte da interação do console; não são logs de depuração. Mensagens `System.err` na prévia indicam recursos visuais ausentes ou falha de reprodução e permanecem como diagnóstico de erro.
- O código Java mantém comentários explicativos no topo dos tipos. A documentação detalhada do fluxo e das regras está neste documento.
- Créditos e condições de uso dos recursos visuais e sonoros permanecem nos arquivos `src/main/resources/assets/CREDITOS.md` e `CREDITOS_AUDIO.md`.
