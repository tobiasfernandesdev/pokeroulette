package br.com.roletakanto.controller;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

import br.com.roletakanto.model.Batalha;
import br.com.roletakanto.model.ContextoUsoItem;
import br.com.roletakanto.model.Equipe;
import br.com.roletakanto.model.EscolhaEventoRota;
import br.com.roletakanto.model.EspeciePokemon;
import br.com.roletakanto.model.FasePartida;
import br.com.roletakanto.model.Item;
import br.com.roletakanto.model.Jogador;
import br.com.roletakanto.model.Mochila;
import br.com.roletakanto.model.Partida;
import br.com.roletakanto.model.Pokemon;
import br.com.roletakanto.model.Reserva;
import br.com.roletakanto.model.ResultadoRoleta;
import br.com.roletakanto.model.ResultadoUsoItem;
import br.com.roletakanto.model.Rota;
import br.com.roletakanto.model.TipoEvento;
import br.com.roletakanto.persistence.RepositorioPartida;
import br.com.roletakanto.persistence.RepositorioPartidaArquivo;
import br.com.roletakanto.service.CalculadoraDano;
import br.com.roletakanto.service.CatalogoJogo;
import br.com.roletakanto.service.SeletorAcaoIA;

public final class ControladorPartida {
  private final CatalogoJogo catalogo;
  private final RepositorioPartida repositorio;
  private final Random random;
  private final Map<String, EspeciePokemon> especies;
  private final Map<String, Item> itens;
  private Partida partida;

  public ControladorPartida() {
    this(
        new CatalogoJogo(),
        new RepositorioPartidaArquivo(Path.of("saves", "partida.dat")),
        new Random());
  }

  public ControladorPartida(CatalogoJogo catalogo, Random random) {
    this(catalogo, new RepositorioPartidaArquivo(Path.of("saves", "partida.dat")), random);
  }

  public ControladorPartida(
      CatalogoJogo catalogo, RepositorioPartida repositorio, Random random) {
    if (catalogo == null || repositorio == null || random == null) {
      throw new IllegalArgumentException(
          "Catálogo, repositório e gerador aleatório são obrigatórios.");
    }

    this.catalogo = catalogo;
    this.repositorio = repositorio;
    this.random = random;
    this.especies = catalogo.carregarEspecies();
    Map<String, Item> itensPorId = new HashMap<>();
    for (Item item : catalogo.criarItens()) {
      if (itensPorId.put(item.getId(), item) != null) {
        throw new IllegalStateException("ID de item duplicado: " + item.getId());
      }
    }
    this.itens = Collections.unmodifiableMap(itensPorId);
  }

  public void novaPartida(String idInicial) {
    novaPartida(idInicial, "Jogador");
  }

  public void novaPartida(String idInicial, String nomeJogador) {
    if (nomeJogador == null || nomeJogador.isBlank()) {
      throw new IllegalArgumentException("O nome do jogador é obrigatório.");
    }
    Item pocao = itens.get(CatalogoJogo.ID_POCAO);
    Mochila mochila = new Mochila();
    if (pocao == null) {
      throw new IllegalStateException("Item de poção não encontrado no catálogo.");
    }
    mochila.adicionar(pocao, 2);

    EspeciePokemon inicial = especies.get(idInicial);
    if (inicial == null) {
      throw new IllegalArgumentException("Pokémon inicial inexistente: " + idInicial);
    }

    Equipe equipe = new Equipe();
    equipe.adicionar(inicial.criarInstancia());
    Jogador jogador = new Jogador(nomeJogador.trim(), equipe, new Reserva(), mochila);
    partida = Partida.nova(jogador, catalogo.criarRotas(random), catalogo.criarLideres());
  }

  public Partida getPartida() {
    return partida;
  }

  public String girarRoleta() {
    return girarRoletaComResultado().mensagem();
  }

