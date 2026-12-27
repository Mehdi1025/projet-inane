package com.recrutement.ia.extraction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.CandidatureRepository;
import com.recrutement.candidature.StatutCandidature;
import com.recrutement.ia.AnalyseCv;
import com.recrutement.ia.AnalyseCvRepository;
import com.recrutement.ia.StatutAnalyseCv;
import com.recrutement.ia.config.IaProperties;
import com.recrutement.ia.llm.FournisseurIA;
import com.recrutement.ia.llm.IaIndisponibleException;
import com.recrutement.ia.referentiel.ReferentielCompetences;
import com.recrutement.ia.referentiel.ReferentielCompetencesService;
import com.recrutement.offre.StatutOffre;
import com.recrutement.support.Fabrique;
import com.recrutement.support.TransactionSansRessourceManager;
import com.recrutement.utilisateur.Role;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@ExtendWith(MockitoExtension.class)
class ExtractionCvServiceTest {

	private static final String REPONSE_IA =
			"{\"competences\":[\"Java\"],"
					+ "\"experiences\":[{\"poste\":\"Dev\",\"entreprise\":null,"
					+ "\"debut\":null,\"fin\":null,\"description\":null}],"
					+ "\"formations\":[]}";

	private static final String REPONSE_IA_COMPLETE =
			"{\"competences\":[\"Java\"],"
					+ "\"experiences\":[{\"poste\":\"Dev senior\",\"entreprise\":\"ACME\","
					+ "\"debut\":\"2020\",\"fin\":\"present\",\"description\":\"Backend\"}],"
					+ "\"formations\":[{\"diplome\":\"Master informatique\","
					+ "\"etablissement\":\"Université\",\"annee\":\"2019\"}]}";

	private CandidatureRepository candidatureRepository;
	private AnalyseCvRepository analyseCvRepository;
	private ExtracteurTexteCv extracteurTexteCv;
	private FournisseurIA fournisseurIA;
	private ExtractionCvService service;

	private UUID candidatureId;
	private Candidature candidature;
	private final Map<UUID, AnalyseCv> analysesEnMemoire = new HashMap<>();

	@BeforeEach
	void setUp() throws Exception {
		analysesEnMemoire.clear();
		candidatureRepository = mock(CandidatureRepository.class);
		analyseCvRepository = mock(AnalyseCvRepository.class);
		extracteurTexteCv = mock(ExtracteurTexteCv.class);
		fournisseurIA = mock(FournisseurIA.class);

		var referentiel = new ReferentielCompetencesService(null);
		referentiel.indexer(
				new ReferentielCompetences(
								List.of(new ReferentielCompetences.Entree("Java", List.of())))
						.competences());

		IaProperties iaProperties =
				new IaProperties("cle", "https://api.example.com", "modele", 30, 12000);

		service =
				new ExtractionCvService(
						candidatureRepository,
						analyseCvRepository,
						extracteurTexteCv,
						fournisseurIA,
						iaProperties,
						referentiel,
						new TransactionSansRessourceManager(),
						new ClassPathResource("ia/prompt-extraction-cv.txt"));

		var recruteur = Fabrique.utilisateur(Role.RECRUTEUR);
		var offre = Fabrique.offre(recruteur, StatutOffre.PUBLIEE);
		var candidat = Fabrique.utilisateur(Role.CANDIDAT);
		candidature =
				Fabrique.candidature(offre, candidat, StatutCandidature.RECUE);
		candidatureId = UUID.randomUUID();
		candidature.setId(candidatureId);

		when(analyseCvRepository.save(any(AnalyseCv.class)))
				.thenAnswer(
						invocation -> {
							AnalyseCv analyse = invocation.getArgument(0);
							if (analyse.getId() == null) {
								analyse.setId(UUID.randomUUID());
							}
							analysesEnMemoire.put(analyse.getId(), analyse);
							return analyse;
						});
		when(analyseCvRepository.findById(any(UUID.class)))
				.thenAnswer(
						invocation -> {
							UUID id = invocation.getArgument(0);
							return Optional.ofNullable(analysesEnMemoire.get(id));
						});
	}

