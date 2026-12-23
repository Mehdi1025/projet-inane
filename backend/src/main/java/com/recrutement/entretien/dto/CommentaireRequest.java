package com.recrutement.entretien.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentaireRequest(@NotBlank @Size(max = 5000) String contenu) {
}
