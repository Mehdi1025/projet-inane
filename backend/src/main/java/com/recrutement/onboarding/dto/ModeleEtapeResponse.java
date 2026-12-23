package com.recrutement.onboarding.dto;

import com.recrutement.onboarding.ModeleEtapeOnboarding;
import java.util.UUID;

public record ModeleEtapeResponse(UUID id, int ordre, String libelle, String description) {

	public static ModeleEtapeResponse depuis(ModeleEtapeOnboarding m) {
		return new ModeleEtapeResponse(m.getId(), m.getOrdre(), m.getLibelle(), m.getDescription());
	}

}
