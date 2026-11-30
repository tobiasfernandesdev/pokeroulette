package br.com.roletakanto.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

import br.com.roletakanto.service.CalculadoraDano;
import br.com.roletakanto.service.CatalogoJogo;
import br.com.roletakanto.service.SeletorAcaoIA;

/** Mantém os combatentes, os usos dos golpes e a resolução de cada turno. */
public final class Batalha implements Serializable {
  private static final long serialVersionUID = -8646141289541610378L;
  private static final int USOS_MAXIMOS_GOLPE_JOGADOR = 10;
  private static final double MULTIPLICADOR_DANO_LIDER = 0.65;

  private final Partida partida;
  private final Jogador jogador;
  private final LiderGinasio lider;
  private final CalculadoraDano calculadora;
  private final SeletorAcaoIA ia;
  private final Random random;
  private final List<Pokemon> equipeLider;
  private final Map<String, Integer> usosRestantesGolpes = new HashMap<>();
  private Pokemon ativoJogador;
  private Pokemon ativoLider;
  private boolean desistiu;
  private boolean liderDesistiu;
  private int turnosConcluidos;

  public Batalha(Jogador jogador, LiderGinasio lider, CalculadoraDano calculadora, SeletorAcaoIA ia) {
    this(null, jogador, lider, calculadora, ia, new Random());
  }

  public Batalha(
      Partida partida,
      Jogador jogador,
      LiderGinasio lider,
      CalculadoraDano calculadora,
      SeletorAcaoIA ia) {
    this(partida, jogador, lider, calculadora, ia, new Random());
  }

  public Batalha(
      Partida partida,
      Jogador jogador,
      LiderGinasio lider,
      CalculadoraDano calculadora,
      SeletorAcaoIA ia,
      Random random) {
    this.partida = partida;
    this.jogador = Objects.requireNonNull(jogador, "O jogador da batalha é obrigatório.");
    this.lider = Objects.requireNonNull(lider, "O líder de ginásio é obrigatório.");
    this.calculadora =
        Objects.requireNonNull(calculadora, "A calculadora de dano é obrigatória.");
    this.ia = Objects.requireNonNull(ia, "O seletor de ação da IA é obrigatório.");
    this.random = Objects.requireNonNull(random, "O gerador aleatório é obrigatório.");

    this.equipeLider = List.copyOf(lider.criarEquipeDeBatalha());
    this.ativoJogador = encontrarProximoApto(jogador.getEquipe().listar());
    this.ativoLider = encontrarProximoApto(equipeLider);
  }

  private String chaveGolpe(Pokemon pokemon, Golpe golpe) {
    return pokemon.getId() + ":" + golpe.getId();
  }

  public boolean possuiUsoDisponivel(Pokemon pokemon, Golpe golpe) {
    if (pokemon == null || golpe == null) {
      return false;
    }
    if (golpe.ehIlimitado()) {
      return true;
    }
    return getUsosRestantes(pokemon, golpe) > 0;
  }

  public int getUsosMaximos(Pokemon pokemon, Golpe golpe) {
    if (pokemon == null || golpe == null || golpe.ehIlimitado()) {
      return 0;
    }
    return pertenceAoJogador(pokemon)
        ? USOS_MAXIMOS_GOLPE_JOGADOR
        : golpe.getUsosMaximos();
  }

  private boolean pertenceAoJogador(Pokemon pokemon) {
    return jogador.getEquipe().listar().contains(pokemon);
  }

  public int getUsosRestantes(Pokemon pokemon, Golpe golpe) {
    if (pokemon == null || golpe == null || golpe.ehIlimitado()) {
      return 0;
    }
    String chave = chaveGolpe(pokemon, golpe);
    if (!usosRestantesGolpes.containsKey(chave)) {
      usosRestantesGolpes.put(chave, getUsosMaximos(pokemon, golpe));
    }
    return usosRestantesGolpes.get(chave);
  }

