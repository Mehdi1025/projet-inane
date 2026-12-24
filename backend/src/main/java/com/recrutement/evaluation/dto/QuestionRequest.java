package com.recrutement.evaluation.dto;

import com.recrutement.evaluation.TypeQuestion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * QCM : au moins 2 choix dont au moins 1 correct.
 * PERSONNALITE : au moins 2 choix (pas de bonne réponse).
 * OUVERTE : aucun choix (corrigée à la main).
 */
public record QuestionRequest(
		@NotNull TypeQuestion type,
		@NotBlank String enonce,
		@Min(0) @Max(100) int points,
		List<@Valid ChoixRequest> choix) {
}
