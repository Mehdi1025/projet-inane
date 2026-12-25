package com.recrutement.statistique.dto;

import com.recrutement.candidature.StatutCandidature;
import com.recrutement.offre.StatutOffre;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tableau de bord statistique (A8). Les pourcentages sont sur 100, arrondis à 0,1.
 * Pour un recruteur, tout est limité à ses propres offres ; la RH voit tout.
 */
public record TableauDeBordResponse(
		StatsOffres offres,
		StatsCandidatures candidatures,
		StatsOnboarding onboarding,
		List<StatsParOffre> parOffre) {

	/** Nombre d'offres, au total et par statut (tous les statuts sont présents, à 0 si besoin). */
	public record StatsOffres(long total, Map<StatutOffre, Long> parStatut) {
	}

	/**
	 * Candidatures par statut et taux de conversion.
	 * tauxConversion = acceptées / total ; tauxRejet = rejetées / total.
	 */
	public record StatsCandidatures(long total, Map<StatutCandidature, Long> parStatut,
			double tauxConversion, double tauxRejet) {
	}

	/** Avancement des onboardings : progression moyenne des dossiers en cours (en %). */
	public record StatsOnboarding(long enCours, long termines, double progressionMoyenne) {
	}

	/** Une ligne par offre ayant reçu au moins une candidature. */
	public record StatsParOffre(UUID offreId, String titre, StatutOffre statut,
			long candidatures, long acceptees, double tauxConversion) {
	}

}
