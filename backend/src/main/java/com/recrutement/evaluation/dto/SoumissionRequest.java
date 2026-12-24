package com.recrutement.evaluation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

/**
 * Réponses du candidat.
 * QCM : choixIds (une ou plusieurs cases). PERSONNALITE : un seul choixId. OUVERTE : texte.
 * Une question sans réponse peut simplement être absente de la liste.
 */
public record SoumissionRequest(@NotNull List<@Valid ReponseRequest> reponses) {

	public record ReponseRequest(@NotNull UUID questionId, List<UUID> choixIds, String texte) {
	}

}
