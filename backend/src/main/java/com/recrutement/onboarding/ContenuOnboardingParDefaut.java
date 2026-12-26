package com.recrutement.onboarding;

import java.util.List;

/** Checklist et documents modèle (livré AM8 — Amira). Modifiable via l'API /api/onboardings/modele-etapes. */
public final class ContenuOnboardingParDefaut {

	private ContenuOnboardingParDefaut() {
	}

	public record Etape(int ordre, String libelle, String description) {
	}

	/** Checklist type : copiée dans chaque nouveau dossier. */
	public static final List<Etape> ETAPES = List.of(
			new Etape(1, "Confirmation d'arrivée", "Avant J0 — RH : date, lieu et modalités d'arrivée."),
			new Etape(2, "Documents administratifs", "Avant J0 — Nouvel employé : transmettre les pièces demandées."),
			new Etape(3, "Vérification des dossiers", "Avant J0 — RH : contrôler et demander les corrections."),
			new Etape(4, "Attribution du mentor", "Avant J0 — RH : désigner le mentor et communiquer son contact."),
			new Etape(5, "Matériel et accès", "Avant J0 — RH / informatique : préparer poste et accès."),
			new Etape(6, "Accueil et présentation", "J0 — Mentor : accueillir et présenter l'équipe."),
			new Etape(7, "Vérification matériel", "J0 — Nouvel employé : confirmer réception des accès et du matériel."),
			new Etape(8, "Présentation du poste", "J0 — Mentor : missions, outils et consignes internes."),
			new Etape(9, "Formations initiales", "J1 à J5 — Nouvel employé : formations et prises en main prévues."),
			new Etape(10, "Point d'intégration", "J1 à J5 — Mentor : répondre aux questions et ajuster si besoin."),
			new Etape(11, "Bilan du premier mois", "J30 — RH / mentor : bilan et besoins identifiés."));

	/** Documents demandés à chaque nouvel employé (AM8). */
	public static final List<String> DOCUMENTS = List.of(
			"Justificatif d'identité",
			"Coordonnées bancaires (RIB)",
			"Justificatif de diplôme (si exigé pour le poste)",
			"Contrat ou document d'engagement signé",
			"Formulaire de renseignements administratifs",
			"Autorisation de travail (si applicable)");

}
