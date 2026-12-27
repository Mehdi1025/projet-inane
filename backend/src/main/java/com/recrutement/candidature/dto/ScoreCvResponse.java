package com.recrutement.candidature.dto;

import com.recrutement.ia.ScoreCorrespondance;
import com.recrutement.ia.StatutScore;
import java.util.List;

/** Score de correspondance CV / offre (M8). Jamais renvoyé au candidat. */
public record ScoreCvResponse(
		Integer score,
		StatutScore statut,
		List<String> competencesTrouvees,
		List<String> competencesManquantes,
		String explication) {

	public static ScoreCvResponse depuis(ScoreCorrespondance s) {
		return new ScoreCvResponse(
				s.getScoreMotsCles(),
				s.getStatut(),
				List.copyOf(s.getCompetencesTrouvees()),
				List.copyOf(s.getCompetencesManquantes()),
				s.getExplication());
	}

}