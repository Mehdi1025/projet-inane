package com.recrutement.evaluation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Un choix de réponse. correct = true pour la ou les bonnes réponses d'un QCM. */
public record ChoixRequest(@NotBlank @Size(max = 512) String libelle, boolean correct) {
}
