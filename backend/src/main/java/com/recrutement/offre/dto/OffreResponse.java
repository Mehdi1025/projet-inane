package com.recrutement.offre.dto;

import com.recrutement.offre.Offre;
import com.recrutement.offre.StatutOffre;
import com.recrutement.offre.TypeContrat;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Offre renvoyée par l'API (jamais l'entité JPA directement). */
public record OffreResponse(
		UUID id,
		String titre,
		String description,
		String lieu,
		TypeContrat typeContrat,
		BigDecimal salaireMin,
		BigDecimal salaireMax,
		List<String> competences,
		StatutOffre statut,
		UUID recruteurId,
		String recruteurNom,
		Instant publieeLe,
		Instant createdAt,
		Instant updatedAt) {

	public static OffreResponse depuis(Offre offre) {
		return new OffreResponse(
				offre.getId(),
				offre.getTitre(),
				offre.getDescription(),
				offre.getLieu(),
				offre.getTypeContrat(),
				offre.getSalaireMin(),
				offre.getSalaireMax(),
				offre.getCompetences() == null ? List.of() : List.copyOf(offre.getCompetences()),
				offre.getStatut(),
				offre.getRecruteur().getId(),
				offre.getRecruteur().getPrenom() + " " + offre.getRecruteur().getNom(),
				offre.getPublieeLe(),
				offre.getCreatedAt(),
				offre.getUpdatedAt());
	}

}
