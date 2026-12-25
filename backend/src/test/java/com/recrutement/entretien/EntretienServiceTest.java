package com.recrutement.entretien;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.CandidatureRepository;
import com.recrutement.candidature.StatutCandidature;
import com.recrutement.common.event.CandidatureStatutChangeEvent;
import com.recrutement.common.event.EntretienPlanifieEvent;
import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.entretien.dto.EntretienRequest;
import com.recrutement.offre.StatutOffre;
import com.recrutement.support.Fabrique;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;

/** A3 : planification des entretiens. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EntretienServiceTest {

	@Mock private EntretienRepository entretienRepository;
	@Mock private EntretienParticipantRepository participantRepository;
	@Mock private UtilisateurRepository utilisateurRepository;
	@Mock private CandidatureRepository candidatureRepository;
	@Mock private ApplicationEventPublisher eventPublisher;
	@Mock private CurrentUser currentUser;

	private EntretienService entretienService;
	private Utilisateur recruteur;
	private Candidature candidature;

	@BeforeEach
	void preparer() {
		// AccesCandidature est une vraie classe (règles d'accès), construite avec les mêmes mocks.
		AccesCandidature acces = new AccesCandidature(candidatureRepository, currentUser);
		entretienService = new EntretienService(entretienRepository, participantRepository, utilisateurRepository,
				acces, eventPublisher, currentUser);

		recruteur = Fabrique.utilisateur(Role.RECRUTEUR);
		candidature = Fabrique.candidature(Fabrique.offre(recruteur, StatutOffre.PUBLIEE),
				Fabrique.utilisateur(Role.CANDIDAT), StatutCandidature.EN_COURS);
		when(currentUser.id()).thenReturn(recruteur.getId());
		when(currentUser.role()).thenReturn("RECRUTEUR");
		when(candidatureRepository.findById(candidature.getId())).thenReturn(Optional.of(candidature));
		when(utilisateurRepository.findById(recruteur.getId())).thenReturn(Optional.of(recruteur));
		when(entretienRepository.save(any(Entretien.class))).thenAnswer(i -> {
			Entretien e = i.getArgument(0);
			e.setId(UUID.randomUUID());
			return e;
		});
	}

	private EntretienRequest requete(OffsetDateTime debut, String lieu, String visio) {
		return new EntretienRequest(candidature.getId(), debut, 45, lieu, visio, List.of());
	}

	@Test
	void planifierDansLePasseEstRefuse() {
		assertThatThrownBy(() -> entretienService.planifier(requete(OffsetDateTime.now().minusDays(1), "Salle B", null)))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void planifierSansLieuNiVisioEstRefuse() {
		assertThatThrownBy(() -> entretienService.planifier(requete(OffsetDateTime.now().plusDays(2), null, " ")))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void planifierPourUneCandidatureRecueEstRefuse() {
		candidature.setStatut(StatutCandidature.RECUE);

		assertThatThrownBy(() -> entretienService.planifier(requete(OffsetDateTime.now().plusDays(2), "Salle B", null)))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void planifierPasseLaCandidatureAEntretienEtPrevientLeCandidat() {
		var reponse = entretienService.planifier(requete(OffsetDateTime.now().plusDays(2), null, "https://meet/x"));

		assertThat(reponse.statut()).isEqualTo(StatutEntretien.PLANIFIE);
		assertThat(reponse.fin()).isEqualTo(reponse.debut().plusSeconds(45 * 60));
		assertThat(candidature.getStatut()).isEqualTo(StatutCandidature.ENTRETIEN);
		verify(eventPublisher).publishEvent(any(CandidatureStatutChangeEvent.class));
		verify(eventPublisher).publishEvent(any(EntretienPlanifieEvent.class));
	}

	@Test
	void annulerUnEntretienDejaTermineEstRefuse() {
		Entretien e = new Entretien();
		e.setId(UUID.randomUUID());
		e.setCandidature(candidature);
		e.setOrganisateur(recruteur);
		e.setStatut(StatutEntretien.TERMINE);
		when(entretienRepository.findById(e.getId())).thenReturn(Optional.of(e));

		assertThatThrownBy(() -> entretienService.annuler(e.getId())).isInstanceOf(ConflictException.class);
	}

}
