package br.com.roletakanto.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.com.roletakanto.model.AcaoBatalha;
import br.com.roletakanto.model.Batalha;
import br.com.roletakanto.model.Equipe;
import br.com.roletakanto.model.EspeciePokemon;
import br.com.roletakanto.model.Golpe;
import br.com.roletakanto.model.Jogador;
import br.com.roletakanto.model.LiderGinasio;
import br.com.roletakanto.model.Mochila;
import br.com.roletakanto.model.Reserva;
import br.com.roletakanto.model.ResultadoBatalha;
import br.com.roletakanto.model.TipoPokemon;
import br.com.roletakanto.persistence.RepositorioPartidaArquivo;
import br.com.roletakanto.service.CalculadoraDano;
import br.com.roletakanto.service.CatalogoJogo;
import br.com.roletakanto.service.SeletorAcaoIA;

final class TesteTurnoEPp {
  @TempDir Path pasta;

  @Test
  void preservaTurnoEPpDepoisDeGravarERetomarCombate() {
    var catalogo = new CatalogoJogo();
    var repositorio = new RepositorioPartidaArquivo(pasta.resolve("turno.dat"));
    var controlador = new ControladorPartida(catalogo, repositorio, new Random(159));
    controlador.novaPartida("squirtle", "Teste");
    controlador.confirmarBatalha();
    var combate = new ControladorBatalha(controlador.getPartida());
    var batalha = controlador.getPartida().getBatalhaAtual();
    var golpe = batalha.obterAtivoJogador().getEspecie().getGolpes().getLast();

    assertEquals(1, batalha.getNumeroTurno());
    combate.executarGolpe("id-inexistente");
    combate.usarItem("pocao");
    batalha.executarAcao(new AcaoBatalha(null, null));
    assertEquals(1, batalha.getNumeroTurno());
    assertEquals(2, controlador.getPartida().getJogador().getMochila()
        .obterPilhaPorId("pocao").getQuantidade());
    assertEquals(10, batalha.getUsosRestantes(batalha.obterAtivoJogador(), golpe));

    combate.executarGolpe(golpe.getId());
    assertEquals(2, batalha.getNumeroTurno());
    assertEquals(9, batalha.getUsosRestantes(batalha.obterAtivoJogador(), golpe));
    controlador.salvarPartida();

    var reaberto = new ControladorPartida(catalogo, repositorio, new Random(42));
    reaberto.continuarPartida();
    var retomada = reaberto.getPartida().getBatalhaAtual();
    assertEquals(2, retomada.getNumeroTurno());
    assertEquals(9, retomada.getUsosRestantes(retomada.obterAtivoJogador(), golpe));
  }

  @Test
  void liderSemPpRecuaSemRepetirGolpeEEncerraTurno() {
    var investida = new Golpe("investida", "Investida", TipoPokemon.NORMAL, 1, 0);
    var limitado = new Golpe("limitado", "Limitado", TipoPokemon.NORMAL, 4, 1);
    var especieJogador = especie("aliado", investida);
    var especieLider = especie("rival", limitado);
    var equipe = new Equipe();
    equipe.adicionar(especieJogador.criarInstancia());
    var jogador = new Jogador("Teste", equipe, new Reserva(), new Mochila());
    var lider = new LiderGinasio("rival", "Rival", List.of(especieLider), null);
    var batalha = new Batalha(jogador, lider, new CalculadoraDano(), new SeletorAcaoIA());

    var primeiro = batalha.executarAcao(AcaoBatalha.golpe("investida"));
    assertEquals(ResultadoBatalha.EM_ANDAMENTO, primeiro.resultado());
    assertEquals(0, batalha.getUsosRestantes(batalha.getAtivoLider(), limitado));
    int hp = batalha.obterAtivoJogador().getHpAtual();

    var segundo = batalha.executarAcao(AcaoBatalha.golpe("investida"));
    assertEquals(ResultadoBatalha.VITORIA, segundo.resultado());
    assertEquals(2, batalha.getNumeroTurno());
    assertEquals(hp, batalha.obterAtivoJogador().getHpAtual());
    assertTrue(segundo.mensagens().stream().anyMatch(texto -> texto.contains("recuou")));
    batalha.executarAcao(AcaoBatalha.golpe("investida"));
    assertEquals(2, batalha.getNumeroTurno());
  }

  private static EspeciePokemon especie(String nome, Golpe golpe) {
    return new EspeciePokemon(nome, nome, TipoPokemon.NORMAL, 200, 10, 40, 10, List.of(golpe));
  }
}
