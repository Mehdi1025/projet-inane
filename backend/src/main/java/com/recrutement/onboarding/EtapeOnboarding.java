package com.recrutement.onboarding;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "etape_onboarding")
public class EtapeOnboarding {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "dossier_id", nullable = false)
	private DossierOnboarding dossier;

	@Column(nullable = false)
	private String libelle;

	@Column(columnDefinition = "text")
	private String description;

	@Column(nullable = false)
	private int ordre;

	@Column(nullable = false)
	private boolean terminee = false;

	@Column(name = "terminee_le")
	private Instant termineeLe;

}