package com.recrutement.evaluation.dto;

import com.recrutement.evaluation.Question;
import com.recrutement.evaluation.TypeQuestion;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Vue recruteur / RH : contient les bonnes réponses (jamais envoyée au candidat). */
public record QuestionResponse(
		UUID id,
		TypeQuestion type,
		String enonce,
		int points,
		List<ChoixResponse> choix,
		String auteurNom,
		Instant createdAt) {

	public static QuestionResponse depuis(Question q, List<ChoixResponse> choix) {
		return new QuestionResponse(
				q.getId(),
				q.getType(),
				q.getEnonce(),
				q.getPoints(),
				choix,
				q.getAuteur().getPrenom() + " " + q.getAuteur().getNom(),
				q.getCreatedAt());
	}

}
