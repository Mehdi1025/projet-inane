package com.recrutement.utilisateur;

import com.recrutement.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "utilisateur")
public class Utilisateur extends BaseEntity {

	@Column(nullable = false, length = 320)
	private String email;

	@Column(name = "mot_de_passe_hash", nullable = false)
	private String motDePasseHash;

	@Column(nullable = false, length = 100)
	private String prenom;

	@Column(nullable = false, length = 100)
	private String nom;

	@Column(length = 30)
	private String telephone;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Role role;

	@Column(nullable = false)
	private boolean actif = true;

	@Column(name = "onboarding_actif", nullable = false)
	private boolean onboardingActif = false;

}