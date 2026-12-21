package com.recrutement.onboarding;

import com.recrutement.utilisateur.Utilisateur;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "document_onboarding")
public class DocumentOnboarding {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "dossier_id", nullable = false)
	private DossierOnboarding dossier;

	@Column(nullable = false)
	private String libelle;

	@Column(name = "fichier_chemin", length = 512)
	private String fichierChemin;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private StatutDocumentOnboarding statut;

	@Column(name = "commentaire_rh", columnDefinition = "text")
	private String commentaireRh;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "valide_par_id")
	private Utilisateur validePar;

	@Column(name = "depose_le")
	private Instant deposeLe;

	@Column(name = "valide_le")
	private Instant valideLe;

}