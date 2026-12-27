package com.recrutement.ia;

import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.CandidatureRepository;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.offre.Offre;
import com.recrutement.utilisateur.Role;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Contrôle d'accès RH / recruteur pour les fonctionnalités IA liées à une candidature. */
@Component
@RequiredArgsConstructor
public class AccesCandidatureIa {

	private final CandidatureRepository candidatureRepository;
	private final CurrentUser currentUser;

	@Transactional(readOnly = true)
	public Candidature chargerEtVerifierAcces(UUID candidatureId) {
		Candidature candidature =
				candidatureRepository
						.findById(candidatureId)
						.orElseThrow(() -> new NotFoundException("Candidature introuvable."));
		if (Role.CANDIDAT.name().equals(currentUser.role())) {
			throw new ForbiddenActionException("Accès refusé.");
		}
		verifierGestionnaire(candidature.getOffre());
		return candidature;
	}

	private void verifierGestionnaire(Offre offre) {
		if (Role.RH.name().equals(currentUser.role())) {
			return;
		}
		if (!offre.getRecruteur().getId().equals(currentUser.id())) {
			throw new ForbiddenActionException("Cette offre appartient à un autre recruteur.");
		}
	}
}