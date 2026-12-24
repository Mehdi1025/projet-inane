package com.recrutement.evaluation.dto;

import com.recrutement.evaluation.TypeQuestion;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Ce que voit le candidat pendant le test : JAMAIS les bonnes réponses. */
public record CopieCandidatResponse(
		UUID passageId,
		String titre,
		String description,
		int dureeMinutes,
		Instant debutLe,
		Instant finPrevue,
		List<QuestionCandidat> questions) {

	public record QuestionCandidat(UUID id, int ordre, TypeQuestion type, String enonce, int points, List<ChoixCandidat> choix) {
	}

	public record ChoixCandidat(UUID id, String libelle) {
	}

}
