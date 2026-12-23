package com.recrutement.entretien.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Planification ou modification d'un entretien.
 * debut : date ISO avec fuseau, ex. 2027-01-08T10:00:00+01:00.
 * participantIds : autres recruteurs / RH invités (l'organisateur est ajouté automatiquement).
 */
public record EntretienRequest(
		@NotNull UUID candidatureId,
		@NotNull OffsetDateTime debut,
		@Min(15) @Max(480) int dureeMinutes,
		@Size(max = 255) String lieu,
		@Size(max = 512) String lienVisio,
		List<UUID> participantIds) {
}
