package com.recrutement.evaluation.dto;

import com.recrutement.evaluation.PassageTest;
import com.recrutement.evaluation.StatutPassageTest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Un test envoyé à un candidat (scores remplis par la correction, A7). */
public record PassageResponse(
		UUID id,
		UUID testId,
		String testTitre,
		int dureeMinutes,
		UUID candidatureId,
		String candidatNom,
		String offreTitre,
		Instant dateLimite,
		Instant debutLe,
		Instant finPrevue,
		Instant finLe,
		StatutPassageTest statut,
		Integer scoreAuto,
		Integer scoreManuel,
		BigDecimal scoreTotal) {

	public static PassageResponse depuis(PassageTest p) {
		var candidature = p.getCandidature();
		return new PassageResponse(
				p.getId(),
				p.getTest().getId(),
				p.getTest().getTitre(),
				p.getTest().getDureeMinutes(),
				candidature.getId(),
				candidature.getCandidat().getPrenom() + " " + candidature.getCandidat().getNom(),
				candidature.getOffre().getTitre(),
				p.getDateLimite(),
				p.getDebutLe(),
				p.getDebutLe() == null ? null : p.getDebutLe().plusSeconds(p.getTest().getDureeMinutes() * 60L),
				p.getFinLe(),
				p.getStatut(),
				p.getScoreAuto(),
				p.getScoreManuel(),
				p.getScoreTotal());
	}

}
