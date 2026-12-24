package com.recrutement.evaluation.dto;

import com.recrutement.evaluation.TypeQuestion;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Copie complète pour le recruteur : réponses du candidat, bonnes réponses, points. */
public record CopieCorrigeeResponse(
		PassageResponse passage,
		int pointsMaxAuto,
		int pointsMaxManuel,
		boolean correctionManuelleTerminee,
		List<QuestionCorrigee> questions) {

	public record QuestionCorrigee(
			UUID questionId,
			int ordre,
			TypeQuestion type,
			String enonce,
			int points,
			List<ChoixCorrige> choix,
			String texteCandidat,
			BigDecimal pointsObtenus) {
	}

	/** coche = choisi par le candidat ; correct = bonne réponse (QCM). */
	public record ChoixCorrige(UUID id, String libelle, boolean correct, boolean coche) {
	}

}
