package com.recrutement.onboarding.dto;

import com.recrutement.onboarding.DocumentOnboarding;
import com.recrutement.onboarding.StatutDocumentOnboarding;
import java.time.Instant;
import java.util.UUID;

public record DocumentResponse(
		UUID id,
		String libelle,
		StatutDocumentOnboarding statut,
		boolean fichierDepose,
		String commentaireRh,
		String validePar,
		Instant deposeLe,
		Instant valideLe) {

	public static DocumentResponse depuis(DocumentOnboarding d) {
		return new DocumentResponse(
				d.getId(),
				d.getLibelle(),
				d.getStatut(),
				d.getFichierChemin() != null,
				d.getCommentaireRh(),
				d.getValidePar() == null ? null : d.getValidePar().getPrenom() + " " + d.getValidePar().getNom(),
				d.getDeposeLe(),
				d.getValideLe());
	}

}
