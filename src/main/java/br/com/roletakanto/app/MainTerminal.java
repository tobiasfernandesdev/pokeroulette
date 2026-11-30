package br.com.roletakanto.app;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.Scanner;

import br.com.roletakanto.controller.ControladorBatalha;
import br.com.roletakanto.controller.ControladorPartida;
import br.com.roletakanto.model.Batalha;
import br.com.roletakanto.model.ContextoUsoItem;
import br.com.roletakanto.model.Equipe;
import br.com.roletakanto.model.EscolhaEventoRota;
import br.com.roletakanto.model.EspeciePokemon;
import br.com.roletakanto.model.FasePartida;
import br.com.roletakanto.model.Golpe;
import br.com.roletakanto.model.Insignia;
import br.com.roletakanto.model.Jogador;
import br.com.roletakanto.model.LiderGinasio;
import br.com.roletakanto.model.Partida;
import br.com.roletakanto.model.PilhaItem;
import br.com.roletakanto.model.Pokemon;
import br.com.roletakanto.model.ResultadoBatalha;
import br.com.roletakanto.model.ResultadoTurno;
import br.com.roletakanto.model.ResultadoUsoItem;
import br.com.roletakanto.model.StatusPokemon;
import br.com.roletakanto.persistence.RepositorioPartidaArquivo;
import br.com.roletakanto.service.CatalogoJogo;
import br.com.roletakanto.util.FormatadorTexto;

/** Apresenta no terminal o menu, as rotas, a equipe e os combates da campanha. */
public final class MainTerminal {
  private static final Path CAMINHO_SAVE = Path.of("saves", "partida-terminal.dat");

  private final Scanner entrada;
  private final ControladorPartida controlador;
  private final List<EspeciePokemon> iniciais;

  private MainTerminal(Scanner entrada) {
    this.entrada = entrada;
    CatalogoJogo catalogo = new CatalogoJogo();
    controlador = new ControladorPartida(
        catalogo, new RepositorioPartidaArquivo(CAMINHO_SAVE), new Random());
    Map<String, EspeciePokemon> especies = catalogo.carregarEspecies();
    iniciais = List.of(
        especies.get("bulbasaur"), especies.get("charmander"), especies.get("squirtle"));
  }

  public static void main(String[] args) {
    try (Scanner entrada = new Scanner(System.in)) {
      new MainTerminal(entrada).executar();
    } catch (NoSuchElementException fimDaEntrada) {
      System.out.println();
    }
    System.out.println("Até a próxima!");
  }

  private void executar() {
    while (true) {
      Partida atual = controlador.getPartida();
      boolean podeRetomar = atual != null && atual.podeContinuar();
      System.out.println("\n=== Roleta Kanto ===");
      System.out.println("1. Nova partida\n2. Carregar partida salva");
      if (podeRetomar) {
        System.out.println("3. Retomar partida em andamento");
      }
      System.out.println("0. Sair");

      try {
        switch (lerOpcao(podeRetomar ? 3 : 2)) {
          case 0:
            return;
          case 1:
            System.out.println("\nEscolha seu Pokémon inicial.");
            EspeciePokemon inicial = escolherEspecie(iniciais);
            if (inicial == null) {
              continue;
            }
            controlador.novaPartida(inicial.getId());
            break;
          case 2:
            controlador.continuarPartida();
            break;
          case 3:
            break;
          default:
            break;
        }
        jogar(controlador.getPartida());
      } catch (IllegalStateException erro) {
        System.out.println(erro.getMessage());
      }
    }
  }

  private void jogar(Partida partida) {
    ControladorBatalha combate = new ControladorBatalha(partida);
    while (true) {
      try {
        boolean continuar;
        switch (partida.getFase()) {
          case ROTA:
            continuar = mostrarRota(partida);
            break;
          case ORGANIZACAO:
            continuar = organizarEquipe(partida);
            break;
          case BATALHA:
            continuar = jogarTurno(partida, combate);
            break;
          case DERROTA:
          case VITORIA_FINAL:
            mostrarResultado(partida);
            continuar = false;
            break;
          default:
            System.out.println("Fase indisponível no terminal: " + partida.getFase());
            continuar = false;
            break;
        }
        if (!continuar) {
          return;
        }
      } catch (IllegalStateException erro) {
        System.out.println(erro.getMessage());
      }
    }
  }

