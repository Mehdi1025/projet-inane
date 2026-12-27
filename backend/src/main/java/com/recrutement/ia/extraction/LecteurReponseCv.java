package com.recrutement.ia.extraction;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.recrutement.ia.referentiel.NormalisationCompetence;
import com.recrutement.ia.referentiel.ReferentielCompetencesService;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Parse et nettoie la réponse JSON du LLM (sans dépendance Spring). */
public class LecteurReponseCv {

	private static final int MAX_COMPETENCES = 30;
	private static final int MAX_EXPERIENCES = 15;
	private static final int MAX_FORMATIONS = 10;
	private static final String FIN_PRESENT = "present";

	private static final Set<String> FINS_EN_COURS =
			Set.of(
					"present",
					"aujourd hui",
					"actuel",
					"en cours",
					"now",
					"today",
					"actuellement");

	private final ReferentielCompetencesService referentielCompetencesService;
	private final ObjectMapper objectMapper = new ObjectMapper();

	public LecteurReponseCv(ReferentielCompetencesService referentielCompetencesService) {
		this.referentielCompetencesService = referentielCompetencesService;
	}

	public CvStructure lire(String reponseBrute) {
		if (reponseBrute == null || reponseBrute.isBlank()) {
			throw new ReponseIaInvalideException("Réponse IA vide.");
		}
		String json = isolerPremierObjetJson(reponseBrute);
		CvStructure brut;
		try {
			brut = objectMapper.readValue(json, CvStructure.class);
		}
		catch (Exception ex) {
			throw new ReponseIaInvalideException("JSON d'extraction CV invalide.", ex);
		}
		List<String> competences = nettoyerCompetences(brut.competences());
		List<CvStructure.Experience> experiences = nettoyerExperiences(brut.experiences());
		List<CvStructure.Formation> formations = nettoyerFormations(brut.formations());
		if (competences.isEmpty() && experiences.isEmpty() && formations.isEmpty()) {
			throw new ReponseIaInvalideException("Réponse IA sans donnée exploitable.");
		}
		return new CvStructure(competences, experiences, formations);
	}

	static String isolerPremierObjetJson(String texte) {
		int debut = texte.indexOf('{');
		if (debut < 0) {
			throw new ReponseIaInvalideException("Aucun objet JSON dans la réponse IA.");
		}
		int profondeur = 0;
		for (int i = debut; i < texte.length(); i++) {
			char c = texte.charAt(i);
			if (c == '{') {
				profondeur++;
			}
			else if (c == '}') {
				profondeur--;
				if (profondeur == 0) {
					return texte.substring(debut, i + 1);
				}
			}
		}
		throw new ReponseIaInvalideException("Objet JSON incomplet dans la réponse IA.");
	}

	private List<String> nettoyerCompetences(List<String> competences) {
		if (competences == null) {
			return List.of();
		}
		Set<String> uniques = new LinkedHashSet<>();
		for (String competence : competences) {
			if (competence == null || competence.isBlank()) {
				continue;
			}
			String libelle =
					referentielCompetencesService.libellePourCompetenceExtraite(competence.trim());
			if (libelle.isBlank()) {
				continue;
			}
			String cle = libelle.toLowerCase(Locale.ROOT);
			boolean dejaPresent =
					uniques.stream().anyMatch(c -> c.toLowerCase(Locale.ROOT).equals(cle));
			if (!dejaPresent) {
				uniques.add(libelle);
			}
			if (uniques.size() >= MAX_COMPETENCES) {
				break;
			}
		}
		return new ArrayList<>(uniques);
	}

	private List<CvStructure.Experience> nettoyerExperiences(List<CvStructure.Experience> experiences) {
		if (experiences == null) {
			return List.of();
		}
		return experiences.stream()
				.filter(e -> e != null && e.poste() != null && !e.poste().isBlank())
				.map(
						e ->
								new CvStructure.Experience(
										e.poste().trim(),
										nettoyerTexte(e.entreprise()),
										nettoyerTexte(e.debut()),
										normaliserFinExperience(e.fin()),
										nettoyerTexte(e.description())))
				.limit(MAX_EXPERIENCES)
				.collect(Collectors.toList());
	}

	private List<CvStructure.Formation> nettoyerFormations(List<CvStructure.Formation> formations) {
		if (formations == null) {
			return List.of();
		}
		return formations.stream()
				.filter(f -> f != null && f.diplome() != null && !f.diplome().isBlank())
				.map(
						f ->
								new CvStructure.Formation(
										f.diplome().trim(),
										nettoyerTexte(f.etablissement()),
										nettoyerTexte(f.annee())))
				.limit(MAX_FORMATIONS)
				.collect(Collectors.toList());
	}

	private static String nettoyerTexte(String valeur) {
		if (valeur == null || valeur.isBlank()) {
			return null;
		}
		return valeur.trim();
	}

	static String normaliserFinExperience(String fin) {
		if (fin == null || fin.isBlank()) {
			return null;
		}
		String nettoye = fin.trim();
		String cle = NormalisationCompetence.normaliser(nettoye);
		if (FINS_EN_COURS.contains(cle)) {
			return FIN_PRESENT;
		}
		return nettoye;
	}
}