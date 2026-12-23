package com.recrutement.onboarding.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DocumentRequest(@NotBlank @Size(max = 255) String libelle) {
}
