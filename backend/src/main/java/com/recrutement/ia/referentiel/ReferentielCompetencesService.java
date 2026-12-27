package com.recrutement.ia.referentiel;

import com.recrutement.ia.ScoreMotsClesService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ReferentielCompetencesService {

	private final ObjectMapper objectMapper = new ObjectMapper();
	private final Resource referentielResource;

	private final Map<String, Set<String>> termesDuGroupe = new HashMap<>();
	private final Map<String, String> libelleAfficheParTerme = new HashMap<>();

	public ReferentielCompetencesService(
			@Value("classpath:ia/referentiel-competences.json") Resource referentielResource) {
		this.referentielResource = referentielResource;
	}

	@PostConstruct
	void charger() throws IOException {
		try (InputStream in = referentielResource.getInputStream()) {
			ReferentielCompetences referentiel = objectMapper.readValue(in, ReferentielCompetences.class);
			indexer(referentiel.competences());
			log.info("Référentiel compétences chargé — {} entrées", referentiel.competences().size());
		}
	}

	public void indexer(List<ReferentielCompetences.Entree> entrees) {
		termesDuGroupe.clear();
		libelleAfficheParTerme.clear();
		for (ReferentielCompetences.Entree entree : entrees) {
			Set<String> groupe = new HashSet<>();
			groupe.add(NormalisationCompetence.normaliser(entree.libelle()));
			if (entree.synonymes() != null) {
				for (String synonyme : entree.synonymes()) {
					groupe.add(NormalisationCompetence.normaliser(synonyme));
				}
			}
			groupe.remove("");
			String libelle = entree.libelle();
			for (String terme : groupe) {
				termesDuGroupe.put(terme, groupe);
				libelleAfficheParTerme.put(terme, libelle);
			}
		}
	}

	public Set<String> termesRecherche(String competenceOffre) {
		String normalise = NormalisationCompetence.normaliser(competenceOffre);
		if (normalise.isEmpty()) {
			return Set.of();
		}
		return termesDuGroupe.getOrDefault(normalise, Set.of(normalise));
	}

	public String libellePourCompetenceOffre(String competenceOffre) {
		String normalise = NormalisationCompetence.normaliser(competenceOffre);
		return libelleAfficheParTerme.getOrDefault(normalise, competenceOffre.trim());
	}

	/** Résolution pour les libellés renvoyés par l'extraction CV (M7). */
	public String libellePourCompetenceExtraite(String competenceExtraite) {
		if (competenceExtraite == null || competenceExtraite.isBlank()) {
			return "";
		}
		String normalise = NormalisationCompetence.normaliser(competenceExtraite);
		if (normalise.isEmpty()) {
			return "";
		}
		if (libelleAfficheParTerme.containsKey(normalise)) {
			return libelleAfficheParTerme.get(normalise);
		}
		String meilleurLibelle = null;
		int meilleureLongueur = 0;
		for (Map.Entry<String, String> entree : libelleAfficheParTerme.entrySet()) {
			String terme = entree.getKey();
			if (ScoreMotsClesService.texteContientTerme(normalise, terme)
					&& terme.length() > meilleureLongueur) {
				meilleurLibelle = entree.getValue();
				meilleureLongueur = terme.length();
			}
		}
		if (meilleurLibelle != null) {
			return meilleurLibelle;
		}
		return competenceExtraite.trim();
	}

}