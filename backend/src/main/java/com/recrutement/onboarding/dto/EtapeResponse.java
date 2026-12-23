package com.recrutement.onboarding.dto;

import com.recrutement.onboarding.EtapeOnboarding;
import java.time.Instant;
import java.util.UUID;

public record EtapeResponse(UUID id, int ordre, String libelle, String description, boolean terminee, Instant termineeLe) {

	public static EtapeResponse depuis(EtapeOnboarding e) {
		return new EtapeResponse(e.getId(), e.getOrdre(), e.getLibelle(), e.getDescription(), e.isTerminee(), e.getTermineeLe());
	}

}
