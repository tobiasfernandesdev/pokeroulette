package br.com.roletakanto.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Até três Pokémon ativos. */
public final class Equipe implements Serializable {
  private static final int CAPACIDADE = 3;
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

  public boolean trocarPosicao(int origem, int destino) {
    if (origem < 0 || destino < 0 || origem >= membros.size() || destino >= membros.size()) {
      return false;
    }
    Collections.swap(membros, origem, destino);
    return true;
  }

  public Pokemon obter(int indice) {
    return membros.get(indice);
  }

  public Pokemon obterPorId(String id) {
    for (Pokemon pokemon : membros) {
      if (pokemon.getId().equals(id)) {
        return pokemon;
      }
    }
    return null;
  }

  public List<Pokemon> listar() {
    return List.copyOf(membros);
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

  public boolean podeIniciarBatalha() {
    return contarAptos() > 0;
  }

  public boolean estaCheia() {
    return membros.size() >= CAPACIDADE;
  }

  public Pokemon transferir(String id, Reserva reserva) {
    Pokemon pokemon = obterPorId(id);
    if (pokemon != null && reserva.adicionar(pokemon)) {
      remover(id);
      return pokemon;
    }
    return null;
  }
}
