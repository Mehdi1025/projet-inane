package com.recrutement.candidature;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.recrutement.common.event.CandidatureDeposeeEvent;
import com.recrutement.common.event.CandidatureStatutChangeEvent;
import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.exception.FichierInvalideException;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.ia.ScoreCorrespondance;
import com.recrutement.ia.ScoreCorrespondanceRepository;
import com.recrutement.ia.ScoreMotsClesService;
import com.recrutement.ia.StatutScore;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import com.recrutement.offre.Offre;
import com.recrutement.offre.OffreRepository;
import com.recrutement.offre.StatutOffre;
import com.recrutement.stockage.FileStorageService;
import com.recrutement.support.Fabrique;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mock.web.MockMultipartFile;

/** A2 : dépôt et suivi des candidatures. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CandidatureServiceTest {

	@Mock private CandidatureRepository candidatureRepository;
	@Mock private OffreRepository offreRepository;
	@Mock private UtilisateurRepository utilisateurRepository;
	@Mock private FileStorageService fileStorageService;
	@Mock private ApplicationEventPublisher eventPublisher;
	@Mock private CurrentUser currentUser;
	@Mock private ScoreCorrespondanceRepository scoreCorrespondanceRepository;
	@Mock private ScoreMotsClesService scoreMotsClesService;
	@InjectMocks private CandidatureService candidatureService;

	private Utilisateur recruteur;
	private Utilisateur candidat;
	private Offre offrePubliee;
	private final MockMultipartFile cv = new MockMultipartFile("cv", "cv.pdf", "application/pdf", "%PDF-1.4".getBytes());

	@BeforeEach
	void preparer() {
		recruteur = Fabrique.utilisateur(Role.RECRUTEUR);
		candidat = Fabrique.utilisateur(Role.CANDIDAT);
		offrePubliee = Fabrique.offre(recruteur, StatutOffre.PUBLIEE);
		connecter(candidat);
		when(offreRepository.findById(offrePubliee.getId())).thenReturn(Optional.of(offrePubliee));
		when(utilisateurRepository.findById(candidat.getId())).thenReturn(Optional.of(candidat));
		when(fileStorageService.enregistrerPdf(eq("cv"), any(), anyLong())).thenReturn("cv/abc.pdf");
		when(candidatureRepository.save(any(Candidature.class))).thenAnswer(i -> i.getArgument(0));
	}

	private void connecter(Utilisateur u) {
		when(currentUser.id()).thenReturn(u.getId());
		when(currentUser.role()).thenReturn(u.getRole().name());
	}

	// ----- Dépôt -----

	@Test
	void deposerSansConsentementRgpdEstRefuse() {
		assertThatThrownBy(() -> candidatureService.deposer(offrePubliee.getId(), cv, null, null, false))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void deposerSansCvEstRefuse() {
		assertThatThrownBy(() -> candidatureService.deposer(offrePubliee.getId(), null, null, null, true))
				.isInstanceOf(FichierInvalideException.class);
	}

	@Test
	void deposerSurUneOffreNonPublieeEstRefuse() {
		Offre brouillon = Fabrique.offre(recruteur, StatutOffre.BROUILLON);
		when(offreRepository.findById(brouillon.getId())).thenReturn(Optional.of(brouillon));

		assertThatThrownBy(() -> candidatureService.deposer(brouillon.getId(), cv, null, null, true))
				.isInstanceOf(NotFoundException.class);
	}

	@Test
	void postulerDeuxFoisALaMemeOffreEstRefuse() {
		when(candidatureRepository.existsByOffreIdAndCandidatId(offrePubliee.getId(), candidat.getId())).thenReturn(true);

		assertThatThrownBy(() -> candidatureService.deposer(offrePubliee.getId(), cv, null, null, true))
				.isInstanceOf(ConflictException.class);
		verify(candidatureRepository, never()).save(any());
	}

	@Test
	void deposerUneCandidatureValideLaMetEnRecueEtPublieLEvenement() {
		var reponse = candidatureService.deposer(offrePubliee.getId(), cv, "Motivé !", null, true);

		assertThat(reponse.statut()).isEqualTo(StatutCandidature.RECUE);
		assertThat(reponse.consentementLe()).isNotNull();
		verify(eventPublisher).publishEvent(any(CandidatureDeposeeEvent.class));
	}

	// ----- Statuts -----

	@Test
	void passerDeRecueAEnCoursPublieLEvenementDeChangement() {
		connecter(recruteur);
		Candidature c = Fabrique.candidature(offrePubliee, candidat, StatutCandidature.RECUE);
		when(candidatureRepository.findById(c.getId())).thenReturn(Optional.of(c));

		var reponse = candidatureService.changerStatut(c.getId(), StatutCandidature.EN_COURS);

		assertThat(reponse.statut()).isEqualTo(StatutCandidature.EN_COURS);
		verify(eventPublisher).publishEvent(any(CandidatureStatutChangeEvent.class));
	}

	@Test
	void revenirDAccepteeAEnCoursEstRefuse() {
		connecter(recruteur);
		Candidature c = Fabrique.candidature(offrePubliee, candidat, StatutCandidature.ACCEPTEE);
		when(candidatureRepository.findById(c.getId())).thenReturn(Optional.of(c));

		assertThatThrownBy(() -> candidatureService.changerStatut(c.getId(), StatutCandidature.EN_COURS))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void unRecruteurNePeutPasTraiterLesCandidaturesDUnCollegue() {
		connecter(Fabrique.utilisateur(Role.RECRUTEUR));
		Candidature c = Fabrique.candidature(offrePubliee, candidat, StatutCandidature.RECUE);
		when(candidatureRepository.findById(c.getId())).thenReturn(Optional.of(c));

		assertThatThrownBy(() -> candidatureService.changerStatut(c.getId(), StatutCandidature.EN_COURS))
				.isInstanceOf(ForbiddenActionException.class);
	}

	// ----- Retrait -----

	@Test
	void retirerLaCandidatureDUnAutreCandidatEstRefuse() {
		Candidature c = Fabrique.candidature(offrePubliee, Fabrique.utilisateur(Role.CANDIDAT), StatutCandidature.RECUE);
		when(candidatureRepository.findById(c.getId())).thenReturn(Optional.of(c));

		assertThatThrownBy(() -> candidatureService.retirer(c.getId())).isInstanceOf(ForbiddenActionException.class);
	}

	@Test
	void retirerUneCandidatureDejaAccepteeEstRefuse() {
		Candidature c = Fabrique.candidature(offrePubliee, candidat, StatutCandidature.ACCEPTEE);
		when(candidatureRepository.findById(c.getId())).thenReturn(Optional.of(c));

		assertThatThrownBy(() -> candidatureService.retirer(c.getId())).isInstanceOf(ConflictException.class);
	}

	@Test
	void retirerSaCandidatureEnCoursLaPasseARetiree() {
		Candidature c = Fabrique.candidature(offrePubliee, candidat, StatutCandidature.EN_COURS);
		when(candidatureRepository.findById(c.getId())).thenReturn(Optional.of(c));

		assertThat(candidatureService.retirer(c.getId()).statut()).isEqualTo(StatutCandidature.RETIREE);
	}

	// ----- M8 : score CV -----

	@Test
	void listerParOffreChargeLesScoresEnUneRequeteEtRemplitScoreCv() {
		connecter(recruteur);
		UUID offreId = offrePubliee.getId();
		Candidature avecScore = Fabrique.candidature(offrePubliee, candidat, StatutCandidature.RECUE);
		Candidature sansScore =
				Fabrique.candidature(offrePubliee, Fabrique.utilisateur(Role.CANDIDAT), StatutCandidature.RECUE);

		ScoreCorrespondance score = new ScoreCorrespondance();
		score.setCandidature(avecScore);
		score.setScoreMotsCles(80);
		score.setStatut(StatutScore.CALCULE);
		score.setCompetencesTrouvees(List.of("Java"));
		score.setCompetencesManquantes(List.of("Docker"));
		score.setExplication("Compétences trouvées : Java. Manquantes : Docker.");

		when(scoreCorrespondanceRepository.findByCandidature_Offre_Id(offreId)).thenReturn(List.of(score));
		when(candidatureRepository.findByOffreIdOrderByCreatedAtDesc(offreId))
				.thenReturn(List.of(avecScore, sansScore));
		when(candidatureRepository.scoreMoyenTests(avecScore.getId())).thenReturn(BigDecimal.valueOf(70));
		when(candidatureRepository.scoreMoyenTests(sansScore.getId())).thenReturn(null);

		var reponses = candidatureService.listerParOffre(offreId);

		assertThat(reponses).hasSize(2);
		assertThat(reponses.get(0).scoreCv()).isNotNull();
		assertThat(reponses.get(0).scoreCv().score()).isEqualTo(80);
		assertThat(reponses.get(0).scoreCv().statut()).isEqualTo(StatutScore.CALCULE);
		assertThat(reponses.get(0).scoreTests()).isEqualByComparingTo(BigDecimal.valueOf(70));
		assertThat(reponses.get(1).scoreCv()).isNull();
		assertThat(reponses.get(1).scoreTests()).isNull();

		verify(scoreCorrespondanceRepository, times(1)).findByCandidature_Offre_Id(offreId);
		verify(scoreCorrespondanceRepository, never()).findByCandidature_Id(any());
	}

	@Test
	void obtenirEnTantQueCandidatNeExposeAucunScore() {
		Candidature c = Fabrique.candidature(offrePubliee, candidat, StatutCandidature.EN_COURS);
		when(candidatureRepository.findById(c.getId())).thenReturn(Optional.of(c));

		var reponse = candidatureService.obtenir(c.getId());

		assertThat(reponse.scoreCv()).isNull();
		assertThat(reponse.scoreTests()).isNull();
		verify(scoreCorrespondanceRepository, never()).findByCandidature_Id(any());
	}

	@Test
	void recalculerScoreParUnRecruteurDuneAutreOffreEstRefuseSansCalcul() {
		connecter(Fabrique.utilisateur(Role.RECRUTEUR));
		Candidature c = Fabrique.candidature(offrePubliee, candidat, StatutCandidature.RECUE);
		when(candidatureRepository.findById(c.getId())).thenReturn(Optional.of(c));

		assertThatThrownBy(() -> candidatureService.recalculerScore(c.getId()))
				.isInstanceOf(ForbiddenActionException.class);
		verify(scoreMotsClesService, never()).recalculer(any());
	}

}
