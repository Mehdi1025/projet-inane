package com.recrutement.evaluation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.StatutCandidature;
import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.evaluation.dto.CorrectionRequest;
import com.recrutement.evaluation.dto.CorrectionRequest.NoteQuestion;
import com.recrutement.offre.StatutOffre;
import com.recrutement.support.Fabrique;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/**
 * A7 : correction. Test utilisé :
 * - Q1 : QCM sur 2 points, une seule bonne réponse (A) ;
 * - Q2 : QCM sur 1 point, deux bonnes réponses (PUT et PATCH) ;
 * - Q3 : question ouverte sur 5 points.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CorrectionServiceTest {

	@Mock private PassageTestRepository passageRepository;
	@Mock private TestQuestionRepository testQuestionRepository;
	@Mock private ChoixQuestionRepository choixRepository;
	@Mock private ReponseRepository reponseRepository;
	@Mock private CurrentUser currentUser;
	@InjectMocks private CorrectionService correctionService;

	private PassageTest passage;
	private Question q1;
	private Question q2;
	private Question q3;
	private ChoixQuestion q1BonneReponse;
	private ChoixQuestion q1Fausse;
	private ChoixQuestion q2Put;
	private ChoixQuestion q2Patch;
	private final List<Reponse> reponses = new ArrayList<>();

	@BeforeEach
	void preparer() {
		Utilisateur recruteur = Fabrique.utilisateur(Role.RECRUTEUR);
		Candidature candidature = Fabrique.candidature(Fabrique.offre(recruteur, StatutOffre.PUBLIEE),
				Fabrique.utilisateur(Role.CANDIDAT), StatutCandidature.EN_COURS);
		EvaluationTest test = Fabrique.test(recruteur, 20);
		passage = Fabrique.passage(test, candidature, StatutPassageTest.TERMINE);

		q1 = Fabrique.question(TypeQuestion.QCM, 2, recruteur);
		q1BonneReponse = Fabrique.choix(q1, "A", true);
		q1Fausse = Fabrique.choix(q1, "B", false);
		q2 = Fabrique.question(TypeQuestion.QCM, 1, recruteur);
		q2Put = Fabrique.choix(q2, "PUT", true);
		q2Patch = Fabrique.choix(q2, "PATCH", true);
		q3 = Fabrique.question(TypeQuestion.OUVERTE, 5, recruteur);

		when(testQuestionRepository.findByTest_IdOrderByOrdreAsc(test.getId()))
				.thenReturn(List.of(new TestQuestion(test, q1, 1), new TestQuestion(test, q2, 2), new TestQuestion(test, q3, 3)));
		when(choixRepository.findByQuestionIdOrderByLibelleAsc(q1.getId())).thenReturn(List.of(q1BonneReponse, q1Fausse));
		when(choixRepository.findByQuestionIdOrderByLibelleAsc(q2.getId())).thenReturn(List.of(q2Patch, q2Put));
		when(choixRepository.findByQuestionIdOrderByLibelleAsc(q3.getId())).thenReturn(List.of());
		when(reponseRepository.findByPassageId(passage.getId())).thenReturn(reponses);
		when(passageRepository.findById(passage.getId())).thenReturn(Optional.of(passage));
		when(currentUser.role()).thenReturn("RH");
	}

	private void coche(Question q, ChoixQuestion c) {
		Reponse r = new Reponse();
		r.setPassage(passage);
		r.setQuestion(q);
		r.setChoix(c);
		reponses.add(r);
	}

	private void ecrit(Question q, String texte) {
		Reponse r = new Reponse();
		r.setPassage(passage);
		r.setQuestion(q);
		r.setTexte(texte);
		reponses.add(r);
	}

	@Test
	void unQcmToutJusteRapporteSesPoints() {
		coche(q1, q1BonneReponse);

		correctionService.corrigerAutomatiquement(passage);

		assertThat(passage.getScoreAuto()).isEqualTo(2);
	}

	@Test
	void unQcmPartiellementJusteRapporteZero() {
		coche(q2, q2Put); // il fallait aussi cocher PATCH

		correctionService.corrigerAutomatiquement(passage);

		assertThat(passage.getScoreAuto()).isZero();
	}

	@Test
	void cocherUneMauvaiseReponseEnPlusRapporteZero() {
		coche(q1, q1BonneReponse);
		coche(q1, q1Fausse);

		correctionService.corrigerAutomatiquement(passage);

		assertThat(passage.getScoreAuto()).isZero();
	}

	@Test
	void leScoreTotalAttendLaCorrectionDesQuestionsOuvertes() {
		coche(q1, q1BonneReponse);
		ecrit(q3, "Ma réponse");

		correctionService.corrigerAutomatiquement(passage);

		assertThat(passage.getScoreTotal()).isNull();
	}

	@Test
	void leScoreTotalEstCalculeSurCentApresLaNoteManuelle() {
		coche(q1, q1BonneReponse);              // 2 / 2
		coche(q2, q2Put);                       // 0 / 1
		ecrit(q3, "return Collections.max(l);"); // noté 4 / 5
		correctionService.corrigerAutomatiquement(passage);

		var copie = correctionService.corrigerManuellement(passage.getId(),
				new CorrectionRequest(List.of(new NoteQuestion(q3.getId(), 4))));

		// (2 + 0 + 4) / (2 + 1 + 5) × 100 = 75
		assertThat(passage.getScoreManuel()).isEqualTo(4);
		assertThat(passage.getScoreTotal()).isEqualByComparingTo("75.00");
		assertThat(copie.correctionManuelleTerminee()).isTrue();
	}

	@Test
	void uneNoteSuperieureAuMaximumEstRefusee() {
		ecrit(q3, "Réponse");

		assertThatThrownBy(() -> correctionService.corrigerManuellement(passage.getId(),
				new CorrectionRequest(List.of(new NoteQuestion(q3.getId(), 6)))))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void noterUneQuestionQcmALaMainEstRefuse() {
		assertThatThrownBy(() -> correctionService.corrigerManuellement(passage.getId(),
				new CorrectionRequest(List.of(new NoteQuestion(q1.getId(), 1)))))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void corrigerUnTestNonRenduEstRefuse() {
		passage.setStatut(StatutPassageTest.EN_COURS);

		assertThatThrownBy(() -> correctionService.corrigerManuellement(passage.getId(),
				new CorrectionRequest(List.of(new NoteQuestion(q3.getId(), 3)))))
				.isInstanceOf(ConflictException.class);
	}

}
