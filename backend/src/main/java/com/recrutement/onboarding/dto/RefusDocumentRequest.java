package com.recrutement.onboarding.dto;

import jakarta.validation.constraints.NotBlank;

public record RefusDocumentRequest(@NotBlank String commentaire) {
}
