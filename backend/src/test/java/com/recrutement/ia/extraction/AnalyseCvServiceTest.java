package com.recrutement.ia.extraction;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.CandidatureRepository;
import com.recrutement.candidature.StatutCandidature;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.ia.AccesCandidatureIa;
import com.recrutement.ia.AnalyseCv;
import com.recrutement.ia.AnalyseCvRepository;
import com.recrutement.ia.StatutAnalyseCv;
import com.recrutement.offre.StatutOffre;
import com.recrutement.support.Fabrique;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AnalyseCvServiceTest {

	@Mock private AnalyseCvRepository analyseCvRepository;
	@Mock private CandidatureRepository candidatureRepository;
	@Mock private CurrentUser currentUser;
	@Mock private ExtractionCvService extractionCvService;

	private AnalyseCvService service;
	private Utilisateur recruteurProprietaire;
	private Candidature candidature;
	private UUID candidatureId;

	@BeforeEach
	void setUp() {
		AccesCandidatureIa acces = new AccesCandidatureIa(candidatureRepository, currentUser);
		service = new AnalyseCvService(analyseCvRepository, acces, extractionCvService);

		recruteurProprietaire = Fabrique.utilisateur(Role.RECRUTEUR);
		var offre = Fabrique.offre(recruteurProprietaire, StatutOffre.PUBLIEE);
		candidature =
				Fabrique.candidature(
						offre, Fabrique.utilisateur(Role.CANDIDAT), StatutCandidature.RECUE);
		candidatureId = candidature.getId();
		when(candidatureRepository.findById(candidatureId)).thenReturn(Optional.of(candidature));
	}

	@Test
	void relancerParUnRecruteurDuneAutreOffreEstRefuseSansAppelIa() {
		Utilisateur autreRecruteur = Fabrique.utilisateur(Role.RECRUTEUR);
		when(currentUser.role()).thenReturn(Role.RECRUTEUR.name());
		when(currentUser.id()).thenReturn(autreRecruteur.getId());

		assertThatThrownBy(() -> service.relancer(candidatureId))
				.isInstanceOf(ForbiddenActionException.class);

		verify(extractionCvService, never()).relancer(any());
	}

	@Test
	void relancerParLeRecruteurDeLOffreDeclencheLeCalcul() {
		when(currentUser.role()).thenReturn(Role.RECRUTEUR.name());
		when(currentUser.id()).thenReturn(recruteurProprietaire.getId());

		AnalyseCv analyse = new AnalyseCv();
		analyse.setStatut(StatutAnalyseCv.TERMINEE);
		analyse.setCompetences("[\"Java\"]");
		analyse.setExperiences("[]");
		analyse.setFormations("[]");
		analyse.setUpdatedAt(Instant.parse("2026-01-01T00:00:00Z"));
		when(analyseCvRepository.findByCandidature_Id(candidatureId))
				.thenReturn(Optional.of(analyse));

		service.relancer(candidatureId);

		verify(extractionCvService).relancer(candidatureId);
	}
}