  public ResultadoGiro girarRoletaComResultado() {
    if (partida == null) {
      return ResultadoGiro.falha("Inicie uma partida antes de girar a roleta.");
    }
    if (!partida.podeContinuar()) {
      return ResultadoGiro.falha(
          "A partida terminou. Inicie uma nova para continuar jogando.");
    }
    if (partida.getFase() != FasePartida.ROTA) {
      return ResultadoGiro.falha("A roleta só pode ser girada durante a fase de rota.");
    }

    Rota rota = partida.getRotaAtual();
    if (!rota.temGiroDisponivel()) {
      return ResultadoGiro.falha("Sem giros disponíveis em " + rota.getNome() + ".");
    }

    rota.registrarGiro();
    ResultadoRoleta resultado = rota.getRoleta().sortear();
    String mensagem = aplicarResultado(resultado);

    return ResultadoGiro.sucesso(
        resultado,
        "Resultado: " + mensagem + System.lineSeparator()
            + "Giros restantes: " + rota.getGirosRestantes());
  }

  private String aplicarResultado(ResultadoRoleta resultado) {
    switch (resultado.tipo()) {
      case POKEMON:
        return aplicarPokemon(resultado.idConteudo());
      case ITEM:
        return aplicarItem(resultado.idConteudo());
      case EVENTO:
        return aplicarEvento();
      default:
        return "Resultado da roleta inválido.";
    }
  }

  private String aplicarPokemon(String idEspecie) {
    EspeciePokemon especie = especies.get(idEspecie);
    if (especie == null) {
      return "Pokémon sorteado inexistente: " + idEspecie + ".";
    }

    Pokemon pokemon = especie.criarInstancia();
    Jogador jogador = partida.getJogador();
    if (jogador.getEquipe().adicionar(pokemon)) {
      return especie.getNome() + " foi adicionado à equipe.";
    }
    if (jogador.getReserva().adicionar(pokemon)) {
      return especie.getNome() + " foi enviado para a reserva.";
    }

    return adicionarPocaoComoConversao(especie.getNome());
  }

  private String aplicarItem(String idItem) {
    Item item = itens.get(idItem);
    if (item == null) {
      return "Item sorteado inexistente: " + idItem + ".";
    }

    if (partida.getJogador().getMochila().adicionar(item, 1)) {
      return item.getNome() + " foi adicionado à mochila.";
    }
    return "A mochila está cheia; " + item.getNome() + " não foi recebido.";
  }

  private String aplicarEvento() {
    TipoEvento evento = TipoEvento.values()[random.nextInt(TipoEvento.values().length)];
    switch (evento) {
      case CENTRO:
        Jogador jogador = partida.getJogador();
        jogador.restaurarEquipeNoCentro();
        for (Pokemon pokemon : jogador.getReserva().listar()) {
          pokemon.restaurarParaCentro();
        }
        return "Evento Centro: todos os Pokémon foram restaurados.";
      case RECOMPENSA:
        Item pocao = itens.get(CatalogoJogo.ID_POCAO);
        if (pocao == null) {
          throw new IllegalStateException("Item de poção não encontrado no catálogo.");
        }
        return aplicarItem(CatalogoJogo.ID_POCAO)
            .replace(" foi adicionado à mochila.", " (recompensa da rota).");
      case CAMINHO_VAZIO:
        return "Evento Caminho Vazio: nada aconteceu.";
      default:
        return "Evento inválido.";
    }
  }

