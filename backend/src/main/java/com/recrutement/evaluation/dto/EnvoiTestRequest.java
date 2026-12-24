package com.recrutement.evaluation.dto;

import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.util.UUID;

/** dateLimite : date ISO avec fuseau, ex. 2027-01-15T23:59:00+01:00 */
public record EnvoiTestRequest(@NotNull UUID testId, @NotNull UUID candidatureId, @NotNull OffsetDateTime dateLimite) {
}
