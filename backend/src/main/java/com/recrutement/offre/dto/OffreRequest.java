package com.recrutement.offre.dto;

import com.recrutement.offre.TypeContrat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/** Données envoyées par le recruteur pour créer ou modifier une offre. */
public record OffreRequest(
		@NotBlank @Size(max = 255) String titre,
		@NotBlank String description,
		@NotBlank @Size(max = 255) String lieu,
		@NotNull TypeContrat typeContrat,
		@PositiveOrZero BigDecimal salaireMin,
		@PositiveOrZero BigDecimal salaireMax,
		List<@NotBlank String> competences) {
}
