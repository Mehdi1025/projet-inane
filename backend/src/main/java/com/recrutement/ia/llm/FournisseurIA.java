package com.recrutement.ia.llm;

public interface FournisseurIA {

	/** {@code true} si une clé est configurée. */
	boolean estActif();

	/**
	 * Envoie un prompt système + utilisateur, renvoie le contenu texte (JSON) de la réponse.
	 *
	 * @throws IaIndisponibleException si inactif, HTTP en erreur, timeout ou réponse sans contenu
	 */
	String completerJson(String promptSysteme, String promptUtilisateur);
}