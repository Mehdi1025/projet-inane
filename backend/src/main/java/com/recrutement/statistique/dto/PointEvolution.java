package com.recrutement.statistique.dto;

/** Nombre de candidatures déposées pendant un mois (format "2026-12"), pour la courbe d'évolution (A8). */
public record PointEvolution(String mois, long candidatures) {
}
