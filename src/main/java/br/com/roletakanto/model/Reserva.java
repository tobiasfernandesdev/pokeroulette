package br.com.roletakanto.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Armazena até seis Pokémon fora da equipe. */
public final class Reserva implements Serializable {
  private static final int CAPACIDADE = 6;
  private final List<Pokemon> membros = new ArrayList<>();

  public boolean adicionar(Pokemon pokemon) {
    if (estaCheia() || pokemon == null) {
      return false;
    }
    return membros.add(pokemon);
  }

  public Pokemon remover(String id) {
    Pokemon pokemon = obterPorId(id);
    if (pokemon != null) {
      membros.remove(pokemon);
    }
    return pokemon;
  }

  public List<Pokemon> listar() {
    return List.copyOf(membros);
  }

  public Pokemon obterPorId(String id) {
    for (Pokemon pokemon : membros) {
      if (pokemon.getId().equals(id)) {
        return pokemon;
      }
    }
    return null;
  }

  public boolean estaCheia() {
    return membros.size() >= CAPACIDADE;
  }

  public int contarAptos() {
    int total = 0;
    for (Pokemon pokemon : membros) {
      if (pokemon.estaApto()) {
        total++;
      }
    }
    return total;
  }

  public Pokemon transferir(String id, Equipe equipe) {
    Pokemon pokemon = obterPorId(id);
    if (pokemon != null && equipe.adicionar(pokemon)) {
      remover(id);
      return pokemon;
    }
    return null;
  }
}