  private boolean mostrarRota(Partida partida) {
    System.out.printf("%n=== %s (%d/%d) ===%n", partida.getRotaAtual().getNome(),
        partida.getNumeroRotaAtual(), partida.getTotalRotas());
    System.out.printf("Próximo líder: %s | Giros restantes: %d | Insígnias: %d/%d%n",
        partida.getLiderAtual().getNome(), partida.getRotaAtual().getGirosRestantes(),
        partida.getInsignias().size(), partida.getTotalRotas());
    System.out.println("Evento opcional: "
        + (partida.getRotaAtual().eventoOpcionalDisponivel() ? "disponível" : "já utilizado"));
    System.out.print("""
        1. Girar roleta
        2. Abrir mochila
        3. Ver equipe e reserva
        4. Organizar equipe para o ginásio
        5. Evento opcional da rota
        6. Salvar partida
        0. Voltar ao menu
        """);

    switch (lerOpcao(6)) {
      case 0:
        return false;
      case 1:
        System.out.println(controlador.girarRoleta());
        break;
      case 2:
        usarItemNaRota(partida);
        break;
      case 3:
        mostrarEquipeEReserva(partida.getJogador());
        break;
      case 4:
        controlador.navegarParaFase(FasePartida.ORGANIZACAO);
        break;
      case 5:
        usarEventoOpcional();
        break;
      case 6:
        salvar();
        break;
      default:
        break;
    }
    return true;
  }

  private void usarEventoOpcional() {
    System.out.println("""
        Escolha o evento desta rota:
        1. Descansar: restaurar equipe e reserva
        2. Suprimentos: receber uma Super Poção
        0. Voltar
        """);
    switch (lerOpcao(2)) {
      case 1:
        System.out.println(controlador.usarEventoOpcional(EscolhaEventoRota.DESCANSO));
        break;
      case 2:
        System.out.println(controlador.usarEventoOpcional(EscolhaEventoRota.SUPRIMENTOS));
        break;
      default:
        break;
    }
  }

  private void usarItemNaRota(Partida partida) {
    Jogador jogador = partida.getJogador();
    PilhaItem pilha = escolherItem(partida);
    if (pilha == null) {
      return;
    }

    String idItem = pilha.getItem().getId();
    if (CatalogoJogo.ID_POKEBOLA_DOURADA.equals(idItem)) {
      System.out.println(controlador.usarGiroBonus());
      return;
    }

    System.out.println("Escolha um Pokémon da equipe para usar o item.");
    Pokemon alvo = escolherPokemon(jogador.getEquipe().listar());
    if (alvo != null) {
      ResultadoUsoItem resultado =
          jogador.getMochila().usar(idItem, new ContextoUsoItem(partida, null, alvo));
      System.out.println(resultado.mensagem());
    }
  }

  private boolean organizarEquipe(Partida partida) {
    Jogador jogador = partida.getJogador();
    LiderGinasio lider = partida.getLiderAtual();
    boolean podeVoltarParaRota = partida.getRotaAtual().temGiroDisponivel();
    System.out.println("\n=== Preparação para enfrentar " + lider.getNome() + " ===");
    mostrarEquipeEReserva(jogador);
    System.out.print("""
        1. Mover da reserva para a equipe
        2. Mover da equipe para a reserva
        3. Escolher quem começa a batalha
        4. Desafiar líder
        5. Salvar partida
        """);
    if (podeVoltarParaRota) {
      System.out.println("6. Voltar à rota");
    }
    System.out.println("0. Voltar ao menu");

    switch (lerOpcao(podeVoltarParaRota ? 6 : 5)) {
      case 0:
        return false;
      case 1:
        System.out.println("Escolha um Pokémon da reserva.");
        Pokemon pokemon = escolherPokemon(jogador.getReserva().listar());
        if (pokemon != null) {
          controlador.moverParaEquipe(pokemon.getId());
        }
        break;
      case 2:
        System.out.println("Escolha um Pokémon da equipe.");
        pokemon = escolherPokemon(jogador.getEquipe().listar());
        if (pokemon != null) {
          controlador.moverParaReserva(pokemon.getId());
        }
        break;
      case 3:
        escolherPrimeiro(jogador.getEquipe());
        break;
      case 4:
        if (!podeVoltarParaRota || confirmar("Ainda há giros disponíveis. Começar a batalha?")) {
          controlador.confirmarBatalha();
        }
        break;
      case 5:
        salvar();
        break;
      case 6:
        controlador.navegarParaFase(FasePartida.ROTA);
        break;
      default:
        break;
    }
    return true;
  }

