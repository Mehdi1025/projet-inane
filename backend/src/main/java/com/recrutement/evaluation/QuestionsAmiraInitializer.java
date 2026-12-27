package com.recrutement.evaluation;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recrutement.evaluation.dto.ChoixRequest;
import com.recrutement.evaluation.dto.QuestionRequest;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import java.io.InputStream;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Banque QCM AM7 (Amira), chargée une fois en {@code dev} si la banque est vide. */
@Slf4j
@Component
@Profile("dev")
@Order(11)
@RequiredArgsConstructor
class QuestionsAmiraInitializer implements CommandLineRunner {

	private final QuestionRepository questionRepository;
	private final QuestionService questionService;
	private final UtilisateurRepository utilisateurRepository;
	private final ObjectMapper objectMapper = new ObjectMapper();

	@Override
	@Transactional
	public void run(String... args) throws Exception {
		if (questionRepository.count() > 0) {
			return;
		}
		Utilisateur auteur = utilisateurRepository
				.findByEmailIgnoreCase("rh@demo.fr")
				.orElseGet(() -> utilisateurRepository.findAll().stream()
						.filter(u -> u.getRole() == Role.RH)
						.findFirst()
						.orElse(null));
		if (auteur == null) {
			log.warn("Aucun compte RH : questions AM7 non importées (vérifiez DEMO_PASSWORD puis redémarrez).");
			return;
		}

		List<QuestionAm7Json> seeds;
		try (InputStream in = new ClassPathResource("demo/questions-am7.json").getInputStream()) {
			seeds = objectMapper.readValue(in, new TypeReference<>() {});
		}

		for (QuestionAm7Json seed : seeds) {
			List<ChoixRequest> choix =
					seed.choix().stream().map(c -> new ChoixRequest(c.libelle(), c.correct())).toList();
			questionService.creerPour(
					auteur, new QuestionRequest(TypeQuestion.QCM, seed.enonce(), seed.points(), choix));
		}
		log.info("{} questions AM7 importées dans la banque.", seeds.size());
	}

	private record ChoixAm7Json(String libelle, boolean correct) {
	}

	private record QuestionAm7Json(String refAm7, String type, String enonce, int points, List<ChoixAm7Json> choix) {
	}

}