	@Test
	void succesMarqueTermineeEtRemplitLesColonnesJson() {
		preparerCandidatureEtExtraction("CV développeur Java");
		when(fournisseurIA.estActif()).thenReturn(true);
		when(fournisseurIA.completerJson(anyString(), anyString())).thenReturn(REPONSE_IA_COMPLETE);

		service.analyser(candidatureId);

		AnalyseCv finale =
				analysesEnMemoire.values().stream()
						.filter(a -> a.getStatut() == StatutAnalyseCv.TERMINEE)
						.findFirst()
						.orElseThrow();
		assertThat(finale.getCompetences()).contains("Java");
		assertThat(finale.getExperiences()).contains("Dev senior").contains("ACME");
		assertThat(finale.getFormations()).contains("Master informatique");
	}

	@Test
	void texteLongEstTronqueAvantEnvoi() {
		String cvLong = "A".repeat(20_000);
		preparerCandidatureEtExtraction(cvLong);
		when(fournisseurIA.estActif()).thenReturn(true);
		ArgumentCaptor<String> promptUtilisateur = ArgumentCaptor.forClass(String.class);
		when(fournisseurIA.completerJson(anyString(), promptUtilisateur.capture()))
				.thenReturn(REPONSE_IA);

		service.analyser(candidatureId);

		String prompt = promptUtilisateur.getValue();
		int debutCv = prompt.indexOf("<cv>\n") + "<cv>\n".length();
		int finCv = prompt.indexOf("\n</cv>");
		String cvEnvoye = prompt.substring(debutCv, finCv);
		assertThat(cvEnvoye).hasSize(12_000);
		assertThat(cvEnvoye).isEqualTo("A".repeat(12_000));
	}

	@Test
	void completerJsonEstAppeleHorsTransaction() {
		preparerCandidatureEtExtraction("CV Java développeur");
		when(fournisseurIA.estActif()).thenReturn(true);
		when(fournisseurIA.completerJson(anyString(), anyString()))
				.thenAnswer(
						invocation -> {
							assertThat(TransactionSynchronizationManager.isActualTransactionActive())
									.isFalse();
							verify(analyseCvRepository, atLeastOnce())
									.save(
											argThat(
													a ->
															a.getStatut()
																	== StatutAnalyseCv
																			.EN_ATTENTE));
							return REPONSE_IA;
						});

		service.analyser(candidatureId);

		ArgumentCaptor<AnalyseCv> captor = ArgumentCaptor.forClass(AnalyseCv.class);
		verify(analyseCvRepository, atLeastOnce()).save(captor.capture());
		assertThat(
						captor.getAllValues().stream()
								.anyMatch(a -> a.getStatut() == StatutAnalyseCv.TERMINEE))
				.isTrue();
	}

	@Test
	void texteVideMarqueEchecSansAppelerLIA() {
		preparerCandidatureEtExtraction("   ");

		service.analyser(candidatureId);

		verify(fournisseurIA, org.mockito.Mockito.never()).completerJson(anyString(), anyString());
		verify(analyseCvRepository, atLeastOnce())
				.save(argThat(a -> a.getStatut() == StatutAnalyseCv.ECHEC));
	}

	@Test
	void iaInactiveMarqueEchecSansCompleterJson() {
		preparerCandidatureEtExtraction("CV lisible");
		when(fournisseurIA.estActif()).thenReturn(false);

		service.analyser(candidatureId);

		verify(fournisseurIA, org.mockito.Mockito.never()).completerJson(anyString(), anyString());
		verify(analyseCvRepository, atLeastOnce())
				.save(argThat(a -> a.getStatut() == StatutAnalyseCv.ECHEC));
	}

	@Test
	void erreurFournisseurMarqueEchec() {
		preparerCandidatureEtExtraction("CV lisible");
		when(fournisseurIA.estActif()).thenReturn(true);
		when(fournisseurIA.completerJson(anyString(), anyString()))
				.thenThrow(new IaIndisponibleException("indisponible"));

		service.analyser(candidatureId);

		verify(analyseCvRepository, atLeastOnce())
				.save(argThat(a -> a.getStatut() == StatutAnalyseCv.ECHEC));
	}

	private void preparerCandidatureEtExtraction(String texteCv) {
		when(candidatureRepository.findById(candidatureId)).thenReturn(Optional.of(candidature));
		when(analyseCvRepository.findByCandidature_Id(candidatureId))
				.thenReturn(Optional.empty());
		when(extracteurTexteCv.extraireTexte(candidature.getCvChemin())).thenReturn(texteCv);
	}
}