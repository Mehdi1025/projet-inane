package com.recrutement.evaluation.dto;

import com.recrutement.evaluation.EvaluationTest;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TestResponse(
		UUID id,
		String titre,
		String description,
		int dureeMinutes,
		int nombreQuestions,
		int pointsTotal,
		List<QuestionResponse> questions,
		String auteurNom,
		Instant createdAt) {

	public static TestResponse depuis(EvaluationTest t, List<QuestionResponse> questions) {
		return new TestResponse(
				t.getId(),
				t.getTitre(),
				t.getDescription(),
				t.getDureeMinutes(),
				questions.size(),
				questions.stream().mapToInt(QuestionResponse::points).sum(),
				questions,
				t.getAuteur().getPrenom() + " " + t.getAuteur().getNom(),
				t.getCreatedAt());
	}

}
