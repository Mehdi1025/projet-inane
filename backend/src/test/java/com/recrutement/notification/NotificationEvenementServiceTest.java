package com.recrutement.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.CandidatureRepository;
import com.recrutement.candidature.StatutCandidature;
import com.recrutement.common.event.CandidatureDeposeeEvent;
import com.recrutement.common.event.CandidatureStatutChangeEvent;
import com.recrutement.common.event.EntretienPlanifieEvent;
import com.recrutement.common.event.TestEnvoyeEvent;
import com.recrutement.entretien.Entretien;
import com.recrutement.entretien.EntretienParticipant;
import com.recrutement.entretien.EntretienParticipantRepository;
import com.recrutement.entretien.EntretienRepository;
import com.recrutement.evaluation.EvaluationTest;
import com.recrutement.evaluation.PassageTest;
import com.recrutement.evaluation.PassageTestRepository;
import com.recrutement.offre.Offre;
import com.recrutement.utilisateur.Utilisateur;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class NotificationEvenementServiceTest {

	@Mock
	private CandidatureRepository candidatureRepository;

	@Mock
	private EntretienRepository entretienRepository;

	@Mock
	private EntretienParticipantRepository entretienParticipantRepository;

	@Mock
	private PassageTestRepository passageTestRepository;

	@Mock
	private NotificationDispatchService notificationDispatchService;

	@InjectMocks
	private NotificationEvenementService service;

	@BeforeEach
	void frontendUrl() {
		ReflectionTestUtils.setField(service, "frontendUrl", "http://localhost:5173");
	}

	@Test
	void candidatureDeposeeNotifieLeRecruteur() {
		UUID candidatureId = UUID.randomUUID();
		Utilisateur recruteur = utilisateur("recruteur@demo.fr");
		Offre offre = new Offre();
		offre.setTitre("Développeur Java");
		offre.setRecruteur(recruteur);
		Candidature candidature = new Candidature();
		candidature.setOffre(offre);

		when(candidatureRepository.findById(candidatureId)).thenReturn(Optional.of(candidature));

		service.candidatureDeposee(new CandidatureDeposeeEvent(candidatureId));

		verify(notificationDispatchService)
				.envoyer(
						eq(recruteur),
						eq(TypeNotification.CANDIDATURE_RECUE),
						eq("Nouvelle candidature"),
						any(),
						eq("http://localhost:5173/recruteur/candidatures"));
	}

	@Test
	void statutAccepteeNotifieLeCandidat() {
		UUID candidatureId = UUID.randomUUID();
		Utilisateur candidat = utilisateur("candidat@demo.fr");
		Offre offre = new Offre();
		offre.setTitre("Stage RH");
		Candidature candidature = new Candidature();
		candidature.setCandidat(candidat);
		candidature.setOffre(offre);

		when(candidatureRepository.findById(candidatureId)).thenReturn(Optional.of(candidature));

		service.candidatureStatutChange(new CandidatureStatutChangeEvent(
				candidatureId, StatutCandidature.EN_COURS, StatutCandidature.ACCEPTEE));

		verify(notificationDispatchService)
				.envoyer(
						eq(candidat),
						eq(TypeNotification.CANDIDATURE_ACCEPTEE),
						eq("Candidature acceptée"),
						any(),
						any());
	}

	@Test
	void statutIntermediaireSansNotification() {
		service.candidatureStatutChange(new CandidatureStatutChangeEvent(
				UUID.randomUUID(), StatutCandidature.RECUE, StatutCandidature.EN_COURS));
		verify(notificationDispatchService, never()).envoyer(any(), any(), any(), any(), any());
	}

	@Test
	void entretienPlanifieNotifieCandidatEtParticipants() {
		UUID entretienId = UUID.randomUUID();
		Utilisateur candidat = utilisateur("candidat@demo.fr");
		Utilisateur participant = utilisateur("participant@demo.fr");
		Candidature candidature = new Candidature();
		candidature.setCandidat(candidat);
		Entretien entretien = new Entretien();
		entretien.setId(entretienId);
		entretien.setCandidature(candidature);

		EntretienParticipant lien = new EntretienParticipant();
		lien.setUtilisateur(participant);

		when(entretienRepository.findById(entretienId)).thenReturn(Optional.of(entretien));
		when(entretienParticipantRepository.findByEntretien_Id(entretienId)).thenReturn(List.of(lien));

		service.entretienPlanifie(new EntretienPlanifieEvent(entretienId, false));

		verify(notificationDispatchService)
				.envoyer(
						eq(candidat),
						eq(TypeNotification.ENTRETIEN_PLANIFIE),
						eq("Entretien planifié"),
						any(),
						any());
		verify(notificationDispatchService)
				.envoyer(
						eq(participant),
						eq(TypeNotification.ENTRETIEN_PLANIFIE),
						eq("Entretien planifié"),
						any(),
						any());
	}

	@Test
	void testEnvoyeNotifieLeCandidat() {
		UUID passageId = UUID.randomUUID();
		Utilisateur candidat = utilisateur("candidat@demo.fr");
		EvaluationTest test = new EvaluationTest();
		test.setTitre("QCM Java");
		Candidature candidature = new Candidature();
		candidature.setCandidat(candidat);
		PassageTest passage = new PassageTest();
		passage.setCandidature(candidature);
		passage.setTest(test);

		when(passageTestRepository.findById(passageId)).thenReturn(Optional.of(passage));

		service.testEnvoye(new TestEnvoyeEvent(passageId));

		verify(notificationDispatchService)
				.envoyer(
						eq(candidat),
						eq(TypeNotification.TEST_A_PASSER),
						eq("Test à passer"),
						any(),
						eq("http://localhost:5173/candidat/mes-candidatures"));
	}

	private static Utilisateur utilisateur(String email) {
		Utilisateur utilisateur = new Utilisateur();
		utilisateur.setId(UUID.randomUUID());
		utilisateur.setEmail(email);
		utilisateur.setPrenom("Test");
		return utilisateur;
	}

}