package com.recrutement.evaluation;

import com.recrutement.evaluation.dto.ChoixRequest;
import com.recrutement.evaluation.dto.QuestionRequest;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 5 questions PROVISOIRES (profil dev) en attendant la banque AM7 d'Amira.
 * Créées une seule fois, si la banque est vide et qu'un compte RH existe.
 */
@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
class QuestionsDemoInitializer implements CommandLineRunner {

	private final QuestionRepository questionRepository;
	private final QuestionService questionService;
	private final UtilisateurRepository utilisateurRepository;

	static final List<QuestionRequest> QUESTIONS = List.of(
			new QuestionRequest(TypeQuestion.QCM, "Quelle annotation Spring déclare un contrôleur REST ?", 1, List.of(
					new ChoixRequest("@Service", false),
					new ChoixRequest("@RestController", true),
					new ChoixRequest("@Entity", false),
					new ChoixRequest("@Repository", false))),
			new QuestionRequest(TypeQuestion.QCM, "Quelle commande SQL permet de lire des données ?", 1, List.of(
					new ChoixRequest("SELECT", true),
					new ChoixRequest("INSERT", false),
					new ChoixRequest("UPDATE", false),
					new ChoixRequest("DROP", false))),
			new QuestionRequest(TypeQuestion.QCM, "Quelles méthodes HTTP servent à modifier une ressource ?", 2, List.of(
					new ChoixRequest("PUT", true),
					new ChoixRequest("PATCH", true),
					new ChoixRequest("GET", false),
					new ChoixRequest("HEAD", false))),
			new QuestionRequest(TypeQuestion.OUVERTE,
					"Écrivez une méthode Java qui renvoie le plus grand élément d'une liste d'entiers.", 5, List.of()),
			new QuestionRequest(TypeQuestion.PERSONNALITE,
					"Face à un désaccord technique dans l'équipe, que faites-vous en premier ?", 0, List.of(
					new ChoixRequest("J'écoute les arguments de chacun", false),
					new ChoixRequest("Je propose un prototype pour comparer", false),
					new ChoixRequest("Je laisse décider le responsable", false))));

	@Override
	@Transactional
	public void run(String... args) {
		if (questionRepository.count() > 0) {
			return;
		}
		Utilisateur auteur = utilisateurRepository.findAll().stream()
				.filter(u -> u.getRole() == Role.RH)
				.findFirst()
				.orElse(null);
		if (auteur == null) {
			log.warn("Aucun compte RH : questions de démo non créées (redémarrez après création des comptes).");
			return;
		}
		QUESTIONS.forEach(q -> questionService.creerPour(auteur, q));
		log.info("{} questions de démo créées dans la banque.", QUESTIONS.size());
	}

}
