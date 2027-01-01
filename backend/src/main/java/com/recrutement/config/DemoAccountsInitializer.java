package com.recrutement.config;

import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;

@Slf4j
@Configuration
@Profile("dev")
@RequiredArgsConstructor
public class DemoAccountsInitializer {

	private final UtilisateurRepository utilisateurRepository;
	private final PasswordEncoder passwordEncoder;

	@Value("${DEMO_PASSWORD:}")
	private String demoPassword;

	@Bean
	@Order(5)
	CommandLineRunner initialiserComptesDemo() {
		return args -> {
			if (demoPassword == null || demoPassword.isBlank()) {
				log.warn("DEMO_PASSWORD non défini — comptes de démo non créés.");
				return;
			}
			creerSiAbsent("rh@demo.fr", Role.RH, "Alex", "RH");
			creerSiAbsent("recruteur@demo.fr", Role.RECRUTEUR, "Rémi", "Recruteur");
			creerSiAbsent("candidat@demo.fr", Role.CANDIDAT, "Camille", "Candidat");
		};
	}

	private void creerSiAbsent(String email, Role role, String prenom, String nom) {
		var existant = utilisateurRepository.findByEmailIgnoreCase(email);
		if (existant.isPresent()) {
			synchroniserMotDePasseDemo(existant.get());
			return;
		}
		Utilisateur utilisateur = new Utilisateur();
		utilisateur.setEmail(email);
		utilisateur.setMotDePasseHash(passwordEncoder.encode(demoPassword));
		utilisateur.setPrenom(prenom);
		utilisateur.setNom(nom);
		utilisateur.setRole(role);
		utilisateur.setActif(true);
		utilisateurRepository.save(utilisateur);
		log.info("Compte de démo créé : {}", email);
	}

	/** Si DEMO_PASSWORD change dans .env, réaligne le hash des comptes @demo.fr. */
	private void synchroniserMotDePasseDemo(Utilisateur utilisateur) {
		if (!passwordEncoder.matches(demoPassword, utilisateur.getMotDePasseHash())) {
			utilisateur.setMotDePasseHash(passwordEncoder.encode(demoPassword));
			utilisateurRepository.save(utilisateur);
			log.info("Mot de passe de démo resynchronisé : {}", utilisateur.getEmail());
		}
	}

}