package com.recrutement.evaluation;

import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.evaluation.dto.CopieCorrigeeResponse;
import com.recrutement.evaluation.dto.CopieCorrigeeResponse.ChoixCorrige;
import com.recrutement.evaluation.dto.CopieCorrigeeResponse.QuestionCorrigee;
import com.recrutement.evaluation.dto.CorrectionRequest;
import com.recrutement.evaluation.dto.PassageResponse;
import com.recrutement.utilisateur.Role;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A7 : correction des tests.
 * - QCM : automatique, tout ou rien (le candidat doit cocher exactement les bonnes réponses).
 * - OUVERTE : notée à la main par le recruteur.
 * - PERSONNALITE : jamais notée.
 * Score total = (points obtenus / points possibles) × 100, stocké dans passage.scoreTotal.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class CorrectionService {

	private final PassageTestRepository passageRepository;
	private final TestQuestionRepository testQuestionRepository;
	private final ChoixQuestionRepository choixRepository;
	private final ReponseRepository reponseRepository;
	private final CurrentUser currentUser;

	/** Appelée automatiquement quand le candidat rend sa copie. */
	public void corrigerAutomatiquement(PassageTest passage) {
		List<Reponse> reponses = reponseRepository.findByPassageId(passage.getId());
		Map<UUID, List<Reponse>> parQuestion = reponses.stream()
				.collect(Collectors.groupingBy(r -> r.getQuestion().getId()));

		int scoreAuto = 0;
		for (TestQuestion tq : questions(passage)) {
			Question question = tq.getQuestion();
			if (question.getType() != TypeQuestion.QCM) {
				continue;
			}
			List<Reponse> lignes = parQuestion.getOrDefault(question.getId(), List.of());
			Set<UUID> coches = lignes.stream()
					.filter(r -> r.getChoix() != null)
					.map(r -> r.getChoix().getId())
					.collect(Collectors.toSet());
			Set<UUID> bons = choixRepository.findByQuestionIdOrderByLibelleAsc(question.getId()).stream()
					.filter(ChoixQuestion::isCorrect)
					.map(ChoixQuestion::getId)
					.collect(Collectors.toSet());
			boolean juste = !coches.isEmpty() && coches.equals(bons);
			int points = juste ? question.getPoints() : 0;
			scoreAuto += points;
			// Les points sont portés par la première ligne, 0 sur les autres (une ligne par case cochée).
			for (int i = 0; i < lignes.size(); i++) {
				lignes.get(i).setPointsObtenus(BigDecimal.valueOf(i == 0 ? points : 0));
			}
		}
		passage.setScoreAuto(scoreAuto);
		recalculerTotal(passage);
	}

	/** Le recruteur note les questions ouvertes. */
	public CopieCorrigeeResponse corrigerManuellement(UUID passageId, CorrectionRequest request) {
		PassageTest passage = chargerPourGestionnaire(passageId);
		if (passage.getStatut() != StatutPassageTest.TERMINE) {
			throw new ConflictException("On ne peut corriger qu'un test rendu (TERMINE).");
		}
		Map<UUID, Question> ouvertes = new HashMap<>();
		for (TestQuestion tq : questions(passage)) {
			if (tq.getQuestion().getType() == TypeQuestion.OUVERTE) {
				ouvertes.put(tq.getQuestion().getId(), tq.getQuestion());
			}
		}
		Map<UUID, Reponse> reponsesOuvertes = new HashMap<>();
		reponseRepository.findByPassageId(passageId).stream()
				.filter(r -> ouvertes.containsKey(r.getQuestion().getId()))
				.forEach(r -> reponsesOuvertes.put(r.getQuestion().getId(), r));

		for (CorrectionRequest.NoteQuestion note : request.notes()) {
			Question question = ouvertes.get(note.questionId());
			if (question == null) {
				throw new ConflictException("La question " + note.questionId() + " n'est pas une question ouverte de ce test.");
			}
			if (note.points() > question.getPoints()) {
				throw new ConflictException("Maximum " + question.getPoints() + " point(s) pour cette question.");
			}
			Reponse reponse = reponsesOuvertes.get(question.getId());
			if (reponse == null) {
				// Le candidat n'a pas répondu : on crée une réponse vide pour garder la note.
				reponse = new Reponse();
				reponse.setPassage(passage);
				reponse.setQuestion(question);
				reponse.setTexte("");
				reponsesOuvertes.put(question.getId(), reponse);
			}
			reponse.setPointsObtenus(BigDecimal.valueOf(note.points()));
			reponseRepository.save(reponse);
		}
		passage.setScoreManuel(reponsesOuvertes.values().stream()
				.filter(r -> r.getPointsObtenus() != null)
				.mapToInt(r -> r.getPointsObtenus().intValue())
				.sum());
		recalculerTotal(passage);
		return copie(passage);
	}

	@Transactional(readOnly = true)
	public CopieCorrigeeResponse obtenirCopie(UUID passageId) {
		return copie(chargerPourGestionnaire(passageId));
	}

	// ----- Outils internes -----

	/**
	 * Le total n'est calculé que lorsque toutes les questions ouvertes sont notées
	 * (sinon il reste vide : « en attente de correction »).
	 */
	private void recalculerTotal(PassageTest passage) {
		int maxAuto = 0;
		int maxManuel = 0;
		for (TestQuestion tq : questions(passage)) {
			switch (tq.getQuestion().getType()) {
				case QCM -> maxAuto += tq.getQuestion().getPoints();
				case OUVERTE -> maxManuel += tq.getQuestion().getPoints();
				case PERSONNALITE -> {
				}
			}
		}
		if (!correctionManuelleTerminee(passage)) {
			passage.setScoreTotal(null);
			return;
		}
		int obtenus = valeur(passage.getScoreAuto()) + valeur(passage.getScoreManuel());
		int max = maxAuto + maxManuel;
		passage.setScoreTotal(max == 0
				? null
				: BigDecimal.valueOf(obtenus * 100.0 / max).setScale(2, RoundingMode.HALF_UP));
	}

	private boolean correctionManuelleTerminee(PassageTest passage) {
		Set<UUID> ouvertes = questions(passage).stream()
				.filter(tq -> tq.getQuestion().getType() == TypeQuestion.OUVERTE)
				.map(tq -> tq.getQuestion().getId())
				.collect(Collectors.toSet());
		if (ouvertes.isEmpty()) {
			return true;
		}
		Set<UUID> notees = reponseRepository.findByPassageId(passage.getId()).stream()
				.filter(r -> ouvertes.contains(r.getQuestion().getId()) && r.getPointsObtenus() != null)
				.map(r -> r.getQuestion().getId())
				.collect(Collectors.toSet());
		return notees.containsAll(ouvertes);
	}

	private CopieCorrigeeResponse copie(PassageTest passage) {
		Map<UUID, List<Reponse>> parQuestion = reponseRepository.findByPassageId(passage.getId()).stream()
				.collect(Collectors.groupingBy(r -> r.getQuestion().getId()));
		int maxAuto = 0;
		int maxManuel = 0;
		List<QuestionCorrigee> lignes = new java.util.ArrayList<>();
		for (TestQuestion tq : questions(passage)) {
			Question q = tq.getQuestion();
			if (q.getType() == TypeQuestion.QCM) {
				maxAuto += q.getPoints();
			}
			if (q.getType() == TypeQuestion.OUVERTE) {
				maxManuel += q.getPoints();
			}
			List<Reponse> reponses = parQuestion.getOrDefault(q.getId(), List.of());
			Set<UUID> coches = reponses.stream()
					.filter(r -> r.getChoix() != null)
					.map(r -> r.getChoix().getId())
					.collect(Collectors.toSet());
			List<ChoixCorrige> choix = choixRepository.findByQuestionIdOrderByLibelleAsc(q.getId()).stream()
					.map(c -> new ChoixCorrige(c.getId(), c.getLibelle(), c.isCorrect(), coches.contains(c.getId())))
					.toList();
			String texte = reponses.stream().map(Reponse::getTexte).filter(t -> t != null).findFirst().orElse(null);
			BigDecimal points = q.getType() == TypeQuestion.PERSONNALITE
					? null
					: reponses.stream()
							.map(Reponse::getPointsObtenus)
							.filter(p -> p != null)
							.reduce(BigDecimal::add)
							.orElse(q.getType() == TypeQuestion.QCM && passage.getScoreAuto() != null
									? BigDecimal.ZERO : null);
			lignes.add(new QuestionCorrigee(q.getId(), tq.getOrdre(), q.getType(), q.getEnonce(), q.getPoints(),
					choix, texte, points));
		}
		return new CopieCorrigeeResponse(
				PassageResponse.depuis(passage), maxAuto, maxManuel, correctionManuelleTerminee(passage), lignes);
	}

	private List<TestQuestion> questions(PassageTest passage) {
		return testQuestionRepository.findByTest_IdOrderByOrdreAsc(passage.getTest().getId());
	}

	private PassageTest chargerPourGestionnaire(UUID passageId) {
		PassageTest passage = passageRepository.findById(passageId)
				.orElseThrow(() -> new NotFoundException("Test introuvable."));
		if (!Role.RH.name().equals(currentUser.role())
				&& !passage.getCandidature().getOffre().getRecruteur().getId().equals(currentUser.id())) {
			throw new ForbiddenActionException("Cette candidature concerne l'offre d'un autre recruteur.");
		}
		return passage;
	}

	private static int valeur(Integer v) {
		return v == null ? 0 : v;
	}

}