  private void escolherPrimeiro(Equipe equipe) {
    System.out.println("Escolha o primeiro Pokémon apto da equipe.");
    List<Pokemon> membros = equipe.listar();
    List<Pokemon> aptos = new ArrayList<>();
    for (Pokemon pokemon : membros) {
      if (pokemon.estaApto()) {
        aptos.add(pokemon);
      }
    }
    Pokemon primeiro = escolherPokemon(aptos);
    if (primeiro != null) {
      equipe.trocarPosicao(0, membros.indexOf(primeiro));
    }
  }

  private boolean jogarTurno(Partida partida, ControladorBatalha combate) {
    Batalha batalha = partida.getBatalhaAtual();
    Pokemon ativo = batalha.obterAtivoJogador();
    System.out.println("\n=== Batalha contra " + batalha.getLider().getNome() + " ===");
    System.out.println("Seu Pokémon: " + descreverPokemon(ativo));
    System.out.println("Adversário: " + descreverPokemon(batalha.getAtivoLider()));
    System.out.print("""
        1. Atacar
        2. Usar item
        3. Trocar Pokémon
        4. Desistir
        5. Salvar partida
        0. Voltar ao menu
        """);

    switch (lerOpcao(5)) {
      case 0:
        return false;
      case 1:
        System.out.println("Escolha um golpe.");
        Golpe golpe = escolherGolpe(ativo.getEspecie().getGolpes(), batalha, ativo);
        if (golpe != null) {
          mostrarTurno(batalha, combate.executarGolpe(golpe.getId()));
        }
        break;
      case 2:
        PilhaItem pilha = escolherItem(partida);
        if (pilha != null) {
          mostrarTurno(batalha, combate.usarItem(pilha.getItem().getId()));
        }
        break;
      case 3:
        System.out.println("Escolha um substituto apto da equipe.");
        List<Pokemon> substitutos = new ArrayList<>();
        for (Pokemon pokemon : partida.getJogador().getEquipe().listar()) {
          if (batalha.podeTrocar(pokemon)) {
            substitutos.add(pokemon);
          }
        }
        Pokemon substituto = escolherPokemon(substitutos);
        if (substituto != null) {
          mostrarTurno(batalha, combate.trocarPokemon(substituto.getId()));
        }
        break;
      case 4:
        if (confirmar("Desistir encerra a campanha. Confirmar?")) {
          combate.desistir();
          System.out.println("Você desistiu da batalha.");
        }
        break;
      case 5:
        salvar();
        break;
      default:
        break;
    }
    return true;
  }

  private static void mostrarTurno(Batalha batalha, ResultadoTurno turno) {
    for (String mensagem : turno.mensagens()) {
      System.out.println(mensagem);
    }
    if (turno.resultado() == ResultadoBatalha.VITORIA) {
      System.out.println("Insígnia conquistada: " + batalha.getLider().getInsignia().nome());
    }
  }

  private void mostrarResultado(Partida partida) {
    if (partida.getFase() == FasePartida.VITORIA_FINAL) {
      System.out.println("\n=== Vitória! Você venceu a campanha. ===");
    } else {
      System.out.println("\n=== Derrota. A campanha terminou. ===");
    }
    List<String> insignias = new ArrayList<>();
    for (Insignia insignia : partida.getInsignias()) {
      insignias.add(insignia.nome());
    }
    String textoInsignias = insignias.isEmpty() ? "nenhuma" : String.join(", ", insignias);
    System.out.println("Insígnias: " + textoInsignias);
    System.out.println("1. Salvar resultado e voltar ao menu\n0. Voltar ao menu");
    if (lerOpcao(1) == 1) {
      salvar();
    }
  }

  private void salvar() {
    controlador.salvarPartida();
    System.out.println("Partida salva em " + CAMINHO_SAVE + ".");
  }

  private PilhaItem escolherItem(Partida partida) {
    System.out.println("\nMochila");
    List<PilhaItem> itens = new ArrayList<>();
    for (PilhaItem pilha : partida.getJogador().getMochila().listar()) {
      if (pilha.getItem().podeUsarEm(partida.getFase())) {
        itens.add(pilha);
      }
    }
    return escolherItem(itens);
  }

