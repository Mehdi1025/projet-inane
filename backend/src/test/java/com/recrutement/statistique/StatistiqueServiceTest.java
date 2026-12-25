package com.recrutement.statistique;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.recrutement.candidature.CandidatureRepository;
import com.recrutement.candidature.StatutCandidature;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.offre.OffreRepository;
import com.recrutement.offre.StatutOffre;
import com.recrutement.onboarding.DossierOnboardingRepository;
import com.recrutement.onboarding.EtapeOnboardingRepository;
import com.recrutement.onboarding.StatutDossierOnboarding;
import com.recrutement.statistique.dto.PointEvolution;
import com.recrutement.statistique.dto.TableauDeBordResponse;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/** A8 : mise en forme des statistiques et périmètre RH / recruteur. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StatistiqueServiceTest {

	@Mock private OffreRepository offreRepository;
	@Mock private CandidatureRepository candidatureRepository;
	@Mock private DossierOnboardingRepository dossierOnboardingRepository;
	@Mock private EtapeOnboardingRepository etapeOnboardingRepository;
	@Mock private CurrentUser currentUser;

	@InjectMocks private StatistiqueService statistiqueService;

	private final UUID recruteurId = UUID.randomUUID();

	@BeforeEach
	void connecterLaRh() {
		when(currentUser.id()).thenReturn(UUID.randomUUID());
		when(currentUser.role()).thenReturn("RH");
	}

	private void connecterUnRecruteur() {
		when(currentUser.id()).thenReturn(recruteurId);
		when(currentUser.role()).thenReturn("RECRUTEUR");
	}

	private static List<Object[]> lignes(Object[]... lignes) {
		return List.of(lignes);
	}

	// ----- Périmètre -----

	@Test
	void laRhVoitLesChiffresDeToutLEntreprise() {
		statistiqueService.tableauDeBord();

		verify(offreRepository).compterParStatut();
		verify(candidatureRepository).compterParStatut();
		verify(dossierOnboardingRepository).compterParStatut();
		verify(offreRepository, never()).compterParStatutPourRecruteur(any());
		verify(candidatureRepository, never()).compterParStatutPourRecruteur(any());
	}

	@Test
	void unRecruteurNeVoitQueLesChiffresDeSesOffres() {
		connecterUnRecruteur();

		statistiqueService.tableauDeBord();

		verify(offreRepository).compterParStatutPourRecruteur(recruteurId);
		verify(candidatureRepository).compterParStatutPourRecruteur(recruteurId);
		verify(candidatureRepository).compterParOffrePourRecruteur(StatutCandidature.ACCEPTEE, recruteurId);
		verify(dossierOnboardingRepository).compterParStatutPourRecruteur(recruteurId);
		verify(offreRepository, never()).compterParStatut();
		verify(candidatureRepository, never()).compterParStatut();
	}

	// ----- Offres et candidatures -----

	@Test
	void tousLesStatutsSontPresentsMemeAZero() {
		when(offreRepository.compterParStatut()).thenReturn(lignes(new Object[] {StatutOffre.PUBLIEE, 3L}));

		TableauDeBordResponse.StatsOffres offres = statistiqueService.tableauDeBord().offres();

		assertThat(offres.total()).isEqualTo(3);
		assertThat(offres.parStatut()).containsOnlyKeys(StatutOffre.values());
		assertThat(offres.parStatut().get(StatutOffre.PUBLIEE)).isEqualTo(3L);
		assertThat(offres.parStatut().get(StatutOffre.BROUILLON)).isZero();
	}

	@Test
	void leTauxDeConversionEstLaPartDesCandidaturesAcceptees() {
		when(candidatureRepository.compterParStatut()).thenReturn(lignes(
				new Object[] {StatutCandidature.RECUE, 5L},
				new Object[] {StatutCandidature.ACCEPTEE, 2L},
				new Object[] {StatutCandidature.REJETEE, 3L}));

		TableauDeBordResponse.StatsCandidatures candidatures = statistiqueService.tableauDeBord().candidatures();

		assertThat(candidatures.total()).isEqualTo(10);
		assertThat(candidatures.tauxConversion()).isEqualTo(20.0);
		assertThat(candidatures.tauxRejet()).isEqualTo(30.0);
	}

	@Test
	void sansCandidatureLesTauxSontAZero() {
		TableauDeBordResponse.StatsCandidatures candidatures = statistiqueService.tableauDeBord().candidatures();

		assertThat(candidatures.total()).isZero();
		assertThat(candidatures.tauxConversion()).isZero();
		assertThat(candidatures.tauxRejet()).isZero();
	}

	@Test
	void leDetailParOffreCalculeLeTauxDeChaqueOffre() {
		UUID offreId = UUID.randomUUID();
		when(candidatureRepository.compterParOffre(StatutCandidature.ACCEPTEE)).thenReturn(lignes(
				new Object[] {offreId, "Développeur Java", StatutOffre.PUBLIEE, 4L, 1L}));

		List<TableauDeBordResponse.StatsParOffre> parOffre = statistiqueService.tableauDeBord().parOffre();

		assertThat(parOffre).hasSize(1);
		assertThat(parOffre.get(0).offreId()).isEqualTo(offreId);
		assertThat(parOffre.get(0).candidatures()).isEqualTo(4);
		assertThat(parOffre.get(0).acceptees()).isEqualTo(1);
		assertThat(parOffre.get(0).tauxConversion()).isEqualTo(25.0);
	}

	// ----- Onboarding -----

	@Test
	void laProgressionMoyenneEstLaMoyenneDesDossiersEnCours() {
		when(dossierOnboardingRepository.compterParStatut()).thenReturn(lignes(
				new Object[] {StatutDossierOnboarding.EN_COURS, 2L},
				new Object[] {StatutDossierOnboarding.TERMINE, 1L}));
		// 2 étapes sur 7 (28,57 %) et 4 sur 4 (100 %) : moyenne 64,3 %
		when(etapeOnboardingRepository.avancementParDossier(StatutDossierOnboarding.EN_COURS)).thenReturn(lignes(
				new Object[] {UUID.randomUUID(), 7L, 2L},
				new Object[] {UUID.randomUUID(), 4L, 4L}));

		TableauDeBordResponse.StatsOnboarding onboarding = statistiqueService.tableauDeBord().onboarding();

		assertThat(onboarding.enCours()).isEqualTo(2);
		assertThat(onboarding.termines()).isEqualTo(1);
		assertThat(onboarding.progressionMoyenne()).isEqualTo(64.3);
	}

	@Test
	void sansDossierEnCoursLaProgressionEstAZero() {
		assertThat(statistiqueService.tableauDeBord().onboarding().progressionMoyenne()).isZero();
	}

	// ----- Évolution mensuelle -----

	@Test
	void lEvolutionCompteLesCandidaturesParMoisEtRemplitLesMoisVides() {
		YearMonth courant = YearMonth.now(StatistiqueService.FUSEAU);
		Instant ceMois = courant.atDay(1).atTime(12, 0).atZone(StatistiqueService.FUSEAU).toInstant();
		Instant ilYADeuxMois = courant.minusMonths(2).atDay(1).atTime(12, 0).atZone(StatistiqueService.FUSEAU).toInstant();
		when(candidatureRepository.datesDepotDepuis(any())).thenReturn(List.of(ceMois, ceMois, ilYADeuxMois));

		List<PointEvolution> points = statistiqueService.evolution(3);

		assertThat(points).extracting(PointEvolution::mois).containsExactly(
				courant.minusMonths(2).toString(), courant.minusMonths(1).toString(), courant.toString());
		assertThat(points).extracting(PointEvolution::candidatures).containsExactly(1L, 0L, 2L);
	}

	@Test
	void lEvolutionEstLimiteeEntreUnEtVingtQuatreMois() {
		assertThat(statistiqueService.evolution(100)).hasSize(StatistiqueService.MOIS_MAX);
		assertThat(statistiqueService.evolution(0)).hasSize(1);
	}

	@Test
	void lEvolutionDUnRecruteurNeCompteQueSesOffres() {
		connecterUnRecruteur();

		statistiqueService.evolution(6);

		verify(candidatureRepository).datesDepotDepuisPourRecruteur(any(), any());
		verify(candidatureRepository, never()).datesDepotDepuis(any());
	}

}
