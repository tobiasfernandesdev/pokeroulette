package br.com.roletakanto.model.item;

import br.com.roletakanto.model.ContextoUsoItem;
import br.com.roletakanto.model.Item;
import br.com.roletakanto.model.ResultadoUsoItem;

public final class Reviver extends Item {
  public Reviver(String id, String nome) {
    super(id, nome);
  }

  @Override
  public ResultadoUsoItem usar(ContextoUsoItem contexto) {
    if (contexto == null || contexto.partida() == null) {
      return new ResultadoUsoItem(false, "Partida inválida para usar o Reviver.");
    }

    if (!podeUsarEm(contexto.partida().getFase())) {
      return new ResultadoUsoItem(false, "O Reviver não pode ser usado nesta fase.");
    }

    if (contexto.alvo() == null) {
      return new ResultadoUsoItem(false, "Selecione um Pokémon para usar o Reviver.");
    }

    if (contexto.alvo().estaApto()) {
      return new ResultadoUsoItem(false, "O Pokémon já está ativo.");
    }

    boolean aplicado = contexto.alvo().reviver(contexto.alvo().getHpMaximo() / 2);
    return new ResultadoUsoItem(
        aplicado,
        aplicado ? "Reviver aplicado." : "Não foi possível reviver o Pokémon.");
  }
}