  public String usarEventoOpcional(EscolhaEventoRota escolha) {
    if (partida == null) {
      return "Inicie uma partida antes de visitar o evento da rota.";
    }
    if (!partida.podeContinuar() || partida.getFase() != FasePartida.ROTA) {
      return "O evento opcional só pode ser visitado durante uma rota.";
    }
    if (escolha == null) {
      return "Escolha uma opção para o evento da rota.";
    }

    Rota rota = partida.getRotaAtual();
    if (!rota.eventoOpcionalDisponivel()) {
      return "O evento opcional desta rota já foi utilizado.";
    }

    Jogador jogador = partida.getJogador();
    switch (escolha) {
      case DESCANSO:
        jogador.restaurarEquipeNoCentro();
        for (Pokemon pokemon : jogador.getReserva().listar()) {
          pokemon.restaurarParaCentro();
        }
        rota.registrarEventoOpcional();
        return "Descanso: equipe e reserva foram restauradas.";
      case SUPRIMENTOS:
        Item superPocao = itens.get(CatalogoJogo.ID_SUPER_POCAO);
        if (superPocao == null) {
          throw new IllegalStateException("Item de Super Poção não encontrado no catálogo.");
        }
        if (!jogador.getMochila().adicionar(superPocao, 1)) {
          return "A mochila está cheia; o evento não foi consumido.";
        }
        rota.registrarEventoOpcional();
        return "Suprimentos: uma Super Poção foi adicionada à mochila.";
      default:
        return "Escolha uma opção válida para o evento da rota.";
    }
  }

  private String adicionarPocaoComoConversao(String nomePokemon) {
    Item pocao = itens.get(CatalogoJogo.ID_POCAO);
    if (pocao != null && partida.getJogador().getMochila().adicionar(pocao, 1)) {
      return "Equipe e reserva cheias. " + nomePokemon + " foi convertido em uma Poção.";
    }
    return "Equipe, reserva e mochila cheias. " + nomePokemon + " não foi recebido.";
  }

  public String usarGiroBonus() {
    if (partida == null) {
      return "Inicie uma partida antes de usar a Pokébola Dourada.";
    }
    if (!partida.podeContinuar()) {
      return "A partida terminou. Inicie uma nova para continuar jogando.";
    }
    if (partida.getFase() != FasePartida.ROTA) {
      return "A Pokébola Dourada só pode ser usada durante a fase de rota.";
    }

    ResultadoUsoItem resultado =
        partida
            .getJogador()
            .getMochila()
            .usar(
                CatalogoJogo.ID_POKEBOLA_DOURADA,
                new ContextoUsoItem(partida, null, null));
    if (!resultado.sucesso()) {
      return resultado.mensagem();
    }

    return resultado.mensagem() + " Giros restantes: " + partida.getRotaAtual().getGirosRestantes();
  }

  public ResultadoUsoItem usarItemNaRota(String idItem, Pokemon alvo) {
    if (partida == null || partida.getFase() != FasePartida.ROTA) {
      return new ResultadoUsoItem(false, "Abra a mochila dentro de uma rota.");
    }
    Jogador jogador = partida.getJogador();
    if (alvo != null && !jogador.getEquipe().listar().contains(alvo)) {
      return new ResultadoUsoItem(false, "Selecione um Pokémon da equipe.");
    }
    return jogador.getMochila().usar(idItem, new ContextoUsoItem(partida, null, alvo));
  }

  public void moverParaEquipe(String idPokemon) {
    validarReorganizacaoEquipe("mover um Pokémon para a equipe");
    if (partida
            .getJogador()
            .getReserva()
            .transferir(idPokemon, partida.getJogador().getEquipe())
        == null) {
      throw new IllegalStateException("Não foi possível mover o Pokémon para a equipe.");
    }
  }

  public void moverParaReserva(String idPokemon) {
    validarReorganizacaoEquipe("mover um Pokémon para a reserva");
    Equipe equipe = partida.getJogador().getEquipe();
    Pokemon alvo = equipe.obterPorId(idPokemon);
    if (alvo != null && alvo.estaApto() && equipe.contarAptos() <= 1) {
      throw new IllegalStateException("A equipe precisa manter ao menos um Pokémon apto.");
    }
    if (equipe.transferir(idPokemon, partida.getJogador().getReserva()) == null) {
      throw new IllegalStateException("Não foi possível mover o Pokémon para a reserva.");
    }
  }

