package br.com.roletakanto.model;

import java.io.Serializable;

/** Insígnia conquistada ao vencer um líder de ginásio. */
public record Insignia(String id, String nome, String caminhoImagem) implements Serializable {}
