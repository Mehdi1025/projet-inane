package com.recrutement.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ConnexionRequest(@NotBlank @Email String email, @NotBlank String motDePasse) {
}