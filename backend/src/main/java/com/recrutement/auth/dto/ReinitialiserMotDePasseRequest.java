package com.recrutement.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReinitialiserMotDePasseRequest(
		@NotBlank String jeton,
		@NotBlank @Size(min = 8, max = 100) String nouveauMotDePasse) {
}