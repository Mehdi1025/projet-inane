package com.recrutement.ia.referentiel;

import java.text.Normalizer;

public final class NormalisationCompetence {

	private NormalisationCompetence() {
	}

	public static String normaliser(String texte) {
		if (texte == null || texte.isBlank()) {
			return "";
		}
		String sansAccents =
				Normalizer.normalize(texte.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
		return sansAccents
				.toLowerCase()
				.replaceAll("[^a-z0-9+#]+", " ")
				.trim()
				.replaceAll("\\s+", " ");
	}

}