  private void consumirUsoGolpe(Pokemon pokemon, Golpe golpe) {
    if (pokemon == null || golpe == null || golpe.ehIlimitado()) {
      return;
    }
    String chave = chaveGolpe(pokemon, golpe);
    int restantes = getUsosRestantes(pokemon, golpe);
    usosRestantesGolpes.put(chave, Math.max(0, restantes - 1));
  }

  public ResultadoTurno executarAcao(AcaoBatalha acao) {
    List<String> mensagens = new ArrayList<>();

    if (acao == null || acao.tipo() == null) {
      return criarResultadoInvalido("Ação inválida.");
    }

    if (!batalhaEmAndamento()) {
      return criarResultadoInvalido("A batalha já foi encerrada.");
    }

    switch (acao.tipo()) {
      case DESISTIR:
        return processarDesistenciaJogador(mensagens);
      case TROCA:
        return processarTrocaJogador(acao, mensagens);
      case ITEM:
        return processarItemJogador(acao, mensagens);
      case GOLPE:
        return processarGolpeGeral(acao, mensagens);
      default:
        return criarResultadoInvalido("Ação inválida.");
    }
  }

  public int getNumeroTurno() {
    return batalhaEmAndamento() ? turnosConcluidos + 1 : Math.max(1, turnosConcluidos);
  }

  private ResultadoTurno processarDesistenciaJogador(List<String> mensagens) {
    this.desistiu = true;
    turnosConcluidos++;
    mensagens.add(jogador.getNome() + " desistiu da batalha.");
    return new ResultadoTurno(mensagens, ResultadoBatalha.DERROTA, getIdAtivoJogador());
  }

  private ResultadoTurno processarTrocaJogador(AcaoBatalha acao, List<String> mensagens) {
    Pokemon escolhido = jogador.getEquipe().obterPorId(acao.idAlvo());

    if (!podeTrocar(escolhido)) {
      return criarResultadoInvalido("Não foi possível trocar para esse Pokémon.");
    }

    trocarAtivo(escolhido);
    mensagens.add(jogador.getNome() + " enviou " + ativoJogador.getEspecie().getNome() + "!");

    executarTurnoIA(mensagens);
    return finalizarTurno(mensagens);
  }

  private ResultadoTurno processarItemJogador(AcaoBatalha acao, List<String> mensagens) {
    Pokemon alvoItem = alvoDoItem(acao.idAlvo(), acao.idPokemon());

    if (alvoItem == null) {
      return criarResultadoInvalido("Nenhum Pokémon válido para usar o item.");
    }

    ContextoUsoItem contexto = new ContextoUsoItem(partida, this, alvoItem);
    ResultadoUsoItem uso = jogador.getMochila().usar(acao.idAlvo(), contexto);
    mensagens.add(uso.mensagem());

    if (!uso.sucesso()) {
      return new ResultadoTurno(mensagens, verificarResultado(), getIdAtivoJogador());
    }
    executarTurnoIA(mensagens);
    return finalizarTurno(mensagens);
  }

  private ResultadoTurno processarGolpeGeral(AcaoBatalha acao, List<String> mensagens) {
    Pokemon jogadorAtivo = obterAtivoJogador();
    Pokemon liderAtivo = getAtivoLider();

    if (jogadorAtivo == null || !jogadorAtivo.estaApto()) {
      return criarResultadoInvalido("Nenhum Pokémon apto para atacar.");
    }
    if (liderAtivo == null || !liderAtivo.estaApto()) {
      return finalizarTurno(mensagens);
    }

    Golpe golpeJogador = buscarGolpe(jogadorAtivo, acao.idAlvo());
    if (golpeJogador == null) {
      return criarResultadoInvalido("Golpe inválido.");
    }
    if (!possuiUsoDisponivel(jogadorAtivo, golpeJogador)) {
      return criarResultadoInvalido(
          "O golpe " + golpeJogador.getNome() + " não tem mais usos restantes.");
    }

    AcaoBatalha acaoIA = ia.escolher(this);
    resolverOrdemDeAtaque(golpeJogador, acaoIA, mensagens);
    return finalizarTurno(mensagens);
  }

