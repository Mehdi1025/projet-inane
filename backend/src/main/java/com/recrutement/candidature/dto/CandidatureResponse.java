package com.recrutement.candidature.dto;

import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.StatutCandidature;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Candidature renvoyée par l'API (jamais l'entité JPA directement). */
public record CandidatureResponse(
		UUID id,
		UUID offreId,
		String offreTitre,
		UUID candidatId,
		String candidatNom,
		String candidatEmail,
		StatutCandidature statut,
		String lettreTexte,
		boolean lettrePdf,
		Instant consentementLe,
		Instant createdAt,
		Instant updatedAt,
		BigDecimal scoreTests) {

	/** Sans score (vue candidat). */
	public static CandidatureResponse depuis(Candidature c) {
		return avecScore(c, null);
	}

	/** Avec la moyenne des tests corrigés, sur 100 (vue recruteur / RH, A7). */
	public static CandidatureResponse avecScore(Candidature c, BigDecimal scoreTests) {
		return new CandidatureResponse(
				c.getId(),
				c.getOffre().getId(),
				c.getOffre().getTitre(),
				c.getCandidat().getId(),
				c.getCandidat().getPrenom() + " " + c.getCandidat().getNom(),
				c.getCandidat().getEmail(),
				c.getStatut(),
				c.getLettreTexte(),
				c.getLettreChemin() != null,
				c.getConsentementLe(),
				c.getCreatedAt(),
				c.getUpdatedAt(),
				scoreTests);
	}

}
