package com.recrutement.entretien;

import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.StatutCandidature;
import com.recrutement.common.event.CandidatureStatutChangeEvent;
import com.recrutement.common.event.EntretienPlanifieEvent;
import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.entretien.dto.EntretienRequest;
import com.recrutement.entretien.dto.EntretienResponse;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class EntretienService {

	private final EntretienRepository entretienRepository;
	private final EntretienParticipantRepository participantRepository;
	private final UtilisateurRepository utilisateurRepository;
	private final AccesCandidature acces;
	private final ApplicationEventPublisher eventPublisher;
	private final CurrentUser currentUser;

	// ----- Recruteur / RH -----

	public EntretienResponse planifier(EntretienRequest request) {
		Candidature candidature = acces.charger(request.candidatureId());
		acces.verifierGestionnaire(candidature);
		if (candidature.getStatut() != StatutCandidature.EN_COURS
				&& candidature.getStatut() != StatutCandidature.ENTRETIEN) {
			throw new ConflictException(
					"Un entretien ne peut être planifié que pour une candidature EN_COURS ou ENTRETIEN.");
		}
		verifierCreneau(request);
		Utilisateur organisateur = utilisateurConnecte();

		Entretien entretien = new Entretien();
		entretien.setCandidature(candidature);
		entretien.setOrganisateur(organisateur);
		appliquer(entretien, request);
		entretien.setStatut(StatutEntretien.PLANIFIE);
		entretien = entretienRepository.save(entretien);
		enregistrerParticipants(entretien, organisateur, request.participantIds());

		// La candidature passe automatiquement à l'étape « entretien ».
		if (candidature.getStatut() == StatutCandidature.EN_COURS) {
			candidature.setStatut(StatutCandidature.ENTRETIEN);
			eventPublisher.publishEvent(new CandidatureStatutChangeEvent(
					candidature.getId(), StatutCandidature.EN_COURS, StatutCandidature.ENTRETIEN));
		}
		// Notifie le candidat et les participants (M6).
		eventPublisher.publishEvent(new EntretienPlanifieEvent(entretien.getId(), false));
		return reponse(entretien);
	}

	public EntretienResponse modifier(UUID id, EntretienRequest request) {
		Entretien entretien = charger(id);
		acces.verifierGestionnaire(entretien.getCandidature());
		verifierModifiable(entretien);
		if (!entretien.getCandidature().getId().equals(request.candidatureId())) {
			throw new ConflictException("On ne peut pas déplacer un entretien vers une autre candidature.");
		}
		verifierCreneau(request);
		appliquer(entretien, request);
		entretien.setStatut(StatutEntretien.MODIFIE);
		participantRepository.deleteAll(participantRepository.findByEntretien_Id(entretien.getId()));
		participantRepository.flush();
		enregistrerParticipants(entretien, entretien.getOrganisateur(), request.participantIds());
		eventPublisher.publishEvent(new EntretienPlanifieEvent(entretien.getId(), true));
		return reponse(entretien);
	}

	public EntretienResponse annuler(UUID id) {
		Entretien entretien = charger(id);
		acces.verifierGestionnaire(entretien.getCandidature());
		verifierModifiable(entretien);
		entretien.setStatut(StatutEntretien.ANNULE);
		return reponse(entretien);
	}

	public EntretienResponse terminer(UUID id) {
		Entretien entretien = charger(id);
		acces.verifierGestionnaire(entretien.getCandidature());
		verifierModifiable(entretien);
		entretien.setStatut(StatutEntretien.TERMINE);
		return reponse(entretien);
	}

	/** Liste pour le calendrier : RH voit tout, recruteur voit ses entretiens. */
	@Transactional(readOnly = true)
	public List<EntretienResponse> calendrier(Instant du, Instant au) {
		Instant debut = du != null ? du : Instant.now().minus(30, ChronoUnit.DAYS);
		Instant fin = au != null ? au : debut.plus(90, ChronoUnit.DAYS);
		if (fin.isBefore(debut)) {
			throw new ConflictException("La date de fin doit être après la date de début.");
		}
		List<Entretien> entretiens = acces.estRh()
				? entretienRepository.findByDebutBetweenOrderByDebutAsc(debut, fin)
				: entretienRepository.calendrierRecruteur(currentUser.id(), debut, fin);
		return entretiens.stream().map(this::reponse).toList();
	}

	// ----- Lecture -----

	@Transactional(readOnly = true)
	public List<EntretienResponse> parCandidature(UUID candidatureId) {
		acces.verifierLecture(acces.charger(candidatureId));
		return entretienRepository.findByCandidatureIdOrderByDebutAsc(candidatureId).stream()
				.map(this::reponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<EntretienResponse> mesEntretiens() {
		return entretienRepository.findByCandidatureCandidatIdOrderByDebutAsc(currentUser.id()).stream()
				.map(this::reponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public EntretienResponse obtenir(UUID id) {
		Entretien entretien = charger(id);
		acces.verifierLecture(entretien.getCandidature());
		return reponse(entretien);
	}

	// ----- Outils internes -----

	private Entretien charger(UUID id) {
		return entretienRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("Entretien introuvable."));
	}

	private Utilisateur utilisateurConnecte() {
		return utilisateurRepository.findById(currentUser.id())
				.orElseThrow(() -> new NotFoundException("Utilisateur introuvable."));
	}

	private void verifierModifiable(Entretien entretien) {
		if (entretien.getStatut() == StatutEntretien.ANNULE || entretien.getStatut() == StatutEntretien.TERMINE) {
			throw new ConflictException("Cet entretien est déjà annulé ou terminé.");
		}
	}

	private void verifierCreneau(EntretienRequest request) {
		if (request.debut().toInstant().isBefore(Instant.now())) {
			throw new ConflictException("La date de l'entretien doit être dans le futur.");
		}
		boolean sansLieu = request.lieu() == null || request.lieu().isBlank();
		boolean sansVisio = request.lienVisio() == null || request.lienVisio().isBlank();
		if (sansLieu && sansVisio) {
			throw new ConflictException("Indiquez un lieu ou un lien de visioconférence.");
		}
	}

	private void appliquer(Entretien entretien, EntretienRequest request) {
		entretien.setDebut(request.debut().toInstant());
		entretien.setDureeMinutes(request.dureeMinutes());
		entretien.setLieu(vide(request.lieu()));
		entretien.setLienVisio(vide(request.lienVisio()));
	}

	private void enregistrerParticipants(Entretien entretien, Utilisateur organisateur, List<UUID> autres) {
		Set<UUID> ids = new LinkedHashSet<>();
		ids.add(organisateur.getId());
		if (autres != null) {
			ids.addAll(autres);
		}
		for (UUID id : ids) {
			Utilisateur utilisateur = utilisateurRepository.findById(id)
					.orElseThrow(() -> new NotFoundException("Participant introuvable : " + id));
			if (utilisateur.getRole() == Role.CANDIDAT) {
				throw new ConflictException("Un participant doit être un recruteur ou un RH.");
			}
			participantRepository.save(new EntretienParticipant(entretien, utilisateur));
		}
	}

	private EntretienResponse reponse(Entretien entretien) {
		List<String> participants = participantRepository.findByEntretien_Id(entretien.getId()).stream()
				.map(p -> p.getUtilisateur().getPrenom() + " " + p.getUtilisateur().getNom())
				.toList();
		return EntretienResponse.depuis(entretien, participants);
	}

	private static String vide(String valeur) {
		return valeur == null || valeur.isBlank() ? null : valeur.trim();
	}

}