  private void resolverOrdemDeAtaque(Golpe golpeJogador, AcaoBatalha acaoIA, List<String> mensagens) {
    boolean iaFazAcaoNaoOfensiva =
        acaoIA != null
            && (acaoIA.tipo() == TipoAcaoBatalha.TROCA || acaoIA.tipo() == TipoAcaoBatalha.DESISTIR);
    boolean jogadorMaisRapido =
        ativoJogador.getEspecie().getVelocidade() >= ativoLider.getEspecie().getVelocidade();

    if (iaFazAcaoNaoOfensiva || !jogadorMaisRapido) {
      executarAcaoIA(acaoIA, mensagens);
      if (batalhaEmAndamento()
          && ativoJogador != null
          && ativoJogador.estaApto()
          && ativoLider != null
          && ativoLider.estaApto()) {
        aplicarGolpe(ativoJogador, ativoLider, golpeJogador, mensagens);
      }
    } else {
      aplicarGolpe(ativoJogador, ativoLider, golpeJogador, mensagens);
      if (batalhaEmAndamento()
          && ativoLider != null
          && ativoLider.estaApto()
          && ativoJogador != null
          && ativoJogador.estaApto()) {
        executarAcaoIA(acaoIA, mensagens);
      }
    }
  }

  private void executarTurnoIA(List<String> mensagens) {
    if (!batalhaEmAndamento()) {
      return;
    }
    AcaoBatalha acaoIA = ia.escolher(this);
    executarAcaoIA(acaoIA, mensagens);
  }

  private void executarAcaoIA(AcaoBatalha acaoIA, List<String> mensagens) {
    if (acaoIA == null || !batalhaEmAndamento()) {
      return;
    }

    switch (acaoIA.tipo()) {
      case DESISTIR:
        processarDesistenciaIA(mensagens);
        break;
      case TROCA:
        processarTrocaIA(acaoIA, mensagens);
        break;
      case GOLPE:
        processarGolpeIA(acaoIA, mensagens);
        break;
      case ITEM:
        break;
      default:
        break;
    }
  }

  private void processarDesistenciaIA(List<String> mensagens) {
    liderDesistiu = true;
    mensagens.add(lider.getNome() + " ficou sem opções e recuou!");
  }

  private void processarTrocaIA(AcaoBatalha acaoIA, List<String> mensagens) {
    Pokemon proximo = null;
    for (Pokemon pokemon : equipeLider) {
      if (pokemon.getId().equals(acaoIA.idAlvo()) && pokemon.estaApto()) {
        proximo = pokemon;
        break;
      }
    }
    if (proximo == null) {
      proximo = encontrarProximoApto(equipeLider);
    }

    if (proximo != null) {
      ativoLider = proximo;
      mensagens.add(lider.getNome() + " enviou " + ativoLider.getEspecie().getNome() + "!");
    }
  }

  private void processarGolpeIA(AcaoBatalha acaoIA, List<String> mensagens) {
    if (ativoLider != null
        && ativoLider.estaApto()
        && ativoJogador != null
        && ativoJogador.estaApto()) {
      Golpe golpeIA = buscarGolpe(ativoLider, acaoIA.idAlvo());
      if (golpeIA == null || !possuiUsoDisponivel(ativoLider, golpeIA)) {
        Golpe golpeEscolhido = null;
        for (Golpe golpe : ativoLider.getEspecie().getGolpes()) {
          if (possuiUsoDisponivel(ativoLider, golpe)) {
            golpeEscolhido = golpe;
            break;
          }
        }
        golpeIA = golpeEscolhido;
      }

      if (golpeIA != null) {
        aplicarGolpe(ativoLider, ativoJogador, golpeIA, mensagens);
      } else {
        processarDesistenciaIA(mensagens);
      }
    }
  }

