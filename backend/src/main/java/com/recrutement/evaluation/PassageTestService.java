package com.recrutement.evaluation;

import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.CandidatureRepository;
import com.recrutement.candidature.StatutCandidature;
import com.recrutement.common.event.TestEnvoyeEvent;
import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.evaluation.dto.CopieCandidatResponse;
import com.recrutement.evaluation.dto.CopieCandidatResponse.ChoixCandidat;
import com.recrutement.evaluation.dto.CopieCandidatResponse.QuestionCandidat;
import com.recrutement.evaluation.dto.EnvoiTestRequest;
import com.recrutement.evaluation.dto.PassageResponse;
import com.recrutement.evaluation.dto.SoumissionRequest;
import com.recrutement.evaluation.dto.SoumissionRequest.ReponseRequest;
import com.recrutement.utilisateur.Role;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A6 : envoi d'un test à un candidat, passage chronométré, enregistrement des réponses. */
@Service
@RequiredArgsConstructor
@Transactional
public class PassageTestService {

	/** Petite marge pour la latence réseau à la soumission. */
	private static final Duration MARGE = Duration.ofMinutes(2);

	private final PassageTestRepository passageRepository;
	private final EvaluationTestRepository testRepository;
	private final TestQuestionRepository testQuestionRepository;
	private final ChoixQuestionRepository choixRepository;
	private final ReponseRepository reponseRepository;
	private final CandidatureRepository candidatureRepository;
	private final CorrectionService correctionService;
	private final ApplicationEventPublisher eventPublisher;
	private final CurrentUser currentUser;

	// ----- Recruteur / RH -----

	public PassageResponse envoyer(EnvoiTestRequest request) {
		Candidature candidature = candidatureRepository.findById(request.candidatureId())
				.orElseThrow(() -> new NotFoundException("Candidature introuvable."));
		verifierGestionnaire(candidature);
		if (candidature.getStatut() != StatutCandidature.EN_COURS
				&& candidature.getStatut() != StatutCandidature.ENTRETIEN) {
			throw new ConflictException("On ne peut envoyer un test qu'à une candidature EN_COURS ou ENTRETIEN.");
		}
		EvaluationTest test = testRepository.findById(request.testId())
				.orElseThrow(() -> new NotFoundException("Test introuvable."));
		if (passageRepository.existsByTestIdAndCandidatureId(test.getId(), candidature.getId())) {
			throw new ConflictException("Ce test a déjà été envoyé à ce candidat.");
		}
		Instant dateLimite = request.dateLimite().toInstant();
		if (dateLimite.isBefore(Instant.now().plus(Duration.ofHours(1)))) {
			throw new ConflictException("La date limite doit être au moins dans une heure.");
		}

		PassageTest passage = new PassageTest();
		passage.setTest(test);
		passage.setCandidature(candidature);
		passage.setDateLimite(dateLimite);
		passage.setStatut(StatutPassageTest.ENVOYE);
		passage = passageRepository.save(passage);

		// Notification « Test à passer » au candidat (M6).
		eventPublisher.publishEvent(new TestEnvoyeEvent(passage.getId()));
		return PassageResponse.depuis(passage);
	}

	@Transactional
	public List<PassageResponse> parCandidature(UUID candidatureId) {
		Candidature candidature = candidatureRepository.findById(candidatureId)
				.orElseThrow(() -> new NotFoundException("Candidature introuvable."));
		verifierGestionnaire(candidature);
		return passageRepository.findByCandidatureIdOrderByCreatedAtDesc(candidatureId).stream()
				.peek(this::mettreAJourExpiration)
				.map(PassageResponse::depuis)
				.toList();
	}

	// ----- Candidat -----

	@Transactional
	public List<PassageResponse> mesTests() {
		return passageRepository.findByCandidatureCandidatIdOrderByCreatedAtDesc(currentUser.id()).stream()
				.peek(this::mettreAJourExpiration)
				.map(PassageResponse::pourCandidat)
				.toList();
	}

	/** Lance le chronomètre et renvoie les questions (sans les bonnes réponses). */
	public CopieCandidatResponse demarrer(UUID passageId) {
		PassageTest passage = chargerPourCandidat(passageId);
		mettreAJourExpiration(passage);
		switch (passage.getStatut()) {
			case ENVOYE -> {
				passage.setStatut(StatutPassageTest.EN_COURS);
				passage.setDebutLe(Instant.now());
			}
			case EN_COURS -> {
				// Page rechargée : on renvoie la copie, le chronomètre continue.
			}
			case TERMINE -> throw new ConflictException("Vous avez déjà rendu ce test.");
			case EXPIRE -> throw new ConflictException("Ce test a expiré.");
		}
		return copie(passage);
	}

