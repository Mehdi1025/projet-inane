package com.recrutement.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recrutement.offre.Offre;
import com.recrutement.offre.OffreRepository;
import com.recrutement.offre.StatutOffre;
import com.recrutement.offre.TypeContrat;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Offres fictives AM4 (Amira) : chargées une seule fois en profil {@code dev} si la table est vide.
 */
@Slf4j
@Component
@Profile("dev")
@Order(10)
@RequiredArgsConstructor
public class AmiraDonneesInitializer implements CommandLineRunner {

	private final OffreRepository offreRepository;
	private final UtilisateurRepository utilisateurRepository;
	private final ObjectMapper objectMapper = new ObjectMapper();

	@Override
	@Transactional
	public void run(String... args) throws Exception {
		if (offreRepository.count() > 0) {
			return;
		}
		Utilisateur recruteur = utilisateurRepository
				.findByEmailIgnoreCase("recruteur@demo.fr")
				.orElseGet(() -> utilisateurRepository.findAll().stream()
						.filter(u -> u.getRole() == com.recrutement.utilisateur.Role.RECRUTEUR)
						.findFirst()
						.orElse(null));
		if (recruteur == null) {
			log.warn("Aucun recruteur de démo : offres AM4 non importées (vérifiez DEMO_PASSWORD puis redémarrez).");
			return;
		}

		List<OffreAm4Json> seeds;
		try (InputStream in = new ClassPathResource("demo/offres-am4.json").getInputStream()) {
			seeds = objectMapper.readValue(in, new TypeReference<>() {});
		}

		Instant maintenant = Instant.now();
		for (OffreAm4Json seed : seeds) {
			Offre offre = new Offre();
			offre.setTitre(seed.titre());
			offre.setDescription(seed.description());
			offre.setLieu(seed.lieu());
			offre.setTypeContrat(TypeContrat.valueOf(seed.typeContrat()));
			offre.setSalaireMin(decimal(seed.salaireMin()));
			offre.setSalaireMax(decimal(seed.salaireMax()));
			offre.setCompetences(new ArrayList<>(seed.competences()));
			offre.setStatut(StatutOffre.PUBLIEE);
			offre.setPublieeLe(maintenant);
			offre.setRecruteur(recruteur);
			offreRepository.save(offre);
		}
		log.info("{} offres AM4 publiées (jeu de données Amira).", seeds.size());
	}

	private static BigDecimal decimal(Integer valeur) {
		return valeur == null ? null : BigDecimal.valueOf(valeur);
	}

	private record OffreAm4Json(
			String refAm4,
			String titre,
			String description,
			String lieu,
			String typeContrat,
			Integer salaireMin,
			Integer salaireMax,
			List<String> competences) {
	}

}