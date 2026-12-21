package com.recrutement.common.event;

import com.recrutement.candidature.StatutCandidature;
import java.util.UUID;

public record CandidatureStatutChangeEvent(
		UUID candidatureId, StatutCandidature ancienStatut, StatutCandidature nouveauStatut) {
}