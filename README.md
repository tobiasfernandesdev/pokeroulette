# Roleta Kanto

Roleta Kanto é um projeto acadêmico inspirado na primeira geração de Pokémon. A campanha tem quatro rotas e quatro ginásios e pode ser jogada em Swing ou pelo terminal.

## Requisitos

- JDK 25 ou superior. Para a equipe, use de preferência o JDK 25 LTS.
- Uma IDE com suporte a projetos Maven, como IntelliJ IDEA, Eclipse, Visual Studio Code ou Apache NetBeans
- Maven instalado para compilar e executar pelo terminal. As IDEs citadas também podem usar a integração Maven incluída nelas.

As telas usam Swing. O Maven baixa o JavaFX para reproduzir os vídeos do menu e da escolha do inicial, incluindo as bibliotecas nativas do sistema operacional. Os MP4 ficam em `src/main/resources/assets/backgrounds` e são carregados do classpath. O JavaFX é configurado pelo `pom.xml`.

## Abrir em uma IDE

Abra a pasta `pokeroulette`, que contém o arquivo `pom.xml`.

- **IntelliJ IDEA:** use **File > Open** e selecione a pasta ou o arquivo `pom.xml`. Confirme a importação como projeto Maven.
- **Visual Studio Code:** instale o **Extension Pack for Java**, abra esta pasta e aceite a importação Maven quando aparecer.
- **Apache NetBeans:** use **File > Open Project** e selecione esta pasta Maven.

Configure o projeto para usar um JDK 25 ou superior. O Maven compila o projeto com `--release 25`. A classe inicial é `br.com.roletakanto.app.Main`.

### Eclipse

1. Use o Eclipse IDE for Java Developers 2025-12 ou mais recente. Em **Window > Preferences > Java > Installed JREs**, escolha **Add > Standard VM**, adicione a pasta do JDK e selecione-o. Em **Java > Execution Environments**, confira a associação com **JavaSE-25**.
2. Abra **File > Import > Maven > Existing Maven Projects**. Selecione a pasta que contém `pom.xml` e conclua a importação com os perfis padrão.
3. No projeto, use **Maven > Update Project** para atualizar dependências se necessário. Confira em **Properties > Java Build Path** se o projeto reconheceu `JavaSE-25` e o `Maven Dependencies`.
4. Para abrir a tela do jogo, abra `Main.java` e escolha **Run As > Java Application**.

## Executar

### Tela do jogo pela `Main`

`Main` abre o menu gráfico, a identificação do candidato e a campanha completa. Para iniciar pelo Maven, compile e execute:

```powershell
mvn -q compile javafx:run
```

Também é possível executar `Main.java` diretamente pela IDE. O projeto usa Swing para as telas e JavaFX para reproduzir os vídeos.

### Perfil Maven da interface gráfica

```powershell
mvn -Pprevia-menu javafx:run
```

Esse perfil também abre a mesma interface gráfica iniciada por `Main`. O nome informado na tela de identificação é exibido durante a campanha. O menu oferece continuação por perfil, grava automaticamente após as ações principais e permite trocar de nome. As gravações Swing ficam em `saves/jogadores/`; o slot legado `saves/partida.dat` é lido apenas pelo perfil correspondente. Os efeitos sonoros e músicas locais estão em `src/main/resources/assets/audio`; consulte [créditos de áudio](CREDITOS_AUDIO.md).

Os sprites, ícones e vídeos ficam em `src/main/resources/assets`. As fontes e licenças das imagens estão em [Créditos das imagens](src/main/resources/assets/CREDITOS.md).

### Regras principais

Cada rota oferece dois giros. O primeiro caminho inclui Oddish como opção de equipe contra Brock. Golpes básicos têm usos ilimitados; golpes especiais do jogador têm até 10 usos por Pokémon, enquanto os líderes mantêm o limite definido para cada golpe. Os ataques dos líderes causam 65% do dano calculado.

Golpes de Planta podem envenenar e golpes Elétricos podem paralisar, cada um com 25% de chance. Pokémon envenenados perdem 5% do HP máximo ao fim de cada turno, e os paralisados podem perder a ação. A Cura de Status remove essas condições; os Centros Pokémon também as removem ao restaurar a equipe. Vitórias de ginásio não restauram HP nem revivem Pokémon; cada rota oferece um evento opcional, usado uma vez: descanso restaura equipe e reserva, e suprimentos entrega uma Super Poção. O Reviver recupera metade do HP máximo e permite escolher qual Pokémon desmaiado da equipe reviver.

### Indicador de turno

O combate mostra o número do turno, quem escolhe a ação e os Pokémon ativos de
cada lado. Golpes, itens e trocas aceitos fazem o contador avançar. O contador
é gravado com a batalha e restaurado ao continuar.

### Versão jogável pelo terminal

```powershell
mvn package
java -jar target/roleta-kanto-1.0.0.jar --terminal
```

Pela IDE, também é possível executar `MainTerminal` diretamente:

```powershell
mvn -q compile
java -cp target/classes br.com.roletakanto.app.MainTerminal
```

Digite o número da opção e pressione Enter. Você pode escolher o inicial, girar a roleta, usar itens, organizar a equipe e enfrentar os líderes. Use **Salvar partida** para gravar a fase atual, inclusive durante uma batalha. O terminal usa `saves/partida-terminal.dat`.

### Compilar e rodar os testes

```powershell
mvn clean compile
mvn test
```

O comando `mvn test` executa os testes de domínio, controlador, persistência e componentes da interface. A janela completa é iniciada separadamente pela `Main`.

## Estrutura

```text
pokeroulette/
├── pom.xml
├── README.md
└── src/
    ├── main/
    │   ├── java/br/com/roletakanto/
    │   │   ├── app/          # entrada da aplicação
    │   │   ├── controller/   # comandos e coordenação do domínio
    │   │   ├── model/        # estado e regras da campanha
    │   │   │   └── item/     # itens e efeitos específicos
    │   │   ├── persistence/  # armazenamento serializado de partidas
    │   │   ├── service/      # catálogo, dano e decisões da IA
    │   │   ├── util/         # formatação e validações comuns
    │   │   └── view/         # painéis, fluxo e áudio da interface Swing/JavaFX
    │   └── resources/assets/ # áudio, fundos, sprites, ícones e licenças
    └── test/java/br/com/roletakanto/
```

O código fica em `src/main/java`, os recursos visuais e sonoros em `src/main/resources`, os testes em `src/test/java` e a documentação técnica em `docs/`. Consulte também o [PDF da documentação técnica](docs/Documentacao_Projeto.pdf).

Consulte a [documentação completa do projeto](output/pdf/Documentacao_Completa_Projeto.pdf) para a arquitetura, o catálogo de classes e o relatório de testes.
