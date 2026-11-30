package br.com.roletakanto.service;

import java.io.Serializable;

import br.com.roletakanto.model.Golpe;
import br.com.roletakanto.model.Pokemon;
import br.com.roletakanto.model.TipoPokemon;

/** Calcula dano e efetividade de golpes usando atributos e tipos. */
public final class CalculadoraDano implements Serializable {
  private static final long serialVersionUID = 1L;

  public int calcular(Pokemon atacante, Pokemon defensor, Golpe golpe) {
    if (atacante == null || defensor == null || golpe == null) {
      return 0;
    }

    int ataque = atacante.getEspecie().getAtaque();
    int defesa = Math.max(1, defensor.getEspecie().getDefesa());
    int potencia = golpe.getPotencia();

    double stab = (golpe.getTipo() == atacante.getEspecie().getTipo()) ? 1.5 : 1.0;
    double multTipo = multiplicador(golpe.getTipo(), defensor.getEspecie().getTipo());

    double danoBase = (((double) potencia * ataque) / defesa) * 0.5;
    int danoFinal = (int) Math.round(danoBase * stab * multTipo);

    return Math.max(1, danoFinal);
  }

  public double multiplicador(TipoPokemon atacante, TipoPokemon defensor) {
    if (atacante == null || defensor == null) {
      return 1.0;
    }

    switch (atacante) {
      case FOGO:
        if (defensor == TipoPokemon.PLANTA) {
          return 2.0;
        }
        if (defensor == TipoPokemon.FOGO
            || defensor == TipoPokemon.AGUA
            || defensor == TipoPokemon.ROCHA) {
          return 0.5;
        }
        return 1.0;
      case AGUA:
        if (defensor == TipoPokemon.FOGO || defensor == TipoPokemon.ROCHA) {
          return 2.0;
        }
        if (defensor == TipoPokemon.AGUA || defensor == TipoPokemon.PLANTA) {
          return 0.5;
        }
        return 1.0;
      case PLANTA:
        if (defensor == TipoPokemon.AGUA || defensor == TipoPokemon.ROCHA) {
          return 2.0;
        }
        if (defensor == TipoPokemon.FOGO
            || defensor == TipoPokemon.PLANTA
            || defensor == TipoPokemon.VOADOR) {
          return 0.5;
        }
        return 1.0;
      case ELETRICO:
        if (defensor == TipoPokemon.AGUA || defensor == TipoPokemon.VOADOR) {
          return 2.0;
        }
        if (defensor == TipoPokemon.PLANTA || defensor == TipoPokemon.ELETRICO) {
          return 0.5;
        }
        return 1.0;
      case ROCHA:
        if (defensor == TipoPokemon.FOGO || defensor == TipoPokemon.VOADOR) {
          return 2.0;
        }
        if (defensor == TipoPokemon.ROCHA) {
          return 0.5;
        }
        return 1.0;
      case VOADOR:
        return defensor == TipoPokemon.PLANTA ? 2.0 : 1.0;
      case NORMAL:
        return defensor == TipoPokemon.ROCHA ? 0.5 : 1.0;
      default:
        return 1.0;
    }
  }
}
