package com.recrutement.onboarding.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ModeleEtapeRequest(@Min(0) int ordre, @NotBlank @Size(max = 255) String libelle, String description) {
}
