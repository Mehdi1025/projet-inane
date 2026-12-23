package com.recrutement.onboarding;

import com.recrutement.candidature.StatutCandidature;
import com.recrutement.common.event.CandidatureStatutChangeEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Quand une candidature passe à ACCEPTEE, le dossier d'onboarding est créé
 * automatiquement, dans la même transaction (avant le commit).
 */
@Component
@RequiredArgsConstructor
class OnboardingCreationListener {

	private final OnboardingService onboardingService;

	@TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
	public void candidatureStatutChange(CandidatureStatutChangeEvent event) {
		if (event.nouveauStatut() == StatutCandidature.ACCEPTEE) {
			onboardingService.creerDossier(event.candidatureId());
		}
	}

}