  private void validarReorganizacaoEquipe(String acao) {
    if (partida == null) {
      throw new IllegalStateException("Inicie uma partida antes de " + acao + ".");
    }
    if (!partida.podeContinuar()) {
      throw new IllegalStateException("A partida terminou. Inicie uma nova para continuar jogando.");
    }
    if (partida.getFase() != FasePartida.ROTA && partida.getFase() != FasePartida.ORGANIZACAO) {
      throw new IllegalStateException(
          "Só é possível " + acao + " durante a rota ou organização.");
    }
  }

  public void confirmarBatalha() {
    if (partida == null) {
      throw new IllegalStateException("Inicie uma partida antes de confirmar a batalha.");
    }
    prepararBatalhaAtual();
  }

  private void prepararBatalhaAtual() {
    partida.iniciarBatalha();
    criarBatalhaAtual();
  }

  private void criarBatalhaAtual() {
    Batalha batalha =
        new Batalha(
            partida,
            partida.getJogador(),
            partida.getLiderAtual(),
            new CalculadoraDano(),
            new SeletorAcaoIA());
    partida.definirBatalhaAtual(batalha);
  }

  public void navegarParaFase(FasePartida fase) {
    if (partida == null) {
      throw new IllegalStateException("Inicie uma partida antes de navegar entre fases.");
    }
    if (fase == null) {
      throw new IllegalArgumentException("A fase de destino não pode ser nula.");
    }

    partida.validarEstado();

    switch (fase) {
      case ROTA:
        if (partida.getFase() == FasePartida.ORGANIZACAO) {
          partida.voltarParaRota();
        } else if (partida.getFase() != FasePartida.ROTA) {
          throw new IllegalStateException(
              "Não é possível ir para ROTA a partir da fase " + partida.getFase() + ".");
        }
        break;
      case ORGANIZACAO:
        if (partida.getFase() == FasePartida.ROTA) {
          partida.iniciarOrganizacao();
        } else if (partida.getFase() != FasePartida.ORGANIZACAO) {
          throw new IllegalStateException(
              "Não é possível ir para ORGANIZAÇÃO a partir da fase " + partida.getFase() + ".");
        }
        break;
      case BATALHA:
        if (partida.getFase() != FasePartida.BATALHA) {
          prepararBatalhaAtual();
        } else if (partida.getBatalhaAtual() == null) {
          criarBatalhaAtual();
        }
        break;
      case MENU:
      case ESCOLHA_INICIAL:
      case VITORIA_GINASIO:
      case DERROTA:
      case VITORIA_FINAL:
        if (partida.getFase() != fase) {
          throw new IllegalStateException(
              "Não é possível transicionar manualmente para a fase " + fase + ".");
        }
        break;
      default:
        break;
    }
  }

  public void continuarPartida() {
    continuarPartida(repositorio);
  }

  public void continuarPartida(RepositorioPartida origem) {
    try {
      Optional<Partida> partidaSalva = origem.carregar();
      if (!partidaSalva.isPresent()) {
        throw new IllegalStateException("Nenhuma gravação encontrada para continuar.");
      }
      Partida partidaCarregada = partidaSalva.get();

      partidaCarregada.validarEstado();
      Partida anterior = this.partida;
      try {
        this.partida = partidaCarregada;
        navegarParaFase(partidaCarregada.getFase());
      } catch (RuntimeException erro) {
        this.partida = anterior;
        throw erro;
      }
    } catch (IOException e) {
      throw new IllegalStateException("Não foi possível carregar a gravação salva.", e);
    }
  }

  public void salvarPartida() {
    salvarPartida(repositorio);
  }

  public void salvarPartida(RepositorioPartida destino) {
    if (partida == null) {
      throw new IllegalStateException("Inicie uma partida antes de salvar.");
    }

    partida.validarEstado();

    try {
      destino.salvar(partida);
    } catch (IOException e) {
      throw new IllegalStateException("Não foi possível salvar a partida.", e);
    }
  }
}
