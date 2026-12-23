package com.recrutement.onboarding.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/** Format : 2027-02-01 */
public record DateArriveeRequest(@NotNull LocalDate dateArrivee) {
}
