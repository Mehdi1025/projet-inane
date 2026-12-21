package com.recrutement.entretien;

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
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "entretien")
public class Entretien extends BaseEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "candidature_id", nullable = false)
	private Candidature candidature;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "organisateur_id", nullable = false)
	private Utilisateur organisateur;

	@Column(nullable = false)
	private Instant debut;

	@Column(name = "duree_minutes", nullable = false)
	private int dureeMinutes;

	@Column(length = 255)
	private String lieu;

	@Column(name = "lien_visio", length = 512)
	private String lienVisio;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private StatutEntretien statut;

}