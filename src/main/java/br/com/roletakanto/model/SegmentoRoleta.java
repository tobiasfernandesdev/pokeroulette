package br.com.roletakanto.model;

import java.io.Serializable;

/** Prêmio e peso de um setor da roleta. */
public record SegmentoRoleta(TipoResultadoRoleta tipo, String idConteudo, int peso)
    implements Serializable {}
