package com.recrutement.entretien;

import com.recrutement.utilisateur.Utilisateur;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "entretien_participant")
public class EntretienParticipant {

	@EmbeddedId
	private EntretienParticipantId id = new EntretienParticipantId();

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@MapsId("entretienId")
	@JoinColumn(name = "entretien_id", nullable = false)
	private Entretien entretien;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@MapsId("utilisateurId")
	@JoinColumn(name = "utilisateur_id", nullable = false)
	private Utilisateur utilisateur;

	public EntretienParticipant(Entretien entretien, Utilisateur utilisateur) {
		this.entretien = entretien;
		this.utilisateur = utilisateur;
		this.id = new EntretienParticipantId(entretien.getId(), utilisateur.getId());
	}

}