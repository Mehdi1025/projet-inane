package com.recrutement.onboarding;

import java.util.List;

/**
 * Contenu PROVISOIRE de l'onboarding, en attendant la tâche AM8 d'Amira.
 * Pour le remplacer : modifier ces deux listes (ou utiliser l'API /api/onboardings/modele-etapes).
 */
public final class ContenuOnboardingParDefaut {

	private ContenuOnboardingParDefaut() {
	}

	public record Etape(int ordre, String libelle, String description) {
	}

	/** Checklist type : copiée dans chaque nouveau dossier. */
	public static final List<Etape> ETAPES = List.of(
			new Etape(1, "Signature du contrat", "Signer le contrat et le règlement intérieur avec la RH."),
			new Etape(2, "Remise du matériel", "Récupérer l'ordinateur, le badge et les accès."),
			new Etape(3, "Création des comptes", "Messagerie, outils internes, VPN."),
			new Etape(4, "Rencontre avec le mentor", "Premier point avec le mentor attribué."),
			new Etape(5, "Formation sécurité", "Suivre la formation sécurité obligatoire."),
			new Etape(6, "Présentation à l'équipe", "Réunion d'accueil avec l'équipe."),
			new Etape(7, "Point de fin de période d'essai", "Bilan avec le manager et la RH."));

	/** Documents demandés à chaque nouvel employé. */
	public static final List<String> DOCUMENTS = List.of(
			"Pièce d'identité (recto-verso)",
			"Attestation de sécurité sociale",
			"RIB",
			"Justificatif de domicile (moins de 3 mois)",
			"Copie du dernier diplôme");

}
