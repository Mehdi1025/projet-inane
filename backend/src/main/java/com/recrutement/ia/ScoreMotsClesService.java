package com.recrutement.ia;

import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.CandidatureRepository;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.ia.extraction.ExtracteurTexteCv;
import com.recrutement.ia.referentiel.NormalisationCompetence;
import com.recrutement.ia.referentiel.ReferentielCompetencesService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScoreMotsClesService {

	private final CandidatureRepository candidatureRepository;
	private final ScoreCorrespondanceRepository scoreCorrespondanceRepository;
	private final ExtracteurTexteCv extracteurTexteCv;
	private final ReferentielCompetencesService referentielCompetencesService;

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void calculerPourCandidature(UUID candidatureId) {
		candidatureRepository
				.findById(candidatureId)
				.ifPresentOrElse(
						this::calculerEtEnregistrer,
						() -> log.warn(
								"CandidatureDeposeeEvent ignoré pour le score — candidature introuvable id={}",
								candidatureId));
	}

	@Transactional
	public void recalculer(UUID candidatureId) {
		Candidature candidature =
				candidatureRepository
						.findById(candidatureId)
						.orElseThrow(() -> new NotFoundException("Candidature introuvable."));
		calculerEtEnregistrer(candidature);
	}

	void calculerEtEnregistrer(Candidature candidature) {
		List<String> competencesOffre =
				candidature.getOffre().getCompetences() != null
						? candidature.getOffre().getCompetences()
						: List.of();
		String texteCv = extracteurTexteCv.extraireTexte(candidature.getCvChemin());
		ResultatScoreMotsCles resultat = calculer(competencesOffre, texteCv);

		ScoreCorrespondance score =
				scoreCorrespondanceRepository
						.findByCandidature_Id(candidature.getId())
						.orElseGet(ScoreCorrespondance::new);
		score.setCandidature(candidature);
		score.setScoreMotsCles(resultat.score());
		score.setStatut(resultat.statut());
		score.setExplication(resultat.explication());
		score.setCompetencesTrouvees(
				new ArrayList<>(
						resultat.competencesTrouvees() != null
								? resultat.competencesTrouvees()
								: List.of()));
		score.setCompetencesManquantes(
				new ArrayList<>(
						resultat.competencesManquantes() != null
								? resultat.competencesManquantes()
								: List.of()));
		scoreCorrespondanceRepository.save(score);
	}

	public ResultatScoreMotsCles calculer(List<String> competencesOffre, String texteCv) {
		List<String> attendues =
				competencesOffre.stream()
						.filter(c -> c != null && !c.isBlank())
						.map(String::trim)
						.distinct()
						.toList();

		if (attendues.isEmpty()) {
			return new ResultatScoreMotsCles(
					null,
					StatutScore.SANS_COMPETENCES,
					"Aucune compétence attendue sur l'offre : pas de score.",
					List.of(),
					List.of());
		}

		String texteNormalise = NormalisationCompetence.normaliser(texteCv);
		if (texteNormalise.isBlank()) {
			List<String> manquantes =
					attendues.stream()
							.map(referentielCompetencesService::libellePourCompetenceOffre)
							.toList();
			return new ResultatScoreMotsCles(
					null,
					StatutScore.CV_ILLISIBLE,
					"Le texte du CV n'a pas pu être lu (PDF scanné ou illisible).",
					List.of(),
					manquantes);
		}

		List<String> trouvees = new ArrayList<>();
		List<String> manquantes = new ArrayList<>();

		for (String competence : attendues) {
			String libelle = referentielCompetencesService.libellePourCompetenceOffre(competence);
			if (competencePresente(competence, texteNormalise)) {
				trouvees.add(libelle);
			}
			else {
				manquantes.add(libelle);
			}
		}

		int score = Math.round(100f * trouvees.size() / attendues.size());
		String explication = formaterExplication(trouvees, manquantes);
		return new ResultatScoreMotsCles(
				score, StatutScore.CALCULE, explication, trouvees, manquantes);
	}

	private boolean competencePresente(String competenceOffre, String texteCvNormalise) {
		Set<String> termes = referentielCompetencesService.termesRecherche(competenceOffre);
		return termes.stream().anyMatch(terme -> texteContientTerme(texteCvNormalise, terme));
	}

	public static boolean texteContientTerme(String texteCvNormalise, String terme) {
		if (terme == null || terme.isBlank()) {
			return false;
		}
		int index = texteCvNormalise.indexOf(terme);
		while (index >= 0) {
			boolean debutOk =
					index == 0 || !Character.isLetterOrDigit(texteCvNormalise.charAt(index - 1));
			int finIndex = index + terme.length();
			boolean finOk =
					finIndex >= texteCvNormalise.length()
							|| !Character.isLetterOrDigit(texteCvNormalise.charAt(finIndex));
			if (debutOk && finOk) {
				return true;
			}
			index = texteCvNormalise.indexOf(terme, index + 1);
		}
		return false;
	}

	private static String formaterExplication(List<String> trouvees, List<String> manquantes) {
		String trouveesTexte =
				trouvees.isEmpty() ? "aucune" : trouvees.stream().collect(Collectors.joining(", "));
		String manquantesTexte =
				manquantes.isEmpty() ? "aucune" : manquantes.stream().collect(Collectors.joining(", "));
		return "Compétences trouvées : "
				+ trouveesTexte
				+ ". Manquantes : "
				+ manquantesTexte
				+ ".";
	}

	public record ResultatScoreMotsCles(
			Integer score,
			StatutScore statut,
			String explication,
			List<String> competencesTrouvees,
			List<String> competencesManquantes) {
	}

}