package com.recrutement.onboarding.dto;

import com.recrutement.onboarding.DossierOnboarding;
import com.recrutement.onboarding.StatutDossierOnboarding;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Dossier d'onboarding complet, avec la progression en %. */
public record DossierResponse(
		UUID id,
		UUID candidatureId,
		String poste,
		UUID employeId,
		String employeNom,
		String employeEmail,
		UUID mentorId,
		String mentorNom,
		LocalDate dateArrivee,
		StatutDossierOnboarding statut,
		int progression,
		int documentsValides,
		int documentsTotal,
		List<EtapeResponse> etapes,
		List<DocumentResponse> documents,
		Instant createdAt) {

	public static DossierResponse depuis(DossierOnboarding d, List<EtapeResponse> etapes, List<DocumentResponse> documents) {
		long terminees = etapes.stream().filter(EtapeResponse::terminee).count();
		int progression = etapes.isEmpty() ? 0 : (int) Math.round(terminees * 100.0 / etapes.size());
		int valides = (int) documents.stream()
				.filter(doc -> doc.statut() == com.recrutement.onboarding.StatutDocumentOnboarding.VALIDE)
				.count();
		return new DossierResponse(
				d.getId(),
				d.getCandidature().getId(),
				d.getCandidature().getOffre().getTitre(),
				d.getEmploye().getId(),
				d.getEmploye().getPrenom() + " " + d.getEmploye().getNom(),
				d.getEmploye().getEmail(),
				d.getMentor() == null ? null : d.getMentor().getId(),
				d.getMentor() == null ? null : d.getMentor().getPrenom() + " " + d.getMentor().getNom(),
				d.getDateArrivee(),
				d.getStatut(),
				progression,
				valides,
				documents.size(),
				etapes,
				documents,
				d.getCreatedAt());
	}

}
