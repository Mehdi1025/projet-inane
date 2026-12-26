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
		BigDecimal scoreTests,
		ScoreCvResponse scoreCv) {

	/** Sans scores (vue candidat). */
	public static CandidatureResponse depuis(Candidature c) {
		return avecScores(c, null, null);
	}

	/** Moyenne des tests (A7) et score CV (M8), vue recruteur / RH. */
	public static CandidatureResponse avecScores(
			Candidature c, BigDecimal scoreTests, ScoreCvResponse scoreCv) {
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
				scoreTests,
				scoreCv);
	}

}