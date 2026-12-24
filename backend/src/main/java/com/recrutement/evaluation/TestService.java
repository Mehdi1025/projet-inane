package com.recrutement.evaluation;

import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.evaluation.dto.QuestionResponse;
import com.recrutement.evaluation.dto.TestRequest;
import com.recrutement.evaluation.dto.TestResponse;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Composition des tests à partir de la banque de questions. */
@Service
@RequiredArgsConstructor
@Transactional
public class TestService {

	private final EvaluationTestRepository testRepository;
	private final TestQuestionRepository testQuestionRepository;
	private final PassageTestRepository passageRepository;
	private final QuestionService questionService;
	private final UtilisateurRepository utilisateurRepository;
	private final CurrentUser currentUser;

	@Transactional(readOnly = true)
	public List<TestResponse> lister() {
		return testRepository.findAllByOrderByCreatedAtDesc().stream().map(this::reponse).toList();
	}

	@Transactional(readOnly = true)
	public TestResponse obtenir(UUID id) {
		return reponse(charger(id));
	}

	public TestResponse creer(TestRequest request) {
		Utilisateur auteur = utilisateurRepository.findById(currentUser.id())
				.orElseThrow(() -> new NotFoundException("Utilisateur introuvable."));
		EvaluationTest test = new EvaluationTest();
		test.setAuteur(auteur);
		appliquer(test, request);
		test = testRepository.save(test);
		enregistrerQuestions(test, request.questionIds());
		return reponse(test);
	}

	public TestResponse modifier(UUID id, TestRequest request) {
		EvaluationTest test = chargerModifiable(id);
		appliquer(test, request);
		testQuestionRepository.deleteAll(testQuestionRepository.findByTest_IdOrderByOrdreAsc(id));
		testQuestionRepository.flush();
		enregistrerQuestions(test, request.questionIds());
		return reponse(test);
	}

	public void supprimer(UUID id) {
		EvaluationTest test = chargerModifiable(id);
		testQuestionRepository.deleteAll(testQuestionRepository.findByTest_IdOrderByOrdreAsc(id));
		testRepository.delete(test);
	}

	// ----- Outils -----

	EvaluationTest charger(UUID id) {
		return testRepository.findById(id).orElseThrow(() -> new NotFoundException("Test introuvable."));
	}

	private EvaluationTest chargerModifiable(UUID id) {
		EvaluationTest test = charger(id);
		if (!Role.RH.name().equals(currentUser.role()) && !test.getAuteur().getId().equals(currentUser.id())) {
			throw new ForbiddenActionException("Seul l'auteur du test ou la RH peut le modifier.");
		}
		if (passageRepository.existsByTestId(id)) {
			throw new ConflictException("Ce test a déjà été envoyé à des candidats : créez-en une copie.");
		}
		return test;
	}

	private void appliquer(EvaluationTest test, TestRequest request) {
		test.setTitre(request.titre().trim());
		test.setDescription(request.description() == null || request.description().isBlank()
				? null : request.description().trim());
		test.setDureeMinutes(request.dureeMinutes());
	}

	private void enregistrerQuestions(EvaluationTest test, List<UUID> questionIds) {
		Set<UUID> uniques = new LinkedHashSet<>(questionIds);
		if (uniques.size() != questionIds.size()) {
			throw new ConflictException("Une même question ne peut pas apparaître deux fois dans un test.");
		}
		int ordre = 1;
		for (UUID questionId : uniques) {
			Question question = questionService.charger(questionId);
			testQuestionRepository.save(new TestQuestion(test, question, ordre++));
		}
	}

	private TestResponse reponse(EvaluationTest test) {
		List<QuestionResponse> questions = testQuestionRepository.findByTest_IdOrderByOrdreAsc(test.getId()).stream()
				.map(tq -> questionService.reponse(tq.getQuestion()))
				.toList();
		return TestResponse.depuis(test, questions);
	}

}
