package com.recrutement.onboarding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.CandidatureRepository;
import com.recrutement.candidature.StatutCandidature;
import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.offre.StatutOffre;
import com.recrutement.onboarding.dto.DossierResponse;
import com.recrutement.onboarding.dto.EtapeResponse;
import com.recrutement.stockage.FileStorageService;
import com.recrutement.support.Fabrique;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;

/** A4 : dossier d'onboarding. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OnboardingServiceTest {

	@Mock private DossierOnboardingRepository dossierRepository;
	@Mock private EtapeOnboardingRepository etapeRepository;
	@Mock private DocumentOnboardingRepository documentRepository;
	@Mock private ModeleEtapeOnboardingRepository modeleRepository;
	@Mock private CandidatureRepository candidatureRepository;
	@Mock private UtilisateurRepository utilisateurRepository;
	@Mock private FileStorageService fileStorageService;
	@Mock private CurrentUser currentUser;
	@InjectMocks private OnboardingService onboardingService;

	private Utilisateur rh;
	private Utilisateur employe;
	private Candidature candidature;
	private DossierOnboarding dossier;

	@BeforeEach
	void preparer() {
		rh = Fabrique.utilisateur(Role.RH);
		employe = Fabrique.utilisateur(Role.CANDIDAT);
		candidature = Fabrique.candidature(Fabrique.offre(Fabrique.utilisateur(Role.RECRUTEUR), StatutOffre.PUBLIEE),
				employe, StatutCandidature.ACCEPTEE);
		dossier = new DossierOnboarding();
		dossier.setId(UUID.randomUUID());
		dossier.setCandidature(candidature);
		dossier.setEmploye(employe);
		dossier.setStatut(StatutDossierOnboarding.EN_COURS);
		when(currentUser.id()).thenReturn(rh.getId());
		when(currentUser.role()).thenReturn("RH");
		when(dossierRepository.findById(dossier.getId())).thenReturn(Optional.of(dossier));
		when(dossierRepository.save(any(DossierOnboarding.class))).thenAnswer(i -> i.getArgument(0));
	}

	private static ModeleEtapeOnboarding modele(int ordre) {
		ModeleEtapeOnboarding m = new ModeleEtapeOnboarding();
		m.setOrdre(ordre);
		m.setLibelle("Étape " + ordre);
		return m;
	}

	@Test
	void accepterUneCandidatureCreeLeDossierAvecEtapesEtDocuments() {
		when(candidatureRepository.findById(candidature.getId())).thenReturn(Optional.of(candidature));
		when(modeleRepository.findAllByOrderByOrdreAsc()).thenReturn(List.of(modele(1), modele(2), modele(3)));

		onboardingService.creerDossier(candidature.getId());

		verify(dossierRepository).save(any(DossierOnboarding.class));
		verify(etapeRepository, times(3)).save(any(EtapeOnboarding.class));
		verify(documentRepository, times(ContenuOnboardingParDefaut.DOCUMENTS.size())).save(any(DocumentOnboarding.class));
		assertThat(employe.isOnboardingActif()).isTrue();
	}

	@Test
	void unDossierDejaCreeNEstPasRecree() {
		when(dossierRepository.existsByCandidatureId(candidature.getId())).thenReturn(true);

		onboardingService.creerDossier(candidature.getId());

		verify(dossierRepository, never()).save(any());
	}

	@Test
	void terminerUnDossierIncompletEstRefuse() {
		EtapeOnboarding nonFaite = new EtapeOnboarding();
		nonFaite.setTerminee(false);
		when(etapeRepository.findByDossierIdOrderByOrdreAsc(dossier.getId())).thenReturn(List.of(nonFaite));

		assertThatThrownBy(() -> onboardingService.terminer(dossier.getId())).isInstanceOf(ConflictException.class);
		assertThat(dossier.getStatut()).isEqualTo(StatutDossierOnboarding.EN_COURS);
	}

	@Test
	void unCandidatNePeutPasEtreMentor() {
		Utilisateur autreCandidat = Fabrique.utilisateur(Role.CANDIDAT);
		when(utilisateurRepository.findById(autreCandidat.getId())).thenReturn(Optional.of(autreCandidat));

		assertThatThrownBy(() -> onboardingService.assignerMentor(dossier.getId(), autreCandidat.getId()))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void unEmployeNePeutPasDeposerLeDocumentDUnAutre() {
		when(currentUser.id()).thenReturn(Fabrique.utilisateur(Role.CANDIDAT).getId());
		when(currentUser.role()).thenReturn("CANDIDAT");
		DocumentOnboarding doc = new DocumentOnboarding();
		doc.setId(UUID.randomUUID());
		doc.setDossier(dossier);
		doc.setStatut(StatutDocumentOnboarding.A_FOURNIR);
		when(documentRepository.findById(doc.getId())).thenReturn(Optional.of(doc));
		var pdf = new MockMultipartFile("fichier", "rib.pdf", "application/pdf", "%PDF".getBytes());

		assertThatThrownBy(() -> onboardingService.deposerDocument(doc.getId(), pdf))
				.isInstanceOf(ForbiddenActionException.class);
	}

	@Test
	void laProgressionEstLePourcentageDEtapesTerminees() {
		// 2 étapes terminées sur 7 → 29 %
		List<EtapeResponse> etapes = IntStream.rangeClosed(1, 7)
				.mapToObj(i -> new EtapeResponse(UUID.randomUUID(), i, "Étape " + i, null, i <= 2, null))
				.toList();

		DossierResponse reponse = DossierResponse.depuis(dossier, etapes, List.of());

		assertThat(reponse.progression()).isEqualTo(29);
	}

}
