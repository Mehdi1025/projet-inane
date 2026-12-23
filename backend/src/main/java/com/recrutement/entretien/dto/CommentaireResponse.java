package com.recrutement.entretien.dto;

import com.recrutement.candidature.StatutCandidature;
import com.recrutement.entretien.Commentaire;
import java.time.Instant;
import java.util.UUID;

/** Commentaire interne, horodaté et signé par son auteur. */
public record CommentaireResponse(
		UUID id,
		UUID candidatureId,
		UUID auteurId,
		String auteurNom,
		StatutCandidature statutCandidature,
		String contenu,
		Instant createdAt) {

	public static CommentaireResponse depuis(Commentaire c) {
		return new CommentaireResponse(
				c.getId(),
				c.getCandidature().getId(),
				c.getAuteur().getId(),
				c.getAuteur().getPrenom() + " " + c.getAuteur().getNom(),
				c.getStatutCandidature(),
				c.getContenu(),
				c.getCreatedAt());
	}

}