	public PassageResponse soumettre(UUID passageId, SoumissionRequest request) {
		PassageTest passage = chargerPourCandidat(passageId);
		mettreAJourExpiration(passage);
		if (passage.getStatut() != StatutPassageTest.EN_COURS) {
			throw new ConflictException("Ce test n'est pas en cours (statut " + passage.getStatut() + ").");
		}

		// Questions du test et choix autorisés pour chacune.
		Map<UUID, Question> questions = new HashMap<>();
		for (TestQuestion tq : testQuestionRepository.findByTest_IdOrderByOrdreAsc(passage.getTest().getId())) {
			questions.put(tq.getQuestion().getId(), tq.getQuestion());
		}
		Set<UUID> dejaRepondues = new HashSet<>();
		for (ReponseRequest r : request.reponses()) {
			Question question = questions.get(r.questionId());
			if (question == null) {
				throw new ConflictException("La question " + r.questionId() + " ne fait pas partie de ce test.");
			}
			if (!dejaRepondues.add(question.getId())) {
				throw new ConflictException("Une question ne peut recevoir qu'une seule réponse.");
			}
			enregistrerReponse(passage, question, r);
		}

		passage.setStatut(StatutPassageTest.TERMINE);
		passage.setFinLe(Instant.now());
		reponseRepository.flush();
		// A7 : correction automatique des QCM dès la remise de la copie.
		correctionService.corrigerAutomatiquement(passage);
		return PassageResponse.pourCandidat(passage);
	}

	// ----- Outils internes -----

	private void enregistrerReponse(PassageTest passage, Question question, ReponseRequest r) {
		List<UUID> choixIds = r.choixIds() == null ? List.of() : r.choixIds();
		switch (question.getType()) {
			case OUVERTE -> {
				if (!choixIds.isEmpty()) {
					throw new ConflictException("Une question ouverte attend un texte, pas des choix.");
				}
				Reponse reponse = nouvelle(passage, question);
				reponse.setTexte(r.texte() == null ? "" : r.texte().trim());
				reponseRepository.save(reponse);
			}
			case PERSONNALITE, QCM -> {
				if (question.getType() == TypeQuestion.PERSONNALITE && choixIds.size() > 1) {
					throw new ConflictException("Une question de personnalité n'accepte qu'un seul choix.");
				}
				Map<UUID, ChoixQuestion> autorises = new HashMap<>();
				choixRepository.findByQuestionIdOrderByLibelleAsc(question.getId())
						.forEach(c -> autorises.put(c.getId(), c));
				for (UUID choixId : new HashSet<>(choixIds)) {
					ChoixQuestion choix = autorises.get(choixId);
					if (choix == null) {
						throw new ConflictException("Le choix " + choixId + " n'appartient pas à cette question.");
					}
					// Une ligne par case cochée (la correction se fait en A7).
					Reponse reponse = nouvelle(passage, question);
					reponse.setChoix(choix);
					reponseRepository.save(reponse);
				}
			}
		}
	}

	private static Reponse nouvelle(PassageTest passage, Question question) {
		Reponse reponse = new Reponse();
		reponse.setPassage(passage);
		reponse.setQuestion(question);
		return reponse;
	}

	/** Passe le test à EXPIRE si la date limite ou le chronomètre sont dépassés. */
	private void mettreAJourExpiration(PassageTest passage) {
		Instant maintenant = Instant.now();
		if (passage.getStatut() == StatutPassageTest.ENVOYE && maintenant.isAfter(passage.getDateLimite())) {
			passage.setStatut(StatutPassageTest.EXPIRE);
		}
		if (passage.getStatut() == StatutPassageTest.EN_COURS && passage.getDebutLe() != null) {
			Instant finAutorisee = passage.getDebutLe()
					.plus(Duration.ofMinutes(passage.getTest().getDureeMinutes()))
					.plus(MARGE);
			if (maintenant.isAfter(finAutorisee)) {
				passage.setStatut(StatutPassageTest.EXPIRE);
				passage.setFinLe(finAutorisee);
			}
		}
	}

	private CopieCandidatResponse copie(PassageTest passage) {
		EvaluationTest test = passage.getTest();
		List<QuestionCandidat> questions = testQuestionRepository.findByTest_IdOrderByOrdreAsc(test.getId()).stream()
				.map(tq -> {
					Question q = tq.getQuestion();
					List<ChoixCandidat> choix = choixRepository.findByQuestionIdOrderByLibelleAsc(q.getId()).stream()
							.map(c -> new ChoixCandidat(c.getId(), c.getLibelle()))
							.toList();
					return new QuestionCandidat(q.getId(), tq.getOrdre(), q.getType(), q.getEnonce(), q.getPoints(), choix);
				})
				.toList();
		return new CopieCandidatResponse(
				passage.getId(),
				test.getTitre(),
				test.getDescription(),
				test.getDureeMinutes(),
				passage.getDebutLe(),
				passage.getDebutLe().plusSeconds(test.getDureeMinutes() * 60L),
				questions);
	}

	private PassageTest chargerPourCandidat(UUID passageId) {
		PassageTest passage = passageRepository.findById(passageId)
				.orElseThrow(() -> new NotFoundException("Test introuvable."));
		if (!passage.getCandidature().getCandidat().getId().equals(currentUser.id())) {
			throw new ForbiddenActionException("Ce test ne vous est pas destiné.");
		}
		return passage;
	}

	/** RH : tout. Recruteur : seulement les candidatures de ses offres. */
	private void verifierGestionnaire(Candidature candidature) {
		if (Role.RH.name().equals(currentUser.role())) {
			return;
		}
		if (!candidature.getOffre().getRecruteur().getId().equals(currentUser.id())) {
			throw new ForbiddenActionException("Cette candidature concerne l'offre d'un autre recruteur.");
		}
	}

}
