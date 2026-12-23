package com.recrutement.ia.referentiel;

import java.util.List;

public record ReferentielCompetences(List<Entree> competences) {

	public record Entree(String libelle, List<String> synonymes) {
	}
}