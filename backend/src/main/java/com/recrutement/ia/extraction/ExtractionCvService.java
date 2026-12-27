package com.recrutement.ia.extraction;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.CandidatureRepository;
import com.recrutement.ia.AnalyseCv;
import com.recrutement.ia.AnalyseCvRepository;
import com.recrutement.ia.StatutAnalyseCv;
import com.recrutement.ia.config.IaProperties;
import com.recrutement.ia.llm.FournisseurIA;
import com.recrutement.ia.llm.IaIndisponibleException;
import com.recrutement.ia.referentiel.ReferentielCompetencesService;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
public class ExtractionCvService {

	private final CandidatureRepository candidatureRepository;
	private final AnalyseCvRepository analyseCvRepository;
	private final ExtracteurTexteCv extracteurTexteCv;
	private final FournisseurIA fournisseurIA;
	private final IaProperties iaProperties;
	private final String promptSysteme;
	private final ObjectMapper objectMapper = new ObjectMapper();
	private final LecteurReponseCv lecteurReponseCv;
	private final TransactionTemplate transactionCourte;

	public ExtractionCvService(
			CandidatureRepository candidatureRepository,
			AnalyseCvRepository analyseCvRepository,
			ExtracteurTexteCv extracteurTexteCv,
			FournisseurIA fournisseurIA,
			IaProperties iaProperties,
			ReferentielCompetencesService referentielCompetencesService,
			PlatformTransactionManager transactionManager,
			@Value("classpath:ia/prompt-extraction-cv.txt") Resource promptExtractionCv)
			throws IOException {
		this.candidatureRepository = candidatureRepository;
		this.analyseCvRepository = analyseCvRepository;
		this.extracteurTexteCv = extracteurTexteCv;
		this.fournisseurIA = fournisseurIA;
		this.iaProperties = iaProperties;
		this.lecteurReponseCv = new LecteurReponseCv(referentielCompetencesService);
		this.transactionCourte = new TransactionTemplate(transactionManager);
		this.transactionCourte.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		try (InputStream in = promptExtractionCv.getInputStream()) {
			this.promptSysteme = new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	public void analyser(UUID candidatureId) {
		executerAnalyse(candidatureId);
	}

	public void relancer(UUID candidatureId) {
		executerAnalyse(candidatureId);
	}

	private void executerAnalyse(UUID candidatureId) {
		ContextePreparation contexte =
				transactionCourte.execute(status -> preparerEtExtraire(candidatureId));
		if (contexte == null) {
			return;
		}

		if (contexte.texteVide()) {
			transactionCourte.executeWithoutResult(status -> marquerEchecParId(contexte.analyseId()));
			return;
		}
		if (!fournisseurIA.estActif()) {
			log.info(
					"Analyse CV ignorée (IA désactivée) pour la candidature id={}", candidatureId);
			transactionCourte.executeWithoutResult(status -> marquerEchecParId(contexte.analyseId()));
			return;
		}

		try {
			String texteEnvoi = tronquerTexte(contexte.texteBrut());
			String promptUtilisateur =
					"Voici le texte du CV entre les balises <cv>.\n<cv>\n"
							+ texteEnvoi
							+ "\n</cv>";
			String reponseJson = fournisseurIA.completerJson(promptSysteme, promptUtilisateur);
			CvStructure structure = lecteurReponseCv.lire(reponseJson);
			UUID analyseId = contexte.analyseId();
			transactionCourte.executeWithoutResult(
					status -> enregistrerSucces(analyseId, structure));
		}
		catch (IaIndisponibleException | ReponseIaInvalideException ex) {
			log.warn(
					"Analyse CV en échec pour la candidature id={} : {}",
					candidatureId,
					ex.getMessage());
			transactionCourte.executeWithoutResult(status -> marquerEchecParId(contexte.analyseId()));
		}
		catch (RuntimeException ex) {
			log.warn(
					"Analyse CV en échec inattendu pour la candidature id={}",
					candidatureId,
					ex);
			transactionCourte.executeWithoutResult(status -> marquerEchecParId(contexte.analyseId()));
		}
	}

	private ContextePreparation preparerEtExtraire(UUID candidatureId) {
		Candidature candidature =
				candidatureRepository
						.findById(candidatureId)
						.orElseGet(
								() -> {
									log.warn(
											"CandidatureDeposeeEvent ignoré pour l'analyse CV — candidature introuvable id={}",
											candidatureId);
									return null;
								});
		if (candidature == null) {
			return null;
		}

		AnalyseCv analyse = preparerAnalyse(candidature);
		String texteBrut = extracteurTexteCv.extraireTexte(candidature.getCvChemin());
		analyse.setTexteBrut(texteBrut);
		analyse.setStatut(StatutAnalyseCv.EN_ATTENTE);
		analyse.setCompetences(null);
		analyse.setExperiences(null);
		analyse.setFormations(null);
		analyseCvRepository.save(analyse);
		return new ContextePreparation(analyse.getId(), texteBrut);
	}

	private void enregistrerSucces(UUID analyseId, CvStructure structure) {
		AnalyseCv analyse =
				analyseCvRepository
						.findById(analyseId)
						.orElseThrow(
								() ->
										new IllegalStateException(
												"Analyse CV introuvable id=" + analyseId));
		try {
			analyse.setCompetences(objectMapper.writeValueAsString(structure.competences()));
			analyse.setExperiences(objectMapper.writeValueAsString(structure.experiences()));
			analyse.setFormations(objectMapper.writeValueAsString(structure.formations()));
		}
		catch (IOException ex) {
			throw new IllegalStateException(
					"Impossible de sérialiser l'analyse CV id=" + analyseId, ex);
		}
		analyse.setStatut(StatutAnalyseCv.TERMINEE);
		analyseCvRepository.save(analyse);
	}

	private void marquerEchecParId(UUID analyseId) {
		analyseCvRepository
				.findById(analyseId)
				.ifPresent(
						analyse -> {
							analyse.setStatut(StatutAnalyseCv.ECHEC);
							analyse.setCompetences(null);
							analyse.setExperiences(null);
							analyse.setFormations(null);
							analyseCvRepository.save(analyse);
						});
	}

	private AnalyseCv preparerAnalyse(Candidature candidature) {
		return analyseCvRepository
				.findByCandidature_Id(candidature.getId())
				.orElseGet(
						() -> {
							AnalyseCv nouvelle = new AnalyseCv();
							nouvelle.setCandidature(candidature);
							return nouvelle;
						});
	}

	private String tronquerTexte(String texte) {
		int max = iaProperties.longueurMaxTexte();
		if (texte.length() <= max) {
			return texte;
		}
		return texte.substring(0, max);
	}

	private record ContextePreparation(UUID analyseId, String texteBrut) {

		boolean texteVide() {
			return texteBrut == null || texteBrut.isBlank();
		}
	}
}