  private static void mostrarEquipeEReserva(Jogador jogador) {
    mostrarPokemon("Equipe", jogador.getEquipe().listar());
    mostrarPokemon("Reserva", jogador.getReserva().listar());
  }

  private static void mostrarPokemon(String grupo, List<Pokemon> membros) {
    System.out.println(grupo + (membros.isEmpty() ? " (vazia)" : ":"));
    for (Pokemon pokemon : membros) {
      System.out.println("  " + descreverPokemon(pokemon));
    }
  }

  private static String descreverEspecie(EspeciePokemon especie) {
    return String.format("%s (%s)", especie.getNome(), especie.getTipo());
  }

  private static String descreverPokemon(Pokemon pokemon) {
    return String.format("%s | HP %s%s", descreverEspecie(pokemon.getEspecie()),
        FormatadorTexto.formatarHp(pokemon),
        pokemon.estaApto()
            ? (pokemon.getStatus() == StatusPokemon.NENHUM
                ? ""
                : " | " + pokemon.getStatus().getDescricao())
            : " | desmaiado");
  }

  private static String descreverGolpe(Batalha batalha, Pokemon ativo, Golpe golpe) {
    String descricao = String.format(
        "%s (%s, potência %d)", golpe.getNome(), golpe.getTipo(), golpe.getPotencia());
    if (golpe.ehIlimitado()) {
      return descricao + " | ilimitado";
    }
    return descricao
        + " | usos "
        + batalha.getUsosRestantes(ativo, golpe)
        + "/"
        + batalha.getUsosMaximos(ativo, golpe);
  }

  private EspeciePokemon escolherEspecie(List<EspeciePokemon> opcoes) {
    List<String> descricoes = new ArrayList<>();
    for (EspeciePokemon especie : opcoes) {
      descricoes.add(descreverEspecie(especie));
    }
    int indice = escolherIndice(descricoes);
    return indice < 0 ? null : opcoes.get(indice);
  }

  private Pokemon escolherPokemon(List<Pokemon> opcoes) {
    List<String> descricoes = new ArrayList<>();
    for (Pokemon pokemon : opcoes) {
      descricoes.add(descreverPokemon(pokemon));
    }
    int indice = escolherIndice(descricoes);
    return indice < 0 ? null : opcoes.get(indice);
  }

  private Golpe escolherGolpe(List<Golpe> opcoes, Batalha batalha, Pokemon ativo) {
    List<String> descricoes = new ArrayList<>();
    for (Golpe golpe : opcoes) {
      descricoes.add(descreverGolpe(batalha, ativo, golpe));
    }
    int indice = escolherIndice(descricoes);
    return indice < 0 ? null : opcoes.get(indice);
  }

  private PilhaItem escolherItem(List<PilhaItem> opcoes) {
    List<String> descricoes = new ArrayList<>();
    for (PilhaItem pilha : opcoes) {
      descricoes.add(pilha.getItem().getNome() + " (x" + pilha.getQuantidade() + ")");
    }
    int indice = escolherIndice(descricoes);
    return indice < 0 ? null : opcoes.get(indice);
  }

  private int escolherIndice(List<String> opcoes) {
    if (opcoes.isEmpty()) {
      System.out.println("Nenhuma opção disponível.");
      return -1;
    }
    for (int i = 0; i < opcoes.size(); i++) {
      System.out.printf("%d. %s%n", i + 1, opcoes.get(i));
    }
    System.out.println("0. Voltar");
    int opcao = lerOpcao(opcoes.size());
    return opcao == 0 ? -1 : opcao - 1;
  }

  private boolean confirmar(String pergunta) {
    System.out.println(pergunta);
    System.out.println("1. Confirmar\n0. Cancelar");
    return lerOpcao(1) == 1;
  }

  private int lerOpcao(int maximo) {
    while (true) {
      System.out.print("> ");
      System.out.flush();
      try {
        int opcao = Integer.parseInt(entrada.nextLine().trim());
        if (opcao >= 0 && opcao <= maximo) {
          return opcao;
        }
      } catch (NumberFormatException ignored) {
      }
      System.out.printf("Digite um número de 0 a %d.%n", maximo);
    }
  }
}
