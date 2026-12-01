package br.com.roletakanto.model.item;

import br.com.roletakanto.model.ContextoUsoItem;
import br.com.roletakanto.model.Item;
import br.com.roletakanto.model.ResultadoUsoItem;

public final class Pocao extends Item {
  private static final int CURA = 25;

  public Pocao(String id, String nome) {
    super(id, nome);
  }

  @Override
  public ResultadoUsoItem usar(ContextoUsoItem contexto) {
    if (contexto == null || contexto.partida() == null) {
      return new ResultadoUsoItem(false, "Partida inválida para usar a Poção.");
    }

    if (!podeUsarEm(contexto.partida().getFase())) {
      return new ResultadoUsoItem(false, "A Poção não pode ser usada nesta fase.");
    }

    if (contexto.alvo() == null) {
      return new ResultadoUsoItem(false, "Selecione um Pokémon para usar a Poção.");
    }

    if (!contexto.alvo().estaApto()) {
      return new ResultadoUsoItem(false, "Pokémon nocauteado não pode ser curado.");
    }

    int recuperado = contexto.alvo().curar(CURA);
    if (recuperado == 0) {
      return new ResultadoUsoItem(false, "O Pokémon já está com HP máximo.");
    }

    return new ResultadoUsoItem(true, "Poção aplicada: " + recuperado + " HP recuperado.");
  }
}
