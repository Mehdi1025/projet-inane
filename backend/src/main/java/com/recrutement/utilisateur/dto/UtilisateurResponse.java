package com.recrutement.utilisateur.dto;

import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import java.util.UUID;

public record UtilisateurResponse(
		UUID id,
		String email,
		String prenom,
		String nom,
		String telephone,
		Role role,
		boolean actif,
		boolean onboardingActif) {

	public static UtilisateurResponse depuis(Utilisateur utilisateur) {
		return new UtilisateurResponse(
				utilisateur.getId(),
				utilisateur.getEmail(),
				utilisateur.getPrenom(),
				utilisateur.getNom(),
				utilisateur.getTelephone(),
				utilisateur.getRole(),
				utilisateur.isActif(),
				utilisateur.isOnboardingActif());
	}

}