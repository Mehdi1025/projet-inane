package com.recrutement.notification;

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
import com.recrutement.evaluation.PassageTest;
import com.recrutement.evaluation.PassageTestRepository;
import com.recrutement.utilisateur.Utilisateur;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationEvenementService {

	private final CandidatureRepository candidatureRepository;
	private final EntretienRepository entretienRepository;
	private final EntretienParticipantRepository entretienParticipantRepository;
	private final PassageTestRepository passageTestRepository;
	private final NotificationDispatchService notificationDispatchService;

	@Value("${app.frontend-url}")
	private String frontendUrl;

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void candidatureDeposee(CandidatureDeposeeEvent event) {
		candidatureRepository
				.findById(event.candidatureId())
				.ifPresentOrElse(
						candidature -> {
							Utilisateur recruteur = candidature.getOffre().getRecruteur();
							String titre = candidature.getOffre().getTitre();
							notificationDispatchService.envoyer(
									recruteur,
									TypeNotification.CANDIDATURE_RECUE,
									"Nouvelle candidature",
									"Une candidature a été déposée pour l'offre « " + titre + " ».",
									frontendUrl + "/recruteur/candidatures");
						},
						() -> log.warn(
								"CandidatureDeposeeEvent ignoré — candidature introuvable id={}",
								event.candidatureId()));
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void candidatureStatutChange(CandidatureStatutChangeEvent event) {
		if (event.nouveauStatut() != StatutCandidature.ACCEPTEE && event.nouveauStatut() != StatutCandidature.REJETEE) {
			return;
		}
		candidatureRepository
				.findById(event.candidatureId())
				.ifPresentOrElse(
						candidature -> notifierCandidatStatut(candidature, event.nouveauStatut()),
						() -> log.warn(
								"CandidatureStatutChangeEvent ignoré — candidature introuvable id={}",
								event.candidatureId()));
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void entretienPlanifie(EntretienPlanifieEvent event) {
		entretienRepository
				.findById(event.entretienId())
				.ifPresentOrElse(
						entretien -> notifierEntretien(entretien, event.modification()),
						() -> log.warn(
								"EntretienPlanifieEvent ignoré — entretien introuvable id={}",
								event.entretienId()));
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void testEnvoye(TestEnvoyeEvent event) {
		passageTestRepository
				.findById(event.passageId())
				.ifPresentOrElse(
						passage -> {
							Utilisateur candidat = passage.getCandidature().getCandidat();
							notificationDispatchService.envoyer(
									candidat,
									TypeNotification.TEST_A_PASSER,
									"Test à passer",
									"Un test vous a été assigné : « " + passage.getTest().getTitre() + " ».",
									frontendUrl + "/candidat/mes-candidatures");
						},
						() -> log.warn("TestEnvoyeEvent ignoré — passage introuvable id={}", event.passageId()));
	}

	private void notifierCandidatStatut(Candidature candidature, StatutCandidature statut) {
		Utilisateur candidat = candidature.getCandidat();
		String titreOffre = candidature.getOffre().getTitre();
		if (statut == StatutCandidature.ACCEPTEE) {
			notificationDispatchService.envoyer(
					candidat,
					TypeNotification.CANDIDATURE_ACCEPTEE,
					"Candidature acceptée",
					"Votre candidature pour « " + titreOffre + " » a été acceptée.",
					frontendUrl + "/candidat/mes-candidatures");
		}
		else {
			notificationDispatchService.envoyer(
					candidat,
					TypeNotification.CANDIDATURE_REFUSEE,
					"Candidature refusée",
					"Votre candidature pour « " + titreOffre + " » n'a pas été retenue.",
					frontendUrl + "/candidat/mes-candidatures");
		}
	}

	private void notifierEntretien(Entretien entretien, boolean modification) {
		TypeNotification type =
				modification ? TypeNotification.ENTRETIEN_MODIFIE : TypeNotification.ENTRETIEN_PLANIFIE;
		String titreNotif = modification ? "Entretien modifié" : "Entretien planifié";
		String message =
				modification
						? "Votre entretien a été modifié."
						: "Un entretien a été planifié pour votre candidature.";
		String lien = frontendUrl + "/candidat/mes-candidatures";

		Set<Utilisateur> destinataires = new LinkedHashSet<>();
		destinataires.add(entretien.getCandidature().getCandidat());
		for (EntretienParticipant participant : entretienParticipantRepository.findByEntretien_Id(entretien.getId())) {
			destinataires.add(participant.getUtilisateur());
		}

		for (Utilisateur destinataire : destinataires) {
			notificationDispatchService.envoyer(destinataire, type, titreNotif, message, lien);
		}
	}

}