package com.recrutement.entretien;

import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.StatutCandidature;
import com.recrutement.common.entity.CreatedAtEntity;
import com.recrutement.utilisateur.Utilisateur;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "commentaire")
public class Commentaire extends CreatedAtEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "candidature_id", nullable = false)
	private Candidature candidature;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "auteur_id", nullable = false)
	private Utilisateur auteur;

	@Enumerated(EnumType.STRING)
	@Column(name = "statut_candidature", nullable = false, length = 20)
	private StatutCandidature statutCandidature;

	@Column(nullable = false, columnDefinition = "text")
	private String contenu;

}