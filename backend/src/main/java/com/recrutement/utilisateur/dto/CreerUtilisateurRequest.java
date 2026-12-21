package com.recrutement.utilisateur.dto;

import com.recrutement.utilisateur.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreerUtilisateurRequest(
		@NotBlank @Email String email,
		@NotBlank @Size(min = 8, max = 100) String motDePasse,
		@NotBlank @Size(max = 100) String prenom,
		@NotBlank @Size(max = 100) String nom,
		@Size(max = 30) String telephone,
		@NotNull Role role) {
}