  private void aplicarGolpe(
      Pokemon atacante, Pokemon defensor, Golpe golpe, List<String> mensagens) {
    if (atacante == null || defensor == null || golpe == null || !atacante.estaApto()) {
      return;
    }

    consumirUsoGolpe(atacante, golpe);
    if (atacante.getStatus() == StatusPokemon.PARALISADO && random.nextInt(100) < 25) {
      mensagens.add(atacante.getEspecie().getNome() + " está paralisado e não conseguiu agir!");
      return;
    }

    int danoBase = calculadora.calcular(atacante, defensor, golpe);
    int dano =
        pertenceAoJogador(atacante)
            ? danoBase
            : Math.max(1, (int) Math.round(danoBase * MULTIPLICADOR_DANO_LIDER));
    defensor.receberDano(dano);

    mensagens.add(
        String.format(
            "%s usou %s e causou %d de dano em %s!",
            atacante.getEspecie().getNome(),
            golpe.getNome(),
            dano,
            defensor.getEspecie().getNome()));

    adicionarMensagemEfetividade(golpe, defensor, mensagens);
    if (defensor.estaApto()
        && golpe.getChanceStatus() > 0
        && golpe.getStatusInfligido() != StatusPokemon.NENHUM
        && defensor.getStatus() == StatusPokemon.NENHUM
        && random.nextInt(100) < golpe.getChanceStatus()
        && defensor.aplicarStatus(golpe.getStatusInfligido())) {
      mensagens.add(
          defensor.getEspecie().getNome()
              + " ficou "
              + defensor.getStatus().getDescricao()
              + "!");
    }

    if (!defensor.estaApto()) {
      mensagens.add(defensor.getEspecie().getNome() + " desmaiou!");
    }
  }

  private void adicionarMensagemEfetividade(
      Golpe golpe, Pokemon defensor, List<String> mensagens) {
    double mult = calculadora.multiplicador(golpe.getTipo(), defensor.getEspecie().getTipo());
    if (mult > 1.0) {
      mensagens.add("Foi super efetivo!");
    } else if (mult < 1.0) {
      mensagens.add("Não foi muito efetivo...");
    }
  }

  private ResultadoTurno finalizarTurno(List<String> mensagens) {
    turnosConcluidos++;
    if (!liderDesistiu) {
      aplicarDanoDeStatus(ativoJogador, mensagens);
      aplicarDanoDeStatus(ativoLider, mensagens);
      substituirPokemonDesmaiado(ativoLider, equipeLider, lider.getNome(), true, mensagens);
      substituirPokemonDesmaiado(
          ativoJogador, jogador.getEquipe().listar(), jogador.getNome(), false, mensagens);
    }

    ResultadoBatalha resultado = verificarResultado();

    if (resultado == ResultadoBatalha.VITORIA) {
      mensagens.add("Vitória contra " + lider.getNome() + "!");
    } else if (resultado == ResultadoBatalha.DERROTA) {
      mensagens.add("Todos os seus Pokémon desmaiaram!");
    }

    return new ResultadoTurno(mensagens, resultado, getIdAtivoJogador());
  }

  private void aplicarDanoDeStatus(Pokemon pokemon, List<String> mensagens) {
    if (pokemon == null
        || !pokemon.estaApto()
        || pokemon.getStatus() != StatusPokemon.ENVENENADO) {
      return;
    }
    int dano = Math.max(1, pokemon.getHpMaximo() / 20);
    pokemon.receberDano(dano);
    mensagens.add(pokemon.getEspecie().getNome() + " sofreu " + dano + " de dano por envenenamento.");
    if (!pokemon.estaApto()) {
      mensagens.add(pokemon.getEspecie().getNome() + " desmaiou!");
    }
  }

  private void substituirPokemonDesmaiado(
      Pokemon ativo,
      List<Pokemon> equipe,
      String nomeTreinador,
      boolean isLider,
      List<String> mensagens) {
    if (ativo != null && !ativo.estaApto()) {
      Pokemon proximo = encontrarProximoApto(equipe);
      if (proximo != null) {
        if (isLider) {
          ativoLider = proximo;
        } else {
          ativoJogador = proximo;
        }
        mensagens.add(nomeTreinador + " enviou " + proximo.getEspecie().getNome() + "!");
      }
    }
  }

