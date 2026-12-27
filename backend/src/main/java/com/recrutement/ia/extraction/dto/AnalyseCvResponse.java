package com.recrutement.ia.extraction.dto;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recrutement.ia.AnalyseCv;
import com.recrutement.ia.StatutAnalyseCv;
import com.recrutement.ia.extraction.CvStructure;
import java.time.Instant;
import java.util.List;

public record AnalyseCvResponse(
		StatutAnalyseCv statut,
		List<String> competences,
		List<CvStructure.Experience> experiences,
		List<CvStructure.Formation> formations,
		Instant misAJourLe) {

	private static final ObjectMapper MAPPER = new ObjectMapper();

	public static AnalyseCvResponse depuis(AnalyseCv analyse) {
		try {
			List<String> competences = lireListe(analyse.getCompetences(), new TypeReference<>() {});
			List<CvStructure.Experience> experiences =
					lireListe(analyse.getExperiences(), new TypeReference<>() {});
			List<CvStructure.Formation> formations =
					lireListe(analyse.getFormations(), new TypeReference<>() {});
			return new AnalyseCvResponse(
					analyse.getStatut(),
					List.copyOf(competences),
					List.copyOf(experiences),
					List.copyOf(formations),
					analyse.getUpdatedAt());
		}
		catch (Exception ex) {
			throw new IllegalStateException("Impossible de lire l'analyse CV en base.", ex);
		}
	}

	private static <T> List<T> lireListe(String json, TypeReference<List<T>> type) throws Exception {
		if (json == null || json.isBlank()) {
			return List.of();
		}
		return MAPPER.readValue(json, type);
	}
}