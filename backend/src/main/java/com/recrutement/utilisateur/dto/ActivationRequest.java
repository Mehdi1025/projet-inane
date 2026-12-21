package com.recrutement.utilisateur.dto;

import jakarta.validation.constraints.NotNull;

public record ActivationRequest(@NotNull Boolean actif) {
}