  public boolean podeTrocar(Pokemon pokemon) {
    return pokemon != null
        && pokemon.estaApto()
        && ativoJogador != null
        && !pokemon.getId().equals(ativoJogador.getId())
        && jogador.getEquipe().listar().contains(pokemon);
  }

  public void trocarAtivo(Pokemon pokemon) {
    if (podeTrocar(pokemon)) {
      this.ativoJogador = pokemon;
    }
  }

  public ResultadoBatalha verificarResultado() {
    if (desistiu || !jogador.possuiPokemonApto()) {
      return ResultadoBatalha.DERROTA;
    }

    boolean liderTemApto = false;
    for (Pokemon pokemon : equipeLider) {
      if (pokemon.estaApto()) {
        liderTemApto = true;
        break;
      }
    }
    if (liderDesistiu || !liderTemApto) {
      return ResultadoBatalha.VITORIA;
    }

    return ResultadoBatalha.EM_ANDAMENTO;
  }

  public Pokemon obterAtivoJogador() {
    if (ativoJogador == null || !ativoJogador.estaApto()) {
      ativoJogador = encontrarProximoApto(jogador.getEquipe().listar());
    }
    return ativoJogador;
  }

  public Pokemon getAtivoLider() {
    if (ativoLider == null || !ativoLider.estaApto()) {
      ativoLider = encontrarProximoApto(equipeLider);
    }
    return ativoLider;
  }

  public Pokemon alvoDoItem(String idItem) {
    return alvoDoItem(idItem, null);
  }

  public Pokemon alvoDoItem(String idItem, String idPokemon) {
    if (idItem == null || idItem.isBlank()) {
      return null;
    }

    if (idItem.equalsIgnoreCase(CatalogoJogo.ID_REVIVER)) {
      List<Pokemon> alvos = alvosPossiveisDoItem(idItem);
      if (idPokemon == null) {
        return alvos.isEmpty() ? null : alvos.getFirst();
      }
      for (Pokemon pokemon : alvos) {
        if (pokemon.getId().equals(idPokemon)) {
          return pokemon;
        }
      }
      return null;
    }

    Pokemon atual = obterAtivoJogador();
    return (atual != null && atual.estaApto()) ? atual : null;
  }

  public List<Pokemon> alvosPossiveisDoItem(String idItem) {
    if (idItem == null || idItem.isBlank()) {
      return List.of();
    }

    List<Pokemon> alvos = new ArrayList<>();
    if (idItem.equalsIgnoreCase(CatalogoJogo.ID_REVIVER)) {
      for (Pokemon pokemon : jogador.getEquipe().listar()) {
        if (!pokemon.estaApto()) {
          alvos.add(pokemon);
        }
      }
      return List.copyOf(alvos);
    }

    Pokemon atual = obterAtivoJogador();
    return atual != null && atual.estaApto() ? List.of(atual) : List.of();
  }

  private Pokemon encontrarProximoApto(List<Pokemon> lista) {
    for (Pokemon pokemon : lista) {
      if (pokemon.estaApto()) {
        return pokemon;
      }
    }
    return null;
  }

  private Golpe buscarGolpe(Pokemon pokemon, String idGolpe) {
    if (pokemon == null || idGolpe == null) {
      return null;
    }
    for (Golpe golpe : pokemon.getEspecie().getGolpes()) {
      if (golpe.getId().equals(idGolpe)) {
        return golpe;
      }
    }
    return null;
  }

  private ResultadoTurno criarResultadoInvalido(String mensagem) {
    return new ResultadoTurno(List.of(mensagem), verificarResultado(), getIdAtivoJogador());
  }

  private boolean batalhaEmAndamento() {
    return verificarResultado() == ResultadoBatalha.EM_ANDAMENTO;
  }

  private String getIdAtivoJogador() {
    Pokemon ativo = obterAtivoJogador();
    return ativo != null ? ativo.getId() : null;
  }

  public List<Pokemon> getEquipeLider() {
    return equipeLider;
  }

  public LiderGinasio getLider() {
    return lider;
  }
}
