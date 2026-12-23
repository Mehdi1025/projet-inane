package com.recrutement.ia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.recrutement.candidature.CandidatureRepository;
import com.recrutement.ia.extraction.ExtracteurTexteCv;
import com.recrutement.ia.referentiel.ReferentielCompetences;
import com.recrutement.ia.referentiel.ReferentielCompetencesService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ScoreMotsClesServiceTest {

	private ReferentielCompetencesService referentielCompetencesService;
	private ScoreMotsClesService service;

	@BeforeEach
	void setUp() throws Exception {
		referentielCompetencesService = new ReferentielCompetencesService(null);
		referentielCompetencesService.indexer(
				new ReferentielCompetences(
								List.of(
										new ReferentielCompetences.Entree("JavaScript", List.of("JS")),
										new ReferentielCompetences.Entree("Gestion d'équipe", List.of()),
										new ReferentielCompetences.Entree("Spring Boot", List.of("Spring"))))
						.competences());

		service =
				new ScoreMotsClesService(
						mock(CandidatureRepository.class),
						mock(ScoreCorrespondanceRepository.class),
						mock(ExtracteurTexteCv.class),
						referentielCompetencesService);
	}

	@Test
	void synonymeJsComptePourJavaScript() {
		var resultat = service.calculer(List.of("JavaScript"), "Développeur JS senior depuis 5 ans");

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

		assertThat(resultat.score()).isEqualTo(100);
		assertThat(resultat.competencesTrouvees()).containsExactly("Gestion d'équipe");
	}

	@Test
	void offreSansCompetencesScore100() {
		var resultat = service.calculer(List.of(), "CV quelconque");

		assertThat(resultat.score()).isEqualTo(100);
		assertThat(resultat.explication()).contains("Aucune compétence requise");
	}

	@Test
	void cvVideScoreZero() {
		var resultat = service.calculer(List.of("Java", "Python"), "");

		assertThat(resultat.score()).isEqualTo(0);
		assertThat(resultat.competencesTrouvees()).isEmpty();
		assertThat(resultat.competencesManquantes()).containsExactlyInAnyOrder("Java", "Python");
	}

}