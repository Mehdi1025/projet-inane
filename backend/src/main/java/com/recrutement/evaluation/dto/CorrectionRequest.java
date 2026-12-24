package com.recrutement.evaluation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

/** Notes du recruteur pour les questions ouvertes (entre 0 et les points de la question). */
public record CorrectionRequest(@NotEmpty List<@Valid NoteQuestion> notes) {

	public record NoteQuestion(@NotNull UUID questionId, @Min(0) int points) {
	}

}
