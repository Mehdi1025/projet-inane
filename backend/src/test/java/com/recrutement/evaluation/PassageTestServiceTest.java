package com.recrutement.evaluation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.CandidatureRepository;
import com.recrutement.candidature.StatutCandidature;
import com.recrutement.common.event.TestEnvoyeEvent;
import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.evaluation.dto.EnvoiTestRequest;
import com.recrutement.evaluation.dto.SoumissionRequest;
import com.recrutement.evaluation.dto.SoumissionRequest.ReponseRequest;
import com.recrutement.offre.StatutOffre;
import com.recrutement.support.Fabrique;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;

/** A6 : envoi et passage chronométré des tests. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PassageTestServiceTest {

	@Mock private PassageTestRepository passageRepository;
	@Mock private EvaluationTestRepository testRepository;
	@Mock private TestQuestionRepository testQuestionRepository;
	@Mock private ChoixQuestionRepository choixRepository;
	@Mock private ReponseRepository reponseRepository;
	@Mock private CandidatureRepository candidatureRepository;
	@Mock private CorrectionService correctionService;
	@Mock private ApplicationEventPublisher eventPublisher;
	@Mock private CurrentUser currentUser;
	@InjectMocks private PassageTestService passageTestService;

	private Utilisateur recruteur;
	private Utilisateur candidat;
	private Candidature candidature;
	private EvaluationTest test;

	@BeforeEach
	void preparer() {
		recruteur = Fabrique.utilisateur(Role.RECRUTEUR);
		candidat = Fabrique.utilisateur(Role.CANDIDAT);
		candidature = Fabrique.candidature(Fabrique.offre(recruteur, StatutOffre.PUBLIEE), candidat, StatutCandidature.EN_COURS);
		test = Fabrique.test(recruteur, 20);
		when(candidatureRepository.findById(candidature.getId())).thenReturn(Optional.of(candidature));
		when(testRepository.findById(test.getId())).thenReturn(Optional.of(test));
		when(passageRepository.save(any(PassageTest.class))).thenAnswer(i -> i.getArgument(0));
	}

	private void connecter(Utilisateur u) {
		when(currentUser.id()).thenReturn(u.getId());
		when(currentUser.role()).thenReturn(u.getRole().name());
	}

	private EnvoiTestRequest envoi(OffsetDateTime dateLimite) {
		return new EnvoiTestRequest(test.getId(), candidature.getId(), dateLimite);
	}

	private PassageTest passageDuCandidat(StatutPassageTest statut) {
		PassageTest p = Fabrique.passage(test, candidature, statut);
		when(passageRepository.findById(p.getId())).thenReturn(Optional.of(p));
		return p;
	}

	// ----- Envoi (recruteur) -----

	@Test
	void envoyerUnTestAUneCandidatureRecueEstRefuse() {
		connecter(recruteur);
		candidature.setStatut(StatutCandidature.RECUE);

		assertThatThrownBy(() -> passageTestService.envoyer(envoi(OffsetDateTime.now().plusDays(7))))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void envoyerDeuxFoisLeMemeTestEstRefuse() {
		connecter(recruteur);
		when(passageRepository.existsByTestIdAndCandidatureId(test.getId(), candidature.getId())).thenReturn(true);

		assertThatThrownBy(() -> passageTestService.envoyer(envoi(OffsetDateTime.now().plusDays(7))))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void uneDateLimiteDansMoinsDUneHeureEstRefusee() {
		connecter(recruteur);

		assertThatThrownBy(() -> passageTestService.envoyer(envoi(OffsetDateTime.now().plusMinutes(10))))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void envoyerUnTestPrevientLeCandidat() {
		connecter(recruteur);

		var reponse = passageTestService.envoyer(envoi(OffsetDateTime.now().plusDays(7)));

		assertThat(reponse.statut()).isEqualTo(StatutPassageTest.ENVOYE);
		verify(eventPublisher).publishEvent(any(TestEnvoyeEvent.class));
	}

	// ----- Passage (candidat) -----

	@Test
	void demarrerLanceLeChronometre() {
		connecter(candidat);
		PassageTest p = passageDuCandidat(StatutPassageTest.ENVOYE);

		var copie = passageTestService.demarrer(p.getId());

		assertThat(p.getStatut()).isEqualTo(StatutPassageTest.EN_COURS);
		assertThat(copie.finPrevue()).isEqualTo(p.getDebutLe().plus(20, ChronoUnit.MINUTES));
	}

	@Test
	void demarrerLeTestDUnAutreCandidatEstRefuse() {
		connecter(Fabrique.utilisateur(Role.CANDIDAT));
		PassageTest p = passageDuCandidat(StatutPassageTest.ENVOYE);

		assertThatThrownBy(() -> passageTestService.demarrer(p.getId())).isInstanceOf(ForbiddenActionException.class);
	}

	@Test
	void demarrerApresLaDateLimiteFaitExpirerLeTest() {
		connecter(candidat);
		PassageTest p = passageDuCandidat(StatutPassageTest.ENVOYE);
		p.setDateLimite(Instant.now().minus(1, ChronoUnit.HOURS));

		assertThatThrownBy(() -> passageTestService.demarrer(p.getId())).isInstanceOf(ConflictException.class);
		assertThat(p.getStatut()).isEqualTo(StatutPassageTest.EXPIRE);
	}

	@Test
	void rendreSaCopieDeuxFoisEstRefuse() {
		connecter(candidat);
		PassageTest p = passageDuCandidat(StatutPassageTest.TERMINE);

		assertThatThrownBy(() -> passageTestService.soumettre(p.getId(), new SoumissionRequest(List.of())))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void repondreAUneQuestionHorsDuTestEstRefuse() {
		connecter(candidat);
		PassageTest p = passageDuCandidat(StatutPassageTest.EN_COURS);
		p.setDebutLe(Instant.now());
		var reponse = new ReponseRequest(UUID.randomUUID(), List.of(), "texte");

		assertThatThrownBy(() -> passageTestService.soumettre(p.getId(), new SoumissionRequest(List.of(reponse))))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void rendreApresLaFinDuChronometreEstRefuse() {
		connecter(candidat);
		PassageTest p = passageDuCandidat(StatutPassageTest.EN_COURS);
		p.setDebutLe(Instant.now().minus(30, ChronoUnit.MINUTES)); // 20 min + 2 min de marge dépassées

		assertThatThrownBy(() -> passageTestService.soumettre(p.getId(), new SoumissionRequest(List.of())))
				.isInstanceOf(ConflictException.class);
		assertThat(p.getStatut()).isEqualTo(StatutPassageTest.EXPIRE);
	}

	@Test
	void rendreSaCopieATempsLaTermineEtLanceLaCorrection() {
		connecter(candidat);
		PassageTest p = passageDuCandidat(StatutPassageTest.EN_COURS);
		p.setDebutLe(Instant.now());

		var reponse = passageTestService.soumettre(p.getId(), new SoumissionRequest(List.of()));

		assertThat(reponse.statut()).isEqualTo(StatutPassageTest.TERMINE);
		assertThat(reponse.scoreTotal()).isNull(); // caché au candidat
		verify(correctionService).corrigerAutomatiquement(p);
	}

}
