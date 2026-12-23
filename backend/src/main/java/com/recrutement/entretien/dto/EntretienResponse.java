package com.recrutement.entretien.dto;

import com.recrutement.entretien.Entretien;
import com.recrutement.entretien.StatutEntretien;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Entretien, avec ce qu'il faut pour l'afficher dans un calendrier. */
public record EntretienResponse(
		UUID id,
		UUID candidatureId,
		UUID offreId,
		String offreTitre,
		String candidatNom,
		UUID organisateurId,
		String organisateurNom,
		Instant debut,
		Instant fin,
		int dureeMinutes,
		String lieu,
		String lienVisio,
		StatutEntretien statut,
		List<String> participants) {

	public static EntretienResponse depuis(Entretien e, List<String> participants) {
		var candidature = e.getCandidature();
		return new EntretienResponse(
				e.getId(),
				candidature.getId(),
				candidature.getOffre().getId(),
				candidature.getOffre().getTitre(),
				candidature.getCandidat().getPrenom() + " " + candidature.getCandidat().getNom(),
				e.getOrganisateur().getId(),
				e.getOrganisateur().getPrenom() + " " + e.getOrganisateur().getNom(),
				e.getDebut(),
				e.getDebut().plusSeconds(e.getDureeMinutes() * 60L),
				e.getDureeMinutes(),
				e.getLieu(),
				e.getLienVisio(),
				e.getStatut(),
				participants);
	}

}
