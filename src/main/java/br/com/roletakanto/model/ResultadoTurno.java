package br.com.roletakanto.model;

import java.io.Serializable;
import java.util.List;

/** Resultado de um turno, com mensagens e estado atualizado do combate. */
public record ResultadoTurno(
    List<String> mensagens, ResultadoBatalha resultado, String idPokemonAtivo)
    implements Serializable {
  public ResultadoTurno {
    mensagens = List.copyOf(mensagens);
  }
}
