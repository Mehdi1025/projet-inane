package com.recrutement.candidature;

import com.recrutement.common.entity.BaseEntity;
import com.recrutement.offre.Offre;
import com.recrutement.utilisateur.Utilisateur;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
		name = "candidature",
		uniqueConstraints = @UniqueConstraint(name = "uq_candidature_offre_candidat", columnNames = {"offre_id", "candidat_id"}))
public class Candidature extends BaseEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "offre_id", nullable = false)
	private Offre offre;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "candidat_id", nullable = false)
	private Utilisateur candidat;

	@Column(name = "cv_chemin", nullable = false, length = 512)
	private String cvChemin;

	@Column(name = "lettre_texte", columnDefinition = "text")
	private String lettreTexte;

	@Column(name = "lettre_chemin", length = 512)
	private String lettreChemin;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private StatutCandidature statut;

	@Column(name = "consentement_rgpd", nullable = false)
	private boolean consentementRgpd;

	@Column(name = "consentement_le", nullable = false)
	private Instant consentementLe;

}