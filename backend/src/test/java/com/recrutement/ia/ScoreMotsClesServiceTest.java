package com.recrutement.ia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.CandidatureRepository;
import com.recrutement.ia.extraction.ExtracteurTexteCv;
import com.recrutement.ia.referentiel.ReferentielCompetences;
import com.recrutement.ia.referentiel.ReferentielCompetencesService;
import com.recrutement.offre.Offre;
import com.recrutement.support.Fabrique;
import com.recrutement.utilisateur.Role;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ScoreMotsClesServiceTest {

	private ReferentielCompetencesService referentielCompetencesService;
	private ScoreMotsClesService service;
	private ScoreCorrespondanceRepository scoreCorrespondanceRepository;

	@BeforeEach
	void setUp() throws Exception {
		referentielCompetencesService = new ReferentielCompetencesService(null);
		referentielCompetencesService.indexer(
				new ReferentielCompetences(
								List.of(
										new ReferentielCompetences.Entree("Java", List.of()),
										new ReferentielCompetences.Entree("JavaScript", List.of("JS")),
										new ReferentielCompetences.Entree("Gestion d'équipe", List.of()),
										new ReferentielCompetences.Entree("Spring Boot", List.of("Spring"))))
						.competences());

		scoreCorrespondanceRepository = mock(ScoreCorrespondanceRepository.class);
		service =
				new ScoreMotsClesService(
						mock(CandidatureRepository.class),
						scoreCorrespondanceRepository,
						mock(ExtracteurTexteCv.class),
						referentielCompetencesService);
	}

	@Test
	void synonymeJsComptePourJavaScript() {
		var resultat = service.calculer(List.of("JavaScript"), "Développeur JS senior depuis 5 ans");

		assertThat(resultat.statut()).isEqualTo(StatutScore.CALCULE);
		assertThat(resultat.score()).isEqualTo(100);
		assertThat(resultat.competencesTrouvees()).containsExactly("JavaScript");
		assertThat(resultat.competencesManquantes()).isEmpty();
	}

	@Test
	void accentsIgnoresPourLaRecherche() {
		var resultat =
				service.calculer(
						List.of("Gestion d'équipe"),
						"Experience en gestion d equipe pluridisciplinaire");

		assertThat(resultat.statut()).isEqualTo(StatutScore.CALCULE);
		assertThat(resultat.score()).isEqualTo(100);
		assertThat(resultat.competencesTrouvees()).containsExactly("Gestion d'équipe");
	}

	@Test
	void offreSansCompetencesPasDeScore() {
		var resultat = service.calculer(List.of(), "CV quelconque");

		assertThat(resultat.score()).isNull();
		assertThat(resultat.statut()).isEqualTo(StatutScore.SANS_COMPETENCES);
		assertThat(resultat.explication()).isEqualTo("Aucune compétence attendue sur l'offre : pas de score.");
	}

	@Test
	void cvIllisiblePasDeScore() {
		var resultat = service.calculer(List.of("Java", "Python"), "");

		assertThat(resultat.score()).isNull();
		assertThat(resultat.statut()).isEqualTo(StatutScore.CV_ILLISIBLE);
		assertThat(resultat.competencesTrouvees()).isEmpty();
		assertThat(resultat.competencesManquantes()).containsExactlyInAnyOrder("Java", "Python");
	}

	@Test
	void javaNeMatchePasJavaScript() {
		var resultat = service.calculer(List.of("Java"), "Développeur JavaScript");

		assertThat(resultat.statut()).isEqualTo(StatutScore.CALCULE);
		assertThat(resultat.score()).isZero();
		assertThat(resultat.competencesTrouvees()).isEmpty();
		assertThat(resultat.competencesManquantes()).containsExactly("Java");
	}

	@Test
	void termeMultiMotsRespecteLesLimitesDeMots() {
		var resultat = service.calculer(List.of("Gestion d'équipe"), "xgestion d equipe");

		assertThat(resultat.statut()).isEqualTo(StatutScore.CALCULE);
		assertThat(resultat.score()).isZero();
		assertThat(resultat.competencesTrouvees()).isEmpty();
		assertThat(resultat.competencesManquantes()).containsExactly("Gestion d'équipe");
	}

	@Test
	void scorePartiel() {
		var resultat =
				service.calculer(
						List.of("JavaScript", "Spring Boot", "Gestion d'équipe"),
						"Développeur JavaScript confirmé");

		assertThat(resultat.statut()).isEqualTo(StatutScore.CALCULE);
		assertThat(resultat.score()).isEqualTo(33);
		assertThat(resultat.competencesTrouvees()).containsExactly("JavaScript");
		assertThat(resultat.competencesManquantes())
				.containsExactlyInAnyOrder("Spring Boot", "Gestion d'équipe");
	}

	@Test
	void calculerEtEnregistrerSauvegardeLeDetail() {
		ExtracteurTexteCv extracteur = mock(ExtracteurTexteCv.class);
		service =
				new ScoreMotsClesService(
						mock(CandidatureRepository.class),
						scoreCorrespondanceRepository,
						extracteur,
						referentielCompetencesService);

		var recruteur = Fabrique.utilisateur(Role.RECRUTEUR);
		Offre offre = Fabrique.offre(recruteur, com.recrutement.offre.StatutOffre.PUBLIEE);
		offre.setCompetences(new ArrayList<>(List.of("JavaScript", "Spring Boot")));
		var candidat = Fabrique.utilisateur(Role.CANDIDAT);
		Candidature candidature = Fabrique.candidature(offre, candidat, com.recrutement.candidature.StatutCandidature.RECUE);
		when(extracteur.extraireTexte(candidature.getCvChemin()))
				.thenReturn("Développeur JavaScript et Spring");
		when(scoreCorrespondanceRepository.findByCandidature_Id(candidature.getId()))
				.thenReturn(Optional.empty());
		when(scoreCorrespondanceRepository.save(any(ScoreCorrespondance.class)))
				.thenAnswer(i -> i.getArgument(0));

		service.calculerEtEnregistrer(candidature);

		ArgumentCaptor<ScoreCorrespondance> captor = ArgumentCaptor.forClass(ScoreCorrespondance.class);
		verify(scoreCorrespondanceRepository).save(captor.capture());
		ScoreCorrespondance enregistre = captor.getValue();
		assertThat(enregistre.getStatut()).isEqualTo(StatutScore.CALCULE);
		assertThat(enregistre.getScoreMotsCles()).isEqualTo(100);
		assertThat(enregistre.getCompetencesTrouvees())
				.containsExactlyInAnyOrder("JavaScript", "Spring Boot");
		assertThat(enregistre.getCompetencesManquantes()).isEmpty();
	}

}