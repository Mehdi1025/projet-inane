package com.recrutement.ia.extraction;

import java.util.List;

public record CvStructure(
		List<String> competences, List<Experience> experiences, List<Formation> formations) {

	public record Experience(
			String poste, String entreprise, String debut, String fin, String description) {
	}

	public record Formation(String diplome, String etablissement, String annee) {
	}
}