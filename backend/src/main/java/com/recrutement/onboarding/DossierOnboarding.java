package com.recrutement.onboarding;

import com.recrutement.candidature.Candidature;
import com.recrutement.common.entity.BaseEntity;
import com.recrutement.utilisateur.Utilisateur;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "dossier_onboarding")
public class DossierOnboarding extends BaseEntity {

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "candidature_id", nullable = false, unique = true)
	private Candidature candidature;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "employe_id", nullable = false)
	private Utilisateur employe;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "mentor_id")
	private Utilisateur mentor;

	@Column(name = "date_arrivee")
	private LocalDate dateArrivee;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private StatutDossierOnboarding statut;

}