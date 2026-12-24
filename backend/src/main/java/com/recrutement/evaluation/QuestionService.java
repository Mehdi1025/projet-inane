package com.recrutement.evaluation;

import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.evaluation.dto.ChoixRequest;
import com.recrutement.evaluation.dto.ChoixResponse;
import com.recrutement.evaluation.dto.QuestionRequest;
import com.recrutement.evaluation.dto.QuestionResponse;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Banque de questions partagée par les recruteurs et la RH. */
@Service
@RequiredArgsConstructor
@Transactional
public class QuestionService {

	private final QuestionRepository questionRepository;
	private final ChoixQuestionRepository choixRepository;
	private final TestQuestionRepository testQuestionRepository;
	private final ReponseRepository reponseRepository;
	private final UtilisateurRepository utilisateurRepository;
	private final CurrentUser currentUser;

	@Transactional(readOnly = true)
	public List<QuestionResponse> lister(TypeQuestion type) {
		List<Question> questions = type == null
				? questionRepository.findAllByOrderByCreatedAtDesc()
				: questionRepository.findByTypeOrderByCreatedAtDesc(type);
		return questions.stream().map(this::reponse).toList();
	}

	@Transactional(readOnly = true)
	public QuestionResponse obtenir(UUID id) {
		return reponse(charger(id));
	}

	public QuestionResponse creer(QuestionRequest request) {
		Utilisateur auteur = utilisateurRepository.findById(currentUser.id())
				.orElseThrow(() -> new NotFoundException("Utilisateur introuvable."));
		return reponse(creerPour(auteur, request));
	}

	/** Utilisé aussi par l'initialisation des questions de démo. */
	Question creerPour(Utilisateur auteur, QuestionRequest request) {
		verifierCoherence(request);
		Question question = new Question();
		question.setAuteur(auteur);
		question.setType(request.type());
		question.setEnonce(request.enonce().trim());
		question.setPoints(request.points());
		question = questionRepository.save(question);
		enregistrerChoix(question, request);
		return question;
	}

	public QuestionResponse modifier(UUID id, QuestionRequest request) {
		Question question = charger(id);
		verifierAuteurOuRh(question);
		if (reponseRepository.existsByQuestionId(id)) {
			throw new ConflictException("Des candidats ont déjà répondu à cette question : créez-en une nouvelle.");
		}
		verifierCoherence(request);
		question.setType(request.type());
		question.setEnonce(request.enonce().trim());
		question.setPoints(request.points());
		choixRepository.deleteByQuestionId(id);
		choixRepository.flush();
		enregistrerChoix(question, request);
		return reponse(question);
	}

	public void supprimer(UUID id) {
		Question question = charger(id);
		verifierAuteurOuRh(question);
		if (testQuestionRepository.existsByQuestion_Id(id)) {
			throw new ConflictException("Cette question est utilisée dans un test : retirez-la du test d'abord.");
		}
		choixRepository.deleteByQuestionId(id);
		questionRepository.delete(question);
	}

	// ----- Outils -----

	Question charger(UUID id) {
		return questionRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("Question introuvable : " + id));
	}

	QuestionResponse reponse(Question question) {
		List<ChoixResponse> choix = choixRepository.findByQuestionIdOrderByLibelleAsc(question.getId()).stream()
				.map(ChoixResponse::depuis)
				.toList();
		return QuestionResponse.depuis(question, choix);
	}

	private void verifierCoherence(QuestionRequest request) {
		List<ChoixRequest> choix = request.choix() == null ? List.of() : request.choix();
		switch (request.type()) {
			case QCM -> {
				if (choix.size() < 2) {
					throw new ConflictException("Un QCM doit avoir au moins 2 choix.");
				}
				if (choix.stream().noneMatch(ChoixRequest::correct)) {
					throw new ConflictException("Un QCM doit avoir au moins une bonne réponse (correct = true).");
				}
			}
			case PERSONNALITE -> {
				if (choix.size() < 2) {
					throw new ConflictException("Une question de personnalité doit avoir au moins 2 choix.");
				}
			}
			case OUVERTE -> {
				if (!choix.isEmpty()) {
					throw new ConflictException("Une question ouverte n'a pas de choix : le candidat écrit sa réponse.");
				}
			}
		}
	}

	private void enregistrerChoix(Question question, QuestionRequest request) {
		if (request.choix() == null) {
			return;
		}
		for (ChoixRequest c : request.choix()) {
			ChoixQuestion choix = new ChoixQuestion();
			choix.setQuestion(question);
			choix.setLibelle(c.libelle().trim());
			// Pas de « bonne réponse » pour une question de personnalité.
			choix.setCorrect(request.type() == TypeQuestion.QCM && c.correct());
			choixRepository.save(choix);
		}
	}

	private void verifierAuteurOuRh(Question question) {
		if (!Role.RH.name().equals(currentUser.role()) && !question.getAuteur().getId().equals(currentUser.id())) {
			throw new ForbiddenActionException("Seul l'auteur de la question ou la RH peut la modifier.");
		}
	}

}
