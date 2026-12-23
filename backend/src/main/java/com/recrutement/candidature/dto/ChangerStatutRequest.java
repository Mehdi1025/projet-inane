package com.recrutement.candidature.dto;

import com.recrutement.candidature.StatutCandidature;
import jakarta.validation.constraints.NotNull;

/** Nouveau statut choisi par le recruteur ou la RH. */
public record ChangerStatutRequest(@NotNull StatutCandidature statut) {
}
