package com.recrutement.onboarding;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Remplit la checklist modèle au démarrage si elle est vide (données, pas schéma). */
@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
class ModeleOnboardingInitializer implements CommandLineRunner {

	private final ModeleEtapeOnboardingRepository modeleRepository;

	@Override
	public void run(String... args) {
		if (modeleRepository.count() > 0) {
			return;
		}
		for (ContenuOnboardingParDefaut.Etape e : ContenuOnboardingParDefaut.ETAPES) {
			ModeleEtapeOnboarding modele = new ModeleEtapeOnboarding();
			modele.setOrdre(e.ordre());
			modele.setLibelle(e.libelle());
			modele.setDescription(e.description());
			modeleRepository.save(modele);
		}
		log.info("Checklist d'onboarding modèle créée ({} étapes).", ContenuOnboardingParDefaut.ETAPES.size());
	}

}
