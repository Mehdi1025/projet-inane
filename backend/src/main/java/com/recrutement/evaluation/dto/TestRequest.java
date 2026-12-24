package com.recrutement.evaluation.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** Composition d'un test : les questions sont posées dans l'ordre de la liste. */
public record TestRequest(
		@NotBlank @Size(max = 255) String titre,
		String description,
		@Min(1) @Max(240) int dureeMinutes,
		@NotEmpty List<UUID> questionIds) {
}
