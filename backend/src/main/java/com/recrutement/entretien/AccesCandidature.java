package com.recrutement.entretien;

import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.CandidatureRepository;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.utilisateur.Role;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Règles d'accès communes aux commentaires et aux entretiens. */
@Component
@RequiredArgsConstructor
class AccesCandidature {

	private final CandidatureRepository candidatureRepository;
	private final CurrentUser currentUser;

	Candidature charger(UUID candidatureId) {
		return candidatureRepository.findById(candidatureId)
				.orElseThrow(() -> new NotFoundException("Candidature introuvable."));
	}

	boolean estRh() {
		return Role.RH.name().equals(currentUser.role());
	}

	boolean estCandidat() {
		return Role.CANDIDAT.name().equals(currentUser.role());
	}

	/** RH : toutes les candidatures. Recruteur : celles de ses offres. */
	void verifierGestionnaire(Candidature candidature) {
		if (estRh()) {
			return;
		}
		if (!candidature.getOffre().getRecruteur().getId().equals(currentUser.id())) {
			throw new ForbiddenActionException("Cette candidature concerne l'offre d'un autre recruteur.");
		}
	}

	/** Le candidat voit la sienne ; RH et recruteur de l'offre voient tout. */
	void verifierLecture(Candidature candidature) {
		if (estCandidat()) {
			if (!candidature.getCandidat().getId().equals(currentUser.id())) {
				throw new ForbiddenActionException("Cette candidature ne vous appartient pas.");
			}
			return;
		}
		verifierGestionnaire(candidature);
	}

}
