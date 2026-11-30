package br.com.roletakanto.service;

import java.io.Serializable;
import java.util.Comparator;
import java.util.List;

import br.com.roletakanto.model.AcaoBatalha;
import br.com.roletakanto.model.Batalha;
import br.com.roletakanto.model.Golpe;
import br.com.roletakanto.model.Pokemon;

/** Escolhe golpes e trocas para as equipes controladas pelos líderes. */
public final class SeletorAcaoIA implements Serializable {
    private static final long serialVersionUID = 1L;

    private final CalculadoraDano calculadora;

    public SeletorAcaoIA(){
        this.calculadora = new CalculadoraDano();
    }

    public SeletorAcaoIA(CalculadoraDano calculadora) {
        this.calculadora = calculadora;
    }

    public AcaoBatalha escolher(Batalha batalha) {
        if(batalha == null) {
            return AcaoBatalha.desistir();
        }

        Pokemon ativoIA = batalha.getAtivoLider();
        Pokemon ativoJogador = batalha.obterAtivoJogador();

        if(ativoIA == null || !ativoIA.estaApto()) {
            for (Pokemon pokemon : batalha.getEquipeLider()) {
                if (pokemon.estaApto()) {
                    return AcaoBatalha.troca(pokemon.getId());
                }
            }
            return AcaoBatalha.desistir();
        }

        Golpe golpeEscolhido = ativoIA.getEspecie().getGolpes().stream()
            .filter(golpe -> batalha.possuiUsoDisponivel(ativoIA, golpe))
            .max(Comparator.comparingInt(golpe -> calculadora.calcular(ativoIA, ativoJogador, golpe)))
            .orElse(null);
        if (golpeEscolhido == null) {
            return AcaoBatalha.desistir();
        }

        return AcaoBatalha.golpe(golpeEscolhido.getId());
    }

    public Golpe escolherGolpe(Pokemon ataPokemon, Pokemon defPokemon) {
        if(ataPokemon == null || ataPokemon.getEspecie() == null) {
            return null;
        }

        List<Golpe> golpes = ataPokemon.getEspecie().getGolpes();
        if(golpes == null || golpes.isEmpty()) {
            return null;
        }

        if(defPokemon == null) {
            return golpes.get(0);
        }

        Golpe melhorGolpe = null;
        int maiorDano = Integer.MIN_VALUE;
        for (Golpe golpe : golpes) {
            int dano = calculadora.calcular(ataPokemon, defPokemon, golpe);
            if (melhorGolpe == null || dano > maiorDano) {
                melhorGolpe = golpe;
                maiorDano = dano;
            }
        }
        return melhorGolpe;
    }
}
